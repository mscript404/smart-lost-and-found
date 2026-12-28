package lostfound.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import lostfound.model.Claim;
import lostfound.model.ClaimStatus;
import lostfound.model.ReportStatus;

public class ClaimDao {

    private static final String SELECT_BASE =
            "SELECT c.claim_id, c.found_report_id, c.claimant_id, c.lost_report_id, "
            + "c.verification_question, c.verification_answer, c.ownership_explanation, "
            + "c.identifying_details, c.status, c.reviewer_id, c.decision_reason, c.decision_date, "         
            + "c.auto_rejected, c.appeal_reason, c.created_at, "
            + "r.title AS report_title, r.user_id AS finder_id, r.status AS report_status, "
            + "cu.username AS claimant_name, fu.username AS finder_name "
            + "FROM claims c "
            + "JOIN item_reports r ON c.found_report_id = r.report_id "
            + "JOIN users cu ON c.claimant_id = cu.user_id "
            + "JOIN users fu ON r.user_id = fu.user_id";

    // ---------- reading ----------

    public Claim findById(int id) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            List<Claim> list = queryClaims(con, SELECT_BASE + " WHERE c.claim_id = ?", id);
            return list.isEmpty() ? null : list.get(0);
        }
    }

    public List<Claim> findByClaimant(int userId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return queryClaims(con, SELECT_BASE + " WHERE c.claimant_id = ? ORDER BY c.created_at DESC", userId);
        }
    }

    public List<Claim> findByFinder(int userId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return queryClaims(con, SELECT_BASE + " WHERE r.user_id = ? ORDER BY c.created_at DESC", userId);
        }
    }

 // a user may claim an item again only after a withdrawn or expired claim
    public boolean hasBlockingClaim(int claimantId, int reportId) throws SQLException {
        // Check if an active claim exists. 
        // "SELECT 1" is a fast existence check (we only care IF a row exists, not what's in it).
        // We ignore claims that are 'WITHDRAWN' or 'EXPIRED' because those shouldn't block new claims.
        String sql = "SELECT 1 FROM claims WHERE claimant_id = ? AND found_report_id = ? "
                + "AND status NOT IN ('WITHDRAWN','EXPIRED')";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            // Bind the user ID and report ID to the "?" placeholders
            ps.setInt(1, claimantId);
            ps.setInt(2, reportId);

            try (ResultSet rs = ps.executeQuery()) {
                // rs.next() moves to the first row. 
                // Returns true if a row exists (meaning they DO have a blocking claim), 
                // false if empty (meaning they are clear to claim).
                return rs.next();
            }
        }
    }

    // ---------- writing (each public method is one transaction) ----------

    public int insert(Claim c) throws SQLException {
        String sql = "INSERT INTO claims (found_report_id, claimant_id, lost_report_id, "
                + "verification_question, verification_answer, ownership_explanation, identifying_details) "
                + "VALUES (?,?,?,?,?,?,?)";
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                int id;
                try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, c.getFoundReportId());
                    ps.setInt(2, c.getClaimantId());
                    ps.setObject(3, c.getLostReportId());
                    ps.setString(4, c.getVerificationQuestion());
                    ps.setString(5, c.getVerificationAnswer());
                    ps.setString(6, c.getOwnershipExplanation());
                    ps.setString(7, c.getIdentifyingDetails());
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        keys.next();
                        id = keys.getInt(1);
                    }
                }
                addHistory(con, id, c.getClaimantId(), null, ClaimStatus.PENDING, "Claim submitted");
                con.commit();// Save BOTH the claim and the history log to the database
                return id;
            } catch (SQLException e) {
                con.rollback();// If ANYTHING failed, undo everything.
                throw e;
            }
        }
    }

    // reportAfter: the new status of the found report, or null to leave it alone
    public void changeStatus(Claim c, ClaimStatus next, int byUser, String reason,
                             ReportStatus reportAfter) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                setStatus(con, c.getId(), next, byUser, reason);
                addHistory(con, c.getId(), byUser, c.getStatus(), next, reason);
                if (reportAfter != null) {
                    setReportStatus(con, c.getFoundReportId(), reportAfter);
                }
                con.commit();
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        }
    }
//approve 1 claim reject the others 
    public List<Claim> approve(Claim c, int reviewerId, String reason) throws SQLException {
      try (Connection con = DBConnection.getConnection()) {
          // Start a transaction. Nothing will be saved until commit() is called.
          con.setAutoCommit(false); 
          try {
              // 1. Approve the winning claim (updates status to APPROVED, saves reviewer and reason)
              setStatus(con, c.getId(), ClaimStatus.APPROVED, reviewerId, reason);

              // 2. Log this approval in the claim_history audit table
              addHistory(con, c.getId(), reviewerId, c.getStatus(), ClaimStatus.APPROVED, reason);

              // 3. Mark the actual found item report as CLAIMED so it stops showing in the public gallery
              setReportStatus(con, c.getFoundReportId(), ReportStatus.CLAIMED);

              // 4. Find ALL other claims on this exact same item that are still active 
              // (ignoring the one we just approved using c.claim_id <> ?)
              List<Claim> others = queryClaims(con, SELECT_BASE
                      + " WHERE c.found_report_id = ? AND c.claim_id <> ? "
                      + "AND c.status IN ('PENDING','UNDER_REVIEW','ESCALATED')",
                      c.getFoundReportId(), c.getId());

              // 5. Reject every other active claim because the item is now officially claimed
              String why = "Another claim for this item was approved.";
              for (Claim o : others) {
                  setStatus(con, o.getId(), ClaimStatus.REJECTED, reviewerId, why);
                  markAutoRejected(con, o.getId()); // Flag it so we know the system rejected it, not the finder
                  addHistory(con, o.getId(), null, o.getStatus(), ClaimStatus.REJECTED, why); // null user = system action
              }

              // 6. Save ALL the changes above to the database at once
              con.commit();

              // Return the list of claims we just rejected (so the UI can tell the finder)
              return others;
          } catch (SQLException e) {
              // If ANY step above failed (DB crash, connection lost), undo EVERYTHING
              con.rollback();
              throw e; // Pass the error up so the UI can show an alert
          }
      }
  }
    
    
        // claimant sends an auto-rejected claim to the admin; false means it was no longer eligible
    public boolean escalate(Claim c, int claimantId, String reason) throws SQLException {
        String sql = "UPDATE claims SET status = 'ESCALATED', appeal_reason = ?, appeal_date = NOW(), "
                + "escalation_reason = 'AUTO_REJECTED' "
                + "WHERE claim_id = ? AND status = 'REJECTED' AND auto_rejected = 1 AND appeal_reason IS NULL "
                + "AND (SELECT status FROM item_reports WHERE report_id = claims.found_report_id) = 'CLAIMED'";
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                int rows;
                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setString(1, reason);
                    ps.setInt(2, c.getId());
                    rows = ps.executeUpdate();
                }
                if (rows == 1) {
                    addHistory(con, c.getId(), claimantId, ClaimStatus.REJECTED, ClaimStatus.ESCALATED, reason);
                }
                con.commit();
                return rows == 1;
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        }
    }
    
    
    
     public List<Claim> findEscalated() throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return queryClaims(con, SELECT_BASE + " WHERE c.status = 'ESCALATED' ORDER BY c.updated_at");
        }
    }

    // admin approves an escalated claim:
    //  - any other approved claim on the item is overridden
    //  - other escalated claims are closed as final
    //  - other pending claims are auto-rejected
    // returns the other claims as they were BEFORE the change, so the service can notify them
    public List<Claim> approveEscalated(Claim c, int adminId, String reason) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                setStatus(con, c.getId(), ClaimStatus.APPROVED, adminId, reason);
                clearAutoRejected(con, c.getId());
                addHistory(con, c.getId(), adminId, c.getStatus(), ClaimStatus.APPROVED, reason);
                setReportStatus(con, c.getFoundReportId(), ReportStatus.CLAIMED);

                List<Claim> others = queryClaims(con, SELECT_BASE
                        + " WHERE c.found_report_id = ? AND c.claim_id <> ? "
                        + "AND c.status IN ('PENDING','UNDER_REVIEW','APPROVED','ESCALATED')",
                        c.getFoundReportId(), c.getId());
                for (Claim o : others) {
                    boolean stillOpen = o.getStatus() == ClaimStatus.PENDING
                            || o.getStatus() == ClaimStatus.UNDER_REVIEW;
                    String why;
                    if (o.getStatus() == ClaimStatus.APPROVED) {
                        why = "Overridden by the admin after an escalated claim was reviewed.";
                    } else if (o.getStatus() == ClaimStatus.ESCALATED) {
                        why = "The admin approved another claim for this item.";
                    } else {
                        why = "Another claim for this item was approved.";
                    }
                    setStatus(con, o.getId(), ClaimStatus.REJECTED, adminId, why);
                    if (stillOpen) {
                        markAutoRejected(con, o.getId());      // never reviewed: may escalate later
                    } else {
                        clearAutoRejected(con, o.getId());     // an admin decided: final
                    }
                    addHistory(con, o.getId(), stillOpen ? null : adminId, o.getStatus(), ClaimStatus.REJECTED, why);
                }
                con.commit();
                return others;
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        }
    }

    // admin rejects an escalated claim; it is final, so it can never be escalated again
    public void rejectEscalated(Claim c, int adminId, String reason) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                setStatus(con, c.getId(), ClaimStatus.REJECTED, adminId, reason);
                clearAutoRejected(con, c.getId());
                addHistory(con, c.getId(), adminId, c.getStatus(), ClaimStatus.REJECTED, reason);
                con.commit();
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        }
    }
    
        // true while any claim on this found item is still alive
    public boolean hasActiveClaim(int foundReportId) throws SQLException {
        String sql = "SELECT 1 FROM claims WHERE found_report_id = ? "
                + "AND status IN ('PENDING','UNDER_REVIEW','APPROVED','ESCALATED') LIMIT 1";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, foundReportId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    // true when any claim, in any status, points at this report (as the found item or as the linked lost report)
    public boolean hasAnyClaim(int reportId) throws SQLException {
        String sql = "SELECT 1 FROM claims WHERE found_report_id = ? OR lost_report_id = ? LIMIT 1";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, reportId);
            ps.setInt(2, reportId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }
    
    // ---------- private helpers ----------

    private void setStatus(Connection con, int claimId, ClaimStatus next, int userId, String reason)
            throws SQLException {

        // Is the new status a final decision? (APPROVED or REJECTED)
        boolean decision = next == ClaimStatus.APPROVED || next == ClaimStatus.REJECTED;

        if (decision) {
            // If yes, save the status PLUS the reviewer, reason, and timestamp.
            String sql = "UPDATE claims SET status = ?, reviewer_id = ?, decision_reason = ?, "
                    + "decision_date = NOW() WHERE claim_id = ?";
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setString(1, next.name());   // e.g., "APPROVED"
                ps.setInt(2, userId);           // Admin or Finder who made the call
                ps.setString(3, reason);        // e.g., "Answer matched perfectly"
                ps.setInt(4, claimId);          // Which claim to update
                ps.executeUpdate();
            }
        } else {
            // If no, it's just a normal status change (e.g., "UNDER_REVIEW" or "WITHDRAWN").
            // We ONLY update the status. Reviewer/reason/date remain NULL.
            String sql = "UPDATE claims SET status = ? WHERE claim_id = ?";
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setString(1, next.name());
                ps.setInt(2, claimId);
                ps.executeUpdate();
            }
        }
    }

    private void markAutoRejected(Connection con, int claimId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("UPDATE claims SET auto_rejected = 1 WHERE claim_id = ?")) {
            ps.setInt(1, claimId);
            ps.executeUpdate();
        }
    }

    private void setReportStatus(Connection con, int reportId, ReportStatus status) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("UPDATE item_reports SET status = ? WHERE report_id = ?")) {
            ps.setString(1, status.name());
            ps.setInt(2, reportId);
            ps.executeUpdate();
        }
    }

    private void addHistory(Connection con, int claimId, Integer userId, ClaimStatus oldStatus,
                            ClaimStatus newStatus, String reason) throws SQLException {
        String sql = "INSERT INTO claim_history (claim_id, changed_by, old_status, new_status, reason) "
                + "VALUES (?,?,?,?,?)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, claimId);
            ps.setObject(2, userId);
            ps.setString(3, oldStatus == null ? null : oldStatus.name());
            ps.setString(4, newStatus.name());
            ps.setString(5, reason);
            ps.executeUpdate();
        }
    }
    private void clearAutoRejected(Connection con, int claimId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("UPDATE claims SET auto_rejected = 0 WHERE claim_id = ?")) {
            ps.setInt(1, claimId);
            ps.executeUpdate();
        }
    }

    private List<Claim> queryClaims(Connection con, String sql, Object... params)
            //Object... params — This is varargs (variable arguments). It means you can pass any number of parameters (zero, one, or many) of any type. Inside the method, params acts like an array (Object[]). It's used to fill in the ? placeholders safely.
            throws SQLException {
        List<Claim> list = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
        }
        return list;
    }

    // the people with a claim in progress on this found item; they must be told when it is removed
    public List<Integer> activeClaimantIds(int foundReportId) throws SQLException {
        String sql = "SELECT DISTINCT claimant_id FROM claims WHERE found_report_id = ? "
                + "AND status IN ('PENDING','UNDER_REVIEW','APPROVED','ESCALATED')";
        List<Integer> ids = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, foundReportId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ids.add(rs.getInt(1));
                }
            }
        }
        return ids;
    }
    
    private Claim map(ResultSet rs) throws SQLException {
        Claim c = new Claim();
        c.setId(rs.getInt("claim_id"));
        c.setFoundReportId(rs.getInt("found_report_id"));
        c.setClaimantId(rs.getInt("claimant_id"));
        c.setLostReportId(rs.getObject("lost_report_id", Integer.class));
        c.setVerificationQuestion(rs.getString("verification_question"));
        c.setVerificationAnswer(rs.getString("verification_answer"));
        c.setOwnershipExplanation(rs.getString("ownership_explanation"));
        c.setIdentifyingDetails(rs.getString("identifying_details"));
        c.setStatus(ClaimStatus.valueOf(rs.getString("status")));
        c.setReviewerId(rs.getObject("reviewer_id", Integer.class));
        c.setDecisionReason(rs.getString("decision_reason"));
        Timestamp decided = rs.getTimestamp("decision_date");
        if (decided != null) c.setDecisionDate(decided.toLocalDateTime());
        c.setAutoRejected(rs.getBoolean("auto_rejected"));
        Timestamp created = rs.getTimestamp("created_at");
        if (created != null) c.setCreatedAt(created.toLocalDateTime());
        c.setFoundReportTitle(rs.getString("report_title"));
        c.setFinderId(rs.getInt("finder_id"));
        c.setReportStatus(ReportStatus.valueOf(rs.getString("report_status")));
        c.setAppealReason(rs.getString("appeal_reason"));
        c.setClaimantName(rs.getString("claimant_name"));
        c.setFinderName(rs.getString("finder_name"));
        return c;
    }
}