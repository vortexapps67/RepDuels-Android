package com.repduels.app

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.repduels.app.ui.components.GalleryCard
import com.repduels.app.ui.components.InverseCard
import com.repduels.app.ui.components.NavDock
import com.repduels.app.ui.components.NavTab
import com.repduels.app.ui.components.PrimaryButton
import com.repduels.app.ui.components.StatusPill
import androidx.compose.material3.ColorScheme
import com.repduels.app.ui.theme.RepDuelsColors
import com.repduels.app.ui.theme.RepDuelsTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ThemeRenderingTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun lightTheme_setsAlabasterPaletteTokens() {
        var captured: ColorScheme? = null
        composeRule.setContent {
            RepDuelsTheme(darkTheme = false) {
                captured = RepDuelsColors()
            }
        }
        composeRule.waitForIdle()

        assertNotNull(captured)
        val colors = captured!!
        assertFalse(RepDuelsColors.isDark)
        assertEquals(Color(0xFFF2EDE4), colors.background)
        assertEquals(Color(0xFFE7E2D9), colors.surfaceVariant)
        assertEquals(Color(0xFF171412), colors.onBackground)
        assertEquals(Color(0xFFD9350B), colors.primary)
    }

    @Test
    fun darkTheme_setsEspressoPaletteTokens() {
        var captured: ColorScheme? = null
        composeRule.setContent {
            RepDuelsTheme(darkTheme = true) {
                captured = RepDuelsColors()
            }
        }
        composeRule.waitForIdle()

        assertNotNull(captured)
        val colors = captured!!
        assertTrue(RepDuelsColors.isDark)
        assertEquals(Color(0xFF171412), colors.background)
        assertEquals(Color(0xFF231F1C), colors.surfaceVariant)
        assertEquals(Color(0xFFF2EDE4), colors.onBackground)
        assertEquals(Color(0xFFD9350B), colors.primary)
    }

    @Test
    fun sharedComponentsAndNavDock_renderAndRespondInLightTheme() {
        verifyComponentsAndNavDock(darkTheme = false)
    }

    @Test
    fun sharedComponentsAndNavDock_renderAndRespondInDarkTheme() {
        verifyComponentsAndNavDock(darkTheme = true)
    }

    private fun verifyComponentsAndNavDock(darkTheme: Boolean) {
        var primaryClicks = 0
        var lastTab: NavTab? = null

        composeRule.setContent {
            RepDuelsTheme(darkTheme = darkTheme) {
                var selectedTab by remember { mutableStateOf(NavTab.Arena) }
                Column {
                    StatusPill(text = "EXHIBITION 01", dotColor = RepDuelsColors().primary)
                    GalleryCard {
                        Text(text = "Gallery Body")
                    }
                    InverseCard {
                        Text(text = "Inverse Body")
                    }
                    PrimaryButton(
                        label = "ENTER ARENA",
                        onClick = { primaryClicks++ }
                    )
                    NavDock(
                        selectedTab = selectedTab,
                        onSelectTab = {
                            selectedTab = it
                            lastTab = it
                        }
                    )
                }
            }
        }

        composeRule.onNodeWithText("EXHIBITION 01").assertIsDisplayed()
        composeRule.onNodeWithText("Gallery Body").assertIsDisplayed()
        composeRule.onNodeWithText("Inverse Body").assertIsDisplayed()
        composeRule.onNodeWithText("ENTER ARENA").assertIsDisplayed().performClick()
        assertEquals(1, primaryClicks)

        // NavDock renders Arena, Duel, Board, Profile (uppercased)
        composeRule.onNodeWithText("ARENA").assertIsDisplayed()
        composeRule.onNodeWithText("DUEL").assertIsDisplayed().performClick()
        assertEquals(NavTab.Duel, lastTab)

        composeRule.onNodeWithText("BOARD").assertIsDisplayed().performClick()
        assertEquals(NavTab.Board, lastTab)

        composeRule.onNodeWithText("PROFILE").assertIsDisplayed().performClick()
        assertEquals(NavTab.Profile, lastTab)

        composeRule.onNodeWithText("ARENA").performClick()
        assertEquals(NavTab.Arena, lastTab)
    }
}
