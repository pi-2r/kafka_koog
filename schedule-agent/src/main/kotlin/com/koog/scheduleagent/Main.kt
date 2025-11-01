package com.koog.scheduleagent

import com.koog.scheduleagent.kafka.KafkaEventProducer
import com.koog.scheduleagent.kafka.KafkaEventConsumer
import com.koog.scheduleagent.mcp.ScheduleApiClient
import com.koog.scheduleagent.tools.*
import io.ktor.server.application.*
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString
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

class ScheduleA2AAgent {
    private val scheduleApiClient = ScheduleApiClient("http://localhost:8000")
    private val kafkaProducer = KafkaEventProducer("localhost:9092")
    private val kafkaConsumer = KafkaEventConsumer("localhost:9092", "schedule-agent-group")
    
    private val getSchedulesTool = GetSchedulesTool(scheduleApiClient, kafkaProducer)
    private val getNextDepartureTool = GetNextDepartureTool(scheduleApiClient, kafkaProducer)
    
    suspend fun handleA2ARequest(request: A2ARequest): Map<String, Any> {
        logger.info { "Received A2A request: action=${request.action}, parameters=${request.parameters}" }
        
        return try {
            when (request.action) {
                "get_schedules" -> {
                    val result = getSchedulesTool.execute(request.parameters)
                    mapOf("success" to true, "data" to result)
                }
                "get_next_departure" -> {
                    val result = getNextDepartureTool.execute(request.parameters)
                    mapOf("success" to true, "data" to result)
                }
                else -> {
                    mapOf(
                        "success" to false,
                        "error" to "Action inconnue: ${request.action}. Actions disponibles: get_schedules, get_next_departure"
                    )
                }
            }
        } catch (e: Exception) {
            logger.error(e) { "Erreur lors du traitement de la requête A2A" }
            mapOf("success" to false, "error" to (e.message ?: "Erreur inconnue"))
        }
    }
    
    fun start() {
        GlobalScope.launch {
            kafkaConsumer.start()
        }
    }
}

fun main() {
    val agent = ScheduleA2AAgent()
    agent.start()
    
    embeddedServer(Netty, port = 8090, host = "0.0.0.0") {
        install(io.ktor.server.plugins.contentnegotiation.ContentNegotiation) {
            json(Json {
                prettyPrint = true
                isLenient = true
                ignoreUnknownKeys = true
            })
        }
        
        routing {
            get("/") {
                call.respondText("Schedule Agent A2A - Running on port 8090")
            }
            
            get("/capabilities") {
                call.respond(mapOf(
                    "agent_id" to "schedule-agent",
                    "version" to "1.0.0",
                    "capabilities" to listOf(
                        mapOf(
                            "action" to "get_schedules",
                            "description" to "Récupère les horaires de train pour une route et une date",
                            "parameters" to listOf("origin", "destination", "date")
                        ),
                        mapOf(
                            "action" to "get_next_departure",
                            "description" to "Récupère le prochain départ pour une route",
                            "parameters" to listOf("origin", "destination")
                        )
                    )
                ))
            }
            
            post("/a2a") {
                try {
                    val request = call.receive<A2ARequest>()
                    val response = agent.handleA2ARequest(request)
                    call.respond(response)
                } catch (e: Exception) {
                    logger.error(e) { "Erreur lors du traitement de la requête" }
                    call.respond(
                        HttpStatusCode.BadRequest,
                        mapOf("success" to false, "error" to (e.message ?: "Erreur de format de requête"))
                    )
                }
            }
        }
    }.start(wait = true)
}
