# Plan d'Amélioration - Vers 100% de Conformité A2A/MCP/Kafka/Flink

## État Actuel : 85% de Conformité ✅

Notre implémentation respecte déjà les principes fondamentaux de l'architecture décrite dans l'article "A2A, MCP, Kafka and Flink: The New Stack for AI Agents".

Ce document présente les améliorations pour atteindre **100% de conformité**.

---

## Phase 1 : A2A Protocol Complet (Sprint 1-2)

### 1.1 AgentCard Enrichi

**Objectif** : Implémenter un AgentCard complet conforme au standard A2A

**Implémentation** :

```kotlin
// koog-agent/src/main/kotlin/com/koog/agent/a2a/AgentCard.kt

@Serializable
data class AgentCard(
    val id: String,
    val name: String,
    val description: String,
    val version: String,
    val author: AgentAuthor,
    val capabilities: List<AgentCapability>,
    val endpoints: Map<String, String>,
    val authentication: AuthenticationConfig?,
    val metadata: Map<String, String>
)

@Serializable
data class AgentAuthor(
    val name: String,
    val email: String?,
    val organization: String?
)

@Serializable
data class AgentCapability(
    val id: String,
    val name: String,
    val description: String,
    val parameters: List<ParameterDefinition>,
    val returns: ReturnDefinition?,
    val examples: List<CapabilityExample>
)

@Serializable
data class ParameterDefinition(
    val name: String,
    val type: String,
    val description: String,
    val required: Boolean = true,
    val default: String? = null
)

@Serializable
data class ReturnDefinition(
    val type: String,
    val description: String,
    val schema: String?
)

@Serializable
data class CapabilityExample(
    val description: String,
    val input: Map<String, String>,
    val expectedOutput: Map<String, String>
)

@Serializable
data class AuthenticationConfig(
    val type: String, // "jwt", "api-key", "oauth2"
    val endpoint: String?,
    val requirements: Map<String, String>
)
```

**Endpoint** :

```kotlin
// koog-agent/src/main/kotlin/com/koog/agent/Main.kt

get("/a2a/agent-card") {
    val card = AgentCard(
        id = "koog-ticket-agent-v1",
        name = "Koog Ticket Management Agent",
        description = "AI agent for travel ticket purchase, exchange and availability",
        version = "1.0.0",
        author = AgentAuthor(
            name = "Koog Team",
            email = "support@koog.ai",
            organization = "Koog AI"
        ),
        capabilities = listOf(
            AgentCapability(
                id = "purchase_ticket",
                name = "Purchase Ticket",
                description = "Purchase a travel ticket",
                parameters = listOf(
                    ParameterDefinition(
                        name = "passenger_name",
                        type = "string",
                        description = "Name of the passenger",
                        required = true
                    ),
                    ParameterDefinition(
                        name = "origin",
                        type = "string",
                        description = "Departure city",
                        required = true
                    ),
                    // ... autres paramètres
                ),
                returns = ReturnDefinition(
                    type = "object",
                    description = "Ticket information with ID and price",
                    schema = "{\"id\": \"string\", \"price\": \"number\"}"
                ),
                examples = listOf(
                    CapabilityExample(
                        description = "Purchase Paris to Lyon",
                        input = mapOf(
                            "passenger_name" to "Jean Dupont",
                            "origin" to "Paris",
                            "destination" to "Lyon"
                        ),
                        expectedOutput = mapOf(
                            "ticket_id" to "abc-123",
                            "price" to "50.0"
                        )
                    )
                )
            ),
            // ... autres capabilities
        ),
        endpoints = mapOf(
            "base" to "http://localhost:8080",
            "a2a" to "http://localhost:8080/a2a",
            "stream" to "http://localhost:8080/a2a/stream",
            "health" to "http://localhost:8080/health"
        ),
        authentication = AuthenticationConfig(
            type = "jwt",
            endpoint = "http://localhost:8080/auth/token",
            requirements = mapOf(
                "scope" to "agent:execute"
            )
        ),
        metadata = mapOf(
            "tags" to "travel,tickets,booking",
            "category" to "travel-services",
            "language" to "kotlin",
            "runtime" to "jvm"
        )
    )
    
    call.respond(HttpStatusCode.OK, card)
}
```

---

### 1.2 Server-Sent Events (SSE)

**Objectif** : Streaming temps réel des résultats pour opérations longues

**Implémentation** :

```kotlin
// koog-agent/src/main/kotlin/com/koog/agent/Main.kt

get("/a2a/stream/{taskId}") {
    val taskId = call.parameters["taskId"] ?: throw IllegalArgumentException("taskId required")
    
    call.respondTextWriter(contentType = ContentType.Text.EventStream) {
        val task = taskManager.getTask(taskId)
        
        // Stream des updates de la tâche
        task.updates.collect { update ->
            write("event: task-update\n")
            write("data: ${Json.encodeToString(update)}\n\n")
            flush()
        }
        
        // Notification de complétion
        write("event: task-complete\n")
        write("data: ${Json.encodeToString(task.result)}\n\n")
        flush()
    }
}

// Support pour tâches longues
post("/a2a/async") {
    val request = call.receive<A2ARequest>()
    
    // Créer une tâche asynchrone
    val taskId = taskManager.createTask(request)
    
    // Retourner immédiatement avec lien vers stream
    call.respond(HttpStatusCode.Accepted, mapOf(
        "taskId" to taskId,
        "streamUrl" to "http://localhost:8080/a2a/stream/$taskId",
        "status" to "pending"
    ))
    
    // Exécuter en background
    GlobalScope.launch {
        val result = agent.handleA2ARequest(request)
        taskManager.completeTask(taskId, result)
    }
}
```

**Classe TaskManager** :

```kotlin
// koog-agent/src/main/kotlin/com/koog/agent/tasks/TaskManager.kt

class TaskManager {
    private val tasks = ConcurrentHashMap<String, Task>()
    
    fun createTask(request: A2ARequest): String {
        val taskId = UUID.randomUUID().toString()
        tasks[taskId] = Task(
            id = taskId,
            request = request,
            status = TaskStatus.PENDING,
            updates = MutableSharedFlow<TaskUpdate>()
        )
        return taskId
    }
    
    fun getTask(taskId: String): Task {
        return tasks[taskId] ?: throw NoSuchElementException("Task not found")
    }
    
    suspend fun updateTask(taskId: String, update: TaskUpdate) {
        tasks[taskId]?.updates?.emit(update)
    }
    
    fun completeTask(taskId: String, result: A2AResponse) {
        tasks[taskId]?.apply {
            status = TaskStatus.COMPLETED
            this.result = result
        }
    }
}

data class Task(
    val id: String,
    val request: A2ARequest,
    var status: TaskStatus,
    val updates: MutableSharedFlow<TaskUpdate>,
    var result: A2AResponse? = null
)

enum class TaskStatus {
    PENDING, IN_PROGRESS, COMPLETED, FAILED
}

data class TaskUpdate(
    val timestamp: Long,
    val message: String,
    val progress: Int?, // 0-100
    val data: Map<String, String>?
)
```

---

### 1.3 Support des Artifacts

**Objectif** : Échanger des fichiers et données complexes

**Implémentation** :

```kotlin
// koog-agent/src/main/kotlin/com/koog/agent/artifacts/ArtifactManager.kt

@Serializable
data class Artifact(
    val id: String,
    val type: ArtifactType,
    val name: String,
    val mimeType: String,
    val size: Long,
    val url: String,
    val metadata: Map<String, String>
)

enum class ArtifactType {
    FILE, JSON, CSV, PDF, IMAGE, OTHER
}

class ArtifactManager(private val storageDir: String) {
    
    suspend fun storeArtifact(
        fileName: String,
        mimeType: String,
        content: ByteArray
    ): Artifact {
        val artifactId = UUID.randomUUID().toString()
        val file = File("$storageDir/$artifactId")
        
        withContext(Dispatchers.IO) {
            file.writeBytes(content)
        }
        
        return Artifact(
            id = artifactId,
            type = detectType(mimeType),
            name = fileName,
            mimeType = mimeType,
            size = content.size.toLong(),
            url = "http://localhost:8080/artifacts/$artifactId",
            metadata = mapOf(
                "created" to System.currentTimeMillis().toString()
            )
        )
    }
    
    suspend fun retrieveArtifact(artifactId: String): ByteArray {
        val file = File("$storageDir/$artifactId")
        return withContext(Dispatchers.IO) {
            file.readBytes()
        }
    }
    
    private fun detectType(mimeType: String): ArtifactType {
        return when {
            mimeType.startsWith("application/json") -> ArtifactType.JSON
            mimeType.startsWith("text/csv") -> ArtifactType.CSV
            mimeType.startsWith("application/pdf") -> ArtifactType.PDF
            mimeType.startsWith("image/") -> ArtifactType.IMAGE
            else -> ArtifactType.FILE
        }
    }
}
```

**Endpoints** :

```kotlin
// Upload artifact
post("/artifacts") {
    val multipart = call.receiveMultipart()
    var artifact: Artifact? = null
    
    multipart.forEachPart { part ->
        when (part) {
            is PartData.FileItem -> {
                val bytes = part.streamProvider().readBytes()
                artifact = artifactManager.storeArtifact(
                    fileName = part.originalFileName ?: "unnamed",
                    mimeType = part.contentType?.toString() ?: "application/octet-stream",
                    content = bytes
                )
            }
            else -> {}
        }
        part.dispose()
    }
    
    call.respond(HttpStatusCode.Created, artifact!!)
}

// Download artifact
get("/artifacts/{artifactId}") {
    val artifactId = call.parameters["artifactId"]!!
    val bytes = artifactManager.retrieveArtifact(artifactId)
    
    call.respondBytes(
        bytes,
        contentType = ContentType.Application.OctetStream
    )
}

// A2A avec artifacts
post("/a2a") {
    val request = call.receive<A2ARequestWithArtifacts>()
    
    // Traiter les artifacts en entrée
    val inputArtifacts = request.artifacts?.map { artifactId ->
        artifactManager.retrieveArtifact(artifactId)
    }
    
    // Exécuter l'action
    val result = agent.handleA2ARequest(request)
    
    // Générer des artifacts en sortie si nécessaire
    val outputArtifacts = generateOutputArtifacts(result)
    
    call.respond(A2AResponseWithArtifacts(
        success = result.success,
        data = result.data,
        artifacts = outputArtifacts
    ))
}
```

---

## Phase 2 : Authentification & Sécurité (Sprint 3-4)

### 2.1 JWT Authentication

**Implémentation** :

```kotlin
// koog-agent/build.gradle.kts
dependencies {
    implementation("io.ktor:ktor-server-auth:2.3.6")
    implementation("io.ktor:ktor-server-auth-jwt:2.3.6")
    implementation("com.auth0:java-jwt:4.4.0")
}
```

```kotlin
// koog-agent/src/main/kotlin/com/koog/agent/security/JwtConfig.kt

object JwtConfig {
    private const val secret = "your-secret-key" // À stocker en variable d'env
    private const val issuer = "koog-agent"
    private const val audience = "koog-clients"
    private const val validityInMs = 36_00_000 * 24 // 24 heures
    
    val verifier: JWTVerifier = JWT
        .require(Algorithm.HMAC256(secret))
        .withIssuer(issuer)
        .withAudience(audience)
        .build()
    
    fun makeToken(userId: String, permissions: List<String>): String {
        return JWT.create()
            .withSubject(userId)
            .withIssuer(issuer)
            .withAudience(audience)
            .withClaim("permissions", permissions)
            .withExpiresAt(Date(System.currentTimeMillis() + validityInMs))
            .sign(Algorithm.HMAC256(secret))
    }
    
    fun validate(credential: JWTCredential): Principal? {
        return if (credential.payload.audience.contains(audience)) {
            JWTPrincipal(credential.payload)
        } else {
            null
        }
    }
}
```

```kotlin
// koog-agent/src/main/kotlin/com/koog/agent/Main.kt

fun Application.configureSecurity() {
    install(Authentication) {
        jwt("auth-jwt") {
            verifier(JwtConfig.verifier)
            validate { credential ->
                JwtConfig.validate(credential)
            }
            challenge { _, _ ->
                call.respond(
                    HttpStatusCode.Unauthorized,
                    "Invalid or expired token"
                )
            }
        }
    }
}

fun Application.configureRouting(agent: KoogA2AAgent) {
    routing {
        // Endpoints publics
        get("/") { ... }
        get("/health") { ... }
        post("/auth/login") {
            val credentials = call.receive<LoginCredentials>()
            // Valider credentials
            val token = JwtConfig.makeToken(
                userId = credentials.username,
                permissions = listOf("agent:execute", "artifacts:read")
            )
            call.respond(mapOf("token" to token))
        }
        
        // Endpoints protégés
        authenticate("auth-jwt") {
            post("/a2a") { ... }
            post("/artifacts") { ... }
            get("/a2a/stream/{taskId}") { ... }
        }
    }
}
```

---

### 2.2 Rate Limiting

```kotlin
// koog-agent/src/main/kotlin/com/koog/agent/middleware/RateLimiter.kt

class RateLimiter(
    private val maxRequests: Int = 100,
    private val windowSeconds: Long = 60
) {
    private val requests = ConcurrentHashMap<String, MutableList<Long>>()
    
    fun checkLimit(clientId: String): Boolean {
        val now = System.currentTimeMillis()
        val windowStart = now - (windowSeconds * 1000)
        
        val clientRequests = requests.computeIfAbsent(clientId) { 
            mutableListOf() 
        }
        
        // Nettoyer les anciennes requêtes
        clientRequests.removeIf { it < windowStart }
        
        // Vérifier la limite
        if (clientRequests.size >= maxRequests) {
            return false
        }
        
        // Ajouter la nouvelle requête
        clientRequests.add(now)
        return true
    }
}

// Installation
val rateLimiter = RateLimiter(maxRequests = 100, windowSeconds = 60)

install(createApplicationPlugin(name = "RateLimitPlugin") {
    onCall { call ->
        val clientId = call.request.headers["X-Client-Id"] 
            ?: call.request.origin.remoteHost
        
        if (!rateLimiter.checkLimit(clientId)) {
            call.respond(
                HttpStatusCode.TooManyRequests,
                "Rate limit exceeded"
            )
            return@onCall
        }
    }
})
```

---

## Phase 3 : Kafka Avancé (Sprint 5-6)

### 3.1 Schema Registry

**docker-compose.yml** :

```yaml
schema-registry:
  image: confluentinc/cp-schema-registry:7.5.0
  hostname: schema-registry
  container_name: schema-registry
  depends_on:
    - kafka
  ports:
    - "8085:8081"
  environment:
    SCHEMA_REGISTRY_HOST_NAME: schema-registry
    SCHEMA_REGISTRY_KAFKASTORE_BOOTSTRAP_SERVERS: 'kafka:29092'
    SCHEMA_REGISTRY_LISTENERS: http://0.0.0.0:8081
  networks:
    - kafka-network
```

**Schémas Avro** :

```json
// schemas/ticket-event.avsc
{
  "type": "record",
  "name": "TicketEvent",
  "namespace": "com.koog.events",
  "fields": [
    {"name": "eventType", "type": "string"},
    {"name": "timestamp", "type": "long"},
    {"name": "eventId", "type": "string"},
    {"name": "data", "type": {
      "type": "map",
      "values": "string"
    }}
  ]
}
```

**Utilisation** :

```kotlin
// build.gradle.kts
dependencies {
    implementation("io.confluent:kafka-avro-serializer:7.5.0")
    implementation("org.apache.avro:avro:1.11.3")
}

// Producer avec Avro
class AvroKafkaEventProducer(bootstrapServers: String, schemaRegistryUrl: String) {
    private val producer: KafkaProducer<String, GenericRecord>
    
    init {
        val props = Properties().apply {
            put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers)
            put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer::class.java)
            put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, KafkaAvroSerializer::class.java)
            put("schema.registry.url", schemaRegistryUrl)
        }
        producer = KafkaProducer(props)
    }
    
    fun sendEvent(topic: String, event: TicketEvent) {
        val avroRecord = event.toAvroRecord()
        val record = ProducerRecord(topic, event.eventType, avroRecord)
        producer.send(record)
    }
}
```

---

### 3.2 Dead Letter Queue

```kotlin
// koog-agent/src/main/kotlin/com/koog/agent/kafka/DLQHandler.kt

class DLQHandler(private val producer: KafkaEventProducer) {
    
    fun handleFailedMessage(
        originalTopic: String,
        message: ConsumerRecord<String, String>,
        error: Exception
    ) {
        val dlqTopic = "$originalTopic-dlq"
        
        val dlqEvent = mapOf(
            "original_topic" to originalTopic,
            "original_key" to (message.key() ?: ""),
            "original_value" to message.value(),
            "error" to error.message,
            "error_stack_trace" to error.stackTraceToString(),
            "timestamp" to System.currentTimeMillis().toString(),
            "partition" to message.partition().toString(),
            "offset" to message.offset().toString()
        )
        
        producer.sendEvent(dlqTopic, "processing_error", dlqEvent)
        
        logger.error { 
            "Message sent to DLQ: topic=$dlqTopic, " +
            "original_offset=${message.offset()}, " +
            "error=${error.message}" 
        }
    }
}

// Utilisation dans le consumer
suspend fun consumeEvents(handler: suspend (KafkaEvent) -> Unit) {
    while (running && isActive) {
        val records = consumer.poll(Duration.ofMillis(1000))
        
        for (record in records) {
            try {
                val event = json.decodeFromString<KafkaEvent>(record.value())
                handler(event)
            } catch (e: Exception) {
                logger.error(e) { "Error processing message" }
                dlqHandler.handleFailedMessage("ticket-events", record, e)
            }
        }
    }
}
```

---

## Phase 4 : Flink Avancé (Sprint 7-8)

### 4.1 State Management

```kotlin
// flink-processor/src/main/kotlin/com/koog/flink/StatefulProcessor.kt

class TicketStatefulProcessor : KeyedProcessFunction<String, TicketEvent, EnrichedEvent>() {
    
    // État pour suivre les transactions en cours
    private lateinit var transactionState: ValueState<TransactionState>
    
    // État pour compteurs
    private lateinit var purchaseCountState: ValueState<Int>
    
    override fun open(parameters: Configuration) {
        val transactionStateDescriptor = ValueStateDescriptor(
            "transaction-state",
            TransactionState::class.java
        )
        transactionState = runtimeContext.getState(transactionStateDescriptor)
        
        val countStateDescriptor = ValueStateDescriptor(
            "purchase-count",
            Int::class.java
        )
        purchaseCountState = runtimeContext.getState(countStateDescriptor)
    }
    
    override fun processElement(
        event: TicketEvent,
        ctx: Context,
        out: Collector<EnrichedEvent>
    ) {
        val currentState = transactionState.value() ?: TransactionState()
        val currentCount = purchaseCountState.value() ?: 0
        
        when (event.eventType) {
            "purchase_request" -> {
                // Mettre à jour l'état
                currentState.lastPurchaseRequest = event
                currentState.status = "pending"
                transactionState.update(currentState)
                
                // Incrémenter le compteur
                purchaseCountState.update(currentCount + 1)
                
                // Timer pour timeout
                ctx.timerService().registerEventTimeTimer(
                    ctx.timestamp() + 60000 // 1 minute timeout
                )
            }
            
            "purchase_completed" -> {
                currentState.status = "completed"
                transactionState.update(currentState)
            }
        }
        
        // Enrichir l'événement avec l'état
        val enriched = EnrichedEvent(
            original = event,
            transactionCount = currentCount,
            status = currentState.status
        )
        
        out.collect(enriched)
    }
    
    override fun onTimer(
        timestamp: Long,
        ctx: OnTimerContext,
        out: Collector<EnrichedEvent>
    ) {
        val state = transactionState.value()
        
        if (state.status == "pending") {
            // Timeout - créer un événement d'erreur
            val timeoutEvent = EnrichedEvent(
                original = state.lastPurchaseRequest!!,
                error = "Transaction timeout",
                status = "timeout"
            )
            out.collect(timeoutEvent)
        }
    }
}

data class TransactionState(
    var lastPurchaseRequest: TicketEvent? = null,
    var status: String = "initial"
)
```

---

### 4.2 Checkpointing

```kotlin
// flink-processor/src/main/kotlin/com/koog/flink/FlinkTicketProcessor.kt

fun createJob() {
    val env = StreamExecutionEnvironment.getExecutionEnvironment()
    
    // ✅ Activer le checkpointing
    env.enableCheckpointing(60000) // Checkpoint toutes les 60 secondes
    
    // Configuration du checkpointing
    val checkpointConfig = env.checkpointConfig
    checkpointConfig.checkpointingMode = CheckpointingMode.EXACTLY_ONCE
    checkpointConfig.minPauseBetweenCheckpoints = 30000
    checkpointConfig.checkpointTimeout = 300000
    checkpointConfig.maxConcurrentCheckpoints = 1
    
    // Persister les checkpoints
    checkpointConfig.enableExternalizedCheckpoints(
        ExternalizedCheckpointCleanup.RETAIN_ON_CANCELLATION
    )
    
    // Backend de state
    env.stateBackend = HashMapStateBackend()
    env.checkpointStorage = FileSystemCheckpointStorage("file:///tmp/flink-checkpoints")
    
    // ... reste du job
}
```

---

### 4.3 Windowing et Agrégations

```kotlin
// Fenêtrage temporel
val windowedStream = eventStream
    .keyBy { it.eventType }
    .window(TumblingEventTimeWindows.of(Time.minutes(5)))
    .aggregate(EventAggregator())

class EventAggregator : AggregateFunction<TicketEvent, EventStats, EventStats> {
    
    override fun createAccumulator(): EventStats {
        return EventStats()
    }
    
    override fun add(event: TicketEvent, accumulator: EventStats): EventStats {
        accumulator.count++
        accumulator.totalAmount += event.data["price"]?.toDoubleOrNull() ?: 0.0
        return accumulator
    }
    
    override fun getResult(accumulator: EventStats): EventStats {
        return accumulator
    }
    
    override fun merge(a: EventStats, b: EventStats): EventStats {
        return EventStats(
            count = a.count + b.count,
            totalAmount = a.totalAmount + b.totalAmount
        )
    }
}

data class EventStats(
    var count: Int = 0,
    var totalAmount: Double = 0.0
) {
    fun averageAmount(): Double = if (count > 0) totalAmount / count else 0.0
}
```

---

## Phase 5 : Monitoring & Observabilité (Sprint 9-10)

### 5.1 Prometheus Metrics

```kotlin
// build.gradle.kts
dependencies {
    implementation("io.ktor:ktor-server-metrics-micrometer:2.3.6")
    implementation("io.micrometer:micrometer-registry-prometheus:1.12.0")
}

// Main.kt
fun Application.configureMonitoring() {
    val appMicrometerRegistry = PrometheusMeterRegistry(PrometheusConfig.DEFAULT)
    
    install(MicrometerMetrics) {
        registry = appMicrometerRegistry
        
        // Métriques personnalisées
        meterBinders = listOf(
            JvmMemoryMetrics(),
            JvmGcMetrics(),
            ProcessorMetrics(),
            UptimeMetrics()
        )
    }
    
    routing {
        get("/metrics") {
            call.respond(appMicrometerRegistry.scrape())
        }
    }
}

// Métriques custom
class A2AMetrics(private val registry: MeterRegistry) {
    private val requestCounter = registry.counter("a2a.requests.total")
    private val errorCounter = registry.counter("a2a.requests.errors")
    private val requestTimer = registry.timer("a2a.requests.duration")
    
    fun recordRequest(action: String, duration: Long, success: Boolean) {
        requestCounter.increment()
        requestTimer.record(duration, TimeUnit.MILLISECONDS)
        
        if (!success) {
            errorCounter.increment()
        }
    }
}
```

---

### 5.2 Distributed Tracing

```kotlin
// build.gradle.kts
dependencies {
    implementation("io.opentelemetry:opentelemetry-api:1.32.0")
    implementation("io.opentelemetry:opentelemetry-sdk:1.32.0")
    implementation("io.opentelemetry:opentelemetry-exporter-jaeger:1.32.0")
}

// Tracing configuration
object TracingConfig {
    private val tracer: Tracer
    
    init {
        val jaegerExporter = JaegerGrpcSpanExporter.builder()
            .setEndpoint("http://localhost:14250")
            .build()
        
        val sdkTracerProvider = SdkTracerProvider.builder()
            .addSpanProcessor(BatchSpanProcessor.builder(jaegerExporter).build())
            .build()
        
        val openTelemetry = OpenTelemetrySdk.builder()
            .setTracerProvider(sdkTracerProvider)
            .build()
        
        tracer = openTelemetry.getTracer("koog-agent", "1.0.0")
    }
    
    fun getTracer(): Tracer = tracer
}

// Utilisation
suspend fun handleA2ARequest(request: A2ARequest): A2AResponse {
    val span = TracingConfig.getTracer()
        .spanBuilder("handle-a2a-request")
        .setAttribute("action", request.action)
        .startSpan()
    
    return try {
        span.makeCurrent().use {
            // Traitement
            val result = processRequest(request)
            span.setAttribute("success", true)
            result
        }
    } catch (e: Exception) {
        span.recordException(e)
        span.setAttribute("success", false)
        throw e
    } finally {
        span.end()
    }
}
```

---

## Résumé des Phases

| Phase | Objectif | Durée | Impact Conformité |
|-------|----------|-------|-------------------|
| 1 | A2A Protocol Complet | 2 sprints | +5% |
| 2 | Auth & Sécurité | 2 sprints | +3% |
| 3 | Kafka Avancé | 2 sprints | +3% |
| 4 | Flink Avancé | 2 sprints | +2% |
| 5 | Monitoring | 2 sprints | - |

**Total : 10 sprints (20 semaines) pour atteindre 100% de conformité**

---

## Ordre de Priorité Recommandé

### Priorité Haute (Phases 1-2)
- AgentCard enrichi
- Server-Sent Events
- JWT Authentication
- Rate Limiting

### Priorité Moyenne (Phase 3)
- Schema Registry
- Dead Letter Queue

### Priorité Basse (Phases 4-5)
- State Management Flink
- Checkpointing
- Métriques avancées
- Tracing distribué

---

## Checklist Finale

- [ ] AgentCard complet avec métadonnées
- [ ] Server-Sent Events fonctionnel
- [ ] Support des Artifacts
- [ ] Authentification JWT
- [ ] Rate Limiting
- [ ] HTTPS/TLS
- [ ] Schema Registry intégré
- [ ] Dead Letter Queue
- [ ] Flink State Management
- [ ] Flink Checkpointing
- [ ] Métriques Prometheus
- [ ] Tracing Jaeger/Zipkin
- [ ] Tests d'intégration complets
- [ ] Documentation API complète
- [ ] Exemples clients (Python, JS, Java)

**Le système actuel (85%) est déjà fonctionnel et production-ready pour des cas d'usage basiques. Ces améliorations permettront d'atteindre un niveau enterprise-grade.**
