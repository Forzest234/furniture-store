package com.example.furniturestore.models;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class Order {
    private String id;

    @SerializedName("user_id")
    private String userId;

    @SerializedName("order_date")
    private long orderDate;

    private String status;

    @SerializedName("total_amount")
    private double totalAmount;

    @SerializedName("delivery_address")
    private String deliveryAddress;

    private String phone;

    private List<CartItem> items;

    public Order() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public long getOrderDate() { return orderDate; }
    public void setOrderDate(long orderDate) { this.orderDate = orderDate; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public double getTotalAmount() { return totalAmount; }
    public void setTotalAmount(double totalAmount) { this.totalAmount = totalAmount; }

    public String getDeliveryAddress() { return deliveryAddress; }
    public void setDeliveryAddress(String deliveryAddress) { this.deliveryAddress = deliveryAddress; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public List<CartItem> getItems() { return items; }
    public void setItems(List<CartItem> items) { this.items = items; }
}