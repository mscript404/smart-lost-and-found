package lostfound.ui.report;

import java.io.File;
import java.util.Optional;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import lostfound.app.Session;
import lostfound.exception.AppException;
import lostfound.model.FoundReport;
import lostfound.model.Report;
import lostfound.model.ReportStatus;
import lostfound.service.ReportService;
import lostfound.ui.common.MainShell;

public class ReportDetailsView {

    private ReportService service = new ReportService();

    private MainShell shell;

    private VBox box = new VBox(16);
    private ScrollPane scroll = new ScrollPane(box);

    private Label message = new Label();

    public ReportDetailsView(MainShell shell, int reportId) {
        this.shell = shell;

        box.setPadding(new Insets(25));
        box.setStyle("-fx-background-color: #f5f5f0;");

        scroll.setFitToWidth(true);
        scroll.setStyle(
                "-fx-background-color: transparent;"
                + "-fx-background: transparent;"
                + "-fx-border-color: transparent;"
        );

        message.setWrapText(true);
        message.setStyle(
                "-fx-text-fill: #b85c5c;"
                + "-fx-font-size: 13px;"
        );

        Button back = new Button("← Back");

        back.setStyle(
                "-fx-background-color: transparent;"
                + "-fx-text-fill: #536b55;"
                + "-fx-font-size: 13px;"
                + "-fx-font-weight: bold;"
                + "-fx-padding: 8 4 8 4;"
                + "-fx-cursor: hand;"
        );

        box.getChildren().add(back);

        try {
            Report r = service.getById(reportId);

            boolean mine =
                    r.getUserId() == Session.get().getUser().getId();

            back.setOnAction(e -> {
                if (mine) {
                    shell.showMine();
                } else {
                    shell.showBrowse();
                }
            });

            // Report title
            Label title = new Label(r.getTitle());

            title.setWrapText(true);
            title.setStyle(
                    "-fx-font-size: 27px;"
                    + "-fx-font-weight: bold;"
                    + "-fx-text-fill: #263449;"
            );

            // Type and status badges
            Label typeBadge = new Label(r.getType());

            String typeColor = r.getType().equals(Report.LOST)
                    ? "#b85c5c"
                    : "#66876b";

            typeBadge.setStyle(
                    "-fx-background-color: " + typeColor + ";"
                    + "-fx-text-fill: white;"
                    + "-fx-font-size: 11px;"
                    + "-fx-font-weight: bold;"
                    + "-fx-padding: 6 12 6 12;"
                    + "-fx-background-radius: 20;"
            );

            Label statusBadge = new Label(r.getStatus().toString());

            statusBadge.setStyle(
                    "-fx-background-color: #eef1e9;"
                    + "-fx-text-fill: #536b55;"
                    + "-fx-font-size: 11px;"
                    + "-fx-font-weight: bold;"
                    + "-fx-padding: 6 12 6 12;"
                    + "-fx-background-radius: 20;"
            );

            HBox badges = new HBox(8, typeBadge, statusBadge);
            badges.setAlignment(Pos.CENTER_LEFT);

            VBox heading = new VBox(10, badges, title);

            box.getChildren().add(heading);

            // Report photo
            if (r.getPhotoPath() != null
                    && !r.getPhotoPath().isBlank()) {

                File imgFile = new File(r.getPhotoPath());

                if (imgFile.exists()) {
                    ImageView imgView = new ImageView(
                            new Image(imgFile.toURI().toString())
                    );

                    imgView.setFitWidth(520);
                    imgView.setFitHeight(350);
                    imgView.setPreserveRatio(true);
                    imgView.setSmooth(true);

                    VBox imageContainer = new VBox(imgView);
                    imageContainer.setPadding(new Insets(10));
                    imageContainer.setAlignment(Pos.CENTER_LEFT);
                    imageContainer.setStyle(
                            "-fx-background-color: #ffffff;"
                            + "-fx-background-radius: 12;"
                            + "-fx-border-color: #e7e9e2;"
                            + "-fx-border-radius: 12;"
                    );

                    box.getChildren().add(imageContainer);
                }
            }

            // Report information
            VBox information = new VBox(12);

            information.setPadding(new Insets(20));
            information.setStyle(
                    "-fx-background-color: #ffffff;"
                    + "-fx-background-radius: 12;"
                    + "-fx-border-color: #e7e9e2;"
                    + "-fx-border-radius: 12;"
            );

            Label informationTitle = new Label("Report information");

            informationTitle.setStyle(
                    "-fx-font-size: 17px;"
                    + "-fx-font-weight: bold;"
                    + "-fx-text-fill: #263449;"
            );

            information.getChildren().addAll(
                    informationTitle,
                    line("Category", r.getCategory().getName())
            );

            addInformation(information, "Description", r.getDescription());
            addInformation(information, "Color", r.getColor());
            addInformation(information, "Brand", r.getBrand());
            addInformation(information, "Distinguishing features",
                    r.getDistinguishingFeatures());
            addInformation(information, "Location",
                    r.getLocationDescription());

            information.getChildren().add(
                    line(r.getDateLabel(), r.getEventDate().toString())
            );

            if (r.getCreatedAt() != null) {
                information.getChildren().add(
                        line("Created",
                                r.getCreatedAt().toString().replace('T', ' '))
                );
            }

            if (r.getUpdatedAt() != null) {
                information.getChildren().add(
                        line("Last updated",
                                r.getUpdatedAt().toString().replace('T', ' '))
                );
            }

            box.getChildren().add(information);

            // Private verification information
            if (r instanceof FoundReport && mine) {
                FoundReport f = (FoundReport) r;

                VBox privateInformation = new VBox(12);
                privateInformation.setPadding(new Insets(20));
                privateInformation.setStyle(
                        "-fx-background-color: #eef1e9;"
                        + "-fx-background-radius: 12;"
                        + "-fx-border-color: #dce5d8;"
                        + "-fx-border-radius: 12;"
                );

                Label privateTitle = new Label("Private verification details");

                privateTitle.setStyle(
                        "-fx-font-size: 16px;"
                        + "-fx-font-weight: bold;"
                        + "-fx-text-fill: #536b55;"
                );

                privateInformation.getChildren().addAll(
                        privateTitle,
                        line("Your private question",
                                f.getVerificationQuestion()),
                        line("Your private answer",
                                f.getVerificationAnswer())
                );

                box.getChildren().add(privateInformation);
            }

            // Claim action
            if (r instanceof FoundReport
                    && !mine
                    && r.getStatus() == ReportStatus.OPEN) {

                Button claim = styledButton(
                        "Claim this item",
                        "#66876b"
                );

                claim.setOnAction(e -> shell.showClaimForm(reportId));

                box.getChildren().add(claim);
            }

            // Owner actions
            if (mine) {
                addOwnerActions(r);
            }

            // Admin actions
            if (Session.get().getUser().isAdmin()) {
                addAdminActions(r);
            }

        } catch (AppException ex) {
            Label error = new Label(ex.getMessage());

            error.setWrapText(true);
            error.setStyle(
                    "-fx-text-fill: #b85c5c;"
                    + "-fx-font-size: 14px;"
            );

            box.getChildren().add(error);
        }

        box.getChildren().add(message);
    }

    public ScrollPane getRoot() {
        return scroll;
    }

    // ---------- owner actions ----------

    private void addOwnerActions(Report r) {

        VBox actionSection = new VBox(12);

        Label actionTitle = new Label("Manage report");

        actionTitle.setStyle(
                "-fx-font-size: 17px;"
                + "-fx-font-weight: bold;"
                + "-fx-text-fill: #263449;"
        );

        HBox actions = new HBox(10);
        actions.setAlignment(Pos.CENTER_LEFT);

        if (r.getStatus() == ReportStatus.OPEN) {

            Button edit = styledButton("Edit report", "#263449");

            edit.setOnAction(e -> shell.showEditReport(r));

            actions.getChildren().add(edit);

            if (Report.LOST.equals(r.getType())) {

                Button resolve = styledButton(
                        "Mark as resolved",
                        "#66876b"
                );

                resolve.setOnAction(e -> markResolved(r));

                actions.getChildren().add(resolve);
            }
        }

        boolean isAdmin = Session.get().getUser().isAdmin();

        if (!isAdmin
                && (r.getStatus() == ReportStatus.OPEN
                || r.getStatus() == ReportStatus.EXPIRED)) {

            Button delete = styledButton(
                    "Delete report",
                    "#b85c5c"
            );

            delete.setOnAction(e -> deleteReport(r));

            actions.getChildren().add(delete);
        }

        if (!actions.getChildren().isEmpty()) {
            actionSection.setPadding(new Insets(18));
            actionSection.setStyle(
                    "-fx-background-color: #ffffff;"
                    + "-fx-background-radius: 12;"
                    + "-fx-border-color: #e7e9e2;"
                    + "-fx-border-radius: 12;"
            );

            actionSection.getChildren().addAll(actionTitle, actions);

            box.getChildren().add(actionSection);
        }
    }

    // ---------- admin actions ----------

    private void addAdminActions(Report r) {

        VBox actionSection = new VBox(12);

        Label actionTitle = new Label("Admin actions");

        actionTitle.setStyle(
                "-fx-font-size: 17px;"
                + "-fx-font-weight: bold;"
                + "-fx-text-fill: #263449;"
        );

        HBox actions = new HBox(10);
        actions.setAlignment(Pos.CENTER_LEFT);

        Button delete = styledButton(
                "Delete report (admin)",
                "#b85c5c"
        );

        delete.setOnAction(e -> adminDelete(r));

        actions.getChildren().add(delete);

        actionSection.setPadding(new Insets(18));
        actionSection.setStyle(
                "-fx-background-color: #ffffff;"
                + "-fx-background-radius: 12;"
                + "-fx-border-color: #e7e9e2;"
                + "-fx-border-radius: 12;"
        );

        actionSection.getChildren().addAll(actionTitle, actions);

        box.getChildren().add(actionSection);
    }

    private void adminDelete(Report r) {

        if (!confirm(
                "Delete this report permanently as an admin?\n\n"
                + "Every claim on it, with its history and pickup times, "
                + "is deleted too. The owner and the people with a claim "
                + "in progress are told. This cannot be undone."
        )) {
            return;
        }

        try {
            service.adminDelete(r.getId());

            new Alert(
                    Alert.AlertType.INFORMATION,
                    "Report deleted."
            ).showAndWait();

            shell.showBrowse();

        } catch (AppException ex) {
            message.setText(ex.getMessage());
        }
    }

    private void markResolved(Report r) {

        if (!confirm(
                "Mark this lost report as resolved? "
                + "It will no longer be matched with found items."
        )) {
            return;
        }

        try {
            service.markResolved(r.getId());
            shell.showDetails(r.getId());

        } catch (AppException ex) {
            message.setText(ex.getMessage());
        }
    }

    private void deleteReport(Report r) {

        try {
            String text = service.canHardDelete(r.getId())
                    ? "Delete this report permanently? This cannot be undone."
                    : "This report has a claim history or is no longer open, "
                    + "so it will be archived (closed) instead of deleted. Continue?";

            if (!confirm(text)) {
                return;
            }

            boolean deleted = service.deleteOrArchive(r.getId());

            new Alert(
                    Alert.AlertType.INFORMATION,
                    deleted ? "Report deleted." : "Report archived."
            ).showAndWait();

            shell.showMine();

        } catch (AppException ex) {
            message.setText(ex.getMessage());
        }
    }

    // ---------- helpers ----------

    private boolean confirm(String text) {

        Alert alert = new Alert(
                Alert.AlertType.CONFIRMATION,
                text
        );

        Optional<ButtonType> answer = alert.showAndWait();

        return answer.isPresent()
                && answer.get() == ButtonType.OK;
    }

    private Button styledButton(String text, String color) {

        Button button = new Button(text);

        button.setStyle(
                "-fx-background-color: " + color + ";"
                + "-fx-text-fill: white;"
                + "-fx-font-size: 12px;"
                + "-fx-font-weight: bold;"
                + "-fx-background-radius: 8;"
                + "-fx-padding: 10 20 10 20;"
                + "-fx-cursor: hand;"
        );

        return button;
    }

    private void addInformation(VBox container, String name, String value) {

        if (value != null && !value.isBlank()) {
            container.getChildren().add(line(name, value));
        }
    }

    private Label line(String name, String value) {

        Label label = new Label(name + ": " + value);

        label.setWrapText(true);
        label.setStyle(
                "-fx-font-size: 13px;"
                + "-fx-text-fill: #53616a;"
                + "-fx-padding: 3 0 3 0;"
        );

        return label;
    }
}