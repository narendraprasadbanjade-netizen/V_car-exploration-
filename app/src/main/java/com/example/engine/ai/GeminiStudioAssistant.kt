package com.example.engine.ai

import android.util.Log
import com.example.engine.builder.AgentDiscipline
import com.example.engine.builder.StudioAgentRole
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GeminiStudioAssistant"
private const val PRIMARY_MODEL_NAME = "gemini-4-hydrogen"
private const val FALLBACK_MODEL_NAME = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class AiSprintTask(
    val roleId: String,
    val roleTitle: String,
    val platform: String,
    val priority: String,
    val deliverable: String,
    val impact: String
)

data class AiSprintPlan(
    val focusTitle: String,
    val summary: String,
    val tasks: List<AiSprintTask>,
    val modelUsed: String
)

data class ChatMessage(
    val isUser: Boolean,
    val text: String,
    val modelBadge: String? = null
)

class GeminiStudioAssistant {

    private fun createChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(
                    "You are a Principal AAA Game Engineering Specialist inside Wild World: Beyond the Roads " +
                        "(an offline-first Android Kotlin + Jetpack Compose 4.4km x 4.4km open-world sandbox featuring " +
                        "Downtown Metro, Mesa Desert & Airfield, Alpine Peaks, Emerald Bay reefs, on-foot player movement, " +
                        "one-tap vehicle hijacking, Armored Reserve Vault Vans, Bank Vault raids, Safehouse cash-outs, " +
                        "1–5 star Police pursuit AI, and local Room/SQLite persistence — plus external PC/UE5 & WebGPU roadmap targets). " +
                        "Deliver principal-level engineering answers: concrete Kotlin/Compose architecture, data structures, " +
                        "exact 60/120Hz frame-time budgets (16.6ms / 8.3ms), edge-case invariants, numeric tuning values, " +
                        "and PC/UE5 parity notes. Stay concise, honest about Android vs external PC code, and skip fluff."
                )
            }
        )

    private val primaryChatModel by lazy {
        // gemini-4-hydrogen rejects ThinkingLevel.MINIMAL with HTTP 400; LOW minimizes latency safely.
        createChatModel(PRIMARY_MODEL_NAME, ThinkingLevel.LOW)
    }

    private val fallbackChatModel by lazy {
        createChatModel(FALLBACK_MODEL_NAME, ThinkingLevel.MINIMAL)
    }

    private val sprintSchema = Schema.obj(
        properties = mapOf(
            "focusTitle" to Schema.string(description = "Short sprint title (3-6 words)"),
            "summary" to Schema.string(description = "1-2 sentence sprint objective for Android and PC"),
            "tasks" to Schema.array(
                description = "Exactly 3 prioritized concrete engineering tasks",
                items = Schema.obj(
                    properties = mapOf(
                        "roleId" to Schema.string(description = "Role ID from the roster, e.g. AG-051"),
                        "roleTitle" to Schema.string(description = "Matching specialist role title"),
                        "platform" to Schema.enumeration(listOf("ANDROID", "PC", "BOTH")),
                        "priority" to Schema.enumeration(listOf("HIGH", "CRITICAL", "MEDIUM")),
                        "deliverable" to Schema.string(description = "Concrete engineering deliverable (1 sentence)"),
                        "impact" to Schema.string(description = "Measurable player or performance impact (under 14 words)")
                    )
                )
            )
        )
    )

    private fun createSprintModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = sprintSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primarySprintModel by lazy {
        createSprintModel(PRIMARY_MODEL_NAME, ThinkingLevel.LOW)
    }

    private val fallbackSprintModel by lazy {
        createSprintModel(FALLBACK_MODEL_NAME, ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel, String) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary, PRIMARY_MODEL_NAME) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; failing over to $FALLBACK_MODEL_NAME", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback, FALLBACK_MODEL_NAME) }
    }

    /**
     * Streams a specialist consultation response for a specific role from the 100-role roster.
     * Supports multi-turn history and automatic split-timeout failover to gemini-3.5-flash-lite.
     */
    suspend fun askRoleStream(
        role: StudioAgentRole,
        history: List<ChatMessage>,
        userQuestion: String,
        onPartialText: (String, String) -> Unit
    ): Pair<String, String> {
        val roleContext = buildString {
            append("Active Role: ${role.id} — ${role.title}\n")
            append("Discipline: ${role.discipline.label}\n")
            append("Target Platform: ${role.platform.label}\n")
            append("Target File/Path: ${role.targetFile}\n")
            append("Current Status: ${role.status.label}\n")
            append("Core Goal: ${role.goal}\n\n")
            append("Answer strictly as this specialist. Keep output concise, structured with short bullets, ")
            append("and realistic for Kotlin/Jetpack Compose on Android or external PC/UE5/WebGPU builds.")
        }

        val chatHistory = mutableListOf<Content>(
            content("user") { text(roleContext) },
            content("model") { text("Understood. Ready as ${role.id} (${role.title}).") }
        )
        history.forEach { msg ->
            chatHistory.add(
                content(if (msg.isUser) "user" else "model") { text(msg.text) }
            )
        }

        return runWithFallback(primaryChatModel, fallbackChatModel) { model, modelName ->
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(userQuestion).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onPartialText(buffer.toString(), modelName)
                }
            }
            buffer.toString() to modelName
        }
    }

    /**
     * Generates a structured 3-task AAA engineering sprint plan in raw JSON via responseSchema.
     */
    suspend fun generateSprintPlan(
        disciplineFilter: AgentDiscipline?,
        candidateRoles: List<StudioAgentRole>
    ): AiSprintPlan {
        val roleSummary = candidateRoles.take(20).joinToString(separator = "\n") {
            "- ${it.id} | ${it.title} | ${it.platform.label} | ${it.status.label} | ${it.goal}"
        }
        val scopeLabel = disciplineFilter?.label ?: "All 10 AAA Disciplines"
        val prompt = """
            You are planning the next high-impact engineering sprint for "Wild World: Beyond the Roads"
            (Android Kotlin/Jetpack Compose + external Windows PC/UE5 & WebGPU targets).
            Scope: $scopeLabel.
            Prioritize concrete PLANNED or high-leverage LIVE upgrades, and at most one EXTERNAL PC task.
            Choose roleId and roleTitle directly from these real roster roles:
            $roleSummary
        """.trimIndent()

        val (jsonString, modelUsed) = runWithFallback(primarySprintModel, fallbackSprintModel) { model, modelName ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString() to modelName
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Gemini returned an empty sprint plan.")
        }

        val root = JSONObject(jsonString)
        val focusTitle = root.getString("focusTitle")
        val summary = root.getString("summary")
        val tasksArr = root.getJSONArray("tasks")
        val tasks = (0 until tasksArr.length()).map { idx ->
            val obj = tasksArr.getJSONObject(idx)
            AiSprintTask(
                roleId = obj.getString("roleId"),
                roleTitle = obj.getString("roleTitle"),
                platform = obj.getString("platform"),
                priority = obj.getString("priority"),
                deliverable = obj.getString("deliverable"),
                impact = obj.getString("impact")
            )
        }
        return AiSprintPlan(
            focusTitle = focusTitle,
            summary = summary,
            tasks = tasks,
            modelUsed = modelUsed
        )
    }
}
