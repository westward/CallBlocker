package ua.cv.westward.blocker.ui.stats

import ua.cv.westward.blocker.model.stats.StatsData
import ua.cv.westward.blocker.model.stats.StatsPeriod

sealed interface StatsAction {
    data class  SelectPeriod(val period: StatsPeriod): StatsAction
    data object Reload: StatsAction
    data class  UnblockNumber(val number: String): StatsAction
}

data class StatsUiState(
    val period: StatsPeriod,
    val statsData: StatsData? = null
)
