#!/bin/bash

# Script de test pour le Schedule Agent (agent horaires de train)
# Port: 8090

set -e

AGENT_URL="http://localhost:8090"
GREEN='\033[0;32m'
RED='\033[0;31m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

echo "========================================"
echo "🧪 Tests du Schedule Agent (Port 8090)"
echo "========================================"
echo ""

# Test 1: Vérifier que l'agent répond
echo "📡 Test 1: Vérification de l'agent..."
if curl -s -f $AGENT_URL > /dev/null 2>&1; then
    echo -e "${GREEN}✅ Agent accessible${NC}"
else
    echo -e "${RED}❌ Agent non accessible sur $AGENT_URL${NC}"
    exit 1
fi
echo ""

# Test 2: Récupérer les capabilities
echo "🔍 Test 2: Récupération des capabilities..."
CAPABILITIES=$(curl -s $AGENT_URL/capabilities)
echo "$CAPABILITIES" | python3 -m json.tool 2>/dev/null || echo "$CAPABILITIES"
echo ""

# Test 3: Obtenir les horaires Paris -> Lyon
echo "🚄 Test 3: Horaires Paris -> Lyon pour le 15/11/2025..."
SCHEDULES=$(curl -s -X POST $AGENT_URL/a2a \
  -H "Content-Type: application/json" \
  -d '{
    "action": "get_schedules",
    "parameters": {
      "origin": "Paris",
      "destination": "Lyon",
      "date": "2025-11-15"
    }
  }')

echo "$SCHEDULES" | python3 -m json.tool 2>/dev/null || echo "$SCHEDULES"

if echo "$SCHEDULES" | grep -q '"success": true'; then
    TRAIN_COUNT=$(echo "$SCHEDULES" | grep -o '"count":[^,}]*' | grep -o '[0-9]*' | head -1)
    echo -e "${GREEN}✅ Horaires récupérés: $TRAIN_COUNT trains trouvés${NC}"
else
    echo -e "${RED}❌ Échec de récupération des horaires${NC}"
fi
echo ""

# Test 4: Prochain départ Paris -> Marseille
echo "⏰ Test 4: Prochain départ Paris -> Marseille..."
NEXT_DEPARTURE=$(curl -s -X POST $AGENT_URL/a2a \
  -H "Content-Type: application/json" \
  -d '{
    "action": "get_next_departure",
    "parameters": {
      "origin": "Paris",
      "destination": "Marseille"
    }
  }')

echo "$NEXT_DEPARTURE" | python3 -m json.tool 2>/dev/null || echo "$NEXT_DEPARTURE"

if echo "$NEXT_DEPARTURE" | grep -q '"success": true'; then
    echo -e "${GREEN}✅ Prochain départ récupéré${NC}"
else
    echo -e "${RED}❌ Échec de récupération du prochain départ${NC}"
fi
echo ""

# Test 5: Horaires Lyon -> Marseille
echo "🚄 Test 5: Horaires Lyon -> Marseille pour le 20/11/2025..."
SCHEDULES2=$(curl -s -X POST $AGENT_URL/a2a \
  -H "Content-Type: application/json" \
  -d '{
    "action": "get_schedules",
    "parameters": {
      "origin": "Lyon",
      "destination": "Marseille",
      "date": "2025-11-20"
    }
  }')

echo "$SCHEDULES2" | python3 -m json.tool 2>/dev/null || echo "$SCHEDULES2"

if echo "$SCHEDULES2" | grep -q '"success": true'; then
    echo -e "${GREEN}✅ Horaires récupérés${NC}"
else
    echo -e "${RED}❌ Échec${NC}"
fi
echo ""

# Test 6: Prochain départ Paris -> Bordeaux
echo "⏰ Test 6: Prochain départ Paris -> Bordeaux..."
BORDEAUX=$(curl -s -X POST $AGENT_URL/a2a \
  -H "Content-Type: application/json" \
  -d '{
    "action": "get_next_departure",
    "parameters": {
      "origin": "Paris",
      "destination": "Bordeaux"
    }
  }')

echo "$BORDEAUX" | python3 -m json.tool 2>/dev/null || echo "$BORDEAUX"

if echo "$BORDEAUX" | grep -q '"success": true'; then
    echo -e "${GREEN}✅ Prochain départ récupéré${NC}"
else
    echo -e "${RED}❌ Échec${NC}"
fi
echo ""

# Test 7: Action invalide (pour tester la gestion d'erreur)
echo "⚠️  Test 7: Test d'action invalide..."
INVALID=$(curl -s -X POST $AGENT_URL/a2a \
  -H "Content-Type: application/json" \
  -d '{
    "action": "invalid_action",
    "parameters": {}
  }')

if echo "$INVALID" | grep -q '"success": false'; then
    echo -e "${GREEN}✅ Gestion d'erreur correcte${NC}"
    echo "$INVALID" | python3 -m json.tool 2>/dev/null | grep -A 2 error || echo "$INVALID"
else
    echo -e "${RED}❌ Erreur non gérée correctement${NC}"
fi
echo ""

# Test 8: Route inexistante
echo "🔍 Test 8: Test de route inexistante (Paris -> Nice)..."
INVALID_ROUTE=$(curl -s -X POST $AGENT_URL/a2a \
  -H "Content-Type: application/json" \
  -d '{
    "action": "get_schedules",
    "parameters": {
      "origin": "Paris",
      "destination": "Nice",
      "date": "2025-11-15"
    }
  }')

echo "$INVALID_ROUTE" | python3 -m json.tool 2>/dev/null | head -20 || echo "$INVALID_ROUTE"

if echo "$INVALID_ROUTE" | grep -q "404\|disponible"; then
    echo -e "${GREEN}✅ Route invalide détectée correctement${NC}"
else
    echo -e "${YELLOW}⚠️  Comportement inattendu pour route invalide${NC}"
fi
echo ""

# Résumé
echo "========================================"
echo "📊 RÉSUMÉ DES TESTS"
echo "========================================"
echo ""
echo "Agent Schedule: http://localhost:8090"
echo "Actions disponibles:"
echo "  - get_schedules : Récupérer les horaires pour une route"
echo "  - get_next_departure : Récupérer le prochain départ"
echo ""
echo "Routes disponibles:"
echo "  - Paris -> Lyon"
echo "  - Paris -> Marseille"
echo "  - Paris -> Bordeaux"
echo "  - Lyon -> Marseille"
echo "  - Lyon -> Paris"
echo ""
echo -e "${GREEN}✅ Tests terminés !${NC}"
