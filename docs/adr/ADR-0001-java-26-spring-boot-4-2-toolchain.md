# ADR-0001: Standardize ElectricCarPayment on Java 26, Gradle 9.8.2, Spring Boot 4.2.0, and JaCoCo 0.8.14 Coverage Gate

**Status:** Accepted (`2026-12-05`) · **Scope:** `COPUR/ElectricCarPayment` (`com.steerco.electriccarpayment`) · **Tracking:** `FBX-115`

## Context

`COPUR/ElectricCarPayment` is a standalone payment service in the EV PnC family inventory. Prior portfolio guardrails (`ADR-0012`, `ADR-0021..0023` in `COPUR/EV_PNC_docs`) explicitly scope `EV_PNC*` and `EV_PnC_Consent*` repositories and do not govern `COPUR/ElectricCarPayment` directly.

On `master` prior to `FBX-115`:
1. **Commit `59143fa` (`2026-11-17`)** upgraded `gradle-wrapper.properties` to Gradle `9.8.2` and `build.gradle` to `JavaLanguageVersion.of(26)`, while retaining `org.springframework.boot` `3.4.1`, `org.hibernate.orm:6.6.4.Final`, `com.netflix.dgs.codegen:7.0.3`, milestone/snapshot repositories (`repo.spring.io/milestone`, `repo.spring.io/snapshot`), and unused GraphQL/gRPC/AI/LDAP/Elasticsearch/MongoDB/Redis starters with no production callers.
2. **Commit `2dcb653` (`2026-11-30`)** added `.github/workflows/ci.yml` configured with `java-version: "21"`, creating a toolchain mismatch (`ci.yml` `21` vs `build.gradle` `26`) while `com.netflix.dgs.codegen:7.0.3` invoked Gradle's removed `JavaPluginConvention` API on Gradle `9.8.2`, keeping `ci / hygiene-and-build` red on `master`.
3. No JaCoCo coverage gate, stateless fail-closed `SecurityFilterChain`, or SHA256 image digests (`compose.yaml`) were enforced.

## Decision

We standardize `COPUR/ElectricCarPayment` on the **Java 26 + Gradle 9.8.2 + Spring Boot 4.2.0** toolchain with automated quality and supply-chain fitness functions:

1. **Java 26 & Gradle `9.8.2` Alignment:** Set `JavaLanguageVersion.of(26)` in `build.gradle` and `java-version: "26"` (`temurin`) in `.github/workflows/ci.yml`, compiling UTF-8 source with `-parameters -Xlint:unchecked -Xlint:deprecation -Werror`.
2. **Spring Boot `4.2.0` on Maven Central Only:** Upgrade from Spring Boot `3.4.1` to `4.2.0` (`io.spring.dependency-management` `1.1.7`), remove `repo.spring.io/milestone` and `repo.spring.io/snapshot`, and remove Gradle-9-incompatible / unused plugins and starters (`com.netflix.dgs.codegen:7.0.3`, `org.hibernate.orm`, `org.graalvm.buildtools.native`, `com.google.protobuf`). Any future GraphQL, gRPC, or NoSQL feature added to this service must introduce Spring Boot `4.2.0` / Gradle `9.8.2`-compatible dependencies and tests explicitly.
3. **JaCoCo `0.8.14` (`>= 85%`) & CI Gates:** Enforce `jacocoTestCoverageVerification` (`LINE COVEREDRATIO >= 0.85`) as a prerequisite to `./gradlew check`, enforce tracked compile/runtime artifact rejection, and pin all GitHub Actions in `.github/workflows/ci.yml` (`actions/checkout`, `actions/setup-java`, `gradle/actions/setup-gradle`) to 40-character commit SHAs with `permissions: contents: read` and `persist-credentials: false`.
4. **Fail-Closed Security & Local Compose Hygiene:** Enforce stateless Spring Security in `SecurityConfiguration` (`/actuator/health/**` permitted; all other endpoints authenticated; fail-closed `UserDetailsService` disabling default generated local passwords), retain `spring.jpa.hibernate.ddl-auto=validate` in `application.properties`, and digest-pin (`@sha256:`) all `compose.yaml` local service images (`elasticsearch:9.5.7`, `mongo:8.0.38`, `redis:8.6.9-alpine`, `openzipkin/zipkin:3.6.1`) with fail-fast `${VAR:?...}` credential bindings.

## Options Considered

- **Option A — Revert `build.gradle` & CI to Java 21, Gradle 8.x, and Spring Boot `3.4.1`:**
  - *Cost / Reason rejected:* Keeps the service on the Spring Boot 3.x line (which exited OSS support on `2026-06-30` per `ADR-0012`), diverges from the portfolio's active Java 26 + Gradle `9.8.2` + Spring Boot 4 baseline (`ADR-0012` / `ADR-0021`), and leaves milestone/snapshot DGS/gRPC plugin debt in place.
- **Option B — Align CI and Dependencies to Java 26, Gradle `9.8.2`, and Spring Boot `4.2.0` (Chosen):**
  - *Cost / Trade-off:* Requires Temurin JDK `26` on developer workstations and CI runners and defers unused protocol starters until concrete service contracts require them. Eliminates the Gradle 9 `JavaPluginConvention` failure, removes milestone/snapshot supply-chain exposure, and enables full `-Werror` + JaCoCo `0.8.14` enforcement.

## Consequences

- **Positive:** Green reproducible builds in CI (`./gradlew check --no-daemon`) with zero Maven milestone/snapshot dependencies, enforced `>= 85%` line coverage, no default Spring Security password generation logs, and zero `CRITICAL`/`HIGH`/`KEV` container CVEs in `compose.yaml`.
- **Negative / Obligations:** Contributors must use JDK 26 locally; re-enabling Elasticsearch/MongoDB/Redis runtime clients or GraphQL/gRPC schemas requires explicit Spring Boot `4.2.0`-compatible dependencies, Flyway/DDL validation, and integration tests preserving the `>= 85%` JaCoCo gate.

## Compliance (Fitness Functions)

- **CI (`ci / hygiene-and-build` in `.github/workflows/ci.yml`):** Fails on any tracked `.class`, `build/`, `target/`, `bin/(main|test)/`, or `.DS_Store` file; builds cleanly with `-Werror` on Temurin JDK `"26"`; fails if JUnit 5 tests fail or JaCoCo `LINE` coverage drops below `0.85`.
- **Security Scans:** `gitleaks` (`0` leaks) and `cvedetector-scan --repo . --fail-on CRITICAL,KEV` (`PASS`).

## Sources

- `build.gradle`, `gradle/wrapper/gradle-wrapper.properties`, `.github/workflows/ci.yml`, `compose.yaml`
- `src/main/java/com/steerco/electriccarpayment/SecurityConfiguration.java`, `src/main/resources/application.properties`
- `COPUR/EV_PNC_docs` (`docs/architecture/kafka-backend/adr/0012-runtime-and-frameworks.md`, `docs/adr/0021-zero-python-enterprise-stack-guardrail.md`) — portfolio context only (EV PnC scoped).
