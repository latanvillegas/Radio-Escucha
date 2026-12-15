package studio.latanvillegas.openradio

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import studio.latanvillegas.openradio.data.*
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.ExperimentalCoroutinesApi
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.URLDecoder

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AppServicesTest {
    private fun release(tag: String = "v1.2.3"): JSONObject = JSONObject()
        .put("tag_name", tag)
        .put("draft", false)
        .put("prerelease", false)
        .put("html_url", "$OPENRADIO_PROJECT/releases/tag/$tag")
        .put("published_at", "2026-12-13T00:00:00Z")
        .put("body", "${UpdatePolicy.RELEASE_IDENTITY}\n## Changes\n- Improvements")
        .put("assets", JSONArray()
            .put(JSONObject().put("name", "OpenRadio-$tag.apk").put("size", 2000000))
            .put(JSONObject().put("name", "OpenRadio-$tag.apk.sha256").put("size", 120)))

    @Test fun versionCodesMatchReleaseWorkflowAndRejectNonStableTags() {
        assertEquals(1_002_003, UpdatePolicy.code("v1.2.3"))
        assertEquals(999_999_999, UpdatePolicy.code("v999.999.999"))
        listOf("v1.02.3", "v0.1.0", "v1.1000.0", "v1.2.3-beta", "1.2.3", "v1000.0.0")
            .forEach { assertNull(it, UpdatePolicy.code(it)) }
    }

    @Test fun onlyCanonicalStableReleasesWithBothAssetsAreAccepted() {
        val candidate = UpdatePolicy.parse(release())!!
        assertEquals(1_002_003, candidate.code)
        assertEquals("$OPENRADIO_PROJECT/releases/tag/v1.2.3", candidate.url)
        assertEquals("- Improvements", candidate.notes)
        assertNull(UpdatePolicy.parse(release().put("prerelease", true)))
        assertNull(UpdatePolicy.parse(release().put("draft", true)))
        assertNull(UpdatePolicy.parse(release().put("html_url", "https://other.example/releases/tag/v1.2.3")))
        assertNull(UpdatePolicy.parse(release().put("assets", JSONArray())))
        assertNull(UpdatePolicy.parse(release().put("body", "Legacy package release")))
        assertNull(UpdatePolicy.parse(release().put("published_at", "")))
    }

    @Test fun throttleAndOmissionApplyOnlyToAutomaticChecksAndNewerVersion() {
        assertTrue(UpdatePolicy.due(100L, 0L))
        assertFalse(UpdatePolicy.due(1000L, 999L))
        assertFalse(UpdatePolicy.due(99L, 100L))
        assertTrue(UpdatePolicy.due(100L + UpdatePolicy.INTERVAL, 100L))
        assertFalse(UpdatePolicy.shouldOffer(100, 100, -1, true))
        assertFalse(UpdatePolicy.shouldOffer(101, 100, 101, false))
        assertTrue(UpdatePolicy.shouldOffer(101, 100, 101, true))
        assertTrue(UpdatePolicy.shouldOffer(102, 100, 101, false))
    }

    @Test fun updateChannelsDoNotRedirectUnknownInstallersToGithub() {
        assertEquals(UpdateChannel.GITHUB, updateChannel(null))
        assertEquals(UpdateChannel.PLAY, updateChannel("com.android.vending"))
        assertEquals(UpdateChannel.FDROID, updateChannel("org.fdroid.fdroid"))
        assertEquals(UpdateChannel.OTHER, updateChannel("unknown.store"))
        assertEquals(UpdateChannel.OTHER, updateChannel("dev.imranr.obtainium"))
    }

    @Test fun productionChecksExcludeTestBuildsAndManagedStores() {
        assertTrue(mayCheckProduction(false, true, UpdateChannel.GITHUB))
        assertFalse(mayCheckProduction(true, true, UpdateChannel.GITHUB))
        assertFalse(mayCheckProduction(false, false, UpdateChannel.GITHUB))
        for (channel in listOf(UpdateChannel.PLAY, UpdateChannel.FDROID, UpdateChannel.OTHER)) {
            assertFalse(mayCheckProduction(false, true, channel))
        }
        assertEquals(6L, UpdatePolicy.HOURS)
        assertEquals(21_600_000L, UpdatePolicy.INTERVAL)
    }

    @Test fun automaticChecksRespectBatteryPermissionNetworkAndPreference() {
        assertTrue(ForegroundUpdateConditions.allowed(true, true, false, 16, true))
        assertTrue(ForegroundUpdateConditions.allowed(true, true, false, 100, true))
        assertFalse(ForegroundUpdateConditions.allowed(false, true, false, 100, true))
        assertFalse(ForegroundUpdateConditions.allowed(true, false, false, 100, true))
        assertFalse(ForegroundUpdateConditions.allowed(true, true, true, 100, true))
        assertFalse(ForegroundUpdateConditions.allowed(true, true, false, 15, true))
        assertFalse(ForegroundUpdateConditions.allowed(true, true, false, -1, true))
        assertFalse(ForegroundUpdateConditions.allowed(true, true, false, 101, true))
        assertFalse(ForegroundUpdateConditions.allowed(true, true, false, 100, false))
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun foregroundTimerStopsWithItsOwningCoroutine() = runTest {
        assertEquals(listOf(false), foregroundUpdateTriggers(false).toList())
        val events = mutableListOf<Boolean>()
        val job = launch { foregroundUpdateTriggers(true).take(3).collect { events.add(it) } }
        runCurrent()
        assertEquals(1, events.size)
        advanceTimeBy(UpdatePolicy.INTERVAL)
        runCurrent()
        assertEquals(2, events.size)
        job.cancel()
        runCurrent()
        advanceTimeBy(UpdatePolicy.INTERVAL * 2)
        runCurrent()
        assertEquals(2, events.size)
    }

    @Test fun notificationClaimsPersistAndRespectOmittedAndInstalledVersions() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("test_release_notice_claims", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        try {
            assertFalse(UpdateNotificationPolicy.claim(prefs, 100, 100))
            assertTrue(UpdateNotificationPolicy.claim(prefs, 101, 100))
            assertFalse(UpdateNotificationPolicy.claim(prefs, 101, 100))
            assertFalse(UpdateNotificationPolicy.claim(prefs, 100, 99))
            prefs.edit().putInt("omitted_code", 102).commit()
            assertFalse(UpdateNotificationPolicy.claim(prefs, 102, 100))
            assertTrue(UpdateNotificationPolicy.claim(prefs, 103, 100))
            assertEquals(103, prefs.getInt("last_notified_code", -1))
        } finally {
            prefs.edit().clear().commit()
        }
    }

    @Test fun incompleteSuggestionsAndDistinctFeedbackDrafts() {
        assertNull(StationFeedback(FeedbackKind.SUGGEST).draftUrl())
        val suggestion = StationFeedback(FeedbackKind.SUGGEST, name = "Radio & Música", location = "Jaén").draftUrl()!!
        val decoded = URLDecoder.decode(suggestion, "UTF-8")
        assertTrue(decoded.startsWith("$OPENRADIO_PROJECT/issues/new?title=[Station suggestion]"))
        assertTrue(decoded.contains("Radio & Música"))
        assertNull(StationFeedback(FeedbackKind.SUGGEST, name = "Radio", stream = "file:///private").draftUrl())
        assertNull(StationFeedback(FeedbackKind.SUGGEST, name = "Radio", stream = "https://user:secret@example.org/live").draftUrl())
        assertNull(StationFeedback(FeedbackKind.REPORT, name = "Radio").draftUrl())
        val correction = StationFeedback(FeedbackKind.CORRECT, name = "Radio", details = "New official frequency").draftUrl()!!
        assertTrue(URLDecoder.decode(correction, "UTF-8").contains("[Station data correction]"))
    }

    @Test fun reportsNeverIncludePrivateLocalIdentityOrStreamAutomatically() {
        val station = RadioStation(id = 42, name = "Radio", url = "https://example.org/private?token=secret",
            source = "local", sourceId = "private-uuid")
        val draft = StationFeedback.forStation(FeedbackKind.REPORT, station).copy(problem = "Does not play").draftUrl()!!
        val decoded = URLDecoder.decode(draft, "UTF-8")
        assertTrue(decoded.contains("[Playback report]"))
        assertFalse(decoded.contains("token=secret"))
        assertFalse(decoded.contains("private-uuid"))
        assertFalse(decoded.contains("https://example.org/private"))
    }

    @Test fun preferencesPreserveNewKeysWhenImportingV3() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val original = SettingsBackup.current(context)
        val background = SettingKey.BACKGROUND_PLAYBACK.storageKey.name
        val notices = SettingKey.UPDATE_NOTICES.storageKey.name
        val navigation = SettingKey.AUTO_HIDE_NAVIGATION.storageKey.name
        try {
            assertTrue(AdvancedSettings().enabled(SettingKey.BACKGROUND_PLAYBACK))
            assertTrue(AdvancedSettings().enabled(SettingKey.UPDATE_NOTICES))
            assertTrue(AdvancedSettings().enabled(SettingKey.AUTO_HIDE_NAVIGATION))
            val old = JSONObject().put("schema_version", 3)
                .put("preferences", JSONObject(original - setOf(background, notices, navigation)))
            SettingsBackup.apply(context, mapOf(background to "off", notices to "off", navigation to "off"))
            val migrated = SettingsBackup.decode(old.toString().toByteArray(Charsets.UTF_8))
            assertFalse(background in migrated)
            assertFalse(notices in migrated)
            assertFalse(navigation in migrated)
            SettingsBackup.apply(context, migrated)
            val current = SettingsBackup.current(context)
            assertEquals("off", current[background])
            assertEquals("off", current[notices])
            assertEquals("off", current[navigation])
            val invalidV3 = JSONObject().put("schema_version", 3)
                .put("preferences", JSONObject(original - setOf(background, notices)))
            assertTrue(runCatching {
                SettingsBackup.decode(invalidV3.toString().toByteArray(Charsets.UTF_8))
            }.isFailure)
            assertEquals(current, SettingsBackup.decode(SettingsBackup.encode(current)))
        } finally {
            SettingsBackup.apply(context, original)
        }
    }
}
