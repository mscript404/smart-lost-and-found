
package lostfound.ui.common;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import lostfound.app.Session;
import lostfound.exception.AppException;
import lostfound.service.NotificationService;
import lostfound.ui.App;
import lostfound.ui.admin.EscalationQueueView;
import lostfound.ui.claim.ClaimDetailsView;
import lostfound.ui.claim.ClaimFormView;
import lostfound.ui.claim.ClaimsView;
import lostfound.ui.matching.MatchingView;
import lostfound.ui.notification.NotificationView;
import lostfound.ui.report.ReportDetailsView;
import lostfound.ui.report.ReportFormView;
import lostfound.ui.report.ReportGalleryView;
import lostfound.ui.dashboard.DashboardView;
import lostfound.ui.report.JsonView;
import lostfound.model.Report;

public class MainShell {

    private static final String NAV_STYLE =
            "-fx-background-color: transparent;"
            + "-fx-text-fill: #aab5c7;"
            + "-fx-font-size: 13px;"
            + "-fx-padding: 13 16 13 16;"
            + "-fx-background-radius: 9;"
            + "-fx-cursor: hand;";

    private static final String NAV_HOVER =
            "-fx-background-color: #303d53;"
            + "-fx-text-fill: white;"
            + "-fx-font-size: 13px;"
            + "-fx-padding: 13 16 13 16;"
            + "-fx-background-radius: 9;"
            + "-fx-cursor: hand;";

    private static final String PRIMARY =
            "-fx-background-color: #829b83;"
            + "-fx-text-fill: white;"
            + "-fx-font-weight: bold;"
            + "-fx-background-radius: 8;"
            + "-fx-padding: 9 15 9 15;"
            + "-fx-cursor: hand;";

    private App app;
    private BorderPane layout = new BorderPane();
    private NotificationService notificationService = new NotificationService();
    private IntegerProperty unreadCount = new SimpleIntegerProperty(0);

    public MainShell(App app) {
        this.app = app;

        layout.setStyle("-fx-background-color: #f5f5f0;");
        layout.setTop(buildTopBar());
        layout.setLeft(buildMenu());

        showBrowse();
    }

    public BorderPane getLayout() {
        return layout;
    }

    private void show(Node screen) {
        layout.setCenter(screen);
        refreshUnread();
    }

    public void refreshUnread() {
        try {
            unreadCount.set(notificationService.unreadCount());
        } catch (AppException ex) {
            unreadCount.set(0);
        }
    }

    public void showBrowse() {
        show(new ReportGalleryView(this, false).getRoot());
    }

    public void showMine() {
        show(new ReportGalleryView(this, true).getRoot());
    }

    public void showNewReport() {
        show(new ReportFormView(this).getRoot());
    }

    public void showDetails(int reportId) {
        show(new ReportDetailsView(this, reportId).getRoot());
    }

    public void showEditReport(Report report) {
        show(new ReportFormView(this, report).getRoot());
    }

    public void showClaimForm(int reportId) {
        show(new ClaimFormView(this, reportId).getRoot());
    }

    public void showClaims() {
        show(new ClaimsView(this).getRoot());
    }

    public void showMatching() {
        show(new MatchingView(this).getRoot());
    }

    public void showClaimDetails(int claimId) {
        show(new ClaimDetailsView(this, claimId).getRoot());
    }

    public void showNotifications() {
        show(new NotificationView(this).getRoot());
    }

    public void showDashboard() {
        show(new DashboardView().getRoot());
    }

    public void showJson() {
        show(new JsonView().getRoot());
    }

    public void showEscalations() {
        show(new EscalationQueueView(this).getRoot());
    }

    private HBox buildTopBar() {

        Label appName = new Label("Where Was I");
        appName.setStyle(
                "-fx-font-size: 20px;"
                + "-fx-font-weight: bold;"
                + "-fx-text-fill: #263449;"
        );

        Label subtitle = new Label("SMART LOST & FOUND");
        subtitle.setStyle(
                "-fx-font-size: 9px;"
                + "-fx-font-weight: bold;"
                + "-fx-text-fill: #829b83;"
                + "-fx-letter-spacing: 1.5px;"
        );

        VBox branding = new VBox(2, appName, subtitle);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button bell = new Button();
        bell.textProperty().bind(unreadCount.asString("Notifications  •  %d"));
        bell.setStyle(notificationStyle(false));

        unreadCount.addListener((obs, oldV, newV) ->
                bell.setStyle(notificationStyle(newV.intValue() > 0)));

        bell.setOnAction(e -> showNotifications());

        Label user = new Label(Session.get().getUser().getUsername());
        user.setStyle(
                "-fx-text-fill: #344258;"
                + "-fx-font-size: 13px;"
                + "-fx-font-weight: bold;"
        );

        Label userLabel = new Label("SIGNED IN");
        userLabel.setStyle(
                "-fx-text-fill: #8994a4;"
                + "-fx-font-size: 9px;"
                + "-fx-font-weight: bold;"
        );

        VBox userInfo = new VBox(3, userLabel, user);
        userInfo.setAlignment(Pos.CENTER_RIGHT);

        Button logout = new Button("Log out");
        logout.setStyle(
                "-fx-background-color: transparent;"
                + "-fx-text-fill: #647086;"
                + "-fx-border-color: #dce1e4;"
                + "-fx-border-radius: 7;"
                + "-fx-background-radius: 7;"
                + "-fx-padding: 8 13 8 13;"
                + "-fx-cursor: hand;"
        );

        logout.setOnAction(e -> {
            Session.get().logout();
            app.showLogin();
        });

        HBox bar = new HBox(22, branding, spacer, bell, userInfo, logout);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(15, 28, 15, 28));
        bar.setStyle(
                "-fx-background-color: #ffffff;"
                + "-fx-border-color: transparent transparent #e7e9e5 transparent;"
                + "-fx-border-width: 0 0 1 0;"
        );

        return bar;
    }

    private String notificationStyle(boolean alert) {
        return "-fx-background-color: " + (alert ? "#edf3eb" : "#f5f6f4") + ";"
                + "-fx-text-fill: " + (alert ? "#526f54" : "#647086") + ";"
                + "-fx-font-size: 12px;"
                + "-fx-background-radius: 8;"
                + "-fx-padding: 10 14 10 14;"
                + "-fx-cursor: hand;";
    }

    private VBox buildMenu() {

        Label brand = new Label("WHERE WAS I");
        brand.setStyle(
                "-fx-text-fill: #829b83;"
                + "-fx-font-size: 10px;"
                + "-fx-font-weight: bold;"
                + "-fx-letter-spacing: 2px;"
        );

        Label section = new Label("WORKSPACE");
        section.setStyle(
                "-fx-text-fill: #718097;"
                + "-fx-font-size: 10px;"
                + "-fx-font-weight: bold;"
        );

        Button dashboard = menuButton("Dashboard");
        Button browse = menuButton("Browse found items");
        Button mine = menuButton("My reports");
        Button newReport = menuButton("New report");
        Button matches = menuButton("Find matches");

        Label management = new Label("MANAGEMENT");
        management.setStyle(
                "-fx-text-fill: #718097;"
                + "-fx-font-size: 10px;"
                + "-fx-font-weight: bold;"
        );

        Button claims = menuButton("Claims");
        Button notifications = menuButton("Notifications");
        Button json = menuButton("Import / Export");

        dashboard.setOnAction(e -> showDashboard());
        browse.setOnAction(e -> showBrowse());
        mine.setOnAction(e -> showMine());
        newReport.setOnAction(e -> showNewReport());
        matches.setOnAction(e -> showMatching());
        claims.setOnAction(e -> showClaims());
        notifications.setOnAction(e -> showNotifications());
        json.setOnAction(e -> showJson());

        VBox menu = new VBox(
                8,
                brand,
                new Region(),
                section,
                dashboard,
                browse,
                mine,
                newReport,
                matches,
                management,
                claims,
                notifications,
                json
        );

        menu.setPadding(new Insets(28, 15, 20, 15));
        menu.setPrefWidth(225);
        menu.setMinWidth(225);
        menu.setStyle("-fx-background-color: #263449;");

        menu.getChildren().get(1).setManaged(false);
        menu.getChildren().get(1).setVisible(false);

        if (Session.get().getUser().isAdmin()) {
            Button escalated = menuButton("Escalated claims");
            escalated.setOnAction(e -> showEscalations());
            menu.getChildren().add(escalated);
        }

        return menu;
    }

    private Button menuButton(String text) {

        Button b = new Button(text);

        b.setMaxWidth(Double.MAX_VALUE);
        b.setAlignment(Pos.CENTER_LEFT);
        b.setStyle(NAV_STYLE);

        b.setOnMouseEntered(e -> {
            b.setStyle(NAV_HOVER);
        });

        b.setOnMouseExited(e -> {
            b.setStyle(NAV_STYLE);
        });

        return b;
    }
}