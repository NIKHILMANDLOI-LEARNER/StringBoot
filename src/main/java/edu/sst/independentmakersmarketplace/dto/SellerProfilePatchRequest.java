package edu.sst.independentmakersmarketplace.dto;

import java.util.Set;

public class SellerProfilePatchRequest {

    private String shopName;
    private boolean shopNameProvided;

    private String email;
    private boolean emailProvided;

    private String description;
    private boolean descriptionProvided;

    private Set<String> categories;
    private boolean categoriesProvided;

    public SellerProfilePatchRequest() {
    }

    public String getShopName() {
        return shopName;
    }

    public void setShopName(String shopName) {
        this.shopName = shopName;
        this.shopNameProvided = true;
    }

    public boolean hasShopName() {
        return shopNameProvided;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
        this.emailProvided = true;
    }

    public boolean hasEmail() {
        return emailProvided;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
        this.descriptionProvided = true;
    }

    public boolean hasDescription() {
        return descriptionProvided;
    }

    public Set<String> getCategories() {
        return categories;
    }

    public void setCategories(Set<String> categories) {
        this.categories = categories;
        this.categoriesProvided = true;
    }

    public boolean hasCategories() {
        return categoriesProvided;
    }
}
