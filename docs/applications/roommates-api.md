# Roommate API

## Purpose of Document
This document is highlighting the architecture and business functionality of the roommates API microservice.

## Context
The roommates API acts as the main liason for users and our services. This API's scope consist of the following (for now):
- Creation and maintainence of user profiles
- Generating Potential matches for users
- Authentication and verification of users to access the API (this will most likely become a centralized microservice once things are off the ground)

## Request Security
The API uses a stateless Spring Security filter chain. Authentication and registration endpoints are public; other requests require a valid bearer access token. Access tokens are associated with a verified user's ID in Redis, while refresh tokens are not accepted as access tokens. Existing tokens created before this change are invalidated and users must log in again.

Requests are rate-limited to 15 per source IP in each five-second window using Redis, so the limit is shared across API instances. Geolocation is best-effort and stored once an IP is first seen. Token resolution, rate limiting, and geolocation are exposed to the filters through provider-neutral service contracts so the backing implementations can change independently. These application controls do not replace an upstream WAF or API gateway for volumetric DDoS protection. The API uses the socket peer address for rate limiting; only enable forwarded-header handling when a trusted ingress strips client-supplied forwarding headers.

Set `API_CORS_ALLOWED_ORIGINS` to a comma-separated list of UI origins in deployed environments. The development default permits all origins.

For MFA-enabled accounts, login returns `202 Accepted` with a `challengeId` and sends a challenge event to the configured email or SMS Kafka topic. The notification consumer must handle JSON fields `challengeId`, `userId`, and `verificationCode`. Submit `challengeId` and `verificationCode` in a `POST /api/v1/auth/multiFactor` JSON body to receive tokens. Challenges expire after ten minutes and can be consumed only once.

## Database Migrations
See the shared [database migration guide](../general/database-migrations.md) for the repository Gradle task and GitHub Action.

## Data Model
The data model, known as a roommate, will consist basic identifiers such as first & last name, demographics information like race and gender, location information and more. The data model will be a flat, non-circular model which will have information to be used to conduct geo-fenced searching and other API capabilities.

## Roommate Search
`roomies.search.mode` selects the search implementation and defaults to `MVP1`.

- `MVP1` uses an Atlas Search index named by `roomies.search.atlas-index` (default `roommate-search`) to match an address against `location.street`, `location.area`, and `location.country`. It does not apply a distance constraint.
- `MVP2` uses `$geoNear` with the caller's longitude and latitude, or geocodes the address with Google when coordinates are omitted. In this mode, `distance` is interpreted in miles. Google geocoding results are cached for 24 hours.
- Both modes cache search pages for 10 minutes. Result cache keys include the Mongo query type and its effective query/filter, sort, projection, and pagination inputs, so MVP1 and MVP2 results stay isolated while request fields that do not affect the Mongo query do not create duplicate entries.
- Address autocomplete and geocoding are cached centrally in Redis; autocomplete uses a 12-hour TTL for suggestions and a 5-minute TTL for empty results. Cache IDs use versioned `autocomplete:v1:`, `geocode:v1:`, and `results:v1:` namespaces, with normalized address/query data hashed rather than stored in the key. Autocomplete is cached per normalized query; the former process-local address trie is not used.
- Request constraints are validated by Jakarta Bean Validation during MVC binding and documented through OpenAPI at `/v3/api-docs` and `/swagger-ui.html`. The documentation endpoints are public; protected API calls require a bearer token. Latitude and longitude must be supplied together and remain within their decimal-degree ranges; `distance` must be positive, and `pageSize` must be between 1 and 100.

Both modes return `{ "nextToken": "...", "roommates": [...] }`, with a default page size of 20 and a maximum of 100. The token is an offset for the next page; omit it for the first page. Search results are projected to public profile fields and do not include contact details or credentials.

MVP2 requires `location.geoPoint` to be stored as GeoJSON (`{ "type": "Point", "coordinates": [longitude, latitude] }`) on roommate documents and a `2dsphere` index on `location.geoPoint`. The application derives the point when a `Location` is built or its numeric coordinates are set, but existing documents must be backfilled and the index deployed before enabling MVP2. Configure an Atlas Search index with the configured name and searchable mappings for the three MVP1 address paths before using MVP1.

Rent range and requested availability fields are present on `SearchRequest`, but are not applied yet: the roommate profile has no rent fields, and the intended matching rule for availability has not been defined.