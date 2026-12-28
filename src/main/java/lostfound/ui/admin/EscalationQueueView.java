package lostfound.ui.admin;

import java.util.List;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import lostfound.exception.AppException;
import lostfound.model.Claim;
import lostfound.service.ClaimService;
import lostfound.ui.common.MainShell;

public class EscalationQueueView {

    private final ClaimService service = new ClaimService();
    private final VBox root = new VBox(16);

    public EscalationQueueView(MainShell shell) {
        root.setPadding(new Insets(28));
        root.setStyle("-fx-background-color: #f5f5f0;");

        Label title = new Label("Escalated claims");
        title.setStyle(
                "-fx-font-size: 25px;"
                + "-fx-font-weight: bold;"
                + "-fx-text-fill: #263449;"
        );

        Label hint = new Label(
                "Review disputed claims and examine the submitted evidence. "
                + "Every opening is logged."
        );
        hint.setWrapText(true);
        hint.setStyle("-fx-text-fill: #82908b; -fx-font-size: 13px;");

        VBox heading = new VBox(6, title, hint);

        VBox list = new VBox(12);
        list.setPadding(new Insets(4));

        try {
            List<Claim> claims = service.escalatedClaims();

            if (claims.isEmpty()) {
                Label empty = new Label("There are no escalated claims to review.");
                empty.setStyle(
                        "-fx-text-fill: #82908b;"
                        + "-fx-font-size: 14px;"
                        + "-fx-padding: 18;"
                );
                list.getChildren().add(empty);
            }

            for (Claim c : claims) {
                list.getChildren().add(buildRow(shell, c));
            }

        } catch (AppException ex) {
            Label error = new Label(ex.getMessage());
            error.setWrapText(true);
            error.setStyle("-fx-text-fill: #b94a48;");
            list.getChildren().add(error);
        }

        ScrollPane scroll = new ScrollPane(list);
        scroll.setFitToWidth(true);
        scroll.setStyle(
                "-fx-background-color: transparent;"
                + "-fx-background: transparent;"
                + "-fx-border-color: transparent;"
        );

        VBox.setVgrow(scroll, Priority.ALWAYS);

        root.getChildren().addAll(heading, scroll);
    }

    public VBox getRoot() {
        return root;
    }

    private HBox buildRow(MainShell shell, Claim c) {
        Label item = new Label(c.getFoundReportTitle());
        item.setWrapText(true);
        item.setStyle(
                "-fx-font-size: 15px;"
                + "-fx-font-weight: bold;"
                + "-fx-text-fill: #263449;"
        );

        Label badge = new Label("ESCALATED");
        badge.setStyle(
                "-fx-background-color: #c58b4b;"
                + "-fx-text-fill: white;"
                + "-fx-font-size: 10px;"
                + "-fx-font-weight: bold;"
                + "-fx-padding: 5 9;"
                + "-fx-background-radius: 10;"
        );

        Label who = new Label(
                "Claimant: " + c.getClaimantName()
                + "     Finder: " + c.getFinderName()
        );
        who.setWrapText(true);
        who.setStyle("-fx-text-fill: #78827f; -fx-font-size: 12px;");

        VBox details = new VBox(7, item, who);
        HBox.setHgrow(details, Priority.ALWAYS);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button open = new Button("Review claim");
        open.setStyle(
                "-fx-background-color: #263449;"
                + "-fx-text-fill: white;"
                + "-fx-font-weight: bold;"
                + "-fx-background-radius: 8;"
                + "-fx-padding: 9 16;"
                + "-fx-cursor: hand;"
        );

        int claimId = c.getId();
        open.setOnAction(e -> shell.showClaimDetails(claimId));

        HBox row = new HBox(14, details, badge, spacer, open);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(16));
        row.setStyle(
                "-fx-background-color: white;"
                + "-fx-background-radius: 12;"
                + "-fx-border-color: #e6e9e2;"
                + "-fx-border-radius: 12;"
        );

        return row;
    }
}