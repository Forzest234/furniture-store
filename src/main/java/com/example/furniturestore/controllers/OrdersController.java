package com.example.furniturestore.controllers;

import com.example.furniturestore.models.Order;
import com.example.furniturestore.models.Product;
import com.example.furniturestore.services.DatabaseService;
import com.example.furniturestore.utils.SessionManager;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import java.io.ByteArrayInputStream;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class OrdersController {
    private VBox view;
    private final DatabaseService databaseService;
    private VBox ordersContainer;
    private ComboBox<String> statusFilter;
    private ComboBox<String> sortFilter;
    private TextField searchField;
    private List<Order> allOrders;
    private Label totalLabel;
    private Label completedLabel;
    private Label cancelledLabel;

    public OrdersController() {
        this.databaseService = DatabaseService.getInstance();
        createView();
        loadOrders();
    }

    private void createView() {
        view = new VBox(15);
        view.setPadding(new Insets(20));
        view.setStyle("-fx-background-color: #f5f5f5;");

        Label titleLabel = new Label("Мои заказы");
        titleLabel.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");

        HBox statsBox = createStatsBox();

        HBox filterBox = createFilterBox();

        ordersContainer = new VBox(15);
        ordersContainer.setPadding(new Insets(10));

        ScrollPane scrollPane = new ScrollPane(ordersContainer);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);

        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        view.getChildren().addAll(titleLabel, statsBox, filterBox, scrollPane);
    }

    private HBox createStatsBox() {
        HBox statsBox = new HBox(20);
        statsBox.setAlignment(Pos.CENTER);
        statsBox.setPadding(new Insets(10));
        statsBox.setStyle("-fx-background-color: white; -fx-border-radius: 10; -fx-background-radius: 10; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.1), 5, 0, 0, 2);");

        totalLabel = createStatCard("Всего заказов", "0", "#3498db");
        completedLabel = createStatCard("Доставлено", "0", "#2ecc71");
        cancelledLabel = createStatCard("Отменено", "0", "#e74c3c");

        statsBox.getChildren().addAll(totalLabel, completedLabel, cancelledLabel);
        return statsBox;
    }

    private Label createStatCard(String title, String value, String color) {
        VBox card = new VBox(5);
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(10, 20, 10, 20));

        Label titleLabel = new Label(title);
        titleLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #7f8c8d;");

        Label valueLabel = new Label(value);
        valueLabel.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: " + color + ";");

        card.getChildren().addAll(titleLabel, valueLabel);

        Label wrapper = new Label();
        wrapper.setGraphic(card);
        wrapper.setStyle("-fx-padding: 0;");
        return wrapper;
    }

    private HBox createFilterBox() {
        HBox filterBox = new HBox(15);
        filterBox.setAlignment(Pos.CENTER_LEFT);
        filterBox.setPadding(new Insets(10));
        filterBox.setStyle("-fx-background-color: white; -fx-border-radius: 10; -fx-background-radius: 10; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.1), 5, 0, 0, 2);");

        Label filterLabel = new Label("Фильтр:");
        filterLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 13px;");

        statusFilter = new ComboBox<>();
        statusFilter.getItems().addAll("Все", "Новый", "В обработке", "Доставлен", "Отменен");
        statusFilter.setValue("Все");
        statusFilter.setPrefWidth(150);
        statusFilter.setStyle("-fx-padding: 5; -fx-background-radius: 5;");
        statusFilter.setOnAction(e -> applyFilters());

        Label sortLabel = new Label("Сортировка:");
        sortLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 13px;");

        sortFilter = new ComboBox<>();
        sortFilter.getItems().addAll("По дате (новые)", "По дате (старые)", "По сумме (возр.)", "По сумме (убыв.)");
        sortFilter.setValue("По дате (новые)");
        sortFilter.setPrefWidth(180);
        sortFilter.setStyle("-fx-padding: 5; -fx-background-radius: 5;");
        sortFilter.setOnAction(e -> applyFilters());

        Label searchLabel = new Label("Поиск:");
        searchLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 13px;");

        searchField = new TextField();
        searchField.setPromptText("№ заказа или товар...");
        searchField.setPrefWidth(250);
        searchField.setStyle("-fx-padding: 5; -fx-background-radius: 5;");
        searchField.textProperty().addListener((obs, old, val) -> applyFilters());

        Button refreshBtn = new Button("Обновить");
        refreshBtn.setStyle("-fx-background-color: #3498db; -fx-text-fill: white; -fx-padding: 5 15; -fx-background-radius: 5; -fx-cursor: hand;");
        refreshBtn.setOnAction(e -> loadOrders());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        filterBox.getChildren().addAll(filterLabel, statusFilter, sortLabel, sortFilter, searchLabel, searchField, spacer, refreshBtn);
        return filterBox;
    }

    private void updateStats() {
        if (allOrders == null) return;

        totalLabel.setText(String.valueOf(allOrders.size()));

        long completed = allOrders.stream()
                .filter(o -> "ДОСТАВЛЕН".equals(o.getStatus()))
                .count();
        completedLabel.setText(String.valueOf(completed));

        long cancelled = allOrders.stream()
                .filter(o -> "ОТМЕНЕН".equals(o.getStatus()))
                .count();
        cancelledLabel.setText(String.valueOf(cancelled));
    }

    private void applyFilters() {
        if (allOrders == null) return;

        List<Order> filtered = allOrders;

        String status = statusFilter.getValue();
        if (status != null && !status.equals("Все")) {
            String statusCode = "";
            switch (status) {
                case "Новый": statusCode = "НОВЫЙ"; break;
                case "В обработке": statusCode = "В ОБРАБОТКЕ"; break;
                case "Доставлен": statusCode = "ДОСТАВЛЕН"; break;
                case "Отменен": statusCode = "ОТМЕНЕН"; break;
                default: statusCode = status;
            }
            final String finalStatusCode = statusCode;
            filtered = filtered.stream()
                    .filter(o -> finalStatusCode.equals(o.getStatus()))
                    .collect(Collectors.toList());
        }

        String searchText = searchField.getText().trim().toLowerCase();
        if (!searchText.isEmpty()) {
            filtered = filtered.stream()
                    .filter(o -> {
                        String orderId = o.getId() != null ? o.getId().toLowerCase() : "";
                        boolean matchesId = orderId.contains(searchText);
                        boolean matchesProduct = false;
                        if (o.getItems() != null) {
                            matchesProduct = o.getItems().stream()
                                    .anyMatch(item -> item.getProduct() != null &&
                                            item.getProduct().getName().toLowerCase().contains(searchText));
                        }
                        return matchesId || matchesProduct;
                    })
                    .collect(Collectors.toList());
        }

        String sort = sortFilter.getValue();
        if (sort != null) {
            switch (sort) {
                case "По дате (новые)":
                    filtered.sort((a, b) -> Long.compare(b.getOrderDate(), a.getOrderDate()));
                    break;
                case "По дате (старые)":
                    filtered.sort((a, b) -> Long.compare(a.getOrderDate(), b.getOrderDate()));
                    break;
                case "По сумме (возр.)":
                    filtered.sort((a, b) -> Double.compare(a.getTotalAmount(), b.getTotalAmount()));
                    break;
                case "По сумме (убыв.)":
                    filtered.sort((a, b) -> Double.compare(b.getTotalAmount(), a.getTotalAmount()));
                    break;
                default:
                    filtered.sort((a, b) -> Long.compare(b.getOrderDate(), a.getOrderDate()));
                    break;
            }
        }

        displayOrders(filtered);
    }

    private void loadOrders() {
        if (!SessionManager.getInstance().isLoggedIn()) {
            return;
        }

        try {
            String userId = SessionManager.getInstance().getCurrentUser().getId();
            allOrders = databaseService.selectWithFilter("orders", "user_id=eq." + userId, Order.class);

            if (allOrders == null) {
                allOrders = new ArrayList<>();
            }

            for (Order order : allOrders) {
                List<com.example.furniturestore.models.CartItem> items = loadOrderItems(order.getId());
                order.setItems(items);
            }

            updateStats();
            applyFilters();

        } catch (SQLException e) {
            showError("Ошибка загрузки заказов: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private List<com.example.furniturestore.models.CartItem> loadOrderItems(String orderId) {
        List<com.example.furniturestore.models.CartItem> items = new ArrayList<>();

        String sql = "SELECT oi.*, p.id as product_id, p.name, p.price, p.image_data, p.image_name, p.image_content_type " +
                "FROM order_items oi " +
                "LEFT JOIN products p ON oi.product_id = p.id " +
                "WHERE oi.order_id = ?";

        try (Connection conn = com.example.furniturestore.config.DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setObject(1, java.util.UUID.fromString(orderId));

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    com.example.furniturestore.models.Product product = new com.example.furniturestore.models.Product();
                    product.setId(rs.getObject("product_id").toString());
                    product.setName(rs.getString("name"));
                    product.setPrice(rs.getDouble("price"));
                    product.setImageData(rs.getBytes("image_data"));
                    product.setImageName(rs.getString("image_name"));
                    product.setImageContentType(rs.getString("image_content_type"));

                    int quantity = rs.getInt("quantity");

                    com.example.furniturestore.models.CartItem item = new com.example.furniturestore.models.CartItem(product, quantity);
                    items.add(item);
                }
            }
        } catch (SQLException e) {
            System.err.println("Error loading order items: " + e.getMessage());
        }

        return items;
    }

    private void displayOrders(List<Order> orders) {
        ordersContainer.getChildren().clear();

        if (orders == null || orders.isEmpty()) {
            VBox emptyBox = new VBox(10);
            emptyBox.setAlignment(Pos.CENTER);
            emptyBox.setPadding(new Insets(50));

            Label emptyLabel = new Label("Заказы не найдены");
            emptyLabel.setStyle("-fx-font-size: 18px; -fx-text-fill: #999;");

            Label hintLabel = new Label("Измените параметры фильтра или сделайте новый заказ");
            hintLabel.setStyle("-fx-font-size: 13px; -fx-text-fill: #bbb;");

            emptyBox.getChildren().addAll(emptyLabel, hintLabel);
            ordersContainer.getChildren().add(emptyBox);
            return;
        }

        for (Order order : orders) {
            VBox orderCard = createOrderCard(order);
            ordersContainer.getChildren().add(orderCard);
        }

        Label countLabel = new Label("Найдено заказов: " + orders.size());
        countLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #7f8c8d; -fx-padding: 5 0;");
        ordersContainer.getChildren().add(countLabel);
    }

    private VBox createOrderCard(Order order) {
        VBox card = new VBox(8);
        card.setPadding(new Insets(15));
        card.setStyle("-fx-border-color: #e0e0e0; -fx-border-radius: 10; -fx-background-color: white; -fx-background-radius: 10; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.05), 3, 0, 0, 1);");

        HBox headerBox = new HBox(15);
        headerBox.setAlignment(Pos.CENTER_LEFT);

        String orderId = order.getId();
        if (orderId != null && orderId.length() > 8) {
            orderId = orderId.substring(0, 8);
        }

        Label orderIdLabel = new Label("Заказ #" + orderId);
        orderIdLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");

        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("dd.MM.yyyy HH:mm");
        String dateStr = sdf.format(new java.util.Date(order.getOrderDate()));
        Label dateLabel = new Label(dateStr);
        dateLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #7f8c8d;");

        String status = order.getStatus();
        String statusText = "";
        String statusColor = "";
        switch (status) {
            case "НОВЫЙ": statusText = "Новый"; statusColor = "#f39c12"; break;
            case "В ОБРАБОТКЕ": statusText = "В обработке"; statusColor = "#3498db"; break;
            case "ДОСТАВЛЕН": statusText = "Доставлен"; statusColor = "#2ecc71"; break;
            case "ОТМЕНЕН": statusText = "Отменен"; statusColor = "#e74c3c"; break;
            default: statusText = status; statusColor = "#95a5a6";
        }

        Label statusLabel = new Label(statusText);
        statusLabel.setStyle("-fx-text-fill: " + statusColor + "; -fx-font-weight: bold; -fx-font-size: 12px; -fx-padding: 2 8; -fx-background-color: " + statusColor + "20; -fx-background-radius: 10;");

        Label totalPriceLabel = new Label(String.format("%.2f руб.", order.getTotalAmount()));
        totalPriceLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #2ecc71;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        ToggleButton expandBtn = new ToggleButton("▼ Показать товары");
        expandBtn.setStyle("-fx-background-color: #ecf0f1; -fx-text-fill: #2c3e50; -fx-font-size: 11px; -fx-padding: 4 12; -fx-background-radius: 15; -fx-cursor: hand;");

        headerBox.getChildren().addAll(orderIdLabel, dateLabel, statusLabel, spacer, totalPriceLabel, expandBtn);
        card.getChildren().add(headerBox);

        VBox detailsBox = new VBox(10);
        detailsBox.setVisible(false);
        detailsBox.setManaged(false);
        detailsBox.setPadding(new Insets(10, 0, 0, 0));

        if (order.getDeliveryAddress() != null && !order.getDeliveryAddress().isEmpty()) {
            HBox addressBox = new HBox(5);
            Label addressLabel = new Label("Адрес: " + order.getDeliveryAddress());
            addressLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #555;");
            addressBox.getChildren().addAll(addressLabel);
            detailsBox.getChildren().add(addressBox);
        }

        if (order.getPhone() != null && !order.getPhone().isEmpty()) {
            HBox phoneBox = new HBox(5);
            Label phoneLabel = new Label("Телефон: " + order.getPhone());
            phoneLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #555;");
            phoneBox.getChildren().addAll(phoneLabel);
            detailsBox.getChildren().add(phoneBox);
        }

        Separator separator = new Separator();
        separator.setStyle("-fx-background-color: #e0e0e0;");
        detailsBox.getChildren().add(separator);

        Label itemsLabel = new Label("Товары в заказе:");
        itemsLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 13px;");
        detailsBox.getChildren().add(itemsLabel);

        if (order.getItems() != null && !order.getItems().isEmpty()) {
            VBox itemsBox = new VBox(8);
            for (var item : order.getItems()) {
                HBox itemRow = new HBox(10);
                itemRow.setAlignment(Pos.CENTER_LEFT);
                itemRow.setStyle("-fx-padding: 8; -fx-background-color: #f8f9fa; -fx-background-radius: 8;");

                ImageView imageView = new ImageView();
                imageView.setFitWidth(50);
                imageView.setFitHeight(50);
                imageView.setPreserveRatio(true);

                if (item.getProduct() != null && item.getProduct().getImageData() != null && item.getProduct().getImageData().length > 0) {
                    try {
                        ByteArrayInputStream bis = new ByteArrayInputStream(item.getProduct().getImageData());
                        Image image = new Image(bis);
                        imageView.setImage(image);
                    } catch (Exception e) {
                        imageView.setStyle("-fx-background-color: #f0f0f0;");
                    }
                } else {
                    imageView.setStyle("-fx-background-color: #f0f0f0;");
                }

                VBox infoBox = new VBox(3);
                String productName = item.getProduct() != null ? item.getProduct().getName() : "Товар";
                Label nameLabel = new Label(productName);
                nameLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 13px;");

                double itemPrice = item.getProduct() != null ? item.getProduct().getPrice() : 0;
                Label priceLabel = new Label(String.format("%.2f руб. x %d = %.2f руб.",
                        itemPrice, item.getQuantity(), item.getTotalPrice()));
                priceLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #666;");

                infoBox.getChildren().addAll(nameLabel, priceLabel);

                itemRow.getChildren().addAll(imageView, infoBox);
                itemsBox.getChildren().add(itemRow);
            }
            detailsBox.getChildren().add(itemsBox);
        } else {
            Label noItemsLabel = new Label("Нет информации о товарах");
            noItemsLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #999; -fx-padding: 10;");
            detailsBox.getChildren().add(noItemsLabel);
        }

        card.getChildren().add(detailsBox);

        expandBtn.selectedProperty().addListener((obs, wasSelected, isSelected) -> {
            detailsBox.setVisible(isSelected);
            detailsBox.setManaged(isSelected);
            expandBtn.setText(isSelected ? "▲ Скрыть товары" : "▼ Показать товары");
        });

        return card;
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Ошибка");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    public VBox getView() {
        return view;
    }
}