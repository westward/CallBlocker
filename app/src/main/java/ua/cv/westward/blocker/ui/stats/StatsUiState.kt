package ua.cv.westward.blocker.ui.stats

import ua.cv.westward.blocker.model.stats.StatsData
import ua.cv.westward.blocker.model.stats.StatsPeriod

data class StatsUiState(
    val period: StatsPeriod,
    val statsData: StatsData? = null
)
