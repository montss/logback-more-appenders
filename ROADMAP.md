# Roadmap

This project is a maintained fork of [sndyuk/logback-more-appenders](https://github.com/sndyuk/logback-more-appenders).
Upstream is no longer actively maintained, so this fork is published under its own Maven coordinates. The upstream Apache 2.0 license and attribution stay in place.

Each phase is one release. Phases are in the order they should ship, not the order the ideas came up.

## Guiding decisions

- **Maven coordinates:** `io.github.montss:logback-more-appenders`.
  Maven Central does not accept a bare `montss` groupId. GitHub-verified namespaces on the Central Portal take the
  form `io.github.<github-user>`.
- **Java package stays `ch.qos.logback.more.appenders`.** Every existing `logback.xml` / `logback-spring.xml`
  refers to appender classes by fully qualified name. Keeping the package lets people switch by changing only the
  dependency's groupId.
- **Release lines.**
  - `2.x` (and `1.x` before it): Java 8, Logback 1.2, SLF4J 1.7. Targets Spring Boot 2.7, 3.0 and 3.1. `2.0.0`
    only removed the deprecated appenders; the runtime baseline is the same as `1.x`.
  - `3.x`: Java 17+, Logback 1.4, SLF4J 2. Targets Spring Boot 3.0, 3.1 and 3.2. Java 11 is skipped: Spring Boot 3
    needs Java 17 anyway. Logback 1.5 (Spring Boot 3.3 and later) comes after.
- **Semantic versioning.** Deprecations are minor bumps. Removals and runtime baseline changes are major bumps.
- **Tests before refactors.** The coverage gate (added in Phase 2, raised in Phase 3) comes before the large dependency jumps and removals so they
  have a safety net.

## Phase 0: Housekeeping (no release)

- [x] Add a CI workflow (GitHub Actions) that runs `mvn verify` on every PR and push to the default branch (#1).
- [x] Protect the default branch with a repository ruleset that targets `~DEFAULT_BRANCH`, not a branch name, so it
      keeps working after a rename. It requires a passing `build` check, applies to admins too, and blocks force
      pushes and deletion.
- [x] Delete branches automatically after their PR is merged.
- [x] **Rename the default branch `master` → `main`**, before Phase 1, so the README, badges and release docs are
      written against `main` from the start.
  - [x] Rename it in GitHub. GitHub redirects old `master` links, and the ruleset follows automatically.
  - [x] Change the push trigger in `.github/workflows/build.yml` to `main`. Workflow triggers use branch names, so
        they do not follow the default branch.
  - [x] Update local clones: `git branch -m master main`, `git fetch origin`, `git branch -u origin/main main`,
        `git remote set-head origin -a`. The `upstream` remote keeps `master`.

## Phase 1: Release 0 → `1.8.9` (upstream parity, new coordinates)

The code is identical to upstream `master`. Only the coordinates and the publishing setup change, so users can switch
with no other differences.

Verified: upstream's published `com.sndyuk:logback-more-appenders:1.8.9` has the same dependencies as upstream
`master`, and our jar has exactly the same classes and files.

- [x] groupId → `io.github.montss`. Keep artifactId `logback-more-appenders` and version `1.8.9`.
- [x] POM metadata Central requires: `url`, `scm` and `issueManagement` point to the fork. `developers` keeps sndyuk
      and adds montss.
- [x] `release` profile: sources and Javadoc jars, signing with `maven-gpg-plugin`, and publishing with
      `central-publishing-maven-plugin`. It replaces upstream's OSSRH setup, which no longer works since OSSRH was
      shut down in 2025.
- [x] **Release automation** (`.github/workflows/release.yml`): pushing a `v*` tag runs a workflow that:
      1. Fails if the tag does not match the project version.
      2. Builds, signs and publishes to Maven Central.
      3. Creates the GitHub release with generated notes, putting `.github/release-notes/<tag>.md` first when that
         file exists, and attaches the jars and their signatures.
- [x] Release secrets live in a `release` environment that only `v*` tags can use. `v*` tags cannot be moved or
      deleted, except deliberately by an admin.
- [x] README: fork notice, new coordinates, migration note ("change only the groupId").
- [x] **Make GitHub detect the license:** full Apache License 2.0 text in `LICENSE`. The short per-file notice moved
      to `src/license/header.txt`, which `license-maven-plugin` now reads.
- [x] **Copyright notice:** a `NOTICE` file keeps the upstream line unchanged, as Apache 2.0 §4 requires, and adds
      the fork's line: `Copyright (c) 2012 sndyuk <sanada@sndyuk.com>` and
      `Copyright (c) 2026 montss <montss.dev@gmail.com>`. The per-file headers keep sndyuk's notices as they are;
      only their license URL changed to `https`. `mvn license:format` was not run, because it would overwrite the
      differing upstream years.
- [x] Do **not** publish the `JAVA9MODULE_SLF4J17` variant. Upstream stopped publishing it with 1.8.9 too.
- [x] Tag `v1.8.9` on `main` and check the release on Maven Central and GitHub. Released 2026-10-24.

**Release steps (from now on):** set the version in a PR (`mvn versions:set -DnewVersion=X.Y.Z`), optionally add
`.github/release-notes/vX.Y.Z.md`, merge it, then tag that commit on `main` with `vX.Y.Z` and push the tag.

**Release notes format:** follow the [Spring Boot release notes](https://github.com/spring-projects/spring-boot/releases/tag/v4.0.9)
layout. Use only the sections that have entries, in this order: `## :warning: Breaking Changes` (major releases only),
`## :warning: Deprecations`, `## :star: New Features`,
`## :lady_beetle: Bug Fixes`, `## :notebook_with_decorative_cover: Documentation`, `## :hammer: Dependency Upgrades`
(always its own section; one line each, "Upgrade X from A to B", "Replace X A with Y B" or "Add X B", covering
runtime dependencies and build plugins), and `## :heart: Contributors`. When the notes file
exists it is the whole release text; without it, GitHub generates the notes.

Release follow-ups:

- [ ] **One-click releases:** after merging to `main`, start the whole release cycle with one action in GitHub
      (e.g. a "Run workflow" button) instead of the manual version PR and tag push. The git tag is the only source of
      truth for the version, so a release needs no `pom.xml` change. In two steps:
  - [ ] Maven [CI-friendly versions](https://maven.apache.org/maven-ci-friendly.html): `<version>${revision}</version>`
        with a fixed local default, plus `flatten-maven-plugin` so the published POM has the real version.
        `release.yml` passes the tag as `-Drevision` (`v1.12.0` → `1.12.0`). The "Run workflow" button creates the tag.
  - [ ] Optional, later: [JReleaser](https://github.com/jreleaser/jreleaser) for signing, publishing to Central and
        the GitHub release, replacing the `release` profile and the `gh` step. Worth it for its dry run and generated
        changelogs; it runs in its own step on JDK 17, so the Java 8 build is not affected.

## Phase 2: Release 0+1 → `1.9.0` (dependency updates, `fluent-logger` deprecated)

Dependency updates and deprecations:

- [x] fluency 2.5.1 → 2.6.5. This is the newest version that works with the Jackson version used here; see Phase 4.
- [x] Logback → 1.2.13
- [x] AWS SDK v1 → 1.11.1034, AWS SDK v2 → 2.16.104
- [x] All Maven plugins updated to their latest versions. Added `maven-enforcer-plugin` and `versions-maven-plugin`.
- [x] `fluent-logger` (fluent-logger-java) appenders deprecated. That library is unmaintained
      ([fluent/fluent-logger-java#99](https://github.com/fluent/fluent-logger-java/issues/99)).

- [x] Synced with `main` (the 1.8.9 release setup) and version set to `1.9.0`.
- [x] Maven plugins updated again: license 5.1.2, compiler 3.16.0, dependency 3.11.0, versions 2.23.0, enforcer 3.6.3.

Compatibility, tests and release:

- [x] **Spring Boot compatibility matrix** in the README: the 1.x line runs on Spring Boot 2.7
      (Java 8 and 17) and on Spring Boot 3.0 and 3.1 (Java 17); 2.x is planned for Spring Boot 3.x and later on Java 17
      and later. Checked by hand with Spring Boot 2.7.18, 3.0.13 and 3.1.12 on Corretto 8u512 and 17.0.21, sending to
      Fluentd 1.19.4 with the example configs.
  - [x] Checked in CI: the `spring-boot-compat` job in `build.yml` runs once per matrix row. It builds the library
        from the commit, starts Fluentd in Docker, runs a minimal Spring Boot app (`compat/spring-boot-app`) with the
        matching example config, and fails unless the events reach the console and Fluentd with no Logback
        problems. `compat/check.sh` runs the same check locally.
- [x] **Example configurations** `examples/spring-boot-2.7/logback-spring.xml` and
      `examples/spring-boot-3.x/logback-spring.xml`, based on production configs. Sanitized: no internal hostnames,
      company classes, environment checks or extra fields. The Fluentd host comes from `${FLUENTD_HOST:-localhost}`,
      and every option is commented. Neither example sets `<name>` in the appender: on Logback 1.4+ it
      silently leaves the root logger without appenders.
- [x] **Tests that check something:** `LogbackAppenderTest` had 8 tests and no assertions. It now sends through
      `FluencyLogbackAppender` to an in-process Fluentd (`FakeFluentdServer`) and checks every record, and it fails
      on any Logback warning or error. `SampleConfigurationsTest` loads the sample configs the README links to and
      fails on any warning or error. That found a non-existent `<label>` option in the Fluency sample, now removed.
- [x] **JaCoCo:** report on every build (summary on the CI job page, full report as an artifact). The build fails
      below 49% lines / 37% branches, just under the measured 50.0% / 38.2%. The old 59.8% counted code that tests
      ran without checking anything.
- [x] Release notes (`.github/release-notes/v1.9.0.md`) in the Spring Boot release notes format, with a separate
      Dependency Upgrades section. They call out the `fluent-logger` deprecation and its removal in 2.0.0.
- [x] Tag `v1.9.0` on `main` and check the release on Maven Central and GitHub. Released 2026-10-25.

## Phase 3: `1.10.0`, code style, CloudWatch and Kinesis tests, AWS SDK v1 deprecated

Each item below is its own PR, merged in this order. Code style comes first so the new tests are written in the
agreed style. The tests come before the AWS SDK v1 upgrade so they can show the upgrade changes nothing.

1. **Code style**
   - [x] Adopt the [Google Java Style](https://google.github.io/styleguide/javaguide.html).
   - [x] Reformat the whole codebase in **one separate commit** with no functional changes, using
         google-java-format 1.7 (the last release that runs on Java 8). That commit is listed in
         `.git-blame-ignore-revs` so `git blame` skips it. For a local clone, run
         `git config blame.ignoreRevsFile .git-blame-ignore-revs` once.
   - [x] Enforce the style with `maven-checkstyle-plugin` 3.6.0 and Checkstyle 9.3 (the last release that runs on
         Java 8; 10.x needs Java 11), using the bundled `google_checks.xml` over main and test code. It runs in
         `validate`, with `violationSeverity` set to `warning` so any violation fails the build.
   - [x] Not adding Spotless: its versions that still run on Java 8 are old. Format with google-java-format 1.7 by
         hand when needed; Checkstyle catches anything that slips through.
   - [x] License headers: `license-maven-plugin` 4.6 (the last that runs on Java 8; 5.x needs Java 11) checks them
         in `validate`. All files use one `/*` header layout; each keeps its own copyright line.
2. **CloudWatch and Kinesis tests**
   - [x] Tests for `CloudWatchLogbackAppender`, `KinesisStreamLogbackAppender` and their SDK v2 counterparts. They use
         in-memory fakes of the SDK clients, so they need no Docker or AWS account and run in the normal
         `mvn verify`. Like the real services, the fakes reject writes to missing destinations. The tests check what
         is sent: log group and stream creation, sequence tokens, batching limits, message truncation, stream
         rolling, partition keys, Kinesis stream creation, and failed puts.
   - [x] Raised the JaCoCo minimums to 77% lines / 63% branches, just under the measured 78.4% / 64.2% (was 50.0% /
         38.2%). Keep raising them step by step toward ≥ 90% lines / ≥ 85% branches in later releases.
   - [x] ~~Coverage badge in the README.~~ Dropped: it needs an external service or a bot committing to `main`.
3. **AWS SDK v1 to its last version, deprecated**
   - [x] Fixed first, one PR each, with tests: a missing fixed CloudWatch log stream was never created (#9), Kinesis
         retried partially failed batches wrongly (#10), and the SDK v1 Kinesis appender ignored profile and default
         credentials (#11). Two older upstream bugs are tracked as issues: #13 and #14.
   - [x] AWS SDK v1 1.11.1034 → `1.12.797`, the latest `1.12.x`. The 61 tests passed before and after the upgrade,
         with the same results.
   - [x] Marked the SDK v1 appenders (`CloudWatchLogbackAppender`, `KinesisStreamLogbackAppender` and their bases)
         `@Deprecated`. Each logs a Logback status warning when it starts, naming its SDK v2 appender.
   - [x] README links to the
         [AWS SDK for Java v1 end-of-support announcement](https://aws.amazon.com/blogs/developer/announcing-end-of-support-for-aws-sdk-for-java-v1-x-on-december-31-2025/):
         support ended on 2025-12-31, so since January 2026 v1 gets no more fixes, including security fixes.
   - [x] The release notes link to it too (item 4).
   - [x] AWS SDK v2 stays at 2.16.104 for this release. See "Later / ideas".
4. **Release**
   - [x] Release notes `.github/release-notes/v1.10.0.md` and version `1.10.0`.
   - [x] Tag `v1.10.0` on `main` and check the release on Maven Central and GitHub. Released 2026-10-26.

## Phase 4: `1.11.0`, fluency 2.7.3, Jackson 2.15.2 and message-template capture

Planned as two releases (1.11.0 and 1.12.0) and shipped together as 1.11.0.

### fluency and Jackson

- [x] Upgrade fluency 2.6.5 → 2.7.3, not the latest 2.7.4. Fluency gets Jackson through
      `jackson-dataformat-msgpack`: 2.7.3 brings msgpack 0.9.6 (built against Jackson 2.15.2) and runs in production
      on Spring Boot 2.7 and 3.0. 2.7.4 brings msgpack 0.9.11 (Jackson 2.18.4) and needs Spring Boot 3.4 or later,
      so it waits until the supported Spring Boot versions start at 3.4.
- [x] Jackson 2.10.5 → 2.15.2, the version msgpack 0.9.6 is built against. `jackson-bom` keeps every Jackson jar
      in the build at that one version; before, the build mixed `jackson-core` 2.10.5 with `jackson-databind` 2.15.2.
- [x] Verify there are no Jackson conflicts with the Spring Boot apps from Phase 2: the `spring-boot-compat` CI job
      passed Spring Boot 2.7 (Java 8 and 17), 3.0 and 3.1 with fluency 2.7.3, each with the Jackson version Spring
      Boot manages, sending to a real Fluentd.

### Message-template capture for Fluency

This feature was proven in production: alongside the formatted message, send the raw SLF4J template
(`"User {} logged in"`) as its own field whenever it differs from the formatted message. Log backends can then group
and count by template.

- [x] Build it as an option on the existing `FluencyLogbackAppender` (preferred over a separate subclass), configured
      in XML:
      ```xml
      <captureMessageTemplate>true</captureMessageTemplate>
      <messageTemplateFieldName>message_template</messageTemplateFieldName>
      ```
- [x] Off by default; works the same in `logback.xml` and `logback-spring.xml`.
- [x] Full unit test coverage (the Phase 3 gate applies), README docs, and inclusion in the examples.
- [x] Only `FluencyLogbackAppender`. CloudWatch v2 and Kinesis v2 send the encoder's bytes and have no fields to add
      it to, and the deprecated appenders get no new features.

### Release

- [x] Release notes `.github/release-notes/v1.11.0.md` and version `1.11.0`.
- [x] Tag `v1.11.0` on `main` and check the release on Maven Central and GitHub. Released 2026-10-27.

## Phase 5: `2.0.0`, breaking: AWS SDK v1 and `fluent-logger` appenders removed

Planned as `1.12.0`. Removing the appenders is a breaking change, so by the semantic versioning rule above it ships
as `2.0.0`. The runtime baseline (Java 8, Logback 1.2) does not change.

- [x] Drop the Java 9 module (Jigsaw) variant: removed `src/java9/`, `pom-JAVA9MODULE_SLF4J17.xml` and the README
      section about it. This fork never published it.
- [x] **Removed the AWS SDK v1 appenders** (`CloudWatchLogbackAppender`, `KinesisStreamLogbackAppender`, `AwsAppender`,
      `KinesisStreamAppenderBase`), their tests and `logback-appenders-aws.xml`, and the `aws-java-sdk-logs` and `aws-java-sdk-kinesis` dependencies.
      Deprecated since 1.10.0; brought forward from Phase 6.
- [x] **Removed the `fluent-logger` appender** (`DataFluentAppender`, deprecated since 1.9.0). Also removed the
      `fluent-logger` dependency. Brought forward from Phase 6. `FluencyLogbackAppender` is the Fluentd appender.
- [x] AWS SDK v2 2.16.104 → `2.21.46`. It still runs on Java 8; the CloudWatch and Kinesis v2 tests pass unchanged.
- [x] Raised the JaCoCo minimums to 78% lines / 69% branches, just under the measured 79.4% / 70.3%.
- [x] Code clean-ups with no change in behaviour: diamond operator, `isEmpty()`, `final` fields, a lambda instead of an
      anonymous `Runnable`.
- [x] Release notes `.github/release-notes/v2.0.0.md` and version `2.0.0`.
- [x] Tag `v2.0.0` on `main` and check the release on Maven Central and GitHub. Released 2026-12-07.

## Phase 6: `3.0.0`, breaking: Java 17 and Logback 1.4

- [x] Java 8 → 17 (`maven.compiler.release` 17). Java 11 is skipped.
- [x] Logback 1.2.13 → 1.4.14, the last 1.4 release; it brings SLF4J 2.0.7. The appender code compiles unchanged.
- [x] Tests: Logback 1.3+ gives a bare `new LoggerContext()` no MDC adapter, so the tests build their contexts with
      `TestLoggerContexts`, which shares SLF4J's adapter as a real app's context does. The test `ILoggingEvent` stub
      implements the methods Logback 1.4 added.
- [x] Several markers per event (SLF4J 2): `AppendersMarkerFilter` and the Fluentd appenders read
      `getMarkerList()` instead of the deprecated `getMarker()`, which returned only the first marker. The filter
      matches on any marker; the record's `marker` field joins plain markers with `", "`, and every `MapMarker` adds
      its map. One marker gives the same record as before.
- [x] Sample config: `<root level="DEBUG">` instead of the deprecated `<level value>`, and `JSON_ENCODING` is now used;
      Logback 1.4 warns about both and `SampleConfigurationsTest` fails on any warning.
- [x] Build plugins that needed a newer Java: Checkstyle 9.3 → 12.3.1 (the last that runs on Java 17; 13.x needs
      Java 21), `license-maven-plugin` 4.6 → 5.1.2, `maven-enforcer-plugin` 3.6.3 → 3.7.0, `jacoco-maven-plugin`
      0.8.15 → 0.8.16. Checkstyle 12's `google_checks.xml` asks for Javadoc on more public methods; added it (22 places).
- [x] CI and release workflows on Java 17. Compatibility matrix: Spring Boot 3.0.13, 3.1.12 and 3.2.12, the versions
      that use Logback 1.4. The Spring Boot 2.7 example left `main`; the README links to it at `v2.0.0`.
- [x] The compatibility check runs against Fluentd 1.20 (`fluent/fluentd:v1.20-debian`, 1.20.1 today), was 1.19.
- [ ] Decide how long the `2.x` line gets maintenance (security and dependency bumps only), and document it.
- [ ] Release notes `.github/release-notes/v3.0.0.md` and version `3.0.0`.
- [ ] Tag `v3.0.0` on `main` and check the release on Maven Central and GitHub.

## Later / ideas

- Convert these phases into GitHub milestones and issues once the roadmap settles.
- Dependabot or Renovate for dependencies and GitHub Actions.
- AWS SDK v2 2.21.46 → a newer 2.x (2.16.104 → 2.21.46 was done in Phase 5, `2.0.0`).
- Logback 1.5, for Spring Boot 3.3 and later (and 4.x).
- google-java-format: 1.7 was the last for Java 8; a newer release runs on Java 17 now.
- Maven Wrapper (`mvnw`, `.mvn/wrapper/maven-wrapper.properties`) so CI and local builds use the same pinned Maven
  version. Today CI uses whatever Maven the `ubuntu-latest` runner image ships (3.10.0 as of 2026-10-26).
