# Architecture du Système de Billetterie Koog A2A

## Vue d'ensemble

Le système implémente une architecture event-driven basée sur Kafka, avec un agent Koog exposant une interface A2A et un service MCP simulant les APIs métier.

## Composants

### 1. Infrastructure Kafka

```
┌─────────────────┐
│   Zookeeper     │ Port 2181
│  (Coordination) │
└────────┬────────┘
         │
         ▼
┌─────────────────┐
│      Kafka      │ Port 9092 (external), 29092 (internal)
│  (Message Bus)  │
└────────┬────────┘
         │
         ├── Topics:
         │   ├── ticket-events (3 partitions)
         │   └── ticket-responses (3 partitions)
         │
         ▼
┌─────────────────┐
│    Kafka UI     │ Port 8081
│  (Monitoring)   │
└─────────────────┘
```

**Rôle**: Infrastructure de messaging pour la communication asynchrone entre les composants.

**Topics**:
- `ticket-events`: Événements métier (achats, échanges)
- `ticket-responses`: Réponses du traitement Flink

### 2. Service MCP (Model Context Protocol)

```
┌──────────────────────────────────┐
│       MCP Service (FastAPI)      │ Port 8000
├──────────────────────────────────┤
│ Endpoints:                       │
│  - POST /purchase                │
│  - POST /exchange                │
│  - POST /availability            │
│  - GET  /tickets                 │
│  - GET  /routes                  │
├──────────────────────────────────┤
│ Base de données en mémoire:      │
│  - tickets_db: Dict[str, Ticket] │
│  - available_routes: List[Route] │
└──────────────────────────────────┘
```

**Rôle**: Simule les APIs métier pour la gestion des billets.

**Technologies**:
- FastAPI (Python)
- Pydantic pour la validation
- Docker pour le déploiement

**Modèle de données**:
```python
Ticket:
  - id: str
  - passenger_name: str
  - origin: str
  - destination: str
  - departure_date: str
  - price: float
  - status: str (available, sold, exchanged)
```

### 3. Agent Koog A2A

```
┌────────────────────────────────────────┐
│      Koog Agent (Kotlin + Ktor)        │ Port 8080
├────────────────────────────────────────┤
│ A2A Server:                            │
│  - POST /a2a (endpoint principal)      │
│  - GET  /capabilities                  │
│  - GET  /health                        │
├────────────────────────────────────────┤
│ Tools:                                 │
│  - PurchaseTicketTool                  │
│  - ExchangeTicketTool                  │
│  - CheckAvailabilityTool               │
│  - ListTicketsTool                     │
├────────────────────────────────────────┤
│ Kafka Integration:                     │
│  - KafkaEventProducer (publier)        │
│  - KafkaEventConsumer (consommer)      │
├────────────────────────────────────────┤
│ MCP Client:                            │
│  - TicketApiClient (HTTP)              │
└────────────────────────────────────────┘
```

**Rôle**: Agent intelligent exposant une interface A2A et orchestrant les interactions avec MCP et Kafka.

**Technologies**:
- Kotlin
- Ktor (serveur HTTP)
- Kafka Clients
- Coroutines pour l'asynchrone

**Format A2A Request**:
```json
{
  "action": "purchase_ticket",
  "parameters": {
    "passenger_name": "...",
    "origin": "...",
    "destination": "...",
    "departure_date": "...",
    "payment_method": "..."
  }
}
```

**Format A2A Response**:
```json
{
  "success": true,
  "data": {
    "result": "..."
  },
  "error": null
}
```

### 4. Apache Flink (Optionnel)

```
┌─────────────────────────────────────┐
│    Flink Job Manager                │ Port 8082
│  (Orchestration)                    │
└────────┬────────────────────────────┘
         │
         ▼
┌─────────────────────────────────────┐
│    Flink Task Manager               │
│  (Exécution)                        │
├─────────────────────────────────────┤
│ Job: TicketEventProcessor           │
│  - Consomme: ticket-events          │
│  - Traite: validation, règles       │
│  - Produit: ticket-responses        │
└─────────────────────────────────────┘
```

**Rôle**: Traitement en streaming des événements Kafka avec logique métier complexe.

**Traitements**:
- Validation des demandes d'achat
- Calcul des frais d'échange
- Application des règles métier
- Enrichissement des événements

## Flux de Données

### Flux 1: Achat de Billet via A2A

```
1. Client A2A
   │
   │ POST /a2a
   │ {"action": "purchase_ticket", "parameters": {...}}
   ▼
2. Agent Koog
   │
   ├─► KafkaProducer.sendEvent("ticket-events", "purchase_request", {...})
   │   │
   │   ▼ Kafka Topic: ticket-events
   │   │
   │   ├─► Flink Job (optionnel)
   │   │   │ - Validation
   │   │   │ - Règles métier
   │   │   ▼
   │   │   Kafka Topic: ticket-responses
   │   │
   │   └─► KafkaConsumer (agent)
   │
   ├─► TicketApiClient.purchaseTicket(...)
   │   │
   │   │ POST http://mcp-service:8000/purchase
   │   ▼
   │   MCP Service
   │   │ - Vérifier disponibilité
   │   │ - Créer/Mettre à jour billet
   │   │ - Retourner résultat
   │   │
   │   ▼ Réponse JSON
   │
   ├─► KafkaProducer.sendEvent("ticket-events", "purchase_completed", {...})
   │
   ▼ Réponse A2A
   Client
```

### Flux 2: Vérification de Disponibilité

```
Client A2A
   │
   │ POST /a2a {"action": "check_availability", ...}
   ▼
Agent Koog
   │
   │ (Pas d'événement Kafka pour les lectures)
   │
   ├─► TicketApiClient.checkAvailability(...)
   │   │
   │   │ POST http://mcp-service:8000/availability
   │   ▼
   │   MCP Service
   │   │ - Chercher billets disponibles
   │   │ - Vérifier route
   │   │ - Retourner disponibilité
   │   │
   │   ▼ Réponse JSON
   │
   ▼ Réponse A2A
Client
```

### Flux 3: Échange de Billet

```
Client A2A
   │
   │ POST /a2a {"action": "exchange_ticket", ...}
   ▼
Agent Koog
   │
   ├─► KafkaProducer.sendEvent("ticket-events", "exchange_request", {...})
   │   │
   │   ▼ Kafka Topic: ticket-events
   │
   ├─► TicketApiClient.exchangeTicket(...)
   │   │
   │   │ POST http://mcp-service:8000/exchange
   │   ▼
   │   MCP Service
   │   │ - Vérifier billet existant
   │   │ - Calculer frais
   │   │ - Mettre à jour billet
   │   │ - Retourner résultat
   │   │
   │   ▼ Réponse JSON
   │
   ├─► KafkaProducer.sendEvent("ticket-events", "exchange_completed", {...})
   │
   ▼ Réponse A2A
Client
```

## Modèle de Communication

### Communication Synchrone (Request-Response)

```
Client ←→ Agent Koog A2A ←→ MCP Service
```

- Utilisé pour les opérations nécessitant une réponse immédiate
- HTTP/REST
- Timeout: ~30 secondes

### Communication Asynchrone (Event-Driven)

```
Agent Koog → Kafka → [Flink] → Kafka → Agent Koog
```

- Utilisé pour la traçabilité et l'audit
- Permet le traitement asynchrone
- Découplage des composants

## Stratégie de Scalabilité

### Horizontal Scaling

1. **Agent Koog**: Peut être déployé en plusieurs instances
   - Load balancer devant les agents
   - Partage de la charge via Kafka Consumer Groups

2. **MCP Service**: Stateless, peut être scalé horizontalement
   - Nécessite une vraie base de données partagée (Redis, PostgreSQL)

3. **Kafka**: Réplication et partitionnement
   - 3 partitions par topic
   - Facteur de réplication configuré

4. **Flink**: Parallélisation native
   - TaskManager slots configurables
   - Distribution automatique du traitement

### Vertical Scaling

- Augmenter les ressources des containers Docker
- Configurer les pools de threads Kafka
- Ajuster les paramètres JVM pour Flink

## Résilience et Fiabilité

### Stratégies Implémentées

1. **Retry Logic**:
   - Kafka: 3 tentatives de publication
   - HTTP Client: Timeout configuré

2. **Health Checks**:
   - Endpoint `/health` sur l'agent
   - Docker health checks sur tous les services

3. **Graceful Shutdown**:
   - Fermeture propre des producteurs/consommateurs Kafka
   - Flush des messages en attente

### Stratégies à Implémenter

1. **Circuit Breaker**: Pour les appels MCP
2. **Dead Letter Queue**: Pour les messages en erreur
3. **Idempotence**: Pour éviter les duplications
4. **Compensation**: Pour annuler des transactions

## Monitoring et Observabilité

### Logs

- **Structured Logging**: Format JSON avec contexte
- **Correlation IDs**: Pour tracer les requêtes
- **Log Levels**: INFO, WARN, ERROR

### Métriques

- **Kafka Metrics**: Via Kafka UI
  - Lag des consommateurs
  - Taux de messages
  - Partitionnement

- **Flink Metrics**: Via Dashboard
  - Latence de traitement
  - Backpressure
  - Checkpoints

### Tracing (à implémenter)

- OpenTelemetry
- Jaeger ou Zipkin
- Traçage distribué des requêtes

## Sécurité

### Implémenté

- Réseau Docker isolé
- Ports exposés uniquement si nécessaire

### À Implémenter

1. **Authentication**: JWT pour l'API A2A
2. **Authorization**: RBAC pour les actions
3. **Encryption**: TLS pour Kafka et HTTP
4. **Secrets Management**: Vault ou similaire
5. **Rate Limiting**: Protection contre les abus

## Évolutions Futures

1. **Persistance**: Base de données PostgreSQL ou MongoDB
2. **Cache**: Redis pour améliorer les performances
3. **Service Mesh**: Istio pour la gestion du trafic
4. **Event Sourcing**: Stocker tous les événements
5. **CQRS**: Séparer lecture et écriture
6. **GraphQL**: Alternative à REST
7. **WebSocket**: Pour les notifications en temps réel
8. **Multi-tenant**: Support de plusieurs clients
