package com.example.data.remote

import com.squareup.moshi.JsonClass
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class YtChannelListResponse(
    val items: List<YtChannelItem>? = null
)

@JsonClass(generateAdapter = true)
data class YtChannelItem(
    val id: String? = null,
    val snippet: YtChannelSnippet? = null,
    val statistics: YtChannelStatistics? = null,
    val contentDetails: YtChannelContentDetails? = null,
    val status: YtChannelStatus? = null
)

@JsonClass(generateAdapter = true)
data class YtChannelSnippet(
    val title: String? = null,
    val description: String? = null,
    val customUrl: String? = null,
    val thumbnails: YtThumbnails? = null
)

@JsonClass(generateAdapter = true)
data class YtThumbnails(
    val default: YtThumbnailInfo? = null,
    val medium: YtThumbnailInfo? = null,
    val high: YtThumbnailInfo? = null
)

@JsonClass(generateAdapter = true)
data class YtThumbnailInfo(
    val url: String? = null
)

@JsonClass(generateAdapter = true)
data class YtChannelStatistics(
    val viewCount: String? = null,
    val subscriberCount: String? = null,
    val hiddenSubscriberCount: Boolean? = null,
    val videoCount: String? = null
)

@JsonClass(generateAdapter = true)
data class YtChannelContentDetails(
    val relatedPlaylists: YtRelatedPlaylists? = null
)

@JsonClass(generateAdapter = true)
data class YtRelatedPlaylists(
    val uploads: String? = null
)

@JsonClass(generateAdapter = true)
data class YtChannelStatus(
    val madeForKids: Boolean? = null
)

@JsonClass(generateAdapter = true)
data class YtPlaylistItemsResponse(
    val items: List<YtPlaylistItem>? = null
)

@JsonClass(generateAdapter = true)
data class YtPlaylistItem(
    val contentDetails: YtPlaylistItemContentDetails? = null
)

@JsonClass(generateAdapter = true)
data class YtPlaylistItemContentDetails(
    val videoId: String? = null
)

@JsonClass(generateAdapter = true)
data class YtVideosResponse(
    val items: List<YtVideoItem>? = null
)

@JsonClass(generateAdapter = true)
data class YtVideoItem(
    val id: String? = null,
    val snippet: YtVideoSnippet? = null,
    val statistics: YtVideoStatistics? = null,
    val contentDetails: YtVideoContentDetails? = null,
    val status: YtVideoStatus? = null
)

@JsonClass(generateAdapter = true)
data class YtVideoSnippet(
    val title: String? = null,
    val publishedAt: String? = null,
    val channelTitle: String? = null,
    val thumbnails: YtThumbnails? = null
)

@JsonClass(generateAdapter = true)
data class YtVideoStatistics(
    val viewCount: String? = null,
    val likeCount: String? = null,
    val commentCount: String? = null
)

@JsonClass(generateAdapter = true)
data class YtVideoContentDetails(
    val duration: String? = null
)

@JsonClass(generateAdapter = true)
data class YtVideoStatus(
    val madeForKids: Boolean? = null
)

@JsonClass(generateAdapter = true)
data class YtSearchResponse(
    val items: List<YtSearchItem>? = null
)

@JsonClass(generateAdapter = true)
data class YtSearchItem(
    val id: YtSearchId? = null,
    val snippet: YtVideoSnippet? = null
)

@JsonClass(generateAdapter = true)
data class YtSearchId(
    val videoId: String? = null,
    val channelId: String? = null
)

@JsonClass(generateAdapter = true)
data class YtAnalyticsResponse(
    val columnHeaders: List<YtAnalyticsHeader>? = null,
    val rows: List<List<Any>>? = null
)

@JsonClass(generateAdapter = true)
data class YtAnalyticsHeader(
    val name: String? = null,
    val columnType: String? = null,
    val dataType: String? = null
)

interface YouTubeDataApi {
    @GET("youtube/v3/channels")
    suspend fun getMyChannels(
        @Header("Authorization") bearerToken: String,
        @Query("part") part: String = "snippet,statistics,contentDetails,status",
        @Query("mine") mine: Boolean = true,
        @Query("maxResults") maxResults: Int = 50
    ): YtChannelListResponse

    @GET("youtube/v3/channels")
    suspend fun getChannelByHandle(
        @Header("Authorization") bearerToken: String? = null,
        @Query("part") part: String = "snippet,statistics,contentDetails,status",
        @Query("forHandle") forHandle: String,
        @Query("key") apiKey: String? = null
    ): YtChannelListResponse

    @GET("youtube/v3/playlistItems")
    suspend fun getPlaylistItems(
        @Header("Authorization") bearerToken: String? = null,
        @Query("part") part: String = "contentDetails",
        @Query("playlistId") playlistId: String,
        @Query("maxResults") maxResults: Int = 15,
        @Query("key") apiKey: String? = null
    ): YtPlaylistItemsResponse

    @GET("youtube/v3/videos")
    suspend fun getVideos(
        @Header("Authorization") bearerToken: String? = null,
        @Query("part") part: String = "snippet,statistics,contentDetails,status",
        @Query("id") ids: String,
        @Query("key") apiKey: String? = null
    ): YtVideosResponse

    @GET("youtube/v3/search")
    suspend fun searchTopics(
        @Header("Authorization") bearerToken: String? = null,
        @Query("part") part: String = "snippet",
        @Query("q") query: String,
        @Query("type") type: String = "video,channel",
        @Query("maxResults") maxResults: Int = 10,
        @Query("key") apiKey: String? = null
    ): YtSearchResponse
}

interface YouTubeAnalyticsApi {
    @GET("v2/reports")
    suspend fun queryReport(
        @Header("Authorization") bearerToken: String,
        @Query("ids") ids: String = "channel==MINE",
        @Query("startDate") startDate: String,
        @Query("endDate") endDate: String,
        @Query("metrics") metrics: String,
        @Query("dimensions") dimensions: String? = null,
        @Query("filters") filters: String? = null,
        @Query("sort") sort: String? = null,
        @Query("maxResults") maxResults: Int? = null
    ): YtAnalyticsResponse
}

interface GoogleOAuthRevokeApi {
    @POST("revoke")
    suspend fun revokeToken(@Query("token") token: String): Response<ResponseBody>
}
