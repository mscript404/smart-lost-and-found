package lostfound.service.matching;

import lostfound.model.Report;

public interface MatchCriterion {
    String getName();

    double getWeight();

    Double score(Report lost, Report found);
}