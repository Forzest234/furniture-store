package com.example.furniturestore.controllers;

import com.example.furniturestore.models.Order;
import com.example.furniturestore.models.Product;
import com.example.furniturestore.services.ProductService;
import com.example.furniturestore.services.DatabaseService;
import javafx.geometry.Insets;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Collectors;

public class StatisticsController {
    private VBox view;
    private final ProductService productService;
    private final DatabaseService databaseService;

    public StatisticsController() {
        this.productService = new ProductService();
        this.databaseService = DatabaseService.getInstance();
        createView();
        loadStatistics();
    }

    private void createView() {
        view = new VBox(15);
        view.setPadding(new Insets(20));

        Label titleLabel = new Label("Статистика магазина");
        titleLabel.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");

        view.getChildren().add(titleLabel);
    }

    private void loadStatistics() {
        try {
            List<Product> products = productService.getAllProducts();
            List<Order> orders = databaseService.select("orders", Order.class);

            if (orders == null) {
                orders = new ArrayList<>();
            }
            if (products == null) {
                products = new ArrayList<>();
            }

            GridPane statsGrid = createStatsGrid(products, orders);
            view.getChildren().add(statsGrid);

            VBox chartsBox = new VBox(20);
            chartsBox.setPadding(new Insets(10, 0, 0, 0));

            PieChart categoryChart = createCategoryChart(products);
            BarChart<String, Number> revenueChart = createRevenueChart(orders);
            PieChart orderStatusChart = createOrderStatusChart(orders);

            chartsBox.getChildren().addAll(categoryChart, revenueChart, orderStatusChart);

            ScrollPane scrollPane = new ScrollPane(chartsBox);
            scrollPane.setFitToWidth(true);
            scrollPane.setPrefHeight(500);
            scrollPane.setStyle("-fx-background-color: transparent;");

            view.getChildren().add(scrollPane);

        } catch (SQLException e) {
            showError("Ошибка загрузки статистики: " + e.getMessage());
            e.printStackTrace();
        } catch (Exception e) {
            showError("Ошибка: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private GridPane createStatsGrid(List<Product> products, List<Order> orders) {
        GridPane statsGrid = new GridPane();
        statsGrid.setHgap(20);
        statsGrid.setVgap(20);
        statsGrid.setPadding(new Insets(20));
        statsGrid.setStyle("-fx-background-color: #f5f5f5; -fx-background-radius: 10;");

        int totalProducts = products.size();
        int totalOrders = orders.size();
        double totalRevenue = orders.stream().mapToDouble(Order::getTotalAmount).sum();
        double avgOrderValue = totalOrders > 0 ? totalRevenue / totalOrders : 0;

        long completedOrders = orders.stream().filter(o -> "ДОСТАВЛЕН".equals(o.getStatus())).count();
        long pendingOrders = orders.stream().filter(o -> "НОВЫЙ".equals(o.getStatus()) || "В ОБРАБОТКЕ".equals(o.getStatus())).count();

        statsGrid.add(createStatCard("Всего товаров", String.valueOf(totalProducts), "#3498db"), 0, 0);
        statsGrid.add(createStatCard("Всего заказов", String.valueOf(totalOrders), "#27ae60"), 1, 0);
        statsGrid.add(createStatCard("Выполнено заказов", String.valueOf(completedOrders), "#2ecc71"), 2, 0);
        statsGrid.add(createStatCard("Выручка", String.format("%.2f руб.", totalRevenue), "#e67e22"), 0, 1);
        statsGrid.add(createStatCard("Средний чек", String.format("%.2f руб.", avgOrderValue), "#9b59b6"), 1, 1);
        statsGrid.add(createStatCard("В обработке", String.valueOf(pendingOrders), "#f39c12"), 2, 1);

        return statsGrid;
    }

    private VBox createStatCard(String title, String value, String color) {
        VBox card = new VBox(5);
        card.setPadding(new Insets(15));
        card.setStyle("-fx-border-color: #ddd; -fx-border-radius: 10; -fx-background-color: white; -fx-background-radius: 10;");
        card.setPrefWidth(180);

        Label titleLabel = new Label(title);
        titleLabel.setStyle("-fx-font-size: 13px; -fx-text-fill: #7f8c8d;");

        Label valueLabel = new Label(value);
        valueLabel.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: " + color + ";");

        card.getChildren().addAll(titleLabel, valueLabel);
        return card;
    }

    private PieChart createCategoryChart(List<Product> products) {
        PieChart chart = new PieChart();
        chart.setTitle("Распределение товаров по категориям");
        chart.setLabelsVisible(true);
        chart.setClockwise(true);
        chart.setLabelLineLength(10);
        chart.setStartAngle(90);
        chart.setPrefHeight(350);

        if (products.isEmpty()) {
            chart.getData().add(new PieChart.Data("Нет данных", 1));
            return chart;
        }

        Map<String, Long> categoryCount = products.stream()
                .filter(p -> p.getCategoryName() != null && !p.getCategoryName().isEmpty())
                .collect(Collectors.groupingBy(Product::getCategoryName, Collectors.counting()));

        if (categoryCount.isEmpty()) {
            chart.getData().add(new PieChart.Data("Нет категорий", 1));
        } else {
            categoryCount.forEach((category, count) -> {
                PieChart.Data slice = new PieChart.Data(category + " (" + count + ")", count);
                chart.getData().add(slice);
            });
        }

        return chart;
    }

    private BarChart<String, Number> createRevenueChart(List<Order> orders) {
        CategoryAxis xAxis = new CategoryAxis();
        NumberAxis yAxis = new NumberAxis();
        BarChart<String, Number> chart = new BarChart<>(xAxis, yAxis);
        chart.setTitle("Выручка по месяцам");
        chart.setPrefHeight(400);
        chart.setPrefWidth(600);

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Выручка (руб.)");

        Map<String, Double> monthlyRevenue = new TreeMap<>();

        SimpleDateFormat sdf = new SimpleDateFormat("MMM yyyy", new Locale("ru"));

        for (Order order : orders) {
            try {
                Date date = new Date(order.getOrderDate());
                String month = sdf.format(date);
                monthlyRevenue.merge(month, order.getTotalAmount(), Double::sum);
            } catch (Exception e) {
            }
        }

        if (monthlyRevenue.isEmpty()) {
            series.getData().add(new XYChart.Data<>("Нет данных", 0));
        } else {
            monthlyRevenue.forEach((month, revenue) ->
                    series.getData().add(new XYChart.Data<>(month, revenue))
            );
        }

        chart.getData().add(series);
        return chart;
    }

    private PieChart createOrderStatusChart(List<Order> orders) {
        PieChart chart = new PieChart();
        chart.setTitle("Статусы заказов");
        chart.setLabelsVisible(true);
        chart.setPrefHeight(350);

        if (orders.isEmpty()) {
            chart.getData().add(new PieChart.Data("Нет заказов", 1));
            return chart;
        }

        Map<String, Long> statusCount = orders.stream()
                .filter(o -> o.getStatus() != null)
                .collect(Collectors.groupingBy(Order::getStatus, Collectors.counting()));

        if (statusCount.isEmpty()) {
            chart.getData().add(new PieChart.Data("Нет данных", 1));
        } else {
            Map<String, String> statusNames = new HashMap<>();
            statusNames.put("НОВЫЙ", "Новые");
            statusNames.put("В ОБРАБОТКЕ", "В обработке");
            statusNames.put("ДОСТАВЛЕН", "Доставлены");
            statusNames.put("ОТМЕНЕН", "Отменены");

            statusCount.forEach((status, count) -> {
                String displayName = statusNames.getOrDefault(status, status);
                PieChart.Data slice = new PieChart.Data(displayName + " (" + count + ")", count);
                chart.getData().add(slice);
            });
        }

        return chart;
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

    public VBox getView() {
        return view;
    }
}