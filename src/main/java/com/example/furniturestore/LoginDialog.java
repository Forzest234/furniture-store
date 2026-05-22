package com.example.furniturestore;

import com.example.furniturestore.models.User;
import com.example.furniturestore.services.AuthService;
import com.example.furniturestore.utils.SessionManager;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

public class LoginDialog {
    private Stage dialogStage;
    private TextField emailField;
    private PasswordField passwordField;
    private Label errorLabel;
    private final AuthService authService;
    private Runnable onSuccess;
    private static final Logger LOGGER = Logger.getLogger(LoginDialog.class.getName());

    public LoginDialog(Runnable onSuccess) {
        this.authService = new AuthService();
        this.onSuccess = onSuccess;
        createDialog();
    }

    private void createDialog() {
        dialogStage = new Stage();
        dialogStage.initModality(Modality.APPLICATION_MODAL);
        dialogStage.initStyle(StageStyle.UTILITY);
        dialogStage.setTitle("Вход в систему");
        dialogStage.setResizable(false);

        VBox root = new VBox(20);
        root.setPadding(new Insets(30));
        root.setAlignment(Pos.CENTER);
        root.setStyle("-fx-background-color: white;");

        Text titleText = new Text("Вход в систему");
        titleText.setStyle("-fx-font-size: 22px; -fx-font-weight: bold;");

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(15);
        grid.setAlignment(Pos.CENTER);

        emailField = new TextField();
        emailField.setPromptText("Email");
        emailField.setPrefWidth(250);
        emailField.setPrefHeight(35);

        passwordField = new PasswordField();
        passwordField.setPromptText("Пароль");
        passwordField.setPrefWidth(250);
        passwordField.setPrefHeight(35);

        errorLabel = new Label();
        errorLabel.setStyle("-fx-text-fill: red; -fx-font-size: 12px;");
        errorLabel.setVisible(false);

        Button loginBtn = new Button("Войти");
        loginBtn.setStyle("-fx-background-color: #4CAF50; -fx-text-fill: white; -fx-font-size: 14px; -fx-padding: 8 20; -fx-background-radius: 5;");
        loginBtn.setOnAction(e -> handleLogin());

        Button registerBtn = new Button("Зарегистрироваться");
        registerBtn.setStyle("-fx-background-color: #2196F3; -fx-text-fill: white; -fx-font-size: 14px; -fx-padding: 8 20; -fx-background-radius: 5;");
        registerBtn.setOnAction(e -> {
            dialogStage.close();
            showRegisterDialog();
        });

        Button cancelBtn = new Button("Отмена");
        cancelBtn.setStyle("-fx-background-color: #9e9e9e; -fx-text-fill: white; -fx-font-size: 14px; -fx-padding: 8 20; -fx-background-radius: 5;");
        cancelBtn.setOnAction(e -> dialogStage.close());

        HBox buttonBox = new HBox(15, loginBtn, registerBtn, cancelBtn);
        buttonBox.setAlignment(Pos.CENTER);

        grid.add(new Label("Email:"), 0, 0);
        grid.add(emailField, 1, 0);
        grid.add(new Label("Пароль:"), 0, 1);
        grid.add(passwordField, 1, 1);

        root.getChildren().addAll(titleText, grid, errorLabel, buttonBox);

        Scene scene = new Scene(root, 450, 350);
        dialogStage.setScene(scene);
    }

    private void handleLogin() {
        String email = emailField.getText().trim();
        String password = passwordField.getText();

        if (email.isEmpty() || password.isEmpty()) {
            errorLabel.setText("Заполните все поля");
            errorLabel.setVisible(true);
            return;
        }

        errorLabel.setVisible(false);

        new Thread(() -> {
            try {
                User user = authService.login(email, password);

                javafx.application.Platform.runLater(() -> {
                    if (user != null) {
                        SessionManager.getInstance().setCurrentUser(user);
                        dialogStage.close();
                        if (onSuccess != null) {
                            onSuccess.run();
                        }
                        FurnitureStoreApp.refreshCatalog();
                    } else {
                        errorLabel.setText("Неверный email или пароль");
                        errorLabel.setVisible(true);
                    }
                });
            } catch (SQLException e) {
                javafx.application.Platform.runLater(() -> {
                    errorLabel.setText("Ошибка подключения: " + e.getMessage());
                    errorLabel.setVisible(true);
                });
                LOGGER.log(Level.SEVERE, "Login error", e);
            }
        }).start();
    }

    private void showRegisterDialog() {
        RegisterDialog registerDialog = new RegisterDialog(() -> {
            if (onSuccess != null) {
                onSuccess.run();
            }
            FurnitureStoreApp.refreshCatalog();
        });
        registerDialog.show();
    }

    public void show() {
        dialogStage.show();
    }
}