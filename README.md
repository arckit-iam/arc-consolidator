# ARC Consolidator

> **Déprécié.** La plateforme n'a plus d'étape de consolidation : chaque agent traduit lui-même sa source vers le modèle commun et publie directement sur `arc.sync.*`. La traduction des événements Active Directory est reprise par [`arc-agent-ad`](https://github.com/arckit-iam/arc-agent-ad) (collecte, `ARC_AGENT_COLLECTION_ENABLED=true`) ; celle d'OpenLDAP l'est par [`arc-agent-openldap`](https://github.com/arckit-iam/arc-agent-openldap). Il n'y a pas de traduction ISDS. Ce dépôt n'est plus déployé dans la démonstration et n'évolue plus ; il est conservé le temps de la transition. Ne pas le faire tourner en même temps que la collecte de `arc-agent-ad`, sous peine de publier chaque événement en double.

Adaptateur de normalisation de la plateforme [Instant Access Provider](https://github.com/arckit-iam/InstantAccessPublisher), pour les sources qui ne publient pas le modèle commun. Il consomme les événements bruts sur les topics Kafka `iam.raw.*`, les convertit dans le modèle commun ARC (Identity / Entitlement / Assignment) et publie le résultat sur les topics `arc.sync.*`.

Le contrat public de la plateforme est `arc.sync.*`. Un agent qui sait produire ce format (c'est le cas de [`arc-agent-openldap`](https://github.com/arckit-iam/arc-agent-openldap)) publie directement dessus et n'a pas besoin du consolidateur. Celui-ci reste utile pour les sources dont le format brut doit être traduit : Active Directory (événements Windows relayés par WEF) et ISDS (syslog).

## Fonctionnement

```text
iam.raw.activedirectory ──► RawAdEventConsumer   ──► ArcConsolidatorService   ──┐
iam.raw.isds            ──► RawIsdsEventConsumer ──► IsdsConsolidatorService ──┤
                                                                                  ▼
                                                                         ArcEventPublisher
                                                                                  │
                                              arc.sync.identity / arc.sync.entitlement / arc.sync.assignment
```

- Un consumer Kafka par source, un service applicatif par source, un mapper dédié par source (`ActiveDirectoryEventMapper`, `IsdsEventMapper`).
- Chaque événement brut produit un ou plusieurs DTO (`IdentityEventDTO`, `EntitlementEventDTO`, `AssignmentEventDTO`), publiés sur le topic correspondant.
- Les types d'événements sont `CREATED`, `MODIFIED`, `DELETED`, `ENABLED`, `DISABLED`, `RENAMED`, `ADDED`, `REMOVED` ou `UNKNOWN`. Le type d'objet est porté par le topic.

## Configuration

| Variable | Défaut | Rôle |
|---|---|---|
| `SPRING_KAFKA_CONSUMER_BOOTSTRAP_SERVERS` | `localhost:9092` | Broker Kafka (consommation) |
| `SPRING_KAFKA_PRODUCER_BOOTSTRAP_SERVERS` | `localhost:9092` | Broker Kafka (publication) |
| `IAM_TOPICS_ACTIVEDIRECTORY` | `iam.raw.activedirectory` | Topic brut Active Directory |
| `ARC_TOPIC_IDENTITY` | `arc.sync.identity` | Topic des identités |
| `ARC_TOPIC_ENTITLEMENT` | `arc.sync.entitlement` | Topic des droits |
| `ARC_TOPIC_ASSIGNMENT` | `arc.sync.assignment` | Topic des affectations |

Le consumer ISDS écoute `iam.raw.isds`, modifiable avec la propriété `iam.topics.isds`.

Le LDAP n'est plus traité ici : depuis cette version, `arc-agent-openldap` publie directement sur `arc.sync.*` (le topic `iam.raw.ldap` et les variables `IAM_TOPICS_LDAP` et `IAM_LDAP_IGNORED_MEMBERS` ont disparu ; les membres techniques se règlent avec `ARC_AGENT_COLLECTION_IGNORED_MEMBERS` côté agent).

Un exemple d'événement Active Directory brut est fourni dans [exemple-ad.json](exemple-ad.json).

## Architecture

Le projet suit l'architecture hexagonale. Le domaine ne dépend d'aucun framework.

```text
src/main/java/arckit/arcconsolidator/
├── domain/port/              Ports (ArcEventOutputPort)
├── application/service/      Services applicatifs par source
├── mapper/                   Mappers brut -> DTO, par source
├── dto/                      DTO par topic de sortie
├── model/                    Modèles métier (ArcEventType)
├── kafka/consumer/           Adapters entrants (un par source)
├── kafka/publisher/          Adapter sortant (ArcEventPublisher)
└── infrastructure/config/    Configuration Spring et Kafka
```

### Ajouter une source

1. Créer un mapper dédié (par exemple `RacfEventMapper`).
2. Créer un service applicatif dédié.
3. Créer un consumer Kafka qui écoute `iam.raw.<source>`.
4. Réutiliser les DTO existants, ou en ajouter si le modèle l'exige.

## Développement

Prérequis : JDK 25 et Maven 3.9.

```bash
mvn test            # tests unitaires
mvn package         # construit target/arc-consolidator-*.jar
docker build -t arc-consolidator .
```

## Documentation

- [arc-docs](https://github.com/arckit-iam/arc-docs) : architecture de la plateforme.
  - [Modèle abstrait IAM](https://github.com/arckit-iam/arc-docs/blob/main/docs/00-modele-abstrait.md) : entités, catalogue d'événements `arc.sync.*`, formats CloudEvents et correspondances par source.
  - [Architecture globale](https://github.com/arckit-iam/arc-docs/blob/main/docs/02-architecture-globale.md).
- Déploiement (Helm, FluxCD) : dépôt GitOps privé. L'intégration est proposée par Dédale Solutions en **service payant** : contactez-nous à [etiennsalle@gmail.com](mailto:etiennsalle@gmail.com).

## Contribuer et sécurité

Voir [CONTRIBUTING.md](CONTRIBUTING.md) et [SECURITY.md](SECURITY.md).

## Licence

Copyright © 2026 Dédale Solutions

Ce projet est distribué sous la licence [EUPL-1.2](LICENSE) (European Union Public Licence v. 1.2).
