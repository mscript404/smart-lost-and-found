package lostfound.ui.matching;

import java.util.List;
import java.util.Map;
import javafx.animation.FadeTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import javafx.util.StringConverter;
import lostfound.exception.AppException;
import lostfound.model.MatchResult;
import lostfound.model.Report;
import lostfound.service.MatchingService;
import lostfound.task.MatchSearchTask;
import lostfound.ui.common.MainShell;

public class MatchingView {

    private MainShell shell;
    private MatchingService service = new MatchingService();

    private VBox root = new VBox(18);

    private ComboBox<Report> lostBox = new ComboBox<>();

    private Button searchButton = new Button("Find matches");
    private Button cancelButton = new Button("Cancel");

    private ProgressBar bar = new ProgressBar(0);

    private Label status = new Label();

    private VBox results = new VBox(12);

    private MatchSearchTask running;

    public MatchingView(MainShell shell) {
        this.shell = shell;

        // Header
        Label title = new Label("Find matching items");

        title.setStyle(
                "-fx-font-size: 26px;"
                + "-fx-font-weight: bold;"
                + "-fx-text-fill: #263449;"
        );

        Label subtitle = new Label(
                "Select one of your open lost reports to find potentially matching items."
        );

        subtitle.setWrapText(true);
        subtitle.setStyle(
                "-fx-font-size: 13px;"
                + "-fx-text-fill: #788078;"
        );

        // Search selection
        Label selectionTitle = new Label("Select a lost report");

        selectionTitle.setStyle(
                "-fx-font-size: 14px;"
                + "-fx-font-weight: bold;"
                + "-fx-text-fill: #263449;"
        );

        lostBox.setPromptText("Choose one of your open lost reports");
        lostBox.setPrefWidth(350);

        lostBox.setConverter(new StringConverter<Report>() {
            @Override
            public String toString(Report r) {
                return r == null
                        ? ""
                        : r.getTitle() + " (" + r.getEventDate() + ")";
            }

            @Override
            public Report fromString(String s) {
                return null;
            }
        });

        lostBox.setStyle(
                "-fx-background-color: #fafbf8;"
                + "-fx-background-radius: 8;"
                + "-fx-border-color: #e1e6dc;"
                + "-fx-border-radius: 8;"
                + "-fx-font-size: 12px;"
        );

        // Buttons
        searchButton.setStyle(
                "-fx-background-color: #263449;"
                + "-fx-text-fill: white;"
                + "-fx-font-size: 12px;"
                + "-fx-font-weight: bold;"
                + "-fx-background-radius: 8;"
                + "-fx-padding: 10 20 10 20;"
                + "-fx-cursor: hand;"
        );

        cancelButton.setStyle(
                "-fx-background-color: #f4e9e7;"
                + "-fx-text-fill: #b85c5c;"
                + "-fx-font-size: 12px;"
                + "-fx-font-weight: bold;"
                + "-fx-background-radius: 8;"
                + "-fx-padding: 10 18 10 18;"
                + "-fx-cursor: hand;"
        );

        cancelButton.setDisable(true);

        searchButton.setOnAction(e -> search());

        cancelButton.setOnAction(e -> {
            if (running != null) {
                running.cancel();
            }
        });

        // Progress
        bar.setPrefWidth(350);
        bar.setStyle("-fx-accent: #829b83;");
        bar.setVisible(false);
        bar.setManaged(false);

        // Status
        status.setWrapText(true);
        status.setStyle(
                "-fx-font-size: 12px;"
                + "-fx-text-fill: #788078;"
        );

        // Search card
        HBox controls = new HBox(
                10,
                lostBox,
                searchButton,
                cancelButton
        );

        controls.setAlignment(Pos.CENTER_LEFT);

        VBox searchCard = new VBox(
                13,
                selectionTitle,
                controls,
                bar,
                status
        );

        searchCard.setPadding(new Insets(20));
        searchCard.setStyle(
                "-fx-background-color: #ffffff;"
                + "-fx-background-radius: 14;"
                + "-fx-border-color: #e7e9e2;"
                + "-fx-border-radius: 14;"
                + "-fx-effect: dropshadow(gaussian, rgba(38,52,73,0.07), 12, 0, 0, 3);"
        );

        // Results
        Label resultsTitle = new Label("Suggested matches");

        resultsTitle.setStyle(
                "-fx-font-size: 18px;"
                + "-fx-font-weight: bold;"
                + "-fx-text-fill: #263449;"
        );

        ScrollPane scroll = new ScrollPane(results);

        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setStyle(
                "-fx-background-color: transparent;"
                + "-fx-background: transparent;"
                + "-fx-border-color: transparent;"
        );

        VBox.setVgrow(scroll, Priority.ALWAYS);

        // Load reports
        try {
            List<Report> mine = service.myOpenLostReports();

            lostBox.getItems().setAll(mine);

            if (mine.isEmpty()) {
                status.setText(
                        "You have no open lost reports. Create one first."
                );
            }

        } catch (AppException ex) {
            status.setText(ex.getMessage());
        }

        // Main layout
        root.setPadding(new Insets(25));
        root.setStyle("-fx-background-color: #f5f5f0;");

        root.getChildren().addAll(
                title,
                subtitle,
                searchCard,
                resultsTitle,
                scroll
        );
    }

    public VBox getRoot() {
        return root;
    }

    // ---------- search ----------

    private void search() {

        Report lost = lostBox.getValue();

        if (lost == null) {
            status.setText("Choose a lost report first.");
            return;
        }

        results.getChildren().clear();

        MatchSearchTask task = new MatchSearchTask(
                service,
                lost
        );

        running = task;

        bar.progressProperty().bind(task.progressProperty());

        showBar(true);
        setBusy(true);

        status.setText("Scanning found items...");

        task.setOnSucceeded(e -> {
            finish();
            showResults(lost, task.getValue());
        });

        task.setOnFailed(e -> {
            finish();

            Throwable ex = task.getException();

            status.setText(
                    ex instanceof AppException
                            ? ex.getMessage()
                            : "Something went wrong during the search."
            );
        });

        task.setOnCancelled(e -> {
            finish();
            status.setText("Search cancelled.");
        });

        Thread thread = new Thread(task);
        thread.setDaemon(true);
        thread.start();
    }

    private void finish() {

        bar.progressProperty().unbind();

        showBar(false);
        setBusy(false);
    }

    private void showBar(boolean visible) {
        bar.setVisible(visible);
        bar.setManaged(visible);
    }

    private void setBusy(boolean busy) {

        searchButton.setDisable(busy);
        lostBox.setDisable(busy);
        cancelButton.setDisable(!busy);
    }

    // ---------- results ----------

    private void showResults(
            Report lost,
            List<MatchResult> list
    ) {

        if (list.isEmpty()) {
            status.setText("No matches found.");
            return;
        }

        status.setText(
                list.size()
                + " possible match(es). A match is only a suggestion, not proof of ownership."
        );

        for (int i = 0; i < list.size(); i++) {

            VBox card = buildCard(lost, list.get(i));

            card.setOpacity(0);

            results.getChildren().add(card);

            FadeTransition fade = new FadeTransition(
                    Duration.millis(350),
                    card
            );

            fade.setFromValue(0);
            fade.setToValue(1);
            fade.setDelay(Duration.millis(i * 90L));

            fade.play();
        }
    }

    private VBox buildCard(Report lost, MatchResult m) {

        Report found = m.getFound();

        // Card declared early so the "notMatch" lambda below can capture it
        VBox card = new VBox(14);
        card.setPadding(new Insets(18));
        card.setMaxWidth(Double.MAX_VALUE);
        card.setStyle(
                "-fx-background-color: #ffffff;"
                + "-fx-background-radius: 12;"
                + "-fx-border-color: #e7e9e2;"
                + "-fx-border-radius: 12;"
                + "-fx-effect: dropshadow(gaussian, rgba(38,52,73,0.06), 10, 0, 0, 2);"
        );

        // Match percentage
        Label percentage = new Label(
                m.getPercent() + "% match"
        );

        percentage.setStyle(
                "-fx-background-color: #eef1e9;"
                + "-fx-text-fill: #536b55;"
                + "-fx-font-size: 11px;"
                + "-fx-font-weight: bold;"
                + "-fx-padding: 6 11 6 11;"
                + "-fx-background-radius: 20;"
        );

        // Item title
        Label title = new Label(found.getTitle());

        title.setStyle(
                "-fx-font-size: 17px;"
                + "-fx-font-weight: bold;"
                + "-fx-text-fill: #263449;"
        );

        title.setWrapText(true);

        // Item information
        String location = found.getLocationDescription() == null
                ? ""
                : "  |  " + found.getLocationDescription();

        Label info = new Label(
                found.getCategory().getName()
                + location
                + "  |  found on "
                + found.getEventDate()
        );

        info.setWrapText(true);
        info.setStyle(
                "-fx-font-size: 12px;"
                + "-fx-text-fill: #788078;"
        );

        VBox heading = new VBox(
                7,
                percentage,
                title,
                info
        );

        // Breakdown
        VBox breakdown = new VBox(9);

        Label breakdownTitle = new Label("Match breakdown");

        breakdownTitle.setStyle(
                "-fx-font-size: 12px;"
                + "-fx-font-weight: bold;"
                + "-fx-text-fill: #536b55;"
        );

        breakdown.getChildren().add(breakdownTitle);

        for (Map.Entry<String, Double> part
                : m.getBreakdown().entrySet()) {

            breakdown.getChildren().add(
                    breakdownRow(
                            part.getKey(),
                            part.getValue()
                    )
            );
        }

        // Actions
        Button view = new Button("View item");

        view.setStyle(
                "-fx-background-color: #263449;"
                + "-fx-text-fill: white;"
                + "-fx-font-size: 11px;"
                + "-fx-font-weight: bold;"
                + "-fx-background-radius: 7;"
                + "-fx-padding: 8 17 8 17;"
                + "-fx-cursor: hand;"
        );

        view.setOnAction(e -> shell.showDetails(found.getId()));

        Button notMatch = new Button("Not a match");

        notMatch.setStyle(
                "-fx-background-color: #f4e9e7;"
                + "-fx-text-fill: #b85c5c;"
                + "-fx-font-size: 11px;"
                + "-fx-font-weight: bold;"
                + "-fx-background-radius: 7;"
                + "-fx-padding: 8 17 8 17;"
                + "-fx-cursor: hand;"
        );

        notMatch.setOnAction(e -> {
            try {
                service.dismiss(lost, found.getId());
                results.getChildren().remove(card);
            } catch (AppException ex) {
                status.setText(ex.getMessage());
            }
        });

        HBox actions = new HBox(
                10,
                view,
                notMatch
        );

        actions.setAlignment(Pos.CENTER_LEFT);

        //Hala2 Populate the already-declared card
        card.getChildren().addAll(
                heading,
                breakdown,
                actions
        );

        return card;
    }

    private HBox breakdownRow(String name, double value) {

        Label label = new Label(name);

        label.setPrefWidth(120);
        label.setStyle(
                "-fx-font-size: 11px;"
                + "-fx-text-fill: #53616a;"
        );

        ProgressBar part = new ProgressBar(value);

        part.setPrefWidth(180);
        part.setMaxWidth(Double.MAX_VALUE);
        part.setStyle("-fx-accent: #829b83;");

        HBox.setHgrow(part, Priority.ALWAYS);

        Label percent = new Label(
                Math.round(value * 100) + "%"
        );

        percent.setPrefWidth(42);
        percent.setAlignment(Pos.CENTER_RIGHT);

        percent.setStyle(
                "-fx-font-size: 11px;"
                + "-fx-font-weight: bold;"
                + "-fx-text-fill: #536b55;"
        );

        HBox row = new HBox(
                10,
                label,
                part,
                percent
        );

        row.setAlignment(Pos.CENTER_LEFT);

        return row;
    }
}