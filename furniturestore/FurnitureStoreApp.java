package com.example.furniturestore;

import com.example.furniturestore.config.DatabaseConfig;
import com.example.furniturestore.controllers.CatalogController;
import com.example.furniturestore.utils.SessionManager;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import java.util.logging.Level;
import java.util.logging.Logger;

public class FurnitureStoreApp extends Application {

    private static Stage primaryStage;
    private static final Logger LOGGER = Logger.getLogger(FurnitureStoreApp.class.getName());
    private static CatalogController catalogController;

    public static void refreshCurrentView() {

    }

    @Override
    public void start(Stage stage) {
        primaryStage = stage;
        primaryStage.initStyle(StageStyle.UNDECORATED);

        catalogController = new CatalogController();
        VBox root = catalogController.getView();
        Scene scene = new Scene(root, 1200, 800);
        String cssPath = getClass().getResource("/css/styles.css").toExternalForm();
        if (cssPath != null) {
            scene.getStylesheets().add(cssPath);
        }

        primaryStage.setTitle("Мебельный магазин");
        primaryStage.setScene(scene);
        primaryStage.setMaximized(true);
        primaryStage.show();
    }

    public static void showLoginDialog(Runnable onSuccess) {
        LoginDialog loginDialog = new LoginDialog(() -> {
            if (catalogController != null) {
                catalogController.refreshAfterLogin();
            }
            if (onSuccess != null) {
                onSuccess.run();
            }
        });
        loginDialog.show();
    }

    public static void refreshCatalog() {
        if (catalogController != null) {
            catalogController.refreshAfterLogin();
        }
    }

    public static void closeApplication() {
        if (primaryStage != null) {
            primaryStage.close();
        }
    }

    public static void minimizeWindow() {
        if (primaryStage != null) {
            primaryStage.setIconified(true);
        }
    }

    @Override
    public void stop() {
        DatabaseConfig.closeConnection();
    }

    public static void main(String[] args) {
        launch(args);
    }
}