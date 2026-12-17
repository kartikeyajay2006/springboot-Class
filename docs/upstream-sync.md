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
