# Commandes Utiles - Système Koog A2A

## Docker & Docker Compose

### Gestion des Services

```bash
# Démarrer tous les services
docker-compose up -d

# Démarrer un service spécifique
docker-compose up -d kafka

# Arrêter tous les services
docker-compose down

# Arrêter et supprimer les volumes
docker-compose down -v

# Redémarrer un service
docker-compose restart mcp-service

# Voir les logs
docker-compose logs -f
docker-compose logs -f kafka
docker-compose logs -f mcp-service

# Voir l'état des services
docker-compose ps

# Reconstruire un service
docker-compose up -d --build mcp-service
```

### Inspection des Containers

```bash
# Entrer dans un container
docker exec -it kafka bash
docker exec -it mcp-service bash

# Voir les ressources utilisées
docker stats

# Inspecter un container
docker inspect kafka
```

## Kafka

### Topics

```bash
# Lister les topics
docker exec kafka kafka-topics --list --bootstrap-server localhost:9092

# Créer un topic
docker exec kafka kafka-topics --create \
  --bootstrap-server localhost:9092 \
  --replication-factor 1 \
  --partitions 3 \
  --topic mon-topic

# Décrire un topic
docker exec kafka kafka-topics --describe \
  --bootstrap-server localhost:9092 \
  --topic ticket-events

# Supprimer un topic
docker exec kafka kafka-topics --delete \
  --bootstrap-server localhost:9092 \
  --topic mon-topic
```

### Produire et Consommer

```bash
# Produire des messages
docker exec -it kafka kafka-console-producer \
  --bootstrap-server localhost:9092 \
  --topic ticket-events

# Consommer des messages (depuis le début)
docker exec -it kafka kafka-console-consumer \
  --bootstrap-server localhost:9092 \
  --topic ticket-events \
  --from-beginning

# Consommer avec clés et timestamps
docker exec -it kafka kafka-console-consumer \
  --bootstrap-server localhost:9092 \
  --topic ticket-events \
  --from-beginning \
  --property print.key=true \
  --property print.timestamp=true

# Consommer en groupe
docker exec -it kafka kafka-console-consumer \
  --bootstrap-server localhost:9092 \
  --topic ticket-events \
  --group test-group
```

### Consumer Groups

```bash
# Lister les groupes de consommateurs
docker exec kafka kafka-consumer-groups \
  --bootstrap-server localhost:9092 \
  --list

# Décrire un groupe
docker exec kafka kafka-consumer-groups \
  --bootstrap-server localhost:9092 \
  --describe \
  --group koog-agent-group

# Voir le lag
docker exec kafka kafka-consumer-groups \
  --bootstrap-server localhost:9092 \
  --describe \
  --group koog-agent-group \
  --members \
  --verbose
```

### Monitoring Kafka

```bash
# Vérifier la disponibilité
docker exec kafka kafka-broker-api-versions \
  --bootstrap-server localhost:9092

# Voir les partitions
docker exec kafka kafka-topics --describe \
  --bootstrap-server localhost:9092

# Performance du producteur
docker exec kafka kafka-run-class kafka.tools.ProducerPerformance \
  --topic ticket-events \
  --num-records 1000 \
  --record-size 100 \
  --throughput -1 \
  --producer-props bootstrap.servers=localhost:9092
```

## API Testing avec cURL

### Service MCP

```bash
# Santé du service
curl http://localhost:8000/

# Liste des routes
curl http://localhost:8000/routes | jq

# Liste des billets
curl http://localhost:8000/tickets | jq

# Billets disponibles
curl "http://localhost:8000/tickets?status=available" | jq

# Acheter un billet
curl -X POST http://localhost:8000/purchase \
  -H "Content-Type: application/json" \
  -d '{
    "passenger_name": "Test User",
    "origin": "Paris",
    "destination": "Lyon",
    "departure_date": "2025-11-20",
    "payment_method": "card"
  }' | jq

# Vérifier disponibilité
curl -X POST http://localhost:8000/availability \
  -H "Content-Type: application/json" \
  -d '{
    "origin": "Paris",
    "destination": "Marseille",
    "departure_date": "2025-11-25"
  }' | jq

# Échanger un billet
curl -X POST http://localhost:8000/exchange \
  -H "Content-Type: application/json" \
  -d '{
    "ticket_id": "TICKET_ID",
    "new_destination": "Bordeaux",
    "new_departure_date": "2025-12-01"
  }' | jq
```

### Agent Koog A2A

```bash
# Santé
curl http://localhost:8080/health | jq

# Capacités
curl http://localhost:8080/capabilities | jq

# Acheter via A2A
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
  }' | jq

# Vérifier disponibilité via A2A
curl -X POST http://localhost:8080/a2a \
  -H "Content-Type: application/json" \
  -d '{
    "action": "check_availability",
    "parameters": {
      "origin": "Paris",
      "destination": "Bordeaux",
      "departure_date": "2025-11-25"
    }
  }' | jq

# Lister les billets via A2A
curl -X POST http://localhost:8080/a2a \
  -H "Content-Type: application/json" \
  -d '{
    "action": "list_tickets",
    "parameters": {
      "status": "available"
    }
  }' | jq

# Échanger via A2A
curl -X POST http://localhost:8080/a2a \
  -H "Content-Type: application/json" \
  -d '{
    "action": "exchange_ticket",
    "parameters": {
      "ticket_id": "TICKET_ID",
      "new_destination": "Marseille",
      "new_departure_date": "2025-11-28"
    }
  }' | jq
```

## Gradle (Agent Koog)

```bash
cd koog-agent

# Compiler
./gradlew build

# Compiler sans les tests
./gradlew build -x test

# Exécuter
./gradlew run

# Nettoyer
./gradlew clean

# Rafraîchir les dépendances
./gradlew build --refresh-dependencies

# Voir les dépendances
./gradlew dependencies

# Créer un JAR exécutable
./gradlew jar

# Tests
./gradlew test

# Vérifier le style de code
./gradlew ktlintCheck

# Formatter le code
./gradlew ktlintFormat
```

## Python (Service MCP en local)

```bash
cd mcp-service

# Créer un environnement virtuel
python3 -m venv venv
source venv/bin/activate

# Installer les dépendances
pip install -r requirements.txt

# Lancer le service
python main.py
# ou
uvicorn main:app --reload --port 8000

# Lancer avec des workers
uvicorn main:app --workers 4 --port 8000
```

## Debugging

### Vérifier les Ports

```bash
# Voir les ports utilisés
lsof -i :8080
lsof -i :9092
lsof -i :8000

# Tuer un processus sur un port
kill -9 $(lsof -t -i:8080)
```

### Logs Détaillés

```bash
# Logs avec timestamps
docker-compose logs -f -t

# Logs depuis une date
docker-compose logs --since 2025-10-31T10:00:00

# Dernières N lignes
docker-compose logs --tail 100 kafka
```

### Tests de Connectivité

```bash
# Tester une connexion TCP
nc -zv localhost 9092
nc -zv localhost 8080

# Tester une URL
curl -v http://localhost:8080/health

# Tester avec timeout
curl --max-time 5 http://localhost:8000/
```

### Monitoring Système

```bash
# Mémoire et CPU des containers
docker stats --no-stream

# Espace disque
docker system df

# Nettoyer l'espace
docker system prune -f
docker volume prune -f

# Voir les réseaux
docker network ls
docker network inspect kafka_koog_kafka-network
```

## Performance Testing

### Apache Bench

```bash
# Test de charge sur MCP
ab -n 1000 -c 10 http://localhost:8000/tickets

# Test POST sur A2A
ab -n 100 -c 5 -p request.json -T application/json \
  http://localhost:8080/a2a
```

### Avec hey

```bash
# Installer hey
go install github.com/rakyll/hey@latest

# Test simple
hey -n 1000 -c 10 http://localhost:8080/health

# Test POST
hey -n 100 -c 5 -m POST \
  -H "Content-Type: application/json" \
  -d '{"action":"list_tickets","parameters":{}}' \
  http://localhost:8080/a2a
```

## Backup et Restore

### Kafka Data

```bash
# Export des topics
docker exec kafka kafka-console-consumer \
  --bootstrap-server localhost:9092 \
  --topic ticket-events \
  --from-beginning \
  --max-messages 1000 > backup-ticket-events.txt

# Import dans un topic
cat backup-ticket-events.txt | docker exec -i kafka kafka-console-producer \
  --bootstrap-server localhost:9092 \
  --topic ticket-events-backup
```

### Configuration

```bash
# Sauvegarder la configuration Docker
docker-compose config > docker-compose-backup.yml

# Export des images
docker save kafka:latest | gzip > kafka-image.tar.gz

# Import des images
docker load < kafka-image.tar.gz
```

## Maintenance

### Nettoyage

```bash
# Supprimer les containers arrêtés
docker container prune -f

# Supprimer les images non utilisées
docker image prune -f

# Supprimer les volumes non utilisés
docker volume prune -f

# Nettoyage complet
docker system prune -af --volumes
```

### Mise à Jour

```bash
# Mettre à jour les images
docker-compose pull

# Redémarrer avec les nouvelles images
docker-compose up -d --force-recreate
```

## Scripts Personnalisés

### Script de Monitoring

```bash
#!/bin/bash
# monitor.sh - Monitorer le système

while true; do
  clear
  echo "=== Status des Services ==="
  docker-compose ps
  
  echo -e "\n=== Kafka Topics ==="
  docker exec kafka kafka-topics --list --bootstrap-server localhost:9092
  
  echo -e "\n=== Consumer Groups ==="
  docker exec kafka kafka-consumer-groups --list --bootstrap-server localhost:9092
  
  sleep 5
done
```

### Script de Test en Boucle

```bash
#!/bin/bash
# load_test.sh - Test de charge simple

for i in {1..100}; do
  curl -s -X POST http://localhost:8080/a2a \
    -H "Content-Type: application/json" \
    -d "{
      \"action\": \"purchase_ticket\",
      \"parameters\": {
        \"passenger_name\": \"User $i\",
        \"origin\": \"Paris\",
        \"destination\": \"Lyon\",
        \"departure_date\": \"2025-11-20\",
        \"payment_method\": \"card\"
      }
    }" | jq -r '.success'
  
  echo "Request $i completed"
  sleep 0.1
done
```

## Variables d'Environnement

### Configurer Kafka

```bash
# Dans docker-compose.yml ou .env
KAFKA_HEAP_OPTS=-Xmx1G -Xms1G
KAFKA_LOG_RETENTION_HOURS=168
KAFKA_LOG_SEGMENT_BYTES=1073741824
KAFKA_NUM_PARTITIONS=3
```

### Configurer l'Agent

```bash
# Variables pour l'agent Koog
export KAFKA_BOOTSTRAP_SERVERS=localhost:9092
export MCP_SERVICE_URL=http://localhost:8000
export A2A_PORT=8080
export LOG_LEVEL=INFO
```

## Troubleshooting Rapide

```bash
# Vérifier que tout fonctionne
./scripts/test_system.sh

# Redémarrer complètement
docker-compose down -v && ./scripts/start_system.sh

# Voir les erreurs récentes
docker-compose logs --tail 50 | grep -i error

# Vérifier la connectivité Kafka
docker exec kafka kafka-broker-api-versions --bootstrap-server localhost:9092

# Vérifier le service MCP
curl -f http://localhost:8000/ || echo "MCP service down"

# Vérifier l'agent Koog
curl -f http://localhost:8080/health || echo "Koog agent down"
```
