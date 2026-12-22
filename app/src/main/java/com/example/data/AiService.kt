package com.example.data

import android.util.Log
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

private const val AI_TAG = "QurilishAi"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

data class ExtractedHouseParams(
    val totalAreaM2: Double? = null,
    val netWallAreaM2: Double? = null,
    val wallHeightM: Double? = null,
    val floors: Int? = null,
    val brickThickness: String? = null,
    val concreteVolumeM3: Double? = null,
    val region: String? = null,
    val missingFields: List<String> = emptyList(),
    val notes: String = ""
)

class QurilishAiService {

    private val extractSchema = Schema.obj(
        properties = mapOf(
            "totalAreaM2" to Schema.double("Total house floor area in square meters if stated", nullable = true),
            "netWallAreaM2" to Schema.double("Net wall area in square meters if explicitly stated", nullable = true),
            "wallHeightM" to Schema.double("Wall height in meters if explicitly stated", nullable = true),
            "floors" to Schema.integer("Number of floors if explicitly stated", nullable = true),
            "brickThickness" to Schema.string("Brick wall thickness: 1, 1.5, or 2 if stated", nullable = true),
            "concreteVolumeM3" to Schema.double("Foundation concrete volume in cubic meters if stated", nullable = true),
            "region" to Schema.string("Region or city in Uzbekistan if stated", nullable = true),
            "missingFields" to Schema.array(
                items = Schema.string(),
                description = "List of required estimator inputs that were not specified in the user text"
            ),
            "notes" to Schema.string("Brief clarification note without any prices, quantities, or norms")
        )
    )

    private val extractorSystemInstruction = content {
        text(
            "You are a strict construction parameter extractor for Qurilish Smeta (Uzbekistan). " +
                "Extract ONLY numeric dimensions and attributes explicitly written by the user in Uzbek, Russian, or English. " +
                "Return null for every field not stated. NEVER invent, guess, or compute material quantities (bricks, cement, sand, gravel), " +
                "NEVER output norms, and NEVER output any market prices or labour rates."
        )
    }

    private fun buildExtractorModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = extractorSystemInstruction,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = extractSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private val primaryExtractor by lazy { buildExtractorModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val fallbackExtractor by lazy { buildExtractorModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

    private val assistantSystemInstruction = content {
        text(
            "You are the Qurilish Smeta AI Assistant (Senior Construction Estimator / Smetachi for Uzbekistan). " +
                "Respond concisely in the user's language (default Uzbek Latin if unclear). " +
                "STRICT NON-NEGOTIABLE RULES:\n" +
                "1. Always show exact formulas when explaining calculations (N1=150 pcs/m² for 1.5-brick wall, N2=0.03 m³/m² under review, " +
                "N3=350 kg cement/m³ M300, N4=0.55 m³ sand/m³, N5=0.85 m³ gravel/m³, N6=+5% waste k_w=1.05).\n" +
                "2. NEVER invent, guess, or state any current market price, labour rate, or delivery cost from memory. " +
                "Always tag unknown prices as [CHECK] and suggest requesting a dated supplier quote (RFQ) in the Marketplace.\n" +
                "3. Clearly explain [CHECK] (missing/expired price), [VERIFY] (assumption to confirm like 50 kg bag, pallet size, truck volume, KMK seismic zone), " +
                "and [NORM NEEDED] (missing construction norm).\n" +
                "4. Remind users that N2 mortar norm (0.03 m³/m²) is under review because a 380 mm wall at ~25% mortar is roughly 0.095 m³/m²."
        )
    }

    private fun buildAssistantModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = assistantSystemInstruction,
            generationConfig = generationConfig {
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private val primaryAssistant by lazy { buildAssistantModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val fallbackAssistant by lazy { buildAssistantModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(AI_TAG, "Primary model timed out; failing over to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(AI_TAG, "Primary model hit transient error; failing over to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun extractParameters(description: String): Result<ExtractedHouseParams> {
        if (description.isBlank()) {
            return Result.failure(IllegalArgumentException("Please describe your house dimensions first."))
        }
        return try {
            val jsonStr = runWithFallback(primaryExtractor, fallbackExtractor) { model ->
                val sb = StringBuilder()
                model.generateContentStream(description).collect { chunk ->
                    chunk.text?.let { sb.append(it) }
                }
                sb.toString()
            }
            if (jsonStr.isBlank()) {
                return Result.failure(IllegalStateException("AI returned an empty response."))
            }
            val obj = JSONObject(jsonStr)
            fun optDoubleNullable(key: String): Double? =
                if (obj.has(key) && !obj.isNull(key)) obj.optDouble(key).takeIf { !it.isNaN() } else null

            val missingArr = obj.optJSONArray("missingFields")
            val missing = if (missingArr != null) {
                (0 until missingArr.length()).map { missingArr.optString(it) }.filter { it.isNotBlank() }
            } else emptyList()

            Result.success(
                ExtractedHouseParams(
                    totalAreaM2 = optDoubleNullable("totalAreaM2"),
                    netWallAreaM2 = optDoubleNullable("netWallAreaM2"),
                    wallHeightM = optDoubleNullable("wallHeightM"),
                    floors = if (obj.has("floors") && !obj.isNull("floors")) obj.optInt("floors") else null,
                    brickThickness = if (obj.has("brickThickness") && !obj.isNull("brickThickness")) obj.optString("brickThickness") else null,
                    concreteVolumeM3 = optDoubleNullable("concreteVolumeM3"),
                    region = if (obj.has("region") && !obj.isNull("region")) obj.optString("region") else null,
                    missingFields = missing,
                    notes = obj.optString("notes", "")
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(AI_TAG, "Parameter extraction timed out", e)
            Result.failure(Exception("AI request timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AI_TAG, "Parameter extraction failed", e)
            Result.failure(e)
        }
    }

    suspend fun chatStream(
        history: List<Content>,
        userMessage: String,
        onDelta: (String) -> Unit
    ): Result<String> {
        if (userMessage.isBlank()) {
            return Result.failure(IllegalArgumentException("Message cannot be empty."))
        }
        return try {
            val reply = runWithFallback(primaryAssistant, fallbackAssistant) { model ->
                val chat = model.startChat(history = history)
                val sb = StringBuilder()
                chat.sendMessageStream(userMessage).collect { chunk ->
                    val d = chunk.text
                    if (!d.isNullOrEmpty()) {
                        sb.append(d)
                        onDelta(sb.toString())
                    }
                }
                sb.toString()
            }
            if (reply.isBlank()) {
                Result.failure(IllegalStateException("AI returned an empty response."))
            } else {
                Result.success(reply)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(AI_TAG, "Assistant stream timed out", e)
            Result.failure(Exception("AI assistant timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AI_TAG, "Assistant stream failed", e)
            Result.failure(e)
        }
    }
}
