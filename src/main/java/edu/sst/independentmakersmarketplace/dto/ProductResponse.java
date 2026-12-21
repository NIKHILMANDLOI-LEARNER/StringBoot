package edu.sst.independentmakersmarketplace.dto;

import java.util.LinkedHashSet;
import java.util.Set;

public class ProductResponse {

    private Long id;
    private String name;
    private String description;
    private Set<String> tags;
    private Long ownerId;

    public ProductResponse() {
    }

    public ProductResponse(Long id, String name, String description, Set<String> tags, Long ownerId) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.tags = tags == null ? new LinkedHashSet<>() : new LinkedHashSet<>(tags);
        this.ownerId = ownerId;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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
        this.tags = tags == null ? new LinkedHashSet<>() : new LinkedHashSet<>(tags);
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
    }
}
