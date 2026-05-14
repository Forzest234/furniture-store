package com.example.furniturestore.services;

import com.example.furniturestore.models.Product;
import com.example.furniturestore.models.WishlistItem;

import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class WishlistService {
    private final DatabaseService databaseService;
    private final ProductService productService;

    public WishlistService() {
        this.databaseService = DatabaseService.getInstance();
        this.productService = new ProductService();
    }

    public boolean addToWishlist(String userId, String productId) throws SQLException, IOException {
        List<WishlistItem> existing = databaseService.selectWithFilter(
                "wishlist",
                "user_id=eq." + userId + "&product_id=eq." + productId,
                WishlistItem.class
        );

        if (!existing.isEmpty()) {
            return false;
        }

        Map<String, Object> item = new HashMap<>();
        item.put("id", UUID.randomUUID());
        item.put("user_id", UUID.fromString(userId));
        item.put("product_id", UUID.fromString(productId));
        item.put("added_at", System.currentTimeMillis());

        WishlistItem created = databaseService.insert("wishlist", item, WishlistItem.class);
        return created != null;
    }

    public boolean removeFromWishlist(String userId, String productId) throws SQLException {
        List<WishlistItem> items = databaseService.selectWithFilter(
                "wishlist",
                "user_id=eq." + userId + "&product_id=eq." + productId,
                WishlistItem.class
        );

        if (items.isEmpty()) {
            return false;
        }

        return databaseService.delete("wishlist", items.getFirst().getId());
    }

    public List<Product> getUserWishlist(String userId) throws SQLException {
        List<WishlistItem> items = databaseService.selectWithFilter(
                "wishlist",
                "user_id=eq." + userId,
                WishlistItem.class
        );

        List<Product> products = new ArrayList<>();
        for (WishlistItem item : items) {
            try {
                Product product = productService.getProductById(item.getProductId());
                if (product != null) {
                    products.add(product);
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }

        return products;
    }

    public boolean isInWishlist(String userId, String productId) throws SQLException {
        List<WishlistItem> items = databaseService.selectWithFilter(
                "wishlist",
                "user_id=eq." + userId + "&product_id=eq." + productId,
                WishlistItem.class
        );
        return !items.isEmpty();
    }

    public int getWishlistCount(String userId) throws SQLException {
        List<WishlistItem> items = databaseService.selectWithFilter(
                "wishlist",
                "user_id=eq." + userId,
                WishlistItem.class
        );
        return items.size();
    }
}