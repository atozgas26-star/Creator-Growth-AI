package com.example.data.repository

import com.example.data.model.LiveYouTubeChannelData
import com.example.data.model.YouTubeVideoSummary
import com.example.data.remote.YouTubeAnalyticsApi
import com.example.data.remote.YouTubeDataApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class YouTubeRepository(
    private val dataApi: YouTubeDataApi,
    private val analyticsApi: YouTubeAnalyticsApi
) {
    companion object {
        const val TEST_CHANNEL_HANDLE = "@easydrawingforkids-toddler"
        const val TEST_CHANNEL_URL = "https://youtube.com/@easydrawingforkids-toddler"
        const val TEST_CHANNEL_NAME = "Easy Drawing for Kids – Toddler"
    }

    /**
     * Loads live authorized YouTube channel data using official YouTube Data API v3
     * and YouTube Analytics API v2. Never fabricates missing metrics.
     */
    suspend fun fetchAuthorizedChannelData(
        accessToken: String,
        preferredChannelId: String? = null
    ): Result<LiveYouTubeChannelData> =
        withContext(Dispatchers.IO) {
            try {
                val bearer = "Bearer $accessToken"
                val channelResp = dataApi.getMyChannels(bearerToken = bearer)
                val items = channelResp.items.orEmpty()
                val channel = (if (!preferredChannelId.isNullOrBlank()) {
                    items.firstOrNull { it.id == preferredChannelId }
                } else null) ?: items.firstOrNull()
                    ?: return@withContext Result.failure(IllegalStateException("No YouTube channel found on this Google account."))

                val channelId = channel.id ?: return@withContext Result.failure(IllegalStateException("Channel ID missing."))
                val title = channel.snippet?.title ?: "YouTube Channel"
                val handle = channel.snippet?.customUrl
                val avatarUrl = channel.snippet?.thumbnails?.high?.url
                    ?: channel.snippet?.thumbnails?.medium?.url
                    ?: channel.snippet?.thumbnails?.default?.url
                val subs = channel.statistics?.subscriberCount?.toLongOrNull()
                val totalViews = channel.statistics?.viewCount?.toLongOrNull()
                val videoCount = channel.statistics?.videoCount?.toLongOrNull()
                val madeForKidsChannel = channel.status?.madeForKids ?: false

                // Fetch recent uploaded videos via official playlistItems + videos endpoints
                val uploadsPlaylistId = channel.contentDetails?.relatedPlaylists?.uploads
                val videos = if (!uploadsPlaylistId.isNullOrBlank()) {
                    fetchVideosFromPlaylist(bearer = bearer, playlistId = uploadsPlaylistId, apiKey = null)
                } else emptyList()

                // Fetch YouTube Analytics API v2 metrics (may have reporting delays or partial availability)
                val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                val cal = Calendar.getInstance()
                val endDate = fmt.format(cal.time)

                cal.add(Calendar.DAY_OF_YEAR, -1)
                val oneDayAgo = fmt.format(cal.time)

                val cal7 = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -7) }
                val sevenDaysAgo = fmt.format(cal7.time)

                val cal30 = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -30) }
                val thirtyDaysAgo = fmt.format(cal30.time)

                val cal90 = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -90) }
                val ninetyDaysAgo = fmt.format(cal90.time)

                val cal365 = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -365) }
                val yearAgo = fmt.format(cal365.time)

                val analyticsChannelIds = "channel==$channelId"
                val dailyViews = querySingleMetricLong(bearer, analyticsChannelIds, oneDayAgo, endDate, "views")
                val weeklyViews = querySingleMetricLong(bearer, analyticsChannelIds, sevenDaysAgo, endDate, "views")
                val monthlyReport = queryAnalyticsSummary(bearer, analyticsChannelIds, thirtyDaysAgo, endDate)
                val yearMinutes = querySingleMetricDouble(bearer, analyticsChannelIds, yearAgo, endDate, "estimatedMinutesWatched")
                val watchHours365d = yearMinutes?.let { kotlin.math.round((it / 60.0) * 10.0) / 10.0 }
                val shortsViews90d = querySingleMetricLong(
                    bearer = bearer,
                    channelIds = analyticsChannelIds,
                    startDate = ninetyDaysAgo,
                    endDate = endDate,
                    metric = "views",
                    filters = "creatorContentType==shorts"
                )
                val topTraffic = queryTopTrafficSource(bearer, analyticsChannelIds, thirtyDaysAgo, endDate)

                val shortVideosViews = videos.filter { it.isShort }.sumOf { it.viewCount ?: 0L }
                val totalRecentViews = videos.sumOf { it.viewCount ?: 0L }
                val shortsPct = if (totalRecentViews > 0L) (shortVideosViews * 100.0) / totalRecentViews else null

                val syncTime = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.US).format(Date())

                Result.success(
                    LiveYouTubeChannelData(
                        channelId = channelId,
                        title = title,
                        handle = handle,
                        description = channel.snippet?.description,
                        avatarUrl = avatarUrl,
                        subscriberCount = subs,
                        totalViews = totalViews,
                        videoCount = videoCount,
                        dailyViews = dailyViews,
                        weeklyViews = weeklyViews,
                        monthlyViews = monthlyReport?.first,
                        watchHours365d = watchHours365d,
                        shortsViews90d = shortsViews90d,
                        subscriberDelta30d = monthlyReport?.second,
                        avgRetentionPercent = monthlyReport?.third,
                        longFormViews30d = if (monthlyReport?.first != null && shortsViews90d != null) null else null,
                        shortsPercent = shortsPct,
                        topTrafficSource = topTraffic,
                        videos = videos,
                        madeForKidsChannel = madeForKidsChannel,
                        dataSource = "YouTube Data API v3 + Analytics API v2",
                        reportingPeriod = "$thirtyDaysAgo to $endDate (rolling)",
                        syncedAtText = syncTime
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    /**
     * Loads all available channels for the authorized Google user so they can switch channels.
     */
    suspend fun listAuthorizedChannels(accessToken: String): Result<List<Pair<String, String>>> =
        withContext(Dispatchers.IO) {
            try {
                val resp = dataApi.getMyChannels(bearerToken = "Bearer $accessToken")
                val list = resp.items.orEmpty().mapNotNull { item ->
                    val id = item.id ?: return@mapNotNull null
                    val title = item.snippet?.title ?: id
                    id to title
                }
                Result.success(list)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    /**
     * Discovers public YouTube topics and channels via official YouTube Data API v3 search.
     */
    suspend fun discoverPublicTopics(
        query: String,
        accessToken: String?
    ): Result<List<YouTubeVideoSummary>> = withContext(Dispatchers.IO) {
        if (accessToken.isNullOrBlank()) {
            return@withContext Result.failure(
                IllegalStateException("Connect YouTube OAuth 2.0 to search live public YouTube Data API v3 topics.")
            )
        }
        try {
            val resp = dataApi.searchTopics(
                bearerToken = "Bearer $accessToken",
                query = query
            )
            val list = resp.items.orEmpty().mapNotNull { item ->
                val vid = item.id?.videoId ?: item.id?.channelId ?: return@mapNotNull null
                val title = item.snippet?.title ?: return@mapNotNull null
                YouTubeVideoSummary(
                    videoId = vid,
                    title = title,
                    thumbnailUrl = item.snippet.thumbnails?.medium?.url ?: item.snippet.thumbnails?.default?.url,
                    publishedAt = item.snippet.publishedAt.orEmpty(),
                    viewCount = null,
                    likeCount = null,
                    commentCount = null,
                    durationIso = null,
                    isShort = false,
                    madeForKids = null,
                    source = "YouTube Data API v3 Search"
                )
            }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Dedicated isolated snapshot ONLY for the explicit first testing channel:
     * "Easy Drawing for Kids – Toddler" (https://youtube.com/@easydrawingforkids-toddler),
     * historical baseline dated 14 December 2026:
     * 232 subscribers, 2,803 qualified public watch hours, 511 qualified Shorts views.
     * Never applied to other channels or users.
     */
    fun getDesignatedTestChannelSnapshot(): LiveYouTubeChannelData {
        return LiveYouTubeChannelData(
            channelId = "easydrawingforkids_toddler_test",
            title = TEST_CHANNEL_NAME,
            handle = TEST_CHANNEL_HANDLE,
            description = "Kids drawing and toddler painting tutorials ($TEST_CHANNEL_URL).",
            avatarUrl = null,
            subscriberCount = 232L,
            totalViews = null, // Not in Dec 14 snapshot -> displays NOT AVAILABLE
            videoCount = null,
            dailyViews = null,
            weeklyViews = null,
            monthlyViews = null,
            watchHours365d = 2803.0,
            shortsViews90d = 511L,
            subscriberDelta30d = null,
            avgRetentionPercent = null,
            longFormViews30d = null,
            shortsPercent = null,
            topTrafficSource = null,
            videos = emptyList(),
            madeForKidsChannel = true,
            dataSource = "Test Account Historical Snapshot",
            reportingPeriod = "Snapshot dated 14 December 2026",
            syncedAtText = "14 Dec 2026 (Test Baseline)"
        )
    }

    private suspend fun fetchVideosFromPlaylist(
        bearer: String?,
        playlistId: String,
        apiKey: String?
    ): List<YouTubeVideoSummary> {
        val items = dataApi.getPlaylistItems(bearerToken = bearer, playlistId = playlistId, apiKey = apiKey).items.orEmpty()
        val ids = items.mapNotNull { it.contentDetails?.videoId }.take(15)
        if (ids.isEmpty()) return emptyList()
        val videosResp = dataApi.getVideos(bearerToken = bearer, ids = ids.joinToString(","), apiKey = apiKey)
        return videosResp.items.orEmpty().map { v ->
            val duration = v.contentDetails?.duration.orEmpty()
            val isShort = isIsoDurationShort(duration)
            YouTubeVideoSummary(
                videoId = v.id.orEmpty(),
                title = v.snippet?.title ?: "Untitled Video",
                thumbnailUrl = v.snippet?.thumbnails?.medium?.url ?: v.snippet?.thumbnails?.default?.url,
                publishedAt = v.snippet?.publishedAt?.take(10).orEmpty(),
                viewCount = v.statistics?.viewCount?.toLongOrNull(),
                likeCount = v.statistics?.likeCount?.toLongOrNull(),
                commentCount = v.statistics?.commentCount?.toLongOrNull(),
                durationIso = duration,
                isShort = isShort,
                madeForKids = v.status?.madeForKids,
                source = "YouTube Data API v3"
            )
        }
    }

    private fun isIsoDurationShort(iso: String): Boolean {
        if (!iso.startsWith("PT")) return false
        if (iso.contains("H")) return false
        val mins = Regex("(\\d+)M").find(iso)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
        val secs = Regex("(\\d+)S").find(iso)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
        return (mins * 60 + secs) in 1..62
    }

    private suspend fun querySingleMetricLong(
        bearer: String,
        channelIds: String,
        startDate: String,
        endDate: String,
        metric: String,
        filters: String? = null
    ): Long? = try {
        val resp = analyticsApi.queryReport(
            bearerToken = bearer,
            ids = channelIds,
            startDate = startDate,
            endDate = endDate,
            metrics = metric,
            filters = filters
        )
        (resp.rows?.firstOrNull()?.firstOrNull() as? Number)?.toLong()
    } catch (_: Exception) {
        null
    }

    private suspend fun querySingleMetricDouble(
        bearer: String,
        channelIds: String,
        startDate: String,
        endDate: String,
        metric: String
    ): Double? = try {
        val resp = analyticsApi.queryReport(
            bearerToken = bearer,
            ids = channelIds,
            startDate = startDate,
            endDate = endDate,
            metrics = metric
        )
        (resp.rows?.firstOrNull()?.firstOrNull() as? Number)?.toDouble()
    } catch (_: Exception) {
        null
    }

    private suspend fun queryAnalyticsSummary(
        bearer: String,
        channelIds: String,
        startDate: String,
        endDate: String
    ): Triple<Long?, Long?, Double?>? = try {
        val resp = analyticsApi.queryReport(
            bearerToken = bearer,
            ids = channelIds,
            startDate = startDate,
            endDate = endDate,
            metrics = "views,subscribersGained,subscribersLost,averageViewPercentage"
        )
        val row = resp.rows?.firstOrNull() ?: return null
        val views = (row.getOrNull(0) as? Number)?.toLong()
        val gained = (row.getOrNull(1) as? Number)?.toLong() ?: 0L
        val lost = (row.getOrNull(2) as? Number)?.toLong() ?: 0L
        val avgPct = (row.getOrNull(3) as? Number)?.toDouble()
        Triple(views, gained - lost, avgPct)
    } catch (_: Exception) {
        null
    }

    private suspend fun queryTopTrafficSource(
        bearer: String,
        channelIds: String,
        startDate: String,
        endDate: String
    ): String? = try {
        val resp = analyticsApi.queryReport(
            bearerToken = bearer,
            ids = channelIds,
            startDate = startDate,
            endDate = endDate,
            metrics = "views",
            dimensions = "insightTrafficSourceType",
            sort = "-views",
            maxResults = 1
        )
        resp.rows?.firstOrNull()?.firstOrNull()?.toString()
    } catch (_: Exception) {
        null
    }
}
