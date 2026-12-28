package lostfound.task;

import java.util.ArrayList;
import java.util.List;
import javafx.concurrent.Task;
import lostfound.model.MatchResult;
import lostfound.model.Report;
import lostfound.service.MatchingService;

public class MatchSearchTask extends Task<List<MatchResult>> {

    private static final int STEPS = 50;
    private static final long STEP_MS = 60;
    private static final long HOLD_MS = 400;
    private final MatchingService service;
    private final Report lost;

    public MatchSearchTask(MatchingService service, Report lost) {
        this.service = service;
        this.lost = lost;
    }
    
    @Override
    protected List<MatchResult> call() throws Exception {

        List<Report> candidates = service.candidatesFor(lost);

        List<MatchResult> results = new ArrayList<>();

        int total = candidates.size();
        int next = 0;

        for (int step = 1; step <= STEPS; step++) {

            if (isCancelled()) return null;

            while (next < total && (long) next * STEPS < (long) step * total) {

                MatchResult m = service.score(lost, candidates.get(next));

                if (m.getScore() >= MatchingService.MIN_SCORE) {
                    results.add(m);
                }
                next++;
            }

            updateProgress(step, STEPS);

            if (!pause(STEP_MS)) return null;
        }

        if (!pause(HOLD_MS)) return null;

        results.sort((a, b) -> Double.compare(b.getScore(), a.getScore()));

        service.saveResults(lost, results);

        return results;
    }

    private boolean pause(long ms) {
        try {
            Thread.sleep(ms);
            return true;
        } catch (InterruptedException e) {
            return !isCancelled();
        }
    }
}