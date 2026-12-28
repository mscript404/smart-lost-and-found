package lostfound.service.matching;

import java.time.temporal.ChronoUnit;
import lostfound.model.Report;

public class DateCriterion implements MatchCriterion {
    private static final double WINDOW_DAYS = 14.0;

    @Override
    public String getName() { return "Date"; }

    @Override
    public double getWeight() { return 0.15; }

    @Override
    public Double score(Report lost, Report found) {
        long days = ChronoUnit.DAYS.between(lost.getEventDate(), found.getEventDate());
        if (days < 0) return 0.0;
        return Math.max(0.0, 1.0 - days / WINDOW_DAYS);
    }
}