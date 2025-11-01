# Guide de Démarrage Rapide

## Installation en 5 minutes

### Étape 1: Prérequis
```bash
# Vérifier Docker
docker --version
docker-compose --version

# Vérifier Java
java -version  # Doit être 17+
```

### Étape 2: Cloner et configurer
```bash
cd kafka_koog

# Rendre les scripts exécutables
chmod +x scripts/*.sh
```

### Étape 3: Démarrer l'infrastructure
```bash
./scripts/start_system.sh
```

Attendez environ 30 secondes pour que tous les services démarrent.

### Étape 4: Démarrer l'agent Koog
```bash
cd koog-agent
./gradlew run
```

### Étape 5: Tester
```bash
# Dans un autre terminal
./scripts/test_system.sh
```

## Vérification Rapide

### 1. Vérifier que tous les services sont actifs
```bash
docker ps
```

Vous devriez voir:
- kafka
- zookeeper
- kafka-ui
- mcp-service
- flink-jobmanager
- flink-taskmanager

### 2. Tester l'API MCP
```bash
curl http://localhost:8000/
```

Réponse attendue: JSON avec la liste des endpoints

### 3. Tester l'agent Koog A2A
```bash
curl http://localhost:8080/health
```

Réponse attendue: `{"status":"healthy"}`

### 4. Vérifier Kafka UI
Ouvrir dans le navigateur: http://localhost:8081

## Premiers Tests

### Test 1: Acheter un billet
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

### Test 2: Vérifier la disponibilité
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

### Test 3: Lister les billets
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

## Surveillance

### Kafka UI
- URL: http://localhost:8081
- Permet de voir les topics, messages, et consommateurs

### Flink Dashboard
- URL: http://localhost:8082
- Permet de voir les jobs de traitement en cours

### Service MCP
- URL: http://localhost:8000
- Documentation API disponible sur la page d'accueil

### Agent Koog A2A
- URL: http://localhost:8080
- Endpoints:
  - `/health` - Santé du service
  - `/capabilities` - Actions disponibles
  - `/a2a` - Endpoint principal A2A

## Commandes Utiles

### Voir les logs
```bash
# Tous les services
docker-compose logs -f

# Service spécifique
docker-compose logs -f mcp-service
docker-compose logs -f kafka
```

### Redémarrer un service
```bash
docker-compose restart mcp-service
```

### Arrêter le système
```bash
./scripts/stop_system.sh
```

### Nettoyer complètement
```bash
docker-compose down -v
docker system prune -f
```

## Résolution de Problèmes

### Problème: "Port already in use"
```bash
# Trouver le processus utilisant le port
lsof -i :8080  # ou 8000, 9092, etc.

# Arrêter le processus
kill -9 <PID>
```

### Problème: "Kafka not ready"
```bash
# Vérifier l'état de Kafka
docker exec kafka kafka-broker-api-versions --bootstrap-server localhost:9092

# Redémarrer Kafka
docker-compose restart kafka
```

### Problème: "Cannot connect to MCP service"
```bash
# Vérifier les logs
docker-compose logs mcp-service

# Reconstruire et redémarrer
docker-compose up -d --build mcp-service
```

### Problème: "Agent Koog fails to start"
```bash
# Nettoyer le build Gradle
cd koog-agent
./gradlew clean

# Reconstruire
./gradlew build --refresh-dependencies

# Relancer
./gradlew run
```

## Prochaines Étapes

1. **Explorer les APIs**: Consultez le README.md pour tous les endpoints disponibles
2. **Consulter Kafka UI**: Regardez les événements en temps réel
3. **Modifier le code**: Ajoutez de nouvelles fonctionnalités
4. **Déployer en production**: Suivez le guide de déploiement

## Support

Pour plus d'informations, consultez:
- `README.md` - Documentation complète
- `scripts/test_system.sh` - Script de test complet
- `docker-compose.yml` - Configuration des services
