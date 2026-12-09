package com.kernarix.kynetic

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.kernarix.kynetic.core.designsystem.theme.KyneticTheme
import com.kernarix.kynetic.core.model.CatalogueStatus
import com.kernarix.kynetic.core.model.ThemeMode
import com.kernarix.kynetic.core.model.UserPreferences
import com.kernarix.kynetic.feature.home.HomeScreen
import com.kernarix.kynetic.feature.home.HomeUiState
import org.junit.Rule
import org.junit.Test

class KyneticUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun homeScreenDisplaysLocalEnvironmentAndStartAction() {
        composeRule.setContent {
            KyneticTheme(themeMode = ThemeMode.DARK) {
                HomeScreen(
                    uiState = HomeUiState(
                        isLoading = false,
                        catalogueStatus = CatalogueStatus(
                            catalogueVersion = "0.1.0-phase0",
                            exerciseCount = 0,
                            muscleCount = 0,
                            lastSeededEpochMillis = 1000L
                        ),
                        preferences = UserPreferences()
                    ),
                    onStartWorkoutClick = {},
                    onBrowseExercisesClick = {}
                )
            }
        }

        composeRule.onNodeWithText("Start Workout").assertIsDisplayed()
        composeRule.onNodeWithText("0.1.0-phase0").assertIsDisplayed()
        composeRule.onNodeWithText("KG").assertIsDisplayed()
    }
}
