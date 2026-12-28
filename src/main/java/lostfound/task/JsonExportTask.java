package lostfound.task;

import java.nio.file.Path;
import javafx.concurrent.Task;
import lostfound.json.ExportFile;
import lostfound.service.JsonService;

public class JsonExportTask extends Task<Path> {
    private static final int STEPS = 3;
    private static final long PAUSE_MS = 120;

    private final JsonService service;
    private final Path target;
    private final boolean allReports;

    public JsonExportTask(JsonService service, Path target, boolean allReports) {
        this.service = service;
        this.target = target;
        this.allReports = allReports;
    }

    @Override
    protected Path call() {
        if (!step(0, "Reading reports from the database...")) return null;
        ExportFile file = service.buildExport(allReports);
        if (!step(1, "Writing the JSON file...")) return null;   // a cancel here writes nothing
        service.writeExport(file, target);
        if (!step(2, "Done.")) return null;
        updateProgress(STEPS, STEPS);
        return target;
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