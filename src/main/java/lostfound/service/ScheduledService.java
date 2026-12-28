package lostfound.service;

import java.sql.SQLException;
import java.util.List;
import lostfound.dao.ActivityLogDao;
import lostfound.dao.NotificationDao;
import lostfound.dao.ScheduledDao;
import lostfound.exception.AppException;
import lostfound.model.ReportStatus;
import lostfound.dao.ClaimDao;
import lostfound.dao.PickupSlotDao;
import lostfound.model.Claim;
import lostfound.model.ClaimStatus;

public class ScheduledService {

    // D5: a claim not touched by the finder for this many days is escalated to the admin
    private static final int IDLE_CLAIM_DAYS = 7;
    // D10 fallback: a booked pickup not confirmed within this many hours of its start is a no-show
    private static final int AUTO_NOSHOW_HOURS = 48;
    // reminder window, in hours before the pickup
    private static final int REMINDER_HOURS = 24;
    // warn the owner this many days before their report expires
    private static final int EXPIRY_WARNING_DAYS = 3;
    
    private static final int APPROVED_IDLE_DAYS = 14;

    private final ScheduledDao dao = new ScheduledDao();
    private final PickupService pickupService = new PickupService();
    private final ClaimService claimService = new ClaimService();
    private final NotificationDao notificationDao = new NotificationDao();
    private final ActivityLogDao activityLogDao = new ActivityLogDao();
    private final ClaimDao claimDao = new ClaimDao();
    private final PickupSlotDao pickupSlotDao = new PickupSlotDao();

    // run all the rules once; each rule is independent, so a failure in one does not stop the others
    public void runAll() {
        safe("escalate idle claims", this::escalateIdleClaims);
        safe("auto no-show stale pickups", this::autoNoShowStalePickups);
        safe("send pickup reminders", this::sendPickupReminders);
        safe("warn about expiring reports", this::warnAboutExpiringReports);
        safe("expire old reports", this::expireOldReports);
        safe("expire unbooked approvals", this::expireUnbookedApprovals);
    }

    // ---------- D5 ----------

    // the finder did not decide for 7 days -> escalate to the admin
    public void escalateIdleClaims() {
        try {
            List<Integer> ids = dao.idleClaims(IDLE_CLAIM_DAYS);
            for (int claimId : ids) {
                try {
                    claimService.escalateIdleClaim(claimId);
                } catch (AppException ex) {
                    // claim already moved on; not an error
                }
            }
        } catch (SQLException e) {
            throw new AppException("Could not check idle claims.");
        }
    }

    // ---------- D10 fallback ----------

    // a booked pickup passed 48h ago and was never confirmed or marked as a no-show:
    // treat it as a no-show, letting the existing PickupService handle the second-strike rule
    public void autoNoShowStalePickups() {
        try {
            for (int slotId : dao.staleBookedSlots(AUTO_NOSHOW_HOURS)) {
                try {
                    pickupService.markNoShow(slotId);
                } catch (AppException ex) {
                    // slot already handled; not an error
                }
            }
        } catch (SQLException e) {
            throw new AppException("Could not check stale pickups.");
        }
    }

    // ---------- reminders ----------

    public void sendPickupReminders() {
        try {
            for (int slotId : dao.upcomingSlotsNeedingReminder(REMINDER_HOURS)) {
                int claimId = dao.claimIdForSlot(slotId);
                if (claimId < 0) continue;
                dao.markReminderSent(claimId);
                // pickupService already notifies on offer and book; this is an extra nudge
                notificationDao.insert(claimOwner(claimId), "CLAIM_UPDATE",
                        "Reminder: you have a pickup scheduled in the next 24 hours.",
                        null, claimId);
            }
        } catch (SQLException e) {
            throw new AppException("Could not send pickup reminders.");
        }
    }

    // ---------- expiry ----------

    // warn owners whose reports are about to expire, so they can renew
    public void warnAboutExpiringReports() {
        try {
            for (int reportId : dao.reportsNeedingExpiryWarning(EXPIRY_WARNING_DAYS)) {
                int owner = dao.ownerOfReport(reportId);
                if (owner < 0) continue;
                String title = dao.titleOfReport(reportId);
                notificationDao.insertForReport(owner, "REPORT_UPDATE",
                        "Your report \"" + title + "\" will expire soon.", reportId);
                dao.setExpiryWarned(reportId);
                activityLogDao.insert(owner, reportId, null, "EXPIRY_WARNING",
                        "Warned the owner that report " + reportId + " will expire soon.");
            }
        } catch (SQLException e) {
            throw new AppException("Could not warn about expiring reports.");
        }
    }

    // only OPEN reports with no active claim expire; CLAIMED/RETURNED/RESOLVED are untouched
    public void expireOldReports() {
        try {
            for (int reportId : dao.expiredReportIds()) {
                int owner = dao.ownerOfReport(reportId);
                String title = dao.titleOfReport(reportId);
                dao.setReportStatus(reportId, ReportStatus.EXPIRED.name());
                if (owner >= 0) {
                    notificationDao.insertForReport(owner, "REPORT_UPDATE",
                            "Your report \"" + title + "\" has expired.", reportId);
                    activityLogDao.insert(owner, reportId, null, "EXPIRED",
                            "Report expired by the system after its retention period.");
                }
            }
        } catch (SQLException e) {
            throw new AppException("Could not expire old reports.");
        }
    }
    
    public void expireUnbookedApprovals() {
        try {
            for (int claimId : dao.unbookedApprovedClaims(APPROVED_IDLE_DAYS)) {
                Claim c = claimDao.findById(claimId);
                if (c == null || c.getStatus() != ClaimStatus.APPROVED) continue;
                claimDao.changeStatus(c, ClaimStatus.EXPIRED, c.getFinderId(),
                        "No pickup was booked in time", ReportStatus.OPEN);
                pickupSlotDao.cancelOpenSlots(claimId);
                notificationDao.insert(c.getClaimantId(), "CLAIM_UPDATE",
                        "Your approved claim on \"" + c.getFoundReportTitle()
                        + "\" expired because no pickup was booked.", c.getFoundReportId(), claimId);
                notificationDao.insert(c.getFinderId(), "CLAIM_UPDATE",
                        "The approved claim on \"" + c.getFoundReportTitle()
                        + "\" expired and the item is open again.", c.getFoundReportId(), claimId);
            }
        } catch (SQLException e) {
            throw new AppException("Could not expire unbooked approvals.");
        }
    }

    // ---------- helpers ----------

    // returns the claimant of a claim, used for reminder notifications
    private int claimOwner(int claimId) {
        try {
            var c = new lostfound.dao.ClaimDao().findById(claimId);
            return c == null ? -1 : c.getClaimantId();
        } catch (SQLException e) {
            return -1;
        }
    }

    // runs one rule; failures are logged, never thrown, so the other rules still run
    private void safe(String rule, Runnable r) {
        try {
            r.run();
        } catch (RuntimeException e) {
            System.err.println("ScheduledChecks [" + rule + "]: " + e.getMessage());
        }
    }
}