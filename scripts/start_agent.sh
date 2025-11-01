#!/bin/bash

# Script pour démarrer uniquement l'agent Koog (si l'infrastructure tourne déjà)
# Usage: ./scripts/start_agent.sh

set -e

PROJECT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
KOOG_AGENT_DIR="$PROJECT_ROOT/koog-agent"

echo "================================================="
echo "🤖 Démarrage de l'agent Koog A2A"
echo "================================================="
echo ""

# Vérifier que l'infrastructure tourne
echo "🔍 Vérification des prérequis..."
echo ""

# Vérifier Kafka
if ! docker ps | grep -q kafka; then
    echo "❌ Erreur: Kafka n'est pas démarré"
    echo "   Lancez d'abord: ./scripts/start_system.sh"
    exit 1
fi
echo "   ✅ Kafka en cours d'exécution"

# Vérifier MCP Service
if ! curl -s http://localhost:8000/health &>/dev/null; then
    echo "   ⚠️  Service MCP ne répond pas (peut être normal si juste démarré)"
else
    echo "   ✅ Service MCP en cours d'exécution"
fi

echo ""

# Aller dans le répertoire de l'agent
cd "$KOOG_AGENT_DIR"

# Vérifier gradlew
if [ ! -f "gradlew" ]; then
    echo "❌ Erreur: Le fichier gradlew n'existe pas"
    exit 1
fi

if [ ! -x "gradlew" ]; then
    echo "   Ajout des permissions d'exécution à gradlew..."
    chmod +x gradlew
fi

# Compiler si nécessaire
echo "🔨 Compilation de l'agent..."
./gradlew build -x test -q

if [ $? -ne 0 ]; then
    echo "❌ Erreur lors de la compilation"
    exit 1
fi

echo "   ✅ Compilation réussie"
echo ""

# Démarrer l'agent
echo "================================================="
echo "🚀 Démarrage de l'agent sur http://localhost:8080"
echo "================================================="
echo ""
echo "Services disponibles:"
echo "   - Agent A2A: http://localhost:8080/a2a"
echo "   - Capabilities: http://localhost:8080/capabilities"
echo "   - Kafka UI: http://localhost:8081"
echo ""
echo "Appuyez sur Ctrl+C pour arrêter l'agent"
echo ""

./gradlew run --console=plain
