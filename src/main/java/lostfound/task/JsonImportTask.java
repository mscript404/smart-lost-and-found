package lostfound.task;

import java.nio.file.Path;
import javafx.concurrent.Task;
import lostfound.service.JsonService;

public class JsonImportTask extends Task<String> {
    private static final int STEPS = 3;
    private static final long PAUSE_MS = 120;

    private final JsonService service;
    private final Path source;

    public JsonImportTask(JsonService service, Path source) {
        this.service = service;
        this.source = source;
    }

    @Override
    protected String call() {
        if (!step(0, "Reading the file...")) return null;
        if (!step(1, "Validating and saving records...")) return null;
        String report = service.importReports(source);
        if (!step(2, "Done.")) return null;
        updateProgress(STEPS, STEPS);
        return report;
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