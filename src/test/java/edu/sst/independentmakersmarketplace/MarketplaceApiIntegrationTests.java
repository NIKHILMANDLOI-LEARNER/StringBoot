package edu.sst.independentmakersmarketplace;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import edu.sst.independentmakersmarketplace.repository.ProductRepository;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class MarketplaceApiIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private SellerProfileRepository sellerProfileRepository;

    @BeforeEach
    void cleanDatabase() {
        productRepository.deleteAll();
        sellerProfileRepository.deleteAll();
    }

    @Test
    void emptyListsAndSearchesReturnEmptyArrays() throws Exception {
        mockMvc.perform(get("/api/profiles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(get("/api/profiles/search").param("tag", "ceramics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(get("/api/listings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(get("/api/listings/search").param("tag", "drinkware"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void sampleWalkthroughAndTagSearchWorkEndToEnd() throws Exception {
        Long profileId = createProfile(
                "Clay Studio",
                "clay@example.test",
                "Makes ceramic kitchenware",
                "[\"ceramics\", \"CERAMICS\"]"
        );

        Long productId = createListing(
                "Glazed tea mug",
                "Handmade blue stoneware mug",
                "[\"drinkware\", \"stoneware\"]",
                profileId
        );

        mockMvc.perform(get("/api/profiles/{id}", profileId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(profileId))
                .andExpect(jsonPath("$.shopName").value("Clay Studio"))
                .andExpect(jsonPath("$.email").value("clay@example.test"))
                .andExpect(jsonPath("$.description").value("Makes ceramic kitchenware"))
                .andExpect(jsonPath("$.categories.length()").value(1))
                .andExpect(jsonPath("$.categories[0]").value("ceramics"));

        mockMvc.perform(get("/api/listings/{id}", productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(productId))
                .andExpect(jsonPath("$.name").value("Glazed tea mug"))
                .andExpect(jsonPath("$.description").value("Handmade blue stoneware mug"))
                .andExpect(jsonPath("$.ownerId").value(profileId))
                .andExpect(jsonPath("$.tags.length()").value(2));

        // Mixed-case exact tag match
        mockMvc.perform(get("/api/profiles/search").param("tag", "CeRaMiCs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(profileId));

        mockMvc.perform(get("/api/listings/search").param("tag", "DRINKWARE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(productId));

        // Partial tag must not match
        mockMvc.perform(get("/api/profiles/search").param("tag", "ceramic"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(get("/api/listings/search").param("tag", "drink"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        // Lookup by owner
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", profileId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(productId));

        // Existing owner with zero listings returns empty array
        Long emptyOwnerId = createProfile(
                "Paper Press",
                "paper@example.test",
                "Letterpress prints",
                "[\"stationery\"]"
        );
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", emptyOwnerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        // Unknown owner returns 404
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", 99999))
                .andExpect(status().isNotFound());
    }

    @Test
    void profilePutAndPatchPreserveIdsAndHandleExplicitNull() throws Exception {
        Long profileId = createProfile(
                "Clay Studio",
                "clay@example.test",
                "Makes ceramic kitchenware",
                "[\"ceramics\"]"
        );

        // PATCH single field preserves remaining fields
        mockMvc.perform(patch("/api/profiles/{id}", profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"Small-batch stoneware studio\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(profileId))
                .andExpect(jsonPath("$.shopName").value("Clay Studio"))
                .andExpect(jsonPath("$.email").value("clay@example.test"))
                .andExpect(jsonPath("$.description").value("Small-batch stoneware studio"))
                .andExpect(jsonPath("$.categories[0]").value("ceramics"));

        // Explicit null on optional description clears it
        mockMvc.perform(patch("/api/profiles/{id}", profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":null}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").isEmpty())
                .andExpect(jsonPath("$.shopName").value("Clay Studio"));

        // Explicit null on required field returns 400
        mockMvc.perform(patch("/api/profiles/{id}", profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"shopName\":null}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/profiles/{id}", profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":null}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/profiles/{id}", profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"categories\":null}"))
                .andExpect(status().isBadRequest());

        // PUT replaces full editable state, preserves ID, allows same email with different case
        mockMvc.perform(put("/api/profiles/{id}", profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "shopName": "Clay Studio Collective",
                                  "email": "CLAY@example.test",
                                  "description": "Wheel-thrown tableware",
                                  "categories": ["pottery", "tableware"]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(profileId))
                .andExpect(jsonPath("$.shopName").value("Clay Studio Collective"))
                .andExpect(jsonPath("$.email").value("CLAY@example.test"))
                .andExpect(jsonPath("$.description").value("Wheel-thrown tableware"))
                .andExpect(jsonPath("$.categories.length()").value(2));

        // PUT missing required categories returns 400
        mockMvc.perform(put("/api/profiles/{id}", profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "shopName": "Clay Studio Collective",
                                  "email": "clay@example.test",
                                  "description": "Wheel-thrown tableware"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void productPutAndPatchPreserveIdsAndHandleExplicitNull() throws Exception {
        Long ownerOne = createProfile("Clay Studio", "clay@example.test", "Ceramics", "[\"ceramics\"]");
        Long ownerTwo = createProfile("Kiln Works", "kiln@example.test", "Stoneware", "[\"stoneware\"]");
        Long productId = createListing("Glazed tea mug", "Handmade blue stoneware mug", "[\"drinkware\"]", ownerOne);

        // PATCH single field preserves rest
        mockMvc.perform(patch("/api/listings/{id}", productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Cobalt glazed tea mug\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(productId))
                .andExpect(jsonPath("$.name").value("Cobalt glazed tea mug"))
                .andExpect(jsonPath("$.description").value("Handmade blue stoneware mug"))
                .andExpect(jsonPath("$.tags[0]").value("drinkware"))
                .andExpect(jsonPath("$.ownerId").value(ownerOne));

        // Explicit null on optional description clears it
        mockMvc.perform(patch("/api/listings/{id}", productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":null}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").isEmpty());

        // Explicit null on required fields returns 400
        mockMvc.perform(patch("/api/listings/{id}", productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":null}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/listings/{id}", productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tags\":null}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/listings/{id}", productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ownerId\":null}"))
                .andExpect(status().isBadRequest());

        // PATCH ownerId to unknown owner returns 404
        mockMvc.perform(patch("/api/listings/{id}", productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ownerId\":99999}"))
                .andExpect(status().isNotFound());

        // PUT replaces full editable state and transfers owner
        mockMvc.perform(put("/api/listings/{id}", productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Speckled mug",
                                  "description": "Matte speckled glaze",
                                  "tags": ["mugs", "gifts"],
                                  "ownerId": %d
                                }
                                """.formatted(ownerTwo)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(productId))
                .andExpect(jsonPath("$.name").value("Speckled mug"))
                .andExpect(jsonPath("$.description").value("Matte speckled glaze"))
                .andExpect(jsonPath("$.tags.length()").value(2))
                .andExpect(jsonPath("$.ownerId").value(ownerTwo));
    }

    @Test
    void duplicateEmailsValidationErrorsAndMissingRecordsReturnExpectedStatuses() throws Exception {
        Long firstId = createProfile("Clay Studio", "clay@example.test", "Ceramics", "[\"ceramics\"]");
        Long secondId = createProfile("Loom Co", "loom@example.test", "Textiles", "[\"weaving\"]");

        // Duplicate email (mixed case) on POST -> 409
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "shopName": "Another Clay",
                                  "email": "CLAY@EXAMPLE.TEST",
                                  "description": "Copycat",
                                  "categories": ["ceramics"]
                                }
                                """))
                .andExpect(status().isConflict());

        // Duplicate email on PUT -> 409
        mockMvc.perform(put("/api/profiles/{id}", secondId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "shopName": "Loom Co",
                                  "email": "CLAY@example.test",
                                  "description": "Textiles",
                                  "categories": ["weaving"]
                                }
                                """))
                .andExpect(status().isConflict());

        // Duplicate email on PATCH -> 409
        mockMvc.perform(patch("/api/profiles/{id}", secondId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"CLAY@example.test\"}"))
                .andExpect(status().isConflict());

        // Invalid inputs -> 400
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"shopName\":\" \",\"email\":\"bad-email\",\"categories\":[\" \"]}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Mug\",\"tags\":[\"drinkware\"]}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/profiles/search").param("tag", "   "))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/listings/search").param("tag", ""))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/profiles/{id}", 0))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/listings/{id}", -5))
                .andExpect(status().isBadRequest());

        // Missing records -> 404
        mockMvc.perform(get("/api/profiles/{id}", 99999))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/listings/{id}", 99999))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Orphan Mug\",\"tags\":[\"drinkware\"],\"ownerId\":99999}"))
                .andExpect(status().isNotFound());

        // Verify original profile remained intact after failed requests
        mockMvc.perform(get("/api/profiles/{id}", firstId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shopName").value("Clay Studio"));
    }

    private Long createProfile(String shopName, String email, String description, String categoriesJson)
            throws Exception {
        String body = """
                {
                  "shopName": "%s",
                  "email": "%s",
                  "description": "%s",
                  "categories": %s
                }
                """.formatted(shopName, email, description, categoriesJson);

        MvcResult result = mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andReturn();

        Number id = JsonPath.read(result.getResponse().getContentAsString(), "$.id");
        return id.longValue();
    }

    private Long createListing(String name, String description, String tagsJson, Long ownerId) throws Exception {
        String body = """
                {
                  "name": "%s",
                  "description": "%s",
                  "tags": %s,
                  "ownerId": %d
                }
                """.formatted(name, description, tagsJson, ownerId);

        MvcResult result = mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andReturn();

        Number id = JsonPath.read(result.getResponse().getContentAsString(), "$.id");
        return id.longValue();
    }
}
