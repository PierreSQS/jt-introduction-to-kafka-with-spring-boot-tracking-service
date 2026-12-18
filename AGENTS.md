# Repository guide

Guidance for Claude Code and Codex when working on this repository. Codex reads this file
directly; Claude Code reads it through the `@AGENTS.md` import in `CLAUDE.md`.

## Project at a glance

Personal lab repository for John Thompson's Udemy course *Introduction to Kafka with Spring Boot*,
**Section 6 onwards: the Tracking Service**. The course moved this service into its own repository to keep it
decoupled from `dispatch`. The course code comes from Lydtech Consulting
(original repository: `lydtechconsulting/introduction-to-kafka-with-spring-boot-tracking-service`).

The companion repository is `../kafka-with-spring-boot` (`dispatch`, Sections 1-5 and the dispatch side of each
assignment). Follow its `AGENTS.md` for anything this file does not cover.

**Tandem note:** which dispatch and tracking branches work together, how the messages flow, and how to run the
end-to-end test: [`docs/tandem-dispatch-tracking.md`](https://github.com/PierreSQS/jt-introduction-to-kafka-with-spring-boot-tracking-service/blob/notes/docs/tandem-dispatch-tracking.md)
on branch `notes`.

| Area | Reference |
|---|---|
| Message flow | consumes `DispatchPreparing` from `dispatch.tracking` (group `tracking.dispatch.tracking`) → produces `TrackingStatusUpdated` on `tracking.status` |
| Root package | `dev.lydtech.tracking`, entry point `TrackingApplication` |
| Event DTOs | `dev.lydtech.dispatch.message` |
| Kafka | `localhost:9092` (`spring.kafka.bootstrap-servers`), broker started from `../kafka-with-spring-boot/compose.yaml` |

**Cross-repository contract:** the event DTOs must keep the same package, class names and fields as in `dispatch`,
because JSON (de)serialization relies on them. A change to an event is made in both repositories.

**Migration status:** the repository is an old clone (course branches up to Spring Boot 3.5) being moved to the same
target as `dispatch`. Branch `01-assignment-consume-and-produce-sb420` is done: Java 25, Spring Boot 4.2.0
(`spring-boot-starter-kafka`, `spring-boot-starter-jackson`, `spring-boot-starter-kafka-test`), Maven wrapper 3.3.4
with Maven 3.10.2, Lombok declared as annotation processor, Mockito loaded as a Java agent in the tests.
Older branches (`-sb314`, `-sb354`) still target Java 17/21: always read `pom.xml` before stating a version.

**Open work** is tracked in the GitHub issues of `PierreSQS/jt-introduction-to-kafka-with-spring-boot-tracking-service`
(`gh issue list`): include the open ones in any status report.

**Ignore `../pierrot-kafka-with-spring-boot-tracking-service`:** a separate repository with the same code, created from
scratch rather than cloned (`PierreSQS/pierrot-kafka-with-spring-boot-tracking-service`, Spring Boot 3.5.4), probably
to hold personal revision and optimization branches. It is not part of this work: do not read from or change it.

## Build and test

Use JDK 25 (`JAVA_HOME`). Commands below are for Git Bash; use `mvnw.cmd` in cmd/PowerShell.

**Shell:** run commands through Git Bash as a login shell (`bash -lc "<command>"`): JDK 25 comes from `~/.bashrc`.
Do not use `--noprofile` / `--norc`, and do not rely on PowerShell, whose `JAVA_HOME` points to an older JDK.

| Task | Command |
|---|---|
| Full build (compile, tests, jar) | `./mvnw clean verify` |
| Unit tests only | `./mvnw test` |
| One test class | `./mvnw test -Dtest=TrackingServiceTest` |
| One test method | `./mvnw test -Dtest=TrackingServiceTest#process_Success` |
| Run the application | `./mvnw spring-boot:run` |

No linter or formatter is configured.

**CI:** GitHub Actions runs `.github/workflows/build.yml` on pushes to `*-sb420` branches that contain the workflow,
except pushes that only change Markdown files or `LICENSE`. It runs `./mvnw --batch-mode clean verify` with Java 25.
On success, the tracking service JAR is available as the `tracking-jar` artifact on the workflow run page.

**IntelliJ:** the project SDK lives in the git-ignored `.idea/` and is not updated by the pom. If a build is red in
IntelliJ but green with `./mvnw`, check that the project SDK is Java 25.

## Build configuration to preserve

- `maven-compiler-plugin` declares Lombok in `annotationProcessorPaths` in both `default-compile` and
  `default-testCompile`. Keep the two executions identical: when they differ, IntelliJ splits main and test into two modules.

## Testing

- **Always use AssertJ `assertThat`**, never JUnit's `assertEquals` / `assertTrue` / `assertThrows` nor Hamcrest.
  Existing course tests still use Hamcrest / `assertThrows`: convert them when a test is touched.
- Assert exceptions with `assertThatThrownBy(...)` (or `assertThatExceptionOfType(...)`), **including the message**
  when the exception carries one, not only the type.
- Surefire runs `*Test` / `*Tests` during `test`. Failsafe (`*IT`, during `verify`) is **not configured yet**.
- Boot 4 no longer initializes Mockito `@Captor` fields: a test class using captors also needs
  `@ExtendWith(MockitoExtension.class)`.
- Boot 4 splits its test support into modules, so test annotations live in new packages: let the IDE resolve
  the imports rather than guessing them.
- A test that needs Docker (e.g. Testcontainers) must **fail** when Docker is missing, never be skipped.

## Branches

- One branch per lecture, named after the course branch of **this** repository plus the Spring Boot version:
  `<index>-<name>-sbNNN` (e.g. `01-assignment-consume-and-produce-sb420`). The leading number is this repository's
  course branch index, **not** the Udemy section or chapter number.
- Each lesson branch starts from the tip of the previous one. Branches are never merged into `main`; no pull requests.
- `-jt-` in a name = restarted from the original course branch; `-bkup` = local safety copy, never pushed;
  `-revisit` = copy to redo or experiment.
- The original course branches are mirrored on `origin` without suffix (`origin/01-assignment-consume-and-produce`, ...).
- Branch `notes` is an orphan branch holding notes only, never code. It is opened in the worktree
  `../_worktrees/kafka-with-spring-boot-tracking-service-notes`; every worktree goes under `../_worktrees/`.

## Issues

Every issue starts with this header, so that the course can be replayed branch by branch:

```
**Branch:** `<branch where the work is done>`
**Applies from:** SecNN_AssnNN or SecNN_ChapNN (<why: the first lecture where the concerned code exists>)

**Why:** <one sentence, facts written out: versions, repositories, branches>
```

- Then the body as lists or tables (steps, expected results), and a **Done when** checklist.
- Labels follow the dispatch service scheme: `prio: …`, `effort: …`, plus a type label.
- **Hard-core tickets** (labels `hard-core` + `training`, title `Hard core HN: …`) are numbered H1, H2, … **across
  both repositories**. Before naming one, list the `hard-core` issues of both repositories (open and closed) and
  take the next number.
- Before creating an issue, search the open **and** closed ones: if one already covers the topic, say so and
  propose to complete it.

## Commits

Every commit starts with the Udemy lecture instead of `feat:`/`chore:`:

| Prefix | When |
|---|---|
| `Sec06_Assn01:` | what the assignment itself asks for |
| `Sec06_Assn01-X:` | our own additions: upgrades, cleanups, docs, tooling |
| `SecNN_ChapNN:` | regular lectures |
| `...-NOK:` | tests knowingly red, or a known bug with green tests |

The section and chapter come from the Udemy course list, which may renumber lectures: confirm them with the
user before committing.

- **Subject**: why the commit exists, in a few plain words, not the list of changes.
- **Body**: optional, 2-3 lines at most. Longer explanations go into a GitHub commit comment.
- **Trailer**: when an assistant runs the commit, include a `Co-authored-by: <assistant>` trailer by default,
  naming the assistant that committed. If the user asks to omit it, honor that request without asking for a reason.
- **Java header**: every Java file created or changed has one ` * Modified by Pierrot on DD-MM-YYYY` line (today's date)
  in its class Javadoc: update the date if the line exists, otherwise add it (create the Javadoc if needed).
  A `Created by` line stays as it is: the `Modified by` line goes below it.
