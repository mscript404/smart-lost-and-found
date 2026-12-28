package lostfound.service;

import java.sql.SQLException;
import java.util.List;
import lostfound.app.Session;
import lostfound.dao.ClaimDao;
import lostfound.dao.NotificationDao;
import lostfound.dao.ReportDao;
import lostfound.exception.AppException;
import lostfound.exception.PermissionDeniedException;
import lostfound.exception.ValidationException;
import lostfound.model.Claim;
import lostfound.model.ClaimStatus;
import lostfound.model.FoundReport;
import lostfound.model.Report;
import lostfound.model.ReportStatus;
import lostfound.dao.PickupSlotDao;
import lostfound.model.PickupSlot;
import lostfound.model.SlotStatus;
import lostfound.dao.UserDao;
import lostfound.dao.ActivityLogDao;
import java.time.LocalDateTime;


public class ClaimService {
    private final ClaimDao claimDao = new ClaimDao();
    private final ReportDao reportDao = new ReportDao();
    private final NotificationDao notificationDao = new NotificationDao();
    private final PickupSlotDao pickupSlotDao = new PickupSlotDao();
    private final UserDao userDao = new UserDao();    
    private final ActivityLogDao activityLogDao = new ActivityLogDao();
    
    // Shorthand to get the currently logged-in user's ID
    private int me() {
        return Session.get().getUser().getId();
    }

    // ---------- claimant actions ----------

    // Called when a user clicks "Claim" on a found item
    public void submit(int foundReportId, String answer, String explanation, String details) {
        try {
            Report r = reportDao.findById(foundReportId);
            if (!(r instanceof FoundReport)) throw new AppException("Item not found.");
            FoundReport found = (FoundReport) r;

            // --- Validation Rules ---
            if (found.getUserId() == me()) throw new ValidationException("You cannot claim your own found item.");
            if (found.getStatus() != ReportStatus.OPEN) throw new ValidationException("This item is no longer open for claims.");
            if (isBlank(answer)) throw new ValidationException("Answer the verification question.");
            if (isBlank(explanation)) throw new ValidationException("Explain why the item is yours.");
            if (answer.length() > 255) throw new ValidationException("The answer must be at most 255 characters.");
            if (claimDao.hasBlockingClaim(me(), foundReportId)) {
                throw new ValidationException("You already have a claim on this item.");
            }

            // --- Build and save the claim ---
            Claim c = new Claim();
            c.setFoundReportId(foundReportId);
            c.setClaimantId(me());
            c.setVerificationQuestion(found.getVerificationQuestion()); // Snapshot the question in case it changes later
            c.setVerificationAnswer(answer.trim());
            c.setOwnershipExplanation(explanation.trim());
            c.setIdentifyingDetails(isBlank(details) ? null : details.trim());
            int id = claimDao.insert(c);

            // --- Notify the finder ---
            sendNotification(found.getUserId(), "New claim on your found item \"" + found.getTitle() + "\".",
                    foundReportId, id);
        } catch (SQLException e) {
            throw new AppException("Could not submit the claim. Please try again.");
        }
    }

    // Called when a claimant changes their mind and withdraws their claim
    public void withdraw(int claimId) {
    try {
        Claim c = load(claimId);
        if (c.getClaimantId() != me()) throw new PermissionDeniedException("This is not your claim.");
        requireMove(c, ClaimStatus.WITHDRAWN);

        ReportStatus reportAfter = c.getStatus() == ClaimStatus.APPROVED ? ReportStatus.OPEN : null;
        claimDao.changeStatus(c, ClaimStatus.WITHDRAWN, me(), "Withdrawn by the claimant", reportAfter);
        pickupSlotDao.cancelOpenSlots(c.getId());

        sendNotification(c.getFinderId(), "A claim on \"" + c.getFoundReportTitle() + "\" was withdrawn.",
                c.getFoundReportId(), c.getId());
    } catch (SQLException e) {
        throw new AppException("Database error. Please try again.");
    }
}

    // ---------- finder actions ----------

    // Called when the finder clicks on a claim to look at it.
    // Moves it from PENDING to UNDER_REVIEW.
       public Claim open(int claimId) {
        try {
            Claim c = load(claimId);
            boolean isFinder = c.getFinderId() == me();
            boolean isClaimant = c.getClaimantId() == me();
            boolean isAdminReviewer = Session.get().getUser().isAdmin()
                    && c.getStatus() == ClaimStatus.ESCALATED && !isClaimant;
            if (!isFinder && !isClaimant && !isAdminReviewer) {
                throw new PermissionDeniedException("You cannot view this claim.");
            }

            if (isFinder || isAdminReviewer) {
                FoundReport f = (FoundReport) reportDao.findById(c.getFoundReportId());
                c.setExpectedAnswer(f.getVerificationAnswer());
            }
            if (isAdminReviewer) {
                // every time an admin opens private evidence it is logged; if logging fails, nothing opens
                activityLogDao.insert(me(), c.getFoundReportId(), c.getId(), "ADMIN_VIEWED_EVIDENCE",
                        "Admin opened the private evidence of escalated claim " + c.getId());
            }
            if (isFinder && c.getStatus() == ClaimStatus.PENDING) {
                claimDao.changeStatus(c, ClaimStatus.UNDER_REVIEW, me(), "Finder opened the claim", null);
                c.setStatus(ClaimStatus.UNDER_REVIEW);
                sendNotification(c.getClaimantId(),
                        "Your claim on \"" + c.getFoundReportTitle() + "\" is now under review.",
                        c.getFoundReportId(), c.getId());
            }
            return c;
        } catch (SQLException e) {
            throw new AppException("Could not load the claim.");
        }
    }

    // Finder approves a claim (auto-rejects everyone else)
    public void approve(int claimId, String reason) {
        try {
            Claim c = load(claimId);
            requireFinder(c);
            requireReason(reason);
            requireMove(c, ClaimStatus.APPROVED);

            List<Claim> rejected = claimDao.approve(c, me(), reason.trim());//approve 1 reject the others

            // Notify the winner
            sendNotification(c.getClaimantId(),
                    "Your claim on \"" + c.getFoundReportTitle() + "\" was approved.",
                    c.getFoundReportId(), c.getId());
            
            // Notify everyone else who got auto-rejected
            for (Claim other : rejected) {
                sendNotification(other.getClaimantId(),
                        "Your claim on \"" + other.getFoundReportTitle() + "\" was closed because another claim was approved.",
                        other.getFoundReportId(), other.getId());
            }
        } catch (SQLException e) {
            throw new AppException("Database error. Please try again.");
        }
    }

    // Finder rejects a specific claim
    public void reject(int claimId, String reason) {
        try {
            Claim c = load(claimId);
            requireFinder(c);
            requireReason(reason);
            requireMove(c, ClaimStatus.REJECTED);

            claimDao.changeStatus(c, ClaimStatus.REJECTED, me(), reason.trim(), null);
            sendNotification(c.getClaimantId(),
                    "Your claim on \"" + c.getFoundReportTitle() + "\" was rejected.",
                    c.getFoundReportId(), c.getId());
        } catch (SQLException e) {
            throw new AppException("Database error. Please try again.");
        }
    }

    // Final step: finder gives the item to the claimant and clicks "Confirm Handover"
    public void confirmHandover(int claimId) {
    try {
        Claim c = load(claimId);
        requireFinder(c);
        requireMove(c, ClaimStatus.RETURNED);

        PickupSlot booked = null;
        for (PickupSlot s : pickupSlotDao.findByClaim(c.getId())) {
            if (s.getStatus() == SlotStatus.BOOKED) booked = s;
        }
        if (booked == null) {
            throw new ValidationException("The claimant has not booked a pickup time yet.");
        }
        if (booked.getSlotStart().isAfter(LocalDateTime.now())) {
            throw new ValidationException("The handover can be confirmed only from the booked pickup time.");
        }

        claimDao.changeStatus(c, ClaimStatus.RETURNED, me(), "Handover confirmed by the finder",
                ReportStatus.RETURNED);
        pickupSlotDao.setStatus(booked.getId(), SlotStatus.COMPLETED);
        pickupSlotDao.cancelOpenSlots(c.getId());
        sendNotification(c.getClaimantId(),
                "The handover of \"" + c.getFoundReportTitle() + "\" was confirmed.",
                c.getFoundReportId(), c.getId());
    } catch (SQLException e) {
        throw new AppException("Database error. Please try again.");
    }
}

    // ---------- lists ----------

    // Get claims I made (as a claimant)
    public List<Claim> myClaims() {
        try {
            return claimDao.findByClaimant(me());
        } catch (SQLException e) {
            throw new AppException("Could not load your claims.");
        }
    }

    // Get claims made on items I found (as a finder)
    public List<Claim> claimsOnMyItems() {
        try {
            return claimDao.findByFinder(me());
        } catch (SQLException e) {
            throw new AppException("Could not load the claims on your items.");
        }
    }
    
    
        // ---------- admin actions ----------

    public List<Claim> escalatedClaims() {
        requireAdmin();
        try {
            return claimDao.findEscalated();
        } catch (SQLException e) {
            throw new AppException("Could not load the escalated claims.");
        }
    }

    public void adminApprove(int claimId, String reason) {
        requireAdmin();
        try {
            Claim c = load(claimId);
            if (c.getClaimantId() == me()) throw new PermissionDeniedException("An admin cannot decide their own claim.");
            requireReason(reason);
            requireMove(c, ClaimStatus.APPROVED);
            if (c.getReportStatus() != ReportStatus.CLAIMED && c.getReportStatus() != ReportStatus.OPEN) {
                throw new ValidationException("The item was already handed over, so this claim can only be rejected.");
            }

            List<Claim> others = claimDao.approveEscalated(c, me(), reason.trim());

            String title = c.getFoundReportTitle();
            sendNotification(c.getClaimantId(), "The admin approved your claim on \"" + title
                    + "\". The finder will set pickup times.", c.getFoundReportId(), c.getId());
            sendNotification(c.getFinderId(), "The admin approved a different claim on \"" + title
                    + "\". Set pickup times for the new claimant.", c.getFoundReportId(), c.getId());

            for (Claim o : others) {
                String text;
                if (o.getStatus() == ClaimStatus.APPROVED) {
                    pickupSlotDao.cancelOpenSlots(o.getId());
                    text = "Your approved claim on \"" + title + "\" was overridden by the admin.";
                } else {
                    text = "Your claim on \"" + title + "\" was closed because another claim was approved.";
                }
                sendNotification(o.getClaimantId(), text, o.getFoundReportId(), o.getId());
            }
        } catch (SQLException e) {
            throw new AppException("Database error. Please try again.");
        }
    }

    public void adminReject(int claimId, String reason) {
        requireAdmin();
        try {
            Claim c = load(claimId);
            if (c.getClaimantId() == me()) throw new PermissionDeniedException("An admin cannot decide their own claim.");
            requireReason(reason);
            requireMove(c, ClaimStatus.REJECTED);

            claimDao.rejectEscalated(c, me(), reason.trim());

            sendNotification(c.getClaimantId(), "The admin reviewed your escalated claim on \""
                    + c.getFoundReportTitle() + "\" and rejected it. This decision is final.",
                    c.getFoundReportId(), c.getId());
            sendNotification(c.getFinderId(), "The admin rejected the escalated claim from "
                    + c.getClaimantName() + " on \"" + c.getFoundReportTitle() + "\".",
                    c.getFoundReportId(), c.getId());
        } catch (SQLException e) {
            throw new AppException("Database error. Please try again.");
        }
    }

    private void requireAdmin() {
        if (!Session.get().getUser().isAdmin()) {
            throw new PermissionDeniedException("Only an admin can do that.");
        }
    }

    // ---------- helpers ----------

    // Loads a claim or throws "Claim not found"
    private Claim load(int claimId) throws SQLException {
        Claim c = claimDao.findById(claimId);
        if (c == null) throw new AppException("Claim not found.");
        return c;
    }

    // Throws if the current user is not the finder of the item
    private void requireFinder(Claim c) {
        if (c.getFinderId() != me()) throw new PermissionDeniedException("Only the finder of this item can do that.");
    }

    // Requires a written reason for approve/reject
    private void requireReason(String reason) {
        if (isBlank(reason) || reason.trim().length() < 5) {
            throw new ValidationException("Write a reason of at least 5 characters.");
        }
    }

    // Checks if the state machine allows this transition (e.g., can't approve a RETURNED claim)
    private void requireMove(Claim c, ClaimStatus next) {
        if (!c.getStatus().canMoveTo(next)) {
            throw new AppException("A claim that is " + c.getStatus() + " cannot become " + next + ".");
        }
    }

    private boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    // Fire-and-forget notification. If it fails, don't crash the whole operation.
    private void sendNotification(int userId, String message, int reportId, int claimId) {
        try {
            notificationDao.insert(userId, "CLAIM_UPDATE", message, reportId, claimId);
        } catch (SQLException e) {
            e.printStackTrace(); // Log but don't rethrow
        }
    }
    // claimant asks the admin to review a claim that was closed without ever being reviewed
    public void escalate(int claimId, String reason) {
        try {
            Claim c = load(claimId);
            if (c.getClaimantId() != me()) throw new PermissionDeniedException("This is not your claim.");
            if (c.getStatus() != ClaimStatus.REJECTED) {
                throw new ValidationException("Only a rejected claim can be sent to the admin.");
            }
            if (!c.isAutoRejected()) {
                throw new ValidationException("The finder reviewed and rejected this claim, so it is final. "
                        + "Only claims that were closed without a review can go to the admin.");
            }
            if (c.getReportStatus() != ReportStatus.CLAIMED) {
                throw new ValidationException("The item is no longer reserved, so this claim cannot be escalated.");
            }
            requireReason(reason);

            if (!claimDao.escalate(c, me(), reason.trim())) {
                throw new ValidationException("This claim can no longer be escalated.");
            }

            for (int adminId : userDao.findAdminIds()) {
                sendNotification(adminId, "An escalated claim on \"" + c.getFoundReportTitle() + "\" needs review.",
                        c.getFoundReportId(), c.getId());
            }
            sendNotification(c.getFinderId(), c.getClaimantName() + " sent a claim on \""
                    + c.getFoundReportTitle() + "\" to the admin for review.",
                    c.getFoundReportId(), c.getId());
        } catch (SQLException e) {
            throw new AppException("Database error. Please try again.");
        }
    }
    
    // D5: the finder did not decide within the inactivity window; the system escalates to the admin
    // this path is system-triggered, so it does not check `me()`
    public void escalateIdleClaim(int claimId) {
        try {
            Claim c = load(claimId);
            if (c.getStatus() != ClaimStatus.PENDING && c.getStatus() != ClaimStatus.UNDER_REVIEW) return;
            claimDao.changeStatus(c, ClaimStatus.ESCALATED, c.getFinderId(),
                    "Escalated automatically after the finder was inactive", null);
            for (int adminId : userDao.findAdminIds()) {
                sendNotification(adminId, "A claim on \"" + c.getFoundReportTitle()
                        + "\" was escalated because the finder did not respond.",
                        c.getFoundReportId(), c.getId());
            }
            sendNotification(c.getClaimantId(), "Your claim on \"" + c.getFoundReportTitle()
                    + "\" was escalated to the admin for review.",
                    c.getFoundReportId(), c.getId());
        } catch (SQLException e) {
            throw new AppException("Database error while escalating the claim.");
        }
    }
}