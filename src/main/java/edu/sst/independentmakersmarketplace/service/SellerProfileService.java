package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.SellerProfileCreateRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfilePatchRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileResponse;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class SellerProfileService {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    private final SellerProfileRepository sellerProfileRepository;

    public SellerProfileService(SellerProfileRepository sellerProfileRepository) {
        this.sellerProfileRepository = sellerProfileRepository;
    }

    @Transactional
    public SellerProfileResponse create(SellerProfileCreateRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required");
        }
        String shopName = requireNonBlank(request.getShopName(), "shopName");
        String email = requireValidEmail(request.getEmail());
        String description = normalizeOptionalText(request.getDescription());
        Set<String> categories = request.getCategories() == null
                ? new LinkedHashSet<>()
                : normalizeTags(request.getCategories(), "categories");

        ensureEmailAvailable(email, null);

        SellerProfile profile = new SellerProfile(shopName, email, description, categories);
        return toResponse(saveWithConflictCheck(profile));
    }

    @Transactional(readOnly = true)
    public List<SellerProfileResponse> findAll() {
        return sellerProfileRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public SellerProfileResponse findById(Long id) {
        requirePositiveId(id, "id");
        return toResponse(getProfileOrThrow(id));
    }

    @Transactional
    public SellerProfileResponse replace(Long id, SellerProfileReplaceRequest request) {
        requirePositiveId(id, "id");
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required");
        }
        SellerProfile profile = getProfileOrThrow(id);

        String shopName = requireNonBlank(request.getShopName(), "shopName");
        String email = requireValidEmail(request.getEmail());
        String description = normalizeOptionalText(request.getDescription());
        if (request.getCategories() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "categories is required for PUT");
        }
        Set<String> categories = normalizeTags(request.getCategories(), "categories");

        ensureEmailAvailable(email, profile.getId());

        profile.setShopName(shopName);
        profile.setEmail(email);
        profile.setDescription(description);
        profile.setCategories(categories);

        return toResponse(saveWithConflictCheck(profile));
    }

    @Transactional
    public SellerProfileResponse patch(Long id, SellerProfilePatchRequest request) {
        requirePositiveId(id, "id");
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required");
        }
        SellerProfile profile = getProfileOrThrow(id);

        if (request.hasShopName()) {
            profile.setShopName(requireNonBlank(request.getShopName(), "shopName"));
        }
        if (request.hasEmail()) {
            String email = requireValidEmail(request.getEmail());
            ensureEmailAvailable(email, profile.getId());
            profile.setEmail(email);
        }
        if (request.hasDescription()) {
            profile.setDescription(normalizeOptionalText(request.getDescription()));
        }
        if (request.hasCategories()) {
            if (request.getCategories() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "categories cannot be null");
            }
            profile.setCategories(normalizeTags(request.getCategories(), "categories"));
        }

        return toResponse(saveWithConflictCheck(profile));
    }

    @Transactional(readOnly = true)
    public List<SellerProfileResponse> searchByTag(String tag) {
        String normalizedTag = requireNonBlank(tag, "tag");
        return sellerProfileRepository.findDistinctByTag(normalizedTag).stream()
                .map(this::toResponse)
                .toList();
    }

    private SellerProfile getProfileOrThrow(Long id) {
        return sellerProfileRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Seller profile not found with id: " + id));
    }

    private void ensureEmailAvailable(String email, Long currentId) {
        Optional<SellerProfile> existing = sellerProfileRepository.findByEmailIgnoreCase(email);
        if (existing.isPresent() && !existing.get().getId().equals(currentId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Contact email is already registered: " + email);
        }
    }

    private SellerProfile saveWithConflictCheck(SellerProfile profile) {
        try {
            return sellerProfileRepository.saveAndFlush(profile);
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Contact email is already registered: " + profile.getEmail(), ex);
        }
    }

    private void requirePositiveId(Long id, String fieldName) {
        if (id == null || id <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, fieldName + " must be a positive number");
        }
    }

    private String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, fieldName + " must not be null or blank");
        }
        return value.trim();
    }

    private String requireValidEmail(String email) {
        String trimmed = requireNonBlank(email, "email");
        if (!EMAIL_PATTERN.matcher(trimmed).matches()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "email must be a valid email address");
        }
        return trimmed;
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

    private SellerProfileResponse toResponse(SellerProfile profile) {
        return new SellerProfileResponse(
                profile.getId(),
                profile.getShopName(),
                profile.getEmail(),
                profile.getDescription(),
                new LinkedHashSet<>(profile.getCategories())
        );
    }
}
