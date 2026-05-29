# Spring Security JWT — Learning Roadmap

## Context

You're adding auth to your Task Manager API as a 2-hour learning exercise. Goal: hands-on understanding of how Spring Security + JWT fit together. You're following Baeldung's "Spring Security JWT" article and Googling as you go.

**You explicitly asked Claude not to solve it for you.** This file is a roadmap of milestones with verification steps — not code or class designs. When you get stuck, ask a targeted question rather than asking for the answer.

## What you're starting with

- Spring Boot **4.0.6**, Java **21** (very new — see Gotchas below)
- Endpoints under `/api/v1/tasks` (POST, GET, GET/{id}, PATCH/{id}, PATCH/{id}/complete, DELETE/{id})
- In-memory Task repo (no JPA yet, no datasource configured)
- No User entity, no security code

## Scope (what you committed to)

1. JWT login endpoint
2. At least one protected endpoint (your existing Task endpoints will do)
3. One role check (e.g., only ADMIN can DELETE)
4. **Users stored in a real DB** (JPA + H2) — your choice

Anything past this (refresh tokens, password reset, account lockout, refresh rotation, OAuth) is out of scope for today.

## Milestone checklist

Work top-to-bottom. Verify each milestone works before moving on — half-working security is worse than none.

### M1 — Add dependencies & confirm baseline
- [ ] Add to `pom.xml`: `spring-boot-starter-security`, `spring-boot-starter-data-jpa`, `com.h2database:h2`, a JWT lib (Baeldung uses `io.jsonwebtoken:jjwt-api/impl/jackson` 0.12.x).
- [ ] Boot the app. **Verify**: every existing endpoint now returns 401, and the console logs a generated security password. That proves Spring Security is wired in.

### M2 — Users in the database
- [ ] Configure H2 in `application.yaml` (url, username, password, ddl-auto, enable the H2 console).
- [ ] Create a `User` entity (id, username, password, role/roles) and a Spring Data repository. **Don't name the table `user`** — it's a reserved word in H2 and every query against it fails to parse. Map it to a non-reserved name (see Gotchas).
- [ ] Expose a `PasswordEncoder` bean (BCrypt) now — you need it to encode the seed passwords below. (M3 also references this bean; it just has to exist by here.) Heads-up: adding this bean silently breaks the auto-generated `user` login from M1 (see Gotchas), which is fine — you're about to replace it with your own users.
- [ ] Seed 1–2 users on startup (a `CommandLineRunner` is the simplest path). **Passwords must be BCrypt-encoded** — don't store plaintext.
- [ ] Add a **minimal `SecurityFilterChain`** that permits `/h2-console/**` (and allows same-origin frames + skips CSRF for that path). Without this, the H2 console sits behind a login you can no longer pass (see Gotchas), so the verify step below is impossible. This is a throwaway chain — M5 replaces it with the real stateless/JWT one.
- [ ] **Verify**: hit `/h2-console`, see your users, confirm the password column looks like a `$2a$...` hash.

### M3 — Plug your users into Spring Security
- [ ] Implement `UserDetailsService` backed by your repo.
- [ ] Expose an `AuthenticationManager` bean (the `PasswordEncoder` bean already exists from M2).
- [ ] Extend the minimal filter chain from M2: allow form login or basic auth using your DB users so you can verify the wiring before JWT (keep the `/h2-console/**` permitAll).
- [ ] **Verify**: basic auth with one of your seeded users hits a Task endpoint successfully; wrong password returns 401.

### M4 — Issue JWTs from a login endpoint
- [ ] Build a `JwtService` (or whatever name) that can `generateToken(userDetails)` and `extractUsername(token)` / `isValid(token, userDetails)`.
- [ ] Put the secret + expiry in `application.yaml` (`@Value`-injected). **Don't hardcode the secret in Java.**
- [ ] Add an `AuthController` with `POST /api/v1/auth/login` that takes `{username, password}`, authenticates via `AuthenticationManager`, and returns `{token}`.
- [ ] **Verify**: `curl -X POST .../auth/login` with valid creds returns a JWT; decode it at jwt.io and confirm the subject/expiry look right.

### M5 — Validate JWTs on every other request
- [ ] Write a `OncePerRequestFilter` that: reads `Authorization: Bearer ...`, validates the token, loads the user, and sets `SecurityContextHolder` if valid.
- [ ] Register it in your `SecurityFilterChain` **before** `UsernamePasswordAuthenticationFilter`.
- [ ] Configure your filter chain: stateless sessions, CSRF disabled (for an API), `/api/v1/auth/**` and `/h2-console/**` permitAll, everything else authenticated.
- [ ] **Verify**: Task endpoints return 401 without a token, 200 with a valid token, 401 with a tampered/expired token.

### M6 — One role check
- [ ] Give your seeded users different roles (e.g., one `USER`, one `ADMIN`).
- [ ] Protect `DELETE /api/v1/tasks/{id}` so only `ADMIN` can call it. Two viable paths — pick one and learn why:
  - URL-based: `.requestMatchers(HttpMethod.DELETE, "/api/v1/tasks/**").hasRole("ADMIN")` in the filter chain.
  - Annotation-based: enable `@EnableMethodSecurity` and add `@PreAuthorize("hasRole('ADMIN')")` on the controller method.
- [ ] **Verify**: USER token → DELETE returns 403; ADMIN token → DELETE returns 204.

## Decisions you'll bump into (think before you Google)

- **Where to put the auth endpoint** — `/api/v1/auth/login` keeps it consistent with your existing versioning.
- **Token expiry** — 15 min vs 24 hours? For learning, long is fine; in real life, short + refresh tokens.
- **Role naming** — Spring Security expects `ROLE_ADMIN` in the authority but `hasRole("ADMIN")` in checks. Mismatches here are the #1 thing people Google.
- **Storing roles** — single `String role` column, or `@ElementCollection Set<String>`? Single is fine for one role.
- **What goes in the JWT claims** — username (subject) is mandatory; roles are optional but common. If you put roles in the token you don't have to hit the DB on every request, but you also can't revoke them mid-token-life.

## Spring Boot 4.x gotchas (Baeldung is mostly written for 3.x)

- **`WebSecurityConfigurerAdapter` is gone.** Configure security via a `@Bean SecurityFilterChain` and a `@Bean AuthenticationManager`. If a tutorial shows `extends WebSecurityConfigurerAdapter`, it's stale.
- **Imports are `jakarta.*`**, not `javax.*` (true since SB 3.x).
- **`HttpSecurity` DSL uses lambdas** — `.csrf(csrf -> csrf.disable())`, not `.csrf().disable()`.
- **jjwt 0.12.x** changed its API significantly from 0.11.x. Check which version Baeldung's snippets target. Builder methods like `setSubject` became `subject`, parsing changed to `Jwts.parser().verifyWith(key).build()`.
- **H2 console + CSRF + frame options** — to load the H2 console while Spring Security is on, you'll need to permitAll its path AND allow same-origin frames. You'll Google this.
- **`USER` is a reserved word in H2.** An `@Entity class User` with no `@Table` maps to a table literally named `user`, and H2 rejects even `select count(*) from user` with a syntax error. Give the table a non-reserved name via `@Table` (e.g. `users`). Bonus: this also bites you later if you move to Postgres, so fix it now.
- **Defining a `PasswordEncoder` bean disables the M1 default login.** With *no* encoder bean, Boot stores the auto-generated password as `{noop}<uuid>` and `user` + that password works. The moment a `PasswordEncoder` bean exists, Boot stores the generated password un-prefixed and authenticates it *through your encoder* — so the same credentials now fail, and you'll see the log line `Encoded password does not look like BCrypt`. This is expected: once you're seeding your own BCrypt users you authenticate as them, not the default `user`. Just know that between adding the encoder (M2) and permitting the console path, `/h2-console` is unreachable because that broken default login is the only thing guarding it.

## Verification (end-to-end)

After M6, run this sequence and all should pass:

1. `POST /api/v1/auth/login` with USER creds → 200, JWT returned.
2. `GET /api/v1/tasks` with no header → 401.
3. `GET /api/v1/tasks` with `Authorization: Bearer <user-token>` → 200.
4. `DELETE /api/v1/tasks/1` with user token → 403.
5. Log in as ADMIN, repeat DELETE → 204.
6. Mutate one character of a valid token, retry GET → 401.
7. Wait past expiry, retry → 401.

## Files you'll likely create (just a heads-up, not a prescription)

A `config/` package for your `SecurityConfig`, a `security/` or `auth/` package for the JWT filter + service, an `auth/` controller + DTOs, a `user/` package mirroring your `model/`/`repository/` style. Match the conventions already in the codebase.

## When to ask Claude

Good questions: "I'm getting `403` even with the ADMIN token — what's the most likely cause?" or "Should the JWT filter run before or after `UsernamePasswordAuthenticationFilter` and why?"

Less useful: "Write the SecurityConfig for me." (You asked not to.)
