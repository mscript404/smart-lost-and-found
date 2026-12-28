package lostfound.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lostfound.model.StatsFilter;

public class StatisticsDao {

    public int countReports(StatsFilter f, String type, String status) throws SQLException {
        List<Object> params = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM item_reports r WHERE 1=1");
        sql.append(reportWhere(f, params));
        if (type != null) {
            sql.append(" AND r.report_type = ?");
            params.add(type);
        }
        if (status != null) {
            sql.append(" AND r.status = ?");
            params.add(status);
        }
        return scalar(sql.toString(), params);
    }

    public int countOpenClaims(StatsFilter f) throws SQLException {
        List<Object> params = new ArrayList<>();
        String sql = "SELECT COUNT(*) FROM claims c JOIN item_reports r ON c.found_report_id = r.report_id "
                + "WHERE c.status IN ('PENDING','UNDER_REVIEW','APPROVED','ESCALATED')" + claimWhere(f, params);
        return scalar(sql, params);
    }

    public Map<String, Integer> reportsByCategory(StatsFilter f) throws SQLException {
        List<Object> params = new ArrayList<>();
        String sql = "SELECT c.name, COUNT(*) FROM item_reports r "
                + "JOIN categories c ON r.category_id = c.category_id WHERE 1=1" + reportWhere(f, params)
                + " GROUP BY c.category_id, c.name ORDER BY c.category_id";
        return grouped(sql, params);
    }

    public Map<String, Integer> claimOutcomes(StatsFilter f) throws SQLException {
        List<Object> params = new ArrayList<>();
        String sql = "SELECT c.status, COUNT(*) FROM claims c JOIN item_reports r ON c.found_report_id = r.report_id "
                + "WHERE 1=1" + claimWhere(f, params) + " GROUP BY c.status ORDER BY c.status";
        return grouped(sql, params);
    }

    public Map<LocalDate, Integer> reportsPerDay(StatsFilter f) throws SQLException {
        List<Object> params = new ArrayList<>();
        String sql = "SELECT DATE(r.created_at) AS day, COUNT(*) FROM item_reports r WHERE 1=1"
                + reportWhere(f, params) + " GROUP BY DATE(r.created_at) ORDER BY day";
        Map<LocalDate, Integer> result = new LinkedHashMap<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.put(rs.getDate(1).toLocalDate(), rs.getInt(2));
                }
            }
        }
        return result;
    }

    // ---------- helpers ----------

    // the conditions every report query shares
    private String reportWhere(StatsFilter f, List<Object> params) {
        StringBuilder w = new StringBuilder();
        if (f.userId != null) {
            w.append(" AND r.user_id = ?");
            params.add(f.userId);
        }
        if (f.categoryId != null) {
            w.append(" AND r.category_id = ?");
            params.add(f.categoryId);
        }
        if (f.status != null) {
            w.append(" AND r.status = ?");
            params.add(f.status.name());
        }
        if (f.from != null) {
            w.append(" AND DATE(r.created_at) >= ?");
            params.add(f.from);
        }
        if (f.to != null) {
            w.append(" AND DATE(r.created_at) <= ?");
            params.add(f.to);
        }
        return w.toString();
    }

    // the conditions every claim query shares ("mine" = claims I made or claims on my found items)
    private String claimWhere(StatsFilter f, List<Object> params) {
        StringBuilder w = new StringBuilder();
        if (f.userId != null) {
            w.append(" AND (c.claimant_id = ? OR r.user_id = ?)");
            params.add(f.userId);
            params.add(f.userId);
        }
        if (f.categoryId != null) {
            w.append(" AND r.category_id = ?");
            params.add(f.categoryId);
        }
        if (f.from != null) {
            w.append(" AND DATE(c.created_at) >= ?");
            params.add(f.from);
        }
        if (f.to != null) {
            w.append(" AND DATE(c.created_at) <= ?");
            params.add(f.to);
        }
        return w.toString();
    }

    private int scalar(String sql, List<Object> params) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    private Map<String, Integer> grouped(String sql, List<Object> params) throws SQLException {
        Map<String, Integer> result = new LinkedHashMap<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.put(rs.getString(1), rs.getInt(2));
                }
            }
        }
        return result;
    }

    private void bind(PreparedStatement ps, List<Object> params) throws SQLException {
        for (int i = 0; i < params.size(); i++) {
            ps.setObject(i + 1, params.get(i));
        }
    }
}