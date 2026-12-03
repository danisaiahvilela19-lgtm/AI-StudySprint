package com.itmsd.aistudysprint

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.itmsd.aistudysprint.ui.screen.CreateStudySprintScreen
import com.itmsd.aistudysprint.ui.screen.HistoryScreen
import com.itmsd.aistudysprint.ui.screen.HomeScreen
import com.itmsd.aistudysprint.ui.screen.StudyPlanResultScreen
import com.itmsd.aistudysprint.ui.theme.AIStudySprintTheme
import com.itmsd.aistudysprint.ui.viewmodel.StudySprintViewModel

private enum class AppDestination {
    HOME,
    CREATE_SPRINT,
    STUDY_PLAN_RESULT,
    HISTORY
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AIStudySprintTheme {
                StudySprintApp()
            }
        }
    }
}

@Composable
private fun StudySprintApp(
    studySprintViewModel: StudySprintViewModel = viewModel()
) {
    var currentDestination by rememberSaveable { mutableStateOf(AppDestination.HOME) }
    var resultReturnDestination by rememberSaveable { mutableStateOf(AppDestination.HOME) }

    val uiState by studySprintViewModel.uiState.collectAsState()
    val latestStudyPlan by studySprintViewModel.latestStudyPlan.collectAsState()
    val historyUiState by studySprintViewModel.historyUiState.collectAsState()
    val recentPlans by studySprintViewModel.recentPlans.collectAsState()
    val activeSprintsCount by studySprintViewModel.activeSprintsCount.collectAsState()
    val databaseErrorMessage by studySprintViewModel.databaseErrorMessage.collectAsState()
    val navigateToResult by studySprintViewModel.navigateToResult.collectAsState()

    LaunchedEffect(navigateToResult) {
        if (navigateToResult) {
            currentDestination = AppDestination.STUDY_PLAN_RESULT
            studySprintViewModel.consumeNavigateToResult()
            studySprintViewModel.resetState()
        }
    }

    BackHandler(enabled = currentDestination != AppDestination.HOME) {
        currentDestination = when (currentDestination) {
            AppDestination.STUDY_PLAN_RESULT -> {
                studySprintViewModel.dismissDatabaseError()
                resultReturnDestination
            }
            AppDestination.CREATE_SPRINT -> {
                studySprintViewModel.clearError()
                AppDestination.HOME
            }
            AppDestination.HISTORY -> {
                studySprintViewModel.dismissDatabaseError()
                AppDestination.HOME
            }
            AppDestination.HOME -> AppDestination.HOME
        }
    }

    Crossfade(
        targetState = currentDestination,
        label = "app_navigation"
    ) { destination ->
        when (destination) {
            AppDestination.HOME -> HomeScreen(
                activeSprintsCount = activeSprintsCount,
                recentPlans = recentPlans,
                onCreateSprintClick = {
                    studySprintViewModel.resetState()
                    currentDestination = AppDestination.CREATE_SPRINT
                },
                onHistoryClick = {
                    studySprintViewModel.dismissDatabaseError()
                    currentDestination = AppDestination.HISTORY
                },
                onStudyPlanClick = { summary ->
                    resultReturnDestination = AppDestination.HOME
                    studySprintViewModel.openSavedPlan(summary.id)
                }
            )
            AppDestination.CREATE_SPRINT -> CreateStudySprintScreen(
                uiState = uiState,
                onBackClick = {
                    studySprintViewModel.clearError()
                    currentDestination = AppDestination.HOME
                },
                onGenerateStudyPlan = { formInput ->
                    resultReturnDestination = AppDestination.CREATE_SPRINT
                    studySprintViewModel.generateStudyPlan(formInput)
                },
                onRetryClick = {
                    studySprintViewModel.retry()
                },
                onClearError = {
                    studySprintViewModel.clearError()
                }
            )
            AppDestination.STUDY_PLAN_RESULT -> {
                val plan = latestStudyPlan
                if (plan != null) {
                    StudyPlanResultScreen(
                        studyPlan = plan,
                        warningMessage = databaseErrorMessage,
                        onDismissWarning = {
                            studySprintViewModel.dismissDatabaseError()
                        },
                        onBackClick = {
                            studySprintViewModel.dismissDatabaseError()
                            currentDestination = resultReturnDestination
                        },
                        onBackToHomeClick = {
                            studySprintViewModel.dismissDatabaseError()
                            currentDestination = AppDestination.HOME
                        }
                    )
                } else {
                    HomeScreen(
                        activeSprintsCount = activeSprintsCount,
                        recentPlans = recentPlans,
                        onCreateSprintClick = {
                            studySprintViewModel.resetState()
                            currentDestination = AppDestination.CREATE_SPRINT
                        },
                        onHistoryClick = {
                            studySprintViewModel.dismissDatabaseError()
                            currentDestination = AppDestination.HISTORY
                        },
                        onStudyPlanClick = { summary ->
                            resultReturnDestination = AppDestination.HOME
                            studySprintViewModel.openSavedPlan(summary.id)
                        }
                    )
                }
            }
            AppDestination.HISTORY -> HistoryScreen(
                historyUiState = historyUiState,
                databaseErrorMessage = databaseErrorMessage,
                onDismissDatabaseError = {
                    studySprintViewModel.dismissDatabaseError()
                },
                onRetryClick = {
                    studySprintViewModel.observeSavedPlans()
                },
                onBackClick = {
                    studySprintViewModel.dismissDatabaseError()
                    currentDestination = AppDestination.HOME
                },
                onStudyPlanClick = { summary ->
                    resultReturnDestination = AppDestination.HISTORY
                    studySprintViewModel.openSavedPlan(summary.id)
                },
                onDeletePlanClick = { summary ->
                    studySprintViewModel.deleteSavedPlan(summary.id)
                }
            )
        }
    }
}
