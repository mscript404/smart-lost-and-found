package lostfound.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ScheduledDao {

    // ---------- D5: claims stuck in PENDING/UNDER_REVIEW ----------

    // claims the finder has not touched for at least `days` days; count from created_at, never updated_at
    public List<Integer> idleClaims(int days) throws SQLException {
        String sql = "SELECT claim_id FROM claims "
                + "WHERE status IN ('PENDING','UNDER_REVIEW') "
                + "AND created_at < NOW() - INTERVAL ? DAY";
        return ints(sql, days);
    }

    // ---------- D10: booked pickups that were never confirmed ----------

    // booked slots whose start time was more than `hours` hours ago and are still BOOKED
    public List<Integer> staleBookedSlots(int hours) throws SQLException {
        String sql = "SELECT slot_id FROM pickup_slots "
                + "WHERE status = 'BOOKED' "
                + "AND slot_start < NOW() - INTERVAL ? HOUR";
        return ints(sql, hours);
    }

    // ---------- reminders ----------

    // booked slots starting within the next `hours` hours whose claim has not had a reminder yet
    public List<Integer> upcomingSlotsNeedingReminder(int hours) throws SQLException {
        String sql = "SELECT s.slot_id FROM pickup_slots s "
                + "JOIN claims c ON s.claim_id = c.claim_id "
                + "WHERE s.status = 'BOOKED' "
                + "AND c.status = 'APPROVED' "
                + "AND c.reminder_sent = 0 "
                + "AND s.slot_start BETWEEN NOW() AND NOW() + INTERVAL ? HOUR";
        return ints(sql, hours);
    }

    public void markReminderSent(int claimId) throws SQLException {
        String sql = "UPDATE claims SET reminder_sent = 1 WHERE claim_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, claimId);
            ps.executeUpdate();
        }
    }

    public int claimIdForSlot(int slotId) throws SQLException {
        String sql = "SELECT claim_id FROM pickup_slots WHERE slot_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, slotId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : -1;
            }
        }
    }
    
    public List<Integer> unbookedApprovedClaims(int days) throws SQLException {
        String sql = "SELECT c.claim_id FROM claims c "
                + "WHERE c.status = 'APPROVED' "
                + "AND c.updated_at < NOW() - INTERVAL ? DAY "
                + "AND NOT EXISTS (SELECT 1 FROM pickup_slots s "
                + "WHERE s.claim_id = c.claim_id AND s.status = 'BOOKED')";
        return ints(sql, days);
    }

    // ---------- category expiry ----------

    // OPEN reports with no active claim, whose age has passed the category's retention_days;
    // D11 says inactivity counts from created_at, never updated_at
    public List<Integer> expiredReportIds() throws SQLException {
        String sql = "SELECT r.report_id FROM item_reports r "
                + "JOIN categories c ON r.category_id = c.category_id "
                + "WHERE r.status = 'OPEN' "
                + "AND r.created_at < NOW() - INTERVAL c.retention_days DAY "
                + "AND NOT EXISTS ("
                + "    SELECT 1 FROM claims cl "
                + "    WHERE cl.found_report_id = r.report_id "
                + "    AND cl.status IN ('PENDING','UNDER_REVIEW','APPROVED','ESCALATED')"
                + ")";
        List<Integer> ids = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) ids.add(rs.getInt(1));
        }
        return ids;
    }

    public void setReportStatus(int reportId, String status) throws SQLException {
        String sql = "UPDATE item_reports SET status = ? WHERE report_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setInt(2, reportId);
            ps.executeUpdate();
        }
    }

    public void setExpiryWarned(int reportId) throws SQLException {
        String sql = "UPDATE item_reports SET expiry_warned = 1 WHERE report_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, reportId);
            ps.executeUpdate();
        }
    }

    // reports that will expire within `days` days and were not warned yet
    public List<Integer> reportsNeedingExpiryWarning(int days) throws SQLException {
        String sql = "SELECT r.report_id FROM item_reports r "
                + "JOIN categories c ON r.category_id = c.category_id "
                + "WHERE r.status = 'OPEN' AND r.expiry_warned = 0 "
                + "AND r.created_at >= NOW() - INTERVAL c.retention_days DAY "
                + "AND r.created_at < NOW() - INTERVAL (c.retention_days - ?) DAY "
                + "AND NOT EXISTS ("
                + "    SELECT 1 FROM claims cl "
                + "    WHERE cl.found_report_id = r.report_id "
                + "    AND cl.status IN ('PENDING','UNDER_REVIEW','APPROVED','ESCALATED')"
                + ")";
        return ints(sql, days);
    }

    public int ownerOfReport(int reportId) throws SQLException {
        String sql = "SELECT user_id FROM item_reports WHERE report_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, reportId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : -1;
            }
        }
    }

    public String titleOfReport(int reportId) throws SQLException {
        String sql = "SELECT title FROM item_reports WHERE report_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, reportId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }

    // ---------- helpers ----------

    private List<Integer> ints(String sql, int param) throws SQLException {
        List<Integer> ids = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) ids.add(rs.getInt(1));
            }
        }
        return ids;
    }
}