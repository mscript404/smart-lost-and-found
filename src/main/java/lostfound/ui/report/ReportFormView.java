package lostfound.ui.report;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.util.Optional;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import lostfound.exception.AppException;
import lostfound.model.Category;
import lostfound.model.FoundReport;
import lostfound.model.LostReport;
import lostfound.model.Report;
import lostfound.service.ReportService;
import lostfound.ui.common.MainShell;
import lostfound.util.ImageUtil;

public class ReportFormView {

    private MainShell shell;
    private ReportService service = new ReportService();
    private Report existing;
    private String currentPhotoPath;

    private ScrollPane scroll;

    private ComboBox<String> typeBox = new ComboBox<>();
    private TextField titleField = new TextField();
    private ComboBox<Category> categoryBox = new ComboBox<>();
    private TextArea descriptionArea = new TextArea();

    private TextField colorField = new TextField();
    private TextField brandField = new TextField();
    private TextField featuresField = new TextField();
    private TextField locationField = new TextField();

    private DatePicker datePicker = new DatePicker(LocalDate.now());

    private File selectedPhoto;
    private Label photoLabel = new Label("No photo selected");

    private Label questionLabel;
    private TextField questionField = new TextField();

    private Label answerLabel;
    private TextField answerField = new TextField();

    private Button removePhotoButton = new Button("Remove");
    private Button saveButton = new Button("Save report");

    private Label message = new Label();

    public ReportFormView(MainShell shell) {
        this(shell, null);
    }

    public ReportFormView(MainShell shell, Report existing) {
        this.shell = shell;
        this.existing = existing;

        typeBox.getItems().addAll(Report.LOST, Report.FOUND);
        typeBox.setValue(Report.LOST);

        categoryBox.getItems().setAll(service.getCategories());
        categoryBox.setPromptText("Choose a category");

        descriptionArea.setPrefRowCount(4);
        descriptionArea.setWrapText(true);
        descriptionArea.setPromptText("Describe the item in more detail...");

        titleField.setPromptText("Give your report a clear title");
        colorField.setPromptText("e.g. Black, silver...");
        brandField.setPromptText("e.g. Samsung, Nike...");
        featuresField.setPromptText("Any unique details that identify the item?");
        locationField.setPromptText("Where was it lost or found?");

        questionField.setPromptText("Something only the real owner would know");
        answerField.setPromptText("Never shown publicly");

        questionLabel = createLabel("Private question");
        answerLabel = createLabel("Expected answer");

        typeBox.valueProperty().addListener(
                (obs, oldV, newV) ->
                        showFoundFields(Report.FOUND.equals(newV))
        );

        showFoundFields(false);

        // Heading
        Label heading = new Label(
                existing == null ? "Create a report" : "Edit your report"
        );

        heading.setStyle(
                "-fx-font-size: 26px;"
                + "-fx-font-weight: bold;"
                + "-fx-text-fill: #263449;"
        );

        Label subtitle = new Label(
                existing == null
                        ? "Provide the details below to report a lost or found item."
                        : "Update the information associated with this report."
        );

        subtitle.setWrapText(true);
        subtitle.setStyle(
                "-fx-font-size: 13px;"
                + "-fx-text-fill: #788078;"
        );

        // Form grid
        GridPane grid = new GridPane();

        grid.setHgap(16);
        grid.setVgap(13);
        grid.setMaxWidth(650);

        int row = 0;

        grid.addRow(row++, createLabel("Report type"), typeBox);
        grid.addRow(row++, createLabel("Title"), titleField);
        grid.addRow(row++, createLabel("Category"), categoryBox);
        grid.addRow(row++, createLabel("Description"), descriptionArea);
        grid.addRow(row++, createLabel("Color"), colorField);
        grid.addRow(row++, createLabel("Brand"), brandField);
        grid.addRow(row++, createLabel("Distinguishing features"), featuresField);
        grid.addRow(row++, createLabel("Location"), locationField);
        grid.addRow(row++, createLabel("Date"), datePicker);

        // Photo controls
        Label photoPrompt = new Label("Add a photo of the item if available.");

        photoPrompt.setStyle(
                "-fx-font-size: 11px;"
                + "-fx-text-fill: #788078;"
        );

        Button photoButton = new Button("Choose photo");

        photoButton.setStyle(
                "-fx-background-color: #eef1e9;"
                + "-fx-text-fill: #536b55;"
                + "-fx-font-weight: bold;"
                + "-fx-background-radius: 8;"
                + "-fx-padding: 8 14 8 14;"
                + "-fx-cursor: hand;"
        );

        photoButton.setOnAction(e -> choosePhoto());

        removePhotoButton.setStyle(
                "-fx-background-color: transparent;"
                + "-fx-text-fill: #b85c5c;"
                + "-fx-font-size: 11px;"
                + "-fx-cursor: hand;"
        );

        showRemoveButton(false);
        removePhotoButton.setOnAction(e -> clearPhoto());

        photoLabel.setWrapText(true);
        photoLabel.setMaxWidth(220);
        photoLabel.setStyle(
                "-fx-font-size: 11px;"
                + "-fx-text-fill: #788078;"
        );

        HBox photoButtons = new HBox(
                10,
                photoButton,
                removePhotoButton
        );

        photoButtons.setAlignment(Pos.CENTER_LEFT);

        VBox photoContainer = new VBox(
                7,
                photoPrompt,
                photoButtons,
                photoLabel
        );

        grid.addRow(
                row++,
                createLabel("Photo"),
                photoContainer
        );

        // Private verification fields
        grid.addRow(row++, questionLabel, questionField);
        grid.addRow(row++, answerLabel, answerField);

        // Make input controls fill the available space
        for (Node node : grid.getChildren()) {
            if (node instanceof TextField
                    || node instanceof TextArea
                    || node instanceof ComboBox
                    || node instanceof DatePicker) {

                GridPane.setHgrow(node, Priority.ALWAYS);
            }
        }

        // Input styling
        String fieldStyle =
                "-fx-background-color: #fafbf8;"
                + "-fx-background-radius: 8;"
                + "-fx-border-color: #e1e6dc;"
                + "-fx-border-radius: 8;"
                + "-fx-padding: 9;"
                + "-fx-font-size: 12px;";

        typeBox.setStyle(fieldStyle);
        titleField.setStyle(fieldStyle);
        categoryBox.setStyle(fieldStyle);
        descriptionArea.setStyle(fieldStyle);
        colorField.setStyle(fieldStyle);
        brandField.setStyle(fieldStyle);
        featuresField.setStyle(fieldStyle);
        locationField.setStyle(fieldStyle);
        datePicker.setStyle(fieldStyle);
        questionField.setStyle(fieldStyle);
        answerField.setStyle(fieldStyle);

        descriptionArea.setPrefHeight(95);
        titleField.setPrefHeight(38);

        // Save button
        saveButton.setText(
                existing == null ? "Submit report" : "Save changes"
        );

        saveButton.setStyle(
                "-fx-background-color: #263449;"
                + "-fx-text-fill: white;"
                + "-fx-font-size: 13px;"
                + "-fx-font-weight: bold;"
                + "-fx-background-radius: 8;"
                + "-fx-padding: 11 25 11 25;"
                + "-fx-cursor: hand;"
        );

        saveButton.setOnAction(e -> save());

        // Error message
        message.setWrapText(true);
        message.setStyle(
                "-fx-text-fill: #b85c5c;"
                + "-fx-font-size: 12px;"
        );

        VBox formCard = new VBox(
                18,
                grid,
                saveButton,
                message
        );

        formCard.setPadding(new Insets(24));
        formCard.setMaxWidth(740);
        formCard.setStyle(
                "-fx-background-color: #ffffff;"
                + "-fx-background-radius: 14;"
                + "-fx-border-color: #e7e9e2;"
                + "-fx-border-radius: 14;"
                + "-fx-effect: dropshadow(gaussian, rgba(38,52,73,0.07), 12, 0, 0, 3);"
        );

        VBox content = new VBox(
                8,
                heading,
                subtitle,
                formCard
        );

        content.setPadding(new Insets(25));
        content.setStyle("-fx-background-color: #f5f5f0;");

        scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setStyle(
                "-fx-background-color: transparent;"
                + "-fx-background: transparent;"
                + "-fx-border-color: transparent;"
        );

        if (existing != null) {
            fill(existing);
        }
    }

    private Label createLabel(String text) {
        Label label = new Label(text);

        label.setStyle(
                "-fx-text-fill: #344253;"
                + "-fx-font-size: 12px;"
                + "-fx-font-weight: bold;"
        );

        label.setMinWidth(150);
        label.setWrapText(true);

        return label;
    }

    public ScrollPane getRoot() {
        return scroll;
    }

    // ---------- loading existing report ----------

    private void fill(Report r) {
        typeBox.setValue(r.getType());
        typeBox.setDisable(true);

        titleField.setText(r.getTitle());

        for (Category c : categoryBox.getItems()) {
            if (c.getId() == r.getCategory().getId()) {
                categoryBox.setValue(c);
            }
        }

        descriptionArea.setText(r.getDescription());
        colorField.setText(r.getColor());
        brandField.setText(r.getBrand());
        featuresField.setText(r.getDistinguishingFeatures());
        locationField.setText(r.getLocationDescription());
        datePicker.setValue(r.getEventDate());

        if (r instanceof FoundReport) {
            FoundReport f = (FoundReport) r;

            questionField.setText(f.getVerificationQuestion());
            answerField.setText(f.getVerificationAnswer());
        }

        if (r.getPhotoPath() != null && !r.getPhotoPath().isBlank()) {
            currentPhotoPath = r.getPhotoPath();

            photoLabel.setText("Current photo will be kept");
            photoLabel.setStyle("-fx-text-fill: #536b55;");

            showRemoveButton(true);
        }
    }

    // ---------- conditional fields ----------

    private void showFoundFields(boolean visible) {
        for (Node node : new Node[]{
            questionLabel,
            questionField,
            answerLabel,
            answerField
        }) {
            node.setVisible(visible);
            node.setManaged(visible);
        }
    }

    private void showRemoveButton(boolean visible) {
        removePhotoButton.setVisible(visible);
        removePhotoButton.setManaged(visible);
    }

    // ---------- photo handling ----------

    private void choosePhoto() {
        FileChooser fileChooser = new FileChooser();

        fileChooser.setTitle("Select item photo");

        fileChooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter(
                        "Image Files",
                        "*.png",
                        "*.jpg",
                        "*.jpeg",
                        "*.gif"
                )
        );

        File file = fileChooser.showOpenDialog(
                scroll.getScene().getWindow()
        );

        if (file != null) {
            selectedPhoto = file;

            photoLabel.setText(file.getName());
            photoLabel.setStyle("-fx-text-fill: #536b55;");

            showRemoveButton(true);
        }
    }

    private void clearPhoto() {
        selectedPhoto = null;
        currentPhotoPath = null;

        photoLabel.setText("No photo selected");
        photoLabel.setStyle("-fx-text-fill: #788078;");

        showRemoveButton(false);
    }

    // ---------- saving ----------

    private void save() {
        try {
            Report r = Report.LOST.equals(typeBox.getValue())
                    ? new LostReport()
                    : new FoundReport();

            r.setTitle(titleField.getText().trim());
            r.setCategory(categoryBox.getValue());

            r.setDescription(clean(descriptionArea.getText()));
            r.setColor(clean(colorField.getText()));
            r.setBrand(clean(brandField.getText()));
            r.setDistinguishingFeatures(clean(featuresField.getText()));
            r.setLocationDescription(clean(locationField.getText()));
            r.setEventDate(datePicker.getValue());

            if (r instanceof FoundReport) {
                FoundReport f = (FoundReport) r;

                f.setVerificationQuestion(clean(questionField.getText()));
                f.setVerificationAnswer(clean(answerField.getText()));
            }

            if (!confirm(
                    existing == null
                            ? "Submit this report?"
                            : "Save the changes?"
            )) {
                return;
            }

            // A newly selected photo replaces the previous photo.
            // Otherwise, the existing photo is kept.
            String photoPath = currentPhotoPath;

            if (selectedPhoto != null) {
                try {
                    photoPath = ImageUtil.copyToUploads(selectedPhoto);
                } catch (IOException ex) {
                    message.setText("Could not save the photo file.");
                    return;
                }
            }

            r.setPhotoPath(photoPath);

            if (existing == null) {
                service.create(r);

                new Alert(
                        Alert.AlertType.INFORMATION,
                        "Report saved."
                ).showAndWait();

                shell.showMine();

            } else {
                r.setId(existing.getId());
                r.setUserId(existing.getUserId());
                r.setStatus(existing.getStatus());

                service.update(r);

                new Alert(
                        Alert.AlertType.INFORMATION,
                        "Changes saved."
                ).showAndWait();

                shell.showDetails(existing.getId());
            }

        } catch (AppException ex) {
            message.setText(ex.getMessage());
        }
    }

    // ---------- helpers ----------

    private String clean(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }

        return text.trim();
    }

    private boolean confirm(String text) {
        Alert alert = new Alert(
                Alert.AlertType.CONFIRMATION,
                text
        );

        Optional<ButtonType> answer = alert.showAndWait();

        return answer.isPresent()
                && answer.get() == ButtonType.OK;
    }
}