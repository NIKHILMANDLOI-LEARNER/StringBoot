package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.ProductCreateRequest;
import edu.sst.independentmakersmarketplace.dto.ProductPatchRequest;
import edu.sst.independentmakersmarketplace.dto.ProductReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.ProductResponse;
import edu.sst.independentmakersmarketplace.entity.Product;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.repository.ProductRepository;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final SellerProfileRepository sellerProfileRepository;

    public ProductService(ProductRepository productRepository, SellerProfileRepository sellerProfileRepository) {
        this.productRepository = productRepository;
        this.sellerProfileRepository = sellerProfileRepository;
    }

    @Transactional
    public ProductResponse create(ProductCreateRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required");
        }
        String name = requireNonBlank(request.getName(), "name");
        String description = normalizeOptionalText(request.getDescription());
        Set<String> tags = request.getTags() == null
                ? new LinkedHashSet<>()
                : normalizeTags(request.getTags(), "tags");
        Long ownerId = requirePositiveId(request.getOwnerId(), "ownerId");
        SellerProfile owner = getOwnerOrThrow(ownerId);

        Product product = new Product(name, description, tags, owner);
        return toResponse(productRepository.save(product));
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> findAll() {
        return productRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProductResponse findById(Long id) {
        requirePositiveId(id, "id");
        return toResponse(getProductOrThrow(id));
    }

    @Transactional
    public ProductResponse replace(Long id, ProductReplaceRequest request) {
        requirePositiveId(id, "id");
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required");
        }
        Product product = getProductOrThrow(id);

        String name = requireNonBlank(request.getName(), "name");
        String description = normalizeOptionalText(request.getDescription());
        if (request.getTags() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "tags is required for PUT");
        }
        Set<String> tags = normalizeTags(request.getTags(), "tags");
        Long ownerId = requirePositiveId(request.getOwnerId(), "ownerId");
        SellerProfile owner = getOwnerOrThrow(ownerId);

        product.setName(name);
        product.setDescription(description);
        product.setTags(tags);
        product.setOwner(owner);

        return toResponse(productRepository.save(product));
    }

    @Transactional
    public ProductResponse patch(Long id, ProductPatchRequest request) {
        requirePositiveId(id, "id");
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required");
        }
        Product product = getProductOrThrow(id);

        if (request.hasName()) {
            product.setName(requireNonBlank(request.getName(), "name"));
        }
        if (request.hasDescription()) {
            product.setDescription(normalizeOptionalText(request.getDescription()));
        }
        if (request.hasTags()) {
            if (request.getTags() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "tags cannot be null");
            }
            product.setTags(normalizeTags(request.getTags(), "tags"));
        }
        if (request.hasOwnerId()) {
            Long ownerId = requirePositiveId(request.getOwnerId(), "ownerId");
            product.setOwner(getOwnerOrThrow(ownerId));
        }

        return toResponse(productRepository.save(product));
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> searchByTag(String tag) {
        String normalizedTag = requireNonBlank(tag, "tag");
        return productRepository.findDistinctByTag(normalizedTag).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> findByOwnerId(Long ownerId) {
        requirePositiveId(ownerId, "ownerId");
        getOwnerOrThrow(ownerId);
        return productRepository.findByOwner_Id(ownerId).stream()
                .map(this::toResponse)
                .toList();
    }

    private Product getProductOrThrow(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Product listing not found with id: " + id));
    }

    private SellerProfile getOwnerOrThrow(Long ownerId) {
        return sellerProfileRepository.findById(ownerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Seller profile (owner) not found with id: " + ownerId));
    }

    private Long requirePositiveId(Long id, String fieldName) {
        if (id == null || id <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, fieldName + " must be a positive number");
        }
        return id;
    }

    private String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, fieldName + " must not be null or blank");
        }
        return value.trim();
    }

    private String normalizeOptionalText(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private Set<String> normalizeTags(Set<String> rawTags, String fieldName) {
        Set<String> normalized = new LinkedHashSet<>();
        Set<String> seenLower = new HashSet<>();
        for (String tag : rawTags) {
            String trimmed = requireNonBlank(tag, fieldName + " entry");
            String lower = trimmed.toLowerCase(Locale.ROOT);
            if (seenLower.add(lower)) {
                normalized.add(trimmed);
            }
        }
        return normalized;
    }

    private ProductResponse toResponse(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getDescription(),
                new LinkedHashSet<>(product.getTags()),
                product.getOwner().getId()
        );
    }
}
