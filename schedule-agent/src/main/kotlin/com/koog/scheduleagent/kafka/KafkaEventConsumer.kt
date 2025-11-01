package com.koog.scheduleagent.kafka

import kotlinx.coroutines.*
import kotlinx.serialization.json.Json
import mu.KotlinLogging
import org.apache.kafka.clients.consumer.ConsumerConfig
import org.apache.kafka.clients.consumer.KafkaConsumer
import org.apache.kafka.common.serialization.StringDeserializer
import java.time.Duration
import java.util.*

private val logger = KotlinLogging.logger {}

class KafkaEventConsumer(bootstrapServers: String, groupId: String) {
    private val consumer: KafkaConsumer<String, String>
    private val json = Json { ignoreUnknownKeys = true }
    
    init {
        val props = Properties().apply {
            put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers)
            put(ConsumerConfig.GROUP_ID_CONFIG, groupId)
            put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer::class.java.name)
            put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer::class.java.name)
            put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest")
            put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, "true")
        }
        
        consumer = KafkaConsumer(props)
        logger.info { "Kafka consumer initialized with bootstrap servers: $bootstrapServers, group: $groupId" }
    }
    
    suspend fun start() = withContext(Dispatchers.IO) {
        val topics = listOf("schedule-events", "schedule-responses")
        consumer.subscribe(topics)
        logger.info { "Subscribed to topics: $topics" }
        
        while (isActive) {
            try {
                val records = consumer.poll(Duration.ofMillis(1000))
                records.forEach { record ->
                    logger.info { 
                        "Received event from topic: ${record.topic()}, " +
                        "key: ${record.key()}, " +
                        "value: ${record.value()}" 
                    }
                }
            } catch (e: Exception) {
                logger.error(e) { "Error polling Kafka" }
            }
        }
    }
    
    fun close() {
        consumer.close()
        logger.info { "Kafka consumer closed" }
    }
}
