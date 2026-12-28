package lostfound.ui.auth;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import lostfound.exception.AppException;
import lostfound.service.AuthService;
import lostfound.ui.App;

public class LoginView {

    private static final String FIELD_STYLE =
            "-fx-background-color: #f8f9f6;"
            + "-fx-border-color: #dce2d9;"
            + "-fx-border-radius: 8;"
            + "-fx-background-radius: 8;"
            + "-fx-padding: 11 12;"
            + "-fx-font-size: 13px;";

    private static final String ERROR_STYLE =
            "-fx-text-fill: #b94a48; -fx-font-size: 12px;";

    private static final String SUCCESS_STYLE =
            "-fx-text-fill: #66896a; -fx-font-size: 12px;";

    private final App app;
    private final AuthService auth = new AuthService();

    private boolean registerMode = true;

    private final VBox box = new VBox(14);
    private final Label title = new Label("Where Was I");
    private final Label subtitle = new Label();

    private final TextField usernameField = new TextField();
    private final TextField emailField = new TextField();
    private final PasswordField passwordField = new PasswordField();

    private final Button actionButton = new Button();
    private final Label questionLabel = new Label();
    private final Hyperlink switchLink = new Hyperlink();
    private final HBox switchRow = new HBox(4);
    private final Label message = new Label();

    public LoginView(App app) {
        this.app = app;

        title.setStyle(
                "-fx-font-size: 30px;"
                + "-fx-font-weight: bold;"
                + "-fx-text-fill: #263449;"
        );

        subtitle.setStyle(
                "-fx-font-size: 13px;"
                + "-fx-text-fill: #82908b;"
        );
        subtitle.setWrapText(true);

        usernameField.setPromptText("Username");
        emailField.setPromptText("Email");
        passwordField.setPromptText("Password");

        for (TextField field : new TextField[]{
            usernameField, emailField, passwordField
        }) {
            field.setStyle(FIELD_STYLE);
            field.setMaxWidth(Double.MAX_VALUE);
        }

        actionButton.setMaxWidth(Double.MAX_VALUE);
        actionButton.setStyle(
                "-fx-background-color: #829b83;"
                + "-fx-text-fill: white;"
                + "-fx-font-size: 14px;"
                + "-fx-font-weight: bold;"
                + "-fx-background-radius: 8;"
                + "-fx-padding: 12;"
                + "-fx-cursor: hand;"
        );

        questionLabel.setStyle(
                "-fx-font-size: 12px;"
                + "-fx-text-fill: #82908b;"
        );

        switchLink.setStyle(
                "-fx-font-size: 12px;"
                + "-fx-text-fill: #536477;"
                + "-fx-font-weight: bold;"
                + "-fx-padding: 0;"
                + "-fx-border-color: transparent;"
        );

        switchRow.setAlignment(Pos.CENTER);
        switchRow.getChildren().addAll(questionLabel, switchLink);

        // Allows long messages to wrap instead of being clipped.
        message.setWrapText(true);

        actionButton.setOnAction(e -> submit());
        passwordField.setOnAction(e -> submit());

        switchLink.setOnAction(e -> {
            registerMode = !registerMode;
            updateMode();
            message.setText("");
        });

        Region bottomSpace = new Region();

        box.setAlignment(Pos.CENTER_LEFT);
        box.setPadding(new Insets(36));
        box.setSpacing(16);
        box.setMaxWidth(390);
        box.setMaxHeight(Region.USE_PREF_SIZE);

        box.setStyle(
                "-fx-background-color: white;"
                + "-fx-background-radius: 16;"
                + "-fx-border-color: #e6e9e2;"
                + "-fx-border-radius: 16;"
                + "-fx-effect: dropshadow(gaussian, rgba(38,52,73,0.12), 24, 0, 0, 6);"
        );

        box.getChildren().addAll(
                title,
                subtitle,
                usernameField,
                emailField,
                passwordField,
                actionButton,
                switchRow,
                message
        );

        updateMode();
    }

    public VBox getBox() {
        return box;
    }

    // Sets every text on the screen to match Register or Login.
    private void updateMode() {
        emailField.setVisible(registerMode);
        emailField.setManaged(registerMode);

        subtitle.setText(
                registerMode
                ? "Create your account to start tracking items."
                : "Welcome back. Sign in to continue."
        );

        actionButton.setText(
                registerMode ? "Create account" : "Sign in"
        );

        questionLabel.setText(
                registerMode ? "Already have an account?" : "New here?"
        );

        switchLink.setText(
                registerMode ? "Sign in" : "Create one"
        );
    }

    private void submit() {
        try {
            if (registerMode) {
                auth.register(
                        usernameField.getText(),
                        emailField.getText(),
                        passwordField.getText()
                );

                registerMode = false;
                updateMode();
                passwordField.clear();

                showMessage(
                        "Account created. You can log in now.",
                        SUCCESS_STYLE
                );

            } else {
                auth.login(
                        usernameField.getText(),
                        passwordField.getText()
                );

                app.showHome();
            }

        } catch (AppException ex) {
            showMessage(ex.getMessage(), ERROR_STYLE);
        }
    }

    private void showMessage(String text, String style) {
        message.setStyle(style);
        message.setText(text);
    }
}