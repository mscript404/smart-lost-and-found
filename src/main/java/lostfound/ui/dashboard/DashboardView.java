
package lostfound.ui.dashboard;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Map;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import lostfound.app.Session;
import lostfound.exception.AppException;
import lostfound.model.Category;
import lostfound.model.ReportStatus;
import lostfound.model.StatsFilter;
import lostfound.model.StatsSnapshot;
import lostfound.service.ReportService;
import lostfound.service.StatisticsService;
import lostfound.task.StatisticsTask;
import lostfound.ui.common.TaskProgressBox;
import lostfound.service.PdfExportService;

public class DashboardView {

    private static final String NAVY = "#263449";
    private static final String SAGE = "#829b83";
    private static final String TEXT = "#344258";
    private static final String MUTED = "#8994a4";
    private static final String BACKGROUND = "#f5f5f0";
    private static final String BORDER = "#e8eae5";

    private static final String CARD =
            "-fx-background-color: white;"
            + "-fx-background-radius: 14;"
            + "-fx-border-color: " + BORDER + ";"
            + "-fx-border-radius: 14;"
            + "-fx-border-width: 1;";

    private StatisticsService service = new StatisticsService();
    private ReportService reportService = new ReportService();

    private boolean isAdmin = Session.get().getUser().isAdmin();

    private VBox content = new VBox(22);
    private ScrollPane root = new ScrollPane(content);

    private ComboBox<String> scopeBox = new ComboBox<>();
    private DatePicker fromPicker = new DatePicker();
    private DatePicker toPicker = new DatePicker();
    private ComboBox<Category> categoryBox = new ComboBox<>();
    private ComboBox<ReportStatus> statusBox = new ComboBox<>();

    private Button applyButton = new Button("Apply filters");
    private Button clearButton = new Button("Clear");
    private Button refreshButton = new Button("Refresh");
    private Button exportButton = new Button("Export CSV");
    private Button exportPdfButton = new Button("Export PDF");

    private FlowPane filterBar = new FlowPane(10, 10);
    private VBox filterPanel = new VBox(14);

    private TaskProgressBox progressBox = new TaskProgressBox();
    private Label message = new Label();

    private Label lostValue = new Label("-");
    private Label foundValue = new Label("-");
    private Label claimsValue = new Label("-");
    private Label returnedValue = new Label("-");

    private BarChart<String, Number> categoryChart =
            new BarChart<>(new CategoryAxis(), countAxis());

    private LineChart<String, Number> timelineChart =
            new LineChart<>(new CategoryAxis(), countAxis());

    private PieChart outcomeChart = new PieChart();
    private ReturnRateGauge gauge = new ReturnRateGauge();

    private StatisticsTask currentTask;
    private StatsSnapshot lastSnapshot;

    public DashboardView() {

        // Header
        Label title = new Label("Dashboard");
        title.setStyle(
                "-fx-font-size: 27px;"
                + "-fx-font-weight: bold;"
                + "-fx-text-fill: " + NAVY + ";"
        );

        Label subtitle = new Label("Overview of lost, found and returned items");
        subtitle.setStyle(
                "-fx-font-size: 12px;"
                + "-fx-text-fill: " + MUTED + ";"
        );

        VBox heading = new VBox(5, title, subtitle);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox header = new HBox(12, heading, spacer);
        header.setAlignment(Pos.CENTER_LEFT);

        if (isAdmin) {
            scopeBox.getItems().addAll("My dashboard", "System-wide");
            scopeBox.setValue("My dashboard");
            styleControl(scopeBox);
            scopeBox.setPrefWidth(155);
            header.getChildren().add(scopeBox);
        }

        refreshButton.setStyle(SECONDARY_BUTTON);
        exportButton.setStyle(SECONDARY_BUTTON);
        exportPdfButton.setStyle(PRIMARY_BUTTON);

        exportButton.setDisable(true);
        exportPdfButton.setDisable(true);

        header.getChildren().addAll(
                refreshButton,
                exportButton,
                exportPdfButton
        );

        // Filters
        Label filterTitle = new Label("Filter statistics");
        filterTitle.setStyle(
                "-fx-font-size: 15px;"
                + "-fx-font-weight: bold;"
                + "-fx-text-fill: " + NAVY + ";"
        );

        fromPicker.setPromptText("From date");
        toPicker.setPromptText("To date");
        categoryBox.setPromptText("Category");
        statusBox.setPromptText("Report status");

        styleControl(fromPicker);
        styleControl(toPicker);
        styleControl(categoryBox);
        styleControl(statusBox);

        fromPicker.setPrefWidth(145);
        toPicker.setPrefWidth(145);
        categoryBox.setPrefWidth(180);
        statusBox.setPrefWidth(165);

        if (isAdmin) {
            categoryBox.getItems().setAll(reportService.getCategories());
            statusBox.getItems().setAll(ReportStatus.values());
        }

        applyButton.setStyle(PRIMARY_BUTTON);
        clearButton.setStyle(SECONDARY_BUTTON);

        filterBar.getChildren().addAll(
                fromPicker,
                toPicker,
                categoryBox,
                statusBox,
                applyButton,
                clearButton
        );

        filterPanel.getChildren().addAll(filterTitle, filterBar);
        filterPanel.setPadding(new Insets(19));
        filterPanel.setStyle(CARD);

        updateFilterVisibility();

        // Error message
        message.setStyle(
                "-fx-text-fill: #c45e5e;"
                + "-fx-font-size: 12px;"
        );
        message.setWrapText(true);

        // Statistics cards
        HBox tiles = new HBox(14,
                tile("LOST REPORTS", lostValue, "#d18b79"),
                tile("FOUND REPORTS", foundValue, "#829b83"),
                tile("OPEN CLAIMS", claimsValue, "#d5a45f"),
                tile("RETURNED ITEMS", returnedValue, "#718da9")
        );

        tiles.setAlignment(Pos.CENTER_LEFT);

        // Charts
        styleChart(categoryChart);
        styleChart(timelineChart);

        outcomeChart.setTitle("");
        outcomeChart.setAnimated(false);
        outcomeChart.setLabelsVisible(true);
        outcomeChart.setLegendVisible(true);
        outcomeChart.setPrefSize(470, 310);

        VBox categoryCard = chartCard(
                "Reports by category",
                "Distribution of reported items",
                categoryChart
        );

        VBox timelineCard = chartCard(
                "Reports over time",
                "Daily reporting activity",
                timelineChart
        );

        VBox outcomeCard = chartCard(
                "Claim outcomes",
                "Breakdown of claim decisions",
                outcomeChart
        );

        Label gaugeTitle = new Label("Return rate");
        gaugeTitle.setStyle(
                "-fx-font-size: 16px;"
                + "-fx-font-weight: bold;"
                + "-fx-text-fill: " + NAVY + ";"
        );

        Label gaugeSubtitle = new Label(
                "Percentage of found items successfully returned"
        );
        gaugeSubtitle.setStyle(
                "-fx-font-size: 11px;"
                + "-fx-text-fill: " + MUTED + ";"
        );

        VBox gaugeCard = new VBox(8,
                gaugeTitle,
                gaugeSubtitle,
                gauge.getNode()
        );

        gaugeCard.setAlignment(Pos.TOP_CENTER);
        gaugeCard.setPadding(new Insets(20));
        gaugeCard.setMinWidth(0);
        gaugeCard.setPrefSize(470, 355);
        gaugeCard.setStyle(CARD);

        HBox.setHgrow(categoryCard, Priority.ALWAYS);
        HBox.setHgrow(timelineCard, Priority.ALWAYS);
        HBox.setHgrow(outcomeCard, Priority.ALWAYS);
        HBox.setHgrow(gaugeCard, Priority.ALWAYS);

        HBox firstChartRow = new HBox(16,
                categoryCard,
                timelineCard
        );

        HBox secondChartRow = new HBox(16,
                outcomeCard,
                gaugeCard
        );

        // Main layout
        content.setPadding(new Insets(28));
        content.setFillWidth(true);

        content.getChildren().addAll(
                header,
                filterPanel,
                progressBox.getNode(),
                message,
                tiles,
                firstChartRow,
                secondChartRow
        );

        root.setFitToWidth(true);
        root.setPannable(true);
        root.setStyle(
                "-fx-background-color: " + BACKGROUND + ";"
                + "-fx-background: " + BACKGROUND + ";"
        );

        // Events
        refreshButton.setOnAction(e -> refresh());
        applyButton.setOnAction(e -> refresh());
        clearButton.setOnAction(e -> clearFilters());

        exportButton.setOnAction(e -> export());

        exportPdfButton.setOnAction(e -> {
            if (lastSnapshot == null) return;

            try {
                PdfExportService pdfService = new PdfExportService();
                Path file = pdfService.exportPdf(lastSnapshot);

                new Alert(
                        Alert.AlertType.INFORMATION,
                        "Saved PDF to " + file.toAbsolutePath()
                ).showAndWait();

            } catch (AppException ex) {
                message.setText(ex.getMessage());
            }
        });

        scopeBox.valueProperty().addListener(
                (obs, oldValue, newValue) -> {
                    updateFilterVisibility();
                    refresh();
                }
        );

        refresh();
    }

    public ScrollPane getRoot() {
        return root;
    }

    // ---------- Loading ----------

    private boolean systemWide() {
        return isAdmin && "System-wide".equals(scopeBox.getValue());
    }

    private StatsFilter buildFilter() {

        StatsFilter f = new StatsFilter();

        if (systemWide()) {
            f.from = fromPicker.getValue();
            f.to = toPicker.getValue();
            f.status = statusBox.getValue();

            if (categoryBox.getValue() != null) {
                f.categoryId = categoryBox.getValue().getId();
            }

        } else {
            f.userId = Session.get().getUser().getId();
        }

        return f;
    }

    private void refresh() {

        StatsFilter f = buildFilter();

        if (f.from != null && f.to != null && f.from.isAfter(f.to)) {
            message.setText(
                    "The start date must be before the end date."
            );
            return;
        }

        message.setText("");

        if (currentTask != null && currentTask.isRunning()) {
            currentTask.cancel(true);
        }

        StatisticsTask task = new StatisticsTask(service, f);
        currentTask = task;

        task.setOnSucceeded(e -> {
            lastSnapshot = task.getValue();
            show(lastSnapshot);
        });

        task.setOnFailed(e -> {
            Throwable error = task.getException();
            message.setText(
                    error == null
                    ? "Unable to load statistics."
                    : error.getMessage()
            );
        });

        progressBox.watch(task);

        Thread thread = new Thread(task, "statistics");
        thread.setDaemon(true);
        thread.start();
    }

    // ---------- Display statistics ----------

    private void show(StatsSnapshot s) {

        lostValue.setText(String.valueOf(s.getLostReports()));
        foundValue.setText(String.valueOf(s.getFoundReports()));
        claimsValue.setText(String.valueOf(s.getOpenClaims()));
        returnedValue.setText(String.valueOf(s.getReturnedItems()));

        XYChart.Series<String, Number> byCategory =
                new XYChart.Series<>();

        for (Map.Entry<String, Integer> e
                : s.getReportsByCategory().entrySet()) {

            byCategory.getData().add(
                    new XYChart.Data<>(e.getKey(), e.getValue())
            );
        }

        categoryChart.getData().clear();
        categoryChart.getData().add(byCategory);

        XYChart.Series<String, Number> perDay =
                new XYChart.Series<>();

        for (Map.Entry<LocalDate, Integer> e
                : s.getReportsPerDay().entrySet()) {

            perDay.getData().add(
                    new XYChart.Data<>(
                            e.getKey().toString(),
                            e.getValue()
                    )
            );
        }

        timelineChart.getData().clear();
        timelineChart.getData().add(perDay);

        outcomeChart.getData().clear();

        for (Map.Entry<String, Integer> e
                : s.getClaimOutcomes().entrySet()) {

            outcomeChart.getData().add(
                    new PieChart.Data(
                            e.getKey() + " (" + e.getValue() + ")",
                            e.getValue()
                    )
            );
        }

        gauge.setRate(
                s.getReturnRate(),
                s.getReturnedItems(),
                s.getFoundReports()
        );

        exportButton.setDisable(false);
        exportPdfButton.setDisable(false);
    }

    // ---------- Actions ----------

    private void clearFilters() {

        fromPicker.setValue(null);
        toPicker.setValue(null);
        categoryBox.setValue(null);
        statusBox.setValue(null);

        refresh();
    }

    private void updateFilterVisibility() {

        boolean visible = systemWide();

        filterPanel.setVisible(visible);
        filterPanel.setManaged(visible);
    }

    private void export() {

        try {
            Path file = service.exportCsv(lastSnapshot);

            new Alert(
                    Alert.AlertType.INFORMATION,
                    "Saved to " + file.toAbsolutePath()
            ).showAndWait();

        } catch (AppException ex) {
            message.setText(ex.getMessage());
        }
    }

    // ---------- UI Components ----------

    private VBox tile(
            String caption,
            Label value,
            String accent
    ) {

        Label name = new Label(caption);
        name.setStyle(
                "-fx-text-fill: " + MUTED + ";"
                + "-fx-font-size: 10px;"
                + "-fx-font-weight: bold;"
        );

        value.setStyle(
                "-fx-font-size: 31px;"
                + "-fx-font-weight: bold;"
                + "-fx-text-fill: " + NAVY + ";"
        );

        Region line = new Region();
        line.setPrefHeight(4);
        line.setMaxWidth(38);
        line.setStyle(
                "-fx-background-color: " + accent + ";"
                + "-fx-background-radius: 5;"
        );

        VBox box = new VBox(11, line, name, value);

        box.setPadding(new Insets(19));
        box.setMinWidth(0);
        box.setPrefHeight(125);
        box.setMaxWidth(Double.MAX_VALUE);
        box.setStyle(CARD);

        HBox.setHgrow(box, Priority.ALWAYS);

        return box;
    }

    private VBox chartCard(
            String title,
            String subtitle,
            Node chart
    ) {

        Label heading = new Label(title);
        heading.setStyle(
                "-fx-font-size: 16px;"
                + "-fx-font-weight: bold;"
                + "-fx-text-fill: " + NAVY + ";"
        );

        Label description = new Label(subtitle);
        description.setStyle(
                "-fx-font-size: 11px;"
                + "-fx-text-fill: " + MUTED + ";"
        );

        VBox header = new VBox(4, heading, description);

        VBox card = new VBox(14, header, chart);
        card.setPadding(new Insets(20));
        card.setMinWidth(0);
        card.setPrefHeight(355);
        card.setMaxWidth(Double.MAX_VALUE);
        card.setStyle(CARD);

        VBox.setVgrow(chart, Priority.ALWAYS);

        return card;
    }

    private void styleChart(XYChart<String, Number> chart) {

        chart.setTitle("");
        chart.setLegendVisible(false);
        chart.setAnimated(false);
        chart.setPrefSize(470, 310);
        chart.setMinSize(0, 280);

        chart.setStyle(
                "-fx-background-color: transparent;"
                + "-fx-text-fill: " + TEXT + ";"
        );

        chart.getXAxis().setStyle(
                "-fx-tick-label-fill: " + MUTED + ";"
                + "-fx-font-size: 10px;"
        );

        chart.getYAxis().setStyle(
                "-fx-tick-label-fill: " + MUTED + ";"
                + "-fx-font-size: 10px;"
        );

        chart.getYAxis().setLabel("");
        chart.getXAxis().setLabel("");
    }

    private void styleControl(Control control) {

        control.setStyle(
                "-fx-background-color: #f8f9f6;"
                + "-fx-border-color: " + BORDER + ";"
                + "-fx-border-radius: 7;"
                + "-fx-background-radius: 7;"
                + "-fx-text-fill: " + TEXT + ";"
                + "-fx-font-size: 12px;"
        );
    }

    private static final String PRIMARY_BUTTON =
            "-fx-background-color: #829b83;"
            + "-fx-text-fill: white;"
            + "-fx-font-weight: bold;"
            + "-fx-font-size: 12px;"
            + "-fx-padding: 10 16 10 16;"
            + "-fx-background-radius: 8;"
            + "-fx-cursor: hand;";

    private static final String SECONDARY_BUTTON =
            "-fx-background-color: white;"
            + "-fx-text-fill: #344258;"
            + "-fx-font-size: 12px;"
            + "-fx-padding: 10 14 10 14;"
            + "-fx-border-color: #e8eae5;"
            + "-fx-border-radius: 8;"
            + "-fx-background-radius: 8;"
            + "-fx-cursor: hand;";

    //whole numbers only
    private static NumberAxis countAxis() {

        NumberAxis axis = new NumberAxis();

        axis.setMinorTickVisible(false);
        axis.setForceZeroInRange(true);

        axis.setTickLabelFormatter(
                new StringConverter<Number>() {

                    @Override
                    public String toString(Number n) {

                        double v = n.doubleValue();

                        return v == Math.rint(v)
                                ? String.valueOf((int) v)
                                : "";
                    }

                    @Override
                    public Number fromString(String s) {
                        return Double.parseDouble(s);
                    }
                }
        );

        return axis;
    }
}
