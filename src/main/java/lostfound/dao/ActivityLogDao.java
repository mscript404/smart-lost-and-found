package lostfound.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class ActivityLogDao {

    public void insert(int userId, Integer reportId, Integer claimId, String action, String details)
            throws SQLException {
        String sql = "INSERT INTO activity_log (user_id, report_id, claim_id, action, details) VALUES (?,?,?,?,?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setObject(2, reportId);
            ps.setObject(3, claimId);
            ps.setString(4, action);
            ps.setString(5, details);
            ps.executeUpdate();
        }
    }
}