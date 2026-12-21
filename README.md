# Independent Makers Marketplace (Spring Boot Lab 02)

A Spring Boot REST API managing a directory of independent maker **Seller Profiles** and a catalog of their **Product** listings, backed by JPA/Hibernate and a persistent relational database.

- **Application name:** `Independent Makers Marketplace`
- **Base package:** `edu.sst.independentmakersmarketplace`
- **Entry point:** `edu.sst.independentmakersmarketplace.IndependentMakersMarketplaceApplication`
- **Stack:** Spring Boot 4.2.0, Spring Web MVC, Spring Data JPA, Hibernate 7.4, H2 Database (Java 17 target)

## Setup & Database Instructions

### Prerequisites
- Java 17 or newer (verified with OpenJDK 27 targeting `--release 17`)
- Maven (or use the included `./mvnw` wrapper)

### Run the Application
```bash
./mvnw spring-boot:run
```
Or build and run the executable JAR:
```bash
./mvnw -DskipTests package
java -jar target/home_made-0.0.1-SNAPSHOT.jar
```
The server starts on `http://localhost:8080` by default (override with `--server.port=<port>`).

### Relational Database Configuration
The application connects to a **file-based H2 relational database** so records persist across application restarts without requiring an external database server:

```properties
spring.datasource.url=jdbc:h2:file:./data/independent-makers-marketplace;DB_CLOSE_ON_EXIT=FALSE
spring.datasource.driverClassName=org.h2.Driver
spring.datasource.username=sa
spring.datasource.password=
spring.jpa.hibernate.ddl-auto=update
spring.jpa.open-in-view=false
```

- Database files are created under `./data/` (ignored by `.gitignore`).
- Automated tests use an isolated in-memory H2 database configured in `src/test/resources/application.properties` (`create-drop`).
- Database schema tables:
  - `seller_profiles` (`id`, `shop_name`, `email` UNIQUE, `description`)
  - `seller_profile_categories` (`seller_profile_id` FK, `category`)
  - `products` (`id`, `name`, `description`, `owner_id` FK → `seller_profiles.id`)
  - `product_tags` (`product_id` FK, `tag`)

### Run Automated Tests
```bash
./mvnw test
```

## Module Overview

| Layer | SellerProfile | Product |
| --- | --- | --- |
| Entity | `entity.SellerProfile` | `entity.Product` |
| Repository | `repository.SellerProfileRepository` (`findByEmailIgnoreCase`, `findDistinctByTag`) | `repository.ProductRepository` (`findDistinctByTag`, `findByOwner_Id`) |
| DTOs | `SellerProfileCreateRequest`, `SellerProfileReplaceRequest`, `SellerProfilePatchRequest`, `SellerProfileResponse` | `ProductCreateRequest`, `ProductReplaceRequest`, `ProductPatchRequest`, `ProductResponse` |
| Service | `service.SellerProfileService` | `service.ProductService` |
| Controller | `controller.SellerProfileController` (`/api/profiles`) | `controller.ProductController` (`/api/listings`) |

Entities remain inside the persistence and service layers. Controllers accept request DTOs for writes and return response DTOs for all successful reads and writes.

## API Endpoints & Examples

### Status Codes
- `201 Created` — successful `POST` creation (includes `Location` header)
- `200 OK` — successful `GET`, `PUT`, `PATCH` (empty list/search returns `[]`)
- `400 Bad Request` — invalid input (blank required fields, invalid email, blank tag entry, non-positive ID, missing required fields on `PUT`, explicit `null` on required fields in `PATCH`, blank search tag)
- `404 Not Found` — missing seller profile, missing product listing, or unknown owner
- `409 Conflict` — duplicate contact email (case-insensitive check)

Errors are returned via Spring's `ResponseStatusException` (no global error handler is included, per lab scope).

### SellerProfile Endpoints (`/api/profiles`)

| Method | Path | Service / Controller Method | Status |
| --- | --- | --- | --- |
| `POST` | `/api/profiles` | `create` | `201` |
| `GET` | `/api/profiles` | `findAll` | `200` |
| `GET` | `/api/profiles/{id}` | `findById` | `200` |
| `PUT` | `/api/profiles/{id}` | `replace` | `200` |
| `PATCH` | `/api/profiles/{id}` | `patch` | `200` |
| `GET` | `/api/profiles/search?tag=...` | `searchByTag` | `200` |

Create profile:
```bash
curl -X POST http://localhost:8080/api/profiles \
  -H "Content-Type: application/json" \
  -d '{
    "shopName": "Clay Studio",
    "email": "clay@example.test",
    "description": "Makes ceramic kitchenware",
    "categories": ["ceramics"]
  }'
```
Response (`201 Created`):
```json
{
  "id": 1,
  "shopName": "Clay Studio",
  "email": "clay@example.test",
  "description": "Makes ceramic kitchenware",
  "categories": ["ceramics"]
}
```

### Product Endpoints (`/api/listings`)

| Method | Path | Service / Controller Method | Status |
| --- | --- | --- | --- |
| `POST` | `/api/listings` | `create` | `201` |
| `GET` | `/api/listings` | `findAll` | `200` |
| `GET` | `/api/listings/{id}` | `findById` | `200` |
| `PUT` | `/api/listings/{id}` | `replace` | `200` |
| `PATCH` | `/api/listings/{id}` | `patch` | `200` |
| `GET` | `/api/listings/search?tag=...` | `searchByTag` | `200` |
| `GET` | `/api/listings/by-owner/{ownerId}` | `findByOwnerId` | `200` |

Create listing:
```bash
curl -X POST http://localhost:8080/api/listings \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Glazed tea mug",
    "description": "Handmade blue stoneware mug",
    "tags": ["drinkware"],
    "ownerId": 1
  }'
```
Response (`201 Created`):
```json
{
  "id": 1,
  "name": "Glazed tea mug",
  "description": "Handmade blue stoneware mug",
  "tags": ["drinkware"],
  "ownerId": 1
}
```

Mixed-case exact tag search and owner lookup:
```bash
curl "http://localhost:8080/api/profiles/search?tag=CeRaMiCs"
curl "http://localhost:8080/api/listings/search?tag=DRINKWARE"
curl http://localhost:8080/api/listings/by-owner/1
```

## DTO Design & Explicit `null` Handling

Separate DTOs are used for create, replace, patch, and response operations on both modules:

- **`CreateRequest`**: Accepts initial values (`description` optional; `categories`/`tags` default to empty set if omitted; blank/null tag elements rejected with `400`).
- **`ReplaceRequest` (`PUT`)**: Replaces the full editable state while preserving the generated `id`. Required fields (`shopName`, `email`, `categories` for profiles; `name`, `tags`, `ownerId` for listings) must be supplied (`null` returns `400`). Sending `description: null` clears the description.
- **`PatchRequest` (`PATCH`)**: Tracks whether each JSON key was actually present via boolean flags set inside each setter (`hasShopName()`, `hasEmail()`, `hasDescription()`, `hasCategories()`, `hasName()`, `hasTags()`, `hasOwnerId()`). This distinguishes omitted fields from explicit `null`:
  - **Omitted field:** Existing stored value is preserved unchanged.
  - **Explicit `null` on optional `description`:** Clears `description` to `null`.
  - **Explicit `null` on required fields** (`shopName`, `email`, `categories`, `name`, `tags`, `ownerId`): Rejected with `400 Bad Request`.
- **`Response`**: Exposes flat DTO fields (`ownerId` instead of nested `SellerProfile` entity) so entities never leak out of the service layer.

### Additional Design Decisions
- **Tag search JPQL:** Both `findDistinctByTag` queries use bound parameters with `SELECT DISTINCT ... WHERE LOWER(t) = LOWER(:tag)` so searches match a **complete** tag case-insensitively and return each matching record once.
- **Tag deduplication:** Tags/categories are trimmed and deduplicated case-insensitively while preserving the first occurrence's casing.
- **Owner validation:** `ProductService.findByOwnerId` checks that the `SellerProfile` exists (`findById`) before calling `productRepository.findByOwner_Id(ownerId)`. Unknown owners return `404`; existing owners with no listings return `[]`.
- **Email uniqueness:** Checked case-insensitively via `SellerProfileRepository.findByEmailIgnoreCase` (allowing a profile to keep its own email with changed casing on `PUT`/`PATCH`), reinforced by a unique column constraint.

## Postman Collection

Import [`postman/independent-makers-marketplace.postman_collection.json`](postman/independent-makers-marketplace.postman_collection.json) into Postman. It includes requests for both modules, the sample walkthrough, mixed-case/partial tag searches, `PUT`/`PATCH` updates, explicit `null` checks, and `400`/`404`/`409` error cases.

## Verification Results

### 1. Automated Integration Tests (`./mvnw test`)
All **6 tests** passed (`BUILD SUCCESS`):
- `IndependentMakersMarketplaceApplicationTests.contextLoads` — Spring context & JPA bootstrapping
- `MarketplaceApiIntegrationTests.emptyListsAndSearchesReturnEmptyArrays` — empty `[]` responses
- `MarketplaceApiIntegrationTests.sampleWalkthroughAndTagSearchWorkEndToEnd` — create `Clay Studio` & `Glazed tea mug`, mixed-case exact tag match, partial tag non-match, owner lookup, empty owner listings, unknown owner `404`
- `MarketplaceApiIntegrationTests.profilePutAndPatchPreserveIdsAndHandleExplicitNull` — `PATCH` preserves untouched fields, explicit `null` clears optional `description` and returns `400` for required fields, `PUT` preserves ID and validates required `categories`
- `MarketplaceApiIntegrationTests.productPutAndPatchPreserveIdsAndHandleExplicitNull` — `PATCH` preserves untouched fields, explicit `null` handling, unknown owner `404`, `PUT` owner transfer
- `MarketplaceApiIntegrationTests.duplicateEmailsValidationErrorsAndMissingRecordsReturnExpectedStatuses` — `409` duplicate email on `POST`/`PUT`/`PATCH`, `400` validation failures, `404` missing records/owners

### 2. Live API & Restart Persistence Verification
Executed against the packaged JAR with the file-based H2 database (`./data/independent-makers-marketplace`):

| Step | Request | Result |
| --- | --- | --- |
| Create profile | `POST /api/profiles` (`Clay Studio`, `clay@example.test`, `["ceramics"]`) | `201 Created`, `Location: .../api/profiles/1`, DTO returned |
| Create listing | `POST /api/listings` (`Glazed tea mug`, `["drinkware"]`, `ownerId: 1`) | `201 Created`, `Location: .../api/listings/1`, DTO returned |
| Mixed-case search | `GET /api/profiles/search?tag=CeRaMiCs` | `200 OK`, returns Clay Studio |
| Mixed-case search | `GET /api/listings/search?tag=DRINKWARE` | `200 OK`, returns Glazed tea mug |
| Partial tag search | `GET /api/profiles/search?tag=ceramic` | `200 OK`, returns `[]` |
| Owner lookup | `GET /api/listings/by-owner/1` | `200 OK`, returns Glazed tea mug |
| Unknown owner | `GET /api/listings/by-owner/999` | `404 Not Found` |
| Duplicate email | `POST /api/profiles` (`CLAY@EXAMPLE.TEST`) | `409 Conflict` |
| Invalid input | `POST /api/profiles` (`shopName: ""`, `email: "not-an-email"`) | `400 Bad Request` |
| Single-field patch | `PATCH /api/profiles/1` (`{"description":"Small-batch ceramic kitchenware"}`) | `200 OK`, other fields preserved |
| Explicit null patch | `PATCH /api/profiles/1` (`{"shopName":null}`) | `400 Bad Request` |
| After full restart | `GET /api/profiles`, `GET /api/listings`, `GET /api/listings/by-owner/1` | `200 OK`, all records and patched description persisted |

## Scope Notes
Per Lab 02 instructions, prices, inventory, shopping carts, order fulfilment, checkout, authentication, pagination, and a global error handler are intentionally excluded.
