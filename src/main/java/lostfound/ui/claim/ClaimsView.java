package lostfound.ui.claim;

import java.util.List;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import lostfound.exception.AppException;
import lostfound.model.Claim;
import lostfound.model.ClaimStatus;
import lostfound.service.ClaimService;
import lostfound.ui.common.MainShell;

public class ClaimsView {

    private final ClaimService service = new ClaimService();
    private final TabPane tabs = new TabPane();

    public ClaimsView(MainShell shell) {
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.setStyle(
                "-fx-background-color: #f5f5f0;"
                + "-fx-padding: 8;"
        );

        Tab mine = new Tab("My claims", buildMine(shell));
        Tab onMyItems = new Tab("Claims on my found items", buildOnMyItems(shell));

        tabs.getTabs().addAll(mine, onMyItems);
    }

    public TabPane getRoot() {
        return tabs;
    }

    private ScrollPane buildMine(MainShell shell) {
        try {
            return buildList(shell, service.myClaims(), false);
        } catch (AppException ex) {
            return buildError(ex.getMessage());
        }
    }

    private ScrollPane buildOnMyItems(MainShell shell) {
        try {
            return buildList(shell, service.claimsOnMyItems(), true);
        } catch (AppException ex) {
            return buildError(ex.getMessage());
        }
    }

    private ScrollPane buildList(MainShell shell, List<Claim> claims, boolean asFinder) {
        VBox list = new VBox(12);
        list.setPadding(new Insets(20));
        list.setStyle("-fx-background-color: #f5f5f0;");

        if (claims.isEmpty()) {
            Label empty = new Label("No claims yet.");
            empty.setStyle(
                    "-fx-text-fill: #82908b;"
                    + "-fx-font-size: 14px;"
                    + "-fx-padding: 16;"
            );
            list.getChildren().add(empty);
        }

        for (Claim c : claims) {
            Label title = new Label(c.getFoundReportTitle());
            title.setWrapText(true);
            title.setStyle(
                    "-fx-font-size: 15px;"
                    + "-fx-font-weight: bold;"
                    + "-fx-text-fill: #263449;"
            );

            Label status = new Label(c.getStatus().toString());
            status.setStyle(
                    "-fx-background-color: " + colorFor(c.getStatus()) + ";"
                    + "-fx-text-fill: white;"
                    + "-fx-font-size: 10px;"
                    + "-fx-font-weight: bold;"
                    + "-fx-padding: 5 9;"
                    + "-fx-background-radius: 10;"
            );

            Label party = new Label(
                    asFinder
                    ? "Claimant: " + c.getClaimantName()
                    : "Finder: " + c.getFinderName()
            );
            party.setStyle("-fx-text-fill: #78827f; -fx-font-size: 12px;");

            VBox details = new VBox(7, title, party);

            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);

            Button open = new Button("View claim");
            open.setStyle(
                    "-fx-background-color: #263449;"
                    + "-fx-text-fill: white;"
                    + "-fx-font-weight: bold;"
                    + "-fx-background-radius: 7;"
                    + "-fx-padding: 8 15;"
                    + "-fx-cursor: hand;"
            );

            int claimId = c.getId();
            open.setOnAction(e -> shell.showClaimDetails(claimId));

            HBox row = new HBox(14, details, status, spacer, open);
            row.setAlignment(Pos.CENTER_LEFT);
            row.setPadding(new Insets(16));
            row.setStyle(
                    "-fx-background-color: white;"
                    + "-fx-background-radius: 12;"
                    + "-fx-border-color: #e6e9e2;"
                    + "-fx-border-radius: 12;"
            );

            HBox.setHgrow(details, Priority.ALWAYS);
            list.getChildren().add(row);
        }

        ScrollPane scroll = new ScrollPane(list);
        scroll.setFitToWidth(true);
        scroll.setStyle(
                "-fx-background-color: transparent;"
                + "-fx-background: transparent;"
                + "-fx-border-color: transparent;"
        );

        return scroll;
    }

    private ScrollPane buildError(String text) {
        Label error = new Label(text);
        error.setWrapText(true);
        error.setStyle("-fx-text-fill: #b94a48; -fx-font-size: 13px;");

        VBox box = new VBox(error);
        box.setPadding(new Insets(20));
        box.setStyle("-fx-background-color: #f5f5f0;");

        ScrollPane scroll = new ScrollPane(box);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");

        return scroll;
    }

    // Shared with ClaimDetailsView
    public static String colorFor(ClaimStatus status) {
        switch (status) {
            case APPROVED:
            case RETURNED:
                return "#829b83";
            case REJECTED:
                return "#b94a48";
            case WITHDRAWN:
            case EXPIRED:
                return "#929b96";
            case ESCALATED:
                return "#c58b4b";
            default:
                return "#536477";
        }
    }
}