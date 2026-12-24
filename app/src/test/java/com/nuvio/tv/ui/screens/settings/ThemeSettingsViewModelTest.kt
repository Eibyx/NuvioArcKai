package com.nuvio.tv.ui.screens.settings

import com.nuvio.tv.MainDispatcherRule
import com.nuvio.tv.data.local.ThemeDataStore
import com.nuvio.tv.domain.model.AppFont
import com.nuvio.tv.domain.model.AppTheme
import com.nuvio.tv.domain.model.CustomThemeColors
import com.nuvio.tv.domain.model.SettingsUiStyle
import com.nuvio.tv.domain.model.ThemeSelection
import com.nuvio.tv.launcher.AppIconManager
import com.nuvio.tv.launcher.AppIconSettingsState
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** NuvioLiteKai lets everyone use the whole gradient of their own colours. */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class ThemeSettingsViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val gradient = CustomThemeColors(0x112233, 0x445566, 0x778899)
    private val solid = CustomThemeColors.solid(0x445566)
    private val selection = MutableStateFlow(ThemeSelection(AppTheme.CUSTOM, gradient))
    private val store = mockk<ThemeDataStore> {
        every { themeSelection } returns selection
        every { selectedFont } returns flowOf(AppFont.INTER)
        every { amoledMode } returns flowOf(false)
        every { amoledSurfacesMode } returns flowOf(false)
        every { settingsUiStyle } returns flowOf(SettingsUiStyle.CLASSIC)
        coEvery { setCustomTheme(any()) } coAnswers {
            selection.value = ThemeSelection(AppTheme.CUSTOM, firstArg())
        }
        coEvery { setTheme(any()) } coAnswers {
            selection.value = selection.value.copy(theme = firstArg())
        }
    }

    @Test
    fun aSavedGradientIsShownWithAllItsColours() = runTest {
        val viewModel = createViewModel()
        runCurrent()

        assertTrue(viewModel.uiState.value.themesLoaded)
        assertTrue(AppTheme.CUSTOM in viewModel.uiState.value.availableThemes)
        assertEquals(AppTheme.CUSTOM, viewModel.uiState.value.selectedTheme)
        assertEquals(gradient, viewModel.uiState.value.customThemeColors)
        assertTrue(viewModel.uiState.value.customThemeGradientEnabled)
        coVerify(exactly = 0) { store.setCustomTheme(any()) }
    }

    @Test
    fun aGradientIsSavedAsItWasMade() = runTest {
        selection.value = ThemeSelection(AppTheme.CUSTOM, solid)
        val viewModel = createViewModel()
        runCurrent()

        viewModel.onEvent(ThemeSettingsEvent.SaveCustomTheme(gradient))
        runCurrent()

        coVerify(exactly = 1) { store.setCustomTheme(gradient) }
        assertEquals(gradient, viewModel.uiState.value.customThemeColors)
    }

    @Test
    fun oneColourIsSavedAsOneColour() = runTest {
        val viewModel = createViewModel()
        runCurrent()

        viewModel.onEvent(ThemeSettingsEvent.SaveCustomTheme(solid))
        runCurrent()

        coVerify(exactly = 1) { store.setCustomTheme(solid) }
        assertEquals(solid, viewModel.uiState.value.customThemeColors)
    }

    @Test
    fun choosingAnotherThemeKeepsTheOwnColours() = runTest {
        val viewModel = createViewModel()
        runCurrent()

        viewModel.onEvent(ThemeSettingsEvent.SelectTheme(AppTheme.GOLD))
        runCurrent()

        assertEquals(AppTheme.GOLD, viewModel.uiState.value.selectedTheme)
        assertEquals(gradient, viewModel.uiState.value.customThemeColors)
        coVerify(exactly = 1) { store.setTheme(AppTheme.GOLD) }
    }

    @Test
    fun choosingTheSameThemeWritesNothing() = runTest {
        val viewModel = createViewModel()
        runCurrent()

        viewModel.onEvent(ThemeSettingsEvent.SelectTheme(AppTheme.CUSTOM))
        runCurrent()

        coVerify(exactly = 0) { store.setTheme(any()) }
    }

    private fun createViewModel(): ThemeSettingsViewModel {
        val icons = mockk<AppIconManager> { every { state } returns MutableStateFlow(AppIconSettingsState()) }
        return ThemeSettingsViewModel(store, icons)
    }
}
