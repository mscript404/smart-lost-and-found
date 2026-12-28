package lostfound.service;

import java.sql.SQLException;
import java.util.List;
import lostfound.app.Session;
import lostfound.dao.CategoryDao;
import lostfound.dao.ReportDao;
import lostfound.exception.AppException;
import lostfound.util.Validator;
import lostfound.model.Category;
import lostfound.model.FoundReport;
import lostfound.model.Report;
import lostfound.model.ReportFilter;
import lostfound.model.ReportStatus;
import java.util.Objects;
import lostfound.dao.ClaimDao;
import lostfound.dao.MatchDao;
import lostfound.exception.PermissionDeniedException;
import lostfound.exception.ValidationException;
import java.util.List;
import lostfound.dao.ActivityLogDao;
import lostfound.dao.NotificationDao;



public class ReportService {
    private final ReportDao reportDao = new ReportDao();
    private final CategoryDao categoryDao = new CategoryDao();
    private final ClaimDao claimDao = new ClaimDao();
    private final MatchDao matchDao = new MatchDao();
    private final ActivityLogDao activityLogDao = new ActivityLogDao();
    private final NotificationDao notificationDao = new NotificationDao();
    
    public List<Category> getCategories() {
        try {
            return categoryDao.findAll();
        } catch (SQLException e) {
            throw new AppException("Could not load categories.");
        }
    }

    public List<Report> search(ReportFilter filter) {
        try {
            return reportDao.search(filter);
        } catch (SQLException e) {
            throw new AppException("Could not load reports. Please try again.");
        }
    }

    public void create(Report r) {
        Validator.validateReport(r);
        r.setUserId(Session.get().getUser().getId());
        r.setStatus(ReportStatus.OPEN);
        try {
            if (isDuplicate(r)) {
                throw new ValidationException("You already have a report with the same title, category and date.");
            }
            int id = reportDao.insert(r);
            r.setId(id);
        } catch (SQLException e) {
            throw new AppException("Could not save the report. Please try again.");
        }
        new MatchingService().notifyAfterCreate(r);
    }

    private boolean isDuplicate(Report r) throws SQLException {
        ReportFilter f = new ReportFilter();
        f.type = r.getType();
        f.userId = r.getUserId();
        f.categoryId = r.getCategory().getId();
        f.from = r.getEventDate();
        f.to = r.getEventDate();
        for (Report existing : reportDao.search(f)) {
            if (existing.getTitle().equalsIgnoreCase(r.getTitle())) return true;
        }
        return false;
    }
    
        // ---------- edit, resolve, delete ----------

    // the owner edits an open report; matches are refreshed when something relevant changed
    public void update(Report edited) {
        Validator.validateReport(edited);
        try {
            Report old = ownedReport(edited.getId());
            if (old.getStatus() != ReportStatus.OPEN) {
                throw new ValidationException("Only an open report can be edited.");
            }
            if (!old.getType().equals(edited.getType())) {
                throw new ValidationException("The type of a report cannot be changed.");
            }
            edited.setUserId(old.getUserId());
            edited.setStatus(old.getStatus());

            if (!reportDao.update(edited)) {
                throw new AppException("The report could not be updated. It may have changed in the meantime.");
            }
            if (matchingDetailsChanged(old, edited)) {
                matchDao.clearScores(edited.getId());               // the saved scores are out of date now
                new MatchingService().notifyAfterCreate(edited);    // look for new strong matches
            }
        } catch (SQLException e) {
            throw new AppException("Could not update the report. Please try again.");
        }
    }

    // "I found it myself": only for the owner's open lost reports
    public void markResolved(int id) {
        try {
            Report r = ownedReport(id);
            if (!Report.LOST.equals(r.getType())) {
                throw new ValidationException("Only a lost report can be marked as resolved.");
            }
            move(r, ReportStatus.RESOLVED);
        } catch (SQLException e) {
            throw new AppException("Database error. Please try again.");
        }
    }

    // lets the screen choose the right confirmation text before anything is changed
    public boolean canHardDelete(int id) {
        try {
            Report r = ownedReport(id);
            return r.getStatus() == ReportStatus.OPEN && !claimDao.hasAnyClaim(id);
        } catch (SQLException e) {
            throw new AppException("Database error. Please try again.");
        }
    }

    // true = deleted for good, false = archived (closed) because it has a history
    public boolean deleteOrArchive(int id) {
        try {
            Report r = ownedReport(id);
            if (r.getStatus() != ReportStatus.OPEN && r.getStatus() != ReportStatus.EXPIRED) {
                throw new ValidationException("This report can no longer be deleted or archived.");
            }
            if (claimDao.hasActiveClaim(id)) {
                throw new ValidationException("This item has a claim in progress. Finish or withdraw it first.");
            }
            if (r.getStatus() == ReportStatus.OPEN && !claimDao.hasAnyClaim(id)) {
                if (reportDao.delete(id)) return true;
            }
            move(r, ReportStatus.CLOSED);
            return false;
        } catch (SQLException e) {
            throw new AppException("Database error. Please try again.");
        }
    }

        // admin only: removes any report for good, together with the claims on it
    public void adminDelete(int id) {
        if (!Session.get().getUser().isAdmin()) {
            throw new PermissionDeniedException("Only an admin can delete any report.");
        }
        try {
            Report r = reportDao.findById(id);
            if (r == null) throw new AppException("Report not found.");
            int adminId = Session.get().getUser().getId();

            // who must hear about it is read before the rows are gone
            List<Integer> claimants = claimDao.activeClaimantIds(id);

            reportDao.deleteWithClaims(id);

            // the report is gone for good now, so a failed log or notification must not undo it
            try {
                String details = "Deleted " + r.getType() + " report #" + id + " \"" + r.getTitle()
                        + "\" of user " + r.getUserId() + ".";
                activityLogDao.insert(adminId, null, null, "ADMIN_DELETED_REPORT",
                        details.length() > 500 ? details.substring(0, 500) : details);

                if (r.getUserId() != adminId) {
                    notificationDao.insert(r.getUserId(), "REPORT_UPDATE",
                            "An admin deleted your report \"" + r.getTitle() + "\".", null, null);
                }
                for (int claimantId : claimants) {
                    if (claimantId == adminId) continue;
                    notificationDao.insert(claimantId, "CLAIM_UPDATE", "The found item \"" + r.getTitle()
                            + "\" was removed by an admin, so your claim was closed.", null, null);
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
        } catch (SQLException e) {
            throw new AppException("Could not delete the report. Please try again.");
        }
    }
    
    private Report ownedReport(int id) throws SQLException {
        Report r = reportDao.findById(id);
        if (r == null) throw new AppException("Report not found.");
        if (r.getUserId() != Session.get().getUser().getId()) {
            throw new PermissionDeniedException("This is not your report.");
        }
        return r;
    }

    private void move(Report r, ReportStatus next) throws SQLException {
        if (!r.getStatus().canMoveTo(next)) {
            throw new ValidationException("A report that is " + r.getStatus() + " cannot become " + next + ".");
        }
        if (!reportDao.updateStatus(r.getId(), r.getStatus(), next)) {
            throw new AppException("The report changed in the meantime. Reload and try again.");
        }
    }

    // only the details the matching looks at count as a relevant change
    private boolean matchingDetailsChanged(Report a, Report b) {
        return a.getCategory().getId() != b.getCategory().getId()
                || !Objects.equals(a.getTitle(), b.getTitle())
                || !Objects.equals(a.getDescription(), b.getDescription())
                || !Objects.equals(a.getColor(), b.getColor())
                || !Objects.equals(a.getBrand(), b.getBrand())
                || !Objects.equals(a.getDistinguishingFeatures(), b.getDistinguishingFeatures())
                || !Objects.equals(a.getLocationDescription(), b.getLocationDescription())
                || !Objects.equals(a.getEventDate(), b.getEventDate());
    }
    
    
    
public Report getById(int id) {
    try {
        // 1. Ask the database for the report
        Report r = reportDao.findById(id);
        
        // 2. If the database returned nothing, stop and throw an error
        if (r == null) throw new AppException("Report not found.");
        
        // 3. SECURITY CHECK: If this is a Found Report, and the user looking at it 
        // is NOT the person who found it, erase the verification answer.
        if (r instanceof FoundReport && r.getUserId() != Session.get().getUser().getId()) {
            ((FoundReport) r).setVerificationAnswer(null);
        }
        
        // 4. Return the report (with the answer hidden if they aren't the finder)
        return r;
        
    } catch (SQLException e) {
        // 5. If the database crashes, wrap the ugly SQL error in a clean AppException
        throw new AppException("Could not load the report.");
    }
}
}