# Classroom sync notes

## December 14 instructor update

Source: `3039df879191faca7e376c8a4fbed388683a42df` in `ayushsharmasst/DevConnectGroupB`.

- Added `@Valid` on developer creation with required-field checks matching the existing contract.
- Made the `years_of_experience` database column explicit.
- The completed lab already has DTO-based reads, fractional experience and service-layer mapping. Those implementations and response fields are retained.
- Optional experience, profile URLs and PATCH behavior remain supported; the starter's empty phone pattern is not applied to the working API.

The existing Project module, tests, README and artwork are preserved. Each instructor update is adapted onto the existing history, with the original source dates and messages and `kartikeyajay2006` as author and committer.

## December 17 instructor update

Source: `1cc56116e1a077db68da0b3a9868c73b83d8abc9`.

- Integrated `ResourceNotFoundException`, `DuplicateResourceException` and the instructor's existence-check methods.
- Added a serializable `ErrorResponseDTO` and completed validation, missing-resource and duplicate handling in `GlobalExceptionHandler`.
- Reused the previous `ApiExceptionHandler` as the base class so its existing JSON, status and constraint handling remains active through the new global advice.
- Error bodies keep `status` and `message`; domain errors also include the reason phrase, request path and UTC timestamp. Field validation adds an `errors` map.
- Added regression checks for optional fields, response serialization, HTTP status compatibility and unchanged PATCH behavior.

## December 18 instructor update

Source / last reviewed upstream commit: `3ea9776794e660ffac4ab8aa95eccc9813734730`.

- Added `PageResponseDTO`, paginated repository queries and paginated list/skill-search service methods.
- Completed the starter's missing search return, inconsistent service return type, incorrect `lower(skill entity)` expression and missing `totalPages` accessor.
- Added the instructor's generic error handler with a generic 500 message. Framework request errors retain their 400/404/405/etc. status and HTTP headers.
- Existing lab clients still get DTO arrays with no paging/sorting parameters. Supplying any of `page`, `size`, `sort` or `order` opts into the paginated DTO contract on the same URL.

### Pagination examples

```text
GET /api/v1/developers?page=0&size=20&sort=name&order=asc
GET /api/v1/developers/search?skill=Java&page=0&size=5&sort=name&order=desc
```

The response has `content`, `page`, `size`, `totalElements`, `totalPages`, `first` and `last`. Empty results return 200 with empty `content` and zero totals. Pages are zero-based; negative/non-numeric pages are rejected. Size defaults to 20, values below 1 fall back to 20, and values above 100 are capped at 100.

Sort fields: `developerId`, `name`, `email`, `phoneNumber`, `city`, `yearsOfExperience`, `createdAt`, `updatedAt`. Order is `asc` or `desc` (case-insensitive). Equal values use developer ID as a stable tie-breaker. Unsupported fields/directions return 400.

All original list routes, creation/update DTO fields, Project operations, skill queries, Postman requests, README and animations remain available.

## Verification of the combined version

- All 27 automated tests passed on H2, then all 27 passed on PostgreSQL, with no failures, errors or skipped tests.
- The unchanged Postman collection passed 29 requests and 44 assertions.
- The unchanged packaged-API checker passed 57 HTTP requests and 95 assertions, including a real application restart and data comparison.
- All original tracked file paths remain present. README, original docs/artwork, scripts, Maven configuration and ignore rules were checked byte for byte against the previous published commit. Original API test methods remain in place.
- The old user commit is an ancestor of the synced history; this is a fast-forward update, with no replacement of the previous commit history.

Machine-readable results: [upstream-sync-results.json](upstream-sync-results.json).
