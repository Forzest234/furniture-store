package com.example.furniturestore.models;

public class SearchFilters {
    private String query;
    private String category;
    private Double minPrice;
    private Double maxPrice;
    private Boolean inStock;

    public String getQuery() { return query; }
    public void setQuery(String query) { this.query = query; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public Double getMinPrice() { return minPrice; }
    public void setMinPrice(Double minPrice) { this.minPrice = minPrice; }

    public Double getMaxPrice() { return maxPrice; }
    public void setMaxPrice(Double maxPrice) { this.maxPrice = maxPrice; }

    public Boolean getInStock() { return inStock; }
    public void setInStock(Boolean inStock) { this.inStock = inStock; }

    public boolean hasFilters() {
        return query != null || category != null || minPrice != null || maxPrice != null || inStock != null;
    }
}