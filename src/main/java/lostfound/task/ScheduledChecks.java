package lostfound.task;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.util.Duration;
import lostfound.service.ScheduledService;

public class ScheduledChecks {

    //run at app start, then every 5 minutes while the app is open
    private static final Duration INTERVAL = Duration.minutes(5);

    private final ScheduledService service = new ScheduledService();
    private Timeline timeline;

    public void start() {
        if (timeline != null) return;
        runOnce();
        timeline = new Timeline(new KeyFrame(INTERVAL, e -> runOnce()));
        timeline.setCycleCount(Timeline.INDEFINITE);
        timeline.play();
    }

    public void stop() {
        if (timeline != null) {
            timeline.stop();
            timeline = null;
        }
    }

    // one full pass of every rule on a background thread; nothing on the UI thread is blocked
    private void runOnce() {
        Task<Void> task = new Task<>() {
            @Override
            protected Void call() {
                service.runAll();
                return null;
            }
        };
        Thread thread = new Thread(task, "scheduled-checks");
        thread.setDaemon(true);
        thread.start();
        task.setOnFailed(e -> {
            Throwable ex = task.getException();
            if (ex != null) System.err.println("ScheduledChecks: " + ex.getMessage());
        });
        // nothing to show in the UI; notifications arrive through the bell
        task.setOnSucceeded(e -> Platform.runLater(() -> { /* bell refresh is triggered by the shell */ }));
    }
}