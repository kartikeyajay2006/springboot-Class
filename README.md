<div align="center">

<img src="docs/assets/devconnect-cover.gif" alt="DevConnect: learning backend engineering, with animated connections between developers, skills and projects." width="1200" />

# DevConnect · Spring Boot Class

**From an HTTP request to a relational database. Follow the whole journey.**

A classroom backend for exploring developer profiles, technical skills and project collaboration.

[![Java](https://img.shields.io/badge/Java-17-182334?style=flat-square&logo=openjdk&logoColor=C4F863)](pom.xml) [![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.1.2_declared-182334?style=flat-square&logo=springboot&logoColor=C4F863)](pom.xml) [![PostgreSQL](https://img.shields.io/badge/Database-PostgreSQL-182334?style=flat-square&logo=postgresql&logoColor=99B4FF)](src/main/resources/application.properties) [![Status](https://img.shields.io/badge/Status-In_progress-C4F863?style=flat-square&labelColor=182334)](#current-status)

[Get started](#run-locally) · [Architecture](#architecture) · [API reference](#api-reference) · [Roadmap](#roadmap) · [Static cover](docs/assets/devconnect-cover.png)

</div>

---

## The idea

DevConnect models a small developer collaboration platform: developers list their skills, own projects and join other projects with a defined role. This repository follows the classroom progression from REST controllers to service boundaries, database persistence and request/response DTOs.

The emphasis is on understanding how the pieces fit together. Each layer has a clear job, and the domain makes relationships such as many-to-many skills and project membership concrete.

| Explore | What the source contains |
| :--- | :--- |
| **Developer profiles** | Names, contact information, bios, location and experience |
| **Skills** | A skill catalog with a many-to-many developer relationship |
| **Projects** | Ownership, lifecycle status and timestamps |
| **Membership** | A developer–project association with a role and join date |
| **REST fundamentals** | Controllers, path variables, query parameters and HTTP response codes |
| **Persistence** | Spring Data repositories, JPA mappings and PostgreSQL configuration |

## Current status

> [!IMPORTANT]
> **This is an in-progress classroom snapshot.** The imported source has compile errors in `DeveloperServiceImpl.addDeveloper`: it references `newDeveloper` before declaration and returns an entity where a response DTO is required. Fix these before building or running the API examples below. A successful build or deployment is not claimed.

| Area | State |
| :--- | :--- |
| Controllers and layered structure | Present |
| JPA entities and relationships | Present |
| Database password | Read from `DB_PASSWORD` |
| Developer creation and response DTO | Incomplete; blocks compilation |
| Replace and partial update methods | Stubs returning `null` |
| Automated tests | One Spring context smoke test; no passing result verified |

## Architecture

```mermaid
flowchart LR
    Client["HTTP client"] --> Controller["Controller<br/>Routes + response codes"]
    Controller --> Service["Service<br/>Application logic"]
    Service --> Repository["Repository<br/>Spring Data JPA"]
    Repository --> Database[("PostgreSQL")]
    Request["Request DTO"] -.-> Controller
    Service -.-> Response["Response DTO<br/>In progress"]

    classDef accent fill:#182b22,stroke:#89b747,color:#e7f6d1;
    classDef standard fill:#142034,stroke:#7891bc,color:#e9effb;
    class Controller,Service,Repository accent;
    class Client,Database,Request,Response standard;
```

**Read path:** a controller accepts a request, the service calls a repository, and Spring Data JPA loads entities from PostgreSQL. The controller selects the HTTP response.

**Creation path:** `CreateDeveloperRequestDTO` describes incoming data. Mapping it to a persisted entity and then to `DeveloperResponseDTO` is the next implementation step. Read endpoints currently return entities directly.

## The data model

```mermaid
erDiagram
    DEVELOPER }o--o{ SKILL : has
    DEVELOPER ||--o{ PROJECT : owns
    DEVELOPER ||--o{ PROJECT_MEMBER : joins_through
    PROJECT ||--o{ PROJECT_MEMBER : includes

    DEVELOPER {
        Long developerId PK
        String name
        String email UK
        String phoneNumber UK
        String bio
        Double yearsOfExperience
    }
    SKILL {
        Long id PK
        String name UK
        String category
    }
    PROJECT {
        Long projectId PK
        String title
        String description
        ProjectStatus status
    }
    PROJECT_MEMBER {
        Long id PK
        MemberRole memberRole
        LocalDateTime joinedAt
    }
```

The developer–skill relationship uses the `developer_skills` join table. `ProjectMember` is an explicit membership entity so the relationship can carry a role and join date. Its database constraint allows each developer to join a given project once.

| Enum | Values in the source |
| :--- | :--- |
| `MemberRole` | `OWNER` · `ADMIN` · `MENTOR` · `CONTRIBUTOR` |
| `ProjectStatus` | `OPEN` · `IN_PROGRESS` · `COMPLETED` · `CANCELLED` |

## Built with

| Layer | Technology | Where to look |
| :--- | :--- | :--- |
| Language | Java 17, declared in Maven | [`pom.xml`](pom.xml) |
| Application | Spring Boot `4.1.2`, declared in Maven | [`pom.xml`](pom.xml) |
| Web | Spring MVC | [`controller/`](src/main/java/com/devconnect/DevConnect/controller) |
| Data | Spring Data JPA / Hibernate | [`repository/`](src/main/java/com/devconnect/DevConnect/repository) |
| Database | PostgreSQL JDBC driver | [`application.properties`](src/main/resources/application.properties) |
| Validation | Jakarta Bean Validation | [`CreateDeveloperRequestDTO`](src/main/java/com/devconnect/DevConnect/dto/developer/CreateDeveloperRequestDTO.java) |
| Build | Maven Wrapper | [`mvnw`](mvnw) · [`mvnw.cmd`](mvnw.cmd) |

## Run locally

You need a JDK matching the project's Java 17 target, a running PostgreSQL instance, Git, and network access for Maven dependencies. The wrapper downloads its configured Maven distribution on first use; a global Maven installation is optional. Resolve the [current compile blockers](#current-status) before the build step.

### 1. Get the project

```bash
git clone https://github.com/kartikeyajay2006/springboot-Class.git
cd springboot-Class
java -version
```

This downloads the repository and checks the Java installation used by your terminal.

### 2. Create a local database

Open `psql` with a PostgreSQL administrator account. The following example matches the checked-in local database name and username:

```bash
psql -h localhost -U postgres
```

Run these commands inside `psql`:

```sql
CREATE ROLE devconnect_b LOGIN;
\password devconnect_b
CREATE DATABASE "devconnectB" OWNER devconnect_b;
\q
```

`\password` prompts for a password without putting it in the SQL command. The quoted database name preserves the uppercase `B`. Skip creation if this role and database already exist.

### 3. Configure the application

The existing configuration reads the password from `DB_PASSWORD`. Spring's environment overrides let you change the other connection settings without editing tracked files.

**Linux / macOS — Bash**

```bash
export SPRING_DATASOURCE_URL='jdbc:postgresql://localhost:5432/devconnectB'
export SPRING_DATASOURCE_USERNAME='devconnect_b'
read -rsp 'Database password: ' DB_PASSWORD
export DB_PASSWORD
printf '\n'
```

Use the password chosen in step 2. These variables apply to the current terminal and processes started from it. A `.env` file is not loaded automatically by this project.

<details>
<summary><strong>Windows — PowerShell configuration</strong></summary>

```powershell
$env:SPRING_DATASOURCE_URL = 'jdbc:postgresql://localhost:5432/devconnectB'
$env:SPRING_DATASOURCE_USERNAME = 'devconnect_b'
$dbSecret = Read-Host 'Database password' -AsSecureString
$env:DB_PASSWORD = [System.Net.NetworkCredential]::new('', $dbSecret).Password
```

The prompt hides the entered password. Keep this terminal open for the Maven commands below.

</details>

### 4. Build and start

After correcting the source blockers, use the wrapper from the same terminal:

```bash
bash ./mvnw clean verify
bash ./mvnw spring-boot:run
```

`clean verify` compiles the project and runs the configured checks. The Spring context test needs a reachable database with the supplied credentials. `spring-boot:run` starts the application; the configured port is **8080**.

<details>
<summary><strong>Windows build commands</strong></summary>

```powershell
.\mvnw.cmd clean verify
.\mvnw.cmd spring-boot:run
```

</details>

The local configuration uses `spring.jpa.hibernate.ddl-auto=update`, allowing Hibernate to update the development schema. Database migrations would be a separate future addition.

## API reference

Base URL after a successful local start: `http://localhost:8080`.

These routes are declared in the controllers. Their presence does not indicate that the unfinished application currently runs.

| Method | Route | Controller behavior / implementation state |
| :--- | :--- | :--- |
| `GET` | `/health` | Returns a plain-text health message |
| `GET` | `/api/v1/status` | Returns service, status, version and timestamp fields |
| `GET` | `/api/v1/developers` | Returns developer entities; `204` for an empty result |
| `GET` | `/api/v1/developers/{id}` | Returns an entity or `404` when the service returns `null` |
| `GET` | `/api/v1/developers/search?skill=Java` | Skill search; repository query needs correction |
| `POST` | `/api/v1/developers` | Intended `201` / `409` flow; DTO mapping is incomplete |
| `PUT` | `/api/v1/developers/{id}` | Service stub returns `null`; controller selects `404` |
| `PATCH` | `/api/v1/developers/{id}` | Service stub and request binding need implementation |

<details open>
<summary><strong>Try the health and read routes after fixing and starting the app</strong></summary>

```bash
curl -i http://localhost:8080/health
curl -i http://localhost:8080/api/v1/status
curl -i http://localhost:8080/api/v1/developers
curl -i http://localhost:8080/api/v1/developers/1
```

The health controller's expected text is:

```text
Devconnect backend is LIVE and HEALTHY!!!
```

This is taken from the controller, not a captured successful run. The `/api/v1/status` version string is hardcoded separately from the Maven artifact version.

</details>

<details>
<summary><strong>Developer creation payload — contract under construction</strong></summary>

```json
{
  "name": "Aarav Sharma",
  "email": "aarav@example.com",
  "phoneNumber": "9876543210",
  "bio": "Learning Java, REST APIs and relational database design.",
  "yearsOfExperience": 1,
  "gitHubUrl": "octocat",
  "linkedInUrl": "https://www.linkedin.com/in/example"
}
```

This illustrates the request DTO's field names. Despite its name, `gitHubUrl` currently has a **username** validation pattern. The phone pattern is empty, the controller does not activate validation with `@Valid`, and response mapping is unfinished. Treat this as a design example until those items are resolved.

</details>

## Find your way around

```text
springboot-Class/
├── docs/assets/                     # README artwork and its generator
├── .mvn/wrapper/                    # Maven distribution configuration
├── mvnw / mvnw.cmd                  # Build entry points
├── pom.xml                          # Dependencies and Java version
└── src/
    ├── main/
    │   ├── java/com/devconnect/DevConnect/
    │   │   ├── controller/          # Developer and health routes
    │   │   ├── dto/developer/       # Create request and response types
    │   │   ├── model/               # Entities and enums
    │   │   ├── repository/          # Developer persistence queries
    │   │   └── service/             # Service contract and implementation
    │   └── resources/application.properties
    └── test/                        # Spring application context test
```

## Roadmap

The next steps follow the gaps visible in the source:

- [x] Establish controller → service → repository boundaries.
- [x] Model developers, skills, projects and membership with JPA.
- [x] Add request validation annotations and a request DTO.
- [x] Move the database password to an environment variable.
- [ ] Complete entity creation and `DeveloperResponseDTO` mapping; restore compilation.
- [ ] Activate `@Valid` and define a meaningful phone-number constraint.
- [ ] Fix skill JPQL to compare a skill name rather than the skill entity.
- [ ] Correct the native existence query's `COUNT` expression and result mapping.
- [ ] Implement replacement and partial updates; align PATCH path binding and request body.
- [ ] Add focused service, controller and database integration tests.
- [ ] Introduce consistent error responses and database migrations.

<details>
<summary><strong>A useful reading order for class revision</strong></summary>

1. Start with [`HealthController`](src/main/java/com/devconnect/DevConnect/controller/HealthController.java) to see routes and JSON serialization.
2. Read [`DeveloperController`](src/main/java/com/devconnect/DevConnect/controller/DeveloperController.java) for HTTP methods and response codes.
3. Follow [`DeveloperService`](src/main/java/com/devconnect/DevConnect/service/DeveloperService.java) into its [`implementation`](src/main/java/com/devconnect/DevConnect/service/Impl/DeveloperServiceImpl.java).
4. Inspect [`DeveloperRepository`](src/main/java/com/devconnect/DevConnect/repository/DeveloperRepository.java) for derived queries, JPQL and native SQL.
5. Compare the [`entities`](src/main/java/com/devconnect/DevConnect/model) with the data model diagram above.
6. Finish with the [`DTOs`](src/main/java/com/devconnect/DevConnect/dto/developer) and identify what remains to complete the creation flow.

</details>

<details>
<summary><strong>About the artwork and classroom source</strong></summary>

The animated cover is a repository-hosted, looping GIF with 40 frames. A [static PNG](docs/assets/devconnect-cover.png) is available for readers who prefer no motion. Both files are generated by [`generate_banner.py`](docs/assets/generate_banner.py), using Python, Pillow and locally installed DejaVu, Liberation or Noto fonts. The app does not depend on this artwork tooling.

This learning repository adapts classroom material from [DevConnectGroupB](https://github.com/ayushsharmasst/DevConnectGroupB). It is maintained here for study and continued class work. Future upstream changes are not synchronized automatically.

</details>

---

<div align="center">

**Understand the request. Model the relationship. Build the next layer.**

Maintained by [@kartikeyajay2006](https://github.com/kartikeyajay2006) · [Back to the project](#devconnect--spring-boot-class)

</div>
