# Volunteer Shift Hub — Spring Boot Lab 02

REST API foundation for **Volunteer Shift Hub**, built with Spring Boot 3.5, Spring Data JPA, Jakarta Bean Validation, and PostgreSQL.

This submission implements the two persisted Lab 02 modules (`OrganizerProfile` and `VolunteerShift`) with strict DTO boundaries, JPA relationships, custom JPQL tag search, partial/full updates, and HTTP status semantics.

---

## Project Structure

Base package: `edu.sst.volunteershifthub`  
Entry point: `edu.sst.volunteershifthub.VolunteerShiftHubApplication`

| Layer | Classes |
|---|---|
| **Entity** (`entity`) | `OrganizerProfile`, `VolunteerShift` |
| **Repository** (`repository`) | `OrganizerProfileRepository`, `VolunteerShiftRepository` |
| **DTO** (`dto`) | `OrganizerProfileCreateRequest`, `OrganizerProfileReplaceRequest`, `OrganizerProfilePatchRequest`, `OrganizerProfileResponse`, `VolunteerShiftCreateRequest`, `VolunteerShiftReplaceRequest`, `VolunteerShiftPatchRequest`, `VolunteerShiftResponse` |
| **Service** (`service`) | `OrganizerProfileService`, `VolunteerShiftService` |
| **Controller** (`controller`) | `OrganizerProfileController` (`/api/profiles`), `VolunteerShiftController` (`/api/listings`) |

### Data Model & JPA Relationship
- `OrganizerProfile` (`organizer_profiles`):
  - `id` (`Long`, generated `IDENTITY`)
  - `organizationName` (`String`, non-null)
  - `email` (`String`, non-null, **unique**, normalized to lowercase)
  - `mission` (`String`, non-null)
  - `causes` (`Set<String>` via `@ElementCollection` in `organizer_profile_causes`)
- `VolunteerShift` (`volunteer_shifts`):
  - `id` (`Long`, generated `IDENTITY`)
  - `title` (`String`, non-null)
  - `description` (`String`, non-null, captures assignment and meeting details)
  - `causeTags` (`Set<String>` via `@ElementCollection` in `volunteer_shift_cause_tags`)
  - `owner` (`@ManyToOne(optional = false)` referencing `organizer_profiles.id` via `organizer_profile_id`)

---

## Setup & Database Instructions

### Prerequisites
- Java 21+
- PostgreSQL 16+ (or Docker with Docker Compose)

### Option A: Local PostgreSQL
Create the database and user:
```sql
CREATE ROLE vsh_user WITH LOGIN PASSWORD 'vsh_pass';
CREATE DATABASE volunteer_shift_hub OWNER vsh_user;
```

### Option B: Docker Compose
```bash
docker compose up -d
```

### Configuration
Defaults in `src/main/resources/application.properties` can be overridden with environment variables:
- `DB_URL` (default: `jdbc:postgresql://localhost:5432/volunteer_shift_hub`)
- `DB_USERNAME` (default: `vsh_user`)
- `DB_PASSWORD` (default: `vsh_pass`)

### Run the Application
```bash
./mvnw spring-boot:run
```
The API starts on `http://localhost:8080`.

### Run Automated Tests
Integration tests run against an in-memory H2 database in PostgreSQL compatibility mode (`application-test.properties`), requiring no external database:
```bash
./mvnw test
```

---

## API Reference & Examples

### Organizer Profiles (`/api/profiles`)

| Method | Path | Controller Method | Status Codes |
|---|---|---|---|
| `POST` | `/api/profiles` | `create` | `201`, `400`, `409` |
| `GET` | `/api/profiles` | `findAll` | `200` |
| `GET` | `/api/profiles/{id}` | `findById` | `200`, `404` |
| `PUT` | `/api/profiles/{id}` | `replace` | `200`, `400`, `404`, `409` |
| `PATCH` | `/api/profiles/{id}` | `patch` | `200`, `400`, `404`, `409` |
| `GET` | `/api/profiles/search?tag=...` | `searchByTag` | `200`, `400` |

### Volunteer Shifts (`/api/listings`)

| Method | Path | Controller Method | Status Codes |
|---|---|---|---|
| `POST` | `/api/listings` | `create` | `201`, `400`, `404` |
| `GET` | `/api/listings` | `findAll` | `200` |
| `GET` | `/api/listings/{id}` | `findById` | `200`, `404` |
| `PUT` | `/api/listings/{id}` | `replace` | `200`, `400`, `404` |
| `PATCH` | `/api/listings/{id}` | `patch` | `200`, `400`, `404` |
| `GET` | `/api/listings/search?tag=...` | `searchByTag` | `200`, `400` |
| `GET` | `/api/listings/by-owner/{ownerId}` | `findByOwnerId` | `200`, `404` |

### Sample Walkthrough (`curl`)

```bash
# 1. Create an organizer profile (201 Created)
curl -i -X POST http://localhost:8080/api/profiles \
  -H "Content-Type: application/json" \
  -d '{
    "organizationName": "River Cleanup Collective",
    "email": "river-team@example.test",
    "mission": "Organizes riverside cleanups",
    "causes": ["environment"]
  }'

# 2. Create a volunteer shift under that organizer (201 Created)
curl -i -X POST http://localhost:8080/api/listings \
  -H "Content-Type: application/json" \
  -d '{
    "title": "Riverside sorting shift",
    "description": "Saturday 09:00 at the east entrance",
    "causeTags": ["cleanup"],
    "organizerId": 1
  }'

# 3. Search profiles by tag (case-insensitive complete match)
curl "http://localhost:8080/api/profiles/search?tag=EnViRoNmEnT"

# 4. Search shifts by tag (case-insensitive complete match)
curl "http://localhost:8080/api/listings/search?tag=ClEaNuP"

# 5. Retrieve listings by owner
curl "http://localhost:8080/api/listings/by-owner/1"

# 6. Patch a single field (preserves all other fields and ID)
curl -X PATCH http://localhost:8080/api/listings/1 \
  -H "Content-Type: application/json" \
  -d '{
    "description": "Saturday 09:00 at the east entrance (gloves provided)"
  }'
```

---

## DTO & Design Decisions

1. **Entity Isolation**: JPA entities (`OrganizerProfile`, `VolunteerShift`) remain strictly inside the repository and service layers. Controllers only accept request DTOs and return immutable Java `record` response DTOs (`OrganizerProfileResponse`, `VolunteerShiftResponse`).
2. **Operation-Specific Request DTOs**: Separate `CreateRequest`, `ReplaceRequest`, and `PatchRequest` classes allow full validation (`@NotBlank`, `@Email`, `@NotNull`, `@Positive`) on `POST` and `PUT`, while allowing partial payloads on `PATCH`.
3. **Explicit `null` Handling in `PATCH`**:
   - Each setter on `OrganizerProfilePatchRequest` and `VolunteerShiftPatchRequest` records a `@JsonIgnore` presence flag (`*Provided`).
   - **Omitted field**: flag is `false` → the existing value is preserved untouched.
   - **Explicit `null`** (e.g., `{"mission": null}` or `{"title": null}`): flag is `true` and value is `null` → rejected with **`400 Bad Request`** because all editable domain fields are required and non-nullable.
4. **Email Uniqueness**: Emails are trimmed and normalized to lowercase, checked via `OrganizerProfileRepository.findByEmailIgnoreCase`, and protected by a database `UNIQUE` constraint. Conflicting emails on `POST`, `PUT`, or `PATCH` return `409 Conflict`, while updating a profile with its own email (any casing) is permitted.
5. **Tag Normalization & Search**: Tags are trimmed, validated non-blank, and case-insensitively deduplicated on write. Both `findDistinctByTag` queries use bound JPQL parameters (`LOWER(c) = LOWER(:tag)`) with `SELECT DISTINCT` for exact, case-insensitive tag matching without duplicate rows.
6. **Error Responses without a Global Handler**: Per Lab 02 scope, no `@RestControllerAdvice` global error handler is added; services throw `ResponseStatusException` with `400`, `404`, or `409`, and `server.error.include-message=always` exposes clear diagnostic messages in Spring Boot's default error response.

---

## Verification Results

### Automated Integration Tests (`./mvnw test`)
All 6 integration tests in `VolunteerShiftHubIntegrationTest` pass (`Tests run: 6, Failures: 0, Errors: 0, Skipped: 0`):
- Sample walkthrough (create profile & shift, mixed-case tag search, retrieve by owner)
- Profile `PUT` (full replace, ID preserved) and `PATCH` (single-field update, remaining fields preserved)
- Shift `PUT` (full replace + owner reassignment, ID preserved) and `PATCH`
- Explicit `null` rejection in `PATCH` (`400 Bad Request`)
- Case-insensitive duplicate email conflict (`409 Conflict`) and self-update allowance (`200 OK`)
- Empty owner listing (`200 []`), unknown owner (`404`), missing records (`404`), non-matching and partial tag searches (`200 []`), blank tag (`400`), and invalid input (`400`)

### Live PostgreSQL & Restart Persistence Verification
Verified against PostgreSQL 16 (`volunteer_shift_hub`):
1. `POST /api/profiles` (`River Cleanup Collective`) → `201 Created` (`id: 1`)
2. `POST /api/listings` (`Riverside sorting shift`, `organizerId: 1`) → `201 Created` (`id: 1`)
3. `GET /api/profiles/search?tag=EnViRoNmEnT` → `200 OK`, returned profile `id: 1`
4. `GET /api/listings/search?tag=ClEaNuP` → `200 OK`, returned shift `id: 1`
5. `GET /api/listings/by-owner/1` → `200 OK`, returned shift `id: 1`
6. `PATCH /api/listings/1` (updated `description` only) → `200 OK`, preserved `id`, `title`, `causeTags`, `organizerId`
7. `PATCH /api/profiles/1` with `{"mission": null}` → `400 Bad Request`
8. `POST /api/profiles` with `RIVER-TEAM@example.test` → `409 Conflict`
9. `GET /api/listings/by-owner/99999` → `404 Not Found`
10. `GET /api/profiles/search?tag=nonexistent` → `200 OK`, `[]`
11. **Stopped and restarted the Spring Boot process**, then called `GET /api/profiles` and `GET /api/listings` → both returned `200 OK` with the persisted profile and patched shift intact.

---

## Postman Collection
Import [postman/Volunteer_Shift_Hub_Lab02.postman_collection.json](postman/Volunteer_Shift_Hub_Lab02.postman_collection.json) into Postman to run all endpoint requests and error-case checks against `{{baseUrl}}` (`http://localhost:8080`).
