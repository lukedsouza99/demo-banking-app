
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
