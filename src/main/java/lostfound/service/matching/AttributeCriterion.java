package lostfound.service.matching;

import lostfound.model.Report;
import lostfound.util.TextUtil;

public class AttributeCriterion implements MatchCriterion {

    @Override
    public String getName() { return "Color and brand"; }

    @Override
    public double getWeight() { return 0.15; }

    @Override
    public Double score(Report lost, Report found) {
        double total = 0;
        int count = 0;
        if (TextUtil.present(lost.getColor()) && TextUtil.present(found.getColor())) {
            total += TextUtil.sameText(lost.getColor(), found.getColor()) ? 1 : 0;
            count++;
        }
        if (TextUtil.present(lost.getBrand()) && TextUtil.present(found.getBrand())) {
            total += TextUtil.sameText(lost.getBrand(), found.getBrand()) ? 1 : 0;
            count++;
        }
        return count == 0 ? null : total/count;
    }
}