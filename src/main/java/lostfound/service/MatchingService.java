package lostfound.service;

import com.google.gson.Gson;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lostfound.app.Session;
import lostfound.dao.MatchDao;
import lostfound.dao.NotificationDao;
import lostfound.dao.ReportDao;
import lostfound.exception.AppException;
import lostfound.exception.PermissionDeniedException;
import lostfound.model.FoundReport;
import lostfound.model.MatchResult;
import lostfound.model.Report;
import lostfound.model.ReportFilter;
import lostfound.model.ReportStatus;
import lostfound.service.matching.AttributeCriterion;
import lostfound.service.matching.CategoryCriterion;
import lostfound.service.matching.DateCriterion;
import lostfound.service.matching.LocationCriterion;
import lostfound.service.matching.MatchCriterion;
import lostfound.service.matching.TextCriterion;

public class MatchingService {
    public static final double MIN_SCORE = 0.30;
    public static final double NOTIFY_SCORE = 0.60;

    private final List<MatchCriterion> criteria = List.of(
            new CategoryCriterion(), new TextCriterion(), new AttributeCriterion(),
            new LocationCriterion(), new DateCriterion());
    private final ReportDao reportDao = new ReportDao();
    private final MatchDao matchDao = new MatchDao();
    private final NotificationDao notificationDao = new NotificationDao();
    private final Gson gson = new Gson();

    private int me() {
        return Session.get().getUser().getId();
    }

    public List<Report> myOpenLostReports() {
        try {
            ReportFilter f = new ReportFilter();
            f.type = Report.LOST;
            f.userId = me();
            f.status = ReportStatus.OPEN;
            return reportDao.search(f);
        } catch (SQLException e) {
            throw new AppException("Could not load your lost reports.");
        }
    }

    public List<Report> candidatesFor(Report lost) {
        if (lost.getUserId() != me()) throw new PermissionDeniedException("This is not your report.");
        try {
            Set<Integer> dismissed = matchDao.dismissedFoundIds(lost.getId());
            ReportFilter f = new ReportFilter();
            f.type = Report.FOUND;
            f.status = ReportStatus.OPEN;
            List<Report> list = new ArrayList<>();
            for (Report r : reportDao.search(f)) {
                if (r.getUserId() != me() && !dismissed.contains(r.getId())) {
                    list.add(r);
                }
            }
            return list;
        } catch (SQLException e) {
            throw new AppException("Could not load the found items.");
        }
    }

    public MatchResult score(Report lost, Report found) {
        double weighted = 0;
        double usedWeight = 0;
        Map<String, Double> breakdown = new LinkedHashMap<>();
        for (MatchCriterion c : criteria) {
            Double s = c.score(lost, found);
            if (s == null) continue;
            weighted += s * c.getWeight();
            usedWeight += c.getWeight();
            breakdown.put(c.getName(), s);
        }
        MatchResult m = new MatchResult();
        m.setFound(found);
        m.setScore(usedWeight == 0 ? 0 : weighted / usedWeight);
        m.setBreakdown(breakdown);
        m.setBreakdownJson(gson.toJson(breakdown));
        return m;
    }

    public void saveResults(Report lost, List<MatchResult> results) {
        try {
            matchDao.saveAll(lost.getId(), results);
        } catch (SQLException e) {
            throw new AppException("Could not save the match results.");
        }
    }

    public void dismiss(Report lost, int foundId) {
        if (lost.getUserId() != me()) throw new PermissionDeniedException("This is not your report.");
        try {
            matchDao.dismiss(lost.getId(), foundId);
        } catch (SQLException e) {
            throw new AppException("Could not save your choice.");
        }
    }

    public void notifyAfterCreate(Report created) {
        try {
            boolean createdIsFound = created instanceof FoundReport;
            ReportFilter f = new ReportFilter();
            f.status = ReportStatus.OPEN;
            f.type = createdIsFound ? Report.LOST : Report.FOUND;
            for (Report other : reportDao.search(f)) {
                if (other.getUserId() == created.getUserId()) continue;
                Report lost = createdIsFound ? other : created;
                Report found = createdIsFound ? created : other;
                if (score(lost, found).getScore() < NOTIFY_SCORE) continue;
                if (matchDao.dismissedFoundIds(lost.getId()).contains(found.getId())) continue;
                notificationDao.insertForReport(lost.getUserId(), "POSSIBLE_MATCH",
                        "A found item may match your lost \"" + lost.getTitle() + "\".", found.getId());
            }
        } catch (SQLException | RuntimeException e) {
            e.printStackTrace();
        }
    }
}