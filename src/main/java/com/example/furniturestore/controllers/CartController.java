package com.example.furniturestore.controllers;

import com.example.furniturestore.FurnitureStoreApp;
import com.example.furniturestore.LoginDialog;
import com.example.furniturestore.RegisterDialog;
import com.example.furniturestore.models.CartItem;
import com.example.furniturestore.models.Order;
import com.example.furniturestore.services.DatabaseService;
import com.example.furniturestore.utils.CartManager;
import com.example.furniturestore.utils.SessionManager;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import java.io.ByteArrayInputStream;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class CartController {
    private VBox view;
    private final CartManager cartManager;
    @FXML
    private Label totalLabel;
    @FXML
    private VBox itemsContainer;

    public CartController() {
        this.cartManager = CartManager.getInstance();
        createView();
        refreshCartDisplay();
    }

    private void createView() {
        view = new VBox(10);
        view.setPadding(new Insets(20));

        Label titleLabel = new Label("Корзина");
        titleLabel.setStyle("-fx-font-size: 24px; -fx-font-weight: bold;");

        itemsContainer = new VBox(10);
        itemsContainer.setPadding(new Insets(10));

        totalLabel = new Label();
        totalLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");

        Button checkoutBtn = new Button("Оформить заказ");
        checkoutBtn.setStyle("-fx-background-color: #4CAF50; -fx-text-fill: white; -fx-font-size: 14px;");
        checkoutBtn.setOnAction(e -> checkout());

        HBox buttonBox = new HBox(10);
        Button clearCartBtn = new Button("Очистить корзину");
        clearCartBtn.setStyle("-fx-background-color: #f44336; -fx-text-fill: white;");
        clearCartBtn.setOnAction(e -> {
            cartManager.clearCart();
            refreshCartDisplay();
        });
        buttonBox.getChildren().addAll(checkoutBtn, clearCartBtn);

        view.getChildren().addAll(titleLabel, itemsContainer, totalLabel, buttonBox);
    }

    private void refreshCartDisplay() {
        itemsContainer.getChildren().clear();

        List<CartItem> cartItems = cartManager.getCartItems();

        if (cartItems.isEmpty()) {
            Label emptyLabel = new Label("Корзина пуста");
            emptyLabel.setStyle("-fx-font-size: 16px; -fx-text-fill: #666;");
            itemsContainer.getChildren().add(emptyLabel);
        } else {
            for (CartItem item : cartItems) {
                VBox itemRow = createCartItemRow(item);
                itemsContainer.getChildren().add(itemRow);
            }
        }

        updateTotal();
    }

    private VBox createCartItemRow(CartItem item) {
        VBox row = new VBox(5);
        row.setPadding(new Insets(10));
        row.setStyle("-fx-border-color: #ddd; -fx-border-radius: 5; -fx-background-color: #f9f9f9;");

        com.example.furniturestore.models.Product product = item.getProduct();

        HBox contentBox = new HBox(15);

        ImageView imageView = createProductImageView(product);

        VBox infoBox = createProductInfoBox(product, item);

        contentBox.getChildren().addAll(imageView, infoBox);
        row.getChildren().add(contentBox);

        return row;
    }

    private ImageView createProductImageView(com.example.furniturestore.models.Product product) {
        ImageView imageView = new ImageView();
        imageView.setFitWidth(60);
        imageView.setFitHeight(60);
        imageView.setPreserveRatio(true);

        if (product.getImageData() != null && product.getImageData().length > 0) {
            try {
                ByteArrayInputStream bis = new ByteArrayInputStream(product.getImageData());
                Image image = new Image(bis);
                imageView.setImage(image);
            } catch (Exception e) {
                imageView.setStyle("-fx-background-color: #f0f0f0;");
            }
        } else {
            imageView.setStyle("-fx-background-color: #f0f0f0;");
        }

        return imageView;
    }

    private VBox createProductInfoBox(com.example.furniturestore.models.Product product, CartItem item) {
        VBox infoBox = new VBox(5);

        Label nameLabel = new Label(product.getName());
        nameLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: bold;");

        Label priceLabel = new Label(String.format("Цена: %.2f руб.", product.getPrice()));

        HBox quantityBox = new HBox(10);
        Label quantityLabel = new Label("Количество: ");

        Spinner<Integer> quantitySpinner = new Spinner<>(1, product.getStock(), item.getQuantity());
        quantitySpinner.valueProperty().addListener((obs, oldVal, newVal) -> {
            item.setQuantity(newVal);
            cartManager.updateQuantity(product.getId(), newVal);
            refreshCartDisplay();
        });

        Label subtotalLabel = new Label(String.format("Сумма: %.2f руб.", item.getTotalPrice()));

        Button removeBtn = new Button("Удалить");
        removeBtn.setStyle("-fx-background-color: #f44336; -fx-text-fill: white;");
        removeBtn.setOnAction(e -> {
            cartManager.removeFromCart(product.getId());
            refreshCartDisplay();
        });

        quantityBox.getChildren().addAll(quantityLabel, quantitySpinner);
        infoBox.getChildren().addAll(nameLabel, priceLabel, quantityBox, subtotalLabel, removeBtn);

        return infoBox;
    }

    private void updateTotal() {
        double total = cartManager.getTotal();
        totalLabel.setText(String.format("Итого: %.2f руб.", total));

        Button checkoutBtn = (Button) ((HBox) view.getChildren().get(3)).getChildren().get(0);
        checkoutBtn.setDisable(cartManager.getCartItems().isEmpty());
    }

    @FXML
    private void checkout() {
        if (cartManager.getCartItems().isEmpty()) {
            showError("Корзина пуста");
            return;
        }

        if (!SessionManager.getInstance().isLoggedIn()) {
            Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
            alert.setTitle("Требуется авторизация");
            alert.setHeaderText("Для оформления заказа необходимо войти в систему");
            alert.setContentText("Хотите войти или зарегистрироваться?");

            ButtonType loginBtn = new ButtonType("Войти", ButtonBar.ButtonData.YES);
            ButtonType registerBtn = new ButtonType("Регистрация", ButtonBar.ButtonData.NO);
            ButtonType cancelBtn = new ButtonType("Отмена", ButtonBar.ButtonData.CANCEL_CLOSE);

            alert.getButtonTypes().setAll(loginBtn, registerBtn, cancelBtn);

            alert.showAndWait().ifPresent(response -> {
                if (response == loginBtn) {
                    FurnitureStoreApp.showLoginDialog(this::checkout);
                } else if (response == registerBtn) {
                    RegisterDialog registerDialog = new RegisterDialog(this::checkout);
                    registerDialog.show();
                }
            });
            return;
        }
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Оформление заказа");
        dialog.setHeaderText("Введите данные для доставки");

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20));

        TextField cityField = new TextField();
        cityField.setPromptText("Введите город (например: Москва)");
        cityField.setPrefWidth(300);

        TextField streetField = new TextField();
        streetField.setPromptText("Введите улицу (например: Ленина)");

        TextField houseField = new TextField();
        houseField.setPromptText("Введите дом (например: 15)");
        houseField.setPrefWidth(100);

        TextField apartmentField = new TextField();
        apartmentField.setPromptText("Введите квартиру (например: 42)");
        apartmentField.setPrefWidth(100);

        TextField phoneField = new TextField();
        phoneField.setPromptText("+7 (___) ___-__-__");
        phoneField.setText("+7 (");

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

        Label totalLabel = new Label(String.format("Сумма заказа: %.2f руб.", cartManager.getTotal()));
        totalLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #4CAF50;");

        HBox houseApartmentBox = new HBox(10, houseField, apartmentField);

        grid.add(new Label("Город:"), 0, 0);
        grid.add(cityField, 1, 0);
        grid.add(new Label("Улица:"), 0, 1);
        grid.add(streetField, 1, 1);
        grid.add(new Label("Дом:"), 0, 2);
        grid.add(houseField, 1, 2);
        grid.add(new Label("Квартира:"), 0, 3);
        grid.add(apartmentField, 1, 3);
        grid.add(new Label("Телефон:"), 0, 4);
        grid.add(phoneField, 1, 4);
        grid.add(totalLabel, 1, 5);

        dialog.getDialogPane().setContent(grid);

        ButtonType okButtonType = new ButtonType("Оформить", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelButtonType = new ButtonType("Отмена", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().addAll(okButtonType, cancelButtonType);

        Button okButton = (Button) dialog.getDialogPane().lookupButton(okButtonType);
        okButton.setDisable(true);

        cityField.textProperty().addListener((obs, old, val) -> validateForm(cityField, streetField, houseField, phoneField, okButton));
        streetField.textProperty().addListener((obs, old, val) -> validateForm(cityField, streetField, houseField, phoneField, okButton));
        houseField.textProperty().addListener((obs, old, val) -> validateForm(cityField, streetField, houseField, phoneField, okButton));
        phoneField.textProperty().addListener((obs, old, val) -> validateForm(cityField, streetField, houseField, phoneField, okButton));

        dialog.setResultConverter(button -> {
            if (button == okButtonType) {
                String city = cityField.getText().trim();
                String street = streetField.getText().trim();
                String house = houseField.getText().trim();
                String apartment = apartmentField.getText().trim();
                String phone = phoneField.getText().trim();

                String fullAddress = String.format("г. %s, ул. %s, д. %s", city, street, house);
                if (!apartment.isEmpty()) {
                    fullAddress += String.format(", кв. %s", apartment);
                }

                saveOrder(fullAddress, phone);
            }
            return null;
        });

        dialog.showAndWait();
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
            return "+" + digits;
        }
        if (digits.startsWith("8") && digits.length() == 11) {
            return "+7" + digits.substring(1);
        }
        if (digits.length() == 10) {
            return "+7" + digits;
        }
        return formattedPhone;
    }

    private void validateForm(TextField cityField, TextField streetField, TextField houseField, TextField phoneField, Button okButton) {
        String city = cityField.getText().trim();
        String street = streetField.getText().trim();
        String house = houseField.getText().trim();
        String phone = phoneField.getText().trim();

        boolean cityValid = !city.isEmpty();
        boolean streetValid = !street.isEmpty();
        boolean houseValid = !house.isEmpty() && house.matches("\\d+[а-яА-Яa-zA-Z]?/?\\d*");

        String rawPhone = getRawPhoneNumber(phone);
        String digits = rawPhone.replaceAll("\\D", "");
        boolean phoneValid = digits.length() == 11 && (digits.startsWith("7") || digits.startsWith("8"));

        okButton.setDisable(!(cityValid && streetValid && houseValid && phoneValid));

        if (!cityValid) cityField.setStyle("-fx-border-color: #f44336; -fx-border-width: 2px;");
        else cityField.setStyle("");

        if (!streetValid) streetField.setStyle("-fx-border-color: #f44336; -fx-border-width: 2px;");
        else streetField.setStyle("");

        if (!houseValid && !house.isEmpty()) houseField.setStyle("-fx-border-color: #f44336; -fx-border-width: 2px;");
        else houseField.setStyle("");

        if (!phoneValid && !phone.isEmpty() && !phone.equals("+7 (")) phoneField.setStyle("-fx-border-color: #f44336; -fx-border-width: 2px;");
        else phoneField.setStyle("");
    }

    private void saveOrder(String address, String phone) {
        try {
            Order order = new Order();
            order.setId(UUID.randomUUID().toString());
            order.setUserId(SessionManager.getInstance().getCurrentUser().getId());
            order.setOrderDate(System.currentTimeMillis());
            order.setStatus("НОВЫЙ");
            order.setTotalAmount(cartManager.getTotal());
            order.setDeliveryAddress(address);
            order.setPhone(getRawPhoneNumber(phone));
            String rawPhone = getRawPhoneNumber(phone);
// fix: проверка длины телефона (11 цифр)
            if (rawPhone.length() != 11) {
                showError("Введите полный номер телефона (11 цифр)");
                return;
            }
            order.setPhone(rawPhone);

            List<CartItem> itemsCopy = new ArrayList<>();
            for (CartItem item : cartManager.getCartItems()) {
                itemsCopy.add(new CartItem(item.getProduct(), item.getQuantity()));
            }
            order.setItems(itemsCopy);

            java.util.Map<String, Object> orderData = new java.util.HashMap<>();
            orderData.put("id", UUID.fromString(order.getId()));
            orderData.put("user_id", UUID.fromString(order.getUserId()));
            orderData.put("order_date", order.getOrderDate());
            orderData.put("status", order.getStatus());
            orderData.put("total_amount", order.getTotalAmount());
            orderData.put("delivery_address", order.getDeliveryAddress());
            orderData.put("phone", order.getPhone());

            DatabaseService.getInstance().insert("orders", orderData, Order.class);

            for (CartItem item : cartManager.getCartItems()) {
                java.util.Map<String, Object> orderItemData = new java.util.HashMap<>();
                orderItemData.put("id", UUID.randomUUID());
                orderItemData.put("order_id", UUID.fromString(order.getId()));
                orderItemData.put("product_id", UUID.fromString(item.getProduct().getId()));
                orderItemData.put("quantity", item.getQuantity());
                orderItemData.put("price", item.getProduct().getPrice());

                DatabaseService.getInstance().insert("order_items", orderItemData, Object.class);
            }

            cartManager.clearCart();
            refreshCartDisplay();
            showMessage("Заказ успешно оформлен!");

        } catch (SQLException e) {
            showError("Ошибка оформления заказа: " + e.getMessage());
            System.err.println("Order save error: " + e.getMessage());
        }
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Ошибка");
        alert.setHeaderText(null);
        alert.setContentText(message);
        ButtonType okButton = new ButtonType("OK", ButtonBar.ButtonData.OK_DONE);
        alert.getButtonTypes().setAll(okButton);
        alert.showAndWait();
    }

    private void showMessage(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Успешно");
        alert.setHeaderText(null);
        alert.setContentText(message);
        ButtonType okButton = new ButtonType("OK", ButtonBar.ButtonData.OK_DONE);
        alert.getButtonTypes().setAll(okButton);
        alert.showAndWait();
    }

    public VBox getView() {
        return view;
    }
}