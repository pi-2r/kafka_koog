#!/bin/bash

# Script de test pour le système de billetterie Koog A2A

set -e

echo "========================================="
echo "Test du système de billetterie Koog A2A"
echo "========================================="
echo ""

# Couleurs pour l'affichage
GREEN='\033[0;32m'
RED='\033[0;31m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

# URLs des services
MCP_URL="http://localhost:8000"
KOOG_URL="http://localhost:8080"
KAFKA_UI_URL="http://localhost:8081"

echo "1. Vérification de la disponibilité des services..."
echo ""

# Test MCP Service
echo -n "   - Service MCP: "
if curl -s -o /dev/null -w "%{http_code}" "$MCP_URL/" | grep -q "200"; then
    echo -e "${GREEN}✓ OK${NC}"
else
    echo -e "${RED}✗ ERREUR${NC}"
    exit 1
fi

# Test Koog Agent
echo -n "   - Agent Koog A2A: "
if curl -s -o /dev/null -w "%{http_code}" "$KOOG_URL/health" | grep -q "200"; then
    echo -e "${GREEN}✓ OK${NC}"
else
    echo -e "${RED}✗ ERREUR${NC}"
    exit 1
fi

echo ""
echo "2. Test des endpoints MCP..."
echo ""

# Test liste des billets
echo -n "   - Liste des billets: "
TICKETS_RESPONSE=$(curl -s "$MCP_URL/tickets")
if echo "$TICKETS_RESPONSE" | grep -q "tickets"; then
    echo -e "${GREEN}✓ OK${NC}"
    TICKET_COUNT=$(echo "$TICKETS_RESPONSE" | grep -o '"count":[0-9]*' | cut -d':' -f2)
    echo "     Nombre de billets: $TICKET_COUNT"
else
    echo -e "${RED}✗ ERREUR${NC}"
fi

# Test liste des routes
echo -n "   - Liste des routes: "
ROUTES_RESPONSE=$(curl -s "$MCP_URL/routes")
if echo "$ROUTES_RESPONSE" | grep -q "routes"; then
    echo -e "${GREEN}✓ OK${NC}"
else
    echo -e "${RED}✗ ERREUR${NC}"
fi

echo ""
echo "3. Test d'achat de billet via MCP..."
echo ""

PURCHASE_DATA='{
    "passenger_name": "Jean Dupont",
    "origin": "Paris",
    "destination": "Lyon",
    "departure_date": "2025-11-15",
    "payment_method": "card"
}'

echo -n "   - Achat de billet: "
PURCHASE_RESPONSE=$(curl -s -X POST "$MCP_URL/purchase" \
    -H "Content-Type: application/json" \
    -d "$PURCHASE_DATA")

if echo "$PURCHASE_RESPONSE" | grep -q "success"; then
    echo -e "${GREEN}✓ OK${NC}"
    TICKET_ID=$(echo "$PURCHASE_RESPONSE" | grep -o '"id":"[^"]*"' | head -1 | cut -d'"' -f4)
    echo "     ID du billet: $TICKET_ID"
else
    echo -e "${RED}✗ ERREUR${NC}"
    echo "     Réponse: $PURCHASE_RESPONSE"
fi

echo ""
echo "4. Test de vérification de disponibilité..."
echo ""

AVAILABILITY_DATA='{
    "origin": "Paris",
    "destination": "Marseille",
    "departure_date": "2025-11-15"
}'

echo -n "   - Vérification disponibilité: "
AVAILABILITY_RESPONSE=$(curl -s -X POST "$MCP_URL/availability" \
    -H "Content-Type: application/json" \
    -d "$AVAILABILITY_DATA")

if echo "$AVAILABILITY_RESPONSE" | grep -q "available"; then
    echo -e "${GREEN}✓ OK${NC}"
    echo "     Réponse: $AVAILABILITY_RESPONSE"
else
    echo -e "${RED}✗ ERREUR${NC}"
fi

echo ""
echo "5. Test de l'agent Koog A2A..."
echo ""

# Test capabilities
echo -n "   - Récupération des capacités: "
CAPABILITIES=$(curl -s "$KOOG_URL/capabilities")
if echo "$CAPABILITIES" | grep -q "actions"; then
    echo -e "${GREEN}✓ OK${NC}"
    echo "     Actions disponibles:"
    echo "$CAPABILITIES" | grep -o '"purchase_ticket"\|"exchange_ticket"\|"check_availability"\|"list_tickets"' | sed 's/^/       - /'
else
    echo -e "${RED}✗ ERREUR${NC}"
fi

echo ""
echo -n "   - Test achat via A2A: "
A2A_PURCHASE_DATA='{
    "action": "purchase_ticket",
    "parameters": {
        "passenger_name": "Marie Martin",
        "origin": "Lyon",
        "destination": "Marseille",
        "departure_date": "2025-11-20",
        "payment_method": "card"
    }
}'

A2A_RESPONSE=$(curl -s -X POST "$KOOG_URL/a2a" \
    -H "Content-Type: application/json" \
    -d "$A2A_PURCHASE_DATA")

if echo "$A2A_RESPONSE" | grep -q "success"; then
    echo -e "${GREEN}✓ OK${NC}"
    echo "     Réponse: ${A2A_RESPONSE:0:100}..."
else
    echo -e "${RED}✗ ERREUR${NC}"
    echo "     Réponse: $A2A_RESPONSE"
fi

echo ""
echo "6. Test de vérification via A2A..."
echo ""

A2A_AVAILABILITY_DATA='{
    "action": "check_availability",
    "parameters": {
        "origin": "Paris",
        "destination": "Bordeaux",
        "departure_date": "2025-11-25"
    }
}'

echo -n "   - Vérification via A2A: "
A2A_CHECK_RESPONSE=$(curl -s -X POST "$KOOG_URL/a2a" \
    -H "Content-Type: application/json" \
    -d "$A2A_AVAILABILITY_DATA")

if echo "$A2A_CHECK_RESPONSE" | grep -q "success"; then
    echo -e "${GREEN}✓ OK${NC}"
else
    echo -e "${RED}✗ ERREUR${NC}"
fi

echo ""
echo "========================================="
echo -e "${GREEN}Tous les tests sont terminés!${NC}"
echo "========================================="
echo ""
echo "Interfaces disponibles:"
echo "  - Service MCP: $MCP_URL"
echo "  - Agent Koog A2A: $KOOG_URL"
echo "  - Kafka UI: $KAFKA_UI_URL"
echo ""
echo "Pour surveiller Kafka:"
echo "  - Ouvrir Kafka UI: $KAFKA_UI_URL"
echo "  - Vérifier le topic 'ticket-events'"
echo ""
