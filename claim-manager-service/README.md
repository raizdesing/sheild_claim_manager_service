# Shield Mutual Insurance — Claim Manager Service

Java 21 / Spring Boot 4.2.0 / Spring Cloud 2026.0.0. This is a local-first reference implementation, not a production-certified service. The group ID retains your original `sheild_mutual_insurance` spelling.

## Run locally

1. Install Java 21, Maven 3.9+, and Docker (or use an existing local PostgreSQL instance). Use a shell in this project directory. No AWS credentials are needed for the local profile.
2. Run your existing Eureka server (8761) and Gateway (8080) in separate terminals. The gateway should include the loadbalancer starter. Existing routes do not need a rewrite filter.
3. `docker compose up -d postgres` then `docker compose ps` (wait until healthy). If port 5432 is in use, change the host port and set DB_URL accordingly.
4. `mvn clean verify` runs JUnit tests using H2 and disabled Eureka. It does not need the PostgreSQL container. `mvn spring-boot:run` starts port 8082 using the local profile and PostgreSQL.
5. Check `http://localhost:8082/actuator/health`, `http://localhost:8761`, and then run `bash scripts/smoke-test.sh` (requires curl and python3, use Git Bash/WSL on Windows). Direct calls without Gateway: `API=http://localhost:8082/api/claim-manager bash scripts/smoke-test.sh`. PowerShell users can use Postman instead. Gateway discovery may take time to refresh.
6. Stop the Java process with Ctrl+C, then `docker compose down` (keeps local data). Use `docker compose down -v` only to intentionally remove local database contents.

Local mock valid policies: POL-1001, POL-1002. Local notifications are logged without exposing the email and outbox events are marked published as a simulation. Use only fictional data. No actual email is sent. Do not use the local or integration profile on public networks.

## API contracts

All routes use POST and Content-Type: application/json. All DTOs use snake_case. Public base: `http://localhost:8080/api/claim-manager` (or port 8082 directly). Internal base: `http://localhost:8082/internal/claim-manager` (not routed by the provided Gateway).

| Operation | Request | Result |
|---|---|---|
| set_claim | `{"policy_id":"POL-1001","claim_description":"Example"}` | 201 claim_id, claim_status pending, message; 422 failed with null claim_id; 503 if policy lookup is unavailable |
| get_claim_status | `{"claim_id":"<id>"}` | 200 claim details, status and status_version |
| get_claim_status_history | `{"claim_id":"<id>"}` | 200 ordered array with previous_status, new_status, status_version, reason, source, changed_at |
| update_claim_status | `{"claim_id":"<id>","claim_status":"processed","reason":"Reviewed","expected_status_version":3}` | 200 updated claim; 409 invalid transition or stale version; local/integration only |
| validate_claim_id (internal) | `{"claim_id":"<id>"}` | 200 claim_id and valid/not_valid; valid means open for registration workflow |
| register_image_id (internal) | `{"claim_id":"<id>","image_id":"IMG-1"}` | 200 registered; 404 missing claim; 409 conflicting registration |
| ai_result_to_claim_manager (internal) | `{"image_id":"IMG-1","assessment_id":"A-1","assessment_status":"complete","version":1,"review_required":true}` | 200 accepted/duplicate/stale/ignored_manually_resolved and claim_status; 404 unknown image; 409 conflicting result. HTTP simulation only in local/integration. AWS consumes queue directly. |

Invalid request data returns 400. Cross-claim uniqueness conflicts racing across transactions may produce a database integrity error instead of 409; add API exception mapping before production. Registration retries can create duplicate claims: add a client-provided idempotency key before production. One registered image per claim in this baseline; multiple images require an explicit completion rule. Use unique assessment_id for each assessment version; same ID and version for delivery retries. Versions start at 1. Newer AI versions can revise automatic statuses until a manual reviewer marks processed. A manual technical_issue -> active change does not itself request a new AI job. Implement retry orchestration in AI Analyzer or a dedicated command later. `processed` is not payout approval. `failed` is registration response only, not a persisted status. A rejected registration cannot generate a claim status notification because there is no claim record.

## Real Policy Holder integration

`mvn spring-boot:run -Dspring-boot.run.profiles=integration` uses Eureka and a load-balanced RestClient. It expects POST /internal/policy-holder/validate_policy_id and POST /internal/policy-holder/get_customer_email. Override POLICY_VALIDATION_PATH and POLICY_EMAIL_PATH to match the actual service. Both requests contain policy_id. Responses: `{"policy_id":"POL-1001","status":"valid"}` or `not_valid`, and `{"policy_id":"POL-1001","email":"customer@example.invalid"}`. No direct Policy Holder database connection is made.

## Database and event guarantees

Tables: claims, claim_images, assessments, claim_status_history, outbox_events. UUID strings for claim/event/history; externally generated policy/image/assessment strings. Claim row pessimistic locks serialize transitions; status history and outbox are committed together. Outbox locks prevent concurrent publishers from processing a row simultaneously, but a crash after SQS send and before commit can duplicate a notification. Notification Manager must deduplicate by event_id and use status_version to handle out-of-order messages. Relay retries with bounded exponential delay; operational alerts and retention/parking for permanently failed events are still needed. The relay holds a DB lock while calling external services, adequate for this lab baseline but not ideal for high throughput. Use explicit Flyway migrations, database foreign keys/indexes, least-privilege DB users and audit controls before cloud deployment. The aws profile uses schema validation, so the database schema must already exist (do not point the local profile at your real RDS).

## AWS and CI/CD preparation

The aws profile consumes standard AI result SQS messages and publishes standard notification SQS messages. Only delete an AI message after the service transaction returns successfully; failed messages remain for redelivery and configured DLQ. Configure queue redrive, visibility and alarms in AWS. Notification messages contain event_id, claim_id, status, email, status_version, occurred_at. The SDK uses its default credentials provider chain; assign the EC2 instance role, do not embed keys. Account 2 role needs receive/delete on its AI result queue, send on Account 5 notification queue; Account 5 queue resource policy must allow the Account 2 role (and Account 4 must be allowed to publish to Account 2 result queue). Include KMS permissions if needed. Set DB_URL, DB_USER, DB_PASS, EUREKA_URL, AWS_REGION, AI_RESULT_QUEUE_URL, CLAIM_NOTIFICATION_QUEUE_URL. Use private network connectivity and TLS. `SPRING_PROFILES_ACTIVE=aws` activates this mode. This is not yet safe to expose: implement authentication/authorization (customer ownership, reviewer role, service identity), protected gateway and network rules. Manual update HTTP endpoint is deliberately absent from aws profile until reviewer authentication is implemented. Other endpoints also require authentication before deployment. Test using a non-production AWS account.

Dockerfile builds an executable JAR. GitHub Actions CI runs Maven verify then docker build. It does NOT deploy. For CD add GitHub OIDC -> limited AWS deployment role, ECR push with commit SHA tag, launch template update and EC2 Auto Scaling instance refresh, deployment health checks and rollback. Use environment approvals and avoid static AWS access keys. Confirm your organization's account IDs, networking, launch templates, registry, queue URLs, security and secrets before enabling deployment.

## Verification status

Source code generated for the requested project. Standalone Java status rules can be verified without Maven; full Maven/Spring tests, Docker and AWS integration require execution on your workstation or CI. No AWS resources were contacted or changed. The H2 test does not replace the PostgreSQL smoke test.

## v2 — Centralized exception management

Added `exception/ErrorCode.java`, `ClaimException.java`, and `GlobalExceptionHandler.java`. The handler returns stable HTTP error codes and sanitized JSON fields `timestamp`, `status`, `error_code`, `message`, `error_id`, and `field_errors`. The `error_id` is a per-error diagnostic identifier, not distributed tracing. The existing invalid-policy registration response (422, null claim_id, failed) and claim-validation response (200, not_valid) are deliberately unchanged. Invalid JSON and invalid request fields return 400, missing claims/images 404, conflicting state/versions 409, malformed upstream responses 502, and temporary database or Policy Holder failures 503. Unexpected failures return 500 without internal messages or stack traces. Existing SQS retry/DLQ and outbox retry logic is unchanged; MVC advice does not handle background workers or Gateway-generated errors.

Run `mvn clean verify` or `mvn -Dtest=ExceptionHandlingTest test`. The new MockMvc standalone tests exercise validation, malformed JSON, not-found, invalid-policy compatibility, dependency/database outages, unexpected failures and unsupported methods. Standalone MVC tests use default camelCase request naming; actual application uses configured snake_case. No new Maven dependency is required beyond the existing project. The full Maven suite has not been executed in the generation environment (Maven unavailable).

Example (direct local service):

```bash
curl -i -X POST http://localhost:8082/api/claim-manager/get_claim_status \
  -H 'Content-Type: application/json' -d '{"claim_id":"does-not-exist"}'
```

Expected HTTP 404 with error_code CLAIM_NOT_FOUND. Do not intentionally disrupt production databases or services to test failure handling. Before production: align Gateway errors and authentication/authorization, define bounded outbox retries and alerting, and add distributed trace IDs and fault-injection tests.


## V3 — String business status fields

All business status fields in the entities and DTOs now use `String`. `ClaimStatus.java` and `AssessmentStatus.java` are removed; `ErrorCode` is unchanged. Policy validation, claim validation and image registration already used strings; notification, history, claim update and AI assessment contracts now use strings too. Email handling is unchanged. No additional dependencies.

`StatusRules.normalize` compares text case-insensitively, trims surrounding space, and treats spaces, underscores and dashes equivalently. It also recognizes `Completed` as `complete`, `Invalid` as `not_valid`, and joined spellings such as `UnderReview`. This is deterministic text matching, not natural-language understanding. Claim state and outgoing notification values remain canonical lowercase snake_case. Original AI assessment text is stored for auditing. Any nonblank AI assessment string of at most 255 characters is accepted at the status-field level; if its normalized meaning is not `complete`, it maps to `technical_issue` (all other request and lifecycle validations remain). Duplicate assessment comparisons use normalized text. Manual updates must still follow allowed state transitions (unknown status -> HTTP 409); unknown policy validation status -> HTTP 502, not an invalid-policy rejection. Null/blank/oversized incoming status strings are invalid requests. Other services must implement their own compatible interpretation if they consume noncanonical strings.

**Existing database warning:** JPA may have created enum-derived CHECK constraints in the previous schema. Changing Java fields to String and removing `@Enumerated` does not reliably remove existing constraints. For a new disposable local database, create a fresh database (do not delete your real data). For an existing database, inspect the relevant constraints and column types and use a reviewed migration to remove or revise enum-specific constraints on `claims.claim_status`, `assessments.assessment_status`, `claim_status_history.previous_status`, `claim_status_history.new_status`, and `outbox_events.status` as necessary. Do not remove unrelated integrity constraints. Back up existing data first; no database migration has been executed. The AWS profile uses schema validation.

The V3 refactor retains V2's public entity fields and no-argument constructors; encapsulation is a separate refactoring. Maven and Docker are not available in the generation environment; standalone Java normalization/status tests were executed, but run `mvn clean verify` and the smoke test on your workstation before deployment.
