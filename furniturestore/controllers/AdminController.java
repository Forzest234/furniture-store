package com.example.furniturestore.controllers;

import com.example.furniturestore.models.Order;
import com.example.furniturestore.models.Product;
import com.example.furniturestore.models.User;
import com.example.furniturestore.services.ProductService;
import com.example.furniturestore.services.DatabaseService;
import com.example.furniturestore.utils.SessionManager;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class AdminController {
    private VBox view;
    private final ProductService productService;
    private final DatabaseService databaseService;
    private TabPane tabPane;

    public AdminController() {
        this.productService = new ProductService();
        this.databaseService = DatabaseService.getInstance();
        createView();

        if (!SessionManager.getInstance().isAdmin()) {
            showAccessDenied();
        } else {
            loadData();
        }
    }

    private void createView() {
        view = new VBox(10);
        view.setPadding(new Insets(20));

        Label titleLabel = new Label("Панель администратора");
        titleLabel.setStyle("-fx-font-size: 24px; -fx-font-weight: bold;");

        tabPane = new TabPane();
        tabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        tabPane.setStyle("-fx-tab-min-width: 120px; -fx-tab-max-width: 150px;");

        Tab productsTab = new Tab("Товары");
        Tab ordersTab = new Tab("Заказы");
        Tab usersTab = new Tab("Пользователи");
        Tab statisticsTab = new Tab("Статистика");

        productsTab.setContent(createProductsPanel());
        ordersTab.setContent(createOrdersPanel());
        usersTab.setContent(createUsersPanel());

        StatisticsController statsController = new StatisticsController();
        statisticsTab.setContent(statsController.getView());

        tabPane.getTabs().addAll(productsTab, ordersTab, usersTab, statisticsTab);

        for (Tab tab : tabPane.getTabs()) {
            tab.setStyle("-fx-pref-width: 120px;");
        }

        view.getChildren().addAll(titleLabel, tabPane);
    }

    private VBox createProductsPanel() {
        VBox panel = new VBox(10);
        panel.setPadding(new Insets(10));

        Button addBtn = new Button("+ Добавить товар");
        addBtn.setStyle("-fx-background-color: #4CAF50; -fx-text-fill: white;");
        addBtn.setOnAction(e -> showAddProductDialog());

        ListView<Product> productList = new ListView<>();
        productList.setCellFactory(param -> new ListCell<>() {
            @Override
            protected void updateItem(Product product, boolean empty) {
                super.updateItem(product, empty);
                if (empty || product == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    HBox hbox = new HBox(10);
                    Label nameLabel = new Label(product.getName());
                    Label priceLabel = new Label(String.format("%.2f руб.", product.getPrice()));
                    Label stockLabel = new Label("В наличии: " + product.getStock());
                    Label categoryLabel = new Label(product.getCategoryName() != null ? product.getCategoryName() : "Без категории");

                    Button editBtn = new Button("Редактировать");
                    Button deleteBtn = new Button("Удалить");

                    editBtn.setOnAction(e -> showEditProductDialog(product));
                    deleteBtn.setOnAction(e -> deleteProduct(product, productList));

                    hbox.getChildren().addAll(nameLabel, categoryLabel, priceLabel, stockLabel, editBtn, deleteBtn);
                    setGraphic(hbox);
                }
            }
        });

        panel.getChildren().addAll(addBtn, productList);

        try {
            List<Product> products = productService.getAllProducts();
            productList.getItems().addAll(products);
        } catch (SQLException e) {
            showError("Ошибка загрузки товаров: " + e.getMessage());
        }

        return panel;
    }

    private VBox createOrdersPanel() {
        VBox panel = new VBox(10);
        panel.setPadding(new Insets(10));

        ListView<Order> orderList = new ListView<>();
        orderList.setCellFactory(param -> new ListCell<>() {
            @Override
            protected void updateItem(Order order, boolean empty) {
                super.updateItem(order, empty);
                if (empty || order == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    VBox vbox = new VBox(5);
                    String orderId = order.getId();
                    if (orderId != null && orderId.length() > 8) {
                        orderId = orderId.substring(0, 8);
                    } else if (orderId == null) {
                        orderId = "unknown";
                    }
                    Label idLabel = new Label("Заказ #" + orderId);
                    Label dateLabel = new Label("Дата: " + new java.util.Date(order.getOrderDate()));
                    Label totalLabel = new Label(String.format("Сумма: %.2f руб.", order.getTotalAmount()));
                    Label addressLabel = new Label("Адрес: " + (order.getDeliveryAddress() != null ? order.getDeliveryAddress() : "Не указан"));
                    Label phoneLabel = new Label("Телефон: " + (order.getPhone() != null ? order.getPhone() : "Не указан"));

                    ComboBox<String> statusBox = new ComboBox<>();
                    statusBox.getItems().addAll("НОВЫЙ", "В ОБРАБОТКЕ", "ДОСТАВЛЕН", "ОТМЕНЕН");
                    statusBox.setValue(order.getStatus());
                    statusBox.setOnAction(e -> {
                        try {
                            order.setStatus(statusBox.getValue());
                            databaseService.update("orders", order.getId(), order, Order.class);
                            showMessage("Статус заказа обновлен");
                        } catch (SQLException | IOException ex) {
                            showError("Ошибка обновления статуса");
                        }
                    });

                    vbox.getChildren().addAll(idLabel, dateLabel, totalLabel, addressLabel, phoneLabel, statusBox);
                    setGraphic(vbox);
                }
            }
        });

        panel.getChildren().add(orderList);

        try {
            List<Order> orders = databaseService.select("orders", Order.class);
            if (orders != null && !orders.isEmpty()) {
                orderList.getItems().addAll(orders);
            } else {
                Label emptyLabel = new Label("Заказов нет");
                emptyLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: #666;");
                panel.getChildren().add(emptyLabel);
                orderList.setVisible(false);
            }
        } catch (SQLException e) {
            showError("Ошибка загрузки заказов: " + e.getMessage());
            Label errorLabel = new Label("Ошибка загрузки заказов");
            errorLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: red;");
            panel.getChildren().add(errorLabel);
        }

        return panel;
    }

    private VBox createUsersPanel() {
        VBox panel = new VBox(10);
        panel.setPadding(new Insets(10));

        ListView<User> userList = new ListView<>();
        userList.setCellFactory(param -> new ListCell<>() {
            @Override
            protected void updateItem(User user, boolean empty) {
                super.updateItem(user, empty);
                if (empty || user == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    HBox hbox = new HBox(10);
                    Label emailLabel = new Label(user.getEmail());
                    Label usernameLabel = new Label(user.getUsername());
                    Label roleLabel = new Label("Роль: " + user.getRole());

                    ComboBox<String> roleBox = new ComboBox<>();
                    roleBox.getItems().addAll("USER", "ADMIN");
                    roleBox.setValue(user.getRole());
                    roleBox.setOnAction(e -> {
                        try {
                            user.setRole(roleBox.getValue());
                            databaseService.update("users", user.getId(), user, User.class);
                            showMessage("Роль пользователя обновлена");
                        } catch (SQLException | IOException ex) {
                            showError("Ошибка обновления роли");
                        }
                    });

                    Button blockBtn = new Button("Заблокировать");
                    blockBtn.setStyle("-fx-background-color: #f44336; -fx-text-fill: white;");

                    hbox.getChildren().addAll(emailLabel, usernameLabel, roleLabel, roleBox, blockBtn);
                    setGraphic(hbox);
                }
            }
        });

        panel.getChildren().add(userList);

        try {
            List<User> users = databaseService.select("users", User.class);
            userList.getItems().addAll(users);
        } catch (SQLException e) {
            showError("Ошибка загрузки пользователей: " + e.getMessage());
        }

        return panel;
    }

    private void showAddProductDialog() {
        Dialog<Product> dialog = new Dialog<>();
        dialog.setTitle("Добавить товар");
        dialog.setHeaderText("Введите данные товара");

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20));

        TextField nameField = new TextField();
        TextArea descArea = new TextArea();
        descArea.setPrefRowCount(3);
        TextField priceField = new TextField();
        TextField categoryField = new TextField();
        TextField stockField = new TextField();

        grid.add(new Label("Название:"), 0, 0);
        grid.add(nameField, 1, 0);
        grid.add(new Label("Описание:"), 0, 1);
        grid.add(descArea, 1, 1);
        grid.add(new Label("Цена:"), 0, 2);
        grid.add(priceField, 1, 2);
        grid.add(new Label("Категория:"), 0, 3);
        grid.add(categoryField, 1, 3);
        grid.add(new Label("Количество:"), 0, 4);
        grid.add(stockField, 1, 4);

        dialog.getDialogPane().setContent(grid);

        ButtonType addButtonType = new ButtonType("Добавить", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelButtonType = new ButtonType("Отмена", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().addAll(addButtonType, cancelButtonType);

        dialog.setResultConverter(button -> {
            if (button == addButtonType) {
                try {
                    Product product = new Product();
                    product.setName(nameField.getText());
                    product.setDescription(descArea.getText());
                    product.setPrice(Double.parseDouble(priceField.getText()));
                    product.setCategoryName(categoryField.getText());
                    product.setStock(Integer.parseInt(stockField.getText()));
                    return product;
                } catch (NumberFormatException e) {
                    showError("Некорректный формат цены или количества");
                    return null;
                }
            }
            return null;
        });

        Optional<Product> result = dialog.showAndWait();
        result.ifPresent(product -> {
            try {
                productService.addProduct(product);
                showMessage("Товар добавлен");
                refreshProductsTab();
            } catch (SQLException e) {
                showError("Ошибка добавления товара: " + e.getMessage());
            }
        });
    }

    private void showEditProductDialog(Product product) {
        Dialog<Product> dialog = new Dialog<>();
        dialog.setTitle("Редактировать товар");

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20));

        TextField nameField = new TextField(product.getName());
        TextArea descArea = new TextArea(product.getDescription());
        descArea.setPrefRowCount(3);
        TextField priceField = new TextField(String.valueOf(product.getPrice()));
        TextField categoryField = new TextField(product.getCategoryName());
        TextField stockField = new TextField(String.valueOf(product.getStock()));

        grid.add(new Label("Название:"), 0, 0);
        grid.add(nameField, 1, 0);
        grid.add(new Label("Описание:"), 0, 1);
        grid.add(descArea, 1, 1);
        grid.add(new Label("Цена:"), 0, 2);
        grid.add(priceField, 1, 2);
        grid.add(new Label("Категория:"), 0, 3);
        grid.add(categoryField, 1, 3);
        grid.add(new Label("Количество:"), 0, 4);
        grid.add(stockField, 1, 4);

        dialog.getDialogPane().setContent(grid);

        ButtonType saveButtonType = new ButtonType("Сохранить", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelButtonType = new ButtonType("Отмена", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButtonType, cancelButtonType);

        dialog.setResultConverter(button -> {
            if (button == saveButtonType) {
                try {
                    product.setName(nameField.getText());
                    product.setDescription(descArea.getText());
                    product.setPrice(Double.parseDouble(priceField.getText()));
                    product.setCategoryName(categoryField.getText());
                    product.setStock(Integer.parseInt(stockField.getText()));
                    return product;
                } catch (NumberFormatException e) {
                    showError("Некорректный формат цены или количества");
                    return null;
                }
            }
            return null;
        });

        Optional<Product> result = dialog.showAndWait();
        result.ifPresent(p -> {
            try {
                productService.updateProduct(p);
                showMessage("Товар обновлен");
                refreshProductsTab();
            } catch (SQLException e) {
                showError("Ошибка обновления товара: " + e.getMessage());
            }
        });
    }

    private void deleteProduct(Product product, ListView<Product> productList) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Подтверждение");
        confirm.setHeaderText("Удаление товара");
        confirm.setContentText("Вы уверены, что хотите удалить товар \"" + product.getName() + "\"?");

        ButtonType yesButton = new ButtonType("Да", ButtonBar.ButtonData.YES);
        ButtonType noButton = new ButtonType("Нет", ButtonBar.ButtonData.NO);
        confirm.getButtonTypes().setAll(yesButton, noButton);

        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == yesButton) {
            try {
                productService.deleteProduct(product.getId());
                productList.getItems().remove(product);
                showMessage("Товар удален");
            } catch (SQLException e) {
                showError("Ошибка удаления товара: " + e.getMessage());
            }
        }
    }

    private void refreshProductsTab() {
        Tab productsTab = tabPane.getTabs().getFirst();
        productsTab.setContent(createProductsPanel());
    }

    private void showAccessDenied() {
        Label deniedLabel = new Label("Доступ запрещен. Требуются права администратора.");
        deniedLabel.setStyle("-fx-font-size: 18px; -fx-text-fill: red;");
        view.getChildren().clear();
        view.getChildren().add(deniedLabel);
    }

    private void loadData() {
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
        alert.setTitle("Информация");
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