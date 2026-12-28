package lostfound.service.matching;

import java.util.Set;
import lostfound.model.Report;
import lostfound.util.TextUtil;

public class TextCriterion implements MatchCriterion {

    @Override
    public String getName() { return "Description"; }

    @Override
    public double getWeight() { return 0.30; }

    @Override
    public Double score(Report lost, Report found) {
        Set<String> a = TextUtil.words(text(lost));
        Set<String> b = TextUtil.words(text(found));
        if (a.isEmpty() || b.isEmpty()) return null;
        return TextUtil.overlap(a, b);
    }

    private String text(Report r) {
        return r.getTitle() + " " + (r.getDescription() == null ? "" : r.getDescription());
    }
}