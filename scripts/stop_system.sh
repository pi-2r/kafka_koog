#!/bin/bash

# Script d'arrêt du système

echo "Arrêt du système Koog A2A..."
echo ""

cd "$(dirname "$0")/.."

docker compose down

echo ""
echo "Système arrêté."
echo ""
