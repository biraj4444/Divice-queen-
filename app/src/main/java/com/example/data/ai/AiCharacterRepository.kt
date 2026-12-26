package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.AccessoryType
import com.example.data.model.AiCharacterBlueprint
import com.example.data.model.ModelArchetype
import com.example.data.model.MotionMode
import com.example.data.model.PropType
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

private const val TAG = "FirebaseAiRepo"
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

interface AiCharacterRepository {
    val isLiveAiConnected: Boolean
    val statusNotice: String

    suspend fun generateCharacterBlueprint(userPrompt: String): AiCharacterBlueprint
    suspend fun analyzeImageForCharacter(bitmap: Bitmap, userHint: String = ""): AiCharacterBlueprint
}

/**
 * Live Gemini repository powered by Firebase AI Logic (`Firebase.ai`) and App Check.
 * Uses `gemini-4-hydrogen` (ThinkingLevel.LOW) with automatic failover to
 * `gemini-3.5-flash-lite` (ThinkingLevel.MINIMAL) on transient availability errors.
 */
class FirebaseAiCharacterRepository : AiCharacterRepository {
    override val isLiveAiConnected: Boolean = true
    override val statusNotice: String =
        "Powered by Gemini via Firebase AI Logic (online). Offline 3D & sticker tools always work without internet."

    private val blueprintSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Catchy short character name (2-3 words)"),
            "concept" to Schema.string(description = "Fun 1-2 sentence description of the live character and its moment behavior"),
            "archetype" to Schema.enumeration(
                values = ModelArchetype.entries.map { it.name },
                description = "Best matching 3D/cartoon body model"
            ),
            "motionMode" to Schema.enumeration(
                values = MotionMode.entries.map { it.name },
                description = "Best live animation action"
            ),
            "accessory" to Schema.enumeration(
                values = AccessoryType.entries.map { it.name },
                description = "Best headgear accessory"
            ),
            "prop" to Schema.enumeration(
                values = PropType.entries.map { it.name },
                description = "Best companion prop"
            ),
            "primaryHex" to Schema.string(description = "Vibrant hex color like #C8FF3E"),
            "secondaryHex" to Schema.string(description = "Contrasting hex color like #38E8FF"),
            "accentHex" to Schema.string(description = "Pop accent hex color like #FF4D8D"),
            "stickerPromptTip" to Schema.string(description = "One concise tip for customizing this sticker or 3D rig in Studio")
        )
    )

    private val systemPrompt = content {
        text(
            "You are the character designer inside Device Queen, an Android live screen character & sticker studio. " +
                "Design playful, expressive, neon-arcade friendly live screen characters that run, play football, hover, dance, or perch on home/lock screens. " +
                "Always output vivid hex colors (#RRGGBB) with strong contrast against dark obsidian backgrounds."
        )
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = blueprintSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    // Lazily initialized so Firebase.ai is never evaluated eagerly at startup
    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
        )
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
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient failure; falling back to flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    private suspend fun streamBlueprint(prompt: Content): AiCharacterBlueprint {
        val jsonText = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }
        if (jsonText.isBlank()) {
            throw IllegalStateException("Gemini returned an empty response.")
        }
        return parseBlueprintJson(jsonText)
    }

    override suspend fun generateCharacterBlueprint(userPrompt: String): AiCharacterBlueprint {
        val prompt = content {
            text("Create a fun live character blueprint for this user idea: \"$userPrompt\".")
        }
        return streamBlueprint(prompt)
    }

    override suspend fun analyzeImageForCharacter(bitmap: Bitmap, userHint: String): AiCharacterBlueprint {
        val prompt = content {
            image(bitmap)
            text(
                "Analyze this image and design a matching live Android home-screen character/sticker configuration. " +
                    "Match its dominant colors into primaryHex/secondaryHex/accentHex and pick the most playful fitting motion, accessory, and prop. " +
                    if (userHint.isNotBlank()) "User preference: $userHint" else ""
            )
        }
        return streamBlueprint(prompt)
    }

    private fun parseBlueprintJson(rawJson: String): AiCharacterBlueprint {
        val obj = JSONObject(rawJson)
        val archetype = runCatching { ModelArchetype.valueOf(obj.getString("archetype")) }
            .getOrDefault(ModelArchetype.STRIKER)
        val motion = runCatching { MotionMode.valueOf(obj.getString("motionMode")) }
            .getOrDefault(MotionMode.FOOTBALL)
        val accessory = runCatching { AccessoryType.valueOf(obj.getString("accessory")) }
            .getOrDefault(AccessoryType.CROWN)
        val prop = runCatching { PropType.valueOf(obj.getString("prop")) }
            .getOrDefault(PropType.SOCCER_BALL)

        return AiCharacterBlueprint(
            title = obj.getString("title").trim(),
            concept = obj.getString("concept").trim(),
            suggestedArchetype = archetype,
            suggestedMotion = motion,
            suggestedAccessory = accessory,
            suggestedProp = prop,
            primaryHex = sanitizeHex(obj.optString("primaryHex"), "#C8FF3E"),
            secondaryHex = sanitizeHex(obj.optString("secondaryHex"), "#38E8FF"),
            accentHex = sanitizeHex(obj.optString("accentHex"), "#FF4D8D"),
            stickerPromptTip = obj.optString("stickerPromptTip", "Customize outline & filter in Studio!").trim(),
            isPlaceholder = false
        )
    }

    private fun sanitizeHex(raw: String, fallback: String): String {
        val trimmed = raw.trim()
        return if (Regex("^#[0-9A-Fa-f]{6}$").matches(trimmed)) trimmed.uppercase() else fallback
    }
}
