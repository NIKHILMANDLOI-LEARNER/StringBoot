package edu.sst.independentmakersmarketplace.dto;

import java.util.Set;

public class ProductReplaceRequest {

    private String name;
    private String description;
    private Set<String> tags;
    private Long ownerId;

    public ProductReplaceRequest() {
    }

    public ProductReplaceRequest(String name, String description, Set<String> tags, Long ownerId) {
        this.name = name;
        this.description = description;
        this.tags = tags;
        this.ownerId = ownerId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Set<String> getTags() {
        return tags;
    }

    public void setTags(Set<String> tags) {
        this.tags = tags;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
    }
}
