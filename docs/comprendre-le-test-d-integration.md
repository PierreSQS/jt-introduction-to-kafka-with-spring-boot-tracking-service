# Comprendre le test d'intégration du tracking service

Sec07_Assn02, branche `02-assignment-integration-test-sb420`, classe `DispatchTrackingIntegrationTest`.

## 1. Le principe : deux listeners

**But du test :** vérifier que le tracking service **répond** : quand il reçoit un `DispatchPreparing`, il envoie un `TrackingStatusUpdated`.

Pour cela, le test joue les deux rôles autour du tracking service : il **envoie** la question et **écoute** la réponse.

```mermaid
flowchart LR
    T(("Integration<br/>Test"))
    S(("Tracking<br/>service"))
    T -- "dispatch.tracking<br/>DispatchPreparing" --> S
    S -- "tracking.status<br/>TrackingStatusUpdated" --> T
    style T fill:#a8e6cf,stroke:#333
```

| Le test est… | Topic | Message |
|---|---|---|
| **producer** (il envoie) | `dispatch.tracking` | `DispatchPreparing` |
| **consumer** (il écoute) | `tracking.status` | `TrackingStatusUpdated` |

**Les deux listeners :**

```mermaid
flowchart LR
    subgraph TEST["<b>🧪 Integration Test</b>"]
        direction TB
        SEND["send()"]
        L2["👂 Listener n°2<br/><i>compte la réponse</i>"]
    end
    subgraph KAFKA["<b>📨 Broker Kafka embarqué</b>"]
        direction TB
        T1(["dispatch.tracking"])
        T2(["tracking.status"])
    end
    subgraph APP["<b>⚙️ Tracking service</b>"]
        L1["👂 Listener n°1<br/><i>le code testé</i>"]
    end
    SEND -- "DispatchPreparing" --> T1 -- "DispatchPreparing" --> L1
    L1 -- "TrackingStatusUpdated" --> T2 -- "TrackingStatusUpdated" --> L2
    style TEST fill:#e3f7ee,stroke:#2e8b57,stroke-width:2px,color:#1b5e20
    style KAFKA fill:#fff6d5,stroke:#b8860b,stroke-width:2px,color:#7a5c00
    style APP fill:#f2f2f2,stroke:#555,stroke-width:2px,color:#222
```

Listener n°1 = `DispatchTrackingHandler` (`src/main`) · Listener n°2 = `KafkaTestListener` (`src/test`)

Le listener n°1 n'apparaît nulle part dans le test : `@SpringBootTest` démarre toute l'application, donc lui aussi.

Code : commits [step 4/8](https://github.com/PierreSQS/jt-introduction-to-kafka-with-spring-boot-tracking-service/commit/c888c3439c05fa91935dfa44b959665326d37724) (le listener n°2) et [step 8/8](https://github.com/PierreSQS/jt-introduction-to-kafka-with-spring-boot-tracking-service/commit/c8b965dbee99bad021d7e0664927e71f34cba934) (le test).

## 2. Les annotations de la classe

Elles sont posées **au-dessus de la classe de test**, `src/test/java/dev/lydtech/tracking/integration/DispatchTrackingIntegrationTest.java` :

```java
@SpringBootTest
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@ActiveProfiles("test")
@EmbeddedKafka(controlledShutdown = true)
class DispatchTrackingIntegrationTest {
    ...
}
```

| Annotation | Rôle |
|---|---|
| `@SpringBootTest` | démarre le contexte Spring **en entier** : toute l'application, listener n°1 compris |
| `@EmbeddedKafka` | démarre un broker Kafka **embarqué**, juste pour le test |
| `@ActiveProfiles("test")` | charge `application-test.properties`, qui **connecte** l'application à ce broker au lieu de `localhost:9092` |
| `@DirtiesContext(AFTER_CLASS)` | **jette** le contexte Spring, et son broker, à la fin de la classe de test |

Le fichier chargé par `@ActiveProfiles("test")`, `src/test/resources/application-test.properties` :

```properties
spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}
```

**Piège :** `@DirtiesContext` ne **garde** pas le contexte : Spring le garde déjà tout seul pendant toute la classe. Il fait l'inverse : il le **jette**, pour qu'un autre test ne tombe pas sur ce broker et ses messages.

Code : commits [step 2/8](https://github.com/PierreSQS/jt-introduction-to-kafka-with-spring-boot-tracking-service/commit/8af6358689d57747122ceff1e4d21499930041a9) (`application-test.properties`) et [step 3/8](https://github.com/PierreSQS/jt-introduction-to-kafka-with-spring-boot-tracking-service/commit/c5486af6968ae8ca76dbd9bdbffc3c4929819bf0) (les annotations).

## 3. Préparer chaque test

La méthode `setUp()`, dans la même classe de test, tourne **avant chaque test** (`@BeforeEach`) :

```java
@BeforeEach
void setUp() {
    testListener.trackingStatusCounter.set(0);

    kafkaListenerEndpointRegistry.getListenerContainers().forEach(container ->
            ContainerTestUtils.waitForAssignment(container, embeddedKafkaBroker.getPartitionsPerTopic()));
}
```

| Ligne | Pourquoi |
|---|---|
| `trackingStatusCounter.set(0)` | `new AtomicInteger()` démarre bien à 0, mais **une seule fois** : le contexte Spring, et donc le listener n°2, est partagé par tous les tests de la classe. Sans remise à zéro, un 2e test trouverait le compteur du 1er. |
| `waitForAssignment(...)` | attend que **les deux listeners** soient prêts (qu'ils aient reçu leurs partitions) avant d'envoyer. Si le n°1 n'est pas prêt, il rate notre message ; si le n°2 n'est pas prêt, il rate la réponse. |

Code : commit [step 6/8](https://github.com/PierreSQS/jt-introduction-to-kafka-with-spring-boot-tracking-service/commit/b46777277d9b1d6f26b82d13e1be6255bc52097d).

## 4. Envoyer : l'enveloppe

La méthode `send()`, en bas de la même classe de test, envoie un message sur un topic :

```java
private void send(String topic, Object message) throws Exception {
    kafkaTemplate.send(MessageBuilder
            .withPayload(message)
            .setHeader(KafkaHeaders.TOPIC, topic)
            .build()).get();
}
```

Une seule image : **un message Spring est une enveloppe**.

| Partie | Dans l'image | Dans le code |
|---|---|---|
| **payload** | la lettre dans l'enveloppe | `message`, notre `DispatchPreparing` |
| **headers** | ce qu'on écrit **sur** l'enveloppe | `setHeader(KafkaHeaders.TOPIC, topic)` |

- `setHeader(KafkaHeaders.TOPIC, topic)` **estampille** l'enveloppe avec l'en-tête `kafka_topic = dispatch.tracking` : c'est l'**adresse**. Il n'envoie rien.
- `kafkaTemplate.send(...)` lit cette adresse pour savoir sur quel topic déposer le message.
- `.get()` attend que le broker ait bien reçu le message, avant que le test continue.

Même envoi, en plus court : `kafkaTemplate.send("dispatch.tracking", message)`, le topic passé en paramètre au lieu d'être écrit sur l'enveloppe.

Code : commit [step 7/8](https://github.com/PierreSQS/jt-introduction-to-kafka-with-spring-boot-tracking-service/commit/139388b0b48fc0b32c8133a1df9364d755fb7761).
