package com.koog.flink

import org.apache.flink.api.common.serialization.SimpleStringSchema
import org.apache.flink.streaming.api.datastream.DataStream
import org.apache.flink.streaming.api.environment.StreamExecutionEnvironment
import org.apache.flink.streaming.connectors.kafka.FlinkKafkaConsumer
import org.apache.flink.streaming.connectors.kafka.FlinkKafkaProducer
import java.util.*

data class TicketEvent(
    val eventType: String,
    val timestamp: Long,
    val data: Map<String, String>
)

class FlinkTicketProcessor {
    
    fun createJob() {
        // Configuration de l'environnement Flink
        val env = StreamExecutionEnvironment.getExecutionEnvironment()
        
        // Configuration du consumer Kafka
        val consumerProps = Properties().apply {
            setProperty("bootstrap.servers", "kafka:29092")
            setProperty("group.id", "flink-ticket-processor")
        }
        
        val kafkaConsumer = FlinkKafkaConsumer(
            "ticket-events",
            SimpleStringSchema(),
            consumerProps
        )
        
        // Configuration du producer Kafka
        val producerProps = Properties().apply {
            setProperty("bootstrap.servers", "kafka:29092")
        }
        
        val kafkaProducer = FlinkKafkaProducer(
            "ticket-responses",
            SimpleStringSchema(),
            producerProps
        )
        
        // Création du stream de données
        val eventStream: DataStream<String> = env.addSource(kafkaConsumer)
        
        // Traitement des événements
        val processedStream = eventStream
            .map { event ->
                println("Processing event: $event")
                
                // Parser l'événement JSON
                // Dans un vrai système, utiliser une bibliothèque JSON
                when {
                    event.contains("purchase_request") -> {
                        // Vérifier la disponibilité, valider le paiement, etc.
                        processePurchaseRequest(event)
                    }
                    event.contains("exchange_request") -> {
                        // Vérifier les conditions d'échange, calculer les frais, etc.
                        processeExchangeRequest(event)
                    }
                    else -> {
                        event
                    }
                }
            }
            .filter { it.isNotEmpty() }
        
        // Envoi des résultats vers Kafka
        processedStream.addSink(kafkaProducer)
        
        // Exécution du job
        env.execute("Ticket Event Processor")
    }
    
    private fun processePurchaseRequest(event: String): String {
        // Logique de traitement pour les demandes d'achat
        // - Vérifier la disponibilité des billets
        // - Valider les informations de paiement
        // - Appliquer des règles métier (promotions, restrictions, etc.)
        
        println("Processing purchase request: $event")
        
        // Créer une réponse
        return """
        {
            "eventType": "purchase_validated",
            "timestamp": ${System.currentTimeMillis()},
            "data": {
                "status": "validated",
                "original_event": "$event"
            }
        }
        """.trimIndent()
    }
    
    private fun processeExchangeRequest(event: String): String {
        // Logique de traitement pour les demandes d'échange
        // - Vérifier que le billet existe et appartient au passager
        // - Calculer les frais d'échange
        // - Vérifier la disponibilité pour la nouvelle destination
        
        println("Processing exchange request: $event")
        
        // Créer une réponse
        return """
        {
            "eventType": "exchange_validated",
            "timestamp": ${System.currentTimeMillis()},
            "data": {
                "status": "validated",
                "original_event": "$event"
            }
        }
        """.trimIndent()
    }
}

fun main() {
    val processor = FlinkTicketProcessor()
    processor.createJob()
}
