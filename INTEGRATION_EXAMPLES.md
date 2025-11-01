# Exemples d'Intégration Avancée

## 1. Intégration avec un Client Python

```python
import requests
import json

class KoogA2AClient:
    def __init__(self, base_url="http://localhost:8080"):
        self.base_url = base_url
        self.session = requests.Session()
    
    def call_action(self, action, parameters):
        """Appelle une action A2A"""
        response = self.session.post(
            f"{self.base_url}/a2a",
            json={
                "action": action,
                "parameters": parameters
            }
        )
        response.raise_for_status()
        return response.json()
    
    def purchase_ticket(self, passenger_name, origin, destination, 
                       departure_date, payment_method="card"):
        """Achète un billet"""
        return self.call_action("purchase_ticket", {
            "passenger_name": passenger_name,
            "origin": origin,
            "destination": destination,
            "departure_date": departure_date,
            "payment_method": payment_method
        })
    
    def exchange_ticket(self, ticket_id, new_destination, new_departure_date):
        """Échange un billet"""
        return self.call_action("exchange_ticket", {
            "ticket_id": ticket_id,
            "new_destination": new_destination,
            "new_departure_date": new_departure_date
        })
    
    def check_availability(self, origin, destination, departure_date):
        """Vérifie la disponibilité"""
        return self.call_action("check_availability", {
            "origin": origin,
            "destination": destination,
            "departure_date": departure_date
        })
    
    def list_tickets(self, status=None):
        """Liste les billets"""
        params = {}
        if status:
            params["status"] = status
        return self.call_action("list_tickets", params)

# Utilisation
client = KoogA2AClient()

# Acheter un billet
result = client.purchase_ticket(
    passenger_name="Alice Martin",
    origin="Paris",
    destination="Lyon",
    departure_date="2025-12-01"
)
print(f"Billet acheté: {result}")

# Vérifier la disponibilité
availability = client.check_availability(
    origin="Lyon",
    destination="Marseille",
    departure_date="2025-12-05"
)
print(f"Disponibilité: {availability}")
```

## 2. Intégration avec Node.js

```javascript
const axios = require('axios');

class KoogA2AClient {
    constructor(baseUrl = 'http://localhost:8080') {
        this.baseUrl = baseUrl;
        this.client = axios.create({
            baseURL: baseUrl,
            timeout: 30000,
            headers: {
                'Content-Type': 'application/json'
            }
        });
    }
    
    async callAction(action, parameters) {
        try {
            const response = await this.client.post('/a2a', {
                action,
                parameters
            });
            return response.data;
        } catch (error) {
            console.error(`Error calling action ${action}:`, error.message);
            throw error;
        }
    }
    
    async purchaseTicket(passengerName, origin, destination, 
                        departureDate, paymentMethod = 'card') {
        return this.callAction('purchase_ticket', {
            passenger_name: passengerName,
            origin,
            destination,
            departure_date: departureDate,
            payment_method: paymentMethod
        });
    }
    
    async exchangeTicket(ticketId, newDestination, newDepartureDate) {
        return this.callAction('exchange_ticket', {
            ticket_id: ticketId,
            new_destination: newDestination,
            new_departure_date: newDepartureDate
        });
    }
    
    async checkAvailability(origin, destination, departureDate) {
        return this.callAction('check_availability', {
            origin,
            destination,
            departure_date: departureDate
        });
    }
    
    async listTickets(status = null) {
        const params = status ? { status } : {};
        return this.callAction('list_tickets', params);
    }
}

// Utilisation
(async () => {
    const client = new KoogA2AClient();
    
    // Acheter un billet
    const purchase = await client.purchaseTicket(
        'Bob Smith',
        'Paris',
        'Bordeaux',
        '2025-12-10'
    );
    console.log('Billet acheté:', purchase);
    
    // Lister les billets
    const tickets = await client.listTickets('available');
    console.log('Billets disponibles:', tickets);
})();
```

## 3. Consumer Kafka Personnalisé (Python)

```python
from kafka import KafkaConsumer
import json

class TicketEventConsumer:
    def __init__(self, bootstrap_servers='localhost:9092'):
        self.consumer = KafkaConsumer(
            'ticket-events',
            bootstrap_servers=bootstrap_servers,
            auto_offset_reset='earliest',
            enable_auto_commit=True,
            group_id='custom-consumer-group',
            value_deserializer=lambda x: json.loads(x.decode('utf-8'))
        )
    
    def consume_events(self, callback):
        """Consomme les événements et appelle le callback"""
        print("Démarrage de la consommation d'événements...")
        
        try:
            for message in self.consumer:
                event = message.value
                print(f"Événement reçu: {event['eventType']}")
                callback(event)
        except KeyboardInterrupt:
            print("Arrêt de la consommation")
        finally:
            self.consumer.close()

def handle_event(event):
    """Handler pour les événements"""
    event_type = event['eventType']
    data = event['data']
    
    if event_type == 'purchase_request':
        print(f"Demande d'achat: {data['passenger_name']} "
              f"de {data['origin']} à {data['destination']}")
    
    elif event_type == 'purchase_completed':
        print(f"Achat complété")
    
    elif event_type == 'exchange_request':
        print(f"Demande d'échange: billet {data['ticket_id']}")
    
    elif event_type == 'exchange_completed':
        print(f"Échange complété")

# Utilisation
consumer = TicketEventConsumer()
consumer.consume_events(handle_event)
```

## 4. Producer Kafka Personnalisé (Python)

```python
from kafka import KafkaProducer
import json
import time

class TicketEventProducer:
    def __init__(self, bootstrap_servers='localhost:9092'):
        self.producer = KafkaProducer(
            bootstrap_servers=bootstrap_servers,
            value_serializer=lambda v: json.dumps(v).encode('utf-8')
        )
    
    def send_event(self, topic, event_type, data):
        """Envoie un événement"""
        event = {
            'eventType': event_type,
            'timestamp': int(time.time() * 1000),
            'data': data
        }
        
        future = self.producer.send(topic, key=event_type.encode('utf-8'), value=event)
        
        try:
            record_metadata = future.get(timeout=10)
            print(f"Événement envoyé: {event_type} -> "
                  f"topic={record_metadata.topic}, "
                  f"partition={record_metadata.partition}, "
                  f"offset={record_metadata.offset}")
        except Exception as e:
            print(f"Erreur lors de l'envoi: {e}")
    
    def close(self):
        self.producer.flush()
        self.producer.close()

# Utilisation
producer = TicketEventProducer()

# Envoyer un événement personnalisé
producer.send_event(
    'ticket-events',
    'custom_event',
    {
        'message': 'Test event',
        'user': 'admin'
    }
)

producer.close()
```

## 5. Workflow Complet avec Retry

```python
import requests
import time
from typing import Optional

class ResilientKoogClient:
    def __init__(self, base_url="http://localhost:8080", max_retries=3):
        self.base_url = base_url
        self.max_retries = max_retries
    
    def call_with_retry(self, action, parameters, retry_delay=1):
        """Appelle une action avec retry en cas d'échec"""
        for attempt in range(self.max_retries):
            try:
                response = requests.post(
                    f"{self.base_url}/a2a",
                    json={"action": action, "parameters": parameters},
                    timeout=30
                )
                response.raise_for_status()
                result = response.json()
                
                if result.get('success'):
                    return result
                else:
                    print(f"Action échouée: {result.get('error')}")
                    if attempt < self.max_retries - 1:
                        time.sleep(retry_delay * (attempt + 1))
                        continue
                    return result
                    
            except requests.exceptions.RequestException as e:
                print(f"Tentative {attempt + 1}/{self.max_retries} échouée: {e}")
                if attempt < self.max_retries - 1:
                    time.sleep(retry_delay * (attempt + 1))
                else:
                    raise
    
    def purchase_workflow(self, passenger_name, origin, destination, 
                         departure_date):
        """Workflow complet: vérifier puis acheter"""
        # 1. Vérifier la disponibilité
        print("Étape 1: Vérification de la disponibilité...")
        availability = self.call_with_retry('check_availability', {
            'origin': origin,
            'destination': destination,
            'departure_date': departure_date
        })
        
        if not availability.get('success'):
            return {'success': False, 'error': 'Disponibilité non vérifiée'}
        
        # 2. Acheter le billet
        print("Étape 2: Achat du billet...")
        purchase = self.call_with_retry('purchase_ticket', {
            'passenger_name': passenger_name,
            'origin': origin,
            'destination': destination,
            'departure_date': departure_date,
            'payment_method': 'card'
        })
        
        return purchase

# Utilisation
client = ResilientKoogClient()

result = client.purchase_workflow(
    passenger_name="Charlie Brown",
    origin="Paris",
    destination="Lyon",
    departure_date="2025-12-15"
)

if result.get('success'):
    print("✓ Workflow complété avec succès")
else:
    print(f"✗ Workflow échoué: {result.get('error')}")
```

## 6. Monitoring des Événements Kafka (Python)

```python
from kafka import KafkaConsumer, TopicPartition
import json
from collections import defaultdict
from datetime import datetime

class KafkaMonitor:
    def __init__(self, bootstrap_servers='localhost:9092'):
        self.bootstrap_servers = bootstrap_servers
        self.stats = defaultdict(int)
    
    def monitor_topic(self, topic, duration_seconds=60):
        """Monitore un topic pendant une durée donnée"""
        consumer = KafkaConsumer(
            topic,
            bootstrap_servers=self.bootstrap_servers,
            auto_offset_reset='latest',
            group_id=f'monitor-{int(time.time())}',
            value_deserializer=lambda x: json.loads(x.decode('utf-8'))
        )
        
        start_time = time.time()
        print(f"Monitoring du topic '{topic}' pendant {duration_seconds}s...")
        
        try:
            while time.time() - start_time < duration_seconds:
                messages = consumer.poll(timeout_ms=1000)
                
                for topic_partition, records in messages.items():
                    for record in records:
                        event = record.value
                        event_type = event.get('eventType', 'unknown')
                        self.stats[event_type] += 1
                        
                        print(f"[{datetime.now().strftime('%H:%M:%S')}] "
                              f"{event_type}: {event.get('data', {})}")
        
        except KeyboardInterrupt:
            print("\nArrêt du monitoring")
        finally:
            consumer.close()
            self.print_stats()
    
    def print_stats(self):
        """Affiche les statistiques"""
        print("\n" + "="*50)
        print("STATISTIQUES DES ÉVÉNEMENTS")
        print("="*50)
        
        if not self.stats:
            print("Aucun événement capturé")
            return
        
        total = sum(self.stats.values())
        print(f"Total: {total} événements\n")
        
        for event_type, count in sorted(self.stats.items(), 
                                       key=lambda x: x[1], 
                                       reverse=True):
            percentage = (count / total) * 100
            print(f"  {event_type:25} {count:5} ({percentage:5.1f}%)")
        
        print("="*50)

# Utilisation
monitor = KafkaMonitor()
monitor.monitor_topic('ticket-events', duration_seconds=120)
```

## 7. Load Testing Script

```python
import concurrent.futures
import time
import requests
from datetime import datetime, timedelta

class LoadTester:
    def __init__(self, base_url="http://localhost:8080", num_requests=100):
        self.base_url = base_url
        self.num_requests = num_requests
        self.results = []
    
    def single_request(self, request_id):
        """Effectue une seule requête"""
        start_time = time.time()
        
        try:
            response = requests.post(
                f"{self.base_url}/a2a",
                json={
                    "action": "purchase_ticket",
                    "parameters": {
                        "passenger_name": f"Test User {request_id}",
                        "origin": "Paris",
                        "destination": "Lyon",
                        "departure_date": (datetime.now() + timedelta(days=30)).strftime("%Y-%m-%d"),
                        "payment_method": "card"
                    }
                },
                timeout=30
            )
            
            duration = time.time() - start_time
            success = response.status_code == 200
            
            return {
                'id': request_id,
                'success': success,
                'duration': duration,
                'status_code': response.status_code
            }
        
        except Exception as e:
            duration = time.time() - start_time
            return {
                'id': request_id,
                'success': False,
                'duration': duration,
                'error': str(e)
            }
    
    def run_test(self, max_workers=10):
        """Exécute le test de charge"""
        print(f"Démarrage du test de charge: {self.num_requests} requêtes...")
        start_time = time.time()
        
        with concurrent.futures.ThreadPoolExecutor(max_workers=max_workers) as executor:
            futures = [executor.submit(self.single_request, i) 
                      for i in range(self.num_requests)]
            
            self.results = [f.result() for f in concurrent.futures.as_completed(futures)]
        
        total_duration = time.time() - start_time
        self.print_results(total_duration)
    
    def print_results(self, total_duration):
        """Affiche les résultats"""
        successful = sum(1 for r in self.results if r['success'])
        failed = len(self.results) - successful
        
        durations = [r['duration'] for r in self.results if r['success']]
        avg_duration = sum(durations) / len(durations) if durations else 0
        min_duration = min(durations) if durations else 0
        max_duration = max(durations) if durations else 0
        
        requests_per_sec = self.num_requests / total_duration
        
        print("\n" + "="*60)
        print("RÉSULTATS DU TEST DE CHARGE")
        print("="*60)
        print(f"Total de requêtes:      {self.num_requests}")
        print(f"Réussies:              {successful} ({successful/self.num_requests*100:.1f}%)")
        print(f"Échouées:              {failed} ({failed/self.num_requests*100:.1f}%)")
        print(f"Durée totale:          {total_duration:.2f}s")
        print(f"Requêtes/seconde:      {requests_per_sec:.2f}")
        print(f"\nLatence:")
        print(f"  Moyenne:             {avg_duration*1000:.2f}ms")
        print(f"  Min:                 {min_duration*1000:.2f}ms")
        print(f"  Max:                 {max_duration*1000:.2f}ms")
        print("="*60)

# Utilisation
tester = LoadTester(num_requests=100)
tester.run_test(max_workers=10)
```

Ces exemples montrent comment intégrer le système Koog A2A dans différents contextes et langages.
