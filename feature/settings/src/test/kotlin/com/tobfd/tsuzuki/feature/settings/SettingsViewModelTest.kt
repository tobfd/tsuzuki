package com.tobfd.tsuzuki.feature.settings

import app.cash.turbine.test
import com.tobfd.tsuzuki.core.common.AppError
import com.tobfd.tsuzuki.core.data.settings.AniListOptionsChange
import com.tobfd.tsuzuki.core.model.AppColors
import com.tobfd.tsuzuki.core.model.AppThemeMode
import com.tobfd.tsuzuki.core.model.AppUpdate
import com.tobfd.tsuzuki.core.model.AppearanceSettings
import com.tobfd.tsuzuki.core.model.ScoreFormat
import com.tobfd.tsuzuki.core.model.SessionState
import com.tobfd.tsuzuki.core.model.TitleLanguage
import com.tobfd.tsuzuki.core.testing.FakeListRepository
import com.tobfd.tsuzuki.core.testing.FakeSessionRepository
import com.tobfd.tsuzuki.core.testing.FakeSettingsRepository
import com.tobfd.tsuzuki.core.testing.FakeUpdateRepository
import com.tobfd.tsuzuki.core.testing.MainDispatcherRule
import com.tobfd.tsuzuki.core.testing.SampleData
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SettingsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val settings = FakeSettingsRepository()
    private val session = FakeSessionRepository(SessionState.LoggedIn(SampleData.viewer, SampleData.tokenExpiry))
    private val updates = FakeUpdateRepository()
    private val lists = FakeListRepository()

    private fun TestScope.viewModel(): SettingsViewModel =
        SettingsViewModel(settings, session, updates, lists).also { viewModel ->
            backgroundScope.launch { viewModel.uiState.collect {} }
            runCurrent()
        }

    @Test
    fun appearanceChanges_areStoredRightAway() = runTest {
        val viewModel = viewModel()

        viewModel.onColorsChange(AppColors.AniListBlue)
        viewModel.onThemeModeChange(AppThemeMode.Dark)
        viewModel.onPureBlackChange(true)
        runCurrent()

        assertEquals(
            AppearanceSettings(AppColors.AniListBlue, AppThemeMode.Dark, pureBlack = true),
            viewModel.uiState.value.appearance
        )
    }

    @Test
    fun guest_hasNoAniListOptions() = runTest {
        session.sessionState.value = SessionState.Guest
        val viewModel = viewModel()

        assertNull(viewModel.uiState.value.viewer)
        assertNull(viewModel.uiState.value.options)
    }

    @Test
    fun titleLanguage_showsAtOnceWhileSavingAndSendsOneChange() = runTest {
        val gate = CompletableDeferred<Unit>()
        settings.gate = gate
        val viewModel = viewModel()

        viewModel.onTitleLanguageChange(TitleLanguage.ENGLISH)
        runCurrent()

        assertEquals(TitleLanguage.ENGLISH, viewModel.uiState.value.options?.titleLanguage)
        assertTrue(viewModel.uiState.value.savingOptions)
        // A second change waits for the first.
        viewModel.onScoreFormatChange(ScoreFormat.POINT_5)
        gate.complete(Unit)
        runCurrent()

        assertEquals(listOf(AniListOptionsChange(titleLanguage = TitleLanguage.ENGLISH)), settings.changes)
        assertFalse(viewModel.uiState.value.savingOptions)
    }

    @Test
    fun sameValue_sendsNothing() = runTest {
        val viewModel = viewModel()

        viewModel.onScoreFormatChange(SampleData.viewer.options.scoreFormat)
        runCurrent()

        assertTrue(settings.changes.isEmpty())
    }

    @Test
    fun failedSave_goesBackAndReportsTheError() = runTest {
        settings.failure = AppError.Offline
        val viewModel = viewModel()

        viewModel.eventFlow.test {
            viewModel.onAdultContentChange(true)
            assertEquals(SettingsEvent.SaveFailed(AppError.Offline), awaitItem())
        }
        runCurrent()

        assertFalse(viewModel.uiState.value.options!!.displayAdultContent)
        assertFalse(viewModel.uiState.value.savingOptions)
    }

    @Test
    fun syncLists_forcesOneSyncAndShowsTheResult() = runTest {
        val gate = CompletableDeferred<Unit>()
        lists.refreshGate = gate
        val viewModel = viewModel()
        assertEquals(ListSync.Idle, viewModel.uiState.value.listSync)

        viewModel.onSyncLists()
        runCurrent()
        assertEquals(ListSync.Syncing, viewModel.uiState.value.listSync)
        // A second tap while syncing does nothing.
        viewModel.onSyncLists()
        gate.complete(Unit)
        runCurrent()

        assertEquals(listOf(true), lists.refreshCalls)
        assertEquals(ListSync.Synced, viewModel.uiState.value.listSync)
    }

    @Test
    fun syncLists_failure_isShown_andCanBeRetried() = runTest {
        val viewModel = viewModel()
        lists.refreshResult = Result.failure(AppError.Offline)

        viewModel.onSyncLists()
        runCurrent()
        assertEquals(ListSync.Failed(AppError.Offline), viewModel.uiState.value.listSync)

        lists.refreshResult = Result.success(Unit)
        viewModel.onSyncLists()
        runCurrent()
        assertEquals(ListSync.Synced, viewModel.uiState.value.listSync)
    }

    @Test
    fun checkForUpdates_showsTheResult() = runTest {
        val viewModel = viewModel()
        updates.checkResult = Result.success(AppUpdate("1.1.0", "https://github.com/tobfd/tsuzuki/releases/tag/v1.1.0"))

        viewModel.onCheckForUpdates()
        runCurrent()
        assertEquals(
            UpdateCheck.Available(AppUpdate("1.1.0", "https://github.com/tobfd/tsuzuki/releases/tag/v1.1.0")),
            viewModel.uiState.value.updates?.check
        )

        updates.checkResult = Result.success(null)
        viewModel.onCheckForUpdates()
        runCurrent()
        assertEquals(UpdateCheck.UpToDate, viewModel.uiState.value.updates?.check)
    }

    @Test
    fun checkForUpdates_failure_isShown_notThrown() = runTest {
        val viewModel = viewModel()
        updates.checkResult = Result.failure(AppError.Offline)

        viewModel.onCheckForUpdates()
        runCurrent()

        assertEquals(UpdateCheck.Failed(AppError.Offline), viewModel.uiState.value.updates?.check)
    }

    @Test
    fun autoCheckSwitch_isStored() = runTest {
        val viewModel = viewModel()
        viewModel.onAutoUpdateCheckChange(false)
        runCurrent()
        assertEquals(false, viewModel.uiState.value.updates?.autoCheck)
    }

    @Test
    fun buildWithoutUpdateCheck_hasNoUpdateRows() = runTest {
        val viewModel = SettingsViewModel(settings, session, FakeUpdateRepository(isEnabled = false), lists)
        backgroundScope.launch { viewModel.uiState.collect {} }
        runCurrent()
        assertEquals(null, viewModel.uiState.value.updates)
    }
}
