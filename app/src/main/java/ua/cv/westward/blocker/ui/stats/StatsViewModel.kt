package ua.cv.westward.blocker.ui.stats

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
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
import ua.cv.westward.blocker.di.IoDispatcher
import ua.cv.westward.blocker.model.stats.StatsPeriod
import ua.cv.westward.blocker.persistence.repository.RuleRepository
import ua.cv.westward.blocker.persistence.repository.StatsRepository
import ua.cv.westward.blocker.persistence.settings.Metadata
import ua.cv.westward.blocker.persistence.settings.Settings
import ua.cv.westward.blocker.ui.mvi.UiMessage
import ua.cv.westward.blocker.ui.mvi.UiMessage.Kind
import ua.cv.westward.blocker.utils.Utils
import ua.cv.westward.blocker.utils.suspendRunCatching
import javax.inject.Inject

@HiltViewModel
class StatsViewModel @Inject constructor(
    private val statsRepository: StatsRepository,
    private val ruleRepository: RuleRepository,
    private val settings: Settings,
    @IoDispatcher
    private val ioDispatcher: CoroutineDispatcher
): ViewModel() {

    private val _state = MutableStateFlow(initialState())
    val uiState: StateFlow<StatsUiState> = _state.asStateFlow()

    private val actions = Channel<StatsAction>(Channel.BUFFERED)

    private val _messages = Channel<UiMessage<StatsAction>>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    init {
        viewModelScope.launch {
            actions.receiveAsFlow().collect { action ->
                suspendRunCatching { handle(action) }
                    .onFailure { ex ->
                        Utils.logError(TAG, "$action handler failure", ex)
                        showMessage(Kind.ERROR, R.string.ui_event_failed)
                    }
            }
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
        val stats = withContext(ioDispatcher) { statsRepository.loadStats(period).await() }
        if (persist) settings.setString(Metadata.STATS_PERIOD, period.name)
        _state.update { it.copy(period = period, statsData = stats) }
    }

    /**
     * Reloads statistics from database
     */
    private suspend fun reload() {
        loadStats(period = _state.value.period,  persist = false)
    }

    /**
     * Unblock the specified number, reload statistics.
     */
    private suspend fun unblockNumber(number: String) {
        val period = _state.value.period
        val stats = withContext(ioDispatcher) {
            ruleRepository.deleteRuleByNumber(number)
                .andThen(statsRepository.loadStats(period))
                .await()
        }
        _state.update { it.copy(period = period, statsData = stats) }
        showMessage(Kind.INFO,R.string.number_removed, number)
    }

    private fun showMessage(kind: Kind, @StringRes resId: Int, vararg args: Any) {
        _messages.trySend(UiMessage(kind, resId, *args))
    }

    companion object {
        private const val TAG = "StatsViewModel"
    }
}
