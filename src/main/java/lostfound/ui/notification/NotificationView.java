package lostfound.ui.notification;

import java.time.format.DateTimeFormatter;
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
import lostfound.model.Notification;
import lostfound.service.NotificationService;
import lostfound.ui.common.MainShell;

public class NotificationView {

    private static final DateTimeFormatter FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final MainShell shell;
    private final NotificationService service = new NotificationService();

    private final VBox root = new VBox(16);
    private final VBox list = new VBox(10);
    private final Label message = new Label();

    public NotificationView(MainShell shell) {
        this.shell = shell;

        root.setPadding(new Insets(28));
        root.setStyle("-fx-background-color: #f5f5f0;");

        Label title = new Label("Notifications");
        title.setStyle(
                "-fx-font-size: 25px;"
                + "-fx-font-weight: bold;"
                + "-fx-text-fill: #263449;"
        );

        Label subtitle = new Label("Stay updated on your reports and claims.");
        subtitle.setStyle("-fx-font-size: 13px; -fx-text-fill: #82908b;");

        VBox heading = new VBox(5, title, subtitle);

        Button markAll = new Button("Mark all as read");
        markAll.setStyle(
                "-fx-background-color: #263449;"
                + "-fx-text-fill: white;"
                + "-fx-font-weight: bold;"
                + "-fx-background-radius: 8;"
                + "-fx-padding: 10 16;"
                + "-fx-cursor: hand;"
        );
        markAll.setOnAction(e -> markAll());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox header = new HBox(12, heading, spacer, markAll);
        header.setAlignment(Pos.CENTER_LEFT);

        message.setStyle("-fx-text-fill: #b94a48; -fx-font-size: 13px;");
        message.setWrapText(true);

        list.setPadding(new Insets(4));

        ScrollPane scroll = new ScrollPane(list);
        scroll.setFitToWidth(true);
        scroll.setStyle(
                "-fx-background-color: transparent;"
                + "-fx-background: transparent;"
                + "-fx-border-color: transparent;"
        );
        VBox.setVgrow(scroll, Priority.ALWAYS);

        root.getChildren().addAll(header, message, scroll);

        load();
    }

    public VBox getRoot() {
        return root;
    }

    private void load() {
        list.getChildren().clear();
        message.setText("");

        try {
            List<Notification> notifications = service.list();

            if (notifications.isEmpty()) {
                Label empty = new Label("No notifications yet.");
                empty.setStyle(
                        "-fx-text-fill: #82908b;"
                        + "-fx-font-size: 14px;"
                        + "-fx-padding: 20;"
                );
                list.getChildren().add(empty);
            }

            for (Notification n : notifications) {
                list.getChildren().add(buildRow(n));
            }

        } catch (AppException ex) {
            message.setText(ex.getMessage());
        }
    }

    private HBox buildRow(Notification n) {
        Label dot = new Label(n.isRead() ? "" : "●");
        dot.setStyle("-fx-text-fill: #829b83; -fx-font-size: 13px;");
        dot.setMinWidth(14);

        Label text = new Label(n.getMessage());
        text.setWrapText(true);
        text.setStyle(n.isRead()
                ? "-fx-text-fill: #78827f; -fx-font-size: 14px;"
                : "-fx-text-fill: #263449; -fx-font-size: 14px; -fx-font-weight: bold;"
        );
        HBox.setHgrow(text, Priority.ALWAYS);

        Label time = new Label(
                n.getCreatedAt() == null ? "" : n.getCreatedAt().format(FORMAT)
        );
        time.setStyle("-fx-text-fill: #929b96; -fx-font-size: 11px;");

        HBox row = new HBox(12, dot, text, time);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(16));
        row.setStyle(
                "-fx-background-color: white;"
                + "-fx-background-radius: 12;"
                + "-fx-border-color: #e6e9e2;"
                + "-fx-border-radius: 12;"
                + "-fx-cursor: hand;"
        );

        row.setOnMouseClicked(e -> open(n));

        return row;
    }

    private void open(Notification n) {
        try {
            if (!n.isRead()) {
                service.markRead(n.getId());
            }
        } catch (AppException ex) {
            message.setText(ex.getMessage());
            return;
        }

        if (n.getRelatedClaimId() != null) {
            shell.showClaimDetails(n.getRelatedClaimId());
        } else if (n.getRelatedReportId() != null) {
            shell.showDetails(n.getRelatedReportId());
        } else {
            shell.showNotifications();
        }
    }

    private void markAll() {
        try {
            service.markAllRead();
            shell.showNotifications();
        } catch (AppException ex) {
            message.setText(ex.getMessage());
        }
    }
}