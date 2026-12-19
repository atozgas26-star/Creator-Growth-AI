package com.example

import androidx.compose.ui.unit.LayoutDirection
import com.example.core.AppLanguage
import com.example.core.ChannelCategory
import com.example.core.MonetizationProgram
import com.example.core.SUPPORTED_COUNTRIES
import com.example.core.layoutDirectionFor
import com.example.core.stringsFor
import com.example.data.remote.ServiceLocator
import com.example.data.repository.YouTubeRepository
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
}
