package com.example.data.repository

import android.graphics.Bitmap
import android.util.Log
import com.example.core.ChannelCategory
import com.example.data.model.ChannelMetrics
import com.example.data.model.LongFormPlanResult
import com.example.data.model.SeoAssistantResult
import com.example.data.model.ShortsPlanResult
import com.example.data.model.VideoIdeasResult
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json

class AiCreatorRepository {
    companion object {
        private const val TAG = "AiCreatorRepository"
        private const val PRIMARY_MODEL = "gemini-4-hydrogen"
        private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
        private const val IMAGE_MODEL = "gemini-nano-banana-2.1"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L
        private const val IMAGE_TIMEOUT_MS = 60_000L

        private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
        private val TRANSIENT_PHRASES = listOf(
            "unavailable", "overloaded", "high demand", "resource exhausted",
            "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
        )
    }

    private val jsonParser = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    // --- Schemas ---
    private val videoIdeasSchema = Schema.obj(
        properties = mapOf(
            "category" to Schema.string("Channel category"),
            "personalizationNote" to Schema.string("How channel metrics informed these ideas"),
            "ideas" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string("Compelling video title"),
                        "description" to Schema.string("Video description summary"),
                        "targetAudience" to Schema.string("Audience segment"),
                        "videoStructure" to Schema.string("Format & pacing structure"),
                        "introHook" to Schema.string("First 15-second hook"),
                        "scriptOutline" to Schema.string("Concise beat-by-beat outline"),
                        "keywords" to Schema.array(Schema.string()),
                        "hashtags" to Schema.array(Schema.string()),
                        "thumbnailConcept" to Schema.string("Thumbnail visual layout"),
                        "suggestedPlaylist" to Schema.string("Playlist name")
                    )
                ),
                description = "Exactly 10 tailored video ideas"
            )
        )
    )

    private val seoSchema = Schema.obj(
        properties = mapOf(
            "titleSuggestions" to Schema.array(Schema.string(), "5 SEO title suggestions"),
            "seoDescription" to Schema.string("Search-optimized video description"),
            "keywords" to Schema.array(Schema.string(), "Relevant keywords"),
            "hashtags" to Schema.array(Schema.string(), "Hashtags starting with #"),
            "thumbnailText" to Schema.string("Short high-impact thumbnail text (2-4 words)"),
            "playlistSuggestions" to Schema.array(Schema.string()),
            "chapterSuggestions" to Schema.array(Schema.string(), "Timestamped chapters"),
            "searchIntentAnalysis" to Schema.string("Viewer search intent analysis without ranking guarantees")
        )
    )

    private val shortsSchema = Schema.obj(
        properties = mapOf(
            "durationLabel" to Schema.string(),
            "title" to Schema.string(),
            "hook" to Schema.string("Opening 3-second hook"),
            "scenes" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "timeRange" to Schema.string(),
                        "visual" to Schema.string(),
                        "voiceOver" to Schema.string(),
                        "onScreenCaption" to Schema.string()
                    )
                )
            ),
            "fullVoiceOver" to Schema.string(),
            "description" to Schema.string(),
            "hashtags" to Schema.array(Schema.string()),
            "publishingChecklist" to Schema.array(Schema.string())
        )
    )

    private val longFormSchema = Schema.obj(
        properties = mapOf(
            "seoTitles" to Schema.array(Schema.string()),
            "introduction" to Schema.string(),
            "chapters" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "timestamp" to Schema.string(),
                        "heading" to Schema.string(),
                        "sceneSuggestion" to Schema.string(),
                        "scriptSection" to Schema.string()
                    )
                )
            ),
            "educationalNotes" to Schema.string(),
            "voiceOverSummary" to Schema.string(),
            "videoDescription" to Schema.string(),
            "playlistPlan" to Schema.string()
        )
    )

    // --- Lazy Models ---
    private fun textModel(modelName: String, level: ThinkingLevel, schema: Schema? = null, maxTokens: Int = 8192): GenerativeModel {
        val config = generationConfig {
            if (schema != null) {
                responseMimeType = "application/json"
                responseSchema = schema
            }
            maxOutputTokens = maxTokens
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        }
        return Firebase.ai.generativeModel(modelName = modelName, generationConfig = config)
    }

    private val primaryIdeasModel by lazy { textModel(PRIMARY_MODEL, ThinkingLevel.LOW, videoIdeasSchema, 8192) }
    private val fallbackIdeasModel by lazy { textModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, videoIdeasSchema, 8192) }

    private val primarySeoModel by lazy { textModel(PRIMARY_MODEL, ThinkingLevel.LOW, seoSchema, 4096) }
    private val fallbackSeoModel by lazy { textModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, seoSchema, 4096) }

    private val primaryShortsModel by lazy { textModel(PRIMARY_MODEL, ThinkingLevel.LOW, shortsSchema, 4096) }
    private val fallbackShortsModel by lazy { textModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, shortsSchema, 4096) }

    private val primaryLongFormModel by lazy { textModel(PRIMARY_MODEL, ThinkingLevel.LOW, longFormSchema, 8192) }
    private val fallbackLongFormModel by lazy { textModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, longFormSchema, 8192) }

    private val primaryAnalystModel by lazy { textModel(PRIMARY_MODEL, ThinkingLevel.LOW, null, 4096) }
    private val fallbackAnalystModel by lazy { textModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, null, 4096) }

    private val thumbnailImageModel by lazy {
        val config = generationConfig {
            responseModalities = listOf(ResponseModality.IMAGE)
            imageConfig = ImageConfig.builder()
                .setAspectRatio(AspectRatio.LANDSCAPE_16x9)
                .setImageSize(ImageSize.SIZE_1K)
                .build()
        }
        Firebase.ai.generativeModel(modelName = IMAGE_MODEL, generationConfig = config)
    }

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
            Log.w(TAG, "Primary model timed out; failing over to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; failing over to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private suspend fun streamStructuredJson(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        prompt: String
    ): String = runWithFallback(primary, fallback) { model ->
        val buffer = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
            buffer.append(chunk.text.orEmpty())
        }
        buffer.toString()
    }

    suspend fun generateVideoIdeas(
        category: ChannelCategory,
        nicheFocus: String,
        channelMetrics: ChannelMetrics?
    ): VideoIdeasResult {
        val channelContext = if (channelMetrics != null) {
            "Connected channel: '${channelMetrics.channelTitle}', subscribers=${channelMetrics.subscribers}, " +
                "watchHours365d=${channelMetrics.watchHours365d ?: "not available"}, " +
                "shortsViews90d=${channelMetrics.shortsViews90d ?: "not available"}, " +
                "madeForKids=${channelMetrics.madeForKidsChecked}."
        } else {
            "No channel connected yet; tailor for a growing creator in this category."
        }
        val prompt = """
            You are a YouTube creator growth strategist. Generate exactly 10 high-value, genuine, policy-compliant YouTube video ideas for category "${category.label}".
            Creator focus: ${nicheFocus.ifBlank { "General audience growth" }}.
            $channelContext
            Do not promise viral outcomes or clickbait deception. Provide realistic titles, descriptions, audience suggestions, video structure, intro hooks, script outlines, keywords, hashtags, thumbnail concepts, and playlists.
        """.trimIndent()
        val raw = streamStructuredJson(primaryIdeasModel, fallbackIdeasModel, prompt)
        return jsonParser.decodeFromString(VideoIdeasResult.serializer(), raw)
    }

    suspend fun generateSeoAssistant(
        topic: String,
        existingTitle: String,
        category: ChannelCategory,
        targetAudience: String
    ): SeoAssistantResult {
        val prompt = """
            Analyze YouTube search intent and provide an ethical SEO pack for:
            Topic: $topic
            Existing title: ${existingTitle.ifBlank { "None" }}
            Category: ${category.label}
            Target audience: ${targetAudience.ifBlank { "General viewers" }}
            Provide 5 clear title suggestions, SEO description, keywords, hashtags, 2-4 word thumbnail text, playlist suggestions, timestamped chapter ideas, and search intent analysis.
            Never claim guaranteed first-page ranking or guaranteed viral success.
        """.trimIndent()
        val raw = streamStructuredJson(primarySeoModel, fallbackSeoModel, prompt)
        return jsonParser.decodeFromString(SeoAssistantResult.serializer(), raw)
    }

    suspend fun generateShortsPlan(
        topic: String,
        category: ChannelCategory,
        durationSeconds: Int
    ): ShortsPlanResult {
        val prompt = """
            Create a YouTube Shorts production plan (~${durationSeconds}s) for category "${category.label}" on topic: "$topic".
            Include a strong 3-second opening hook, scene-by-scene breakdown with visual/voiceOver/onScreenCaption, full voice-over script, title, description, hashtags, and publishing checklist.
            Keep all content authentic and compliant with YouTube policies.
        """.trimIndent()
        val raw = streamStructuredJson(primaryShortsModel, fallbackShortsModel, prompt)
        return jsonParser.decodeFromString(ShortsPlanResult.serializer(), raw)
    }

    suspend fun generateLongFormPlan(
        topic: String,
        category: ChannelCategory,
        targetLengthMinutes: Int
    ): LongFormPlanResult {
        val prompt = """
            Create a comprehensive Long-Form YouTube video plan (~$targetLengthMinutes minutes) for category "${category.label}" on topic: "$topic".
            Include SEO title options, engaging introduction, structured chapters with timestamps/scene suggestions/script sections, educational value notes, voice-over summary, full video description, and playlist plan.
        """.trimIndent()
        val raw = streamStructuredJson(primaryLongFormModel, fallbackLongFormModel, prompt)
        return jsonParser.decodeFromString(LongFormPlanResult.serializer(), raw)
    }

    fun streamChannelAnalysis(
        metrics: ChannelMetrics?,
        videoSummariesText: String,
        category: ChannelCategory
    ): Flow<String> = flow {
        val metricsInfo = if (metrics != null) {
            """
            Channel: ${metrics.channelTitle} (${metrics.channelHandle ?: "no handle"})
            Data Source: ${metrics.dataSource} | Period: ${metrics.reportingPeriod}
            Subscribers: ${metrics.subscribers}
            30d Subscriber Delta: ${metrics.subscriberDelta30d ?: "NOT AVAILABLE"}
            Daily Views: ${metrics.dailyViews ?: "NOT AVAILABLE"}
            Weekly Views: ${metrics.weeklyViews ?: "NOT AVAILABLE"}
            Monthly Views: ${metrics.monthlyViews ?: "NOT AVAILABLE"}
            Watch Hours (365d): ${metrics.watchHours365d ?: "NOT AVAILABLE"}
            Shorts Views (90d): ${metrics.shortsViews90d ?: "NOT AVAILABLE"}
            Avg Retention %: ${metrics.avgRetentionPercent ?: "NOT AVAILABLE"}
            Made for Kids: ${metrics.madeForKidsChecked}
            """.trimIndent()
        } else {
            "No channel connected yet."
        }
        val prompt = """
            You are an expert YouTube Channel Analyst. Base your analysis strictly on the real metrics provided below—never invent numbers for metrics marked NOT AVAILABLE.
            Selected Category: ${category.label}
            $metricsInfo
            Recent Videos Data:
            ${videoSummariesText.ifBlank { "No individual video list retrieved yet." }}

            Provide:
            1. Executive Summary of current channel momentum
            2. Content Format & Category Performance insights
            3. Retention, Traffic & Consistency observations (noting any unavailable metrics transparently)
            4. 5 Concrete Actionable Recommendations for organic growth
            5. Monetization Readiness next steps (remembering final approval is determined by YouTube).
        """.trimIndent()

        val result = runWithFallback(primaryAnalystModel, fallbackAnalystModel) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buf.append(delta)
                }
            }
            buf.toString()
        }
        emit(result)
    }

    suspend fun generateThumbnailImage(
        conceptPrompt: String,
        stylePreset: String,
        referenceBitmap: Bitmap? = null
    ): Bitmap {
        val fullPrompt = "YouTube video thumbnail (16:9 widescreen composition), style: $stylePreset. " +
            "Subject: $conceptPrompt. High contrast, crisp focal point, clean negative space for title text, " +
            "family-friendly, non-deceptive, no watermarks, no embedded gibberish text."

        return withTimeout(IMAGE_TIMEOUT_MS) {
            val response = if (referenceBitmap != null) {
                thumbnailImageModel.generateContent(
                    content {
                        image(referenceBitmap)
                        text("Transform and enhance this artwork into a high-impact 16:9 YouTube thumbnail. $fullPrompt")
                    }
                )
            } else {
                thumbnailImageModel.generateContent(fullPrompt)
            }
            val imagePart = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
            imagePart?.image ?: throw IllegalStateException("The image model returned no image output.")
        }
    }
}
