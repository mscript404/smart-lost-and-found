package lostfound.ui.common;

import javafx.concurrent.Task;
import javafx.concurrent.Worker;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import lostfound.exception.AppException;

public class TaskProgressBox {

    // Style used while a task is running normally.
    private static final String NORMAL =
            "-fx-text-fill: #526f54;"
            + "-fx-font-size: 12px;"
            + "-fx-font-weight: bold;";

    // Style used when a task fails (red text).
    private static final String ERROR =
            "-fx-text-fill: #c45e5e;"
            + "-fx-font-size: 12px;"
            + "-fx-font-weight: bold;";

    private VBox box = new VBox(10);

    // The message line (e.g. "Reading reports from the database...").
    private Label label = new Label();

    //The progress bar; starts at 0, updated by the task's progressProperty.
    private ProgressBar bar = new ProgressBar(0);

    //Cancels the currently watched task when clicked.
    private Button cancel = new Button("Cancel");

    // The task currently being watched
    private Task<?> current;

    public TaskProgressBox() {

        label.setStyle(NORMAL);

        bar.setPrefWidth(320);
        bar.setMaxWidth(Double.MAX_VALUE);
        bar.setStyle(
                "-fx-accent: #829b83;"
                + "-fx-control-inner-background: #e9ede6;"
        );

        //Cancel button appearance.
        cancel.setStyle(
                "-fx-background-color: #f5f5f0;"
                + "-fx-text-fill: #647086;"
                + "-fx-font-size: 11px;"
                + "-fx-background-radius: 7;"
                + "-fx-padding: 7 12 7 12;"
                + "-fx-cursor: hand;"
        );

        // Clicking Cancel asks the task to stop
        cancel.setOnAction(e -> {
            if (current != null) {
                current.cancel(true);
            }
        });

        // Bar on the left, Cancel on the right; bar grows to fill the space.
        HBox row = new HBox(12, bar, cancel);
        row.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(bar, javafx.scene.layout.Priority.ALWAYS);

        box.getChildren().addAll(label, row);

        // Card-like padding and border.
        box.setPadding(new Insets(15, 18, 15, 18));
        box.setStyle(
                "-fx-background-color: white;"
                + "-fx-background-radius: 10;"
                + "-fx-border-color: #e8eae5;"
                + "-fx-border-radius: 10;"
        );

        setVisible(false);
    }

    public Node getNode() {
        return box;
    }


    public void watch(Task<?> task) {

        current = task;

        setVisible(true);

        cancel.setDisable(false);

        label.setStyle(NORMAL);

        bar.progressProperty().bind(task.progressProperty());
        label.textProperty().bind(task.messageProperty());

        task.stateProperty().addListener(
                (obs, oldState, state) -> {

                    // Ignore state changes from an old task we no longer watch.
                    if (task != current) return;

                    if (state == Worker.State.SUCCEEDED) {

                        // Success: hide the whole box (nothing more to show here).
                        unbind();
                        setVisible(false);

                    } else if (state == Worker.State.CANCELLED) {

                        unbind();
                        bar.setProgress(0);
                        label.setText("Operation cancelled.");
                        cancel.setDisable(true);

                    } else if (state == Worker.State.FAILED) {

                        unbind();
                        label.setStyle(ERROR);
                        label.setText(
                                "Failed: " + describe(task.getException())
                        );
                        cancel.setDisable(true);
                    }
                }
        );
    }

    private void unbind() {
        bar.progressProperty().unbind();
        label.textProperty().unbind();
    }

    private void setVisible(boolean visible) {
        box.setVisible(visible);
        box.setManaged(visible);
    }

    private String describe(Throwable error) {
        if (error instanceof AppException) {
            return error.getMessage();
        }
        if (error != null) {
            error.printStackTrace();
        }
        return "Something went wrong. Please try again.";
    }
}