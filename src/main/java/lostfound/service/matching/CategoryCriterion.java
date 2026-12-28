package lostfound.service.matching;

import lostfound.model.Report;

public class CategoryCriterion implements MatchCriterion {

    @Override
    public String getName() { return "Category"; }

    @Override
    public double getWeight() { return 0.25; }

    @Override
    public Double score(Report lost, Report found) {
        return lost.getCategory().getId() == found.getCategory().getId() ? 1.0 : 0.0;
    }
}