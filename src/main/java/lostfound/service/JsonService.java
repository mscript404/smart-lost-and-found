package lostfound.service;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonSyntaxException;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lostfound.app.Session;
import lostfound.dao.CategoryDao;
import lostfound.dao.ClaimDao;
import lostfound.dao.MatchDao;
import lostfound.dao.ReportDao;
import lostfound.exception.AppException;
import lostfound.exception.ValidationException;
import lostfound.json.ClaimSummaryDto;
import lostfound.json.ExportFile;
import lostfound.json.ReportDto;
import lostfound.model.Category;
import lostfound.model.Claim;
import lostfound.model.FoundReport;
import lostfound.model.LostReport;
import lostfound.model.Report;
import lostfound.model.ReportFilter;
import lostfound.model.ReportStatus;
import lostfound.util.Validator;
import lostfound.exception.PermissionDeniedException;
public class JsonService {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();
    private final ReportDao reportDao = new ReportDao();
    private final CategoryDao categoryDao = new CategoryDao();
    private final ClaimDao claimDao = new ClaimDao();
    private final MatchDao matchDao = new MatchDao();

    private int me() {
        return Session.get().getUser().getId();
    }

    // ---------- export ----------

    // reads the data to export: a normal user gets only their own reports,
    // and only an admin may ask for every report
    public ExportFile buildExport(boolean allReports) {
        if (allReports && !Session.get().getUser().isAdmin()) {
            throw new PermissionDeniedException("Only an admin can export all reports.");
        }
        try {
            ExportFile file = new ExportFile();
            file.exportedAt = LocalDateTime.now().toString();
            file.reports = new ArrayList<>();
            file.claims = new ArrayList<>();

            ReportFilter filter = new ReportFilter();
            if (!allReports) filter.userId = me();
            for (Report r : reportDao.search(filter)) {
                file.reports.add(toDto(r));
            }

            // claim summaries: claims I made, plus claims on my found items
            for (Claim c : claimDao.findByClaimant(me())) file.claims.add(toDto(c));
            for (Claim c : claimDao.findByFinder(me())) file.claims.add(toDto(c));
            return file;
        } catch (SQLException e) {
            throw new AppException("Could not read the data to export.");
        }
    }

    // writes the export to the file the user chose
    public void writeExport(ExportFile file, Path target) {
        try (Writer w = Files.newBufferedWriter(target, StandardCharsets.UTF_8)) {
            gson.toJson(file, w);
        } catch (IOException e) {
            throw new AppException("Could not write the JSON file.");
        }
    }
    // ---------- import ----------

    // reads a JSON file, validates every record, skips bad ones and duplicates, and saves the rest;
    // returns a short report of what was saved, what was skipped and what was rejected
    public String importReports(Path source) {
        try (Reader reader = Files.newBufferedReader(source, StandardCharsets.UTF_8)) {
            ExportFile file;
            try {
                file = gson.fromJson(reader, ExportFile.class);
            } catch (JsonSyntaxException e) {
                throw new ValidationException("The file is not valid JSON.");
            }
            if (file == null) throw new ValidationException("The file is empty.");
            if (!ExportFile.APP.equals(file.app)) {
                throw new ValidationException("This file was not exported by this app.");
            }
            if (file.version != ExportFile.VERSION) {
                throw new ValidationException("Unsupported file version " + file.version
                        + ". This app reads version " + ExportFile.VERSION + ".");
            }
            if (file.reports == null || file.reports.isEmpty()) {
                return "No reports in the file.";
            }

            List<Category> categories = categoryDao.findAll();
            int saved = 0;
            int duplicates = 0;
            List<String> rejected = new ArrayList<>();

            for (int i = 0; i < file.reports.size(); i++) {
                ReportDto dto = file.reports.get(i);
                String label = "row " + (i + 1) + (dto.title == null ? "" : " (\"" + dto.title + "\")");
                try {
                    Report r = toModel(dto, categories);
                    Validator.validateReport(r);
                    if (isDuplicate(r)) {
                        duplicates++;
                        continue;
                    }
                    reportDao.insert(r);
                    saved++;
                } catch (AppException ex) {
                    rejected.add(label + ": " + ex.getMessage());
                } catch (SQLException ex) {
                    rejected.add(label + ": could not save to the database.");
                }
            }

            StringBuilder out = new StringBuilder();
            out.append("Imported ").append(saved).append(" report(s).");
            if (duplicates > 0) out.append(" Skipped ").append(duplicates).append(" duplicate(s).");
            if (!rejected.isEmpty()) {
                out.append(" Rejected ").append(rejected.size()).append(":");
                for (String line : rejected) out.append("\n  - ").append(line);
            }
            return out.toString();
        } catch (IOException e) {
            throw new AppException("Could not read the JSON file.");
        } catch (SQLException e) {
            throw new AppException("Could not load the categories.");
        }
    }

    // a report is a duplicate when the current user already has one with the same title,
    // category and event date; compared case-insensitively on the title
    private boolean isDuplicate(Report candidate) throws SQLException {
        ReportFilter f = new ReportFilter();
        f.userId = me();
        f.categoryId = candidate.getCategory().getId();
        f.from = candidate.getEventDate();
        f.to = candidate.getEventDate();
        for (Report existing : reportDao.search(f)) {
            if (existing.getTitle().equalsIgnoreCase(candidate.getTitle())
                    && existing.getType().equals(candidate.getType())) {
                return true;
            }
        }
        return false;
    }

    // ---------- mapping: model -> dto ----------

    private ReportDto toDto(Report r) {
        ReportDto d = new ReportDto();
        d.reportId = r.getId();
        d.reportType = r.getType();
        d.title = r.getTitle();
        d.description = r.getDescription();
        d.category = r.getCategory() == null ? null : r.getCategory().getName();
        d.color = r.getColor();
        d.brand = r.getBrand();
        d.distinguishingFeatures = r.getDistinguishingFeatures();
        d.locationDescription = r.getLocationDescription();
        d.eventDate = r.getEventDate() == null ? null : r.getEventDate().format(DATE);
        d.reportStatus = r.getStatus() == null ? null : r.getStatus().name();
        d.createdAt = r.getCreatedAt() == null ? null : r.getCreatedAt().toString();
        // only lost reports carry matches; found reports leave the field null
        if (Report.LOST.equals(r.getType()) && r.getId() > 0) {
            try {
                d.possibleMatchIds = new ArrayList<>(matchDao.matchedFoundIds(r.getId()));
            } catch (SQLException e) {
                d.possibleMatchIds = new ArrayList<>();
            }
        }
        return d;
    }

    private ClaimSummaryDto toDto(Claim c) {
        ClaimSummaryDto d = new ClaimSummaryDto();
        d.claimId = c.getId();
        d.foundReportId = c.getFoundReportId();
        d.claimStatus = c.getStatus() == null ? null : c.getStatus().name();
        d.reportTitle = c.getFoundReportTitle();
        d.claimantName = c.getClaimantName();
        d.finderName = c.getFinderName();
        d.decisionReason = c.getDecisionReason();
        d.decisionDate = c.getDecisionDate() == null ? null : c.getDecisionDate().toString();
        d.createdAt = c.getCreatedAt() == null ? null : c.getCreatedAt().toString();
        return d;
    }

    // ---------- mapping: dto -> model ----------

    // every field is validated; a bad record becomes a ValidationException and is skipped
    private Report toModel(ReportDto d, List<Category> categories) {
        if (d.title == null || d.title.isBlank()) throw new ValidationException("title is missing.");
        if (d.reportType == null) throw new ValidationException("reportType is missing.");
        if (!Report.LOST.equals(d.reportType) && !Report.FOUND.equals(d.reportType)) {
            throw new ValidationException("reportType must be LOST or FOUND.");
        }
        if (d.category == null) throw new ValidationException("category is missing.");
        if (d.eventDate == null) throw new ValidationException("eventDate is missing.");

        Category category = null;
        for (Category c : categories) {
            if (c.getName().equalsIgnoreCase(d.category)) { category = c; break; }
        }
        if (category == null) throw new ValidationException("unknown category \"" + d.category + "\".");

        LocalDate eventDate;
        try {
            eventDate = LocalDate.parse(d.eventDate, DATE);
        } catch (RuntimeException e) {
            throw new ValidationException("eventDate is not a valid date.");
        }
        if (eventDate.isAfter(LocalDate.now())) throw new ValidationException("eventDate is in the future.");

        Report r = Report.FOUND.equals(d.reportType) ? new FoundReport() : new LostReport();
        r.setTitle(d.title.trim());
        r.setCategory(category);
        r.setDescription(d.description);
        r.setColor(d.color);
        r.setBrand(d.brand);
        r.setDistinguishingFeatures(d.distinguishingFeatures);
        r.setLocationDescription(d.locationDescription);
        r.setEventDate(eventDate);
        r.setStatus(ReportStatus.OPEN);   // imported reports always start OPEN
        r.setUserId(me());                 // imported under the current user

        // a FOUND report needs a verification question and answer per the schema
        if (r instanceof FoundReport) {
            FoundReport f = (FoundReport) r;
            f.setVerificationQuestion("Imported: please describe the item.");
            f.setVerificationAnswer("imported");
        }
        return r;
    }
}