package com.example.smarttaskmanager.model;

/**
 * Represents a task category (either built-in default or user-created custom).
 */
public class Category {
    private long categoryId;
    private String categoryName;
    private boolean isDefault;

    public Category() {
    }

    public Category(long categoryId, String categoryName, boolean isDefault) {
        this.categoryId = categoryId;
        this.categoryName = categoryName;
        this.isDefault = isDefault;
    }

    public long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(long categoryId) {
        this.categoryId = categoryId;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public boolean isDefault() {
        return isDefault;
    }

    public void setDefault(boolean aDefault) {
        isDefault = aDefault;
    }

    @Override
    public String toString() {
        return categoryName != null ? categoryName : "";
    }
}
