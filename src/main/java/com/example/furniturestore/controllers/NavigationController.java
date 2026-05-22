package com.example.furniturestore.controllers;

import com.example.furniturestore.FurnitureStoreApp;
import com.example.furniturestore.utils.SessionManager;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

public class NavigationController {

    private CatalogController catalogController;
    private CartController cartController;
    private OrdersController ordersController;
    private AdminController adminController;

    @FXML
    public void initialize() {
    }

    private void showCatalog() {
        catalogController = new CatalogController();
    }

    private void showCart() {
        cartController = new CartController();
    }

    private void showOrders() {
        ordersController = new OrdersController();
    }

    private void showAdminPanel() {
        adminController = new AdminController();
    }

    private void logout() {
        SessionManager.getInstance().clearSession();
        FurnitureStoreApp.refreshCurrentView();
    }
}