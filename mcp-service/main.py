from fastapi import FastAPI, HTTPException
from pydantic import BaseModel
from typing import Optional, List
from datetime import datetime
import uuid
import json

app = FastAPI(title="MCP Ticket Service", version="1.0.0")

# Modèles de données
class Ticket(BaseModel):
    id: str
    passenger_name: str
    origin: str
    destination: str
    departure_date: str
    price: float
    status: str  # available, sold, exchanged

class PurchaseRequest(BaseModel):
    passenger_name: str
    origin: str
    destination: str
    departure_date: str
    payment_method: str

class ExchangeRequest(BaseModel):
    ticket_id: str
    new_destination: str
    new_departure_date: str

class AvailabilityRequest(BaseModel):
    origin: str
    destination: str
    departure_date: str

class ScheduleRequest(BaseModel):
    origin: str
    destination: str
    date: str

class NextDepartureRequest(BaseModel):
    origin: str
    destination: str

# Base de données simulée en mémoire
tickets_db = {}
available_routes = [
    {"origin": "Paris", "destination": "Lyon", "price": 50.0},
    {"origin": "Paris", "destination": "Marseille", "price": 80.0},
    {"origin": "Lyon", "destination": "Marseille", "price": 45.0},
    {"origin": "Paris", "destination": "Bordeaux", "price": 70.0},
    {"origin": "Lyon", "destination": "Paris", "price": 50.0},
]

# Horaires de train simulés
train_schedules = {
    "Paris-Lyon": [
        {"train_id": "TGV6601", "departure": "07:00", "arrival": "09:00", "duration": "02:00", "price": 50.0},
        {"train_id": "TGV6605", "departure": "09:30", "arrival": "11:30", "duration": "02:00", "price": 50.0},
        {"train_id": "TGV6611", "departure": "12:00", "arrival": "14:00", "duration": "02:00", "price": 50.0},
        {"train_id": "TGV6617", "departure": "15:30", "arrival": "17:30", "duration": "02:00", "price": 50.0},
        {"train_id": "TGV6621", "departure": "18:00", "arrival": "20:00", "duration": "02:00", "price": 50.0},
    ],
    "Paris-Marseille": [
        {"train_id": "TGV6151", "departure": "06:45", "arrival": "10:00", "duration": "03:15", "price": 80.0},
        {"train_id": "TGV6155", "departure": "11:00", "arrival": "14:15", "duration": "03:15", "price": 80.0},
        {"train_id": "TGV6163", "departure": "16:30", "arrival": "19:45", "duration": "03:15", "price": 80.0},
    ],
    "Lyon-Marseille": [
        {"train_id": "TER4801", "departure": "08:15", "arrival": "09:45", "duration": "01:30", "price": 45.0},
        {"train_id": "TER4807", "departure": "13:20", "arrival": "14:50", "duration": "01:30", "price": 45.0},
        {"train_id": "TER4813", "departure": "17:45", "arrival": "19:15", "duration": "01:30", "price": 45.0},
    ],
    "Paris-Bordeaux": [
        {"train_id": "TGV8501", "departure": "07:30", "arrival": "09:30", "duration": "02:00", "price": 70.0},
        {"train_id": "TGV8507", "departure": "12:15", "arrival": "14:15", "duration": "02:00", "price": 70.0},
        {"train_id": "TGV8511", "departure": "17:00", "arrival": "19:00", "duration": "02:00", "price": 70.0},
    ],
    "Lyon-Paris": [
        {"train_id": "TGV6602", "departure": "06:30", "arrival": "08:30", "duration": "02:00", "price": 50.0},
        {"train_id": "TGV6608", "departure": "10:00", "arrival": "12:00", "duration": "02:00", "price": 50.0},
        {"train_id": "TGV6614", "departure": "14:30", "arrival": "16:30", "duration": "02:00", "price": 50.0},
        {"train_id": "TGV6620", "departure": "19:00", "arrival": "21:00", "duration": "02:00", "price": 50.0},
    ],
}

# Initialisation de quelques billets disponibles
def init_tickets():
    for i in range(5):
        ticket_id = str(uuid.uuid4())
        route = available_routes[i % len(available_routes)]
        tickets_db[ticket_id] = {
            "id": ticket_id,
            "passenger_name": "",
            "origin": route["origin"],
            "destination": route["destination"],
            "departure_date": "2025-11-15",
            "price": route["price"],
            "status": "available"
        }

init_tickets()

@app.get("/")
def root():
    return {
        "service": "MCP Ticket Service",
        "version": "1.0.0",
        "endpoints": [
            "/tickets",
            "/tickets/{ticket_id}",
            "/purchase",
            "/exchange",
            "/availability"
        ]
    }

@app.get("/tickets")
def list_tickets(status: Optional[str] = None):
    """Liste tous les billets, filtrables par statut"""
    if status:
        filtered = {k: v for k, v in tickets_db.items() if v["status"] == status}
        return {"tickets": list(filtered.values()), "count": len(filtered)}
    return {"tickets": list(tickets_db.values()), "count": len(tickets_db)}

@app.get("/tickets/{ticket_id}")
def get_ticket(ticket_id: str):
    """Récupère un billet spécifique"""
    if ticket_id not in tickets_db:
        raise HTTPException(status_code=404, detail="Ticket non trouvé")
    return tickets_db[ticket_id]

@app.post("/purchase")
def purchase_ticket(request: PurchaseRequest):
    """Achète un billet"""
    # Cherche un billet disponible pour la route demandée
    available_ticket = None
    for ticket_id, ticket in tickets_db.items():
        if (ticket["status"] == "available" and 
            ticket["origin"] == request.origin and 
            ticket["destination"] == request.destination):
            available_ticket = ticket_id
            break
    
    if not available_ticket:
        # Créer un nouveau billet
        route = next((r for r in available_routes 
                     if r["origin"] == request.origin and 
                        r["destination"] == request.destination), None)
        
        if not route:
            raise HTTPException(
                status_code=404, 
                detail=f"Aucune route disponible de {request.origin} à {request.destination}"
            )
        
        ticket_id = str(uuid.uuid4())
        tickets_db[ticket_id] = {
            "id": ticket_id,
            "passenger_name": request.passenger_name,
            "origin": request.origin,
            "destination": request.destination,
            "departure_date": request.departure_date,
            "price": route["price"],
            "status": "sold"
        }
    else:
        # Mise à jour du billet existant
        tickets_db[available_ticket]["passenger_name"] = request.passenger_name
        tickets_db[available_ticket]["departure_date"] = request.departure_date
        tickets_db[available_ticket]["status"] = "sold"
        ticket_id = available_ticket
    
    return {
        "success": True,
        "ticket": tickets_db[ticket_id],
        "message": "Billet acheté avec succès"
    }

@app.post("/exchange")
def exchange_ticket(request: ExchangeRequest):
    """Échange un billet existant"""
    if request.ticket_id not in tickets_db:
        raise HTTPException(status_code=404, detail="Ticket non trouvé")
    
    ticket = tickets_db[request.ticket_id]
    
    if ticket["status"] != "sold":
        raise HTTPException(
            status_code=400, 
            detail="Seuls les billets vendus peuvent être échangés"
        )
    
    # Vérifier que la nouvelle route existe
    route = next((r for r in available_routes 
                 if r["origin"] == ticket["origin"] and 
                    r["destination"] == request.new_destination), None)
    
    if not route:
        raise HTTPException(
            status_code=404,
            detail=f"Aucune route disponible vers {request.new_destination}"
        )
    
    # Calculer les frais d'échange
    old_price = ticket["price"]
    new_price = route["price"]
    exchange_fee = 10.0
    price_difference = new_price - old_price + exchange_fee
    
    # Mettre à jour le billet
    tickets_db[request.ticket_id]["destination"] = request.new_destination
    tickets_db[request.ticket_id]["departure_date"] = request.new_departure_date
    tickets_db[request.ticket_id]["price"] = new_price
    tickets_db[request.ticket_id]["status"] = "exchanged"
    
    return {
        "success": True,
        "ticket": tickets_db[request.ticket_id],
        "price_difference": price_difference,
        "message": "Billet échangé avec succès"
    }

@app.post("/availability")
def check_availability(request: AvailabilityRequest):
    """Vérifie la disponibilité pour une route"""
    # Cherche les billets disponibles
    available = [
        ticket for ticket in tickets_db.values()
        if ticket["status"] == "available" and
           ticket["origin"] == request.origin and
           ticket["destination"] == request.destination
    ]
    
    # Cherche si la route existe
    route = next((r for r in available_routes 
                 if r["origin"] == request.origin and 
                    r["destination"] == request.destination), None)
    
    if not route and not available:
        return {
            "available": False,
            "route_exists": False,
            "tickets_count": 0
        }
    
    return {
        "available": True,
        "route_exists": bool(route),
        "tickets_count": len(available),
        "price": route["price"] if route else None,
        "tickets": available
    }

@app.get("/routes")
def list_routes():
    """Liste toutes les routes disponibles"""
    return {"routes": available_routes}

@app.post("/schedules")
def get_schedules(request: ScheduleRequest):
    """Récupère les horaires de train pour une route et une date"""
    route_key = f"{request.origin}-{request.destination}"
    
    if route_key not in train_schedules:
        raise HTTPException(
            status_code=404,
            detail=f"Aucun horaire disponible pour la route {request.origin} -> {request.destination}"
        )
    
    schedules = train_schedules[route_key]
    
    return {
        "origin": request.origin,
        "destination": request.destination,
        "date": request.date,
        "trains": schedules,
        "count": len(schedules)
    }

@app.post("/next-departure")
def get_next_departure(request: NextDepartureRequest):
    """Récupère le prochain départ pour une route"""
    from datetime import datetime
    
    route_key = f"{request.origin}-{request.destination}"
    
    if route_key not in train_schedules:
        raise HTTPException(
            status_code=404,
            detail=f"Aucun horaire disponible pour la route {request.origin} -> {request.destination}"
        )
    
    schedules = train_schedules[route_key]
    current_time = datetime.now().strftime("%H:%M")
    
    # Trouver le prochain train
    next_train = None
    for train in schedules:
        if train["departure"] > current_time:
            next_train = train
            break
    
    if not next_train:
        # Pas de train aujourd'hui, prendre le premier de demain
        next_train = schedules[0]
        is_tomorrow = True
    else:
        is_tomorrow = False
    
    return {
        "origin": request.origin,
        "destination": request.destination,
        "next_train": next_train,
        "is_tomorrow": is_tomorrow,
        "current_time": current_time
    }

@app.get("/health")
def health():
    """Health check endpoint"""
    return {"status": "healthy", "service": "MCP Ticket Service"}

if __name__ == "__main__":
    import uvicorn
    uvicorn.run(app, host="0.0.0.0", port=8000)
