package com.koog.scheduleagent.mcp

import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.engine.cio.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.json.Json

class ScheduleApiClient(private val baseUrl: String) {
    private val client = HttpClient(CIO) {
        install(ContentNegotiation) {
            json(Json {
                prettyPrint = true
                isLenient = true
                ignoreUnknownKeys = true
            })
        }
    }
    
    suspend fun getSchedules(origin: String, destination: String, date: String): Map<String, Any> {
        return client.post("$baseUrl/schedules") {
            contentType(ContentType.Application.Json)
            setBody(mapOf(
                "origin" to origin,
                "destination" to destination,
                "date" to date
            ))
        }.body()
    }
    
    suspend fun getNextDeparture(origin: String, destination: String): Map<String, Any> {
        return client.post("$baseUrl/next-departure") {
            contentType(ContentType.Application.Json)
            setBody(mapOf(
                "origin" to origin,
                "destination" to destination
            ))
        }.body()
    }
    
    fun close() {
        client.close()
    }
}
