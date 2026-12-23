# Home Repair Service Hub — Lab 02

A Spring Boot REST API with two persisted modules:

- **CustomerProfile**: a customer with a name, a unique contact email, a description that names their general service area, and area tags.
- **RepairRequest** (exposed as "listings"): a repair job with a title, a problem description, repair category tags, and the ID of the customer who owns it.

One customer profile can own many repair requests. Every repair request must belong to a profile that exists.

Base package: `edu.sst.homerepairservicehub`. Entry point: `HomeRepairServiceHubApplication`.

Provider accounts, quotes, booking, private addresses, job tracking, authentication, pagination and a global error handler are out of scope for this lab.

## Tech stack

| Part | Choice |
|---|---|
| Language | Java 17 or later (tested on Java 21) |
| Framework | Spring Boot 4.2 (Web MVC, Data JPA, Validation) |
| Database | PostgreSQL (default). H2 file database as an optional fallback profile |
| Build | Maven wrapper (`mvnw`), so no global Maven install is needed |
| Tests | JUnit 5 + MockMvc against in-memory H2 |

## Project layout

```
src/main/java/edu/sst/homerepairservicehub
├── HomeRepairServiceHubApplication.java
├── controller/   CustomerProfileController, RepairRequestController
├── service/      CustomerProfileService, RepairRequestService, TagNormalizer
├── repository/   CustomerProfileRepository, RepairRequestRepository
├── entity/       CustomerProfile, RepairRequest
└── dto/          *CreateRequest, *ReplaceRequest, *PatchRequest, *Response
src/main/resources
├── application.properties      PostgreSQL settings (default)
└── application-h2.properties   optional file-based H2 profile
postman/home-repair-service-hub.postman_collection.json
docker-compose.yml              local PostgreSQL in Docker
```

## Setup and database

### 1. Prerequisites

- JDK 17 or later on your `PATH` (`java -version`).
- PostgreSQL 14 or later, installed locally or run through Docker.

### 2. Create the database

**Option A: Docker**

```bash
docker compose up -d
```

This starts PostgreSQL 17 on `localhost:5432`. It creates database `home_repair_service_hub` with user `postgres` and password `postgres`. Data is kept in the `home-repair-pgdata` volume.

**Option B: a local PostgreSQL install**

```bash
psql -U postgres -c "CREATE DATABASE home_repair_service_hub;"
```

### 3. Configure the connection

The defaults in `application.properties` are:

| Setting | Environment variable | Default |
|---|---|---|
| JDBC URL | `DB_URL` | `jdbc:postgresql://localhost:5432/home_repair_service_hub` |
| User | `DB_USERNAME` | `postgres` |
| Password | `DB_PASSWORD` | `postgres` |

If your credentials are different, set the environment variables before you start the app.

```bash
# bash
export DB_PASSWORD=your-password
```

```powershell
# PowerShell
$env:DB_PASSWORD = "your-password"
```

Hibernate creates the tables on first start (`spring.jpa.hibernate.ddl-auto=update`). It never drops tables or data, so records survive a restart.

Tables created:

- `customer_profiles`: `id` (identity primary key), `name`, `email` (unique constraint `uk_customer_profiles_email`), `description`.
- `customer_profile_tags`: `profile_id`, `tag`.
- `repair_requests`: `id` (identity primary key), `title`, `description`, `owner_id` (NOT NULL foreign key `fk_repair_requests_owner` to `customer_profiles.id`).
- `repair_request_tags`: `request_id`, `tag`.

### 4. Run

```bash
./mvnw spring-boot:run          # macOS / Linux / Git Bash
mvnw.cmd spring-boot:run        # Windows cmd / PowerShell
```

The API listens on `http://localhost:8080`.

**No PostgreSQL available?** Run with the H2 profile instead. It is still a relational database, stored on disk in `./data/`, so data also survives restarts:

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=h2
```

### 5. Test

```bash
./mvnw test
```

The tests use an in-memory H2 database (`application-test.properties`), so they need no running database.

## Endpoints

| HTTP | Path | Controller method | Success |
|---|---|---|---|
| POST | `/api/profiles` | `create` | 201 |
| GET | `/api/profiles` | `findAll` | 200 |
| GET | `/api/profiles/{id}` | `findById` | 200 |
| PUT | `/api/profiles/{id}` | `replace` | 200 |
| PATCH | `/api/profiles/{id}` | `patch` | 200 |
| GET | `/api/profiles/search?tag=` | `searchByTag` | 200 |
| POST | `/api/listings` | `create` | 201 |
| GET | `/api/listings` | `findAll` | 200 |
| GET | `/api/listings/{id}` | `findById` | 200 |
| PUT | `/api/listings/{id}` | `replace` | 200 |
| PATCH | `/api/listings/{id}` | `patch` | 200 |
| GET | `/api/listings/search?tag=` | `searchByTag` | 200 |
| GET | `/api/listings/by-owner/{ownerId}` | `findByOwnerId` | 200 |

### Error statuses

| Status | When |
|---|---|
| 400 | A validation failure: a blank or missing required field, a bad email, a blank PATCH value, a missing or blank `tag` search parameter, malformed JSON, or a non-numeric or non-positive id |
| 404 | A profile or listing ID that does not exist, or an `ownerId` (in a body or in `/by-owner/{ownerId}`) that does not exist |
| 409 | A contact email that another profile already uses (compared without regard to case) |

There is no global error handler, which is out of scope. Services throw `ResponseStatusException`, and Spring Boot's default `/error` response renders it. `spring.web.error.include-message=always` puts the reason in the body:

```json
{"timestamp":"...","status":404,"error":"Not Found","message":"Customer profile 9999 not found","path":"/api/profiles/9999"}
```

A search or list with no matches returns `200` and `[]`.

## Endpoint examples (the sample walkthrough)

```bash
# 1. Create Sam Patel                                   -> 201
curl -i -X POST http://localhost:8080/api/profiles -H "Content-Type: application/json" \
  -d '{"name":"Sam Patel","email":"sam@example.test","description":"Customer in North District","tags":["north-district"]}'
# {"id":1,"name":"Sam Patel","email":"sam@example.test","description":"Customer in North District","tags":["north-district"]}

# 2. Create "Leaking kitchen tap" under Sam (ownerId 1)  -> 201
curl -i -X POST http://localhost:8080/api/listings -H "Content-Type: application/json" \
  -d '{"title":"Leaking kitchen tap","description":"Kitchen tap leaks at the base","tags":["plumbing"],"ownerId":1}'
# {"id":1,"title":"Leaking kitchen tap","description":"Kitchen tap leaks at the base","tags":["plumbing"],"ownerId":1}

# 3. Find each record by tag                            -> 200
curl "http://localhost:8080/api/profiles/search?tag=north-district"
curl "http://localhost:8080/api/listings/search?tag=plumbing"

# 4. Retrieve the listing through its owner             -> 200
curl http://localhost:8080/api/listings/by-owner/1
# [{"id":1,"title":"Leaking kitchen tap","description":"Kitchen tap leaks at the base","tags":["plumbing"],"ownerId":1}]
```

More examples:

```bash
# Full replace: every editable field is required        -> 200
curl -X PUT http://localhost:8080/api/profiles/1 -H "Content-Type: application/json" \
  -d '{"name":"Sam Patel","email":"sam@example.test","description":"Customer in North District, near the park","tags":["north-district","park-side"]}'

# Partial update: only the description changes         -> 200
curl -X PATCH http://localhost:8080/api/listings/1 -H "Content-Type: application/json" \
  -d '{"description":"Kitchen tap leaks at the base and drips overnight"}'

# Mixed-case tag search                                 -> 200, one match
curl "http://localhost:8080/api/listings/search?tag=PlUmBiNg"

# Duplicate email in a different case                   -> 409
curl -i -X POST http://localhost:8080/api/profiles -H "Content-Type: application/json" \
  -d '{"name":"Sam Again","email":"SAM@example.test","description":"Customer in North District"}'

# Unknown owner                                         -> 404
curl -i http://localhost:8080/api/listings/by-owner/9999
```

## DTO decisions

Every resource has four DTOs, all Java records in `edu.sst.homerepairservicehub.dto`. Controllers accept and return only DTOs. Entities never leave the service layer.

| DTO | Fields | Rules |
|---|---|---|
| `CustomerProfileCreateRequest` | `name`, `email`, `description`, `tags` | `name`, `email` and `description` are required and not blank. `email` must be a valid address. `tags` is optional (omitted means no tags), and each tag must be not blank and at most 50 characters |
| `CustomerProfileReplaceRequest` | same as create | Every field is required, `tags` included (send `[]` to clear). This is the full editable state |
| `CustomerProfilePatchRequest` | same, all optional | Only supplied fields change. A supplied value must still be valid, so a blank string is 400 |
| `CustomerProfileResponse` | `id`, `name`, `email`, `description`, `tags` | `tags` is sorted alphabetically |
| `RepairRequestCreateRequest` | `title`, `description`, `tags`, `ownerId` | `title`, `description` and `ownerId` are required. `ownerId` must be an existing profile (404 if not) |
| `RepairRequestReplaceRequest` | same as create | Every field is required, `tags` and `ownerId` included. PUT can move a listing to another existing owner |
| `RepairRequestPatchRequest` | same, all optional | Only supplied fields change. A supplied `ownerId` must exist |
| `RepairRequestResponse` | `id`, `title`, `description`, `tags`, `ownerId` | The owner is exposed by ID only, so a nested profile never leaks into a listing |

Other decisions:

- **No `id` in request bodies.** IDs are generated by the database (`IDENTITY`). PUT and PATCH take the ID from the path and keep it, so the client cannot change it.
- **Normalisation.** The service trims text fields. It stores emails in lower case, so the unique constraint is in effect case-insensitive. It stores tags trimmed and in lower case, with duplicates removed, so `["Plumbing", "plumbing "]` is stored as `["plumbing"]`.
- **Email uniqueness.** The service checks `findByEmailIgnoreCase` before it saves, which gives a clear 409. The database unique constraint backs this up if two requests race. Keeping your own email on PUT or PATCH is not a conflict.
- **Tag search.** The repository uses JPQL with a bound parameter: `select distinct p from CustomerProfile p join p.tags t where lower(t) = lower(:tag)`. This matches the complete tag only (`north` does not match `north-district`), ignores case, and returns each record once.
- **Owner lookup.** `findByOwnerId` first checks that the profile exists (404 if not), then calls the derived query `findByOwner_Id`. The entity's association field is named `owner`, so the derived method name works without `@Query`.

### PATCH and explicit `null`

For PATCH, **an explicit JSON `null` is treated the same as an omitted field: the stored value is left unchanged.**

- `{"name": null}` changes nothing and returns 200 with the current record.
- Required text fields can never be set to null or blank through PATCH. `{"name": "  "}` returns 400.
- To clear the tags, send an empty array: `{"tags": []}`.
- To overwrite everything, use PUT.

Why: every editable field except `tags` is mandatory. Allowing `null` to mean "erase" would let PATCH create records that POST and PUT would reject. With this rule, partial updates can never break the invariants.

## Verification results

`./mvnw test` runs `HomeRepairServiceHubApplicationTests`. It holds 19 MockMvc integration tests through the full HTTP, service, JPA and H2 stack. **Result: 19 tests, 0 failures, 0 errors.**

| Requirement | Test | Result |
|---|---|---|
| Sample walkthrough (create Sam and the tap, find each by tag, list through the owner) | `sampleWalkthrough` | Pass |
| Profile create, list and retrieve, with DTO fields in the GET response | `profileListAndRetrieve`, `sampleWalkthrough` | Pass |
| Profile PUT replaces all fields and keeps the ID | `profileReplaceKeepsIdAndOverwritesEverything` | Pass |
| PUT with a missing field gives 400 | `profileReplaceWithMissingFieldIs400` | Pass |
| PATCH of one field preserves the rest | `profilePatchOneFieldPreservesTheRest` | Pass |
| PATCH with explicit null leaves the field unchanged | `profilePatchExplicitNullLeavesFieldUnchanged` | Pass |
| PATCH with a blank value gives 400 | `profilePatchBlankValueIs400` | Pass |
| Mixed-case tag search matches the whole tag only | `profileSearchIsCaseInsensitiveAndMatchesWholeTag`, `listingSearchMixedCaseAndDistinct` | Pass |
| Search with no results gives `[]` | `profileSearchNoResultsIsEmptyArray`, `listingSearchMixedCaseAndDistinct` | Pass |
| Missing or blank `tag` gives 400 | `profileSearchWithoutTagIs400` | Pass |
| Invalid input (bad fields, malformed JSON, non-numeric id) gives 400 | `profileInvalidInputIs400`, `listingInvalidInputIs400` | Pass |
| Missing record gives 404 | `profileMissingIs404`, `listingMissingIs404` | Pass |
| Duplicate email (case-insensitive, on POST and PATCH) gives 409, and keeping your own email is allowed | `duplicateEmailIs409EvenWithDifferentCase` | Pass |
| Listing create, list, retrieve, PUT, PATCH | `listingListRetrieveReplacePatch` | Pass |
| A listing with an unknown owner gives 404 | `listingWithUnknownOwnerIs404` | Pass |
| By-owner for an existing owner gives 200, and for an unknown owner gives 404 | `byOwnerForKnownOwnerWithoutListingsIsEmptyAndUnknownOwnerIs404`, `sampleWalkthrough` | Pass |

### Manual run and restart check

These checks were run against the packaged jar (`java -jar target/home-repair-service-hub-0.0.1-SNAPSHOT.jar --spring.profiles.active=h2`). That profile uses the file-based relational database. PostgreSQL uses the same JPA mapping and code paths.

| Request | Status |
|---|---|
| POST Sam Patel / POST Leaking kitchen tap (`ownerId: 1`) | 201 / 201 |
| GET `/api/profiles/search?tag=north-district`, GET `/api/listings/search?tag=PlUmBiNg` | 200, one match each |
| GET `/api/listings/by-owner/1` | 200, returns the tap |
| PUT profile 1, then PATCH `{"description": ...}` | 200. The name, email and tags are kept |
| PATCH `{"name": null}` | 200. The name is unchanged |
| PATCH listing title only | 200. The description, tags and owner are kept |
| GET `/api/listings/search?tag=electrical` | 200, `[]` |
| POST invalid profile / GET `/api/profiles/search?tag=%20` | 400 / 400 |
| GET `/api/profiles/999` | 404, `"message":"Customer profile 999 not found"` |
| POST with `SAM@example.test` | 409, `"message":"Contact email sam@example.test is already used by another profile"` |
| POST listing with `ownerId: 999` / GET `/api/listings/by-owner/999` | 404 / 404 |

**Restart:** the app was stopped and started again on the same database. `GET /api/profiles/1` and `GET /api/listings/by-owner/1` still returned Sam Patel and "Leaking kitchen tap (urgent)" with their last edits. **Records survive a restart.**

## Postman collection and request checklist

Import `postman/home-repair-service-hub.postman_collection.json`. Run it top to bottom against an empty database: the requests store `profileId` and `listingId` as collection variables, and each request has a status test.

1. **Sample walkthrough:** create Sam (201), create the tap (201), search both by tag (200), list by owner (200).
2. **Profiles CRUD:** list, get (checks the DTO keys), PUT, PATCH one field (checks the other fields are kept), PATCH with explicit null.
3. **Listings CRUD:** list, get, PUT, PATCH the title only.
4. **Lookups and errors:** mixed-case searches, empty search (`[]`), invalid profile and listing input (400), missing profile and listing (404), duplicate email (409), listing for an unknown owner (404), listings for an existing owner (200) and an unknown owner (404).
