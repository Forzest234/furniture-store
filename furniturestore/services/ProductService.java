package com.example.furniturestore.services;

import com.example.furniturestore.models.Category;
import com.example.furniturestore.models.Product;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

public class ProductService {
    private final DatabaseService databaseService;

    public ProductService() {
        this.databaseService = DatabaseService.getInstance();
    }

    public List<Product> getAllProducts() throws SQLException {
        String sql = "SELECT p.*, c.name as category_name FROM products p LEFT JOIN categories c ON p.category_id = c.id ORDER BY p.created_at DESC";
        return databaseService.executeQueryForProducts(sql);
    }

    public List<Product> getProductsByCategory(String categoryId) throws SQLException {
        String sql = "SELECT p.*, c.name as category_name FROM products p LEFT JOIN categories c ON p.category_id = c.id WHERE p.category_id = '" + categoryId + "'";
        return databaseService.executeQueryForProducts(sql);
    }

    public Product getProductById(String id) throws SQLException {
        String sql = "SELECT p.*, c.name as category_name FROM products p LEFT JOIN categories c ON p.category_id = c.id WHERE p.id = '" + id + "'";
        List<Product> products = databaseService.executeQueryForProducts(sql);
        return products.isEmpty() ? null : products.get(0);
    }

    public List<Category> getAllCategories() throws SQLException {
        return databaseService.select("categories", Category.class);
    }

    public Product addProduct(Product product) throws SQLException {
        product.setId(UUID.randomUUID().toString());
        try {
            return databaseService.insert("products", product, Product.class);
        } catch (Exception e) {
            throw new SQLException(e.getMessage());
        }
    }

    public Product updateProduct(Product product) throws SQLException {
        try {
            return databaseService.update("products", product.getId(), product, Product.class);
        } catch (Exception e) {
            throw new SQLException(e.getMessage());
        }
    }

    public boolean deleteProduct(String id) throws SQLException {
        return databaseService.delete("products", id);
    }

    public List<Product> searchProducts(String query) throws SQLException {
        String sql = "SELECT p.*, c.name as category_name FROM products p LEFT JOIN categories c ON p.category_id = c.id WHERE p.name ILIKE '%" + query + "%'";
        return databaseService.executeQueryForProducts(sql);
    }
}