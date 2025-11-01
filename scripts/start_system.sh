#!/bin/bash

# Script de démarrage pour le système complet

set -e

echo "========================================="
echo "Démarrage du système Koog A2A"
echo "========================================="
echo ""

# Couleurs pour l'affichage
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

cd "$(dirname "$0")/.."

echo -e "${YELLOW}1. Nettoyage des containers existants...${NC}"
docker compose down -v 2>/dev/null || true
echo ""

echo -e "${YELLOW}2. Démarrage des services Docker...${NC}"
docker compose up -d zookeeper kafka kafka-ui
echo ""

echo -e "${YELLOW}3. Attente du démarrage de Kafka (30 secondes)...${NC}"
sleep 30
echo ""

echo -e "${YELLOW}4. Création des topics Kafka...${NC}"
docker exec kafka kafka-topics --create \
    --bootstrap-server localhost:9092 \
    --replication-factor 1 \
    --partitions 3 \
    --topic ticket-events \
    --if-not-exists

docker exec kafka kafka-topics --create \
    --bootstrap-server localhost:9092 \
    --replication-factor 1 \
    --partitions 3 \
    --topic ticket-responses \
    --if-not-exists

echo ""
echo -e "${YELLOW}5. Liste des topics créés:${NC}"
docker exec kafka kafka-topics --list --bootstrap-server localhost:9092
echo ""

echo -e "${YELLOW}6. Démarrage du service MCP...${NC}"
docker compose up -d mcp-service
echo ""

echo -e "${YELLOW}7. Attente du démarrage du service MCP (10 secondes)...${NC}"
sleep 10
echo ""

echo -e "${YELLOW}8. Démarrage de Flink (optionnel)...${NC}"
docker compose up -d flink-jobmanager flink-taskmanager
echo ""

echo "========================================="
echo -e "${GREEN}Système démarré avec succès!${NC}"
echo "========================================="
echo ""
echo "Services disponibles:"
echo "  - Kafka: localhost:9092"
echo "  - Kafka UI: http://localhost:8081"
echo "  - Service MCP: http://localhost:8000"
echo "  - Flink Dashboard: http://localhost:8082"
echo ""
echo "Pour démarrer l'agent Koog:"
echo "  cd koog-agent"
echo "  ./gradlew run"
echo ""
echo "Pour tester le système:"
echo "  ./scripts/test_system.sh"
echo ""
echo "Pour voir les logs:"
echo "  docker compose logs -f"
echo ""
