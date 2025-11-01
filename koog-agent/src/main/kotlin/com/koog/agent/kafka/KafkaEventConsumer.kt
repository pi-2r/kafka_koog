package com.koog.agent.kafka

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import mu.KotlinLogging
import org.apache.kafka.clients.consumer.ConsumerConfig
import org.apache.kafka.clients.consumer.KafkaConsumer
import org.apache.kafka.common.serialization.StringDeserializer
import java.time.Duration
import java.util.*

private val logger = KotlinLogging.logger {}

class KafkaEventConsumer(
    bootstrapServers: String,
    groupId: String
) {
    private val consumer: KafkaConsumer<String, String>
    private val json = Json { 
        ignoreUnknownKeys = true
        isLenient = true
    }
    
    @Volatile
    private var running = true
    
    init {
        val props = Properties().apply {
            put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers)
            put(ConsumerConfig.GROUP_ID_CONFIG, groupId)
            put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer::class.java.name)
            put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer::class.java.name)
            put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest")
            put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, "true")
            put(ConsumerConfig.AUTO_COMMIT_INTERVAL_MS_CONFIG, "1000")
        }
        
        consumer = KafkaConsumer(props)
        logger.info { "Kafka consumer initialized with bootstrap servers: $bootstrapServers, group: $groupId" }
    }
    
    suspend fun consumeEvents(
        topics: List<String> = listOf("ticket-events", "ticket-responses"),
        handler: suspend (KafkaEvent) -> Unit
    ) = withContext(Dispatchers.IO) {
        consumer.subscribe(topics)
        logger.info { "Subscribed to topics: $topics" }
        
        try {
            while (running && isActive) {
                val records = consumer.poll(Duration.ofMillis(1000))
                
                for (record in records) {
                    try {
                        logger.info { 
                            "Received message from topic: ${record.topic()}, " +
                            "partition: ${record.partition()}, " +
                            "offset: ${record.offset()}, " +
                            "key: ${record.key()}" 
                        }
                        
                        val event = json.decodeFromString<KafkaEvent>(record.value())
                        handler(event)
                    } catch (e: Exception) {
                        logger.error(e) { "Error processing message: ${record.value()}" }
                    }
                }
            }
        } catch (e: Exception) {
            logger.error(e) { "Error in consumer loop" }
        } finally {
            close()
        }
    }
    
    fun close() {
        running = false
        consumer.close()
        logger.info { "Kafka consumer closed" }
    }
}
