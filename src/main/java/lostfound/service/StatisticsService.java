package lostfound.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import lostfound.app.Session;
import lostfound.dao.StatisticsDao;
import lostfound.exception.AppException;
import lostfound.model.Report;
import lostfound.model.ReportStatus;
import lostfound.model.StatsFilter;
import lostfound.model.StatsSnapshot;
import lostfound.model.User;

public class StatisticsService {
    private final StatisticsDao dao = new StatisticsDao();

    // the permission rule: a normal user always gets their own numbers, whatever was requested
    public StatsFilter prepare(StatsFilter requested) {
        User me = Session.get().getUser();
        StatsFilter f = new StatsFilter();
        f.from = requested.from;
        f.to = requested.to;
        f.categoryId = requested.categoryId;
        f.status = requested.status;
        f.userId = me.isAdmin() ? requested.userId : Integer.valueOf(me.getId());
        return f;
    }

    public void loadCounts(StatsFilter f, StatsSnapshot s) {
        try {
            s.setLostReports(dao.countReports(f, Report.LOST, null));
            s.setFoundReports(dao.countReports(f, Report.FOUND, null));
            s.setReturnedItems(dao.countReports(f, Report.FOUND, ReportStatus.RETURNED.name()));
            s.setOpenClaims(dao.countOpenClaims(f));
        } catch (SQLException e) {
            throw new AppException("Could not load the statistics.");
        }
    }

    public void loadCategories(StatsFilter f, StatsSnapshot s) {
        try {
            s.getReportsByCategory().putAll(dao.reportsByCategory(f));
        } catch (SQLException e) {
            throw new AppException("Could not load the category statistics.");
        }
    }

    public void loadTimeline(StatsFilter f, StatsSnapshot s) {
        try {
            s.getReportsPerDay().putAll(dao.reportsPerDay(f));
        } catch (SQLException e) {
            throw new AppException("Could not load the reports over time.");
        }
    }

    public void loadOutcomes(StatsFilter f, StatsSnapshot s) {
        try {
            s.getClaimOutcomes().putAll(dao.claimOutcomes(f));
        } catch (SQLException e) {
            throw new AppException("Could not load the claim outcomes.");
        }
    }

    // return rate = returned found items / all found items
    public void finish(StatsSnapshot s) {
        double rate = s.getFoundReports() == 0 ? 0 : (double) s.getReturnedItems() / s.getFoundReports();
        s.setReturnRate(rate);
    }

    // writes the numbers to exports/statistics-<time>.csv and returns the file
    public Path exportCsv(StatsSnapshot s) {
        try {
            Path dir = Paths.get("exports");
            Files.createDirectories(dir);
            String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
            Path file = dir.resolve("statistics-" + stamp + ".csv");

            List<String> lines = new ArrayList<>();
            lines.add("Section,Name,Value");
            lines.add("Totals,Lost reports," + s.getLostReports());
            lines.add("Totals,Found reports," + s.getFoundReports());
            lines.add("Totals,Open claims," + s.getOpenClaims());
            lines.add("Totals,Returned items," + s.getReturnedItems());
            lines.add("Totals,Return rate," + String.format(Locale.ROOT, "%.1f%%", s.getReturnRate() * 100));
            for (Map.Entry<String, Integer> e : s.getReportsByCategory().entrySet()) {
                lines.add("Reports by category," + csv(e.getKey()) + "," + e.getValue());
            }
            for (Map.Entry<LocalDate, Integer> e : s.getReportsPerDay().entrySet()) {
                lines.add("Reports per day," + e.getKey() + "," + e.getValue());
            }
            for (Map.Entry<String, Integer> e : s.getClaimOutcomes().entrySet()) {
                lines.add("Claim outcomes," + csv(e.getKey()) + "," + e.getValue());
            }
            Files.write(file, lines, StandardCharsets.UTF_8);
            return file;
        } catch (IOException e) {
            throw new AppException("Could not write the CSV file.");
        }
    }

    // quotes a value when it contains a comma or a quote
    private String csv(String value) {
        if (value.contains(",") || value.contains("\"")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}