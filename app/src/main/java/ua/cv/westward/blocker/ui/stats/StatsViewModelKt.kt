package ua.cv.westward.blocker.ui.stats

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.onFailure
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.rx2.await
import kotlinx.coroutines.withContext
import timber.log.Timber
import ua.cv.westward.blocker.R
import ua.cv.westward.blocker.model.stats.StatsPeriod
import ua.cv.westward.blocker.persistence.repository.RuleRepository
import ua.cv.westward.blocker.persistence.repository.StatsRepository
import ua.cv.westward.blocker.persistence.settings.Metadata
import ua.cv.westward.blocker.persistence.settings.Settings
import ua.cv.westward.blocker.ui.mvi.UiText
import ua.cv.westward.blocker.utils.Utils
import ua.cv.westward.blocker.utils.suspendRunCatching
import javax.inject.Inject

@HiltViewModel
class StatsViewModelKt @Inject constructor(
    private val statsRepository: StatsRepository,
    private val ruleRepository: RuleRepository,
    private val settings: Settings
): ViewModel() {

    private val _state = MutableStateFlow(initialState())
    val uiState: StateFlow<StatsUiState> = _state.asStateFlow()

    private val actions = Channel<StatsAction>(Channel.BUFFERED)

    private val _messages = Channel<UiText>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    init {
        viewModelScope.launch {
            actions.receiveAsFlow().collect { action -> handle(action) }
        }
        onAction(StatsAction.Reload)
    }

    fun onAction(action: StatsAction) {
        // full buffer means that handle() gets stuck
        actions.trySend(action)
            .onFailure { cause -> Timber.w(cause, "Action dropped: %s", action) }
    }

    /* Internal */

    private suspend fun handle(action: StatsAction) {
        when (action) {
            is StatsAction.SelectPeriod -> loadStats(period = action.period, persist = true)
            is StatsAction.Reload -> reload()
            is StatsAction.UnblockNumber -> unblockNumber(action.number)
        }
    }

    private fun initialState(): StatsUiState {
        val name = settings.getString(Metadata.STATS_PERIOD)
        return StatsUiState(StatsPeriod.entries.firstOrNull { it.name == name } ?: StatsPeriod.TODAY)
    }

    private suspend fun loadStats(period: StatsPeriod, persist: Boolean) {
        withContext(Dispatchers.IO) {
            suspendRunCatching { statsRepository.loadStats(period).await() }
        }
            .onSuccess { data ->
                if (persist) settings.setString(Metadata.STATS_PERIOD, period.name)
                _state.update { it.copy(period = period, statsData = data) }
            }
            .onFailure { ex ->
                Utils.logError(TAG, "Failed to load statistics", ex)
                showMessage(R.string.ui_event_failed)
            }
    }

    private suspend fun reload() {
        loadStats(period = _state.value.period,  persist = false)
    }

    /**
     * Unblock the specified number, reload statistics.
     */
    private suspend fun unblockNumber(number: String) {
        val period = _state.value.period
        withContext(Dispatchers.IO) {
            suspendRunCatching {
                ruleRepository.deleteRuleByNumber(number)
                    .andThen(statsRepository.loadStats(period))
                    .await()
            }
        }
            .onSuccess { data ->
                _state.update { it.copy(period = period, statsData = data) }
                showMessage(R.string.number_removed, number)
            }
            .onFailure { ex ->
                Utils.logError(TAG, "Failed to unblock number", ex)
                showMessage(R.string.ui_event_failed)
            }
    }

    private fun showMessage(@StringRes resId: Int, vararg args: Any) {
        _messages.trySend(UiText(resId = resId, args = args))
    }

    companion object {
        private const val TAG = "StatsViewModelKt"
    }
}
