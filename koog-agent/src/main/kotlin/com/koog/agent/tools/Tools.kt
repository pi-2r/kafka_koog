package com.koog.agent.tools

import com.koog.agent.kafka.KafkaEventProducer
import com.koog.agent.mcp.TicketApiClient
import mu.KotlinLogging

private val logger = KotlinLogging.logger {}

interface Tool {
    suspend fun execute(parameters: Map<String, String>): Map<String, String>
}

class PurchaseTicketTool(
    private val apiClient: TicketApiClient,
    private val kafkaProducer: KafkaEventProducer
) : Tool {
    override suspend fun execute(parameters: Map<String, String>): Map<String, String> {
        val passengerName = parameters["passenger_name"] 
            ?: throw IllegalArgumentException("passenger_name est requis")
        val origin = parameters["origin"] 
            ?: throw IllegalArgumentException("origin est requis")
        val destination = parameters["destination"] 
            ?: throw IllegalArgumentException("destination est requis")
        val departureDate = parameters["departure_date"] 
            ?: throw IllegalArgumentException("departure_date est requis")
        val paymentMethod = parameters["payment_method"] ?: "card"
        
        // Publier un événement avant l'achat
        kafkaProducer.sendEvent(
            "ticket-events",
            "purchase_request",
            mapOf(
                "passenger_name" to passengerName,
                "origin" to origin,
                "destination" to destination,
                "departure_date" to departureDate
            )
        )
        
        val result = apiClient.purchaseTicket(
            passengerName,
            origin,
            destination,
            departureDate,
            paymentMethod
        )
        
        // Publier un événement après l'achat
        kafkaProducer.sendEvent(
            "ticket-events",
            "purchase_completed",
            mapOf("result" to result)
        )
        
        return mapOf("result" to result)
    }
}

class ExchangeTicketTool(
    private val apiClient: TicketApiClient,
    private val kafkaProducer: KafkaEventProducer
) : Tool {
    override suspend fun execute(parameters: Map<String, String>): Map<String, String> {
        val ticketId = parameters["ticket_id"] 
            ?: throw IllegalArgumentException("ticket_id est requis")
        val newDestination = parameters["new_destination"] 
            ?: throw IllegalArgumentException("new_destination est requis")
        val newDepartureDate = parameters["new_departure_date"] 
            ?: throw IllegalArgumentException("new_departure_date est requis")
        
        // Publier un événement avant l'échange
        kafkaProducer.sendEvent(
            "ticket-events",
            "exchange_request",
            mapOf(
                "ticket_id" to ticketId,
                "new_destination" to newDestination,
                "new_departure_date" to newDepartureDate
            )
        )
        
        val result = apiClient.exchangeTicket(
            ticketId,
            newDestination,
            newDepartureDate
        )
        
        // Publier un événement après l'échange
        kafkaProducer.sendEvent(
            "ticket-events",
            "exchange_completed",
            mapOf("result" to result)
        )
        
        return mapOf("result" to result)
    }
}

class CheckAvailabilityTool(
    private val apiClient: TicketApiClient
) : Tool {
    override suspend fun execute(parameters: Map<String, String>): Map<String, String> {
        val origin = parameters["origin"] 
            ?: throw IllegalArgumentException("origin est requis")
        val destination = parameters["destination"] 
            ?: throw IllegalArgumentException("destination est requis")
        val departureDate = parameters["departure_date"] 
            ?: throw IllegalArgumentException("departure_date est requis")
        
        val result = apiClient.checkAvailability(origin, destination, departureDate)
        
        return mapOf("result" to result)
    }
}

class ListTicketsTool(
    private val apiClient: TicketApiClient
) : Tool {
    override suspend fun execute(parameters: Map<String, String>): Map<String, String> {
        val status = parameters["status"]
        
        val result = apiClient.listTickets(status)
        
        return mapOf("result" to result)
    }
}
