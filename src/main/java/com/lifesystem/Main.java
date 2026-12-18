package com.lifesystem;

import com.lifesystem.database.MongoDBHelper;
import javafx.application.Application;
import javafx.collections.ListChangeListener;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.net.URL;

public class Main extends Application {

    @Override
    public void start(Stage primaryStage) throws Exception {

        URL fxmlUrl = getClass().getResource("/fxml/login.fxml");
        if (fxmlUrl == null) {
            System.out.println("ERROR: login.fxml not found!");
            return;
        }

        // Every window (main screens, pop-up forms and dialogs) gets the shared theme
        URL cssUrl = getClass().getResource("/css/app.css");
        if (cssUrl != null) {
            String css = cssUrl.toExternalForm();
            Window.getWindows().addListener((ListChangeListener<Window>) change -> {
                while (change.next()) {
                    if (change.wasAdded()) {
                        for (Window w : change.getAddedSubList()) watch(w, css);
                    }
                }
            });
        } else {
            System.out.println("WARNING: css/app.css not found - using the default look.");
        }

        Parent root = FXMLLoader.load(fxmlUrl);
        primaryStage.setTitle("Personal Life Management System");
        primaryStage.setScene(new Scene(root, 1000, 640));
        primaryStage.setMinWidth(900);
        primaryStage.setMinHeight(600);
        primaryStage.show();
    }

    private static void watch(Window w, String css) {
        addCss(w.getScene(), css);
        w.sceneProperty().addListener((obs, oldScene, newScene) -> addCss(newScene, css));
    }

    private static void addCss(Scene scene, String css) {
        if (scene != null && !scene.getStylesheets().contains(css)) {
            scene.getStylesheets().add(css);
        }
    }

    @Override
    public void stop() {
        MongoDBHelper.closeConnection();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
