package kursach.app;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;
import kursach.util.DatabaseManager;
import kursach.view.MainView;

public class InvenTrackApp extends Application {

    @Override
    public void start(Stage stage) {
        DatabaseManager.initializeDatabase();

        Scene scene = new Scene(new MainView().build(), 1200, 760);
        scene.getStylesheets().add(getClass().getResource("/styles/application.css").toExternalForm());

        stage.setTitle("InvenTrack");
        stage.setMinWidth(1000);
        stage.setMinHeight(680);
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
