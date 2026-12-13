<div align="center">

<img src="docs/assets/devconnect-cover.gif" alt="DevConnect: learning backend engineering, with animated connections between developers, skills and projects." width="1200" />

# DevConnect · Spring Boot Class

**From an HTTP request to a relational database. Follow the whole journey.**

A classroom backend for exploring developer profiles, technical skills and project collaboration.

[![Java](https://img.shields.io/badge/Java-17-182334?style=flat-square&logo=openjdk&logoColor=C4F863)](pom.xml)
[![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.1.2_declared-182334?style=flat-square&logo=springboot&logoColor=C4F863)](pom.xml)
[![PostgreSQL](https://img.shields.io/badge/Database-PostgreSQL-182334?style=flat-square&logo=postgresql&logoColor=99B4FF)](src/main/resources/application.properties)
[![Status](https://img.shields.io/badge/Status-In_progress-C4F863?style=flat-square&labelColor=182334)](#current-status)

[Explore the code](src/main/java/com/devconnect/DevConnect) · [Architecture](#architecture) · [Current status](#current-status) · [Static cover](docs/assets/devconnect-cover.png)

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

## Architecture

```mermaid
flowchart LR
    Client["HTTP client"] --> Controller["Controller\nRoutes + response codes"]
    Controller --> Service["Service\nApplication logic"]
    Service --> Repository["Repository\nSpring Data JPA"]
    Repository --> Database[("PostgreSQL")]
    Request["Request DTO"] -.-> Controller
    Service -.-> Response["Response DTO\nIn progress"]

    classDef accent fill:#182b22,stroke:#89b747,color:#e7f6d1;
    classDef standard fill:#142034,stroke:#7891bc,color:#e9effb;
    class Controller,Service,Repository accent;
    class Client,Database,Request,Response standard;
```

The current code uses DTOs for the developer creation path under construction. Read endpoints still return entities directly.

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

## Current status

> [!IMPORTANT]
> **This is an in-progress classroom snapshot.** The imported source has compile errors in `DeveloperServiceImpl.addDeveloper`: it references `newDeveloper` before declaration and returns an entity where a response DTO is required. The application must be corrected before the documented endpoints can run. A successful build or deployment is not claimed.

| Area | State |
| :--- | :--- |
| Controllers and layered structure | Present |
| JPA entities and relationships | Present |
| Database password | Read from `DB_PASSWORD` |
| Developer creation and response DTO | Incomplete; blocks compilation |
| Replace and partial update methods | Stubs returning `null` |
| Automated tests | One Spring context smoke test; no passing result verified |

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

---

<div align="center">

**Understand the request. Model the relationship. Build the next layer.**

Maintained by [@kartikeyajay2006](https://github.com/kartikeyajay2006)

</div>
