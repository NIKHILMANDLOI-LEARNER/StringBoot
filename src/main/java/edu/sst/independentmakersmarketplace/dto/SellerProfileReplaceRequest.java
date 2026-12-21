package edu.sst.independentmakersmarketplace.dto;

import java.util.Set;

public class SellerProfileReplaceRequest {

    private String shopName;
    private String email;
    private String description;
    private Set<String> categories;

    public SellerProfileReplaceRequest() {
    }

    public SellerProfileReplaceRequest(String shopName, String email, String description, Set<String> categories) {
        this.shopName = shopName;
        this.email = email;
        this.description = description;
        this.categories = categories;
    }

    public String getShopName() {
        return shopName;
    }

    public void setShopName(String shopName) {
        this.shopName = shopName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Set<String> getCategories() {
        return categories;
    }

    public void setCategories(Set<String> categories) {
        this.categories = categories;
    }
}
