package ua.cv.westward.blocker.ui.stats

import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.rx2.await
import kotlinx.coroutines.withContext
import ua.cv.westward.blocker.R
import ua.cv.westward.blocker.di.IoDispatcher
import ua.cv.westward.blocker.model.stats.StatsPeriod
import ua.cv.westward.blocker.persistence.repository.RuleRepository
import ua.cv.westward.blocker.persistence.repository.StatsRepository
import ua.cv.westward.blocker.persistence.settings.Metadata
import ua.cv.westward.blocker.persistence.settings.Settings
import ua.cv.westward.blocker.ui.mvi.UdfViewModel
import ua.cv.westward.blocker.ui.mvi.UiMessage.Kind
import javax.inject.Inject

@HiltViewModel
class StatsViewModel @Inject constructor(
    private val statsRepository: StatsRepository,
    private val ruleRepository: RuleRepository,
    private val settings: Settings,
    @IoDispatcher
    private val ioDispatcher: CoroutineDispatcher
): UdfViewModel<StatsUiState, StatsAction, Nothing>(initialState(settings)) {

    override val logTag: String
        get() = "StatsViewModel"

    init {
        onAction(StatsAction.Reload)
    }

    override suspend fun handle(action: StatsAction) {
        when (action) {
            is StatsAction.SelectPeriod -> loadStats(period = action.period, persist = true)
            is StatsAction.Reload -> reload()
            is StatsAction.UnblockNumber -> unblockNumber(action.number)
        }
    }

    private suspend fun loadStats(period: StatsPeriod, persist: Boolean) {
        val stats = withContext(ioDispatcher) { statsRepository.loadStats(period).await() }
        if (persist) settings.setString(Metadata.STATS_PERIOD, period.name)
        updateState { copy(period = period, statsData = stats) }
    }

    /**
     * Reloads statistics from database
     */
    private suspend fun reload() {
        loadStats(period = currentState.period,  persist = false)
    }

    /**
     * Unblock the specified number, reload statistics.
     */
    private suspend fun unblockNumber(number: String) {
        val period = currentState.period
        val stats = withContext(ioDispatcher) {
            ruleRepository.deleteRuleByNumber(number)
                .andThen(statsRepository.loadStats(period))
                .await()
        }
        updateState { copy(period = period, statsData = stats) }
        showMessage(Kind.INFO,R.string.number_removed, number)
    }

    private companion object {
        private fun initialState(settings: Settings): StatsUiState {
            val name = settings.getString(Metadata.STATS_PERIOD)
            return StatsUiState(StatsPeriod.entries.firstOrNull { it.name == name } ?: StatsPeriod.TODAY)
        }
    }
}
