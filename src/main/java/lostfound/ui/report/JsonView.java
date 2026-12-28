package lostfound.ui.report;

import java.io.File;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import lostfound.app.Session;
import lostfound.service.JsonService;
import lostfound.task.JsonExportTask;
import lostfound.task.JsonImportTask;
import lostfound.ui.common.TaskProgressBox;

public class JsonView {

    private static final DateTimeFormatter STAMP =
            DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private static final String CARD =
            "-fx-background-color: #ffffff;"
            + "-fx-background-radius: 14;"
            + "-fx-border-color: #e7e9e2;"
            + "-fx-border-radius: 14;"
            + "-fx-effect: dropshadow(gaussian, rgba(38,52,73,0.07), 12, 0, 0, 3);";

    private static final String BUTTON =
            "-fx-background-color: #263449;"
            + "-fx-text-fill: white;"
            + "-fx-font-size: 12px;"
            + "-fx-font-weight: bold;"
            + "-fx-background-radius: 8;"
            + "-fx-padding: 10 20 10 20;"
            + "-fx-cursor: hand;";

    private JsonService service = new JsonService();

    private boolean isAdmin =
            Session.get().getUser().isAdmin();

    private BooleanProperty busy =
            new SimpleBooleanProperty(false);

    private VBox root = new VBox(18);

    private Button exportButton = new Button("Export JSON");
    private Button importButton = new Button("Choose JSON file");

    private CheckBox allBox = new CheckBox(
            "Export the reports of every user (admin only)"
    );

    private TaskProgressBox progressBox = new TaskProgressBox();

    private Label resultTitle = new Label("Export / import result");
    private TextArea resultArea = new TextArea();

    public JsonView() {

        // Page heading
        Label title = new Label("Import / Export");

        title.setStyle(
                "-fx-font-size: 26px;"
                + "-fx-font-weight: bold;"
                + "-fx-text-fill: #263449;"
        );

        Label subtitle = new Label(
                "Keep a backup of your reports or import reports from a previous export."
        );

        subtitle.setWrapText(true);
        subtitle.setStyle(
                "-fx-font-size: 13px;"
                + "-fx-text-fill: #788078;"
        );

        // Button styling
        exportButton.setStyle(BUTTON);
        importButton.setStyle(BUTTON);

        // Admin option
        allBox.setVisible(isAdmin);
        allBox.setManaged(isAdmin);

        allBox.setStyle(
                "-fx-text-fill: #536b55;"
                + "-fx-font-size: 12px;"
        );

        // Export card
        VBox exportCard = card(
                "Export reports",
                "Save your reports and summaries of your claims to a JSON file. "
                + "You choose where the file is saved. Passwords, private verification "
                + "answers and the private answer, explanation and identifying details "
                + "of claims are never included.",
                allBox,
                exportButton
        );

        // Import card
        VBox importCard = card(
                "Import reports",
                "Read a JSON file created by this application. Every record is checked. "
                + "Invalid records and duplicates of your own reports are skipped and "
                + "listed below. Imported reports are added to your account as Open.",
                importButton
        );

        // Result section
        resultTitle.setStyle(
                "-fx-font-size: 16px;"
                + "-fx-font-weight: bold;"
                + "-fx-text-fill: #263449;"
        );

        resultArea.setEditable(false);
        resultArea.setWrapText(true);
        resultArea.setPrefRowCount(10);
        resultArea.setMaxWidth(700);
        resultArea.setStyle(
                "-fx-control-inner-background: #ffffff;"
                + "-fx-background-color: #ffffff;"
                + "-fx-border-color: #e7e9e2;"
                + "-fx-border-radius: 8;"
                + "-fx-background-radius: 8;"
                + "-fx-font-size: 12px;"
                + "-fx-text-fill: #53616a;"
        );

        setResultVisible(false);

        // Only one task can run at a time
        exportButton.disableProperty().bind(busy);
        importButton.disableProperty().bind(busy);

        exportButton.setOnAction(e -> exportFile());
        importButton.setOnAction(e -> importFile());

        root.setPadding(new Insets(25));
        root.setStyle("-fx-background-color: #f5f5f0;");

        root.getChildren().addAll(
                title,
                subtitle,
                exportCard,
                importCard,
                progressBox.getNode(),
                resultTitle,
                resultArea
        );
    }

    public VBox getRoot() {
        return root;
    }

    // ---------- actions ----------

    private void exportFile() {

        FileChooser chooser = new FileChooser();

        chooser.setTitle("Save the export as");

        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(
                        "JSON files",
                        "*.json"
                )
        );

        chooser.setInitialFileName(
                "reports-"
                + LocalDateTime.now().format(STAMP)
                + ".json"
        );

        File exports = new File("exports");

        if (exports.isDirectory()) {
            chooser.setInitialDirectory(exports);
        }

        File file = chooser.showSaveDialog(
                root.getScene().getWindow()
        );

        if (file == null) {
            return;
        }

        Path target = withJsonExtension(file.toPath());

        boolean all = isAdmin && allBox.isSelected();

        JsonExportTask task = new JsonExportTask(
                service,
                target,
                all
        );

        task.setOnSucceeded(e ->
                finish(
                        "Saved to:\n"
                        + task.getValue().toAbsolutePath()
                )
        );

        launch(task);
    }

    private void importFile() {

        FileChooser chooser = new FileChooser();

        chooser.setTitle("Choose a JSON file to import");

        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(
                        "JSON files",
                        "*.json"
                )
        );

        File exports = new File("exports");

        if (exports.isDirectory()) {
            chooser.setInitialDirectory(exports);
        }

        File file = chooser.showOpenDialog(
                root.getScene().getWindow()
        );

        if (file == null) {
            return;
        }

        JsonImportTask task = new JsonImportTask(
                service,
                file.toPath()
        );

        task.setOnSucceeded(e -> finish(task.getValue()));

        launch(task);
    }

    // ---------- background tasks ----------

    private void launch(Task<?> task) {

        busy.set(true);
        setResultVisible(false);

        task.setOnFailed(e -> busy.set(false));
        task.setOnCancelled(e -> busy.set(false));

        progressBox.watch(task);

        Thread thread = new Thread(task, "json");
        thread.setDaemon(true);
        thread.start();
    }

    private void finish(String text) {

        busy.set(false);

        resultArea.setText(text);

        setResultVisible(true);
    }

    // ---------- building blocks ----------

    private Path withJsonExtension(Path path) {

        String name = path.getFileName().toString();

        if (name.toLowerCase().endsWith(".json")) {
            return path;
        }

        return path.resolveSibling(name + ".json");
    }

    private VBox card(
            String heading,
            String text,
            Node... controls
    ) {

        Label h = new Label(heading);

        h.setStyle(
                "-fx-font-size: 17px;"
                + "-fx-font-weight: bold;"
                + "-fx-text-fill: #263449;"
        );

        Label description = new Label(text);

        description.setWrapText(true);
        description.setStyle(
                "-fx-font-size: 12px;"
                + "-fx-text-fill: #727d79;"
                + "-fx-line-spacing: 3px;"
        );

        VBox box = new VBox(
                13,
                h,
                description
        );

        box.getChildren().addAll(controls);

        box.setPadding(new Insets(20));
        box.setMaxWidth(700);
        box.setStyle(CARD);

        return box;
    }

    private void setResultVisible(boolean visible) {

        resultTitle.setVisible(visible);
        resultTitle.setManaged(visible);

        resultArea.setVisible(visible);
        resultArea.setManaged(visible);
    }
}