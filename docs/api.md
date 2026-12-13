# API contracts

Base URL: `http://localhost:8080`. JSON requests use `Content-Type: application/json`. The Developer and Project controllers accept request DTOs and return response DTOs; persistence entities never form their HTTP contracts.

## Endpoints and status codes

| Method | Developer route | Project route | Success |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/developers` | `/api/v1/projects` | `201` + response DTO + `Location` header |
| `GET` | `/api/v1/developers` | `/api/v1/projects` | `200` + DTO array |
| `GET` | `/api/v1/developers/{id}` | `/api/v1/projects/{id}` | `200` + response DTO |
| `PUT` | `/api/v1/developers/{id}` | `/api/v1/projects/{id}` | `200` + replaced DTO |
| `PATCH` | `/api/v1/developers/{id}` | `/api/v1/projects/{id}` | `200` + updated DTO |
| `GET` | `/api/v1/developers/search?skill=Java` | `/api/v1/projects/search?skill=Java` | `200` + DTO array |

`GET /api/v1/projects/developer/{developerId}` returns the projects that the developer owns **or** has joined. A project that matches both relationships appears once.

- Empty lists/searches return `200` with `[]`.
- An unknown record or referenced skill/developer ID returns `404`.
- A known developer with no projects gets `200 []`; an unknown developer gets `404`.
- Missing required values, explicit forbidden nulls, malformed JSON, unknown request properties and invalid enum values return `400`.
- Duplicate profiles, duplicate memberships and an existing owner's duplicate project title return `409`.

`GET /health` and `GET /api/v1/status` are the starter's additional health routes.

## Developer create and full update

`CreateDeveloperRequestDTO` and `UpdateDeveloperRequestDTO` use the same complete field contract. `PatchDeveloperRequestDTO` shares the field definitions but uses setter presence to distinguish omissions from explicit nulls.

| Request field | Type | Create / PUT behavior |
| :--- | :--- | :--- |
| `name` | string | Required, nonblank, up to 100 characters |
| `email` | string | Required valid email, up to 255 characters; trimmed and stored lowercase |
| `phoneNumber` | string | Required, nonblank, up to 30 characters |
| `bio` | string | Required, nonblank, up to 2,000 characters |
| `city` | string or null | Optional, up to 255 characters |
| `yearsOfExperience` | number or null | Optional; finite number from 0 through 60, including fractions |
| `gitHubUrl` | string or null | Optional profile value, up to 255 characters |
| `linkedInUrl` | string or null | Optional profile value, up to 255 characters |
| `skillIds` | array of positive integers | Existing skill IDs, no duplicates; omitted means `[]` |

Example creation body; replace skill IDs with your catalog values:

```json
{
  "name": "Aarav Sharma",
  "email": "aarav@example.com",
  "phoneNumber": "9876543210",
  "bio": "Learning Java and Spring Boot.",
  "city": "Delhi",
  "yearsOfExperience": 1.5,
  "gitHubUrl": "https://github.com/example",
  "linkedInUrl": null,
  "skillIds": [1, 2]
}
```

`gitHubUrl` retains the starter DTO's spelling and maps to the entity's `githubInURL` property. `linkedInUrl` maps to `linkedInURL`. These values are stored as trimmed profile strings; no external URL is fetched.

The response includes these scalar profile fields, **`developerId`**, **`createdAt`**, **`updatedAt`**, and **`skills`** instead of `skillIds`. Each skill is a bounded summary:

```json
{
  "skillId": 1,
  "name": "Java",
  "category": "Language"
}
```

No owned-project or enrolled-project entity collections are serialized in the developer response. The fields above describe the JSON shape; IDs and ISO date/time strings come from the saved record.

## Project create and full update

| Request field | Type | Create / PUT behavior |
| :--- | :--- | :--- |
| `title` | string | Required, nonblank, up to 150 characters |
| `description` | string | Required, nonblank, up to 4,000 characters |
| `status` | enum string | Required: `OPEN`, `IN_PROGRESS`, `COMPLETED` or `CANCELLED` |
| `ownerId` | positive integer | Required ID of an existing developer |
| `members` | array of membership requests | Omitted means `[]`; replaces membership list on PUT |

Each membership accepts `developerId` and `memberRole`. The developer must exist and appear only once per project. The role defaults to `CONTRIBUTOR` when omitted; an explicit null is rejected. Other role values are `OWNER`, `ADMIN` and `MENTOR`.

```json
{
  "title": "DevConnect",
  "description": "A developer collaboration API.",
  "status": "OPEN",
  "ownerId": 1,
  "members": [
    { "developerId": 2, "memberRole": "CONTRIBUTOR" }
  ]
}
```

The response contains `projectId`, `title`, `description`, `status`, `owner`, `members`, `createdAt` and `updatedAt`. Relationships use summaries:

```json
{
  "owner": { "developerId": 1, "name": "Aarav Sharma" },
  "members": [
    {
      "developerId": 2,
      "name": "Meera Singh",
      "memberRole": "CONTRIBUTOR",
      "joinedAt": "2026-12-13T15:30:00"
    }
  ]
}
```

This is an example of the relationship fields, not a complete captured response. Ownership is controlled by `ownerId`; the membership list is separate and is not populated automatically. Changing an existing member's role keeps its membership ID and original `joinedAt`. Removing a member removes that association from the database.

## PUT versus PATCH

**PUT replaces the editable representation.** All required fields must be supplied again. Optional developer fields omitted from PUT are cleared, and omitted `skillIds` / `members` become empty lists. The existing record ID and creation timestamp are preserved.

**PATCH changes only supplied fields.** For example:

```json
{ "city": null, "bio": "My updated bio." }
```

This clears the developer's optional city and updates the bio. Name, email, phone, URLs, experience and skills remain unchanged.

```json
{ "status": "COMPLETED" }
```

This changes a project's status without replacing its title, description, owner or memberships.

| PATCH input | Behavior |
| :--- | :--- |
| Omitted field | Keep existing value |
| `null` for `city`, `yearsOfExperience`, `gitHubUrl`, `linkedInUrl` | Clear the optional value |
| `null` for required developer fields | `400`; original record stays unchanged |
| `null` for a project scalar field or either collection | `400` |
| `"skillIds": []` | Clear developer skills |
| `"members": []` | Remove all project memberships |
| Nonempty `skillIds` / `members` | Replace that relationship list |
| `{}` | No editable fields change; update time may advance |

String values are trimmed. Blank optional strings are treated as cleared values. Neither module accepts IDs, creation timestamps, update timestamps or membership join times as writable request properties. Updates preserve server-managed fields, and the server refreshes `updatedAt`.

## Search and conflict rules

Skill searches use an exact, case-insensitive skill name after trimming. A developer matches through `Developer.skills`. A project matches through the skills of its **owner or any enrolled member**, because those are the relationships in the Group B model. Projects do not have an invented independent skill collection. JPQL uses `distinct` to avoid duplicate results from joins.

Developer email comparisons are case-insensitive. Phone numbers and non-null profile values must also be unique after trimming. Optional profile values may be null on multiple records. A project title is unique **for the same owner**, with a case-sensitive, trimmed comparison; another owner can use the same title. A developer may have only one membership per project.

Invalid changes roll back as one transaction, including failed relationship replacements and duplicate updates. No partial change is saved from a rejected request.

## Try it

The [29-request Postman collection](DevConnect-Lab01.postman_collection.json) includes both modules, success and failure examples, and saved ID variables. The [automated equivalent](../scripts/verify_api.py) performs a real application restart. The [verification notes](verification.md) describe the actual run and assignment coverage.
