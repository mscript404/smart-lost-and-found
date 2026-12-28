package lostfound.ui;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.TextInputControl;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;
import lostfound.task.ScheduledChecks;
import lostfound.ui.auth.LoginView;
import lostfound.ui.common.MainShell;

public class App extends Application {

    private BorderPane root = new BorderPane();
    private MainShell currentShell;
    private ScheduledChecks checks = new ScheduledChecks();

    @Override
    public void start(Stage stage) {
        root.setStyle("-fx-background-color: #eef1f7;");
        showLogin();
        
        Scene scene = new Scene(root, 800, 550);
        stage.setScene(scene);
        stage.setTitle("Where Was I");
        stage.show();

        // Register keyboard shortcuts on the whole window
        scene.addEventFilter(KeyEvent.KEY_PRESSED, this::handleShortcuts);

        // D11: timers run at app start and every few minutes while the app is open
        checks.start();
        stage.setOnCloseRequest(e -> checks.stop());
    }

    public void showLogin() {
        currentShell = null;
        LoginView login = new LoginView(this);
        root.setStyle("-fx-background-color: linear-gradient(135deg, #EEF2FF 0%, #F8FAFC 45%, #FFF1F2 100%);");
        root.setCenter(login.getBox());
    }

    public void showHome() {
        currentShell = new MainShell(this);
        root.setStyle("-fx-background-color: #eef1f7;");
        root.setCenter(currentShell.getLayout());
    }
        private void handleShortcuts(KeyEvent event) {
        // 1.Ctrl+N -> New Report (Only if logged in)
        if (new KeyCodeCombination(KeyCode.N, KeyCombination.CONTROL_DOWN).match(event)) {
            if (currentShell != null) {
                currentShell.showNewReport();
                event.consume();
            }
        }
        
        // 2. Ctrl+F -> Search
        else if (new KeyCodeCombination(KeyCode.F, KeyCombination.CONTROL_DOWN).match(event)) {
            if (currentShell != null) {
                currentShell.showBrowse();
                event.consume();
            }
        }

        //3. esc
        else if (event.getCode() == KeyCode.ESCAPE) {
            // If the user is typing in a text field, Esc removes focus from it
            if (root.getScene().getFocusOwner() instanceof TextInputControl) {
                root.requestFocus();
            }
        }
    }
}