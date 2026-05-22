package com.example.furniturestore.repository;

import com.example.furniturestore.config.DatabaseConfig;
import com.example.furniturestore.models.Product;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class ProductRepository {

    public List<Product> findAll() throws SQLException {
        String sql = "SELECT p.*, c.name as category_name FROM products p LEFT JOIN categories c ON p.category_id = c.id ORDER BY p.created_at DESC";
        List<Product> products = new ArrayList<>();

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                products.add(mapProduct(rs));
            }
        }
        return products;
    }

    public Product findById(String id) throws SQLException {
        String sql = "SELECT p.*, c.name as category_name FROM products p LEFT JOIN categories c ON p.category_id = c.id WHERE p.id = ?";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setObject(1, UUID.fromString(id));
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapProduct(rs);
                }
            }
        }
        return null;
    }

    public List<Product> findByCategory(String categoryId) throws SQLException {
        String sql = "SELECT p.*, c.name as category_name FROM products p LEFT JOIN categories c ON p.category_id = c.id WHERE p.category_id = ?";
        List<Product> products = new ArrayList<>();

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setObject(1, UUID.fromString(categoryId));
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    products.add(mapProduct(rs));
                }
            }
        }
        return products;
    }

    public List<Product> searchByName(String query) throws SQLException {
        String sql = "SELECT p.*, c.name as category_name FROM products p LEFT JOIN categories c ON p.category_id = c.id WHERE p.name ILIKE ?";
        List<Product> products = new ArrayList<>();

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, "%" + query + "%");
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    products.add(mapProduct(rs));
                }
            }
        }
        return products;
    }

    public Product save(Product product) throws SQLException {
        if (product.getId() == null) {
            return insert(product);
        } else {
            return update(product);
        }
    }

    private Product insert(Product product) throws SQLException {
        String sql = "INSERT INTO products (id, name, description, price, image_data, image_name, image_content_type, category_id, stock, average_rating, reviews_count, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            String id = UUID.randomUUID().toString();
            long now = System.currentTimeMillis();

            stmt.setObject(1, UUID.fromString(id));
            stmt.setString(2, product.getName());
            stmt.setString(3, product.getDescription());
            stmt.setDouble(4, product.getPrice());
            stmt.setBytes(5, product.getImageData());
            stmt.setString(6, product.getImageName());
            stmt.setString(7, product.getImageContentType());
            stmt.setObject(8, product.getCategoryId() != null ? UUID.fromString(product.getCategoryId()) : null);
            stmt.setInt(9, product.getStock());
            stmt.setDouble(10, product.getAverageRating());
            stmt.setInt(11, product.getReviewsCount());
            stmt.setLong(12, now);
            stmt.setLong(13, now);

            stmt.executeUpdate();
            product.setId(id);
            product.setCreatedAt(now);
            product.setUpdatedAt(now);
        }
        return product;
    }

    private Product update(Product product) throws SQLException {
        String sql = "UPDATE products SET name = ?, description = ?, price = ?, image_data = ?, image_name = ?, image_content_type = ?, category_id = ?, stock = ?, average_rating = ?, reviews_count = ?, updated_at = ? WHERE id = ?";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, product.getName());
            stmt.setString(2, product.getDescription());
            stmt.setDouble(3, product.getPrice());
            stmt.setBytes(4, product.getImageData());
            stmt.setString(5, product.getImageName());
            stmt.setString(6, product.getImageContentType());
            stmt.setObject(7, product.getCategoryId() != null ? UUID.fromString(product.getCategoryId()) : null);
            stmt.setInt(8, product.getStock());
            stmt.setDouble(9, product.getAverageRating());
            stmt.setInt(10, product.getReviewsCount());
            stmt.setLong(11, System.currentTimeMillis());
            stmt.setObject(12, UUID.fromString(product.getId()));

            stmt.executeUpdate();
        }
        return product;
    }

    public boolean delete(String id) throws SQLException {
        String sql = "DELETE FROM products WHERE id = ?";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setObject(1, UUID.fromString(id));
            return stmt.executeUpdate() > 0;
        }
    }

    public void updateRating(String productId) throws SQLException {
        String sql = "UPDATE products SET average_rating = (SELECT AVG(rating) FROM reviews WHERE product_id = ?), reviews_count = (SELECT COUNT(*) FROM reviews WHERE product_id = ?) WHERE id = ?";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            UUID id = UUID.fromString(productId);
            stmt.setObject(1, id);
            stmt.setObject(2, id);
            stmt.setObject(3, id);
            stmt.executeUpdate();
        }
    }

    private Product mapProduct(ResultSet rs) throws SQLException {
        Product product = new Product();
        product.setId(rs.getObject("id").toString());
        product.setName(rs.getString("name"));
        product.setDescription(rs.getString("description"));
        product.setPrice(rs.getDouble("price"));
        product.setImageData(rs.getBytes("image_data"));
        product.setImageName(rs.getString("image_name"));
        product.setImageContentType(rs.getString("image_content_type"));
        if (rs.getObject("category_id") != null) {
            product.setCategoryId(rs.getObject("category_id").toString());
        }
        product.setCategoryName(rs.getString("category_name"));
        product.setStock(rs.getInt("stock"));
        product.setAverageRating(rs.getDouble("average_rating"));
        product.setReviewsCount(rs.getInt("reviews_count"));
        product.setCreatedAt(rs.getLong("created_at"));
        product.setUpdatedAt(rs.getLong("updated_at"));
        return product;
    }
}