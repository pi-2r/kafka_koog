package com.koog.agent

import com.koog.agent.kafka.KafkaEventProducer
import com.koog.agent.kafka.KafkaEventConsumer
import com.koog.agent.mcp.TicketApiClient
import com.koog.agent.tools.*
import io.ktor.server.application.*
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.http.*
import kotlinx.coroutines.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import mu.KotlinLogging

private val logger = KotlinLogging.logger {}

@Serializable
data class A2ARequest(
    val action: String,
    val parameters: Map<String, String>
)

@Serializable
data class A2AResponse(
    val success: Boolean,
    val data: Map<String, String>? = null,
    val error: String? = null
)

class KoogA2AAgent {
    private val ticketApiClient = TicketApiClient("http://mcp-service:8000")
    private val kafkaProducer = KafkaEventProducer("localhost:9092")
    private val kafkaConsumer = KafkaEventConsumer("localhost:9092", "koog-agent-group")
    
    private val purchaseTicketTool = PurchaseTicketTool(ticketApiClient, kafkaProducer)
    private val exchangeTicketTool = ExchangeTicketTool(ticketApiClient, kafkaProducer)
    private val checkAvailabilityTool = CheckAvailabilityTool(ticketApiClient)
    private val listTicketsTool = ListTicketsTool(ticketApiClient)
    
    suspend fun handleA2ARequest(request: A2ARequest): A2AResponse {
        logger.info { "Received A2A request: action=${request.action}, parameters=${request.parameters}" }
        
        return try {
            when (request.action) {
                "purchase_ticket" -> {
                    val result = purchaseTicketTool.execute(request.parameters)
                    A2AResponse(success = true, data = result)
                }
                "exchange_ticket" -> {
                    val result = exchangeTicketTool.execute(request.parameters)
                    A2AResponse(success = true, data = result)
                }
                "check_availability" -> {
                    val result = checkAvailabilityTool.execute(request.parameters)
                    A2AResponse(success = true, data = result)
                }
                "list_tickets" -> {
                    val result = listTicketsTool.execute(request.parameters)
                    A2AResponse(success = true, data = result)
                }
                else -> {
                    A2AResponse(
                        success = false,
                        error = "Action inconnue: ${request.action}"
                    )
                }
            }
        } catch (e: Exception) {
            logger.error(e) { "Error handling A2A request" }
            A2AResponse(
                success = false,
                error = e.message ?: "Erreur inconnue"
            )
        }
    }
    
    fun startKafkaConsumer() {
        GlobalScope.launch {
            kafkaConsumer.consumeEvents { event ->
                logger.info { "Received Kafka event: $event" }
                // Traiter les événements Kafka ici
                // Par exemple, déclencher des actions basées sur les événements
            }
        }
    }
    
    fun close() {
        kafkaProducer.close()
        kafkaConsumer.close()
    }
}

fun Application.configureRouting(agent: KoogA2AAgent) {
    routing {
        get("/") {
            call.respondText("Koog A2A Agent - Ticket Service", ContentType.Text.Plain)
        }
        
        get("/health") {
            call.respond(HttpStatusCode.OK, mapOf("status" to "healthy"))
        }
        
        post("/a2a") {
            try {
                val requestBody = call.receiveText()
                logger.info { "Received A2A request body: $requestBody" }
                
                val request = Json.decodeFromString<A2ARequest>(requestBody)
                val response = agent.handleA2ARequest(request)
                
                call.respond(HttpStatusCode.OK, Json.encodeToString(
                    A2AResponse.serializer(),
                    response
                ))
            } catch (e: Exception) {
                logger.error(e) { "Error processing A2A request" }
                call.respond(
                    HttpStatusCode.BadRequest,
                    Json.encodeToString(
                        A2AResponse.serializer(),
                        A2AResponse(success = false, error = e.message ?: "Invalid request")
                    )
                )
            }
        }
        
        get("/capabilities") {
            call.respond(HttpStatusCode.OK, mapOf(
                "actions" to listOf(
                    "purchase_ticket",
                    "exchange_ticket",
                    "check_availability",
                    "list_tickets"
                ),
                "version" to "1.0.0",
                "protocol" to "A2A"
            ))
        }
    }
}

fun main() {
    val agent = KoogA2AAgent()
    
    // Démarrer le consommateur Kafka en arrière-plan
    agent.startKafkaConsumer()
    
    // Démarrer le serveur A2A
    embeddedServer(Netty, port = 8080, host = "0.0.0.0") {
        configureRouting(agent)
    }.start(wait = true)
    
    // Cleanup
    Runtime.getRuntime().addShutdownHook(Thread {
        agent.close()
    })
}
