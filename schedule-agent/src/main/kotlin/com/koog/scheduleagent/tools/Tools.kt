package com.koog.scheduleagent.tools

import com.koog.scheduleagent.mcp.ScheduleApiClient
import com.koog.scheduleagent.kafka.KafkaEventProducer
import mu.KotlinLogging

private val logger = KotlinLogging.logger {}

class GetSchedulesTool(
    private val scheduleApiClient: ScheduleApiClient,
    private val kafkaProducer: KafkaEventProducer
) {
    suspend fun execute(parameters: Map<String, String>): Map<String, Any> {
        val origin = parameters["origin"] ?: throw IllegalArgumentException("Missing parameter: origin")
        val destination = parameters["destination"] ?: throw IllegalArgumentException("Missing parameter: destination")
        val date = parameters["date"] ?: throw IllegalArgumentException("Missing parameter: date")
        
        logger.info { "Getting schedules from $origin to $destination on $date" }
        
        // Publier l'événement dans Kafka
        kafkaProducer.sendEvent(
            topic = "schedule-events",
            eventType = "SCHEDULE_REQUEST",
            data = mapOf(
                "origin" to origin,
                "destination" to destination,
                "date" to date
            )
        )
        
        // Appeler le service MCP
        val result = scheduleApiClient.getSchedules(origin, destination, date)
        
        // Publier le résultat dans Kafka
        kafkaProducer.sendEvent(
            topic = "schedule-responses",
            eventType = "SCHEDULE_RECEIVED",
            data = mapOf(
                "origin" to origin,
                "destination" to destination,
                "date" to date,
                "count" to result["count"].toString()
            )
        )
        
        return result
    }
}

class GetNextDepartureTool(
    private val scheduleApiClient: ScheduleApiClient,
    private val kafkaProducer: KafkaEventProducer
) {
    suspend fun execute(parameters: Map<String, String>): Map<String, Any> {
        val origin = parameters["origin"] ?: throw IllegalArgumentException("Missing parameter: origin")
        val destination = parameters["destination"] ?: throw IllegalArgumentException("Missing parameter: destination")
        
        logger.info { "Getting next departure from $origin to $destination" }
        
        // Publier l'événement dans Kafka
        kafkaProducer.sendEvent(
            topic = "schedule-events",
            eventType = "NEXT_DEPARTURE_REQUEST",
            data = mapOf(
                "origin" to origin,
                "destination" to destination
            )
        )
        
        // Appeler le service MCP
        val result = scheduleApiClient.getNextDeparture(origin, destination)
        
        // Publier le résultat dans Kafka
        kafkaProducer.sendEvent(
            topic = "schedule-responses",
            eventType = "NEXT_DEPARTURE_RECEIVED",
            data = mapOf(
                "origin" to origin,
                "destination" to destination,
                "is_tomorrow" to result["is_tomorrow"].toString()
            )
        )
        
        return result
    }
}
