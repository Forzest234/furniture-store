package com.example.furniturestore.services;

import com.example.furniturestore.models.WishlistItem;
import com.example.furniturestore.config.DatabaseConfig;
import com.example.furniturestore.models.*;
import com.google.gson.Gson;

import java.io.IOException;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class DatabaseService {
    private static DatabaseService instance;
    private Gson gson;

    private DatabaseService() {
        this.gson = new Gson();
    }

    public static DatabaseService getInstance() {
        if (instance == null) {
            instance = new DatabaseService();
        }
        return instance;
    }

    public <T> List<T> select(String table, Class<T> clazz) throws SQLException {
        String sql = "SELECT * FROM " + table;
        return executeQuery(sql, clazz);
    }

    public <T> List<T> selectWithFilter(String table, String filter, Class<T> clazz) throws SQLException {
        String sql = buildFilterSQL(table, filter);
        System.out.println("Executing SQL: " + sql);
        return executeQuery(sql, clazz);
    }

    private String buildFilterSQL(String table, String filter) {
        StringBuilder sql = new StringBuilder("SELECT * FROM " + table + " WHERE ");
        String[] conditions = filter.split("&");

        for (int i = 0; i < conditions.length; i++) {
            String condition = conditions[i];
            if (condition.contains("order=")) {
                continue;
            }

            if (condition.contains("=eq.")) {
                String[] parts = condition.split("=eq\\.");
                String column = parts[0];
                String value = parts[1];
                sql.append(column).append(" = '").append(value).append("'");
            } else if (condition.contains("=ilike.")) {
                String[] parts = condition.split("=ilike\\.");
                String column = parts[0];
                String value = parts[1];
                sql.append(column).append(" ILIKE '%").append(value).append("%'");
            } else if (condition.contains("=like.")) {
                String[] parts = condition.split("=like\\.");
                String column = parts[0];
                String value = parts[1];
                sql.append(column).append(" LIKE '%").append(value).append("%'");
            } else if (condition.contains("=.")) {
                String[] parts = condition.split("=\\.");
                String column = parts[0];
                String value = parts[1];
                sql.append(column).append(" = '").append(value).append("'");
            } else {
                sql.append(condition);
            }

            if (i < conditions.length - 1) {
                String nextCondition = conditions[i + 1];
                if (!nextCondition.contains("order=")) {
                    sql.append(" AND ");
                }
            }
        }

        for (String condition : conditions) {
            if (condition.contains("order=")) {
                sql.append(" ORDER BY ").append(condition.replace("order=", "")).append(" DESC");
                break;
            }
        }

        return sql.toString();
    }

    public <T> T insert(String table, Object data, Class<T> clazz) throws SQLException, IOException {
        if (data instanceof User) {
            User user = (User) data;
            String sql = "INSERT INTO users (id, email, username, password_hash, role, created_at, phone, address, full_name) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";

            try (Connection conn = DatabaseConfig.getConnection();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {

                String id = user.getId() != null ? user.getId() : UUID.randomUUID().toString();
                stmt.setObject(1, UUID.fromString(id));
                stmt.setString(2, user.getEmail());
                stmt.setString(3, user.getUsername());
                stmt.setString(4, user.getPasswordHash());
                stmt.setString(5, user.getRole());
                stmt.setLong(6, Long.parseLong(user.getCreatedAt()));
                stmt.setString(7, user.getPhone());
                stmt.setString(8, user.getAddress());
                stmt.setString(9, user.getFullName());

                stmt.executeUpdate();
                user.setId(id);
                return clazz.cast(user);
            }
        } else if (data instanceof Order) {
            Order order = (Order) data;
            String sql = "INSERT INTO orders (id, user_id, order_date, status, total_amount, delivery_address, phone) VALUES (?, ?, ?, ?, ?, ?, ?)";

            try (Connection conn = DatabaseConfig.getConnection();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {

                String id = order.getId() != null ? order.getId() : UUID.randomUUID().toString();
                stmt.setObject(1, UUID.fromString(id));
                stmt.setObject(2, UUID.fromString(order.getUserId()));
                stmt.setLong(3, order.getOrderDate());
                stmt.setString(4, order.getStatus());
                stmt.setDouble(5, order.getTotalAmount());
                stmt.setString(6, order.getDeliveryAddress());
                stmt.setString(7, order.getPhone());

                stmt.executeUpdate();
                order.setId(id);
                return clazz.cast(order);
            }
        } else if (data instanceof Product) {
            Product product = (Product) data;
            String sql = "INSERT INTO products (id, name, description, price, image_data, image_name, image_content_type, stock, average_rating, reviews_count, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

            try (Connection conn = DatabaseConfig.getConnection();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {

                String id = product.getId() != null ? product.getId() : UUID.randomUUID().toString();
                long now = System.currentTimeMillis();

                stmt.setObject(1, UUID.fromString(id));
                stmt.setString(2, product.getName());
                stmt.setString(3, product.getDescription());
                stmt.setDouble(4, product.getPrice());
                stmt.setBytes(5, product.getImageData());
                stmt.setString(6, product.getImageName());
                stmt.setString(7, product.getImageContentType());
                stmt.setInt(8, product.getStock());
                stmt.setDouble(9, product.getAverageRating());
                stmt.setInt(10, product.getReviewsCount());
                stmt.setLong(11, now);
                stmt.setLong(12, now);

                stmt.executeUpdate();
                product.setId(id);
                return clazz.cast(product);
            }
        }
        return null;
    }

    public <T> T insert(String table, Map<String, Object> data, Class<T> clazz) throws SQLException {
        StringBuilder columns = new StringBuilder();
        StringBuilder values = new StringBuilder();
        List<Object> params = new ArrayList<>();

        for (Map.Entry<String, Object> entry : data.entrySet()) {
            if (columns.length() > 0) {
                columns.append(", ");
                values.append(", ");
            }
            columns.append(entry.getKey());
            values.append("?");

            Object value = entry.getValue();
            if (value instanceof UUID) {
                params.add(value);
            } else if (value instanceof Long) {
                params.add(value);
            } else {
                params.add(value);
            }
        }

        String sql = "INSERT INTO " + table + " (" + columns + ") VALUES (" + values + ") RETURNING *";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            for (int i = 0; i < params.size(); i++) {
                stmt.setObject(i + 1, params.get(i));
            }

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToObject(rs, clazz);
                }
            }
        }
        return null;
    }

    public List<Product> executeQueryForProducts(String sql) throws SQLException {
        List<Product> products = new ArrayList<>();

        try (Connection conn = DatabaseConfig.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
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
                products.add(product);
            }
        }
        return products;
    }

    public <T> T update(String table, String id, Object data, Class<T> clazz) throws SQLException, IOException {
        if (data instanceof User) {
            User user = (User) data;
            String sql = "UPDATE users SET email = ?, username = ?, role = ? WHERE id = ?";

            try (Connection conn = DatabaseConfig.getConnection();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {

                stmt.setString(1, user.getEmail());
                stmt.setString(2, user.getUsername());
                stmt.setString(3, user.getRole());
                stmt.setObject(4, UUID.fromString(id));

                stmt.executeUpdate();
                return clazz.cast(user);
            }
        } else if (data instanceof Order) {
            Order order = (Order) data;
            String sql = "UPDATE orders SET status = ? WHERE id = ?";

            try (Connection conn = DatabaseConfig.getConnection();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {

                stmt.setString(1, order.getStatus());
                stmt.setObject(2, UUID.fromString(id));

                stmt.executeUpdate();
                return clazz.cast(order);
            }
        } else if (data instanceof Product) {
            Product product = (Product) data;
            String sql = "UPDATE products SET name = ?, description = ?, price = ?, image_data = ?, image_name = ?, image_content_type = ?, stock = ?, updated_at = ? WHERE id = ?";

            try (Connection conn = DatabaseConfig.getConnection();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {

                stmt.setString(1, product.getName());
                stmt.setString(2, product.getDescription());
                stmt.setDouble(3, product.getPrice());
                stmt.setBytes(4, product.getImageData());
                stmt.setString(5, product.getImageName());
                stmt.setString(6, product.getImageContentType());
                stmt.setInt(7, product.getStock());
                stmt.setLong(8, System.currentTimeMillis());
                stmt.setObject(9, UUID.fromString(id));

                stmt.executeUpdate();
                return clazz.cast(product);
            }
        } else if (data instanceof Map) {
            Map<String, Object> updates = (Map<String, Object>) data;
            StringBuilder setClause = new StringBuilder();
            List<Object> params = new ArrayList<>();

            for (Map.Entry<String, Object> entry : updates.entrySet()) {
                if (setClause.length() > 0) {
                    setClause.append(", ");
                }
                setClause.append(entry.getKey()).append(" = ?");
                params.add(entry.getValue());
            }

            String sql = "UPDATE " + table + " SET " + setClause.toString() + " WHERE id = ?";
            params.add(UUID.fromString(id));

            try (Connection conn = DatabaseConfig.getConnection();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {

                for (int i = 0; i < params.size(); i++) {
                    stmt.setObject(i + 1, params.get(i));
                }

                stmt.executeUpdate();

                String selectSql = "SELECT * FROM " + table + " WHERE id = ?";
                try (PreparedStatement selectStmt = conn.prepareStatement(selectSql)) {
                    selectStmt.setObject(1, UUID.fromString(id));
                    try (ResultSet rs = selectStmt.executeQuery()) {
                        if (rs.next()) {
                            return mapResultSetToObject(rs, clazz);
                        }
                    }
                }
            }
        }
        return null;
    }

    public boolean delete(String table, String id) throws SQLException {
        String sql = "DELETE FROM " + table + " WHERE id = ?";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setObject(1, UUID.fromString(id));
            return stmt.executeUpdate() > 0;
        }
    }

    private <T> List<T> executeQuery(String sql, Class<T> clazz) throws SQLException {
        List<T> results = new ArrayList<>();

        try (Connection conn = DatabaseConfig.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                if (clazz == User.class) {
                    User user = new User();
                    Object idObj = rs.getObject("id");
                    user.setId(idObj != null ? idObj.toString() : null);
                    user.setEmail(rs.getString("email"));
                    user.setUsername(rs.getString("username"));
                    user.setPasswordHash(rs.getString("password_hash"));
                    user.setRole(rs.getString("role"));
                    user.setCreatedAt(String.valueOf(rs.getLong("created_at")));

                    try {
                        user.setPhone(rs.getString("phone"));
                    } catch (SQLException e) {
                        user.setPhone(null);
                    }
                    try {
                        user.setAddress(rs.getString("address"));
                    } catch (SQLException e) {
                        user.setAddress(null);
                    }
                    try {
                        user.setFullName(rs.getString("full_name"));
                    } catch (SQLException e) {
                        user.setFullName(null);
                    }

                    results.add(clazz.cast(user));
                } else if (clazz == Product.class) {
                    Product product = new Product();
                    Object idObj = rs.getObject("id");
                    product.setId(idObj != null ? idObj.toString() : null);
                    product.setName(rs.getString("name"));
                    product.setDescription(rs.getString("description"));
                    product.setPrice(rs.getDouble("price"));
                    product.setImageData(rs.getBytes("image_data"));
                    product.setImageName(rs.getString("image_name"));
                    product.setImageContentType(rs.getString("image_content_type"));
                    Object categoryIdObj = rs.getObject("category_id");
                    if (categoryIdObj != null) {
                        product.setCategoryId(categoryIdObj.toString());
                    }
                    try {
                        product.setCategoryName(rs.getString("category_name"));
                    } catch (Exception e) {
                        product.setCategoryName(null);
                    }
                    product.setStock(rs.getInt("stock"));
                    product.setAverageRating(rs.getDouble("average_rating"));
                    product.setReviewsCount(rs.getInt("reviews_count"));
                    product.setCreatedAt(rs.getLong("created_at"));
                    product.setUpdatedAt(rs.getLong("updated_at"));
                    results.add(clazz.cast(product));
                } else if (clazz == Order.class) {
                    Order order = new Order();
                    Object idObj = rs.getObject("id");
                    order.setId(idObj != null ? idObj.toString() : null);
                    Object userIdObj = rs.getObject("user_id");
                    order.setUserId(userIdObj != null ? userIdObj.toString() : null);
                    order.setOrderDate(rs.getLong("order_date"));
                    order.setStatus(rs.getString("status"));
                    order.setTotalAmount(rs.getDouble("total_amount"));
                    order.setDeliveryAddress(rs.getString("delivery_address"));
                    order.setPhone(rs.getString("phone"));
                    results.add(clazz.cast(order));
                } else if (clazz == Review.class) {
                    Review review = new Review();
                    Object idObj = rs.getObject("id");
                    review.setId(idObj != null ? idObj.toString() : null);
                    Object productIdObj = rs.getObject("product_id");
                    if (productIdObj != null) {
                        review.setProductId(productIdObj.toString());
                    }
                    Object userIdObj = rs.getObject("user_id");
                    if (userIdObj != null) {
                        review.setUserId(userIdObj.toString());
                    }
                    review.setRating(rs.getInt("rating"));
                    review.setComment(rs.getString("comment"));
                    review.setCreatedAt(String.valueOf(rs.getLong("created_at")));
                    review.setUpdatedAt(String.valueOf(rs.getLong("updated_at")));
                    results.add(clazz.cast(review));
                } else if (clazz == WishlistItem.class) {
                    WishlistItem item = new WishlistItem();
                    Object idObj = rs.getObject("id");
                    item.setId(idObj != null ? idObj.toString() : null);
                    Object userIdObj = rs.getObject("user_id");
                    item.setUserId(userIdObj != null ? userIdObj.toString() : null);
                    Object productIdObj = rs.getObject("product_id");
                    item.setProductId(productIdObj != null ? productIdObj.toString() : null);
                    item.setAddedAt(String.valueOf(rs.getLong("added_at")));
                    results.add(clazz.cast(item));
                } else if (clazz == Category.class) {
                    Category category = new Category();
                    Object idObj = rs.getObject("id");
                    category.setId(idObj != null ? idObj.toString() : null);
                    category.setName(rs.getString("name"));
                    category.setDescription(rs.getString("description"));
                    results.add(clazz.cast(category));
                }

            }
        }
        return results;
    }

    private <T> T mapResultSetToObject(ResultSet rs, Class<T> clazz) throws SQLException {
        if (clazz == Order.class) {
            Order order = new Order();
            Object idObj = rs.getObject("id");
            order.setId(idObj != null ? idObj.toString() : null);
            Object userIdObj = rs.getObject("user_id");
            order.setUserId(userIdObj != null ? userIdObj.toString() : null);
            order.setOrderDate(rs.getLong("order_date"));
            order.setStatus(rs.getString("status"));
            order.setTotalAmount(rs.getDouble("total_amount"));
            order.setDeliveryAddress(rs.getString("delivery_address"));
            order.setPhone(rs.getString("phone"));
            return clazz.cast(order);
        } else if (clazz == Review.class) {
            Review review = new Review();
            Object idObj = rs.getObject("id");
            review.setId(idObj != null ? idObj.toString() : null);
            Object productIdObj = rs.getObject("product_id");
            if (productIdObj != null) {
                review.setProductId(productIdObj.toString());
            }
            Object userIdObj = rs.getObject("user_id");
            if (userIdObj != null) {
                review.setUserId(userIdObj.toString());
            }
            review.setRating(rs.getInt("rating"));
            review.setComment(rs.getString("comment"));
            review.setCreatedAt(String.valueOf(rs.getLong("created_at")));
            review.setUpdatedAt(String.valueOf(rs.getLong("updated_at")));
            return clazz.cast(review);
        } else if (clazz == WishlistItem.class) {
            WishlistItem item = new WishlistItem();
            Object idObj = rs.getObject("id");
            item.setId(idObj != null ? idObj.toString() : null);
            Object userIdObj = rs.getObject("user_id");
            item.setUserId(userIdObj != null ? userIdObj.toString() : null);
            Object productIdObj = rs.getObject("product_id");
            item.setProductId(productIdObj != null ? productIdObj.toString() : null);
            item.setAddedAt(String.valueOf(rs.getLong("added_at")));
            return clazz.cast(item);
        }
        return null;
    }
}