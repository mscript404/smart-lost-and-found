package lostfound.ui.report;

import java.util.List;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import lostfound.app.Session;
import lostfound.exception.AppException;
import lostfound.model.Category;
import lostfound.model.Report;
import lostfound.model.ReportFilter;
import lostfound.model.ReportStatus;
import lostfound.service.ReportService;
import lostfound.ui.common.MainShell;

public class ReportGalleryView {

    private MainShell shell;
    private ReportService service = new ReportService();
    private boolean mineOnly;
    private boolean updating = false;

    private VBox root = new VBox(18);

    private Label title = new Label();
    private Label subtitle = new Label();
    private Label countLabel = new Label();
    private Label emptyLabel = new Label("No reports found.");

    private TextField keywordField = new TextField();
    private TextField colorField = new TextField();
    private TextField locationField = new TextField();

    private ComboBox<Category> categoryBox = new ComboBox<>();
    private ComboBox<ReportStatus> statusBox = new ComboBox<>();
    private ComboBox<String> typeBox = new ComboBox<>();

    private DatePicker fromPicker = new DatePicker();
    private DatePicker toPicker = new DatePicker();

    private Button searchButton = new Button("Search");
    private Button clearButton = new Button("Clear filters");

    private FlowPane filterBar = new FlowPane(10, 10);
    private FlowPane cards = new FlowPane(16, 16);

    public ReportGalleryView(MainShell shell, boolean mineOnly) {
        this.shell = shell;
        this.mineOnly = mineOnly;

        // Header
        title.setText(mineOnly ? "My reports" : "Found items");
        title.setStyle(
                "-fx-font-size: 26px;"
                + "-fx-font-weight: bold;"
                + "-fx-text-fill: #263449;"
        );

        subtitle.setText(mineOnly
                ? "Manage and keep track of your submitted reports."
                : "Browse found items and search for something that belongs to you.");

        subtitle.setStyle(
                "-fx-font-size: 13px;"
                + "-fx-text-fill: #788078;"
        );

        countLabel.setStyle(
                "-fx-font-size: 12px;"
                + "-fx-font-weight: bold;"
                + "-fx-text-fill: #829b83;"
        );

        emptyLabel.setStyle(
                "-fx-font-size: 14px;"
                + "-fx-text-fill: #788078;"
                + "-fx-padding: 25 10 25 10;"
        );

        // Filter prompts
        keywordField.setPromptText("Search keywords");
        colorField.setPromptText("Color");
        locationField.setPromptText("Location");

        categoryBox.setPromptText("Category");
        statusBox.setPromptText("Status");
        typeBox.setPromptText("Type");

        fromPicker.setPromptText("From date");
        toPicker.setPromptText("To date");

        // Filter widths
        keywordField.setPrefWidth(190);
        colorField.setPrefWidth(120);
        locationField.setPrefWidth(150);

        categoryBox.setPrefWidth(155);
        statusBox.setPrefWidth(130);
        typeBox.setPrefWidth(120);

        fromPicker.setPrefWidth(140);
        toPicker.setPrefWidth(140);

        // Load filter options
        categoryBox.getItems().setAll(service.getCategories());
        statusBox.getItems().setAll(ReportStatus.values());
        typeBox.getItems().setAll(Report.LOST, Report.FOUND);

        if (!mineOnly) {
            statusBox.setValue(ReportStatus.OPEN);
        }

        // Style filter controls
        String fieldStyle =
                "-fx-background-color: #ffffff;"
                + "-fx-background-radius: 8;"
                + "-fx-border-color: #e3e7df;"
                + "-fx-border-radius: 8;"
                + "-fx-padding: 8;"
                + "-fx-font-size: 12px;";

        keywordField.setStyle(fieldStyle);
        colorField.setStyle(fieldStyle);
        locationField.setStyle(fieldStyle);

        categoryBox.setStyle(fieldStyle);
        statusBox.setStyle(fieldStyle);
        typeBox.setStyle(fieldStyle);

        fromPicker.setStyle(fieldStyle);
        toPicker.setStyle(fieldStyle);

        // Buttons
        searchButton.setStyle(
                "-fx-background-color: #263449;"
                + "-fx-text-fill: white;"
                + "-fx-font-size: 12px;"
                + "-fx-font-weight: bold;"
                + "-fx-background-radius: 8;"
                + "-fx-padding: 9 20 9 20;"
                + "-fx-cursor: hand;"
        );

        clearButton.setStyle(
                "-fx-background-color: #eef1e9;"
                + "-fx-text-fill: #536b55;"
                + "-fx-font-size: 12px;"
                + "-fx-font-weight: bold;"
                + "-fx-background-radius: 8;"
                + "-fx-padding: 9 16 9 16;"
                + "-fx-cursor: hand;"
        );

        // Filter panel
        filterBar.getChildren().addAll(
                keywordField,
                categoryBox,
                colorField,
                locationField,
                fromPicker,
                toPicker,
                statusBox
        );

        if (mineOnly) {
            filterBar.getChildren().add(typeBox);
        }

        filterBar.getChildren().addAll(searchButton, clearButton);

        filterBar.setPadding(new Insets(16));
        filterBar.setHgap(10);
        filterBar.setVgap(10);
        filterBar.setStyle(
                "-fx-background-color: #ffffff;"
                + "-fx-background-radius: 12;"
                + "-fx-border-color: #e7e9e2;"
                + "-fx-border-radius: 12;"
        );

        // Search listeners
        categoryBox.valueProperty().addListener((obs, oldV, newV) -> refresh());
        statusBox.valueProperty().addListener((obs, oldV, newV) -> refresh());
        typeBox.valueProperty().addListener((obs, oldV, newV) -> refresh());
        fromPicker.valueProperty().addListener((obs, oldV, newV) -> refresh());
        toPicker.valueProperty().addListener((obs, oldV, newV) -> refresh());

        keywordField.setOnAction(e -> refresh());
        colorField.setOnAction(e -> refresh());
        locationField.setOnAction(e -> refresh());

        searchButton.setOnAction(e -> refresh());
        clearButton.setOnAction(e -> clearFilters());

        // Report cards
        cards.setPadding(new Insets(5));
        cards.setHgap(16);
        cards.setVgap(16);

        ScrollPane scroll = new ScrollPane(cards);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setStyle(
                "-fx-background-color: transparent;"
                + "-fx-background: transparent;"
                + "-fx-border-color: transparent;"
        );

        VBox.setVgrow(scroll, Priority.ALWAYS);

        // Main layout
        VBox header = new VBox(6, title, subtitle);

        VBox resultsHeader = new VBox(5, countLabel, emptyLabel);

        root.setPadding(new Insets(25));
        root.setStyle("-fx-background-color: #f5f5f0;");

        root.getChildren().addAll(
                header,
                filterBar,
                resultsHeader,
                scroll
        );

        refresh();
    }

    public VBox getRoot() {
        return root;
    }

    private ReportFilter buildFilter() {
        ReportFilter f = new ReportFilter();

        f.keyword = keywordField.getText();
        f.color = colorField.getText();
        f.location = locationField.getText();

        f.from = fromPicker.getValue();
        f.to = toPicker.getValue();

        f.status = statusBox.getValue();

        if (categoryBox.getValue() != null) {
            f.categoryId = categoryBox.getValue().getId();
        }

        if (mineOnly) {
            f.userId = Session.get().getUser().getId();
            f.type = typeBox.getValue();
        } else {
            f.type = Report.FOUND;
        }

        return f;
    }

    private void refresh() {
        if (updating) {
            return;
        }

        try {
            List<Report> results = service.search(buildFilter());

            cards.getChildren().clear();

            for (Report r : results) {
                cards.getChildren().add(
                        new ReportCard(r, shell).getBox()
                );
            }

            countLabel.setText(
                    results.size() + (results.size() == 1
                            ? " report found"
                            : " reports found")
            );

            emptyLabel.setVisible(results.isEmpty());
            emptyLabel.setManaged(results.isEmpty());

        } catch (AppException ex) {
            new Alert(Alert.AlertType.ERROR, ex.getMessage()).showAndWait();
        }
    }

    private void clearFilters() {
        updating = true;

        keywordField.clear();
        colorField.clear();
        locationField.clear();

        categoryBox.setValue(null);
        typeBox.setValue(null);

        fromPicker.setValue(null);
        toPicker.setValue(null);

        statusBox.setValue(
                mineOnly ? null : ReportStatus.OPEN
        );

        updating = false;

        refresh();
    }
}