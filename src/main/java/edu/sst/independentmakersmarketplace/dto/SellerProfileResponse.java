package edu.sst.independentmakersmarketplace.dto;

import java.util.LinkedHashSet;
import java.util.Set;

public class SellerProfileResponse {

    private Long id;
    private String shopName;
    private String email;
    private String description;
    private Set<String> categories;

    public SellerProfileResponse() {
    }

    public SellerProfileResponse(Long id, String shopName, String email, String description, Set<String> categories) {
        this.id = id;
        this.shopName = shopName;
        this.email = email;
        this.description = description;
        this.categories = categories == null ? new LinkedHashSet<>() : new LinkedHashSet<>(categories);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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
        this.categories = categories == null ? new LinkedHashSet<>() : new LinkedHashSet<>(categories);
    }
}
