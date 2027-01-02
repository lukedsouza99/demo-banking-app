
# LEARNINGS

## Week 1: Core banking app and Docker basics

### What I built
A Spring Boot 4 (Java 21) REST API backed by Postgres running in Docker. Users can register,
log in with HTTP Basic, view their own accounts and transfer money between accounts. All data is fake.

- **Postgres in Docker Compose.** The database name and credentials live in a git-ignored `.env`.
  `docker-compose.yml` reads them with `${VAR}` interpolation, which Compose does itself when it
  parses the file. A committed `.env.example` documents the variables without leaking secrets.
  Data is kept in a named volume so it survives `docker compose down` (only `down -v` removes it).
- **Layers.** Entities (JPA/Hibernate) map tables, Spring Data repositories ("accessors") query them,
  services hold the logic, and controllers handle HTTP. DTOs (Java records) define what goes in and
  out of each endpoint, so entities are never exposed directly.
- **Authentication.** Spring Security with a `SecurityFilterChain`, BCrypt password hashing and a
  `UserDetailsService` that loads users from Postgres. Basic auth sends `Authorization: Basic base64(user:pass)`
  on every request. Base64 is encoding, not encryption, so this needs HTTPS outside a local demo.
  The filter chain decodes the header, `DaoAuthenticationProvider` calls my `UserDetailsService`, and
  `PasswordEncoder.matches` compares the password to the stored hash. Sessions are stateless and CSRF
  is disabled, because there are no cookies for a browser to misuse.
- **Endpoints.** `POST /register`, `GET /accounts`, `GET /accounts/{id}` and `POST /transfers`.

### Security decisions worth remembering
- **The server decides whose data to return.** The username always comes from the authenticated
  `Principal`, never from the URL or body.
- **Ownership checks live in the query.** `findByIdAndOwnerUsername` returns an empty result for
  someone else's account, exactly as if it didn't exist. I return **404, not 403**, so an attacker
  can't learn which account ids exist. This is the fixed version of the broken access control flaw
  I plant on the baseline branch in Week 4.
- **Mass assignment avoided.** Request DTOs only contain the fields a client is allowed to set.
  Responses never include the password hash.
- **Passwords stay out of logs.** `RegisterRequest.toString()` is overridden, because a record's
  default `toString` would print the password.
- **Clean errors.** A `@RestControllerAdvice` returns short fixed messages (400, 404, 409, 422) and
  never raw exception text, SQL or stack traces.


### Transfers: atomicity, races and deadlocks
A transfer debits one account, credits another and records a transaction, all in one
`@Transactional` method, so any failure rolls everything back. I don't catch exceptions inside it,
because swallowing a runtime exception would commit a half-finished transfer.

To stop two simultaneous transfers both passing the funds check (a race condition), the accounts are
loaded with a pessimistic lock (`SELECT ... FOR UPDATE`). Opposite transfers (A to B and B to A) could
deadlock if each locked its own source first, so both accounts are always locked in ascending id order.
Known trade-off: the locks are taken before the ownership check, so a non-owner could briefly hold a
lock on another user's account. Checking ownership first would avoid that.

### To revisit
- Look accounts up by owner id instead of username, using a custom `UserDetails` that carries the id,
  with a `V2__` migration indexing `accounts.owner_id`.
- Check ownership before taking row locks in transfers.
- Handle the concurrent duplicate-registration race (currently caught as a 409 by the constraint handler).


## Week 2: Containerising the app securely

### What I built
A multi-stage `Dockerfile` that builds the jar in a Maven + JDK 21 stage and ships only a JRE and the
jar. The image runs as a non-root user and its base images are pinned by digest. An `app` service in
`docker-compose.yml` runs it alongside Postgres. I also built an image with Spring Boot buildpacks to compare.

| Image | Size | Runs as | Has a shell and tools |
|---|---|---|---|
| Single-stage (`Dockerfile.naive`) | 759 MB | root | yes |
| Multi-stage `Dockerfile` | 378 MB | `app` (non-root) | yes |
| Buildpack (`spring-boot:build-image`) | 300 MB | UID 1002 (non-root) | no (tiny stack) |

- **Multi-stage.** Only the last stage is shipped, so Maven, the JDK, the dependency cache and my source
  never reach the final image. That halves the size and means fewer packages to attack or be flagged by
  scanners. Copying `pom.xml` and running `dependency:go-offline` before copying `src` lets Docker reuse
  the dependency layer when only code changes.
- **Non-root.** A container process runs as root by default. I create a system user and group with
  `useradd --system` and a `nologin` shell, then switch with `USER app` after the root-only steps.
  `docker exec banking-app whoami` prints `app`, and the process is PID 1. The jar stays owned by root, so
  a compromised app can read it but not overwrite its own code.
- **`.dockerignore`.** The build context is everything Docker is sent, so I exclude `.env*`, `.git`,
  `target/`, IDE folders and notes. I proved the risk first: `COPY . .` in the naive Dockerfile baked my
  real `.env` into an image layer, readable with `docker run --entrypoint cat`. Deleting a file in a later
  layer would not remove it from the earlier one.
- **Pinned base images.** `latest` and even `21-jre` are moving tags, so builds change silently and a
  compromised tag would be pulled automatically. I pin `tag@sha256:<digest>` using the top-level image
  index digest (from `docker buildx imagetools inspect`), which works on any CPU architecture. The
  trade-off is that pinned images get no patches by themselves, so they must be bumped deliberately
  (Dependabot can open those pull requests).
- **Networking and config.** Inside a container `localhost` is the container itself, so the app reaches
  Postgres at `postgres:5432` by Compose service name. The datasource settings are passed as
  `SPRING_DATASOURCE_*` environment variables, which override `application.properties` through Spring's
  relaxed binding. The `.env` file stays out of the image, and only the values reach the running container.
- **Buildpacks.** `./mvnw spring-boot:build-image` produced a smaller image with no Dockerfile and a
  non-root user by default. It uses a "tiny" run image with no shell, `id` or `ls`, so there is far less
  for an attacker to use, but `docker exec` debugging is not possible. I check its user with
  `docker inspect --format "{{.Config.User}}"` instead. The first build was slow because it downloads the
  builder and buildpack layers.


## Week 3: CI pipeline with GitHub Actions

### What I built
A workflow, `.github/workflows/ci.yml`, that runs on every pull request and on every push to `main`.
It has two jobs. `build-test` checks out the code, sets up Temurin 21 and runs `mvn -B verify`
(build plus tests on H2, so no Postgres or `.env` is needed). `docker-build` runs only after
`build-test` passes and builds the image with Buildx without pushing it. Branch protection on `main`
requires both checks to pass before a pull request can merge. I proved it with a deliberately broken
test on a throwaway branch: the check went red and the merge button was blocked.

| Run | `build-test` | `docker-build` |
|---|---|---|
| First (cold cache) | 34s | 3m 45s |
| Re-run (cache restored) | 27s | 47s |

- **Triggers.** `push` is limited to `main` and `pull_request` is not. Otherwise a pull request branch
  would run twice, once for the push and once for the PR. Pushes to `main` after a merge still run.
- **Two different caches.** `setup-java` with `cache: maven` stores `~/.m2` on the runner, keyed on a
  hash of `pom.xml`. The Docker build runs in BuildKit's own isolated filesystem and can't see that
  directory, so it needs layer caching instead (`cache-from/cache-to: type=gha` plus
  `docker/setup-buildx-action`). The saving comes mostly from the `dependency:go-offline` layer, which
  is reused only while `pom.xml` is unchanged.
- **`needs: build-test`.** There's no point packaging an app whose tests fail, and it saves runner
  minutes. The cost is a longer pipeline because the jobs run one after the other. They're independent
  in what they check, because the Dockerfile skips tests, so running them in parallel would also work.
- **Minimal permissions.** A top-level `permissions: contents: read` means a compromised step can't
  write to the repository with the workflow token.
- **Tests only run in CI.** The Dockerfile uses `-DskipTests` on purpose, so the pipeline is the only
  place the tests are enforced.

### Security decisions worth remembering
- **Actions are pinned to full commit SHAs, not tags.** A tag like `@v4` can be moved to different code
  by whoever controls the action's repo (or an attacker who compromises it), and my next run would
  execute it. A 40-character commit SHA can't be moved. This is the same idea as the base image digests
  from Week 2, with the same trade-off: nothing updates by itself, so bumps are deliberate (Dependabot
  can open them in Week 6). Each pin has a `# vX.Y.Z` comment so I know which release it is.

### To revisit
- Add `persist-credentials: false` to the checkout steps and `timeout-minutes` to each job.
- Trivy scan of the built image in CI (Week 7), and pushing the image with short-lived OIDC
  credentials rather than stored keys (Week 11).
- Note for the interview: "How would you secure a CI/CD pipeline?" Pinned actions, least-privilege
  tokens, required checks on `main`, and no secrets on forked pull requests.

## Week 4: OWASP Top 10

### A01: Broken Access Control
**Relevance in my app**:  if GET /accounts/{id} used findById(id) instead of findByIdAndOwnerUsername, any logged-in user could read any account by changing the number.

### A02: Security Misconfiguration
**Relevance in my app**:  In docker-compose.yml, "5432:5432" exposes Postgres on all of the machine's network interfaces, not only to the user. "127.0.0.1:5432:5432" would limit it.

### A03: Software Supply Chain Failures
**Relevance in my app**:  Choosing specific hashes in the steps of the ci.yml limits the chance of a new version with a security issue being automatically taken up. We should monitor each of the hashes to ensure no security concerns are found and raised.

### A04: Cryptographic Failures
**Relevance in my app**:  If the password was stored as a plain text this would be a possible security concern in case the data ever got breached.

### A05: Injection
**Relevance in my app**:  if the accessors used something like HQL it could be possible for the user to enter a query as their username by concatenating the user's input to a query. findByIdForUpdate uses JPQL safely, because :id is a bound parameter.

### A06: Insecure Design
**Relevance in my app**:  If we hadn't considered not storing the password as a plain text before starting the work then that would've led to a security concern.

### A07: Authentication Failure
**Relevance in my app**:  This is an area we could improve in the app, by enforcing MFA or checking new accounts don't use already breached credentials.

### A08: Software or Data Integrity Failures
**Relevance in my app**:  The DTO records allow only the listed fields to be set so users cannot add anything else to their requests.

### A09: Security Logging and Alerting Failures
**Relevance in my app**:  This is another area we could improve in the app. More logging should be added on login and failed login attempts, as well as transactions as this will allow monitoring of any unusual activity.

### A10: Mishandling of Exception Conditions
**Relevance in my app**: The use of @Transactional rolls back any incomplete transfers, and GlobalExceptionHandler hides stack traces and SQL.
