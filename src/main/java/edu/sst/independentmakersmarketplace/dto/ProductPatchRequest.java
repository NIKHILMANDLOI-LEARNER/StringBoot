package edu.sst.independentmakersmarketplace.dto;

import java.util.Set;

public class ProductPatchRequest {

    private String name;
    private boolean nameProvided;

    private String description;
    private boolean descriptionProvided;

    private Set<String> tags;
    private boolean tagsProvided;

    private Long ownerId;
    private boolean ownerIdProvided;

    public ProductPatchRequest() {
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
        this.nameProvided = true;
    }

    public boolean hasName() {
        return nameProvided;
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

    public Set<String> getTags() {
        return tags;
    }

    public void setTags(Set<String> tags) {
        this.tags = tags;
        this.tagsProvided = true;
    }

    public boolean hasTags() {
        return tagsProvided;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
        this.ownerIdProvided = true;
    }

    public boolean hasOwnerId() {
        return ownerIdProvided;
    }
}
