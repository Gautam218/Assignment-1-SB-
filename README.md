# DevConnect — Spring Boot Lab 01
Name - Sai Venkat Gautam Jampala
Roll No - 10307
**Group:** Group B (`DevConnectGroupB`)

## Project Description

DevConnect is a Spring Boot REST API backend for connecting software developers with collaborative projects. Developers maintain profiles with contact details, experience, and technical skills, while projects track title, description, lifecycle status (`OPEN`, `IN_PROGRESS`, `COMPLETED`, `CANCELLED`), an owning developer, contributor memberships (`ProjectMember` with `MemberRole`), and required skills.

The application follows a clean layered architecture:

- **Controllers (`controller`)**: HTTP request/response handling, status codes, and input validation delegation.
- **DTOs (`dto.developer`, `dto.project`, `dto`)**: Strict API contracts separating Create, PUT, PATCH, Summary, and Response payloads from JPA entities.
- **Services (`service`, `service.Impl`)**: Business logic, uniqueness checks, relationship resolution, PATCH field-presence semantics, and entity-to-DTO mapping.
- **Repositories (`repository`)**: Spring Data JPA CRUD, derived uniqueness queries, and `DISTINCT` JPQL search queries.
- **Models (`model`)**: JPA entities (`Developer`, `Project`, `ProjectMember`, `Skill`) and enums (`ProjectStatus`, `MemberRole`).
- **Exceptions (`exception`)**: Domain exceptions (`ResourceNotFoundException`, `DuplicateResourceException`) and `GlobalExceptionHandler`.

---

## Technology Stack

- **Language:** Java 17 (compiled and tested on OpenJDK 25.0.1 with `--release 17`)
- **Framework:** Spring Boot 4.1.2 (`spring-boot-starter-webmvc`, `spring-boot-starter-data-jpa`, `spring-boot-starter-validation`)
- **Database (Runtime):** PostgreSQL (`org.postgresql:postgresql`)
- **Database (Automated Tests):** H2 in-memory database in `MODE=PostgreSQL` (`test` scope only)
- **Build Tool:** Apache Maven 3.10.0 (`./mvnw` / `mvnw.cmd`)

---

## Prerequisites

- JDK 17 or newer
- PostgreSQL 14+ running locally on port `5432` (for running the application against PostgreSQL)
- Maven Wrapper (`./mvnw` on macOS/Linux, `.\mvnw.cmd` on Windows)

---

## Database Setup Instructions

1. Start your local PostgreSQL server on `localhost:5432`.
2. Create the database and user expected by `src/main/resources/application.properties`:

```sql
CREATE USER devconnect_b WITH PASSWORD 'your_local_password';
CREATE DATABASE devconnectB OWNER devconnect_b;
GRANT ALL PRIVILEGES ON DATABASE devconnectB TO devconnect_b;
```

3. Provide database credentials **without** committing passwords to Git using either:
   - **Environment variables** (recommended):
     - `DB_URL` (defaults to `jdbc:postgresql://localhost:5432/devconnectB`)
     - `DB_USERNAME` (defaults to `devconnect_b`)
     - `DB_PASSWORD` (your local PostgreSQL password)
   - **Or a gitignored local properties file** at `src/main/resources/application-local.properties`:
     ```properties
     spring.datasource.password=your_local_password
     ```

Hibernate is configured with `spring.jpa.hibernate.ddl-auto=update`, so tables (`developers`, `skills`, `developer_skills`, `projects`, `project_skills`, `project_members`) are created/updated automatically on startup.

---

## Application Startup Instructions

### PowerShell (Windows)

```powershell
cd DevConnectGroupB
$env:DB_PASSWORD="your_local_password"
.\mvnw.cmd spring-boot:run
```

### Bash (macOS / Linux)

```bash
cd DevConnectGroupB
export DB_PASSWORD="your_local_password"
./mvnw spring-boot:run
```

Once started, the server listens on `http://localhost:8080`.

---

## API Endpoint List

### Health & Status
| Method | Endpoint | Description | Success Status |
|---|---|---|---|
| `GET` | `/health` | Plain-text liveness check | `200 OK` |
| `GET` | `/api/v1/status` | Service status metadata JSON | `200 OK` |

### Developer Module (`/api/v1/developers`)
| Method | Endpoint | Description | Status Codes |
|---|---|---|---|
| `POST` | `/api/v1/developers` | Create a new developer | `201 Created`, `400 Bad Request`, `409 Conflict` |
| `GET` | `/api/v1/developers` | Get all developers | `200 OK`, `204 No Content` |
| `GET` | `/api/v1/developers/{id}` | Get developer by ID | `200 OK`, `404 Not Found` |
| `PUT` | `/api/v1/developers/{id}` | Full replacement of developer | `200 OK`, `400 Bad Request`, `404 Not Found`, `409 Conflict` |
| `PATCH` | `/api/v1/developers/{id}` | Partial update of developer | `200 OK`, `400 Bad Request`, `404 Not Found`, `409 Conflict` |
| `GET` | `/api/v1/developers/search?skill={skill}` | Case-insensitive skill search | `200 OK`, `204 No Content`, `400 Bad Request` |

### Project Module (`/api/v1/projects`)
| Method | Endpoint | Description | Status Codes |
|---|---|---|---|
| `POST` | `/api/v1/projects` | Create a new project | `201 Created`, `400 Bad Request`, `404 Not Found`, `409 Conflict` |
| `GET` | `/api/v1/projects` | Get all projects | `200 OK`, `204 No Content` |
| `GET` | `/api/v1/projects/{id}` | Get project by ID | `200 OK`, `404 Not Found` |
| `PUT` | `/api/v1/projects/{id}` | Full replacement of project | `200 OK`, `400 Bad Request`, `404 Not Found`, `409 Conflict` |
| `PATCH` | `/api/v1/projects/{id}` | Partial update of project | `200 OK`, `400 Bad Request`, `404 Not Found`, `409 Conflict` |
| `GET` | `/api/v1/projects/search?skill={skill}` | Case-insensitive skill search | `200 OK`, `204 No Content`, `400 Bad Request` |
| `GET` | `/api/v1/projects/developer/{developerId}` | Get projects owned by or involving developer | `200 OK`, `204 No Content`, `404 Not Found` |

---

## Request DTO Field Descriptions

### `CreateDeveloperRequestDTO` & `UpdateDeveloperRequestDTO`
| Field | Type | Required | Constraints / Notes |
|---|---|---|---|
| `name` | `String` | Yes | Not blank, 2–100 characters |
| `email` | `String` | Yes | Not blank, valid email, unique |
| `phoneNumber` | `String` | Yes | Not blank, 7–20 chars (`+`, digits, spaces, hyphens), unique |
| `bio` | `String` | Yes | Not blank, max 2000 characters |
| `city` | `String` | No | Max 100 characters |
| `yearsOfExperience` | `Double` | Yes | Not null, range `0` to `60` |
| `gitHubUrl` | `String` | No | GitHub username or `https://github.com/...` URL, unique (alias: `githubUrl`) |
| `linkedInUrl` | `String` | No | Max 255 characters, unique (alias: `linkedinUrl`) |
| `skills` | `List<String>` | No | Non-blank skill names; auto-resolved/created in `skills` table |

### `PatchDeveloperRequestDTO`
Same fields as above, all optional. Uses setter-based field-presence flags (`<field>Present`) to distinguish omitted fields from explicit `null`.

### `CreateProjectRequestDTO` & `UpdateProjectRequestDTO`
| Field | Type | Required | Constraints / Notes |
|---|---|---|---|
| `title` | `String` | Yes | Not blank, 2–150 characters; unique per owner |
| `description` | `String` | Yes | Not blank, max 2000 characters |
| `status` | `ProjectStatus` | Create: No (defaults to `OPEN`), PUT: Yes | `OPEN`, `IN_PROGRESS`, `COMPLETED`, `CANCELLED` |
| `ownerId` | `Long` | Yes | Must reference an existing Developer |
| `memberIds` | `List<Long>` | No | Existing Developer IDs added as `CONTRIBUTOR` (owner deduplicated as `OWNER`) |
| `skills` | `List<String>` | No | Non-blank skill names |

### `PatchProjectRequestDTO`
Same fields as `CreateProjectRequestDTO`, all optional, tracked via setter-based field-presence flags.

---

## Response DTO Field Descriptions

### `DeveloperResponseDTO`
- `id` (`Long`): Server-generated developer ID
- `name`, `email`, `phoneNumber`, `bio`, `city`, `yearsOfExperience`, `githubUrl`, `linkedinUrl`
- `skills` (`List<String>`): Sorted, distinct list of skill names
- `createdAt`, `updatedAt` (`LocalDateTime`): Server-managed timestamps

### `ProjectResponseDTO`
- `id` (`Long`): Server-generated project ID
- `title`, `description`, `status` (`ProjectStatus`)
- `owner` (`DeveloperSummaryDTO`): Bounded summary (`id`, `name`, `email`) — no recursive project lists
- `members` (`List<ProjectMemberSummaryDTO>`): Bounded summaries (`developerId`, `name`, `email`, `role`, `joinedAt`)
- `skills` (`List<String>`): Sorted, distinct list of skill names
- `createdAt`, `updatedAt` (`LocalDateTime`): Server-managed timestamps

### `ErrorResponseDTO`
- `status`, `error`, `message`, `path`, `timestamp`, and optional `errors` (`Map<String, String>` for `400` validation errors)

---

## Example Request & Response JSON

### Create Developer (`POST /api/v1/developers`)

**Request:**
```json
{
  "name": "Alice Sharma",
  "email": "alice@devconnect.io",
  "phoneNumber": "+91-9876543210",
  "bio": "Backend Java & Spring Boot engineer",
  "city": "Bengaluru",
  "yearsOfExperience": 4.5,
  "gitHubUrl": "alice-sharma",
  "linkedInUrl": "https://linkedin.com/in/alice-sharma",
  "skills": ["Java", "Spring Boot", "PostgreSQL"]
}
```

**Response (`201 Created`):**
```json
{
  "id": 1,
  "name": "Alice Sharma",
  "email": "alice@devconnect.io",
  "phoneNumber": "+91-9876543210",
  "bio": "Backend Java & Spring Boot engineer",
  "city": "Bengaluru",
  "yearsOfExperience": 4.5,
  "githubUrl": "alice-sharma",
  "linkedinUrl": "https://linkedin.com/in/alice-sharma",
  "skills": ["Java", "PostgreSQL", "Spring Boot"],
  "createdAt": "2026-12-18T00:07:25.123456",
  "updatedAt": "2026-12-18T00:07:25.123456"
}
```

### Create Project (`POST /api/v1/projects`)

**Request:**
```json
{
  "title": "DevConnect Collaboration Hub",
  "description": "Platform connecting developers on open-source projects",
  "status": "OPEN",
  "ownerId": 1,
  "memberIds": [2],
  "skills": ["Java", "Spring Boot", "PostgreSQL"]
}
```

**Response (`201 Created`):**
```json
{
  "id": 1,
  "title": "DevConnect Collaboration Hub",
  "description": "Platform connecting developers on open-source projects",
  "status": "OPEN",
  "owner": {
    "id": 1,
    "name": "Alice Sharma",
    "email": "alice@devconnect.io"
  },
  "members": [
    {
      "developerId": 1,
      "name": "Alice Sharma",
      "email": "alice@devconnect.io",
      "role": "OWNER",
      "joinedAt": "2026-12-18T00:07:26.012345"
    },
    {
      "developerId": 2,
      "name": "Bob Verma",
      "email": "bob@devconnect.io",
      "role": "CONTRIBUTOR",
      "joinedAt": "2026-12-18T00:07:26.015678"
    }
  ],
  "skills": ["Java", "PostgreSQL", "Spring Boot"],
  "createdAt": "2026-12-18T00:07:26.010000",
  "updatedAt": "2026-12-18T00:07:26.010000"
}
```

---

## PATCH Behaviour and Null Handling

`PatchDeveloperRequestDTO` and `PatchProjectRequestDTO` track field presence using boolean flags toggled inside Jackson setters (`set<Field>(...)` sets `<field>Present = true`). Because Jackson only invokes setters for keys actually present in the incoming JSON payload:

1. **Omitted fields (`<field>Present == false`):** Preserved as-is in the database; never overwritten by Java default values.
2. **Explicit `null` on required fields:**
   - Developer: `name`, `email`, `phoneNumber`, `bio`, `yearsOfExperience`
   - Project: `title`, `description`, `status`, `ownerId`
   - Rejected with **`400 Bad Request`** (`ErrorResponseDTO`) because these fields are non-nullable domain/database requirements.
3. **Explicit `null` on optional fields:**
   - Developer: `city`, `gitHubUrl`, `linkedInUrl` -> explicitly cleared to `null`.
   - `skills` (Developer & Project) -> explicit `null` or `[]` clears all skills on the resource.
   - `memberIds` (Project) -> explicit `null` or `[]` clears non-owner `CONTRIBUTOR` memberships while retaining the `OWNER`.
4. **Server-controlled fields:** `id` and `createdAt` are never modifiable via PUT or PATCH.

---

## Testing Instructions

### Automated Integration Tests

Run the full Maven test suite (executes against H2 in `MODE=PostgreSQL` configured in `src/test/resources/application.properties`):

```powershell
cd DevConnectGroupB
.\mvnw.cmd test
```

### Postman Collection

Import `postman/DevConnectGroupB.postman_collection.json` into Postman. The collection uses `{{baseUrl}}` (default `http://localhost:8080`) and includes requests for every Developer and Project endpoint, PATCH behavior, skill searches, missing IDs, validation errors, and conflict cases.

---

## Checks Performed

- `.\mvnw.cmd test` (`DevConnectApplicationTests` + `DevConnectIntegrationTests`): **4/4 tests passed**, 0 failures, 0 errors:
  - Health & status endpoints (`/health`, `/api/v1/status`)
  - Full Developer lifecycle (`POST` 201, duplicate email `409`, invalid payload `400`, `GET` all `200`/`204`, `GET /{id}` `200`/`404`, `GET /search?skill=` matching `200` and non-matching `204`, `PUT` full replacement preserving `id`/`createdAt`, `PATCH` preserving untouched fields, `PATCH` clearing optional fields on explicit `null` and rejecting required-field `null` with `400`)
  - Full Project lifecycle (`POST` 201 with owner + member deduplication, duplicate title per owner `409`, unknown owner `404`, `GET` all `200`/`204`, `GET /{id}` `200`/`404`, `GET /search?skill=` matching `200` and non-matching `204`, `GET /developer/{developerId}` for owner, contributor, developer with no projects `204`, and unknown developer `404`, `PUT` member/skill replacement preserving `id`/`createdAt`, `PATCH` partial update and explicit-null rejection)
  - Direct JPA repository assertions verifying database persistence and absence of recursive/entity fields in serialized JSON

## Environment Notes / Limitations

- PostgreSQL is not installed or running in the local verification environment (`localhost:5432` unavailable), so runtime startup against a live PostgreSQL instance should be verified locally once PostgreSQL is running with `devconnectB` configured as documented above.
