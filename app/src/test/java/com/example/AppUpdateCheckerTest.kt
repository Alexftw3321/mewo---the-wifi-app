package com.example

import com.example.monitor.LiveMonitorSnapshot
import com.example.settings.AppSettings
import com.example.ui.ServerStatusViewModel
import com.example.update.AppUpdateParser
import com.example.update.AppUpdateRelease
import com.example.update.UpdateCheckState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AppUpdateCheckerTest {
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun normalizeRepo_acceptsOwnerRepoAndFullGitHubUrls() {
        assertEquals("alex/mewo", AppUpdateParser.normalizeRepo("alex/mewo"))
        assertEquals("alex/mewo", AppUpdateParser.normalizeRepo(" https://github.com/alex/mewo/ "))
        assertEquals("alex/mewo", AppUpdateParser.normalizeRepo("https://github.com/alex/mewo.git"))
        assertEquals("alex/mewo", AppUpdateParser.normalizeRepo("github.com/alex/mewo/releases"))
        assertNull(AppUpdateParser.normalizeRepo("not-a-repo"))
        assertNull(AppUpdateParser.normalizeRepo(""))
        assertNull(AppUpdateParser.normalizeRepo("alex/bad repo name"))
    }

    @Test
    fun parseVersionCodeFromTag_handlesCommonFormats() {
        assertEquals(39, AppUpdateParser.parseVersionCodeFromTag("v39"))
        assertEquals(42, AppUpdateParser.parseVersionCodeFromTag("V42"))
        assertEquals(40, AppUpdateParser.parseVersionCodeFromTag("40.0"))
        assertEquals(51, AppUpdateParser.parseVersionCodeFromTag("mewo-v51"))
        assertNull(AppUpdateParser.parseVersionCodeFromTag("latest"))
        assertNull(AppUpdateParser.parseVersionCodeFromTag(""))
    }

    @Test
    fun parseReleaseJson_prefersDebugApkAssetAndDecodesNotes() {
        val json = """
            {
              "tag_name": "v40",
              "name": "mewo v40",
              "body": "Bug fixes\r\nAdded \"auto-update\" check!",
              "html_url": "https://github.com/alex/mewo/releases/tag/v40",
              "assets": [
                {
                  "name": "notes.txt",
                  "browser_download_url": "https://github.com/alex/mewo/releases/download/v40/notes.txt"
                },
                {
                  "name": "app-debug.apk",
                  "browser_download_url": "https://github.com/alex/mewo/releases/download/v40/app-debug.apk"
                }
              ]
            }
        """.trimIndent()

        val release = AppUpdateParser.parseReleaseJson(json)
        assertNotNull(release)
        assertEquals("v40", release!!.tagName)
        assertEquals(40, release.versionCode)
        assertEquals("mewo v40", release.title)
        assertEquals("Bug fixes\nAdded \"auto-update\" check!", release.notes)
        assertEquals(
            "https://github.com/alex/mewo/releases/download/v40/app-debug.apk",
            release.downloadUrl
        )
    }

    @Test
    fun parseReleaseJson_fallsBackToReleasePageWhenNoApkAsset() {
        val json = """
            {
              "tag_name": "v41",
              "name": "mewo v41",
              "body": "",
              "html_url": "https://github.com/alex/mewo/releases/tag/v41",
              "assets": []
            }
        """.trimIndent()

        val release = AppUpdateParser.parseReleaseJson(json)
        assertNotNull(release)
        assertEquals("https://github.com/alex/mewo/releases/tag/v41", release!!.downloadUrl)
    }

    @Test
    fun sanitizeHttpsGitHubUrl_blocksNonHttpsAndForeignHosts() {
        assertNull(AppUpdateParser.sanitizeHttpsGitHubUrl("http://github.com/alex/mewo/releases/tag/v40"))
        assertNull(AppUpdateParser.sanitizeHttpsGitHubUrl("https://evil.example.com/app-debug.apk"))
        assertEquals(
            "https://objects.githubusercontent.com/file.apk",
            AppUpdateParser.sanitizeHttpsGitHubUrl("https://objects.githubusercontent.com/file.apk")
        )
    }

    @Test
    fun viewModel_autoChecksOnceAndRespectsSkippedVersion() = runTest {
        var checkCalls = 0
        val settingsFlow = MutableStateFlow(AppSettings(autoCheckUpdatesEnabled = true))
        val release40 = AppUpdateRelease(
            tagName = "v40",
            versionCode = 40,
            title = "mewo v40",
            notes = "Faster checks",
            downloadUrl = "https://github.com/alex/mewo/releases/download/v40/app-debug.apk",
            releasePageUrl = "https://github.com/alex/mewo/releases/tag/v40"
        )
        val viewModel = ServerStatusViewModel(
            liveSnapshot = MutableStateFlow(LiveMonitorSnapshot()),
            settings = settingsFlow,
            onRefreshLive = {},
            onSetUpdateRepoOverride = { repo ->
                settingsFlow.value = settingsFlow.value.copy(updateRepoOverride = repo)
            },
            onSetSkippedUpdateVersionCode = { skipped ->
                settingsFlow.value = settingsFlow.value.copy(skippedUpdateVersionCode = skipped)
            },
            onCheckForUpdate = { _, _ ->
                checkCalls++
                UpdateCheckState.UpdateAvailable(release40)
            },
            currentVersionCode = 38,
            defaultUpdateRepo = "alex/mewo"
        )

        viewModel.maybeAutoCheckForUpdates()
        viewModel.maybeAutoCheckForUpdates()
        advanceUntilIdle()

        assertEquals(1, checkCalls)
        assertEquals(release40, viewModel.pendingUpdateDialog.value)

        viewModel.skipUpdateVersion(40)
        assertNull(viewModel.pendingUpdateDialog.value)
        assertEquals(40, settingsFlow.value.skippedUpdateVersionCode)

        // Manual check still surfaces the update even if skipped
        viewModel.checkForUpdates(manual = true)
        advanceUntilIdle()
        assertEquals(release40, viewModel.pendingUpdateDialog.value)

        assertFalse(viewModel.setUpdateRepoOverride("invalid"))
        assertTrue(viewModel.setUpdateRepoOverride("https://github.com/alex/mewo-two"))
        assertEquals("alex/mewo-two", viewModel.effectiveUpdateRepo())
    }
}
