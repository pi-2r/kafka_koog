# 🎯 Système de Billetterie Koog A2A - Récapitulatif

## ✅ Ce qui a été implémenté

### 1. Infrastructure Kafka ✓
- **Docker Compose** avec Kafka, Zookeeper, Kafka UI et Flink
- **Topics Kafka** configurés avec 3 partitions
- **Kafka UI** accessible sur le port 8081
- Configuration complète et prête à l'emploi

### 2. Service MCP (Model Context Protocol) ✓
- **API REST FastAPI** avec 5 endpoints principaux
- **Simulation complète** de la gestion des billets
- Endpoints:
  - `POST /purchase` - Acheter un billet
  - `POST /exchange` - Échanger un billet
  - `POST /availability` - Vérifier la disponibilité
  - `GET /tickets` - Lister les billets
  - `GET /routes` - Routes disponibles
- **Base de données en mémoire** avec billets et routes pré-configurés
- **Containerisé** avec Docker

### 3. Agent Koog A2A ✓
- **Serveur A2A** en Kotlin avec Ktor sur le port 8080
- **4 outils** implémentés:
  - PurchaseTicketTool
  - ExchangeTicketTool
  - CheckAvailabilityTool
  - ListTicketsTool
- **Client HTTP** pour communiquer avec le service MCP
- **Endpoints**:
  - `POST /a2a` - Interface principale A2A
  - `GET /capabilities` - Actions disponibles
  - `GET /health` - Santé du service

### 4. Intégration Kafka ✓
- **KafkaEventProducer** pour publier des événements
- **KafkaEventConsumer** pour consommer des événements
- **Topics**:
  - `ticket-events` - Événements métier
  - `ticket-responses` - Réponses du traitement
- **Événements** publiés pour chaque action:
  - purchase_request / purchase_completed
  - exchange_request / exchange_completed

### 5. Apache Flink (Optionnel) ✓
- **Job Flink** pour le traitement des événements
- **FlinkTicketProcessor** avec logique de validation
- **Architecture** JobManager + TaskManager
- **Dashboard** accessible sur le port 8082

### 6. Scripts et Documentation ✓
- **Scripts de démarrage**: `start_system.sh`
- **Scripts d'arrêt**: `stop_system.sh`
- **Scripts de test**: `test_system.sh` (bash) et `test_python.py` (Python)
- **Documentation complète**:
  - README.md - Guide principal
  - QUICKSTART.md - Démarrage rapide
  - ARCHITECTURE.md - Architecture détaillée
  - COMMANDS.md - Commandes utiles
  - examples.json - Exemples de requêtes

## 📁 Structure du Projet

```
kafka_koog/
├── docker-compose.yml              # Configuration Docker
├── .gitignore                      # Fichiers à ignorer
├── README.md                       # Documentation principale
├── QUICKSTART.md                   # Guide de démarrage rapide
├── ARCHITECTURE.md                 # Documentation architecture
├── COMMANDS.md                     # Commandes utiles
├── examples.json                   # Exemples de requêtes
│
├── scripts/                        # Scripts utilitaires
│   ├── start_system.sh            # Démarrage complet
│   ├── stop_system.sh             # Arrêt du système
│   ├── test_system.sh             # Tests d'intégration
│   ├── test_python.py             # Tests Python
│   └── requirements.txt           # Dépendances Python
│
├── mcp-service/                    # Service MCP
│   ├── main.py                    # API FastAPI
│   ├── Dockerfile                 # Image Docker
│   └── requirements.txt           # Dépendances Python
│
├── koog-agent/                     # Agent Koog A2A
│   ├── build.gradle.kts           # Configuration Gradle
│   ├── settings.gradle.kts        # Settings Gradle
│   ├── gradle/                    # Gradle wrapper
│   └── src/main/
│       ├── kotlin/com/koog/agent/
│       │   ├── Main.kt            # Point d'entrée
│       │   ├── mcp/
│       │   │   └── TicketApiClient.kt
│       │   ├── kafka/
│       │   │   ├── KafkaEventProducer.kt
│       │   │   └── KafkaEventConsumer.kt
│       │   └── tools/
│       │       └── Tools.kt
│       └── resources/
│           └── logback.xml
│
└── flink-processor/                # Processeur Flink
    ├── build.gradle.kts           # Configuration Gradle
    └── src/main/kotlin/com/koog/flink/
        └── FlinkTicketProcessor.kt
```

## 🚀 Démarrage Rapide

### Étape 1: Démarrer l'infrastructure
```bash
chmod +x scripts/*.sh
./scripts/start_system.sh
```

Cela démarre:
- Zookeeper (port 2181)
- Kafka (port 9092)
- Kafka UI (port 8081)
- Service MCP (port 8000)
- Flink JobManager (port 8082)
- Flink TaskManager

### Étape 2: Démarrer l'agent Koog
```bash
cd koog-agent
./gradlew run
```

L'agent sera accessible sur http://localhost:8080

### Étape 3: Tester
```bash
./scripts/test_system.sh
```

## 🔗 Points d'Accès

| Service | URL | Description |
|---------|-----|-------------|
| Kafka | localhost:9092 | Broker Kafka |
| Kafka UI | http://localhost:8081 | Interface web Kafka |
| Service MCP | http://localhost:8000 | API REST billets |
| Agent Koog A2A | http://localhost:8080 | Interface A2A |
| Flink Dashboard | http://localhost:8082 | Monitoring Flink |

## 📝 Exemples d'Utilisation

### Acheter un billet via A2A
```bash
curl -X POST http://localhost:8080/a2a \
  -H "Content-Type: application/json" \
  -d '{
    "action": "purchase_ticket",
    "parameters": {
      "passenger_name": "Jean Dupont",
      "origin": "Paris",
      "destination": "Lyon",
      "departure_date": "2025-11-20",
      "payment_method": "card"
    }
  }'
```

### Vérifier la disponibilité
```bash
curl -X POST http://localhost:8080/a2a \
  -H "Content-Type: application/json" \
  -d '{
    "action": "check_availability",
    "parameters": {
      "origin": "Paris",
      "destination": "Marseille",
      "departure_date": "2025-11-25"
    }
  }'
```

### Lister les billets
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

## 🔄 Flux de Communication

```
Client
  ↓ POST /a2a
Agent Koog A2A
  ↓ HTTP Request          ↓ Kafka Event
Service MCP          →    Kafka (ticket-events)
  ↓ JSON Response         ↓ Consume
Agent Koog A2A      ←    [Flink Processor]
  ↓ A2A Response          ↓ Produce
Client              ←    Kafka (ticket-responses)
```

## 🛠️ Technologies Utilisées

- **Kotlin** + Ktor - Agent A2A
- **Python** + FastAPI - Service MCP
- **Apache Kafka** - Message Bus
- **Apache Flink** - Stream Processing
- **Docker** + Docker Compose - Containerisation
- **Gradle** - Build Kotlin
- **Zookeeper** - Coordination Kafka

## 📊 Événements Kafka

### Topic: ticket-events
Événements publiés:
- `purchase_request` - Demande d'achat
- `purchase_completed` - Achat terminé
- `exchange_request` - Demande d'échange
- `exchange_completed` - Échange terminé

### Topic: ticket-responses
Réponses du processeur Flink:
- `purchase_validated` - Achat validé
- `exchange_validated` - Échange validé

## ✨ Fonctionnalités Principales

1. **Protocol A2A**: Interface standardisée pour la communication agent-to-agent
2. **Event-Driven**: Architecture basée sur les événements Kafka
3. **Asynchrone**: Traitement non-bloquant avec Kotlin Coroutines
4. **Scalable**: Conception permettant la mise à l'échelle horizontale
5. **Observable**: Monitoring via Kafka UI et Flink Dashboard
6. **Résilient**: Retry logic et health checks
7. **Containerisé**: Déploiement simple avec Docker

## 🧪 Tests

### Tests Automatisés
```bash
# Tests shell complets
./scripts/test_system.sh

# Tests Python détaillés
cd scripts
pip install -r requirements.txt
python test_python.py
```

### Tests Manuels
Voir les exemples dans `examples.json` et `COMMANDS.md`

## 📈 Prochaines Étapes

### Court Terme
- [ ] Ajouter des tests unitaires
- [ ] Implémenter l'authentification JWT
- [ ] Ajouter une vraie base de données
- [ ] Implémenter le circuit breaker

### Moyen Terme
- [ ] Event Sourcing complet
- [ ] CQRS pattern
- [ ] Monitoring avec Prometheus
- [ ] Tracing avec OpenTelemetry

### Long Terme
- [ ] Déploiement Kubernetes
- [ ] Service Mesh (Istio)
- [ ] Multi-tenant support
- [ ] GraphQL API

## 🐛 Résolution de Problèmes

### Services ne démarrent pas
```bash
docker-compose down -v
./scripts/start_system.sh
```

### Ports déjà utilisés
```bash
lsof -i :8080  # Trouver le processus
kill -9 <PID>  # Arrêter le processus
```

### Kafka ne répond pas
```bash
docker-compose restart kafka
sleep 10  # Attendre le démarrage
```

### Plus de détails
Consultez `COMMANDS.md` pour toutes les commandes de debugging.

## 📚 Documentation

- **README.md** - Guide complet et détaillé
- **QUICKSTART.md** - Démarrage en 5 minutes
- **ARCHITECTURE.md** - Diagrammes et explications
- **COMMANDS.md** - Toutes les commandes utiles
- **examples.json** - Exemples de requêtes

## 🎓 Ressources

### Kafka
- [Documentation Kafka](https://kafka.apache.org/documentation/)
- [Kafka UI](https://github.com/provectus/kafka-ui)

### Flink
- [Documentation Flink](https://flink.apache.org/)
- [Flink Kafka Connector](https://nightlies.apache.org/flink/flink-docs-master/docs/connectors/datastream/kafka/)

### Koog
- [Koog Framework](https://github.com/koog-ai/koog)
- [A2A Protocol](https://www.anthropic.com/research/building-effective-agents)

### Kotlin
- [Kotlin Coroutines](https://kotlinlang.org/docs/coroutines-overview.html)
- [Ktor](https://ktor.io/)

## 🤝 Contribution

Ce projet est un exemple éducatif. Pour contribuer:
1. Fork le projet
2. Créer une branche feature
3. Commiter les changements
4. Pusher vers la branche
5. Ouvrir une Pull Request

## 📄 Licence

Projet éducatif - Libre d'utilisation

---

**Système créé pour démontrer l'intégration de Koog A2A avec Apache Kafka**

Pour toute question, consultez la documentation ou les exemples fournis.
