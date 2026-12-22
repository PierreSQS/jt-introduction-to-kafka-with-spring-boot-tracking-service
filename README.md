# My notes - index

This branch, `notes`, holds my **personal notes** about the **Tracking Service** (Section 6 onwards): what I learn,
written with Claude Code, while following John Thompson's *Introduction to Kafka with Spring Boot* course on Udemy.
Notes about the Dispatch Service live on the `notes` branch of the `kafka-with-spring-boot` repository.

- `notes` holds **notes only**: no code, no `pom.xml`, no Maven wrapper. It is an orphan branch
  (it shares no history with the code branches) and is never merged.
- `notes` is the **single source of truth**: a lesson branch may link to a note, never copy it.
- It is opened in its own folder, the worktree `_worktrees/kafka-with-spring-boot-tracking-service-notes`,
  so the code checkout never has to switch branches.

## Words used in this index

| Word | Meaning |
|---|---|
| **lesson branch** | One branch per lecture, named after JT's branch plus a suffix, e.g. `01-assignment-consume-and-produce-sb420`. The number at the start is **JT's branch index in this repository**, not the Udemy section or chapter number. Never merged into `main`. |
| **`-sbNNN` suffix** | The Spring Boot version of the branch: `-sb420` = Spring Boot 4.2.0. |
| **commit prefix** | `SecNN_AssnNN:` / `SecNN_ChapNN:` names the Udemy lecture, e.g. `Sec06_Assn01:`; `-X` marks our own additions. |

## Notes

| Topic | Note |
|---|---|
| Vocabulaire Kafka | [docs/vocabulaire-kafka.md](docs/vocabulaire-kafka.md) - aide-mémoire : topic, partition, événement, clé, groupe de consommateurs, et les topics du tandem Dispatch / Tracking |
| Le tandem Dispatch / Tracking | [docs/tandem-dispatch-tracking.md](docs/tandem-dispatch-tracking.md) - Sec06_Assn01 : quelle branche avec laquelle, le flux des messages, comment lancer le test |
| Le test d'intégration | [docs/comprendre-le-test-d-integration.md](docs/comprendre-le-test-d-integration.md) - Sec07_Assn02 : les deux listeners, les annotations, préparer chaque test, l'enveloppe et `kafka_topic` |
