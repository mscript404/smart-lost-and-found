package lostfound.ui.report;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import lostfound.model.Report;
import lostfound.task.ThumbnailTask;
import lostfound.ui.common.MainShell;

public class ReportCard {

    private static final String NORMAL =
            "-fx-background-color: #ffffff;"
            + "-fx-background-radius: 14;"
            + "-fx-border-color: #e7e9e2;"
            + "-fx-border-radius: 14;"
            + "-fx-effect: dropshadow(gaussian, rgba(38,52,73,0.08), 12, 0, 0, 3);"
            + "-fx-cursor: hand;";

    private static final String HOVER =
            "-fx-background-color: #ffffff;"
            + "-fx-background-radius: 14;"
            + "-fx-border-color: #829b83;"
            + "-fx-border-radius: 14;"
            + "-fx-effect: dropshadow(gaussian, rgba(38,52,73,0.16), 16, 0, 0, 4);"
            + "-fx-cursor: hand;";

    private final VBox box = new VBox(11);

    public ReportCard(Report r, MainShell shell) {

        // Report type and status
        Label typeBadge = new Label(r.getType());

        String typeColor = r.getType().equals(Report.LOST)
                ? "#b85c5c"
                : "#66876b";

        typeBadge.setStyle(
                "-fx-background-color: " + typeColor + ";"
                + "-fx-text-fill: white;"
                + "-fx-font-size: 10px;"
                + "-fx-font-weight: bold;"
                + "-fx-padding: 5 10 5 10;"
                + "-fx-background-radius: 20;"
        );

        Label statusBadge = new Label(r.getStatus().toString());
        statusBadge.setStyle(
                "-fx-background-color: #eef1e9;"
                + "-fx-text-fill: #536b55;"
                + "-fx-font-size: 10px;"
                + "-fx-font-weight: bold;"
                + "-fx-padding: 5 10 5 10;"
                + "-fx-background-radius: 20;"
        );

        HBox badges = new HBox(7, typeBadge, statusBadge);
        badges.setAlignment(Pos.CENTER_LEFT);

        // Photo
        if (r.getPhotoPath() != null && !r.getPhotoPath().isBlank()) {

            StackPane imageContainer = new StackPane();
            imageContainer.setPrefSize(210, 135);
            imageContainer.setMinHeight(135);
            imageContainer.setMaxHeight(135);
            imageContainer.setStyle(
                    "-fx-background-color: #f1f2ec;"
                    + "-fx-background-radius: 10;"
            );

            ImageView imageView = new ImageView();
            imageView.setFitWidth(210);
            imageView.setFitHeight(135);
            imageView.setPreserveRatio(true);
            imageView.setSmooth(true);

            ProgressIndicator spinner = new ProgressIndicator();
            spinner.setMaxSize(28, 28);
            spinner.setStyle("-fx-progress-color: #829b83;");

            imageContainer.getChildren().addAll(imageView, spinner);

            ThumbnailTask task = new ThumbnailTask(r.getPhotoPath());

            task.setOnSucceeded(e -> {
                Image img = task.getValue();
                spinner.setVisible(false);

                if (img != null) {
                    imageView.setImage(img);
                }
            });

            task.setOnFailed(e -> spinner.setVisible(false));

            Thread thread = new Thread(task);
            thread.setDaemon(true);
            thread.start();

            box.getChildren().add(imageContainer);
        }

        // Title
        Label title = new Label(r.getTitle());
        title.setWrapText(true);
        title.setMaxWidth(210);
        title.setStyle(
                "-fx-font-size: 16px;"
                + "-fx-font-weight: bold;"
                + "-fx-text-fill: #263449;"
        );

        // Category
        Label category = new Label(r.getCategory().getName());
        category.setStyle(
                "-fx-font-size: 12px;"
                + "-fx-font-weight: bold;"
                + "-fx-text-fill: #829b83;"
        );

        VBox titleSection = new VBox(4, title, category);

        // Additional information
        String look = join(r.getColor(), r.getBrand());

        if (!look.isEmpty()) {
            box.getChildren().add(small(look));
        }

        if (r.getLocationDescription() != null
                && !r.getLocationDescription().isBlank()) {
            box.getChildren().add(
                    small("Location: " + r.getLocationDescription())
            );
        }

        box.getChildren().add(
                small(r.getDateLabel() + ": " + r.getEventDate())
        );

        // Card layout
        box.getChildren().addAll(badges, titleSection);

        box.setPadding(new Insets(15));
        box.setSpacing(11);
        box.setPrefWidth(240);
        box.setMinWidth(240);
        box.setMaxWidth(240);
        box.setStyle(NORMAL);

        box.setOnMouseEntered(e -> box.setStyle(HOVER));
        box.setOnMouseExited(e -> box.setStyle(NORMAL));

        box.setOnMouseClicked(e -> shell.showDetails(r.getId()));
    }

    public VBox getBox() {
        return box;
    }

    private Label small(String text) {
        Label label = new Label(text);
        label.setWrapText(true);
        label.setMaxWidth(210);
        label.setStyle(
                "-fx-font-size: 11px;"
                + "-fx-text-fill: #727b79;"
        );
        return label;
    }

    private String join(String a, String b) {
        if (a != null && b != null) {
            return a + " · " + b;
        }

        if (a != null) {
            return a;
        }

        if (b != null) {
            return b;
        }

        return "";
    }
}