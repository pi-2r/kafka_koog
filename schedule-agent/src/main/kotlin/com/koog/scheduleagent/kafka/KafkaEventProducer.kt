package com.koog.scheduleagent.kafka

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import mu.KotlinLogging
import org.apache.kafka.clients.producer.KafkaProducer
import org.apache.kafka.clients.producer.ProducerConfig
import org.apache.kafka.clients.producer.ProducerRecord
import org.apache.kafka.common.serialization.StringSerializer
import java.util.*

private val logger = KotlinLogging.logger {}

@Serializable
data class KafkaEvent(
    val eventType: String,
    val timestamp: Long,
    val data: Map<String, String>
)

class KafkaEventProducer(bootstrapServers: String) {
    private val producer: KafkaProducer<String, String>
    private val json = Json { 
        ignoreUnknownKeys = true
        prettyPrint = true
    }
    
    init {
        val props = Properties().apply {
            put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers)
            put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer::class.java.name)
            put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer::class.java.name)
            put(ProducerConfig.ACKS_CONFIG, "all")
            put(ProducerConfig.RETRIES_CONFIG, 3)
            put(ProducerConfig.LINGER_MS_CONFIG, 1)
        }
        
        producer = KafkaProducer(props)
        logger.info { "Kafka producer initialized with bootstrap servers: $bootstrapServers" }
    }
    
    fun sendEvent(topic: String, eventType: String, data: Map<String, String>) {
        try {
            val event = KafkaEvent(
                eventType = eventType,
                timestamp = System.currentTimeMillis(),
                data = data
            )
            
            val eventJson = json.encodeToString(KafkaEvent.serializer(), event)
            
            val record = ProducerRecord<String, String>(topic, eventType, eventJson)
            
            producer.send(record) { metadata, exception ->
                if (exception != null) {
                    logger.error(exception) { "Error sending event to Kafka" }
                } else {
                    logger.info { 
                        "Event sent successfully to topic: ${metadata.topic()}, " +
                        "partition: ${metadata.partition()}, " +
                        "offset: ${metadata.offset()}" 
                    }
                }
            }
            
            producer.flush()
        } catch (e: Exception) {
            logger.error(e) { "Error sending event to Kafka" }
            throw e
        }
    }
    
    fun close() {
        producer.close()
        logger.info { "Kafka producer closed" }
    }
}
