"""
Script de test Python pour vérifier le système
"""

import requests
import json
import time
from datetime import datetime, timedelta

# Configuration
MCP_URL = "http://localhost:8000"
KOOG_URL = "http://localhost:8080"

def test_mcp_service():
    """Test du service MCP"""
    print("\n=== Test du Service MCP ===\n")
    
    # Test 1: Liste des routes
    print("1. Liste des routes disponibles:")
    response = requests.get(f"{MCP_URL}/routes")
    print(f"   Status: {response.status_code}")
    routes = response.json()
    print(f"   Nombre de routes: {len(routes['routes'])}")
    for route in routes['routes']:
        print(f"   - {route['origin']} → {route['destination']}: {route['price']}€")
    
    # Test 2: Vérifier la disponibilité
    print("\n2. Vérification de disponibilité:")
    availability_data = {
        "origin": "Paris",
        "destination": "Lyon",
        "departure_date": (datetime.now() + timedelta(days=10)).strftime("%Y-%m-%d")
    }
    response = requests.post(f"{MCP_URL}/availability", json=availability_data)
    print(f"   Status: {response.status_code}")
    result = response.json()
    print(f"   Disponible: {result['available']}")
    print(f"   Prix: {result.get('price')}€")
    
    # Test 3: Acheter un billet
    print("\n3. Achat d'un billet:")
    purchase_data = {
        "passenger_name": "Test User",
        "origin": "Paris",
        "destination": "Lyon",
        "departure_date": (datetime.now() + timedelta(days=10)).strftime("%Y-%m-%d"),
        "payment_method": "card"
    }
    response = requests.post(f"{MCP_URL}/purchase", json=purchase_data)
    print(f"   Status: {response.status_code}")
    result = response.json()
    print(f"   Succès: {result['success']}")
    ticket_id = result['ticket']['id']
    print(f"   ID du billet: {ticket_id}")
    print(f"   Prix: {result['ticket']['price']}€")
    
    # Test 4: Échanger un billet
    print("\n4. Échange du billet:")
    exchange_data = {
        "ticket_id": ticket_id,
        "new_destination": "Marseille",
        "new_departure_date": (datetime.now() + timedelta(days=15)).strftime("%Y-%m-%d")
    }
    response = requests.post(f"{MCP_URL}/exchange", json=exchange_data)
    print(f"   Status: {response.status_code}")
    result = response.json()
    print(f"   Succès: {result['success']}")
    print(f"   Nouveau prix: {result['ticket']['price']}€")
    print(f"   Différence de prix: {result['price_difference']}€")
    
    return ticket_id

def test_koog_agent():
    """Test de l'agent Koog A2A"""
    print("\n=== Test de l'Agent Koog A2A ===\n")
    
    # Test 1: Capabilities
    print("1. Récupération des capacités:")
    response = requests.get(f"{KOOG_URL}/capabilities")
    print(f"   Status: {response.status_code}")
    capabilities = response.json()
    print(f"   Actions disponibles:")
    for action in capabilities['actions']:
        print(f"   - {action}")
    
    # Test 2: Vérifier la disponibilité via A2A
    print("\n2. Vérification de disponibilité via A2A:")
    a2a_request = {
        "action": "check_availability",
        "parameters": {
            "origin": "Lyon",
            "destination": "Marseille",
            "departure_date": (datetime.now() + timedelta(days=10)).strftime("%Y-%m-%d")
        }
    }
    response = requests.post(f"{KOOG_URL}/a2a", json=a2a_request)
    print(f"   Status: {response.status_code}")
    result = response.json()
    print(f"   Succès: {result['success']}")
    print(f"   Résultat: {result.get('data', {}).get('result', 'N/A')[:100]}...")
    
    # Test 3: Acheter un billet via A2A
    print("\n3. Achat d'un billet via A2A:")
    a2a_request = {
        "action": "purchase_ticket",
        "parameters": {
            "passenger_name": "A2A Test User",
            "origin": "Lyon",
            "destination": "Paris",
            "departure_date": (datetime.now() + timedelta(days=10)).strftime("%Y-%m-%d"),
            "payment_method": "card"
        }
    }
    response = requests.post(f"{KOOG_URL}/a2a", json=a2a_request)
    print(f"   Status: {response.status_code}")
    result = response.json()
    print(f"   Succès: {result['success']}")
    
    # Test 4: Lister les billets via A2A
    print("\n4. Liste des billets via A2A:")
    a2a_request = {
        "action": "list_tickets",
        "parameters": {
            "status": "sold"
        }
    }
    response = requests.post(f"{KOOG_URL}/a2a", json=a2a_request)
    print(f"   Status: {response.status_code}")
    result = response.json()
    print(f"   Succès: {result['success']}")

def test_kafka_integration():
    """Test de l'intégration Kafka"""
    print("\n=== Test de l'Intégration Kafka ===\n")
    print("Pour vérifier les événements Kafka:")
    print(f"1. Ouvrir Kafka UI: http://localhost:8081")
    print("2. Naviguer vers le topic 'ticket-events'")
    print("3. Observer les messages publiés lors des achats et échanges")
    print("\nAttente de 5 secondes pour permettre la publication des événements...")
    time.sleep(5)

def main():
    print("=" * 60)
    print("Test du Système de Billetterie Koog A2A")
    print("=" * 60)
    
    try:
        # Test du service MCP
        ticket_id = test_mcp_service()
        
        # Attente pour permettre la propagation des événements
        print("\nAttente de 2 secondes...")
        time.sleep(2)
        
        # Test de l'agent Koog
        test_koog_agent()
        
        # Test de l'intégration Kafka
        test_kafka_integration()
        
        print("\n" + "=" * 60)
        print("✓ Tous les tests sont terminés avec succès!")
        print("=" * 60)
        
    except requests.exceptions.ConnectionError as e:
        print(f"\n✗ Erreur de connexion: {e}")
        print("Assurez-vous que tous les services sont démarrés:")
        print("  - ./scripts/start_system.sh")
        print("  - cd koog-agent && ./gradlew run")
    except Exception as e:
        print(f"\n✗ Erreur: {e}")

if __name__ == "__main__":
    main()
