#!/bin/bash

# 🚀 AIDE-MÉMOIRE - Commandes Système Koog A2A + Kafka
# ====================================================

cat << 'EOF'

╔════════════════════════════════════════════════════════════════╗
║                  🚀 DÉMARRAGE RAPIDE                           ║
╚════════════════════════════════════════════════════════════════╝

📦 TOUT EN UNE COMMANDE (Recommandé)
   ./scripts/start_all.sh
   → Démarre infrastructure + agent en une seule fois

🔧 DÉMARRAGE MANUEL
   1. ./scripts/start_system.sh      # Infrastructure
   2. ./scripts/start_agent.sh        # Agent Koog

🧪 TESTER LE SYSTÈME
   ./scripts/test_system.sh           # Tests automatisés


╔════════════════════════════════════════════════════════════════╗
║                  🛠️  GESTION DE L'INFRASTRUCTURE               ║
╚════════════════════════════════════════════════════════════════╝

▶️  DÉMARRER
   docker compose up -d               # Tous les services
   docker compose up -d kafka         # Kafka seulement

⏸️  ARRÊTER
   ./scripts/stop_system.sh           # Arrêt propre
   docker compose down                # Arrêt + suppression

🔄 REDÉMARRER
   docker compose restart kafka       # Redémarrer Kafka
   docker compose restart mcp-service # Redémarrer MCP

📊 STATUT
   docker compose ps                  # État des services
   docker compose logs -f             # Logs en temps réel
   docker compose logs kafka          # Logs Kafka seulement


╔════════════════════════════════════════════════════════════════╗
║                  🤖 GESTION DE L'AGENT KOOG                    ║
╚════════════════════════════════════════════════════════════════╝

▶️  DÉMARRER L'AGENT
   ./scripts/start_agent.sh           # Script automatique
   cd koog-agent && ./gradlew run     # Manuel

🔨 COMPILER
   cd koog-agent && ./gradlew build   # Avec tests
   cd koog-agent && ./gradlew build -x test  # Sans tests

🧹 NETTOYER
   cd koog-agent && ./gradlew clean   # Nettoyer build/


╔════════════════════════════════════════════════════════════════╗
║                  ✅ VÉRIFICATIONS & TESTS                      ║
╚════════════════════════════════════════════════════════════════╝

🏥 HEALTH CHECKS
   curl http://localhost:8080/capabilities    # Agent A2A
   curl http://localhost:8000/health          # MCP Service
   curl http://localhost:8081                 # Kafka UI
   curl http://localhost:8082                 # Flink Dashboard

🧪 TESTS MANUELS
   # Test achat de billet
   curl -X POST http://localhost:8080/a2a \
     -H "Content-Type: application/json" \
     -d '{
       "agent_id": "test-agent",
       "tool": "purchase_ticket",
       "parameters": {
         "from": "Paris",
         "to": "Lyon",
         "passenger_name": "Jean Dupont"
       }
     }'

   # Test disponibilité
   curl -X POST http://localhost:8080/a2a \
     -H "Content-Type: application/json" \
     -d '{
       "agent_id": "test-agent",
       "tool": "check_availability",
       "parameters": {
         "from": "Paris",
         "to": "Lyon"
       }
     }'


╔════════════════════════════════════════════════════════════════╗
║                  📊 KAFKA - COMMANDES UTILES                   ║
╚════════════════════════════════════════════════════════════════╝

📋 LISTER LES TOPICS
   docker exec kafka kafka-topics --list \
     --bootstrap-server localhost:9092

📖 LIRE LES MESSAGES (depuis le début)
   docker exec kafka kafka-console-consumer \
     --bootstrap-server localhost:9092 \
     --topic ticket-events \
     --from-beginning

✍️  ÉCRIRE UN MESSAGE
   docker exec -it kafka kafka-console-producer \
     --bootstrap-server localhost:9092 \
     --topic ticket-events

📊 INFOS SUR UN TOPIC
   docker exec kafka kafka-topics --describe \
     --bootstrap-server localhost:9092 \
     --topic ticket-events

🔍 GROUPES DE CONSOMMATEURS
   docker exec kafka kafka-consumer-groups --list \
     --bootstrap-server localhost:9092

📈 STATUT D'UN GROUPE
   docker exec kafka kafka-consumer-groups --describe \
     --bootstrap-server localhost:9092 \
     --group koog-agent-group


╔════════════════════════════════════════════════════════════════╗
║                  🌐 ACCÈS AUX INTERFACES WEB                   ║
╚════════════════════════════════════════════════════════════════╝

🎛️  KAFKA UI
   http://localhost:8081
   → Visualiser topics, messages, consommateurs

📊 FLINK DASHBOARD
   http://localhost:8082
   → Monitoring des jobs Flink

🔧 SERVICE MCP (Swagger)
   http://localhost:8000/docs
   → Documentation API interactive


╔════════════════════════════════════════════════════════════════╗
║                  🐛 DEBUGGING & LOGS                           ║
╚════════════════════════════════════════════════════════════════╝

📝 VOIR LES LOGS
   docker compose logs -f                     # Tous les services
   docker compose logs -f kafka               # Kafka seulement
   docker compose logs -f mcp-service         # MCP seulement
   docker compose logs --tail=100 kafka       # 100 dernières lignes

🔍 INSPECTER UN CONTAINER
   docker exec -it kafka bash                 # Shell dans Kafka
   docker inspect kafka                       # Détails du container

💾 ESPACE DISQUE
   docker system df                           # Usage disque Docker
   docker volume ls                           # Lister les volumes

🧹 NETTOYAGE COMPLET
   docker compose down -v                     # + supprimer volumes
   docker system prune -f                     # Nettoyer images inutilisées


╔════════════════════════════════════════════════════════════════╗
║                  🆘 DÉPANNAGE RAPIDE                           ║
╚════════════════════════════════════════════════════════════════╝

❌ "Kafka ne démarre pas"
   → docker compose logs kafka
   → Vérifier que port 9092 est libre: lsof -i :9092
   → Nettoyer: docker compose down -v && docker compose up -d

❌ "Agent Koog ne se connecte pas"
   → Vérifier Kafka: docker compose ps kafka
   → Tester connexion: nc -zv localhost 9092
   → Vérifier topics: docker exec kafka kafka-topics --list --bootstrap-server localhost:9092

❌ "gradlew: No such file or directory"
   → cd koog-agent
   → Vérifier: ls -la gradlew
   → Permissions: chmod +x gradlew

❌ "Service MCP ne répond pas"
   → docker compose logs mcp-service
   → Redémarrer: docker compose restart mcp-service
   → Vérifier: curl http://localhost:8000/health

❌ "Port déjà utilisé"
   → Trouver le process: lsof -i :8080  (ou 9092, 8000, etc.)
   → Tuer le process: kill -9 <PID>


╔════════════════════════════════════════════════════════════════╗
║                  📚 DOCUMENTATION                              ║
╚════════════════════════════════════════════════════════════════╝

📖 Documentation complète:
   - PROJECT_OVERVIEW.md           → Synthèse globale
   - ARCHITECTURE_COMPLIANCE.md    → Analyse conformité (85%)
   - ROADMAP_TO_100.md            → Plan d'amélioration
   - QUICKSTART.md                → Guide rapide 5 minutes
   - ARCHITECTURE.md              → Architecture détaillée
   - INTEGRATION_EXAMPLES.md      → Exemples d'intégration

🔗 Liens utiles:
   - A2A Protocol: https://github.com/google/a2a
   - MCP Protocol: https://modelcontextprotocol.io
   - Kafka Docs: https://kafka.apache.org/documentation/
   - Flink Docs: https://flink.apache.org

EOF
