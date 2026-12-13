<div align="center">

<picture>
  <source media="(prefers-reduced-motion: reduce)" srcset="docs/assets/devconnect-hero-3d.png" />
  <img src="docs/assets/devconnect-hero-3d.gif" alt="DevConnect: a floating isometric stack of REST API, service and persistence layers. Group B, Lab 01." width="1200" />
</picture>

# DevConnect · Group B Lab 01

**Developer and Project APIs, from the HTTP request to PostgreSQL and back.**

Spring Boot coursework using request/response DTOs, a service layer and JPA relationships.

[![Java](https://img.shields.io/badge/Java-17-182334?style=flat-square&logo=openjdk&logoColor=C4F863)](pom.xml) [![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.1.2-182334?style=flat-square&logo=springboot&logoColor=C4F863)](pom.xml) [![PostgreSQL](https://img.shields.io/badge/Database-PostgreSQL-182334?style=flat-square&logo=postgresql&logoColor=99B4FF)](src/main/resources/application.properties) [![Tests](https://img.shields.io/badge/Tests-18_passing-C4F863?style=flat-square&labelColor=182334)](docs/verification.md) [![HTTP checks](https://img.shields.io/badge/HTTP-57_verified-99B4FF?style=flat-square&labelColor=182334)](docs/verification.md)

[Setup](docs/setup.md) · [3D architecture](#architecture) · [API contracts](docs/api.md) · [Postman collection](docs/DevConnect-Lab01.postman_collection.json) · [Verification](docs/verification.md) · [Static cover](docs/assets/devconnect-hero-3d.png)

</div>

---

## About this submission

This is the **Group B** submission for *Complete the DevConnect API — Lab 01*. It keeps the starter's `com.devconnect.DevConnect` package, entities and controller → service → repository structure.

Both modules implement create, list, retrieve by ID, full update, partial update and skill search. Projects can also be retrieved through a developer's ownership or membership. Controllers use DTOs throughout; relationships are returned as small summaries rather than recursive entity graphs.

| Lab requirement | Completed behavior |
| :--- | :--- |
| Developer module | All six operations, persisted with JPA |
| Project module | All six operations plus projects by developer ID |
| DTO contracts | Separate create, PUT and PATCH request types; single/list response DTOs |
| Relationships | Existing IDs resolved through repositories; duplicate memberships rejected |
| Update rules | PUT replaces editable values; PATCH preserves omitted fields |
| Repository queries | Derived checks and parameter-bound JPQL; distinct search results |
| Verification | 18 tests on H2 and PostgreSQL, 57 live HTTP requests and a real restart |

**No known incomplete items within the Lab 01 scope.** Authentication and pagination are outside this assignment.

## Architecture

<picture>
  <source media="(prefers-reduced-motion: reduce)" srcset="docs/assets/architecture-3d.png" />
  <img src="docs/assets/architecture-3d.gif" alt="Animated 3D-style flowchart: API client to controller to service to JPA repository to PostgreSQL. Green arrows show the request; blue arrows return through the same layers. Services map entities into response DTOs." width="1200" />
</picture>

**Follow the packets:** requests travel left to right in green; responses return through the same layers in blue. The raised blocks show where routing, application logic, mapping and persistence happen. [View the still diagram](docs/assets/architecture-3d.png).

Mapping happens inside transactional services, with Open Session in View disabled. Repositories operate on entities; controllers handle HTTP input/output and delegate the work.

<details>
<summary><strong>Open the readable Mermaid flowchart</strong></summary>

```mermaid
flowchart LR
    Client["API client"] -->|"Request DTO / path / query"| Controller["Controller"]
    Controller --> Service["Service + DTO mapping"]
    Service --> Repository["Spring Data JPA"]
    Repository --> Database[("PostgreSQL")]
    Service -->|"Response DTO"| Controller
    Controller -->|"HTTP status + JSON"| Client

    classDef accent fill:#182b22,stroke:#89b747,color:#e7f6d1;
    classDef standard fill:#142034,stroke:#7891bc,color:#e9effb;
    class Controller,Service,Repository accent;
    class Client,Database standard;
```

</details>

<details>
<summary><strong>View the entity relationships</strong></summary>

```mermaid
erDiagram
    DEVELOPER }o--o{ SKILL : has
    DEVELOPER ||--o{ PROJECT : owns
    DEVELOPER ||--o{ PROJECT_MEMBER : joins_through
    PROJECT ||--o{ PROJECT_MEMBER : includes
```

`developer_skills` stores the developer–skill relationship. `ProjectMember` stores a developer's role and join time, with one membership per developer/project pair. Ownership and membership are separate relationships.

</details>

## Run locally

Requirements: a Java 17+ JDK, PostgreSQL and Git. The Maven Wrapper handles Maven itself. The verified build used JDK 21 with the Java 17 compilation target.

```bash
git clone https://github.com/kartikeyajay2006/springboot-Class.git
cd springboot-Class
bash ./mvnw clean verify
```

This runs the automated tests using a separate in-memory database and builds the jar. Then follow the [database and environment setup](docs/setup.md), set `DB_PASSWORD`, and start the application:

```bash
bash ./mvnw spring-boot:run
```

The default database is `devconnectB`, username `devconnect_b`, and HTTP port `8080`. `DB_URL`, `DB_USERNAME` and `PORT` override these defaults. No password is stored in the source. Windows commands and sample skill insertion are included in the setup guide.

## Endpoints

| Operation | Developer | Project |
| :--- | :--- | :--- |
| Create | `POST /api/v1/developers` | `POST /api/v1/projects` |
| List all | `GET /api/v1/developers` | `GET /api/v1/projects` |
| Retrieve | `GET /api/v1/developers/{id}` | `GET /api/v1/projects/{id}` |
| Full update | `PUT /api/v1/developers/{id}` | `PUT /api/v1/projects/{id}` |
| Partial update | `PATCH /api/v1/developers/{id}` | `PATCH /api/v1/projects/{id}` |
| Skill search | `GET /api/v1/developers/search?skill=Java` | `GET /api/v1/projects/search?skill=Java` |

**Projects by developer:** `GET /api/v1/projects/developer/{developerId}` includes projects owned or joined, once each. **Health:** `GET /health` and `GET /api/v1/status`.

Create returns `201` and a `Location` header. Reads/updates return `200`; empty lists are `[]`. Missing resources return `404`, invalid requests `400`, and applicable conflicts `409`.

## Request and response fields

| Contract | Fields |
| :--- | :--- |
| Developer request | Required: `name`, `email`, `phoneNumber`, `bio`. Optional: `city`, `yearsOfExperience`, `gitHubUrl`, `linkedInUrl`, `skillIds` |
| Developer response | Profile fields, generated `developerId`, `createdAt`, `updatedAt`, and skill summaries: `skillId`, `name`, `category` |
| Project request | Required: `title`, `description`, `status`, `ownerId`. Optional: `members`, containing `developerId` and `memberRole` |
| Project response | Generated `projectId`, title, description, status, timestamps, owner summary and member summaries with roles/join times |

PUT requires the complete required representation and clears omitted optional values. PATCH leaves omitted fields unchanged. Explicit null clears optional developer scalar fields; null required fields or collection fields are rejected. `skillIds: []` and `members: []` clear those relationships. Generated IDs and timestamps cannot be written through request DTOs.

Skill searches are case-insensitive. In the Group B model, projects match through their owner's or members' skills. See the [full contracts and examples](docs/api.md) for all field types, enum values, null behavior and conflict rules.

## Checks performed

<picture>
  <source media="(prefers-reduced-motion: reduce)" srcset="docs/assets/api-walkthrough.png" />
  <img src="docs/assets/api-walkthrough.gif" alt="Animated API walkthrough: developer creation returns 201, project PATCH returns 200 while preserving omitted fields, and saved records remain available after restart." width="1200" />
</picture>

An illustrated replay of the verified request patterns. The animation is a visual guide; the actual recorded results are in the [verification report](docs/verification.md). [View the still walkthrough](docs/assets/api-walkthrough.png).

Verified on **13 December 2026 (IST)**:

- **18 automated tests passed** on H2 and again on PostgreSQL, with no failures, errors or skipped tests.
- **57 live HTTP requests / 95 assertions passed**, including a complete application stop/start and saved-data comparison.
- **29 Postman requests / 44 assertions passed** using Newman.
- Checked create/read round trips, PUT/PATCH semantics, matching/nonmatching searches, duplicate conflicts, missing IDs, rollback and nonrecursive DTO JSON.

Import the [Postman collection](docs/DevConnect-Lab01.postman_collection.json), set the local URL and skill IDs, then run the Developer and Project folders. To reproduce the automated restart check after setup:

```bash
python3 scripts/verify_api.py --skill-id 1 --skill-id 2
```

Use your actual catalog IDs. The script starts and stops its own application process on port `18081`. Detailed commands, the assignment checklist and recorded results are in [verification notes](docs/verification.md).

## Project layout

```text
src/main/java/com/devconnect/DevConnect/
├── controller/          # Developer, Project, health and HTTP error handling
├── dto/
│   ├── developer/       # Developer requests, responses and skill summaries
│   └── project/         # Project and membership requests/responses
├── model/               # Original Group B entities and enums
├── repository/          # Developer, Project and Skill JPA repositories
└── service/
    └── Impl/            # Transactional services and mapping
src/test/                # HTTP/persistence tests and separate test configuration
docs/                    # Setup, contracts, Postman collection and verification
scripts/verify_api.py    # Packaged API and restart checklist
```

---

<div align="center">

Maintained by [@kartikeyajay2006](https://github.com/kartikeyajay2006) · Based on the [Group B classroom starter](https://github.com/ayushsharmasst/DevConnectGroupB)

**Understand the request. Model the relationship. Build the next layer.**

<sub><a href="docs/artwork.md">Artwork, still images and animation sources</a></sub>

</div>
