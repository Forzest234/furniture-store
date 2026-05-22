package com.example.furniturestore.controllers;

import com.example.furniturestore.FurnitureStoreApp;
import com.example.furniturestore.models.User;
import com.example.furniturestore.services.DatabaseService;
import com.example.furniturestore.utils.SessionManager;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import java.io.IOException;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;


public class ProfileController {
    private VBox view;
    private TextField fullNameField;
    private TextField phoneField;
    private TextArea addressArea;
    private TextField emailField;
    private TextField usernameField;
    private Label errorLabel;
    private Label successLabel;
    private PasswordField currentPasswordField;
    private PasswordField newPasswordField;
    private PasswordField confirmPasswordField;

    public ProfileController() {
        createView();
        loadUserData();
    }

    private void createView() {
        view = new VBox(20);
        view.setPadding(new Insets(30));
        view.setStyle("-fx-background-color: #f5f5f5;");
        view.setAlignment(Pos.TOP_CENTER);


        Label titleLabel = new Label("Мой профиль");
        titleLabel.setStyle("-fx-font-size: 28px; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");

        VBox centerWrapper = new VBox();
        centerWrapper.setAlignment(Pos.CENTER);
        centerWrapper.setMaxWidth(900);
        centerWrapper.setFillWidth(true);

        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);

        VBox contentBox = new VBox(20);
        contentBox.setPadding(new Insets(20));
        contentBox.setAlignment(Pos.TOP_CENTER);
        contentBox.setFillWidth(true);

        GridPane infoGrid = createInfoGrid();
        GridPane passwordGrid = createPasswordGrid();

        errorLabel = new Label();
        errorLabel.setStyle("-fx-text-fill: #f44336; -fx-font-size: 12px;");
        errorLabel.setVisible(false);
        errorLabel.setAlignment(Pos.CENTER);
        errorLabel.setMaxWidth(Double.MAX_VALUE);

        successLabel = new Label();
        successLabel.setStyle("-fx-text-fill: #4CAF50; -fx-font-size: 12px;");
        successLabel.setVisible(false);
        successLabel.setAlignment(Pos.CENTER);
        successLabel.setMaxWidth(Double.MAX_VALUE);

        HBox buttonBox = new HBox(15);
        buttonBox.setAlignment(Pos.CENTER);

        Button saveBtn = new Button("Сохранить изменения");
        saveBtn.setStyle("-fx-background-color: #4CAF50; -fx-text-fill: white; -fx-padding: 10 25; -fx-font-size: 14px; -fx-background-radius: 5; -fx-cursor: hand;");
        saveBtn.setOnAction(e -> saveProfile());

        Button cancelBtn = new Button("Отмена");
        cancelBtn.setStyle("-fx-background-color: #9e9e9e; -fx-text-fill: white; -fx-padding: 10 25; -fx-font-size: 14px; -fx-background-radius: 5; -fx-cursor: hand;");
        cancelBtn.setOnAction(e -> loadUserData());

        buttonBox.getChildren().addAll(saveBtn, cancelBtn);

        contentBox.getChildren().addAll(infoGrid, new Separator(), passwordGrid, errorLabel, successLabel, buttonBox);
        scrollPane.setContent(contentBox);
        centerWrapper.getChildren().add(scrollPane);
        view.getChildren().addAll(titleLabel, centerWrapper);
    }

    private GridPane createInfoGrid() {
        GridPane grid = new GridPane();
        grid.setHgap(15);
        grid.setVgap(15);
        grid.setPadding(new Insets(20));
        grid.setAlignment(Pos.CENTER);
        grid.setStyle("-fx-background-color: white; -fx-border-radius: 10; -fx-background-radius: 10; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.1), 5, 0, 0, 2);");

        Label sectionLabel = new Label("Личная информация");
        sectionLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        GridPane.setColumnSpan(sectionLabel, 2);
        grid.add(sectionLabel, 0, 0);

        fullNameField = new TextField();
        fullNameField.setPromptText("Введите полное имя");
        fullNameField.setPrefWidth(350);
        fullNameField.setStyle("-fx-padding: 8; -fx-font-size: 14px; -fx-background-radius: 5;");

        phoneField = new TextField();
        phoneField.setPromptText("+7 (___) ___-__-__");
        phoneField.setText("+7 (");
        phoneField.setPrefWidth(350);
        phoneField.setStyle("-fx-padding: 8; -fx-font-size: 14px; -fx-background-radius: 5;");

        phoneField.textProperty().addListener((obs, oldValue, newValue) -> {
            String formatted = formatPhoneNumber(newValue);
            if (!formatted.equals(phoneField.getText())) {
                phoneField.setText(formatted);
                phoneField.positionCaret(phoneField.getText().length());
            }
        });

        phoneField.focusedProperty().addListener((obs, wasFocused, isFocused) -> {
            if (!isFocused) {
                String text = phoneField.getText();
                String digits = text.replaceAll("\\D", "");
                if (digits.length() == 11) {
                    phoneField.setText(formatPhoneNumber("+" + digits));
                } else if (digits.length() > 0 && digits.length() < 11) {
                    phoneField.setText("+7 (" + digits.substring(1));
                } else if (digits.isEmpty()) {
                    phoneField.setText("+7 (");
                }
            }
        });

        addressArea = new TextArea();
        addressArea.setPromptText("Введите адрес доставки (город, улица, дом, квартира)");
        addressArea.setPrefRowCount(3);
        addressArea.setPrefWidth(350);
        addressArea.setWrapText(true);
        addressArea.setStyle("-fx-padding: 8; -fx-font-size: 14px; -fx-background-radius: 5;");

        emailField = new TextField();
        emailField.setPromptText("Email");
        emailField.setPrefWidth(350);
        emailField.setEditable(false);
        emailField.setStyle("-fx-padding: 8; -fx-font-size: 14px; -fx-background-radius: 5; -fx-background-color: #f0f0f0;");

        usernameField = new TextField();
        usernameField.setPromptText("Имя пользователя");
        usernameField.setPrefWidth(350);
        usernameField.setStyle("-fx-padding: 8; -fx-font-size: 14px; -fx-background-radius: 5;");

        Label fullNameLabel = new Label("Полное имя:");
        fullNameLabel.setStyle("-fx-font-size: 14px;");
        Label phoneLabel = new Label("Телефон:");
        phoneLabel.setStyle("-fx-font-size: 14px;");
        Label addressLabel = new Label("Адрес доставки:");
        addressLabel.setStyle("-fx-font-size: 14px;");
        Label emailLabel = new Label("Email:");
        emailLabel.setStyle("-fx-font-size: 14px;");
        Label usernameLabel = new Label("Имя пользователя:");
        usernameLabel.setStyle("-fx-font-size: 14px;");

        grid.add(fullNameLabel, 0, 1);
        grid.add(fullNameField, 1, 1);
        grid.add(phoneLabel, 0, 2);
        grid.add(phoneField, 1, 2);
        grid.add(addressLabel, 0, 3);
        grid.add(addressArea, 1, 3);
        grid.add(emailLabel, 0, 4);
        grid.add(emailField, 1, 4);
        grid.add(usernameLabel, 0, 5);
        grid.add(usernameField, 1, 5);

        return grid;
    }

    private String formatPhoneNumber(String input) {
        String digits = input.replaceAll("\\D", "");

        if (digits.isEmpty()) {
            return "+7 (";
        }

        if (digits.startsWith("7") || digits.startsWith("8")) {
            if (digits.startsWith("8")) {
                digits = "7" + digits.substring(1);
            }
        } else if (digits.startsWith("9")) {
            digits = "7" + digits;
        }

        StringBuilder result = new StringBuilder("+7 (");

        if (digits.length() > 1) {
            String areaCode = digits.substring(1, Math.min(4, digits.length()));
            result.append(areaCode);
        }
        result.append(") ");

        if (digits.length() > 4) {
            String firstPart = digits.substring(4, Math.min(7, digits.length()));
            result.append(firstPart);
        }
        result.append("-");

        if (digits.length() > 7) {
            String secondPart = digits.substring(7, Math.min(9, digits.length()));
            result.append(secondPart);
        }
        result.append("-");

        if (digits.length() > 9) {
            String thirdPart = digits.substring(9, Math.min(11, digits.length()));
            result.append(thirdPart);
        }

        return result.toString();
    }

    private String getRawPhoneNumber(String formattedPhone) {
        String digits = formattedPhone.replaceAll("\\D", "");
        if (digits.startsWith("7") && digits.length() == 11) {
            return digits;
        }
        if (digits.startsWith("8") && digits.length() == 11) {
            return "7" + digits.substring(1);
        }
        if (digits.length() == 10) {
            return "7" + digits;
        }
        return digits;
    }

    private GridPane createPasswordGrid() {
        GridPane grid = new GridPane();
        grid.setHgap(15);
        grid.setVgap(15);
        grid.setPadding(new Insets(20));
        grid.setAlignment(Pos.CENTER);
        grid.setStyle("-fx-background-color: white; -fx-border-radius: 10; -fx-background-radius: 10; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.1), 5, 0, 0, 2);");

        Label sectionLabel = new Label("Смена пароля");
        sectionLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        GridPane.setColumnSpan(sectionLabel, 2);
        grid.add(sectionLabel, 0, 0);

        currentPasswordField = new PasswordField();
        currentPasswordField.setPromptText("Введите текущий пароль");
        currentPasswordField.setPrefWidth(350);
        currentPasswordField.setStyle("-fx-padding: 8; -fx-font-size: 14px; -fx-background-radius: 5;");

        newPasswordField = new PasswordField();
        newPasswordField.setPromptText("Введите новый пароль (мин. 6 символов)");
        newPasswordField.setPrefWidth(350);
        newPasswordField.setStyle("-fx-padding: 8; -fx-font-size: 14px; -fx-background-radius: 5;");

        confirmPasswordField = new PasswordField();
        confirmPasswordField.setPromptText("Подтвердите новый пароль");
        confirmPasswordField.setPrefWidth(350);
        confirmPasswordField.setStyle("-fx-padding: 8; -fx-font-size: 14px; -fx-background-radius: 5;");

        Label currentLabel = new Label("Текущий пароль:");
        currentLabel.setStyle("-fx-font-size: 14px;");
        Label newLabel = new Label("Новый пароль:");
        newLabel.setStyle("-fx-font-size: 14px;");
        Label confirmLabel = new Label("Подтверждение:");
        confirmLabel.setStyle("-fx-font-size: 14px;");

        grid.add(currentLabel, 0, 1);
        grid.add(currentPasswordField, 1, 1);
        grid.add(newLabel, 0, 2);
        grid.add(newPasswordField, 1, 2);
        grid.add(confirmLabel, 0, 3);
        grid.add(confirmPasswordField, 1, 3);

        return grid;
    }

    private void loadUserData() {
        User currentUser = SessionManager.getInstance().getCurrentUser();
        if (currentUser == null) return;

        emailField.setText(currentUser.getEmail() != null ? currentUser.getEmail() : "");
        usernameField.setText(currentUser.getUsername() != null ? currentUser.getUsername() : "");
        fullNameField.setText(currentUser.getFullName() != null ? currentUser.getFullName() : "");

        String phone = currentUser.getPhone() != null ? currentUser.getPhone() : "";
        if (!phone.isEmpty()) {
            String digits = phone.replaceAll("\\D", "");
            if (digits.length() == 11) {
                phoneField.setText(formatPhoneNumber("+" + digits));
            } else if (digits.length() == 10) {
                phoneField.setText(formatPhoneNumber("+7" + digits));
            } else {
                phoneField.setText(formatPhoneNumber(digits));
            }
        } else {
            phoneField.setText("+7 (");
        }

        addressArea.setText(currentUser.getAddress() != null ? currentUser.getAddress() : "");

        currentPasswordField.clear();
        newPasswordField.clear();
        confirmPasswordField.clear();
        errorLabel.setVisible(false);
        successLabel.setVisible(false);
    }

    private void saveProfile() {
        User currentUser = SessionManager.getInstance().getCurrentUser();
        if (currentUser == null) return;

        String newUsername = usernameField.getText().trim();
        String newFullName = fullNameField.getText().trim();
        String newPhone = getRawPhoneNumber(phoneField.getText());
        String newAddress = addressArea.getText().trim();

        if (newUsername.isEmpty()) {
            showError("Имя пользователя не может быть пустым");
            return;
        }

        if (!newPhone.isEmpty() && newPhone.length() != 11) {
            showError("Телефон должен содержать 11 цифр (например: 79261234567)");
            return;
        }

        try {
            Map<String, Object> updates = new HashMap<>();
            updates.put("username", newUsername);
            updates.put("full_name", newFullName);
            updates.put("phone", newPhone.isEmpty() ? null : newPhone);
            updates.put("address", newAddress.isEmpty() ? null : newAddress);

            DatabaseService.getInstance().update("users", currentUser.getId(), updates, User.class);

            currentUser.setUsername(newUsername);
            currentUser.setFullName(newFullName);
            currentUser.setPhone(newPhone.isEmpty() ? null : newPhone);
            currentUser.setAddress(newAddress.isEmpty() ? null : newAddress);

            String currentPassword = currentPasswordField.getText();
            String newPassword = newPasswordField.getText();
            String confirmPassword = confirmPasswordField.getText();

            if (!currentPassword.isEmpty() || !newPassword.isEmpty() || !confirmPassword.isEmpty()) {
                changePassword(currentPassword, newPassword, confirmPassword);
            } else {
                showSuccess("Профиль успешно обновлен");
                loadUserData();
            }

        } catch (SQLException | IOException e) {
            showError("Ошибка сохранения: " + e.getMessage());
        }
    }

    private void changePassword(String currentPassword, String newPassword, String confirmPassword) {
        User currentUser = SessionManager.getInstance().getCurrentUser();

        if (newPassword.length() < 6 && !newPassword.isEmpty()) {
            showError("Новый пароль должен содержать минимум 6 символов");
            return;
        }

        if (!newPassword.equals(confirmPassword)) {
            showError("Новый пароль и подтверждение не совпадают");
            return;
        }

        try {
            if (!org.mindrot.jbcrypt.BCrypt.checkpw(currentPassword, currentUser.getPasswordHash())) {
                showError("Неверный текущий пароль");
                return;
            }

            String newPasswordHash = org.mindrot.jbcrypt.BCrypt.hashpw(newPassword, org.mindrot.jbcrypt.BCrypt.gensalt());

            Map<String, Object> updates = new HashMap<>();
            updates.put("password_hash", newPasswordHash);

            DatabaseService.getInstance().update("users", currentUser.getId(), updates, User.class);

            currentUser.setPasswordHash(newPasswordHash);

            showSuccess("Профиль и пароль успешно обновлены");
            loadUserData();

        } catch (Exception e) {
            showError("Ошибка смены пароля: " + e.getMessage());
        }
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        successLabel.setVisible(false);
    }

    private void showSuccess(String message) {
        successLabel.setText(message);
        successLabel.setVisible(true);
        errorLabel.setVisible(false);
    }

    public VBox getView() {
        return view;
    }
}