package com.example.furniturestore;

import com.example.furniturestore.services.AuthService;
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

public class RegisterDialog {
    private Stage dialogStage;
    private TextField emailField;
    private TextField usernameField;
    private TextField phoneField;
    private PasswordField passwordField;
    private PasswordField confirmPasswordField;
    private Label errorLabel;
    private final AuthService authService;
    private Runnable onSuccess;
    private static final Logger LOGGER = Logger.getLogger(RegisterDialog.class.getName());

    public RegisterDialog(Runnable onSuccess) {
        this.authService = new AuthService();
        this.onSuccess = onSuccess;
        createDialog();
    }

    private void createDialog() {
        dialogStage = new Stage();
        dialogStage.initModality(Modality.APPLICATION_MODAL);
        dialogStage.initStyle(StageStyle.UTILITY);
        dialogStage.setTitle("Регистрация");
        dialogStage.setResizable(false);

        VBox root = new VBox(20);
        root.setPadding(new Insets(30));
        root.setAlignment(Pos.CENTER);
        root.setStyle("-fx-background-color: white;");

        Text titleText = new Text("Регистрация");
        titleText.setStyle("-fx-font-size: 22px; -fx-font-weight: bold;");

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(15);
        grid.setAlignment(Pos.CENTER);

        emailField = new TextField();
        emailField.setPromptText("Email");
        emailField.setPrefWidth(250);
        emailField.setPrefHeight(35);

        usernameField = new TextField();
        usernameField.setPromptText("Имя пользователя");
        usernameField.setPrefWidth(250);
        usernameField.setPrefHeight(35);

        phoneField = new TextField();
        phoneField.setPromptText("Телефон (например: +7 999 123-45-67)");
        phoneField.setPrefWidth(250);
        phoneField.setPrefHeight(35);

        passwordField = new PasswordField();
        passwordField.setPromptText("Пароль (минимум 6 символов)");
        passwordField.setPrefWidth(250);
        passwordField.setPrefHeight(35);

        confirmPasswordField = new PasswordField();
        confirmPasswordField.setPromptText("Подтвердите пароль");
        confirmPasswordField.setPrefWidth(250);
        confirmPasswordField.setPrefHeight(35);

        errorLabel = new Label();
        errorLabel.setStyle("-fx-text-fill: red; -fx-font-size: 12px;");
        errorLabel.setVisible(false);

        Button registerBtn = new Button("Зарегистрироваться");
        registerBtn.setStyle("-fx-background-color: #4CAF50; -fx-text-fill: white; -fx-font-size: 14px; -fx-padding: 8 20; -fx-background-radius: 5;");
        registerBtn.setOnAction(e -> handleRegister());

        Button loginBtn = new Button("Уже есть аккаунт? Войти");
        loginBtn.setStyle("-fx-background-color: #2196F3; -fx-text-fill: white; -fx-font-size: 14px; -fx-padding: 8 20; -fx-background-radius: 5;");
        loginBtn.setOnAction(e -> {
            dialogStage.close();
            LoginDialog loginDialog = new LoginDialog(onSuccess);
            loginDialog.show();
        });

        Button cancelBtn = new Button("Отмена");
        cancelBtn.setStyle("-fx-background-color: #9e9e9e; -fx-text-fill: white; -fx-font-size: 14px; -fx-padding: 8 20; -fx-background-radius: 5;");
        cancelBtn.setOnAction(e -> dialogStage.close());

        HBox buttonBox = new HBox(15, registerBtn, loginBtn, cancelBtn);
        buttonBox.setAlignment(Pos.CENTER);

        grid.add(new Label("Email:"), 0, 0);
        grid.add(emailField, 1, 0);
        grid.add(new Label("Имя пользователя:"), 0, 1);
        grid.add(usernameField, 1, 1);
        grid.add(new Label("Телефон:"), 0, 2);
        grid.add(phoneField, 1, 2);
        grid.add(new Label("Пароль:"), 0, 3);
        grid.add(passwordField, 1, 3);
        grid.add(new Label("Подтвердите пароль:"), 0, 4);
        grid.add(confirmPasswordField, 1, 4);

        root.getChildren().addAll(titleText, grid, errorLabel, buttonBox);

        Scene scene = new Scene(root, 500, 520);
        dialogStage.setScene(scene);
    }

    private void handleRegister() {
        String email = emailField.getText().trim();
        String username = usernameField.getText().trim();
        String phone = phoneField.getText().trim();
        String password = passwordField.getText();
        String confirmPassword = confirmPasswordField.getText();

        if (email.isEmpty() || username.isEmpty() || password.isEmpty()) {
            errorLabel.setText("Заполните все обязательные поля");
            errorLabel.setVisible(true);
            return;
        }

        if (!password.equals(confirmPassword)) {
            errorLabel.setText("Пароли не совпадают");
            errorLabel.setVisible(true);
            return;
        }

        if (password.length() < 6) {
            errorLabel.setText("Пароль должен содержать минимум 6 символов");
            errorLabel.setVisible(true);
            return;
        }

        errorLabel.setVisible(false);

        new Thread(() -> {
            try {
                boolean success = authService.register(email, username, password, phone);

                javafx.application.Platform.runLater(() -> {
                    if (success) {
                        showSuccessAndClose();
                    } else {
                        errorLabel.setText("Пользователь с таким email уже существует");
                        errorLabel.setVisible(true);
                    }
                });
            } catch (SQLException e) {
                javafx.application.Platform.runLater(() -> {
                    errorLabel.setText("Ошибка подключения: " + e.getMessage());
                    errorLabel.setVisible(true);
                });
                LOGGER.log(Level.SEVERE, "Registration error", e);
            }
        }).start();
    }

    private void showSuccessAndClose() {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Успешно");
        alert.setHeaderText(null);
        alert.setContentText("Регистрация прошла успешно! Теперь вы можете войти.");
        alert.showAndWait();

        dialogStage.close();
        if (onSuccess != null) {
            onSuccess.run();
        }
        FurnitureStoreApp.refreshCatalog();
    }

    public void show() {
        dialogStage.show();
    }
}