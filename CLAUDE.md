# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project

Task Manager REST API built with Spring Boot **4.0.6** on Java **21**. A JWT-based auth layer is being added as a learning exercise — see `SECURITY_ROADMAP.md`, which is the source of truth for that in-progress work and its constraints (the owner is implementing auth themselves and asked not to be handed full solutions).

## Commands

Use the Maven wrapper (`./mvnw`); do not assume a system `mvn`.

- Build / compile: `./mvnw clean compile`
- Run the app: `./mvnw spring-boot:run` (serves on `:8080`)
- Package: `./mvnw clean package`
- All tests: `./mvnw test`
- Single test class: `./mvnw test -Dtest=TaskServiceTest`
- Single test method: `./mvnw test -Dtest=TaskServiceTest#methodName`

There is no separate lint step; the compiler + Lombok annotation processing is the build gate.

### Recompile gotcha
Lombok-generated code and JPA `@Table`/entity mappings are baked in at compile time. After editing an entity or any annotated class, a hot reload of a running process will **not** pick it up — do a fresh `./mvnw` build/restart. (This has already caused confusion once: a stale `User.class` kept the old table mapping after the source was edited.)

## Architecture

Classic layered Spring MVC: **Controller → Service → Repository**, with DTOs at the boundary and entities never leaving the service layer.

- **Controllers** (`controller/`) are thin — validate (`@Valid`) and delegate. `TaskController` owns `/api/v1/tasks` (POST, GET list with `completed`/`sortBy`/`order` query params, GET/{id}, PATCH/{id}, PATCH/{id}/complete, DELETE/{id}). The `/api/v1` versioning prefix is a convention to follow for new endpoints (including the planned `/api/v1/auth/**`).
- **`TaskService`** holds all business logic: DTO↔entity mapping (`toResponse`), filtering/sorting for the list endpoint, and `TaskNotFoundException` on missing IDs.
- **DTOs** (`dto/`): `CreateTaskRequest`, `UpdateTaskRequest` (PATCH semantics — only non-null fields are applied), `TaskResponse`. Entities (`model/`) are never returned directly.
- **Exceptions**: `GlobalExceptionHandler` (`@RestControllerAdvice`) maps domain exceptions to `ErrorResponse`. Add new mappings here rather than handling errors in controllers.

### The TaskRepository swap (most important detail)
`TaskService` depends on a **custom `TaskRepository` interface** (`save`/`findById`/`findAll`/`deleteById`), not on Spring Data directly. Two implementations exist:

- `InMemoryTaskRepository` — `@Repository`, `ConcurrentHashMap`-backed. The original/fallback.
- `DatabaseTaskRepository` — `@Primary`, extends **both** `JpaRepository<Task, Long>` and the custom `TaskRepository`, so Spring Data auto-implements it and `@Primary` makes it the injected bean.

Because the JPA repo is `@Primary`, **persistence is the active path**; the in-memory impl stays wired but unused unless `@Primary` is moved. When changing persistence behavior, know which impl you're affecting — the service is agnostic by design.

### Persistence / config
H2 in-memory DB (`application.yaml`): URL `jdbc:h2:mem:taskdb`, user `mike` / password `boss`, `ddl-auto: create-drop` (schema rebuilt every boot, data is ephemeral). H2 console enabled at `/h2-console`. `StartUpRunner` (`CommandLineRunner`) seeds users on startup when the table is empty.

## Spring Boot 4.x specifics (don't apply 3.x patterns blindly)

- Starters use the new names: `spring-boot-starter-webmvc` (not `-web`), and tests use `spring-boot-starter-webmvc-test` / `spring-boot-starter-validation-test`.
- `WebSecurityConfigurerAdapter` is gone — security is configured via `@Bean SecurityFilterChain` + `@Bean AuthenticationManager`. The `HttpSecurity` DSL is lambda-based.
- All persistence/validation imports are `jakarta.*`.
- JWT uses **jjwt 0.12.6** (API differs from 0.11.x); deps are present but not yet wired in.
- See the "Gotchas" section of `SECURITY_ROADMAP.md` for two live traps: `USER` is a reserved word in H2 (entities must map to a non-reserved table name, e.g. `users`), and defining a `PasswordEncoder` bean disables Boot's auto-generated default login.