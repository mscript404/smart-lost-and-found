package lostfound.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lostfound.model.MatchResult;

public class MatchDao {

    public Set<Integer> dismissedFoundIds(int lostId) throws SQLException {
        String sql = "SELECT found_report_id FROM match_results "
                + "WHERE lost_report_id = ? AND user_decision = 'NOT_A_MATCH'";
        Set<Integer> ids = new HashSet<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, lostId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ids.add(rs.getInt(1));
                }
            }
        }
        return ids;
    }
    
    // the found-report ids this lost report has already been matched against; used by JSON export
    public Set<Integer> matchedFoundIds(int lostId) throws SQLException {
        String sql = "SELECT found_report_id FROM match_results WHERE lost_report_id = ?";
        Set<Integer> ids = new HashSet<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, lostId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ids.add(rs.getInt(1));
                }
            }
        }
        return ids;
    }

    public void saveAll(int lostId, List<MatchResult> results) throws SQLException {
        String sql = "INSERT INTO match_results (lost_report_id, found_report_id, score, breakdown_json) "
                + "VALUES (?,?,?,?) "
                + "ON DUPLICATE KEY UPDATE score = VALUES(score), "
                + "breakdown_json = VALUES(breakdown_json), computed_at = NOW()";
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                for (MatchResult m : results) {
                    ps.setInt(1, lostId);
                    ps.setInt(2, m.getFound().getId());
                    ps.setDouble(3, m.getScore());
                    ps.setString(4, m.getBreakdownJson());
                    ps.addBatch();
                }
                ps.executeBatch();
                con.commit();
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        }
    }

    public void dismiss(int lostId, int foundId) throws SQLException {
        String sql = "INSERT INTO match_results (lost_report_id, found_report_id, score, user_decision) "
                + "VALUES (?,?,0,'NOT_A_MATCH') "
                + "ON DUPLICATE KEY UPDATE user_decision = 'NOT_A_MATCH'";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, lostId);
            ps.setInt(2, foundId);
            ps.executeUpdate();
        }
    }
    // removes the saved scores of a report that changed; "not a match" choices are kept
    public void clearScores(int reportId) throws SQLException {
        String sql = "DELETE FROM match_results WHERE (lost_report_id = ? OR found_report_id = ?) "
                + "AND user_decision = 'NONE'";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, reportId);
            ps.setInt(2, reportId);
            ps.executeUpdate();
        }
    }
}