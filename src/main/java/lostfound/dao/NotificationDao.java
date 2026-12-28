package lostfound.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import lostfound.model.Notification;

public class NotificationDao {

    public void insert(int userId, String type, String message, Integer reportId, Integer claimId) throws SQLException {
    String sql = "INSERT INTO notifications (user_id, type, message, related_report_id, related_claim_id) "
            + "VALUES (?,?,?,?,?)";
    try (Connection con = DBConnection.getConnection();
         PreparedStatement ps = con.prepareStatement(sql)) {
        ps.setInt(1, userId);
        ps.setString(2, type);
        ps.setString(3, message);
        ps.setObject(4, reportId);
        ps.setObject(5, claimId);
        ps.executeUpdate();
    }
}

    public List<Notification> findByUser(int userId) throws SQLException {
        String sql = "SELECT notification_id, type, message, related_report_id, related_claim_id, "
                + "is_read, created_at FROM notifications WHERE user_id = ? "
                + "ORDER BY created_at DESC, notification_id DESC LIMIT 100";
        List<Notification> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Notification n = new Notification();
                    n.setId(rs.getInt("notification_id"));
                    n.setType(rs.getString("type"));
                    n.setMessage(rs.getString("message"));
                    n.setRelatedReportId(rs.getObject("related_report_id", Integer.class));
                    n.setRelatedClaimId(rs.getObject("related_claim_id", Integer.class));
                    n.setRead(rs.getBoolean("is_read"));
                    Timestamp t = rs.getTimestamp("created_at");
                    if (t != null) n.setCreatedAt(t.toLocalDateTime());
                    list.add(n);
                }
            }
        }
        return list;
    }

    public int countUnread(int userId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM notifications WHERE user_id = ? AND is_read = 0";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    public void markRead(int notificationId, int userId) throws SQLException {
        String sql = "UPDATE notifications SET is_read = 1 WHERE notification_id = ? AND user_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, notificationId);
            ps.setInt(2, userId);
            ps.executeUpdate();
        }
    }

    public void markAllRead(int userId) throws SQLException {
        String sql = "UPDATE notifications SET is_read = 1 WHERE user_id = ? AND is_read = 0";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.executeUpdate();
        }
    }
    
    public void insertForReport(int userId, String type, String message, int reportId) throws SQLException {
    String sql = "INSERT INTO notifications (user_id, type, message, related_report_id) VALUES (?,?,?,?)";
    try (Connection con = DBConnection.getConnection();
         PreparedStatement ps = con.prepareStatement(sql)) {
        ps.setInt(1, userId);
        ps.setString(2, type);
        ps.setString(3, message);
        ps.setInt(4, reportId);
        ps.executeUpdate();
    }
}
}