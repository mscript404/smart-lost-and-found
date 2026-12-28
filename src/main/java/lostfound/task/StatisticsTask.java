package lostfound.task;

import javafx.concurrent.Task;
import lostfound.model.StatsFilter;
import lostfound.model.StatsSnapshot;
import lostfound.service.StatisticsService;

public class StatisticsTask extends Task<StatsSnapshot> {


    private static final int STEPS = 5;

    private static final long PAUSE_MS = 300;

    // The service that will run the actual queries.
    private final StatisticsService service;

    private final StatsFilter requested;

    public StatisticsTask(StatisticsService service, StatsFilter requested) {
        this.service = service;
        this.requested = requested;
    }

    @Override
    protected StatsSnapshot call() {

        StatsFilter f = service.prepare(requested);

        StatsSnapshot s = new StatsSnapshot();

        if (!step(0, "Counting reports and claims...")) return null;
        service.loadCounts(f, s);

        if (!step(1, "Grouping reports by category...")) return null;
        service.loadCategories(f, s);

        if (!step(2, "Building the timeline...")) return null;
        service.loadTimeline(f, s);

        if (!step(3, "Collecting claim outcomes...")) return null;
        service.loadOutcomes(f, s);

        if (!step(4, "Calculating the return rate...")) return null;
        service.finish(s);

        updateProgress(STEPS, STEPS);
        updateMessage("Done");

        return s;
    }

    private boolean step(int done, String text) {

        if (isCancelled()) return false;

        updateProgress(done, STEPS);
        updateMessage(text);

        try {
            Thread.sleep(PAUSE_MS);
        } catch (InterruptedException e) {
            return false;
        }

        return !isCancelled();
    }
}