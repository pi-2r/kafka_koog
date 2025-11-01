# Service MCP - Ticket Management API

Service REST simulant la gestion des billets de voyage.

## Installation

```bash
cd mcp-service

# Créer un environnement virtuel
python3 -m venv venv
source venv/bin/activate

# Installer les dépendances
pip install -r requirements.txt
```

## Exécution

### En développement
```bash
# Avec rechargement automatique
uvicorn main:app --reload --port 8000

# Ou directement
python main.py
```

### En production
```bash
# Avec plusieurs workers
uvicorn main:app --host 0.0.0.0 --port 8000 --workers 4
```

### Avec Docker
```bash
# Build
docker build -t mcp-service .

# Run
docker run -p 8000:8000 mcp-service
```

## API Endpoints

### GET /
Informations sur le service.

### GET /routes
Liste les routes disponibles.

**Response:**
```json
{
  "routes": [
    {"origin": "Paris", "destination": "Lyon", "price": 50.0},
    {"origin": "Paris", "destination": "Marseille", "price": 80.0}
  ]
}
```

### GET /tickets
Liste tous les billets.

**Query Parameters:**
- `status` (optional): Filtrer par statut (available, sold, exchanged)

**Response:**
```json
{
  "tickets": [...],
  "count": 5
}
```

### GET /tickets/{ticket_id}
Récupère un billet spécifique.

**Response:**
```json
{
  "id": "abc-123",
  "passenger_name": "Jean Dupont",
  "origin": "Paris",
  "destination": "Lyon",
  "departure_date": "2025-11-20",
  "price": 50.0,
  "status": "sold"
}
```

### POST /purchase
Achète un billet.

**Request:**
```json
{
  "passenger_name": "Jean Dupont",
  "origin": "Paris",
  "destination": "Lyon",
  "departure_date": "2025-11-20",
  "payment_method": "card"
}
```

**Response:**
```json
{
  "success": true,
  "ticket": {...},
  "message": "Billet acheté avec succès"
}
```

### POST /exchange
Échange un billet.

**Request:**
```json
{
  "ticket_id": "abc-123",
  "new_destination": "Marseille",
  "new_departure_date": "2025-11-25"
}
```

**Response:**
```json
{
  "success": true,
  "ticket": {...},
  "price_difference": 15.0,
  "message": "Billet échangé avec succès"
}
```

### POST /availability
Vérifie la disponibilité d'une route.

**Request:**
```json
{
  "origin": "Paris",
  "destination": "Lyon",
  "departure_date": "2025-11-20"
}
```

**Response:**
```json
{
  "available": true,
  "route_exists": true,
  "tickets_count": 3,
  "price": 50.0,
  "tickets": [...]
}
```

## Documentation Interactive

FastAPI génère automatiquement une documentation interactive:

- Swagger UI: http://localhost:8000/docs
- ReDoc: http://localhost:8000/redoc

## Modèles de Données

### Ticket
```python
{
  "id": str,
  "passenger_name": str,
  "origin": str,
  "destination": str,
  "departure_date": str,
  "price": float,
  "status": str  # available, sold, exchanged
}
```

### Route
```python
{
  "origin": str,
  "destination": str,
  "price": float
}
```

## Configuration

### Variables d'Environnement

```bash
export MCP_PORT=8000
export MCP_HOST=0.0.0.0
export LOG_LEVEL=info
```

### Routes Disponibles

Le service est pré-configuré avec ces routes:
- Paris → Lyon: 50€
- Paris → Marseille: 80€
- Lyon → Marseille: 45€
- Paris → Bordeaux: 70€
- Lyon → Paris: 50€

## Tests

### Tests Manuels

```bash
# Lister les routes
curl http://localhost:8000/routes

# Vérifier disponibilité
curl -X POST http://localhost:8000/availability \
  -H "Content-Type: application/json" \
  -d '{
    "origin": "Paris",
    "destination": "Lyon",
    "departure_date": "2025-11-20"
  }'

# Acheter un billet
curl -X POST http://localhost:8000/purchase \
  -H "Content-Type: application/json" \
  -d '{
    "passenger_name": "Test User",
    "origin": "Paris",
    "destination": "Lyon",
    "departure_date": "2025-11-20",
    "payment_method": "card"
  }'
```

### Tests Automatisés

```bash
# Avec pytest (à implémenter)
pytest tests/
```

## Développement

### Structure du Code

```python
main.py
├── Modèles Pydantic
│   ├── Ticket
│   ├── PurchaseRequest
│   ├── ExchangeRequest
│   └── AvailabilityRequest
│
├── Base de données (en mémoire)
│   ├── tickets_db: Dict[str, Ticket]
│   └── available_routes: List[Route]
│
└── Endpoints FastAPI
    ├── GET /
    ├── GET /routes
    ├── GET /tickets
    ├── GET /tickets/{ticket_id}
    ├── POST /purchase
    ├── POST /exchange
    └── POST /availability
```

### Ajouter un Endpoint

```python
@app.post("/mon-endpoint")
def mon_endpoint(request: MonRequest):
    # Logique métier
    return {"success": True, "data": ...}
```

## Évolutions

### À Court Terme

- [ ] Persistance en base de données (PostgreSQL/MongoDB)
- [ ] Authentification API key
- [ ] Rate limiting
- [ ] Validation avancée des dates

### À Moyen Terme

- [ ] Cache Redis
- [ ] Webhooks pour notifications
- [ ] Gestion des paiements
- [ ] Annulation de billets

### À Long Terme

- [ ] Multi-currency support
- [ ] Système de réservation
- [ ] Intégration avec vrais systèmes de transport
- [ ] Machine learning pour tarification dynamique

## Performance

### Optimisations

- Async/await pour les opérations I/O
- Uvicorn avec workers multiples
- Base de données en mémoire (pour la démo)

### Benchmarks

```bash
# Test de charge avec Apache Bench
ab -n 1000 -c 10 http://localhost:8000/tickets
```

## Logs

Le service utilise le logging standard Python.

Niveaux:
- INFO: Opérations normales
- WARNING: Erreurs récupérables
- ERROR: Erreurs critiques

## Docker

### Build
```bash
docker build -t mcp-service .
```

### Run
```bash
docker run -p 8000:8000 mcp-service
```

### Avec Docker Compose
```bash
docker-compose up mcp-service
```

## Monitoring

### Health Check

```bash
curl http://localhost:8000/
```

### Métriques (à implémenter)

- Nombre de requêtes par endpoint
- Latence moyenne
- Taux d'erreur
- Billets vendus/échangés

## Sécurité

### Recommandations

- [ ] Utiliser HTTPS en production
- [ ] Implémenter rate limiting
- [ ] Valider strictement les entrées
- [ ] Logger les accès
- [ ] Chiffrer les données sensibles

## Déploiement

### Prérequis

- Python 3.11+
- 512MB RAM minimum
- 1 CPU core minimum

### Production

```bash
# Avec Gunicorn
gunicorn main:app -w 4 -k uvicorn.workers.UvicornWorker --bind 0.0.0.0:8000
```

## Ressources

- [FastAPI Documentation](https://fastapi.tiangolo.com/)
- [Pydantic](https://docs.pydantic.dev/)
- [Uvicorn](https://www.uvicorn.org/)
