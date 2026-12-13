# Lab 01 verification

Group: **B**. Checked on **13 December 2026 (IST)** against the completed repository source.

## What was actually run

| Check | Result |
| :--- | :--- |
| Maven tests with the default H2 test profile | 18 tests, 0 failures, 0 errors, 0 skipped |
| `clean verify` with a separate PostgreSQL test database | 18 tests, 0 failures, 0 errors, 0 skipped; executable jar built |
| Packaged application with PostgreSQL | Started successfully; health endpoint returned `200` |
| `scripts/verify_api.py` against the packaged jar | 57 HTTP requests, 95 assertions; passed |
| Actual application stop/start using the same PostgreSQL database | Developer, project and membership data matched their pre-restart responses |
| Postman collection executed with Newman | 29 requests, 44 assertions, 0 failures |

The verified environment used OpenJDK **21.0.13**, Maven Wrapper **3.10.0**, Spring Boot **4.1.2**, PostgreSQL **17.12**, and Newman **6.2.3**. The Maven Java target remains **17**. PostgreSQL ran locally in an isolated instance with password authentication, separate application/test databases and no production data.

The Postman collection's last folder was executed as a reread check during its automated run. The separate Python check performed the **real process restart**, so persistence verification does not depend on manually assuming a restart happened.

## API checklist

- [x] Developer create, list, retrieve, full update and partial update.
- [x] Project create, list, retrieve, full update and partial update.
- [x] Matching and nonmatching skill searches for both modules.
- [x] Case-insensitive skill matching and distinct results from relationship joins.
- [x] Projects returned through ownership and membership, including both at once without duplicates.
- [x] Known developer with no projects returns `[]`; unknown developer returns `404`.
- [x] Unknown record IDs and related skill/developer IDs handled correctly.
- [x] Duplicate email, phone, profile URL, same-owner project title and membership conflicts.
- [x] Full updates preserve IDs and creation timestamps while replacing editable values.
- [x] PATCH preserves omitted fields; optional explicit nulls clear values.
- [x] Required nulls and null collection replacements are rejected.
- [x] Empty arrays clear skills or memberships.
- [x] Member role changes keep membership ID and original join time.
- [x] Invalid enum values, generated request fields and incomplete full updates are rejected.
- [x] Rejected updates roll back without changing the saved record.
- [x] Response DTOs contain bounded relationship summaries and no recursive entity graphs.
- [x] Updated data is read back through the API and survives a full application restart.

## Assignment coverage

| Assignment section | Where it is completed |
| :--- | :--- |
| 1. Group starter and structure | Group B package and entity relationships retained; configuration in `src/main/resources/application.properties` |
| 2. Both controller modules | `DeveloperController` and `ProjectController`: 13 required routes |
| 3. DTO contracts | `dto/developer` and `dto/project`; operation-specific request types, shared field definitions and response summaries |
| 4. Service logic and mapping | `DeveloperServiceImpl` and `ProjectServiceImpl`; transactional JPA persistence and entity-ID resolution |
| 5. Repository methods | Standard `JpaRepository` operations, derived existence checks and parameter-bound JPQL for relationship searches |
| 6. Verification | HTTP tests, PostgreSQL run, Postman collection and the real restart script |
| 7. Submission materials | README, [setup](setup.md), [field contracts](api.md), [Postman collection](DevConnect-Lab01.postman_collection.json) and checked-in [results](verification-results.json) |

**Incomplete work within Lab 01: none known.** Authentication and pagination are outside the assignment scope. No additional feature or deployment is needed to review these two local API modules.

## Reproduce the checks

```bash
bash ./mvnw clean verify
```

This runs the 18 tests using H2 and builds the jar. [Setup instructions](setup.md) also show how to run the same tests on a disposable PostgreSQL database.

After configuring the normal PostgreSQL connection and inserting the sample skills:

```bash
python3 scripts/verify_api.py --skill-id 1 --skill-id 2
```

Use the actual catalog IDs. The observed final output was:

```text
HTTP CRUD, DTO, search, relationship and failure checks passed. Restarting the application...
PASS: 57 HTTP requests, 95 assertions, application restart verified.
```

For the imported Postman collection, use the setup guide's variable values and folder order. If Newman is already installed, the equivalent CLI command is:

```bash
newman run docs/DevConnect-Lab01.postman_collection.json
```

The default URL is `http://localhost:8080`; customize the collection variables for your local port and skill IDs. The collection and Python checker create sample lab records, so repeat runs use different profile/project values rather than overwriting earlier ones.

## Submission

Repository to submit: <https://github.com/kartikeyajay2006/springboot-Class>

Assignment form: <https://forms.gle/q7ZYxrNwAwsBNYpT9>

The repository contains the source and review materials. Submitting the repository link through the student form is a separate student action.
