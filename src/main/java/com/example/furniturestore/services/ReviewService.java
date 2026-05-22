package com.example.furniturestore.services;

import com.example.furniturestore.models.Product;
import com.example.furniturestore.models.Review;
import com.example.furniturestore.models.User;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class ReviewService {
    private final DatabaseService databaseService;
    private final ProductService productService;

    public ReviewService() {
        this.databaseService = DatabaseService.getInstance();
        this.productService = new ProductService();
    }

    public Review addReview(String productId, String userId, int rating, String comment) throws SQLException, IOException {
        List<Review> existing = databaseService.selectWithFilter(
                "reviews",
                "product_id=eq." + productId + "&user_id=eq." + userId,
                Review.class
        );

        if (!existing.isEmpty()) {
            return updateReview(existing.getFirst().getId(), rating, comment);
        }

        Map<String, Object> reviewData = new HashMap<>();
        reviewData.put("id", UUID.randomUUID());
        reviewData.put("product_id", UUID.fromString(productId));
        reviewData.put("user_id", UUID.fromString(userId));
        reviewData.put("rating", rating);
        reviewData.put("comment", comment);
        reviewData.put("created_at", System.currentTimeMillis());

        Review created = databaseService.insert("reviews", reviewData, Review.class);

        if (created != null) {
            updateProductRating(productId);
        }

        return created;
    }

    public Review updateReview(String reviewId, int rating, String comment) throws SQLException, IOException {
        Map<String, Object> updates = new HashMap<>();
        updates.put("rating", rating);
        updates.put("comment", comment);
        updates.put("updated_at", System.currentTimeMillis());

        Review updated = databaseService.update("reviews", reviewId, updates, Review.class);
        if (updated != null) {
            // fix: обновление рейтинга после редактирования отзыва
            updateProductRating(updated.getProductId());
        }
        return updated;
    }

    public boolean deleteReview(String reviewId) throws SQLException {
        List<Review> reviews = databaseService.selectWithFilter("reviews", "id=eq." + reviewId, Review.class);
        if (!reviews.isEmpty()) {
            String productId = reviews.getFirst().getProductId();
            boolean deleted = databaseService.delete("reviews", reviewId);
            if (deleted) {
                updateProductRating(productId);
            }
            return deleted;
        }
        return false;
    }

    public List<Review> getProductReviews(String productId) throws SQLException {
        List<Review> reviews = databaseService.selectWithFilter(
                "reviews",
                "product_id=eq." + productId,
                Review.class
        );

        for (Review review : reviews) {
            try {
                List<User> users = databaseService.selectWithFilter(
                        "users",
                        "id=eq." + review.getUserId(),
                        User.class
                );
                if (users != null && !users.isEmpty()) {
                    review.setUser(users.getFirst());
                } else {
                    User anonymous = new User();
                    anonymous.setUsername("Пользователь");
                    review.setUser(anonymous);
                }
            } catch (SQLException e) {
                User anonymous = new User();
                anonymous.setUsername("Пользователь");
                review.setUser(anonymous);
            }
        }

        return reviews;
    }

    public Review getUserReviewForProduct(String productId, String userId) throws SQLException {
        List<Review> reviews = databaseService.selectWithFilter(
                "reviews",
                "product_id=eq." + productId + "&user_id=eq." + userId,
                Review.class
        );
        return reviews.isEmpty() ? null : reviews.getFirst();
    }

    private void updateProductRating(String productId) throws SQLException {
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;

        try {
            conn = com.example.furniturestore.config.DatabaseConfig.getConnection();

            String selectSql = "SELECT AVG(rating) as avg_rating, COUNT(*) as review_count FROM reviews WHERE product_id = ?";
            pstmt = conn.prepareStatement(selectSql);
            pstmt.setObject(1, java.util.UUID.fromString(productId));
            rs = pstmt.executeQuery();

            double avgRating = 0;
            int reviewCount = 0;

            if (rs.next()) {
                avgRating = rs.getDouble("avg_rating");
                reviewCount = rs.getInt("review_count");
            }
            rs.close();
            pstmt.close();

            String updateSql = "UPDATE products SET average_rating = ?, reviews_count = ?, updated_at = ? WHERE id = ?";
            pstmt = conn.prepareStatement(updateSql);
            pstmt.setDouble(1, avgRating);
            pstmt.setInt(2, reviewCount);
            pstmt.setLong(3, System.currentTimeMillis());
            pstmt.setObject(4, java.util.UUID.fromString(productId));

            int updated = pstmt.executeUpdate();
            System.out.println("Updated product " + productId + ": rating=" + avgRating + ", count=" + reviewCount + ", rows updated=" + updated);

        } catch (SQLException e) {
            System.err.println("Error updating product rating: " + e.getMessage());
            e.printStackTrace();
            throw e;
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException e) {}
            if (pstmt != null) try { pstmt.close(); } catch (SQLException e) {}
        }
    }
}