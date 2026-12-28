package lostfound.ui.claim;

import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import lostfound.exception.AppException;
import lostfound.model.FoundReport;
import lostfound.model.Report;
import lostfound.service.ClaimService;
import lostfound.service.ReportService;
import lostfound.ui.common.MainShell;

public class ClaimFormView {

    private final ClaimService claimService = new ClaimService();
    private final ReportService reportService = new ReportService();

    private final VBox box = new VBox(14);
    private final ScrollPane scroll = new ScrollPane(box);

    private final TextField answerField = new TextField();
    private final TextArea explanationArea = new TextArea();
    private final TextArea detailsArea = new TextArea();
    private final Label message = new Label();

    public ClaimFormView(MainShell shell, int reportId) {
        box.setPadding(new Insets(28));
        box.setMaxWidth(620);
        box.setStyle("-fx-background-color: #f5f5f0;");

        scroll.setFitToWidth(true);
        scroll.setStyle(
                "-fx-background-color: transparent;"
                + "-fx-background: transparent;"
                + "-fx-border-color: transparent;"
        );

        Button back = new Button("← Back to report");
        back.setStyle(
                "-fx-background-color: transparent;"
                + "-fx-text-fill: #536477;"
                + "-fx-font-size: 13px;"
                + "-fx-padding: 6 0;"
                + "-fx-cursor: hand;"
        );
        back.setOnAction(e -> shell.showDetails(reportId));

        box.getChildren().add(back);

        Report r;
        try {
            r = reportService.getById(reportId);
        } catch (AppException ex) {
            message.setText(ex.getMessage());
            box.getChildren().add(message);
            return;
        }

        if (!(r instanceof FoundReport)) {
            Label error = new Label("Only found items can be claimed.");
            error.setStyle("-fx-text-fill: #b94a48; -fx-font-size: 14px;");
            box.getChildren().add(error);
            return;
        }

        FoundReport found = (FoundReport) r;

        Label heading = new Label("Submit a claim");
        heading.setStyle(
                "-fx-font-size: 25px;"
                + "-fx-font-weight: bold;"
                + "-fx-text-fill: #263449;"
        );

        Label itemTitle = new Label(found.getTitle());
        itemTitle.setWrapText(true);
        itemTitle.setStyle(
                "-fx-font-size: 16px;"
                + "-fx-font-weight: bold;"
                + "-fx-text-fill: #829b83;"
        );

        Label questionLabel = new Label("Verification question");
        questionLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #263449;");

        Label question = new Label(found.getVerificationQuestion());
        question.setWrapText(true);
        question.setStyle(
                "-fx-font-size: 14px;"
                + "-fx-text-fill: #536477;"
                + "-fx-background-color: #e9eee6;"
                + "-fx-background-radius: 10;"
                + "-fx-padding: 14;"
        );

        styleField(answerField);
        answerField.setPromptText("Your answer");

        styleArea(explanationArea, 4);
        explanationArea.setPromptText(
                "Explain why this item belongs to you. Only the finder will see this."
        );

        styleArea(detailsArea, 3);
        detailsArea.setPromptText(
                "Optional: marks, contents, serial number, or other identifying details."
        );

        Label explanationLabel = fieldLabel("Ownership explanation");
        Label detailsLabel = fieldLabel("Identifying details");

        Label privacy = new Label(
                "Your answers are private. They are shown only to you and to the finder."
        );
        privacy.setWrapText(true);
        privacy.setStyle("-fx-text-fill: #82908b; -fx-font-size: 12px;");

        Button submit = new Button("Submit claim");
        submit.setStyle(
                "-fx-background-color: #829b83;"
                + "-fx-text-fill: white;"
                + "-fx-font-weight: bold;"
                + "-fx-background-radius: 8;"
                + "-fx-padding: 11 24;"
                + "-fx-cursor: hand;"
        );
        submit.setOnAction(e -> submit(shell, reportId));

        message.setStyle("-fx-text-fill: #b94a48; -fx-font-size: 13px;");
        message.setWrapText(true);

        VBox formCard = new VBox(
                12,
                heading,
                itemTitle,
                questionLabel,
                question,
                answerField,
                explanationLabel,
                explanationArea,
                detailsLabel,
                detailsArea,
                privacy,
                submit,
                message
        );

        formCard.setPadding(new Insets(24));
        formCard.setStyle(
                "-fx-background-color: white;"
                + "-fx-background-radius: 14;"
                + "-fx-border-color: #e6e9e2;"
                + "-fx-border-radius: 14;"
        );

        box.getChildren().add(formCard);
    }

    public ScrollPane getRoot() {
        return scroll;
    }

    private void submit(MainShell shell, int reportId) {
        try {
            claimService.submit(
                    reportId,
                    answerField.getText(),
                    explanationArea.getText(),
                    detailsArea.getText()
            );

            new Alert(
                    Alert.AlertType.INFORMATION,
                    "Your claim was sent to the finder."
            ).showAndWait();

            shell.showClaims();

        } catch (AppException ex) {
            message.setText(ex.getMessage());
        }
    }

    private void styleField(TextField field) {
        field.setStyle(
                "-fx-background-color: #f8f9f6;"
                + "-fx-border-color: #dce2d9;"
                + "-fx-border-radius: 8;"
                + "-fx-background-radius: 8;"
                + "-fx-padding: 11;"
                + "-fx-font-size: 13px;"
        );
    }

    private void styleArea(TextArea area, int rows) {
        area.setPrefRowCount(rows);
        area.setWrapText(true);
        area.setStyle(
                "-fx-control-inner-background: #f8f9f6;"
                + "-fx-background-color: #f8f9f6;"
                + "-fx-border-color: #dce2d9;"
                + "-fx-border-radius: 8;"
                + "-fx-background-radius: 8;"
                + "-fx-font-size: 13px;"
        );
    }

    private Label fieldLabel(String text) {
        Label label = new Label(text);
        label.setStyle("-fx-font-weight: bold; -fx-text-fill: #263449;");
        return label;
    }
}