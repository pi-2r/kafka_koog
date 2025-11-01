# Système de Billetterie Koog A2A avec Kafka

Ce projet implémente un système de vente et d'échange de billets de voyage utilisant **l'architecture moderne pour agents AI** décrite dans l'article ["A2A, MCP, Kafka and Flink: The New Stack for AI Agents"](https://thenewstack.io/a2a-mcp-kafka-and-flink-the-new-stack-for-ai-agents/).

## 🏆 Conformité Architecture : 85%

Le système respecte les **4 couches essentielles** de la nouvelle stack pour agents AI :

1. ✅ **Protocols** : A2A (Agent-to-Agent) + MCP (Model Context Protocol)
2. ✅ **Agent Logic** : Koog Agent en Kotlin avec outils métier
3. ✅ **Messaging Infrastructure** : Apache Kafka (event-driven backbone)
4. ✅ **Real-time Processing** : Apache Flink (stream processing)

> 📚 Voir [ARCHITECTURE_COMPLIANCE.md](ARCHITECTURE_COMPLIANCE.md) pour l'analyse détaillée de conformité

## Technologies

- **Google A2A Protocol** pour la communication inter-agents
- **Anthropic MCP** pour l'accès aux outils et APIs
- **Apache Kafka** pour la communication event-driven
- **Apache Flink** pour le traitement en temps réel
- **Kotlin + Ktor** pour l'agent A2A
- **Python + FastAPI** pour le service MCP
- **Docker** pour le déploiement

## Architecture

```
┌─────────────────┐
│  Client A2A     │
└────────┬────────┘
         │
         │ HTTP/A2A
         ▼
┌─────────────────────────────┐
│   Koog Agent (Port 8080)    │
│  - Serveur A2A              │
│  - Outils MCP               │
│  - Client Kafka             │
└───────┬─────────────────────┘
        │
        ├─────────────► Kafka (Port 9092)
        │               - Topic: ticket-events
        │               - Topic: ticket-responses
        │
        └─────────────► MCP Service (Port 8000)
                        - API REST pour billets
                        - Endpoints: purchase, exchange, availability
```

## Prérequis

- Docker et Docker Compose
- Java 17 ou supérieur (pour l'agent Koog)
- Gradle (pour compiler l'agent Koog)
- Python 3.11+ (si vous voulez exécuter le MCP en local)

## Installation et Démarrage

### Option 1 : Démarrage Automatique (Recommandé) ⚡

**Tout en une seule commande** - démarre l'infrastructure ET l'agent :

```bash
./scripts/start_all.sh
```

Ce script automatique va :
1. ✅ Démarrer Zookeeper, Kafka, Kafka UI, MCP Service, Flink
2. ✅ Créer les topics Kafka nécessaires
3. ✅ Attendre que tous les services soient prêts
4. ✅ Compiler l'agent Koog automatiquement
5. ✅ Démarrer l'agent sur http://localhost:8080

**Appuyez sur `Ctrl+C` pour arrêter l'agent** (l'infrastructure continuera de tourner)

### Option 2 : Démarrage Manuel (Contrôle Total) 🔧

#### Étape 1 : Infrastructure

```bash
# Rendre les scripts exécutables (première fois seulement)
chmod +x scripts/*.sh

# Démarrer l'infrastructure Docker
./scripts/start_system.sh
```

#### Étape 2 : Agent Koog

```bash
# Méthode A - Script automatique
./scripts/start_agent.sh

# OU Méthode B - Manuelle
cd koog-agent
./gradlew build
./gradlew run
```

L'agent sera disponible sur `http://localhost:8080`

### Tester le Système

```bash
# Dans un nouveau terminal
./scripts/test_system.sh
```

## Services Disponibles

| Service | URL | Description |
|---------|-----|-------------|
| Kafka | localhost:9092 | Broker Kafka |
| Kafka UI | http://localhost:8081 | Interface web pour Kafka |
| Zookeeper | localhost:2181 | Coordination Kafka |
| Service MCP | http://localhost:8000 | API REST pour billets |
| Agent Koog A2A | http://localhost:8080 | Serveur agent A2A |
| Flink Dashboard | http://localhost:8082 | Interface Flink |

## Utilisation

### Via l'API MCP directement

#### Acheter un billet

```bash
curl -X POST http://localhost:8000/purchase \
  -H "Content-Type: application/json" \
  -d '{
    "passenger_name": "Jean Dupont",
    "origin": "Paris",
    "destination": "Lyon",
    "departure_date": "2025-11-15",
    "payment_method": "card"
  }'
```

#### Échanger un billet

```bash
curl -X POST http://localhost:8000/exchange \
  -H "Content-Type: application/json" \
  -d '{
    "ticket_id": "TICKET_ID",
    "new_destination": "Marseille",
    "new_departure_date": "2025-11-20"
  }'
```

#### Vérifier la disponibilité

```bash
curl -X POST http://localhost:8000/availability \
  -H "Content-Type: application/json" \
  -d '{
    "origin": "Paris",
    "destination": "Lyon",
    "departure_date": "2025-11-15"
  }'
```

#### Lister les billets

```bash
# Tous les billets
curl http://localhost:8000/tickets

# Billets disponibles uniquement
curl http://localhost:8000/tickets?status=available
```

### Via l'agent Koog A2A

#### Vérifier les capacités

```bash
curl http://localhost:8080/capabilities
```

#### Acheter un billet via A2A

```bash
curl -X POST http://localhost:8080/a2a \
  -H "Content-Type: application/json" \
  -d '{
    "action": "purchase_ticket",
    "parameters": {
      "passenger_name": "Marie Martin",
      "origin": "Paris",
      "destination": "Lyon",
      "departure_date": "2025-11-20",
      "payment_method": "card"
    }
  }'
```

#### Vérifier la disponibilité via A2A

```bash
curl -X POST http://localhost:8080/a2a \
  -H "Content-Type: application/json" \
  -d '{
    "action": "check_availability",
    "parameters": {
      "origin": "Paris",
      "destination": "Bordeaux",
      "departure_date": "2025-11-25"
    }
  }'
```

#### Lister les billets via A2A

```bash
curl -X POST http://localhost:8080/a2a \
  -H "Content-Type: application/json" \
  -d '{
    "action": "list_tickets",
    "parameters": {
      "status": "available"
    }
  }'
```

## Flux de Communication

### 1. Achat de Billet

```
Client → Agent Koog (A2A) → Kafka (ticket-events) → MCP Service
                          ↓
                  Kafka (ticket-events)
                          ↓
                  Flink Processor (optionnel)
                          ↓
                  Kafka (ticket-responses)
```

### 2. Événements Kafka

L'agent publie des événements sur le topic `ticket-events`:
- `purchase_request`: Demande d'achat
- `purchase_completed`: Achat terminé
- `exchange_request`: Demande d'échange
- `exchange_completed`: Échange terminé

## Surveillance

### Kafka UI

Accédez à http://localhost:8081 pour:
- Voir les topics Kafka
- Consulter les messages
- Monitorer les consommateurs

### Flink Dashboard

Accédez à http://localhost:8082 pour:
- Voir les jobs en cours
- Monitorer le traitement des événements
- Consulter les métriques

### Logs Docker

```bash
# Tous les services
docker-compose logs -f

# Service spécifique
docker-compose logs -f mcp-service
docker-compose logs -f kafka
```

## Structure du Projet

```
kafka_koog/
├── docker-compose.yml          # Configuration Docker
├── scripts/
│   ├── start_system.sh         # Démarrage du système
│   ├── stop_system.sh          # Arrêt du système
│   └── test_system.sh          # Tests d'intégration
├── mcp-service/
│   ├── main.py                 # Service MCP FastAPI
│   ├── Dockerfile
│   └── requirements.txt
├── koog-agent/
│   ├── build.gradle.kts
│   ├── settings.gradle.kts
│   └── src/main/kotlin/com/koog/agent/
│       ├── Main.kt             # Point d'entrée agent
│       ├── mcp/
│       │   └── TicketApiClient.kt
│       ├── kafka/
│       │   ├── KafkaEventProducer.kt
│       │   └── KafkaEventConsumer.kt
│       └── tools/
│           └── Tools.kt        # Outils A2A
└── flink-processor/
    ├── build.gradle.kts
    └── src/main/kotlin/com/koog/flink/
        └── FlinkTicketProcessor.kt
```

## Développement

### Ajouter un nouvel outil à l'agent

1. Créer une nouvelle classe dans `Tools.kt`:

```kotlin
class MonNouvelOutil(
    private val apiClient: TicketApiClient
) : Tool {
    override suspend fun execute(parameters: Map<String, String>): Map<String, String> {
        // Implémentation
    }
}
```

2. Enregistrer l'outil dans `Main.kt`:

```kotlin
private val monNouvelOutil = MonNouvelOutil(ticketApiClient)
```

3. Ajouter l'action dans le handler:

```kotlin
when (request.action) {
    "mon_action" -> {
        val result = monNouvelOutil.execute(request.parameters)
        A2AResponse(success = true, data = result)
    }
    // ...
}
```

### Ajouter un endpoint au service MCP

Modifier `mcp-service/main.py`:

```python
@app.post("/mon-endpoint")
def mon_endpoint(request: MonRequest):
    # Implémentation
    return {"success": True, "data": ...}
```

## Arrêt du Système

```bash
./scripts/stop_system.sh
```

Ou manuellement:

```bash
docker-compose down
```

## Dépannage

### Kafka ne démarre pas

```bash
# Nettoyer complètement
docker-compose down -v
docker system prune -f

# Redémarrer
./scripts/start_system.sh
```

### L'agent Koog ne se connecte pas à Kafka

Vérifiez que:
1. Kafka est bien démarré: `docker ps | grep kafka`
2. Les topics sont créés: `docker exec kafka kafka-topics --list --bootstrap-server localhost:9092`
3. Le port 9092 est accessible: `nc -zv localhost 9092`

### Le service MCP ne répond pas

```bash
# Vérifier les logs
docker-compose logs mcp-service

# Redémarrer le service
docker-compose restart mcp-service
```

## 📚 Documentation Complète

### Documentation Principale
- [QUICKSTART.md](QUICKSTART.md) - Guide de démarrage rapide (5 minutes)
- [ARCHITECTURE.md](ARCHITECTURE.md) - Architecture détaillée du système
- [COMMANDS.md](COMMANDS.md) - Liste complète des commandes utiles
- [DIAGRAMS.md](DIAGRAMS.md) - Diagrammes de séquence et d'architecture
- [SUMMARY.md](SUMMARY.md) - Résumé exécutif du projet
- [INTEGRATION_EXAMPLES.md](INTEGRATION_EXAMPLES.md) - Exemples d'intégration

### Validation & Amélioration
- **[ARCHITECTURE_COMPLIANCE.md](ARCHITECTURE_COMPLIANCE.md)** - Analyse de conformité à 85% avec l'article The New Stack
- **[ROADMAP_TO_100.md](ROADMAP_TO_100.md)** - Plan d'amélioration détaillé pour atteindre 100% (5 phases, 20 semaines)

## 🚀 Prochaines Étapes (Roadmap)

### Phase 1 - Conformité A2A Complète (Priorité: HAUTE)
- [ ] Enrichir AgentCard avec capabilities complètes
- [ ] Implémenter Server-Sent Events (SSE) pour streaming
- [ ] Ajouter support des artifacts A2A

### Phase 2 - Sécurité & Résilience (Priorité: HAUTE)
- [ ] Ajouter l'authentification JWT
- [ ] Implémenter rate limiting et circuit breaker
- [ ] Ajouter retry policies avancées

### Phase 3 - Kafka Avancé (Priorité: MOYENNE)
- [ ] Intégrer Schema Registry (Avro)
- [ ] Configurer Dead Letter Queue (DLQ)
- [ ] Implémenter SASL/SSL pour Kafka

### Phase 4 - Flink State Management (Priorité: MOYENNE)
- [ ] Ajouter state backend (RocksDB)
- [ ] Configurer checkpointing
- [ ] Implémenter windowing pour agrégations

### Phase 5 - Observabilité (Priorité: BASSE)
- [ ] Ajouter métriques Prometheus
- [ ] Intégrer Jaeger pour tracing distribué
- [ ] Dashboard Grafana

> 📖 Voir [ROADMAP_TO_100.md](ROADMAP_TO_100.md) pour les détails d'implémentation avec exemples de code

## Licence

Ce projet est un exemple éducatif pour démontrer l'intégration de Koog A2A avec Kafka et respecter l'architecture moderne pour agents AI.
