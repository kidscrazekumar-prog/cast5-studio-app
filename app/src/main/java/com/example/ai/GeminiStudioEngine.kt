package com.example.ai

import android.util.Log
import androidx.compose.runtime.Immutable
import com.example.data.local.AppLanguage
import com.example.data.model.YouTubeChannel
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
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

private const val TAG = "GeminiStudioEngine"
const val PRIMARY_TIMEOUT_MS = 25_000L
const val FALLBACK_TIMEOUT_MS = 35_000L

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

fun isTransientAiFailure(e: Exception): Boolean {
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

suspend fun <T> runWithAiFallback(
    primary: GenerativeModel,
    fallback: GenerativeModel,
    block: suspend (GenerativeModel) -> T
): T {
    try {
        return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
    } catch (e: TimeoutCancellationException) {
        currentCoroutineContext().ensureActive()
        Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        if (!isTransientAiFailure(e)) {
            throw e
        }
        Log.w(TAG, "Primary model hit transient error; falling back", e)
    }
    return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
}

@Immutable
data class RankedChannelFit(
    val slotIndex: Int,
    val channelTitle: String,
    val fitScore: Int,
    val shouldUpload: Boolean,
    val reason: String
)

@Immutable
data class PreFlightEvaluation(
    val overallScore: Int,
    val hookScore: Int,
    val seoScore: Int,
    val titleHookStrong: Boolean,
    val seoTagsReady: Boolean,
    val readyToBroadcast: Boolean,
    val recommendedPrivacy: String,
    val improvedTitle: String,
    val thumbnailHookText: String = "",
    val suggestedTags: List<String>,
    val rankedChannels: List<RankedChannelFit>,
    val summaryNote: String
)

class PreFlightDecisionService {

    private val preFlightSchema = Schema.obj(
        properties = mapOf(
            "overallScore" to Schema.integer(description = "Overall publish readiness score from 0 to 100"),
            "hookScore" to Schema.integer(description = "Title hook and click-through potential score 0 to 100"),
            "seoScore" to Schema.integer(description = "Description and tags search discoverability score 0 to 100"),
            "titleHookStrong" to Schema.boolean(description = "True if title is clear, engaging, and well-structured"),
            "seoTagsReady" to Schema.boolean(description = "True if description and tags provide enough discovery context"),
            "readyToBroadcast" to Schema.boolean(description = "True if video metadata is ready to broadcast to channels"),
            "recommendedPrivacy" to Schema.enumeration(
                values = listOf("public", "unlisted", "private"),
                description = "Recommended initial visibility status"
            ),
            "improvedTitle" to Schema.string(description = "An improved high-CTR YouTube title under 100 characters"),
            "thumbnailHookText" to Schema.string(description = "Short 2 to 5 word bold text hook idea for the thumbnail cover"),
            "suggestedTags" to Schema.array(
                items = Schema.string(),
                description = "5 to 8 relevant YouTube discovery tags"
            ),
            "rankedChannels" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "slotIndex" to Schema.integer(description = "Slot number 1 to 5"),
                        "channelTitle" to Schema.string(description = "Exact channel title"),
                        "fitScore" to Schema.integer(description = "Audience fit score 0 to 100"),
                        "shouldUpload" to Schema.boolean(description = "Whether this channel should receive the upload"),
                        "reason" to Schema.string(description = "Concise 1-line rationale")
                    )
                ),
                description = "Connected channels sorted from highest fitScore to lowest"
            ),
            "summaryNote" to Schema.string(description = "Brief 1-2 sentence verdict and next-step tip")
        )
    )

    private val sharedInstruction = content {
        text(
            "You are a calibrated YouTube publishing evaluator for a multi-channel creator studio. " +
                "Score the video draft fairly using a 0-100 rubric, perform strict Yes/No readiness checks, " +
                "suggest a sharper title and SEO tags, and sort the provided channels from highest to lowest audience fit. " +
                "Respond in the same language requested by the prompt."
        )
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = preFlightSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = sharedInstruction
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = sharedInstruction
        )
    }

    suspend fun evaluateDraft(
        title: String,
        description: String,
        tagsCsv: String,
        currentPrivacy: String,
        channels: List<YouTubeChannel>,
        language: AppLanguage
    ): PreFlightEvaluation {
        val langInstruction = if (language == AppLanguage.HINDI) {
            "Write summaryNote and channel reasons in natural Hindi (Devanagari). Keep tags in practical YouTube search terms."
        } else {
            "Write summaryNote and channel reasons in concise English."
        }
        val channelsBlock = if (channels.isEmpty()) {
            "No channels linked yet."
        } else {
            channels.joinToString("\n") { ch ->
                "- Slot ${ch.slotIndex}: ${ch.title} (${ch.handle}), subscribers=${ch.subscriberCount}, enabled=${ch.isEnabledForUpload}"
            }
        }

        val prompt = """
            Evaluate this YouTube video upload draft and sort target channels by fit:
            Title: ${title.ifBlank { "(empty)" }}
            Description: ${description.ifBlank { "(empty)" }}
            Tags: ${tagsCsv.ifBlank { "(empty)" }}
            Current Privacy: $currentPrivacy
            Connected Channels:
            $channelsBlock

            $langInstruction
        """.trimIndent()

        val rawJson = runWithAiFallback(primaryModel, fallbackModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("AI evaluator returned an empty response.")
        }

        val json = JSONObject(rawJson)
        val tagsArray = json.optJSONArray("suggestedTags")
        val suggestedTags = buildList {
            if (tagsArray != null) {
                for (i in 0 until tagsArray.length()) {
                    val tag = tagsArray.optString(i).trim()
                    if (tag.isNotEmpty()) add(tag)
                }
            }
        }

        val rankedArray = json.optJSONArray("rankedChannels")
        val rankedChannels = buildList {
            if (rankedArray != null) {
                for (i in 0 until rankedArray.length()) {
                    val obj = rankedArray.optJSONObject(i) ?: continue
                    add(
                        RankedChannelFit(
                            slotIndex = obj.optInt("slotIndex", i + 1),
                            channelTitle = obj.optString("channelTitle", "Channel"),
                            fitScore = obj.optInt("fitScore", 75).coerceIn(0, 100),
                            shouldUpload = obj.optBoolean("shouldUpload", true),
                            reason = obj.optString("reason", "")
                        )
                    )
                }
            }
        }.sortedByDescending { it.fitScore }

        return PreFlightEvaluation(
            overallScore = json.optInt("overallScore", 0).coerceIn(0, 100),
            hookScore = json.optInt("hookScore", 0).coerceIn(0, 100),
            seoScore = json.optInt("seoScore", 0).coerceIn(0, 100),
            titleHookStrong = json.optBoolean("titleHookStrong", false),
            seoTagsReady = json.optBoolean("seoTagsReady", false),
            readyToBroadcast = json.optBoolean("readyToBroadcast", false),
            recommendedPrivacy = json.optString("recommendedPrivacy", currentPrivacy),
            improvedTitle = json.optString("improvedTitle", title).take(100),
            thumbnailHookText = json.optString("thumbnailHookText", "").take(60),
            suggestedTags = suggestedTags,
            rankedChannels = rankedChannels,
            summaryNote = json.optString("summaryNote", "")
        )
    }
}
