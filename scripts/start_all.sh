#!/bin/bash

# Script complet pour démarrer tout le système Koog A2A + Kafka + Flink
# Usage: ./scripts/start_all.sh

set -e  # Arrêter en cas d'erreur

PROJECT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
KOOG_AGENT_DIR="$PROJECT_ROOT/koog-agent"

echo "================================================="
echo "🚀 Démarrage du système complet"
echo "================================================="
echo ""

# Étape 1: Démarrer l'infrastructure
echo "📦 Étape 1/4 : Démarrage de l'infrastructure (Kafka, Zookeeper, Flink, MCP)..."
cd "$PROJECT_ROOT"
./scripts/start_system.sh

if [ $? -ne 0 ]; then
    echo "❌ Erreur lors du démarrage de l'infrastructure"
    exit 1
fi

echo ""
echo "✅ Infrastructure démarrée avec succès"
echo ""

# Étape 2: Attendre que les services soient prêts
echo "⏳ Étape 2/4 : Attente de la disponibilité des services (30 secondes)..."
sleep 10

# Vérifier Kafka
echo "   Vérification de Kafka..."
for i in {1..10}; do
    if docker exec kafka kafka-broker-api-versions --bootstrap-server localhost:9092 &>/dev/null; then
        echo "   ✅ Kafka prêt"
        break
    fi
    if [ $i -eq 10 ]; then
        echo "   ⚠️  Kafka ne répond pas encore, on continue quand même..."
    fi
    sleep 2
done

# Vérifier MCP Service
echo "   Vérification du service MCP..."
for i in {1..10}; do
    if curl -s http://localhost:8000/health &>/dev/null; then
        echo "   ✅ Service MCP prêt"
        break
    fi
    if [ $i -eq 10 ]; then
        echo "   ⚠️  Service MCP ne répond pas encore, on continue quand même..."
    fi
    sleep 2
done

echo ""
echo "✅ Services infrastructure prêts"
echo ""

# Étape 3: Compiler l'agent Koog si nécessaire
echo "🔨 Étape 3/4 : Compilation de l'agent Koog..."
cd "$KOOG_AGENT_DIR"

if [ ! -f "gradlew" ]; then
    echo "❌ Erreur: Le fichier gradlew n'existe pas dans $KOOG_AGENT_DIR"
    echo "   Veuillez vérifier l'installation du projet Gradle"
    exit 1
fi

if [ ! -x "gradlew" ]; then
    echo "   Ajout des permissions d'exécution à gradlew..."
    chmod +x gradlew
fi

echo "   Compilation en cours (cela peut prendre quelques secondes)..."
./gradlew build -x test -q

if [ $? -ne 0 ]; then
    echo "❌ Erreur lors de la compilation de l'agent Koog"
    exit 1
fi

echo "   ✅ Compilation réussie"
echo ""

# Étape 4: Démarrer l'agent Koog
echo "🤖 Étape 4/4 : Démarrage de l'agent Koog A2A..."
echo ""
echo "================================================="
echo "   L'agent va démarrer sur http://localhost:8080"
echo "   Appuyez sur Ctrl+C pour arrêter l'agent"
echo "================================================="
echo ""

# Démarrer l'agent en mode verbose pour voir les logs
./gradlew run --console=plain

# Note: Cette ligne ne sera jamais atteinte sauf si l'agent s'arrête
echo ""
echo "⚠️  L'agent Koog s'est arrêté"
