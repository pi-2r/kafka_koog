package com.koog.agent.mcp

import io.ktor.client.*
import io.ktor.client.engine.cio.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import mu.KotlinLogging

private val logger = KotlinLogging.logger {}

@Serializable
data class PurchaseRequest(
    val passenger_name: String,
    val origin: String,
    val destination: String,
    val departure_date: String,
    val payment_method: String
)

@Serializable
data class ExchangeRequest(
    val ticket_id: String,
    val new_destination: String,
    val new_departure_date: String
)

@Serializable
data class AvailabilityRequest(
    val origin: String,
    val destination: String,
    val departure_date: String
)

@Serializable
data class Ticket(
    val id: String,
    val passenger_name: String,
    val origin: String,
    val destination: String,
    val departure_date: String,
    val price: Double,
    val status: String
)

class TicketApiClient(private val baseUrl: String) {
    private val client = HttpClient(CIO) {
        expectSuccess = false
    }
    
    private val json = Json { 
        ignoreUnknownKeys = true
        isLenient = true
    }
    
    suspend fun purchaseTicket(
        passengerName: String,
        origin: String,
        destination: String,
        departureDate: String,
        paymentMethod: String = "card"
    ): String {
        logger.info { "Purchasing ticket for $passengerName from $origin to $destination" }
        
        val requestBody = PurchaseRequest(
            passenger_name = passengerName,
            origin = origin,
            destination = destination,
            departure_date = departureDate,
            payment_method = paymentMethod
        )
        
        val response: HttpResponse = client.post("$baseUrl/purchase") {
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(PurchaseRequest.serializer(), requestBody))
        }
        
        val responseBody = response.bodyAsText()
        logger.info { "Purchase response: $responseBody" }
        
        return responseBody
    }
    
    suspend fun exchangeTicket(
        ticketId: String,
        newDestination: String,
        newDepartureDate: String
    ): String {
        logger.info { "Exchanging ticket $ticketId to $newDestination" }
        
        val requestBody = ExchangeRequest(
            ticket_id = ticketId,
            new_destination = newDestination,
            new_departure_date = newDepartureDate
        )
        
        val response: HttpResponse = client.post("$baseUrl/exchange") {
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(ExchangeRequest.serializer(), requestBody))
        }
        
        val responseBody = response.bodyAsText()
        logger.info { "Exchange response: $responseBody" }
        
        return responseBody
    }
    
    suspend fun checkAvailability(
        origin: String,
        destination: String,
        departureDate: String
    ): String {
        logger.info { "Checking availability from $origin to $destination on $departureDate" }
        
        val requestBody = AvailabilityRequest(
            origin = origin,
            destination = destination,
            departure_date = departureDate
        )
        
        val response: HttpResponse = client.post("$baseUrl/availability") {
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(AvailabilityRequest.serializer(), requestBody))
        }
        
        val responseBody = response.bodyAsText()
        logger.info { "Availability response: $responseBody" }
        
        return responseBody
    }
    
    suspend fun listTickets(status: String? = null): String {
        logger.info { "Listing tickets with status: $status" }
        
        val url = if (status != null) {
            "$baseUrl/tickets?status=$status"
        } else {
            "$baseUrl/tickets"
        }
        
        val response: HttpResponse = client.get(url)
        val responseBody = response.bodyAsText()
        
        logger.info { "List tickets response: $responseBody" }
        
        return responseBody
    }
    
    suspend fun getTicket(ticketId: String): String {
        logger.info { "Getting ticket $ticketId" }
        
        val response: HttpResponse = client.get("$baseUrl/tickets/$ticketId")
        val responseBody = response.bodyAsText()
        
        logger.info { "Get ticket response: $responseBody" }
        
        return responseBody
    }
    
    fun close() {
        client.close()
    }
}
