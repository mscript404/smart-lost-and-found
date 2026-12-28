package lostfound.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import lostfound.model.Category;
import lostfound.model.FoundReport;
import lostfound.model.LostReport;
import lostfound.model.Report;
import lostfound.model.ReportFilter;
import lostfound.model.ReportStatus;

public class ReportDao {

    public int insert(Report r) throws SQLException {
        String sql = "INSERT INTO item_reports (report_type, user_id, category_id, title, description, "
                + "color, brand, distinguishing_features, location_description, event_date, photo_path, "
                + "status, verification_question, verification_answer) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
        try (Connection con = DBConnection.getConnection();
            PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, r.getType());
            ps.setInt(2, r.getUserId());
            ps.setInt(3, r.getCategory().getId());
            ps.setString(4, r.getTitle());
            ps.setString(5, r.getDescription());
            ps.setString(6, r.getColor());
            ps.setString(7, r.getBrand());
            ps.setString(8, r.getDistinguishingFeatures());
            ps.setString(9, r.getLocationDescription());
            ps.setObject(10, r.getEventDate());
            ps.setString(11, r.getPhotoPath());
            ps.setString(12, r.getStatus().name());
            
            if (r instanceof FoundReport) {
                FoundReport f = (FoundReport) r;
                ps.setString(13, f.getVerificationQuestion());
                ps.setString(14, f.getVerificationAnswer());
            } else {
                ps.setNull(13, Types.VARCHAR);
                ps.setNull(14, Types.VARCHAR);
            }
            ps.executeUpdate();                              // run the INSERT against the DB
            try (ResultSet keys = ps.getGeneratedKeys()) {   // ask DB for the auto-generated ID
                if (keys.next()) return keys.getInt(1);      // next() = if true there is a row vice versa; getInt(1) = read column 1 (the ID)
            return 0;                                        // no ID came back -> fallback value
           }
        }
    }

    // updates an OPEN report of this owner; false means nothing changed (not found, not open, not the owner)
    public boolean update(Report r) throws SQLException {
        String sql = "UPDATE item_reports SET category_id = ?, title = ?, description = ?, color = ?, brand = ?, "
                + "distinguishing_features = ?, location_description = ?, event_date = ?, photo_path = ?, "
                + "verification_question = ?, verification_answer = ? "
                + "WHERE report_id = ? AND user_id = ? AND status = 'OPEN'";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, r.getCategory().getId());
            ps.setString(2, r.getTitle());
            ps.setString(3, r.getDescription());
            ps.setString(4, r.getColor());
            ps.setString(5, r.getBrand());
            ps.setString(6, r.getDistinguishingFeatures());
            ps.setString(7, r.getLocationDescription());
            ps.setObject(8, r.getEventDate());
            ps.setString(9, r.getPhotoPath());
            if (r instanceof FoundReport) {
                FoundReport f = (FoundReport) r;
                ps.setString(10, f.getVerificationQuestion());
                ps.setString(11, f.getVerificationAnswer());
            } else {
                ps.setNull(10, Types.VARCHAR);
                ps.setNull(11, Types.VARCHAR);
            }
            ps.setInt(12, r.getId());
            ps.setInt(13, r.getUserId());
            return ps.executeUpdate() == 1;
        }
    }

    // changes the status only if it still is what we expect
    public boolean updateStatus(int reportId, ReportStatus from, ReportStatus to) throws SQLException {
        String sql = "UPDATE item_reports SET status = ? WHERE report_id = ? AND status = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, to.name());
            ps.setInt(2, reportId);
            ps.setString(3, from.name());
            return ps.executeUpdate() == 1;
        }
    }

    // hard delete: works only while the report is OPEN and no claim ever pointed at it
    public boolean delete(int reportId) throws SQLException {
        String sql = "DELETE FROM item_reports WHERE report_id = ? AND status = 'OPEN' "
                + "AND NOT EXISTS (SELECT 1 FROM claims WHERE found_report_id = ? OR lost_report_id = ?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, reportId);
            ps.setInt(2, reportId);
            ps.setInt(3, reportId);
            return ps.executeUpdate() == 1;
        }
    }

        public List<Report> search(ReportFilter f) throws SQLException {
            // Base query: reports joined with their category.
            // "WHERE 1=1" is always true, so every optional filter below can just append "AND ..."
            StringBuilder sql = new StringBuilder(
                    "SELECT r.report_id, r.report_type, r.user_id, r.title, r.description, r.color, r.brand, "
                    + "r.distinguishing_features, r.location_description, r.event_date, r.photo_path, "
                    + "r.status, r.created_at, r.updated_at, "
                    + "c.category_id, c.name AS category_name, c.description AS category_description, "
                    + "c.priority, c.retention_days "
                    + "FROM item_reports r JOIN categories c ON r.category_id = c.category_id "
                    + "WHERE 1=1");
            // Holds the values for each "?" — order must match the order clauses are appended
            List<Object> params = new ArrayList<>();

            // Exact-match filter: report type (lost/found)
            if (f.type != null) {
                sql.append(" AND r.report_type = ?");
                params.add(f.type);
            }
            // Exact-match filter: owner's user id
            if (f.userId != null) {
                sql.append(" AND r.user_id = ?");
                params.add(f.userId);
            }
            // Exact-match filter: category
            if (f.categoryId != null) {
                sql.append(" AND r.category_id = ?");
                params.add(f.categoryId);
            }
            // Exact-match filter: status — stored as a string, so enum -> name()
            if (f.status != null) {
                sql.append(" AND r.status = ?");
                params.add(f.status.name());
            }
            // Keyword search across 3 columns; %word% = "contains word anywhere"
            if (f.keyword != null && !f.keyword.isBlank()) {
                sql.append(" AND (r.title LIKE ? OR r.description LIKE ? OR r.distinguishing_features LIKE ?)");
                String like = "%" + f.keyword.trim() + "%";
                params.add(like); // same value added 3x: one per "?"
                params.add(like);
                params.add(like);
            }
            // Partial-match filter: color
            if (f.color != null && !f.color.isBlank()) {
                sql.append(" AND r.color LIKE ?");
                params.add("%" + f.color.trim() + "%");
            }
            // Partial-match filter: location description
            if (f.location != null && !f.location.isBlank()) {
                sql.append(" AND r.location_description LIKE ?");
                params.add("%" + f.location.trim() + "%");
            }
            // Date range — lower bound (event date on or after)
            if (f.from != null) {
                sql.append(" AND r.event_date >= ?");
                params.add(f.from);
            }
            // Date range — upper bound (event date on or before)
            if (f.to != null) {
                sql.append(" AND r.event_date <= ?");
                params.add(f.to);
            }
            // Newest reports first
            sql.append(" ORDER BY r.created_at DESC");

            List<Report> list = new ArrayList<>();

            try (Connection con = DBConnection.getConnection();// open DB connection
                 PreparedStatement ps = con.prepareStatement(sql.toString())) { // prepare SQL (not run yet)

                for (int i = 0; i < params.size(); i++) {
                    ps.setObject(i + 1, params.get(i));// fill each "?" (1-based) with its value
                }

                try (ResultSet rs = ps.executeQuery()) {// run the SELECT, get rows
                    while (rs.next()) {// for each row...
                        list.add(map(rs));// ...turn it into a Report and add it
                    }
                }
            }
            return list;
        }
    
    public Report findById(int id) throws SQLException {
        // SQL includes verification fields, which aren't usually needed in lists/searches
        String sql = "SELECT r.report_id, r.report_type, r.user_id, r.title, r.description, r.color, r.brand, "
                + "r.distinguishing_features, r.location_description, r.event_date, r.photo_path, "
                + "r.status, r.created_at, r.updated_at, r.verification_question, r.verification_answer, "
                + "c.category_id, c.name AS category_name, c.description AS category_description, "
                + "c.priority, c.retention_days "
                + "FROM item_reports r JOIN categories c ON r.category_id = c.category_id "
                + "WHERE r.report_id = ?"; // Fetch exactly one report by ID

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, id); // Bind the ID to the "?" placeholder

            try (ResultSet rs = ps.executeQuery()) {
                // If no row exists with this ID, return null (report not found)
                if (!rs.next()) return null;

                // Convert the row into a LostReport or FoundReport using the standard map method
                Report r = map(rs);

                // If it's a FoundReport, manually attach the verification question and answer.
                // (The map method doesn't do this because it's generic for both types).
                if (r instanceof FoundReport) {
                    FoundReport f = (FoundReport) r;
                    f.setVerificationQuestion(rs.getString("verification_question"));
                    f.setVerificationAnswer(rs.getString("verification_answer"));
                }

                return r; // Return the fully populated object
            }
        }
    }
    
        // admin delete: removes the report and everything that hangs on it, all or nothing
    public void deleteWithClaims(int reportId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                String claimsOnThisItem = "(SELECT claim_id FROM claims WHERE found_report_id = ?)";
                run(con, "DELETE FROM claim_history WHERE claim_id IN " + claimsOnThisItem, reportId);
                run(con, "DELETE FROM pickup_slots WHERE claim_id IN " + claimsOnThisItem, reportId);
                run(con, "DELETE FROM claims WHERE found_report_id = ?", reportId);
                // claims that only used this report as their linked lost report stay, without the link
                run(con, "UPDATE claims SET lost_report_id = NULL WHERE lost_report_id = ?", reportId);
                int rows = run(con, "DELETE FROM item_reports WHERE report_id = ?", reportId);
                if (rows != 1) throw new SQLException("Report " + reportId + " no longer exists.");
                con.commit();
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        }
    }

    private int run(Connection con, String sql, int id) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate();
        }
    }
    
    private Report map(ResultSet rs) throws SQLException {
        Report r = rs.getString("report_type").equals(Report.LOST) ? new LostReport() : new FoundReport();
        r.setId(rs.getInt("report_id"));
        r.setUserId(rs.getInt("user_id"));
        r.setCategory(new Category(
                rs.getInt("category_id"),
                rs.getString("category_name"),
                rs.getString("category_description"),
                rs.getString("priority"),
                rs.getInt("retention_days")));
        r.setTitle(rs.getString("title"));
        r.setDescription(rs.getString("description"));
        r.setColor(rs.getString("color"));
        r.setBrand(rs.getString("brand"));
        r.setDistinguishingFeatures(rs.getString("distinguishing_features"));
        r.setLocationDescription(rs.getString("location_description"));
        r.setEventDate(rs.getDate("event_date").toLocalDate());
        r.setPhotoPath(rs.getString("photo_path"));
        r.setStatus(ReportStatus.valueOf(rs.getString("status")));
        Timestamp created = rs.getTimestamp("created_at");
        if (created != null) r.setCreatedAt(created.toLocalDateTime());
        Timestamp updated = rs.getTimestamp("updated_at");
        if (updated != null) r.setUpdatedAt(updated.toLocalDateTime());
        return r;
    }
}