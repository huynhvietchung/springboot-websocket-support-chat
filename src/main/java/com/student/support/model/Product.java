package com.student.support.model;

/**
 * Represents a product sold in the TechZone e-commerce storefront.
 */
public class Product {

    private String id;
    private String name;
    private String category;
    private long price;
    private String badge;
    private String description;
    private String icon;

    public Product() {
    }

    public Product(String id, String name, String category, long price, String badge, String description, String icon) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.price = price;
        this.badge = badge;
        this.description = description;
        this.icon = icon;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public long getPrice() {
        return price;
    }

    public void setPrice(long price) {
        this.price = price;
    }

    public String getBadge() {
        return badge;
    }

    public void setBadge(String badge) {
        this.badge = badge;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getIcon() {
        return icon;
    }

    public void setIcon(String icon) {
        this.icon = icon;
    }
}
