package com.example

import androidx.compose.ui.unit.LayoutDirection
import com.example.core.AppLanguage
import com.example.core.ChannelCategory
import com.example.core.MonetizationProgram
import com.example.core.SUPPORTED_COUNTRIES
import com.example.core.layoutDirectionFor
import com.example.core.stringsFor
import com.example.data.model.ChannelMetrics
import com.example.data.model.UserProfile
import com.example.data.remote.ServiceLocator
import com.example.data.remote.YouTubeAnalyticsApi
import com.example.data.remote.YouTubeDataApi
import com.example.data.remote.YtAnalyticsResponse
import com.example.data.remote.YtChannelItem
import com.example.data.remote.YtChannelListResponse
import com.example.data.remote.YtChannelSnippet
import com.example.data.remote.YtChannelStatistics
import com.example.data.remote.YtPlaylistItemsResponse
import com.example.data.remote.YtSearchResponse
import com.example.data.remote.YtVideosResponse
import com.example.data.repository.YouTubeRepository
import com.example.ui.viewmodel.CreatorViewModel
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun allFifteenCategoriesPresent() {
        assertEquals(15, ChannelCategory.entries.size)
    }

    @Test
    fun allTenLanguagesAndRtlConfigured() {
        assertEquals(10, AppLanguage.entries.size)
        assertEquals(LayoutDirection.Rtl, layoutDirectionFor(AppLanguage.ARABIC))
        assertEquals(LayoutDirection.Rtl, layoutDirectionFor(AppLanguage.URDU))
        assertEquals(LayoutDirection.Ltr, layoutDirectionFor(AppLanguage.ENGLISH))
        AppLanguage.entries.forEach { lang ->
            val s = stringsFor(lang)
            assertTrue(s.monetizationDisclaimer.isNotBlank())
        }
    }

    @Test
    fun designatedTestChannelSnapshotIsExactAndDoesNotFabricateMissingFields() {
        val repo = YouTubeRepository(ServiceLocator.youTubeDataApi, ServiceLocator.youTubeAnalyticsApi)
        val snap = repo.getDesignatedTestChannelSnapshot()
        assertEquals(YouTubeRepository.TEST_CHANNEL_HANDLE, snap.handle)
        assertEquals(232L, snap.subscriberCount)
        assertEquals(2803.0, snap.watchHours365d ?: 0.0, 0.01)
        assertEquals(511L, snap.shortsViews90d)
        assertNull(snap.dailyViews)
        assertNull(snap.weeklyViews)
        assertNull(snap.monthlyViews)
    }

    @Test
    fun monetizationProgramsAndCountriesConfigured() {
        assertTrue(SUPPORTED_COUNTRIES.size >= 8)
        assertEquals(1000, MonetizationProgram.FULL_ADS_YPP.subscriberTarget)
        assertEquals(4000.0, MonetizationProgram.FULL_ADS_YPP.watchHoursTarget, 0.01)
        assertEquals(10_000_000L, MonetizationProgram.FULL_ADS_YPP.shortsViewsTarget)
    }

    @Test
    fun resolveActiveChannelMetricsMatchesSwitchedChannelWithoutMixing() {
        val channelA = ChannelMetrics(channelId = "UC_CHAN_A", channelTitle = "Channel A", subscribers = 1500)
        val channelB = ChannelMetrics(channelId = "UC_CHAN_B", channelTitle = "Channel B", subscribers = 420)
        val profileOnB = UserProfile(
            userId = "u1",
            connectedChannelId = "UC_CHAN_B",
            youtubeConnectionStatus = "OAUTH_CONNECTED"
        )
        val resolved = CreatorViewModel.resolveActiveChannelMetrics(profileOnB, listOf(channelA, channelB))
        assertEquals("UC_CHAN_B", resolved?.channelId)
        assertEquals(420L, resolved?.subscribers)

        val disconnectedProfile = profileOnB.copy(youtubeConnectionStatus = "DISCONNECTED")
        assertNull(CreatorViewModel.resolveActiveChannelMetrics(disconnectedProfile, listOf(channelA, channelB)))
    }

    @Test
    fun switchingChannelScopesYouTubeAnalyticsQueriesToSelectedChannelId() = runTest {
        val recordedAnalyticsIds = mutableListOf<String>()
        val fakeDataApi = object : YouTubeDataApi {
            override suspend fun getMyChannels(
                bearerToken: String,
                part: String,
                mine: Boolean,
                maxResults: Int
            ): YtChannelListResponse = YtChannelListResponse(
                items = listOf(
                    YtChannelItem(
                        id = "UC_CHANNEL_A",
                        snippet = YtChannelSnippet(title = "Alpha Channel", customUrl = "@alpha"),
                        statistics = YtChannelStatistics(subscriberCount = "5000", viewCount = "100000")
                    ),
                    YtChannelItem(
                        id = "UC_CHANNEL_B",
                        snippet = YtChannelSnippet(title = "Beta Channel", customUrl = "@beta"),
                        statistics = YtChannelStatistics(subscriberCount = "320", viewCount = "9000")
                    )
                )
            )

            override suspend fun getChannelByHandle(
                bearerToken: String?,
                part: String,
                forHandle: String,
                apiKey: String?
            ) = YtChannelListResponse()

            override suspend fun getPlaylistItems(
                bearerToken: String?,
                part: String,
                playlistId: String,
                maxResults: Int,
                apiKey: String?
            ) = YtPlaylistItemsResponse()

            override suspend fun getVideos(
                bearerToken: String?,
                part: String,
                ids: String,
                apiKey: String?
            ) = YtVideosResponse()

            override suspend fun searchTopics(
                bearerToken: String?,
                part: String,
                query: String,
                type: String,
                maxResults: Int,
                apiKey: String?
            ) = YtSearchResponse()
        }
        val fakeAnalyticsApi = object : YouTubeAnalyticsApi {
            override suspend fun queryReport(
                bearerToken: String,
                ids: String,
                startDate: String,
                endDate: String,
                metrics: String,
                dimensions: String?,
                filters: String?,
                sort: String?,
                maxResults: Int?
            ): YtAnalyticsResponse {
                recordedAnalyticsIds.add(ids)
                return YtAnalyticsResponse(rows = listOf(listOf(120)))
            }
        }

        val repo = YouTubeRepository(fakeDataApi, fakeAnalyticsApi)
        val result = repo.fetchAuthorizedChannelData("fake-token", preferredChannelId = "UC_CHANNEL_B")
        assertTrue(result.isSuccess)
        val data = result.getOrThrow()
        assertEquals("UC_CHANNEL_B", data.channelId)
        assertEquals("Beta Channel", data.title)
        assertEquals(320L, data.subscriberCount)
        assertTrue(recordedAnalyticsIds.isNotEmpty())
        assertTrue(recordedAnalyticsIds.all { it == "channel==UC_CHANNEL_B" })
    }
}
