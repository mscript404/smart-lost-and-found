package lostfound.service.matching;

import java.util.Set;
import lostfound.model.Report;
import lostfound.util.TextUtil;

public class LocationCriterion implements MatchCriterion {

    @Override
    public String getName() { return "Location"; }

    @Override
    public double getWeight() { return 0.15; }

    @Override
    public Double score(Report lost, Report found) {
        Set<String> a = TextUtil.words(lost.getLocationDescription());
        Set<String> b = TextUtil.words(found.getLocationDescription());
        if (a.isEmpty() || b.isEmpty()) return null;
        return TextUtil.overlap(a, b);
    }
}