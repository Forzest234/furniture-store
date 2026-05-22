package com.example.furniturestore.controllers;

import com.example.furniturestore.FurnitureStoreApp;
import com.example.furniturestore.LoginDialog;
import com.example.furniturestore.RegisterDialog;
import com.example.furniturestore.models.Category;
import com.example.furniturestore.models.Product;
import com.example.furniturestore.services.ProductService;
import com.example.furniturestore.services.ReviewService;
import com.example.furniturestore.services.WishlistService;
import com.example.furniturestore.utils.CartManager;
import com.example.furniturestore.utils.SessionManager;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.text.Text;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class CatalogController {
    private VBox view;
    private final ProductService productService;
    private WishlistService wishlistService;
    private final ReviewService reviewService;
    private List<Product> products;
    private ComboBox<String> categoryFilter;
    private ComboBox<String> sortComboBox;
    private TextField searchField;
    private final CartManager cartManager;
    private String currentUserId;
    private Dialog<Void> wishlistDialog;
    private VBox contentContainer;
    private HBox mainBar;
    private HBox filterBar;
    private HBox titleBar;
    private final List<Product> compareProducts;
    private Button compareBtn;
    private Label compareCountLabel;
    private HBox compareBar;
    private HBox comparePreviewContainer;
    private TextField minPriceField;
    private TextField maxPriceField;

    public CatalogController() {
        this.productService = new ProductService();
        this.reviewService = new ReviewService();
        this.cartManager = CartManager.getInstance();
        this.compareProducts = new ArrayList<>();

        if (SessionManager.getInstance().isLoggedIn()) {
            this.currentUserId = SessionManager.getInstance().getCurrentUser().getId();
            this.wishlistService = new WishlistService();
        }

        createView();
        loadProducts();
    }

    private void createView() {
        view = new VBox(0);
        view.setFillWidth(true);
        view.setStyle("-fx-background-color: #f5f5f5;");

        titleBar = createTitleBar();

        mainBar = new HBox(15);
        mainBar.setPadding(new Insets(12, 20, 12, 20));
        mainBar.setAlignment(Pos.CENTER_LEFT);
        mainBar.setStyle("-fx-background-color: #2c3e50;");

        updateMainBar();

        filterBar = new HBox(10);
        filterBar.setPadding(new Insets(15, 20, 15, 20));
        filterBar.setAlignment(Pos.CENTER);
        filterBar.setStyle("-fx-background-color: #ecf0f1;");

        searchField = new TextField();
        searchField.setPromptText("Поиск товаров...");
        searchField.setPrefWidth(250);
        searchField.setStyle("-fx-padding: 8; -fx-font-size: 14px; -fx-background-radius: 5;");

        Button searchBtn = createStyledButton("Найти", "#2196F3");
        searchBtn.setOnAction(e -> filterAndSort());

        categoryFilter = new ComboBox<>();
        categoryFilter.setPromptText("Все категории");
        categoryFilter.setPrefWidth(180);
        categoryFilter.setStyle("-fx-padding: 5; -fx-background-radius: 5;");
        categoryFilter.getItems().add("Все");
        categoryFilter.setOnAction(e -> filterAndSort());

        sortComboBox = new ComboBox<>();
        sortComboBox.setPromptText("Сортировка");
        sortComboBox.setPrefWidth(160);
        sortComboBox.setStyle("-fx-padding: 5; -fx-background-radius: 5;");
        sortComboBox.getItems().addAll("По умолчанию", "Цена: по возрастанию", "Цена: по убыванию", "По рейтингу");
        sortComboBox.setValue("По умолчанию");
        sortComboBox.setOnAction(e -> filterAndSort());

        Label priceLabel = new Label("Цена:");
        priceLabel.setStyle("-fx-font-weight: bold;");
        minPriceField = new TextField();
        minPriceField.setPromptText("от");
        minPriceField.setPrefWidth(70);
        minPriceField.setStyle("-fx-padding: 5;");
        minPriceField.textProperty().addListener((obs, old, val) -> filterAndSort());
        maxPriceField = new TextField();
        maxPriceField.setPromptText("до");
        maxPriceField.setPrefWidth(70);
        maxPriceField.setStyle("-fx-padding: 5;");
        maxPriceField.textProperty().addListener((obs, old, val) -> filterAndSort());

        Button clearFiltersBtn = createStyledButton("Сбросить", "#e74c3c");
        clearFiltersBtn.setOnAction(e -> clearFilters());

        filterBar.getChildren().addAll(searchField, searchBtn, categoryFilter, sortComboBox, priceLabel, minPriceField, maxPriceField, clearFiltersBtn);

        contentContainer = new VBox();
        contentContainer.setStyle("-fx-background-color: #f5f5f5;");
        VBox.setVgrow(contentContainer, Priority.ALWAYS);

        compareBar = createCompareBar();

        view.getChildren().addAll(titleBar, mainBar, filterBar, contentContainer, compareBar);
    }

    private void clearFilters() {
        categoryFilter.setValue("Все");
        sortComboBox.setValue("По умолчанию");
        searchField.clear();
        minPriceField.clear();
        maxPriceField.clear();
        filterAndSort();
    }

    private HBox createCompareBar() {
        HBox bar = new HBox(15);
        bar.setPadding(new Insets(10, 20, 10, 20));
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setStyle("-fx-background-color: #2c3e50; -fx-border-color: #34495e; -fx-border-width: 1 0 0 0;");
        bar.setVisible(false);
        bar.setManaged(false);

        Label compareLabel = new Label("Сравнение товаров");
        compareLabel.setStyle("-fx-text-fill: #ecf0f1; -fx-font-weight: bold; -fx-font-size: 14px;");

        compareCountLabel = new Label("0");
        compareCountLabel.setStyle("-fx-text-fill: #2ecc71; -fx-font-weight: bold; -fx-font-size: 14px; -fx-background-color: #34495e; -fx-padding: 2 8; -fx-background-radius: 10;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        comparePreviewContainer = new HBox(8);
        comparePreviewContainer.setAlignment(Pos.CENTER_RIGHT);
        comparePreviewContainer.setStyle("-fx-padding: 0;");

        compareBtn = new Button("Сравнить (" + compareProducts.size() + ")");
        compareBtn.setStyle("-fx-background-color: #2ecc71; -fx-text-fill: white; -fx-padding: 6 16; -fx-background-radius: 5; -fx-cursor: hand; -fx-font-weight: bold;");
        compareBtn.setOnAction(e -> showCompareDialog());
        // fix: кнопка активна только при >=2 товарах
        compareBtn.setDisable(compareProducts.size() < 2);

        Button clearCompareBtn = new Button("Очистить");
        clearCompareBtn.setStyle("-fx-background-color: #e74c3c; -fx-text-fill: white; -fx-padding: 6 16; -fx-background-radius: 5; -fx-cursor: hand;");
        clearCompareBtn.setOnAction(e -> clearCompare());

        bar.getChildren().addAll(compareLabel, compareCountLabel, spacer, comparePreviewContainer, compareBtn, clearCompareBtn);
        return bar;
    }

    private void updateCompareBar() {
        compareCountLabel.setText(String.valueOf(compareProducts.size()));
        compareBtn.setText("Сравнить (" + compareProducts.size() + ")");
        // fix: кнопка активна только при >=2 товарах

        compareBtn.setDisable(compareProducts.size() < 2);

        comparePreviewContainer.getChildren().clear();

        for (Product p : compareProducts) {
            VBox previewItem = new VBox(2);
            previewItem.setAlignment(Pos.CENTER);
            previewItem.setStyle("-fx-background-color: #34495e; -fx-padding: 5 8; -fx-border-radius: 5; -fx-background-radius: 5;");

            String shortName = p.getName().length() > 15 ? p.getName().substring(0, 12) + "..." : p.getName();
            Label nameLabel = new Label(shortName);
            nameLabel.setStyle("-fx-text-fill: white; -fx-font-size: 10px;");

            Button removeBtn = new Button("X");
            removeBtn.setStyle("-fx-background-color: transparent; -fx-text-fill: #e74c3c; -fx-font-size: 10px; -fx-cursor: hand; -fx-padding: 0;");
            removeBtn.setOnAction(e -> removeFromCompare(p));

            previewItem.getChildren().addAll(nameLabel, removeBtn);
            comparePreviewContainer.getChildren().add(previewItem);
        }

        boolean hasItems = !compareProducts.isEmpty();
        compareBar.setVisible(hasItems);
        compareBar.setManaged(hasItems);
    }

    private void addToCompare(Product product) {
        // fix: предотвращение дублирования (добавлена проверка contains)
        if (compareProducts.contains(product)) {

            showMessage("Товар уже добавлен в сравнение");
            return;
        }
        if (compareProducts.size() >= 4) {
            showError("Можно сравнить не более 4 товаров");
            return;
        }
        compareProducts.add(product);
        updateCompareBar();
        refreshCatalog();
        showMessage("Товар \"" + product.getName() + "\" добавлен в сравнение");
    }

    private void removeFromCompare(Product product) {
        compareProducts.remove(product);
        updateCompareBar();
        refreshCatalog();
        showMessage("Товар удален из сравнения");
    }

    private void clearCompare() {
        compareProducts.clear();
        updateCompareBar();
        refreshCatalog();
        showMessage("Список сравнения очищен");
    }

    private void showCompareDialog() {
        if (compareProducts.size() < 2) {
            showError("Добавьте минимум 2 товара для сравнения");
            return;
        }

        Stage compareStage = new Stage();
        compareStage.initModality(javafx.stage.Modality.WINDOW_MODAL);
        compareStage.initOwner(view.getScene().getWindow());
        compareStage.setTitle("Сравнение товаров");
        compareStage.setResizable(true);

        BorderPane mainPane = new BorderPane();
        mainPane.setStyle("-fx-background-color: white;");

        VBox headerBox = new VBox(5);
        headerBox.setPadding(new Insets(15, 20, 10, 20));
        headerBox.setStyle("-fx-background-color: #2c3e50;");

        Label titleLabel = new Label("Сравнение характеристик товаров");
        titleLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: white;");

        headerBox.getChildren().add(titleLabel);
        mainPane.setTop(headerBox);

        VBox mainTable = new VBox(0);
        mainTable.setStyle("-fx-background-color: white;");

        ScrollPane scrollPane = new ScrollPane(mainTable);
        scrollPane.setFitToWidth(true);
        scrollPane.setFitToHeight(true);
        scrollPane.setStyle("-fx-background-color: white; -fx-background: white;");
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);

        mainPane.setCenter(scrollPane);

        HBox buttonBox = new HBox(15);
        buttonBox.setAlignment(Pos.CENTER);
        buttonBox.setPadding(new Insets(15, 20, 20, 20));
        buttonBox.setStyle("-fx-background-color: #f8f9fa;");

        Button closeBtn = new Button("Закрыть");
        closeBtn.setStyle("-fx-background-color: #95a5a6; -fx-text-fill: white; -fx-padding: 8 25; -fx-background-radius: 5; -fx-cursor: hand; -fx-font-size: 13px;");
        closeBtn.setOnAction(e -> compareStage.close());

        Button clearAllBtn = new Button("Очистить все");
        clearAllBtn.setStyle("-fx-background-color: #e74c3c; -fx-text-fill: white; -fx-padding: 8 25; -fx-background-radius: 5; -fx-cursor: hand; -fx-font-size: 13px;");
        clearAllBtn.setOnAction(e -> {
            clearCompare();
            compareStage.close();
        });

        buttonBox.getChildren().addAll(clearAllBtn, closeBtn);
        mainPane.setBottom(buttonBox);

        Runnable updateTable = this.createUpdateTableRunnable(mainTable, compareStage);
        updateTable.run();

        Scene scene = new Scene(mainPane, 950, 550);
        compareStage.setScene(scene);
        compareStage.showAndWait();
    }

    private Runnable createUpdateTableRunnable(VBox mainTable, Stage compareStage) {
        return () -> {
            mainTable.getChildren().clear();

            if (compareProducts.size() < 2) {
                compareStage.close();
                return;
            }

            int colCount = compareProducts.size();

            HBox headerRow = new HBox();
            headerRow.setAlignment(Pos.TOP_CENTER);
            headerRow.setStyle("-fx-border-color: #e0e0e0; -fx-border-width: 0 0 1 0;");

            for (int i = 0; i < colCount; i++) {
                Product p = compareProducts.get(i);

                VBox productHeader = new VBox(8);
                productHeader.setAlignment(Pos.TOP_CENTER);
                productHeader.setPadding(new Insets(15, 10, 15, 10));
                productHeader.setPrefWidth(220);
                productHeader.setMinWidth(200);

                ImageView imageView = new ImageView();
                imageView.setFitWidth(100);
                imageView.setFitHeight(80);
                imageView.setPreserveRatio(true);
                Image img = getImageFromProduct(p);
                if (img != null) {
                    imageView.setImage(img);
                } else {
                    imageView.setStyle("-fx-background-color: #f5f5f5;");
                }

                Label nameLabel = new Label(p.getName());
                nameLabel.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-wrap-text: true;");
                nameLabel.setMaxWidth(180);
                nameLabel.setAlignment(Pos.CENTER);

                Button removeBtn = new Button("Удалить");
                removeBtn.setStyle("-fx-background-color: #e74c3c; -fx-text-fill: white; -fx-font-size: 10px; -fx-padding: 3 10; -fx-background-radius: 3; -fx-cursor: hand;");
                final Product currentProduct = p;
                removeBtn.setOnAction(e -> {
                    removeFromCompare(currentProduct);
                    createUpdateTableRunnable(mainTable, compareStage).run();
                    refreshCatalog();
                });

                productHeader.getChildren().addAll(imageView, nameLabel, removeBtn);
                headerRow.getChildren().add(productHeader);
            }
            mainTable.getChildren().add(headerRow);

            String[][] characteristics = {
                    {"Цена", "price"},
                    {"Рейтинг", "rating"},
                    {"Категория", "category"},
                    {"В наличии", "stock"},
                    {"Описание", "description"}
            };

            for (String[] charInfo : characteristics) {
                HBox row = new HBox();
                row.setAlignment(Pos.TOP_CENTER);
                row.setStyle("-fx-border-color: #e0e0e0; -fx-border-width: 0 0 1 0;");

                Label charLabel = new Label(charInfo[0]);
                charLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 13px; -fx-text-fill: #2c3e50; -fx-padding: 12 10; -fx-background-color: #f8f9fa;");
                charLabel.setPrefWidth(150);
                charLabel.setMinWidth(150);
                charLabel.setMaxWidth(150);
                charLabel.setAlignment(Pos.CENTER_LEFT);
                row.getChildren().add(charLabel);

                for (int i = 0; i < colCount; i++) {
                    Product p = compareProducts.get(i);
                    String value;

                    switch (charInfo[1]) {
                        case "price":
                            value = String.format("%.2f руб.", p.getPrice());
                            break;
                        case "rating":
                            double avg = p.getAverageRating();
                            StringBuilder stars = new StringBuilder();
                            for (int s = 1; s <= 5; s++) {
                                stars.append((s <= Math.round(avg)) ? "★" : "☆");
                            }
                            value = stars + " " + String.format("%.1f (%d отз.)", avg, p.getReviewsCount());
                            break;
                        case "category":
                            value = p.getCategoryName() != null ? p.getCategoryName() : "Без категории";
                            break;
                        case "stock":
                            value = p.getStock() > 0 ? "В наличии: " + p.getStock() + " шт." : "Нет в наличии";
                            break;
                        case "description":
                            value = p.getDescription() != null && p.getDescription().length() > 80
                                    ? p.getDescription().substring(0, 80) + "..."
                                    : (p.getDescription() != null ? p.getDescription() : "Нет описания");
                            break;
                        default:
                            value = "";
                            break;
                    }

                    Label valueLabel = new Label(value);
                    valueLabel.setWrapText(true);
                    valueLabel.setPrefWidth(220);
                    valueLabel.setMinWidth(200);
                    valueLabel.setPadding(new Insets(8, 5, 8, 5));

                    if (charInfo[1].equals("price")) {
                        valueLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #2ecc71;");
                    } else if (charInfo[1].equals("rating")) {
                        valueLabel.setStyle("-fx-font-size: 12px;");
                    } else if (charInfo[1].equals("stock") && p.getStock() <= 0) {
                        valueLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #e74c3c;");
                    } else {
                        valueLabel.setStyle("-fx-font-size: 12px;");
                    }

                    row.getChildren().add(valueLabel);
                }
                mainTable.getChildren().add(row);
            }
        };
    }

    private void updateMainBar() {
        mainBar.getChildren().clear();

        Label welcomeLabel = new Label();
        if (SessionManager.getInstance().isLoggedIn()) {
            welcomeLabel.setText("Добро пожаловать, " + SessionManager.getInstance().getCurrentUser().getUsername() + "!");
            welcomeLabel.setStyle("-fx-text-fill: white; -fx-font-size: 14px; -fx-font-weight: bold;");
        } else {
            welcomeLabel.setText("Добро пожаловать!");
            welcomeLabel.setStyle("-fx-text-fill: white; -fx-font-size: 14px;");
        }

        Region leftSpacer = new Region();
        HBox.setHgrow(leftSpacer, Priority.ALWAYS);

        HBox menuBox = new HBox(15);
        menuBox.setAlignment(Pos.CENTER);

        Button catalogBtn = createStyledButton("Каталог", "#3498db");
        catalogBtn.setOnAction(e -> refreshCatalog());
        menuBox.getChildren().add(catalogBtn);

        if (SessionManager.getInstance().isLoggedIn()) {
            Button profileBtn = createStyledButton("Мой профиль", "#9b59b6");
            profileBtn.setOnAction(e -> showProfile());
            menuBox.getChildren().add(profileBtn);

            Button wishlistBtn = createStyledButton("Избранное", "#e91e63");
            wishlistBtn.setOnAction(e -> showWishlistDialog());
            menuBox.getChildren().add(wishlistBtn);

            Button cartBtn = createStyledButton("Корзина (" + cartManager.getItemCount() + ")", "#f39c12");
            cartBtn.setOnAction(e -> showCart());
            menuBox.getChildren().add(cartBtn);

            Button ordersBtn = createStyledButton("Мои заказы", "#27ae60");
            ordersBtn.setOnAction(e -> showOrders());
            menuBox.getChildren().add(ordersBtn);
        }

        if (SessionManager.getInstance().isLoggedIn() && SessionManager.getInstance().isAdmin()) {
            Button adminBtn = createStyledButton("Администратор", "#e74c3c");
            adminBtn.setOnAction(e -> showAdminPanel());
            menuBox.getChildren().add(adminBtn);
        }

        Region rightSpacer = new Region();
        HBox.setHgrow(rightSpacer, Priority.ALWAYS);

        HBox authBox = new HBox(10);
        authBox.setAlignment(Pos.CENTER_RIGHT);

        if (!SessionManager.getInstance().isLoggedIn()) {
            Button loginBtn = createStyledButton("Войти", "#4CAF50");
            Button registerBtn = createStyledButton("Регистрация", "#2196F3");

            loginBtn.setOnAction(e -> {
                LoginDialog loginDialog = new LoginDialog(this::refreshAfterLogin);
                loginDialog.show();
            });

            registerBtn.setOnAction(e -> {
                RegisterDialog registerDialog = new RegisterDialog(this::refreshAfterLogin);
                registerDialog.show();
            });

            authBox.getChildren().addAll(loginBtn, registerBtn);
        } else {
            Button logoutBtn = createStyledButton("Выйти", "#e74c3c");
            logoutBtn.setOnAction(e -> logout());
            authBox.getChildren().add(logoutBtn);
        }

        mainBar.getChildren().addAll(welcomeLabel, leftSpacer, menuBox, rightSpacer, authBox);
    }

    private void updateCartButtonInMenu() {
        if (mainBar == null) return;

        for (javafx.scene.Node node : mainBar.getChildren()) {
            if (node instanceof HBox menuBox) {
                for (javafx.scene.Node child : menuBox.getChildren()) {
                    if (child instanceof Button button && button.getText().startsWith("Корзина")) {
                        button.setText("Корзина (" + cartManager.getItemCount() + ")");
                        return;
                    }
                }
            }
        }
    }

    private void showProfile() {
        if (contentContainer == null) return;
        contentContainer.getChildren().clear();
        ProfileController profileController = new ProfileController();
        contentContainer.getChildren().add(profileController.getView());
    }

    private void showCart() {
        if (contentContainer == null) return;
        contentContainer.getChildren().clear();
        CartController cartController = new CartController();
        contentContainer.getChildren().add(cartController.getView());
    }

    private void showOrders() {
        if (contentContainer == null) return;
        contentContainer.getChildren().clear();
        OrdersController ordersController = new OrdersController();
        contentContainer.getChildren().add(ordersController.getView());
    }

    private void showAdminPanel() {
        if (contentContainer == null) return;
        contentContainer.getChildren().clear();
        AdminController adminController = new AdminController();
        contentContainer.getChildren().add(adminController.getView());
    }

    public void refreshCatalog() {
        if (contentContainer == null) return;
        contentContainer.getChildren().clear();
        loadProducts();
    }

    public void refreshAfterLogin() {
        this.currentUserId = SessionManager.getInstance().getCurrentUser().getId();
        this.wishlistService = new WishlistService();

        if (mainBar != null) {
            updateMainBar();
        }

        if (contentContainer != null) {
            contentContainer.getChildren().clear();
            loadProducts();
        }
    }

    private void logout() {
        SessionManager.getInstance().clearSession();
        this.currentUserId = null;
        this.wishlistService = null;

        if (mainBar != null) {
            updateMainBar();
        }

        if (contentContainer != null) {
            contentContainer.getChildren().clear();
            loadProducts();
        }

        showMessage("Вы вышли из системы");
    }

    private HBox createTitleBar() {
        HBox bar = new HBox();
        bar.setStyle("-fx-background-color: #1a252f; -fx-padding: 8 15;");
        bar.setAlignment(Pos.CENTER_RIGHT);

        Label titleLabel = new Label("МЕБЕЛЬНЫЙ МАГАЗИН");
        titleLabel.setStyle("-fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 16px;");
        HBox.setHgrow(titleLabel, Priority.ALWAYS);

        Button minimizeBtn = new Button("-");
        minimizeBtn.setStyle("-fx-background-color: transparent; -fx-text-fill: white; -fx-font-size: 18px; -fx-cursor: hand; -fx-padding: 2 12;");
        minimizeBtn.setOnAction(e -> FurnitureStoreApp.minimizeWindow());

        Button closeBtn = new Button("X");
        closeBtn.setStyle("-fx-background-color: transparent; -fx-text-fill: white; -fx-font-size: 18px; -fx-cursor: hand; -fx-padding: 2 12;");
        closeBtn.setOnAction(e -> FurnitureStoreApp.closeApplication());

        bar.getChildren().addAll(titleLabel, minimizeBtn, closeBtn);
        return bar;
    }

    private Button createStyledButton(String text, String color) {
        Button btn = new Button(text);
        btn.setStyle(String.format("-fx-background-color: %s; -fx-text-fill: white; -fx-padding: 6 14; -fx-cursor: hand; -fx-font-size: 13px; -fx-background-radius: 5;", color));
        return btn;
    }

    private Image getImageFromProduct(Product product) {
        if (product.getImageData() != null && product.getImageData().length > 0) {
            try {
                ByteArrayInputStream bis = new ByteArrayInputStream(product.getImageData());
                return new Image(bis);
            } catch (Exception e) {
                return null;
            }
        }
        return null;
    }

    private void filterAndSort() {
        List<Product> filtered = new ArrayList<>(products);

        String selectedCategory = categoryFilter.getValue();
        if (selectedCategory != null && !selectedCategory.equals("Все")) {
            filtered.removeIf(p -> !selectedCategory.equals(p.getCategoryName()));
        }

        String searchText = searchField.getText().trim();
        if (!searchText.isEmpty()) {
            filtered.removeIf(p -> !p.getName().toLowerCase().contains(searchText.toLowerCase()));
        }

        String minPriceText = minPriceField.getText().trim();
        if (!minPriceText.isEmpty()) {
            try {
                double minPrice = Double.parseDouble(minPriceText);
                filtered.removeIf(p -> p.getPrice() < minPrice);
            } catch (NumberFormatException e) {
                // fix: обработка нечислового ввода цены
            }
        }

        String maxPriceText = maxPriceField.getText().trim();
        if (!maxPriceText.isEmpty()) {
            try {
                double maxPrice = Double.parseDouble(maxPriceText);
                filtered.removeIf(p -> p.getPrice() > maxPrice);
            } catch (NumberFormatException e) {
            }
        }

        String sortOption = sortComboBox.getValue();
        if (sortOption != null) {
            switch (sortOption) {
                case "Цена: по возрастанию":
                    filtered.sort(Comparator.comparingDouble(Product::getPrice));
                    break;
                case "Цена: по убыванию":
                    filtered.sort((a, b) -> Double.compare(b.getPrice(), a.getPrice()));
                    break;
                case "По рейтингу":
                    filtered.sort((a, b) -> Double.compare(b.getAverageRating(), a.getAverageRating()));
                    break;
                default:
                    break;
            }
        }

        displayProducts(filtered);
    }

    private void loadProducts() {
        try {
            products = productService.getAllProducts();
            loadCategories();
            filterAndSort();
        } catch (SQLException e) {
            showError("Ошибка загрузки товаров: " + e.getMessage());
        }
    }

    private void loadCategories() {
        try {
            List<Category> categories = productService.getAllCategories();
            categoryFilter.getItems().clear();
            categoryFilter.getItems().add("Все");

            if (categories != null && !categories.isEmpty()) {
                for (Category cat : categories) {
                    if (cat.getName() != null && !cat.getName().isEmpty()) {
                        if (!categoryFilter.getItems().contains(cat.getName())) {
                            categoryFilter.getItems().add(cat.getName());
                        }
                    }
                }
            } else {
                String[] defaultCategories = {"Кухонные гарнитуры", "Спальные гарнитуры", "Гостиные", "Офисная мебель"};
                for (String cat : defaultCategories) {
                    if (!categoryFilter.getItems().contains(cat)) {
                        categoryFilter.getItems().add(cat);
                    }
                }
            }

        } catch (SQLException e) {
            String[] defaultCategories = {"Кухонные гарнитуры", "Спальные гарнитуры", "Гостиные", "Офисная мебель"};
            for (String cat : defaultCategories) {
                if (!categoryFilter.getItems().contains(cat)) {
                    categoryFilter.getItems().add(cat);
                }
            }
        }
    }

    private VBox createProductCard(Product product) {
        VBox card = new VBox(8);
        card.setPadding(new Insets(12));
        card.setStyle("-fx-border-color: #e0e0e0; -fx-border-radius: 10; -fx-background-color: white; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.1), 5, 0, 0, 2);");
        card.setPrefWidth(280);
        card.setMaxWidth(280);
        card.setAlignment(Pos.TOP_CENTER);

        HBox headerBox = new HBox();
        headerBox.setAlignment(Pos.CENTER_RIGHT);
        headerBox.setSpacing(8);

        boolean isInCompare = compareProducts.contains(product);
        Button compareButton = new Button(isInCompare ? "В сравнении" : "Сравнить");
        compareButton.setStyle(isInCompare
                ? "-fx-background-color: #2ecc71; -fx-text-fill: white; -fx-font-size: 10px; -fx-padding: 3 10; -fx-background-radius: 12; -fx-cursor: hand;"
                : "-fx-background-color: #34495e; -fx-text-fill: white; -fx-font-size: 10px; -fx-padding: 3 10; -fx-background-radius: 12; -fx-cursor: hand;");
        compareButton.setOnAction(e -> {
            if (compareProducts.contains(product)) {
                removeFromCompare(product);
                compareButton.setText("Сравнить");
                compareButton.setStyle("-fx-background-color: #34495e; -fx-text-fill: white; -fx-font-size: 10px; -fx-padding: 3 10; -fx-background-radius: 12; -fx-cursor: hand;");
            } else {
                addToCompare(product);
                compareButton.setText("В сравнении");
                compareButton.setStyle("-fx-background-color: #2ecc71; -fx-text-fill: white; -fx-font-size: 10px; -fx-padding: 3 10; -fx-background-radius: 12; -fx-cursor: hand;");
            }
            refreshCatalog();
        });
        headerBox.getChildren().add(compareButton);

        if (SessionManager.getInstance().isLoggedIn() && wishlistService != null) {
            Button wishlistBtn = new Button(isInWishlist(product.getId()) ? "♥" : "♡");
            wishlistBtn.setStyle("-fx-background-color: transparent; -fx-font-size: 20px; -fx-cursor: hand; -fx-text-fill: #e91e63;");
            wishlistBtn.setOnAction(e -> toggleWishlist(product.getId(), wishlistBtn));
            headerBox.getChildren().add(wishlistBtn);
        }

        ImageView imageView = new ImageView();
        imageView.setFitWidth(260);
        imageView.setFitHeight(180);
        imageView.setPreserveRatio(true);
        imageView.setStyle("-fx-border-color: #e0e0e0; -fx-border-radius: 8; -fx-border-width: 1;");

        Image image = getImageFromProduct(product);
        if (image != null) {
            imageView.setImage(image);
        } else {
            imageView.setStyle("-fx-background-color: #f5f5f5; -fx-border-color: #e0e0e0; -fx-border-radius: 8;");
        }

        VBox imageContainer = new VBox(imageView);
        imageContainer.setAlignment(Pos.CENTER);
        imageContainer.setPrefHeight(180);
        imageContainer.setStyle("-fx-background-color: #fafafa; -fx-border-radius: 8;");

        Label nameLabel = new Label(product.getName());
        nameLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #333;");
        nameLabel.setWrapText(true);
        nameLabel.setMaxWidth(260);
        nameLabel.setAlignment(Pos.CENTER);

        HBox ratingBox = createRatingStars(product.getAverageRating(), product.getReviewsCount());
        ratingBox.setAlignment(Pos.CENTER);

        Label priceLabel = new Label(String.format("%.2f руб.", product.getPrice()));
        priceLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #2ecc71;");
        priceLabel.setAlignment(Pos.CENTER);

        Label stockLabel = new Label("В наличии: " + product.getStock());
        stockLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #666;");
        stockLabel.setAlignment(Pos.CENTER);

        HBox quantityBox = new HBox(8);
        quantityBox.setAlignment(Pos.CENTER);
        Label quantityLabel = new Label("Кол-во:");
        Spinner<Integer> quantitySpinner = new Spinner<>(1, Math.max(1, product.getStock()), 1);
        quantitySpinner.setPrefWidth(70);
        quantitySpinner.setStyle("-fx-font-size: 12px;");
        quantityBox.getChildren().addAll(quantityLabel, quantitySpinner);

        Button addToCartBtn = new Button("В корзину");
        addToCartBtn.setStyle("-fx-background-color: #4CAF50; -fx-text-fill: white; -fx-cursor: hand; -fx-font-size: 13px; -fx-padding: 8 16; -fx-background-radius: 5;");
        addToCartBtn.setOnAction(e -> addToCart(product, quantitySpinner.getValue()));

        Button detailsBtn = new Button("Подробнее");
        detailsBtn.setStyle("-fx-background-color: #2196F3; -fx-text-fill: white; -fx-cursor: hand; -fx-font-size: 13px; -fx-padding: 8 16; -fx-background-radius: 5;");
        detailsBtn.setOnAction(e -> showProductDetails(product));

        if (product.getStock() <= 0) {
            addToCartBtn.setDisable(true);
            addToCartBtn.setText("Нет в наличии");
            addToCartBtn.setStyle("-fx-background-color: #ccc;");
        }

        HBox buttonBox = new HBox(10, addToCartBtn, detailsBtn);
        buttonBox.setAlignment(Pos.CENTER);

        card.getChildren().addAll(headerBox, imageContainer, nameLabel, ratingBox, priceLabel, stockLabel, quantityBox, buttonBox);

        if (SessionManager.getInstance().isLoggedIn() && SessionManager.getInstance().isAdmin()) {
            HBox adminButtons = new HBox(8, createEditButton(product), createDeleteButton(product));
            adminButtons.setAlignment(Pos.CENTER);
            adminButtons.setPadding(new Insets(5, 0, 0, 0));
            card.getChildren().add(adminButtons);
        }

        return card;
    }

    private HBox createRatingStars(double averageRating, int reviewsCount) {
        HBox ratingBox = new HBox(3);
        ratingBox.setAlignment(Pos.CENTER_LEFT);

        int rating = (int) Math.round(averageRating);

        for (int i = 1; i <= 5; i++) {
            Label star = new Label();
            star.setStyle("-fx-font-size: 14px; -fx-text-fill: #FFD700;");
            if (i <= rating) {
                star.setText("★");
            } else {
                star.setText("☆");
            }
            ratingBox.getChildren().add(star);
        }

        Label countLabel = new Label("(" + reviewsCount + ")");
        countLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #666;");
        ratingBox.getChildren().add(countLabel);

        return ratingBox;
    }

    private boolean isInWishlist(String productId) {
        if (wishlistService == null || currentUserId == null) return false;
        try {
            return wishlistService.isInWishlist(currentUserId, productId);
        } catch (SQLException e) {
            return false;
        }
    }

    private Button createEditButton(Product product) {
        Button btn = new Button("Редактировать");
        btn.setStyle("-fx-background-color: #FF9800; -fx-text-fill: white; -fx-cursor: hand; -fx-font-size: 11px; -fx-padding: 4 8; -fx-background-radius: 3;");
        btn.setOnAction(e -> showEditProductDialog(product));
        return btn;
    }

    private Button createDeleteButton(Product product) {
        Button btn = new Button("Удалить");
        btn.setStyle("-fx-background-color: #f44336; -fx-text-fill: white; -fx-cursor: hand; -fx-font-size: 11px; -fx-padding: 4 8; -fx-background-radius: 3;");
        btn.setOnAction(e -> deleteProduct(product));
        return btn;
    }

    private void toggleWishlist(String productId, Button btn) {
        if (currentUserId == null || wishlistService == null) {
            showError("Необходимо войти в систему");
            return;
        }
        try {
            if (wishlistService.isInWishlist(currentUserId, productId)) {
                wishlistService.removeFromWishlist(currentUserId, productId);
                btn.setText("♡");
                showMessage("Товар удален из избранного");
            } else {
                wishlistService.addToWishlist(currentUserId, productId);
                btn.setText("♥");
                showMessage("Товар добавлен в избранное");
            }
        } catch (SQLException | IOException e) {
            showError("Ошибка: " + e.getMessage());
        }
    }

    private void showAddProductDialog() {
        Dialog<Product> dialog = new Dialog<>();
        dialog.setTitle("Добавить товар");
        dialog.initModality(javafx.stage.Modality.WINDOW_MODAL);
        dialog.initOwner(view.getScene().getWindow());

        GridPane grid = createProductFormGrid(null);
        dialog.getDialogPane().setContent(grid);

        ButtonType okButtonType = new ButtonType("Добавить", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelButtonType = new ButtonType("Отмена", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().addAll(okButtonType, cancelButtonType);

        dialog.setResultConverter(button -> {
            if (button == okButtonType) return createProductFromForm(grid);
            return null;
        });

        dialog.showAndWait().ifPresent(product -> {
            try {
                productService.addProduct(product);
                showMessage("Товар добавлен");
                refreshCatalog();
            } catch (SQLException e) {
                showError("Ошибка: " + e.getMessage());
            }
        });
    }

    private void showEditProductDialog(Product product) {
        Dialog<Product> dialog = new Dialog<>();
        dialog.setTitle("Редактировать товар");
        dialog.initModality(javafx.stage.Modality.WINDOW_MODAL);
        dialog.initOwner(view.getScene().getWindow());

        GridPane grid = createProductFormGrid(product);
        dialog.getDialogPane().setContent(grid);

        ButtonType saveButtonType = new ButtonType("Сохранить", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelButtonType = new ButtonType("Отмена", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButtonType, cancelButtonType);

        dialog.setResultConverter(button -> {
            if (button == saveButtonType) return updateProductFromForm(product, grid);
            return null;
        });

        dialog.showAndWait().ifPresent(p -> {
            try {
                productService.updateProduct(p);
                showMessage("Товар обновлен");
                refreshCatalog();
            } catch (SQLException e) {
                showError("Ошибка: " + e.getMessage());
            }
        });
    }

    private GridPane createProductFormGrid(Product product) {
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20));

        TextField nameField = new TextField(product != null ? product.getName() : "");
        TextArea descArea = new TextArea(product != null ? product.getDescription() : "");
        descArea.setPrefRowCount(3);
        TextField priceField = new TextField(product != null ? String.valueOf(product.getPrice()) : "");
        TextField categoryField = new TextField(product != null ? product.getCategoryName() : "");
        TextField stockField = new TextField(product != null ? String.valueOf(product.getStock()) : "");

        Button uploadImageBtn = new Button("Загрузить изображение");
        Label imageLabel = new Label(product != null && product.getImageData() != null ? "Изображение выбрано" : "Изображение не выбрано");

        uploadImageBtn.setOnAction(e -> {
            FileChooser fileChooser = new FileChooser();
            fileChooser.getExtensionFilters().addAll(
                    new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg", "*.gif")
            );
            File file = fileChooser.showOpenDialog(grid.getScene().getWindow());
            if (file != null) {
                try {
                    BufferedImage bufferedImage = ImageIO.read(file);
                    ByteArrayOutputStream baos = new ByteArrayOutputStream();
                    String extension = file.getName().substring(file.getName().lastIndexOf(".") + 1);
                    ImageIO.write(bufferedImage, extension, baos);
                    grid.getProperties().put("imageData", baos.toByteArray());
                    grid.getProperties().put("imageName", file.getName());
                    grid.getProperties().put("imageContentType", "image/" + extension);
                    imageLabel.setText("Изображение: " + file.getName());
                } catch (IOException ex) {
                    showError("Ошибка загрузки изображения");
                }
            }
        });

        HBox imageBox = new HBox(10, uploadImageBtn, imageLabel);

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
        grid.add(new Label("Изображение:"), 0, 5);
        grid.add(imageBox, 1, 5);

        grid.getProperties().put("nameField", nameField);
        grid.getProperties().put("descArea", descArea);
        grid.getProperties().put("priceField", priceField);
        grid.getProperties().put("categoryField", categoryField);
        grid.getProperties().put("stockField", stockField);

        return grid;
    }

    private Product createProductFromForm(GridPane grid) {
        try {
            Product product = new Product();
            product.setName(((TextField) grid.getProperties().get("nameField")).getText());
            product.setDescription(((TextArea) grid.getProperties().get("descArea")).getText());

            String priceText = ((TextField) grid.getProperties().get("priceField")).getText().trim();
            priceText = priceText.replace(',', '.');
            product.setPrice(Double.parseDouble(priceText));

            product.setCategoryName(((TextField) grid.getProperties().get("categoryField")).getText());

            String stockText = ((TextField) grid.getProperties().get("stockField")).getText().trim();
            product.setStock(Integer.parseInt(stockText));

            if (grid.getProperties().containsKey("imageData")) {
                product.setImageData((byte[]) grid.getProperties().get("imageData"));
                product.setImageName((String) grid.getProperties().get("imageName"));
                product.setImageContentType((String) grid.getProperties().get("imageContentType"));
            }

            return product;
        } catch (NumberFormatException e) {
            showError("Некорректный формат цены или количества");
            return null;
        }
    }

    private Product updateProductFromForm(Product product, GridPane grid) {
        try {
            product.setName(((TextField) grid.getProperties().get("nameField")).getText());
            product.setDescription(((TextArea) grid.getProperties().get("descArea")).getText());

            String priceText = ((TextField) grid.getProperties().get("priceField")).getText().trim();
            priceText = priceText.replace(',', '.');
            product.setPrice(Double.parseDouble(priceText));

            product.setCategoryName(((TextField) grid.getProperties().get("categoryField")).getText());

            String stockText = ((TextField) grid.getProperties().get("stockField")).getText().trim();
            product.setStock(Integer.parseInt(stockText));

            if (grid.getProperties().containsKey("imageData")) {
                product.setImageData((byte[]) grid.getProperties().get("imageData"));
                product.setImageName((String) grid.getProperties().get("imageName"));
                product.setImageContentType((String) grid.getProperties().get("imageContentType"));
            }

            return product;
        } catch (NumberFormatException e) {
            showError("Некорректный формат цены или количества");
            return null;
        }
    }

    private void deleteProduct(Product product) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Подтверждение");
        confirm.setContentText("Удалить товар \"" + product.getName() + "\"?");
        ButtonType yesButton = new ButtonType("Да", ButtonBar.ButtonData.YES);
        ButtonType noButton = new ButtonType("Нет", ButtonBar.ButtonData.NO);
        confirm.getButtonTypes().setAll(yesButton, noButton);

        if (confirm.showAndWait().orElse(noButton) == yesButton) {
            try {
                productService.deleteProduct(product.getId());
                compareProducts.remove(product);
                updateCompareBar();
                showMessage("Товар удален");
                refreshCatalog();
            } catch (SQLException e) {
                showError("Ошибка: " + e.getMessage());
            }
        }
    }

    private void showProductDetails(Product product) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Подробнее о товаре");
        dialog.initModality(javafx.stage.Modality.WINDOW_MODAL);
        dialog.initOwner(view.getScene().getWindow());

        VBox content = new VBox(15);
        content.setPadding(new Insets(20));
        content.setPrefWidth(600);

        HBox topBox = new HBox(20);

        ImageView imageView = new ImageView();
        imageView.setFitWidth(250);
        imageView.setFitHeight(200);
        Image image = getImageFromProduct(product);
        if (image != null) {
            imageView.setImage(image);
        } else {
            imageView.setStyle("-fx-background-color: #f5f5f5;");
        }

        VBox infoBox = new VBox(10);
        Label nameLabel = new Label(product.getName());
        nameLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");

        HBox ratingBox = createRatingStars(product.getAverageRating(), product.getReviewsCount());
        ratingBox.setAlignment(Pos.CENTER_LEFT);

        Label priceLabel = new Label(String.format("Цена: %.2f руб.", product.getPrice()));
        priceLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #2ecc71;");

        Label stockLabel = new Label("В наличии: " + product.getStock());
        stockLabel.setStyle("-fx-font-size: 12px;");

        boolean isInCompare = compareProducts.contains(product);
        Button compareDetailBtn = new Button(isInCompare ? "Удалить из сравнения" : "Добавить к сравнению");
        compareDetailBtn.setStyle(isInCompare
                ? "-fx-background-color: #e74c3c; -fx-text-fill: white; -fx-padding: 5 15; -fx-background-radius: 5; -fx-cursor: hand;"
                : "-fx-background-color: #2ecc71; -fx-text-fill: white; -fx-padding: 5 15; -fx-background-radius: 5; -fx-cursor: hand;");
        compareDetailBtn.setOnAction(e -> {
            if (compareProducts.contains(product)) {
                removeFromCompare(product);
                compareDetailBtn.setText("Добавить к сравнению");
                compareDetailBtn.setStyle("-fx-background-color: #2ecc71; -fx-text-fill: white; -fx-padding: 5 15; -fx-background-radius: 5; -fx-cursor: hand;");
            } else {
                addToCompare(product);
                compareDetailBtn.setText("Удалить из сравнения");
                compareDetailBtn.setStyle("-fx-background-color: #e74c3c; -fx-text-fill: white; -fx-padding: 5 15; -fx-background-radius: 5; -fx-cursor: hand;");
            }
        });

        infoBox.getChildren().addAll(nameLabel, ratingBox, priceLabel, stockLabel, compareDetailBtn);
        topBox.getChildren().addAll(imageView, infoBox);

        Label descLabel = new Label("Описание:");
        descLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 14px;");

        Label descText = new Label(product.getDescription());
        descText.setWrapText(true);

        Separator separator1 = new Separator();
        Separator separator2 = new Separator();

        Label reviewsLabel = new Label("Отзывы");
        reviewsLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");

        VBox reviewsBox = new VBox(10);
        loadProductReviews(product.getId(), reviewsBox);

        Button addReviewBtn = new Button("Написать отзыв");
        addReviewBtn.setStyle("-fx-background-color: #FF9800; -fx-text-fill: white; -fx-padding: 8 15; -fx-background-radius: 5;");
        addReviewBtn.setOnAction(e -> {
            if (!SessionManager.getInstance().isLoggedIn()) {
                showError("Для написания отзыва необходимо войти в систему");
                return;
            }
            showAddReviewDialog(product, reviewsBox);
        });

        ScrollPane reviewsScroll = new ScrollPane(reviewsBox);
        reviewsScroll.setFitToWidth(true);
        reviewsScroll.setPrefHeight(150);

        HBox quantityBox = new HBox(10);
        Label quantityLabel = new Label("Количество:");
        Spinner<Integer> quantitySpinner = new Spinner<>(1, Math.max(1, product.getStock()), 1);
        quantitySpinner.setPrefWidth(80);
        quantityBox.getChildren().addAll(quantityLabel, quantitySpinner);

        Button addToCartBtn = new Button("Добавить в корзину");
        addToCartBtn.setStyle("-fx-background-color: #4CAF50; -fx-text-fill: white; -fx-font-size: 14px; -fx-padding: 8 20; -fx-background-radius: 5;");
        addToCartBtn.setOnAction(e -> {
            addToCart(product, quantitySpinner.getValue());
            dialog.close();
        });

        if (product.getStock() <= 0) {
            addToCartBtn.setDisable(true);
            addToCartBtn.setText("Нет в наличии");
        }

        content.getChildren().addAll(
                topBox,
                separator1,
                descLabel,
                descText,
                separator2,
                reviewsLabel,
                reviewsScroll,
                addReviewBtn,
                quantityBox,
                addToCartBtn
        );

        ScrollPane scrollPane = new ScrollPane(content);
        scrollPane.setFitToWidth(true);
        scrollPane.setPrefHeight(600);
        scrollPane.setStyle("-fx-background-color: white;");

        dialog.getDialogPane().setContent(scrollPane);

        ButtonType closeButtonType = new ButtonType("Закрыть", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().add(closeButtonType);

        dialog.getDialogPane().setPrefSize(650, 700);
        dialog.showAndWait();
    }

    private void loadProductReviews(String productId, VBox reviewsBox) {
        try {
            List<com.example.furniturestore.models.Review> reviews = reviewService.getProductReviews(productId);
            reviewsBox.getChildren().clear();

            if (reviews == null || reviews.isEmpty()) {
                Label emptyLabel = new Label("Нет отзывов");
                emptyLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: #999;");
                reviewsBox.getChildren().add(emptyLabel);
            } else {
                for (com.example.furniturestore.models.Review review : reviews) {
                    reviewsBox.getChildren().add(createReviewCard(review, productId, reviewsBox));
                }
            }
        } catch (SQLException e) {
            Label errorLabel = new Label("Ошибка загрузки отзывов");
            errorLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: red;");
            reviewsBox.getChildren().add(errorLabel);
        }
    }

    private VBox createReviewCard(com.example.furniturestore.models.Review review, String productId, VBox reviewsBox) {
        VBox card = new VBox(5);
        card.setPadding(new Insets(10));
        card.setStyle("-fx-border-color: #e0e0e0; -fx-border-radius: 5; -fx-background-color: #f9f9f9;");

        HBox starsBox = new HBox(2);
        for (int i = 1; i <= 5; i++) {
            Label star = new Label(i <= review.getRating() ? "★" : "☆");
            star.setStyle("-fx-text-fill: #FFD700; -fx-font-size: 14px;");
            starsBox.getChildren().add(star);
        }

        String username = review.getUser() != null ? review.getUser().getUsername() : "Пользователь";
        String dateStr = "";
        boolean isEdited = false;
        try {
            long createdAt = Long.parseLong(review.getCreatedAt());
            long updatedAt = Long.parseLong(review.getUpdatedAt());
            dateStr = new java.util.Date(createdAt).toString().substring(0, 16);
            isEdited = updatedAt > createdAt;
        } catch (Exception e) {
            dateStr = "Дата неизвестна";
        }

        HBox header = new HBox(10);
        Label nameLabel = new Label(username);
        nameLabel.setStyle("-fx-font-weight: bold;");
        Label dateLabel = new Label(dateStr);
        dateLabel.setStyle("-fx-font-size: 10px; -fx-text-fill: #999;");
        header.getChildren().addAll(nameLabel, starsBox, dateLabel);

        if (isEdited) {
            Label editedLabel = new Label("(изменен)");
            editedLabel.setStyle("-fx-font-size: 9px; -fx-text-fill: #f39c12; -fx-font-style: italic;");
            header.getChildren().add(editedLabel);
        }

        Text commentText = new Text(review.getComment());
        commentText.setWrappingWidth(500);

        card.getChildren().addAll(header, commentText);

        if (SessionManager.getInstance().isLoggedIn() &&
                currentUserId != null &&
                currentUserId.equals(review.getUserId())) {
            HBox actionButtons = new HBox(10);
            actionButtons.setPadding(new Insets(5, 0, 0, 0));

            Button editBtn = new Button("Изменить");
            editBtn.setStyle("-fx-background-color: #FF9800; -fx-text-fill: white; -fx-font-size: 11px; -fx-padding: 3 10; -fx-background-radius: 3; -fx-cursor: hand;");
            editBtn.setOnAction(e -> showEditReviewDialog(review, productId, reviewsBox));

            Button deleteBtn = new Button("Удалить");
            deleteBtn.setStyle("-fx-background-color: #f44336; -fx-text-fill: white; -fx-font-size: 11px; -fx-padding: 3 10; -fx-background-radius: 3; -fx-cursor: hand;");
            deleteBtn.setOnAction(e -> deleteReview(review, productId, reviewsBox));

            actionButtons.getChildren().addAll(editBtn, deleteBtn);
            card.getChildren().add(actionButtons);
        }

        return card;
    }

    private void showEditReviewDialog(com.example.furniturestore.models.Review review, String productId, VBox reviewsBox) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Редактировать отзыв");
        dialog.initModality(javafx.stage.Modality.WINDOW_MODAL);
        dialog.initOwner(view.getScene().getWindow());

        VBox content = new VBox(10);
        content.setPadding(new Insets(20));
        content.setPrefWidth(400);

        ToggleGroup ratingGroup = new ToggleGroup();
        HBox starsBox = new HBox(5);
        RadioButton[] stars = new RadioButton[5];

        for (int i = 1; i <= 5; i++) {
            final int rating = i;
            RadioButton star = new RadioButton("★");
            star.setToggleGroup(ratingGroup);
            star.setUserData(rating);
            star.setStyle("-fx-font-size: 20px; -fx-text-fill: #FFD700;");
            if (i == review.getRating()) {
                star.setSelected(true);
            }
            final int idx = i - 1;
            star.setOnAction(e -> {
                for (int j = 0; j < stars.length; j++) {
                    stars[j].setText(j < rating ? "★" : "☆");
                }
            });
            stars[idx] = star;
            starsBox.getChildren().add(star);
        }

        TextArea commentArea = new TextArea(review.getComment());
        commentArea.setPromptText("Ваш отзыв...");
        commentArea.setPrefRowCount(5);

        content.getChildren().addAll(new Label("Ваша оценка:"), starsBox, new Label("Комментарий:"), commentArea);
        dialog.getDialogPane().setContent(content);

        ButtonType saveButtonType = new ButtonType("Сохранить", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelButtonType = new ButtonType("Отмена", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButtonType, cancelButtonType);

        dialog.setResultConverter(button -> {
            if (button == saveButtonType) {
                RadioButton selected = (RadioButton) ratingGroup.getSelectedToggle();
                if (selected != null && !commentArea.getText().trim().isEmpty()) {
                    try {
                        reviewService.updateReview(review.getId(), (int) selected.getUserData(), commentArea.getText().trim());
                        showMessage("Отзыв обновлен");

                        Product updatedProduct = productService.getProductById(productId);
                        if (updatedProduct != null) {
                            for (Product p : products) {
                                if (p.getId().equals(productId)) {
                                    p.setAverageRating(updatedProduct.getAverageRating());
                                    p.setReviewsCount(updatedProduct.getReviewsCount());
                                    break;
                                }
                            }
                        }

                        loadProductReviews(productId, reviewsBox);
                        refreshCatalog();
                        dialog.close();
                    } catch (SQLException | IOException e) {
                        showError("Ошибка: " + e.getMessage());
                    }
                } else {
                    showError("Поставьте оценку и напишите отзыв");
                }
            }
            return null;
        });
        dialog.showAndWait();
    }

    private void deleteReview(com.example.furniturestore.models.Review review, String productId, VBox reviewsBox) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Подтверждение");
        confirm.setContentText("Удалить ваш отзыв?");
        ButtonType yesButton = new ButtonType("Да", ButtonBar.ButtonData.YES);
        ButtonType noButton = new ButtonType("Нет", ButtonBar.ButtonData.NO);
        confirm.getButtonTypes().setAll(yesButton, noButton);

        if (confirm.showAndWait().orElse(noButton) == yesButton) {
            try {
                reviewService.deleteReview(review.getId());
                showMessage("Отзыв удален");

                Product updatedProduct = productService.getProductById(productId);
                if (updatedProduct != null) {
                    for (Product p : products) {
                        if (p.getId().equals(productId)) {
                            p.setAverageRating(updatedProduct.getAverageRating());
                            p.setReviewsCount(updatedProduct.getReviewsCount());
                            break;
                        }
                    }
                }

                loadProductReviews(productId, reviewsBox);
                refreshCatalog();
            } catch (SQLException e) {
                showError("Ошибка удаления: " + e.getMessage());
            }
        }
    }

    private void showAddReviewDialog(Product product, VBox reviewsBox) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Добавить отзыв");
        dialog.setHeaderText("Товар: " + product.getName());
        dialog.initModality(javafx.stage.Modality.WINDOW_MODAL);
        dialog.initOwner(view.getScene().getWindow());

        VBox content = new VBox(10);
        content.setPadding(new Insets(20));
        content.setPrefWidth(400);

        ToggleGroup ratingGroup = new ToggleGroup();
        HBox starsBox = new HBox(5);
        RadioButton[] stars = new RadioButton[5];

        for (int i = 1; i <= 5; i++) {
            final int rating = i;
            RadioButton star = new RadioButton("★");
            star.setToggleGroup(ratingGroup);
            star.setUserData(rating);
            star.setStyle("-fx-font-size: 20px; -fx-text-fill: #FFD700;");
            final int idx = i - 1;
            star.setOnAction(e -> {
                for (int j = 0; j < stars.length; j++) {
                    stars[j].setText(j < rating ? "★" : "☆");
                }
            });
            stars[idx] = star;
            starsBox.getChildren().add(star);
        }

        TextArea commentArea = new TextArea();
        commentArea.setPromptText("Ваш отзыв...");
        commentArea.setPrefRowCount(5);

        content.getChildren().addAll(new Label("Ваша оценка:"), starsBox, new Label("Комментарий:"), commentArea);
        dialog.getDialogPane().setContent(content);

        ButtonType submitButtonType = new ButtonType("Добавить", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelButtonType = new ButtonType("Отмена", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().addAll(submitButtonType, cancelButtonType);

        dialog.setResultConverter(button -> {
            if (button == submitButtonType) {
                RadioButton selected = (RadioButton) ratingGroup.getSelectedToggle();
                if (selected != null && !commentArea.getText().trim().isEmpty()) {
                    try {
                        reviewService.addReview(product.getId(), currentUserId, (int) selected.getUserData(), commentArea.getText().trim());
                        showMessage("Спасибо за ваш отзыв");

                        Product updatedProduct = productService.getProductById(product.getId());
                        if (updatedProduct != null) {
                            product.setAverageRating(updatedProduct.getAverageRating());
                            product.setReviewsCount(updatedProduct.getReviewsCount());
                        }

                        loadProductReviews(product.getId(), reviewsBox);
                        refreshCatalog();
                        dialog.close();
                    } catch (SQLException | IOException e) {
                        showError("Ошибка: " + e.getMessage());
                    }
                } else {
                    showError("Поставьте оценку и напишите отзыв");
                }
            }
            return null;
        });
        dialog.showAndWait();
    }

    private void addToCart(Product product, int quantity) {
        if (!SessionManager.getInstance().isLoggedIn()) {
            Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
            alert.setTitle("Требуется авторизация");
            alert.setHeaderText("Для добавления товара в корзину необходимо войти в систему");
            alert.setContentText("Хотите войти или зарегистрироваться?");

            ButtonType loginBtn = new ButtonType("Войти", ButtonBar.ButtonData.YES);
            ButtonType registerBtn = new ButtonType("Регистрация", ButtonBar.ButtonData.NO);
            ButtonType cancelBtn = new ButtonType("Отмена", ButtonBar.ButtonData.CANCEL_CLOSE);

            alert.getButtonTypes().setAll(loginBtn, registerBtn, cancelBtn);

            alert.showAndWait().ifPresent(response -> {
                if (response == loginBtn) {
                    LoginDialog loginDialog = new LoginDialog(() -> addToCart(product, quantity));
                    loginDialog.show();
                } else if (response == registerBtn) {
                    RegisterDialog registerDialog = new RegisterDialog(() -> addToCart(product, quantity));
                    registerDialog.show();
                }
            });
            return;
        }

        cartManager.addToCart(new com.example.furniturestore.models.CartItem(product, quantity));
        showMessage("Товар добавлен в корзину. Всего товаров: " + cartManager.getItemCount());
        updateCartButtonInMenu();
    }

    private void displayProducts(List<Product> productsToShow) {
        if (contentContainer == null) return;
        contentContainer.getChildren().clear();

        if (productsToShow == null || productsToShow.isEmpty()) {
            Label emptyLabel = new Label("Товары не найдены");
            emptyLabel.setStyle("-fx-font-size: 18px; -fx-text-fill: #999; -fx-padding: 50;");
            emptyLabel.setAlignment(Pos.CENTER);
            VBox.setVgrow(emptyLabel, Priority.ALWAYS);
            contentContainer.getChildren().add(emptyLabel);
            return;
        }

        TilePane tilePane = new TilePane();
        tilePane.setPadding(new Insets(20));
        tilePane.setHgap(20);
        tilePane.setVgap(20);
        tilePane.setPrefColumns(4);
        tilePane.setAlignment(Pos.TOP_CENTER);

        for (Product product : productsToShow) {
            tilePane.getChildren().add(createProductCard(product));
        }

        ScrollPane scrollPane = new ScrollPane(tilePane);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background-color: transparent;");
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);

        VBox.setVgrow(scrollPane, Priority.ALWAYS);
        contentContainer.getChildren().add(scrollPane);
    }

    private void showError(String msg) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }

    private void showMessage(String msg) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }

    public VBox getView() { return view; }

    public void openWishlist() {
        if (!SessionManager.getInstance().isLoggedIn()) {
            Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
            alert.setTitle("Требуется авторизация");
            alert.setHeaderText("Для просмотра избранного необходимо войти в систему");
            alert.setContentText("Хотите войти или зарегистрироваться?");

            ButtonType loginBtn = new ButtonType("Войти", ButtonBar.ButtonData.YES);
            ButtonType registerBtn = new ButtonType("Регистрация", ButtonBar.ButtonData.NO);
            ButtonType cancelBtn = new ButtonType("Отмена", ButtonBar.ButtonData.CANCEL_CLOSE);

            alert.getButtonTypes().setAll(loginBtn, registerBtn, cancelBtn);

            alert.showAndWait().ifPresent(response -> {
                if (response == loginBtn) {
                    LoginDialog loginDialog = new LoginDialog(this::openWishlist);
                    loginDialog.show();
                } else if (response == registerBtn) {
                    RegisterDialog registerDialog = new RegisterDialog(this::openWishlist);
                    registerDialog.show();
                }
            });
            return;
        }
        showWishlistDialog();
    }

    public void showWishlistDialog() {
        if (wishlistService == null || currentUserId == null) {
            showError("Необходимо войти в систему");
            return;
        }

        try {
            List<Product> wishlistProducts = wishlistService.getUserWishlist(currentUserId);
            wishlistDialog = new Dialog<>();
            wishlistDialog.setTitle("Избранное");
            wishlistDialog.setHeaderText("Ваши избранные товары");
            wishlistDialog.initModality(javafx.stage.Modality.WINDOW_MODAL);
            wishlistDialog.initOwner(view.getScene().getWindow());

            VBox content = new VBox(10);
            content.setPadding(new Insets(20));
            content.setPrefSize(600, 500);

            if (wishlistProducts.isEmpty()) {
                Label emptyLabel = new Label("У вас пока нет избранных товаров");
                emptyLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: #999;");
                content.getChildren().add(emptyLabel);
            } else {
                VBox productsBox = new VBox(10);
                for (Product p : wishlistProducts) {
                    productsBox.getChildren().add(createWishlistProductRow(p, productsBox));
                }
                ScrollPane scrollPane = new ScrollPane(productsBox);
                scrollPane.setFitToWidth(true);
                content.getChildren().add(scrollPane);
            }

            wishlistDialog.getDialogPane().setContent(content);

            ButtonType closeButtonType = new ButtonType("Закрыть", ButtonBar.ButtonData.CANCEL_CLOSE);
            wishlistDialog.getDialogPane().getButtonTypes().add(closeButtonType);

            wishlistDialog.showAndWait();

        } catch (SQLException e) {
            showError("Ошибка загрузки избранного: " + e.getMessage());
        }
    }

    private HBox createWishlistProductRow(Product product, VBox productsBox) {
        HBox row = new HBox(10);
        row.setPadding(new Insets(10));
        row.setStyle("-fx-border-color: #e0e0e0; -fx-border-radius: 5;");
        row.setAlignment(Pos.CENTER_LEFT);

        VBox infoBox = new VBox(5,
                new Label(product.getName()),
                new Label(String.format("%.2f руб.", product.getPrice())));
        infoBox.getChildren().get(0).setStyle("-fx-font-weight: bold;");
        HBox.setHgrow(infoBox, Priority.ALWAYS);

        Button removeBtn = new Button("Удалить");
        removeBtn.setStyle("-fx-background-color: #f44336; -fx-text-fill: white; -fx-padding: 5 10; -fx-background-radius: 3;");
        removeBtn.setOnAction(e -> removeFromWishlist(product, productsBox, row));

        Button viewBtn = new Button("Просмотр");
        viewBtn.setStyle("-fx-background-color: #2196F3; -fx-text-fill: white; -fx-padding: 5 10; -fx-background-radius: 3;");
        viewBtn.setOnAction(e -> {
            if (wishlistDialog != null) {
                wishlistDialog.close();
            }
            showProductDetails(product);
        });

        row.getChildren().addAll(infoBox, removeBtn, viewBtn);
        return row;
    }

    private void removeFromWishlist(Product product, VBox productsBox, HBox row) {
        if (wishlistService == null || currentUserId == null) {
            showError("Необходимо войти в систему");
            return;
        }
        try {
            wishlistService.removeFromWishlist(currentUserId, product.getId());
            showMessage("Товар удален из избранного");
            productsBox.getChildren().remove(row);
            if (productsBox.getChildren().isEmpty()) {
                if (wishlistDialog != null) {
                    wishlistDialog.close();
                }
                showWishlistDialog();
            }
            refreshCatalog();
        } catch (SQLException ex) {
            showError("Ошибка: " + ex.getMessage());
        }
    }
}