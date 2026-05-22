package com.example.furniturestore.models;

import com.google.gson.annotations.SerializedName;

public class WishlistItem {
    private String id;

    @SerializedName("user_id")
    private String userId;

    @SerializedName("product_id")
    private String productId;

    @SerializedName("added_at")
    private String addedAt;

    private Product product;

    public WishlistItem() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getProductId() { return productId; }
    public void setProductId(String productId) { this.productId = productId; }

    public String getAddedAt() { return addedAt; }
    public void setAddedAt(String addedAt) { this.addedAt = addedAt; }

    public Product getProduct() { return product; }
    public void setProduct(Product product) { this.product = product; }
}