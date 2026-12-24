# Le tandem Dispatch service / Tracking service

## 1. Contexte

| Leçon | Dispatch service | Tracking service | Versions |
|---|---|---|---|
| Sec06_Assn01 | `07-assignment-consume-and-produce-sb420` | `01-assignment-consume-and-produce-sb420` | Spring Boot 4.2.0, Java 25 |
| Sec07_Chap36 / Sec07_Assn02 | `08-integration-test-sb420` | `02-assignment-integration-test-sb420` | Spring Boot 4.2.0, Java 25 |
| Sec08 (pas de branche tracking) | `09-consumer-groups-sb420` | `02-assignment-integration-test-sb420` | Spring Boot 4.2.0, Java 25 |

**Préalable minimum pour le tandem** (jusqu'à preuve du contraire) : `07-…-sb420` + `01-…-sb420`.
Les branches `08` et `02` n'ajoutent que des tests d'intégration : le code de l'application (`src/main`)
ne change pas (vérifié le 22-12-2026). Elles marchent donc aussi en tandem, et chacune peut tourner seule,
puisque ses tests démarrent leur propre broker embarqué. À revérifier à chaque nouvelle branche.

La section 8 n'a pas de branche tracking. La branche dispatch `09` ajoute `processedById` et `notes` à
`OrderDispatched` ; le Tracking service ne lit pas ce message, donc `09` + `02` marchent en tandem
(test de bout en bout réussi le 24-12-2026, order `88888888-…` : un seul `TrackingStatusUpdated`, `status=PREPARING`).

La section 6, assignment 1 du cours (`Sec06_Assn01`) fait communiquer deux services.
Chacun vit dans son propre dépôt git, et une branche de chaque dépôt forme le tandem :

| | Dispatch service | Tracking service |
|---|---|---|
| **Son rôle** | prépare et expédie un Order | suit l'état de l'Order |
| **Sa branche** | `07-assignment-consume-and-produce-sb420` | `01-assignment-consume-and-produce-sb420` |

Ils ne s'appellent jamais directement : ils s'envoient des **messages** par Kafka.

```mermaid
flowchart LR
    O(("Order<br/>(Kafka UI<br/>ou Bash shell)")) -- "order.created<br/>OrderCreated" --> D(("Dispatch"))
    D -- "order.dispatched<br/>OrderDispatched" --> O
    D -- "dispatch.tracking<br/>DispatchPreparing" --> TR(("Tracking"))
    TR -- "tracking.status<br/>TrackingStatusUpdated" --> X["personne pour l'instant"]
```

## 2. Le flux des messages

Chaque flèche est un message, avec son contenu, puis le topic par lequel il passe :

```mermaid
sequenceDiagram
    participant UI as Kafka UI
    participant D as Dispatch service
    participant T as Tracking service
    UI->>D: OrderCreated(orderId, item)<br/>topic order.created
    D->>T: DispatchPreparing(orderId)<br/>topic dispatch.tracking
    D-->>UI: OrderDispatched(orderId)<br/>topic order.dispatched
    T-->>UI: TrackingStatusUpdated(orderId, status = PREPARING)<br/>topic tracking.status
```

Les flèches en pointillé reviennent vers Kafka UI : personne ne lit encore ces messages, on les regarde dans Kafka UI.

| Flèche | Message | Topic |
|---|---|---|
| Kafka UI → Dispatch | `OrderCreated(orderId, item)` | `order.created` |
| Dispatch → Tracking | `DispatchPreparing(orderId)` | `dispatch.tracking` |
| Dispatch ⇢ Kafka UI | `OrderDispatched(orderId)` | `order.dispatched` |
| Tracking ⇢ Kafka UI | `TrackingStatusUpdated(orderId, status = PREPARING)` | `tracking.status` |

Le même `orderId` voyage dans les quatre messages : c'est lui qui permet de suivre un Order.

## 3. Attention : `DispatchPreparing` existe dans les deux dépôts

**Pourquoi deux copies ?** Les deux services sont deux applications séparées, sans code partagé. Chacune a besoin
de la classe : le Dispatch service pour **créer** le message, le Tracking service pour le **relire**
(transformer le JSON reçu en objet Java).

Les deux copies sont identiques, jusqu'au package :

```java
// Dans les deux dépôts : src/main/java/dev/lydtech/dispatch/message/DispatchPreparing.java
package dev.lydtech.dispatch.message;

public record DispatchPreparing(UUID orderId) {
}
```

**Ce qui surprend** : dans le Tracking service, la classe est dans le package `dev.lydtech.dispatch.message`,
et non dans `dev.lydtech.tracking`. C'est voulu. Le Dispatch service écrit dans chaque message le nom complet
de la classe (`dev.lydtech.dispatch.message.DispatchPreparing`), et le Tracking service cherche une classe
avec exactement ce nom. Le Tracking service la déclare ici :

```java
// Tracking service : src/main/java/dev/lydtech/tracking/config/TrackingConfiguration.java
config.put(JacksonJsonDeserializer.VALUE_DEFAULT_TYPE, DispatchPreparing.class.getCanonicalName());
```

**La règle** : si tu modifies `DispatchPreparing` (package, nom ou champs), modifie-le dans les deux dépôts.
Sinon, le Tracking service ne sait plus lire les messages du Dispatch service.

## 4. Voir le tandem fonctionner

### Les commandes

Kafka et Kafka UI tournent dans Docker. Ils sont décrits dans `compose.yaml`, dans le dossier `kafka-with-spring-boot`.

| Action | Dossier | Commande |
|---|---|---|
| Démarrer Kafka et Kafka UI à la main | `kafka-with-spring-boot` | `docker compose up -d` |
| Voir si Kafka et Kafka UI tournent | `kafka-with-spring-boot` | `docker compose ps` |
| Démarrer le Dispatch service (démarre aussi Kafka et Kafka UI s'ils sont arrêtés) | `kafka-with-spring-boot` | `./mvnw spring-boot:run` |
| Démarrer le Tracking service | `kafka-with-spring-boot-tracking-service` | `./mvnw spring-boot:run` |
| Arrêter un service | son terminal | `Ctrl+C` |
| Arrêter Kafka et Kafka UI | `kafka-with-spring-boot` | `docker compose stop` |

Arrêter le Dispatch service ne stoppe **pas** Kafka et Kafka UI : il faut les arrêter avec `docker compose stop`.

### Dans IntelliJ

| Action | Projet ouvert | Dans IntelliJ |
|---|---|---|
| Démarrer le Dispatch service (démarre aussi Kafka et Kafka UI s'ils sont arrêtés) | `kafka-with-spring-boot` | ▶ Run sur **DispatchApplication** |
| Démarrer le Tracking service | `kafka-with-spring-boot-tracking-service` | ▶ Run sur **TrackingApplication** |
| Arrêter un service | le projet du service | ■ Stop |

### Le test

| Étape | Action | Ce qu'on voit |
|---|---|---|
| 1 | Démarrer le Dispatch service | il démarre aussi Kafka et Kafka UI ; log : `partitions assigned: [order.created-0]` |
| 2 | Démarrer le Tracking service | log : `partitions assigned: [dispatch.tracking-0]` |
| 3 | Envoyer un `OrderCreated` sur `order.created` avec [Kafka UI](http://localhost:8081) | les messages passent d'un service à l'autre |

```json
{"orderId":"3f2b8c1e-7a4d-4e9b-9c55-1d2e3f4a5b6c","item":"kafka-book"}
```

Le test est réussi quand les logs montrent le même `orderId` partout :

```
Dispatch service   Sent DispatchPreparing: payload: DispatchPreparing[orderId=3f2b8c1e-…]
Dispatch service   Sent OrderDispatched: payload: OrderDispatched[orderId=3f2b8c1e-…]
Tracking service   Sent TrackingStatusUpdated: payload: TrackingStatusUpdated[orderId=3f2b8c1e-…, status=PREPARING]
```

> [!TIP]
> **✅ Test réussi deux fois, le 16-12-2026.** Les preuves (messages, offsets, logs) sont dans les tickets :
> - [Tracking #4](https://github.com/PierreSQS/jt-introduction-to-kafka-with-spring-boot-tracking-service/issues/4) : le premier test de bout en bout
> - [Tracking #6](https://github.com/PierreSQS/jt-introduction-to-kafka-with-spring-boot-tracking-service/issues/6) : le second, avec le log du `TrackingStatusUpdated` envoyé

## 5. Retrouver les dépôts

| | Dispatch service | Tracking service |
|---|---|---|
| **Dossier local** | `kafka-with-spring-boot` | `kafka-with-spring-boot-tracking-service` |
| **Dépôt GitHub** | [jt-introduction-to-kafka-with-spring-boot](https://github.com/PierreSQS/jt-introduction-to-kafka-with-spring-boot) | [jt-introduction-to-kafka-with-spring-boot-tracking-service](https://github.com/PierreSQS/jt-introduction-to-kafka-with-spring-boot-tracking-service) |

## Voir aussi

- Les mots de Kafka (topic, partition, consumer group) : [vocabulaire-kafka.md](vocabulaire-kafka.md)
