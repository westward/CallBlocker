package ua.cv.westward.blocker.ui.calllog

import android.content.Context
import android.net.Uri
import androidx.annotation.StringRes
import androidx.core.net.toUri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.rx2.await
import kotlinx.coroutines.withContext
import timber.log.Timber
import ua.cv.westward.blocker.AppConstants
import ua.cv.westward.blocker.R
import ua.cv.westward.blocker.di.IoDispatcher
import ua.cv.westward.blocker.model.entity.CallLogEntity
import ua.cv.westward.blocker.model.entity.RuleEntity
import ua.cv.westward.blocker.model.ui.ListFilter
import ua.cv.westward.blocker.persistence.repository.CallLogRepository
import ua.cv.westward.blocker.persistence.repository.RuleRepository
import ua.cv.westward.blocker.persistence.settings.Metadata
import ua.cv.westward.blocker.persistence.settings.Settings
import ua.cv.westward.blocker.ui.calllog.CallLogNavigation.FindInBrowser
import ua.cv.westward.blocker.ui.mvi.UiMessage
import ua.cv.westward.blocker.ui.mvi.UiMessage.Kind
import ua.cv.westward.blocker.ui.mvi.UiText
import ua.cv.westward.blocker.utils.Utils
import ua.cv.westward.blocker.utils.suspendRunCatching
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)

@HiltViewModel
class CallLogViewModelKt @Inject constructor(
    @ApplicationContext
    private val context: Context,
    private val callLogRepository: CallLogRepository,
    private val ruleRepository: RuleRepository,
    private val settings: Settings,
    @IoDispatcher
    private val ioDispatcher: CoroutineDispatcher
) : ViewModel() {
    // VM -> UI: UI state flow
    private val _state = MutableStateFlow(initialState())
    val uiState: StateFlow<CallLogUiState> = _state.asStateFlow()

    // VM -> UI: UI messages flow
    private val _messages = Channel<UiMessage<CallLogAction>>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    // VM -> UI: Navigation flow
    private val _navigation = Channel<CallLogNavigation>(Channel.BUFFERED)
    val navigation = _navigation.receiveAsFlow()

    // UI -> VM: actions flow
    private val actions = MutableSharedFlow<CallLogAction>(extraBufferCapacity = 32)

    private val filterFlow = _state.map { it.filter }.distinctUntilChanged()
    private val transformer = CallLogItemsTransformer(context)

    init {
        // UI Events flow
        viewModelScope.launch {
            actions.collect { action ->
                suspendRunCatching { handle(action) }
                    .onFailure { ex ->
                        Utils.logError(TAG, "$action handler failure", ex)
                        showMessage(Kind.ERROR,R.string.ui_event_failed)
                    }
            }
        }
        // Calls flow.
        // Listens as well on Reload action to re-subscribe to Room, i.e. reload the data.
        viewModelScope.launch {
            merge(
                filterFlow,
                actions.filterIsInstance<CallLogAction.Reload>().map { _state.value.filter }
            )
                .flatMapLatest { filter -> transformCallsWithFilter(filter) }
                .flowOn(ioDispatcher)
                .collect { data ->
                    _state.update { state -> state.copy(data = data) }
                }
        }
    }
    fun onAction(action: CallLogAction) {
        if (!actions.tryEmit(action)) {
            Timber.w("Action dropped: %s", action)
        }
        //todo make Utils.logWarn or extend function with +1 arg of error level
    }

    /* Internal */

    private suspend fun handle(action: CallLogAction) {
        when (action) {
            is CallLogAction.AddContact -> navigate(action.number,CallLogNavigation::AddContact)
            is CallLogAction.Block -> blockNumber(action.number)
            is CallLogAction.CallBack -> navigate(action.number,CallLogNavigation::CallBack)
            is CallLogAction.CopyNumber -> navigate(action.number, CallLogNavigation::CopyNumber)
            is CallLogAction.Delete -> deleteNumber(action.call)
            is CallLogAction.DeleteCallsAsk -> confirmDeleteRange()
            is CallLogAction.DeleteCalls -> deleteRange(action.option)
            is CallLogAction.FindInBrowser -> navigate(action.number) { number ->
                FindInBrowser((AppConstants.GOOGLE_SEARCH_URL + Uri.encode(number)).toUri())
            }
            is CallLogAction.Reload -> Unit  // handled by the calls flow
            is CallLogAction.ReloadBlockUnknown -> reloadBlockUnknown()
            is CallLogAction.SelectFilter -> selectFilter(action.filter)
            is CallLogAction.SetBlockUnknown -> setBlockUnknown(action.enabled)
            is CallLogAction.Unblock -> unblockNumber(action.number)
            is CallLogAction.Undelete -> undeleteNumber(action.call)
            is CallLogAction.Whitelist -> whitelistNumber(action.number)
        }
    }

    private fun initialState(): CallLogUiState {
        return CallLogUiState(
            filter = ListFilter.fromName(settings.getString(Metadata.CALL_LOG_FILTER)),
            data = CallLogData(),
            blockUnknownCallers = settings.getBoolean(Metadata.BLOCK_UNKNOWN_CALLERS)
        )
    }

    private suspend fun blockNumber(rawNumber: String?) {
        val number = validateNumber(rawNumber) ?: return
        withContext(ioDispatcher) {
            ruleRepository.addRule(
                RuleEntity.Builder()
                    .type( RuleEntity.TYPE_BLACKLIST )
                    .phoneNumber( number )
                    .blockCalls( true )
                    .blockSms( true )
                    .note( "Blocked from call log" )
                    .build()
            ).await()
        }
        showMessage(UiMessage(Kind.INFO,
            UiText(R.string.number_blocked, number),
            UiMessage.Button(
                UiText(R.string.undo),
                CallLogAction.Unblock(number)
            )
        ))
    }

    /**
     * Counts each delete range against a single `now`, then hands the surviving
     * options to the UI.
     *
     * The ranges are not always nested: in January "older than previous month" reaches
     * further back than "older than this year", and in February the two coincide. Sorting
     * by cutoff and dropping duplicates keeps the dialog ordered least-destructive-first
     * and free of identical rows in every month.
     */
    private suspend fun confirmDeleteRange() {
        val now = System.currentTimeMillis()
        val options: List<DeleteOption> = withContext(ioDispatcher) {
            val all = countFor(DeleteRange.ALL, now)
            val prevMonth = countFor(DeleteRange.BEFORE_PREV_MONTH, now)
            val thisYear = countFor(DeleteRange.BEFORE_THIS_YEAR, now)
            val candidates = listOf(thisYear, prevMonth, all ).sortedBy { it.cutoff }

            val result = mutableListOf<DeleteOption>()
            var previousCutoff = Long.MIN_VALUE
            for(option in candidates) {
                if (option.count == 0) continue
                if (option.cutoff == previousCutoff) continue
                result.add(option)
                previousCutoff = option.cutoff
            }
            result
        }

        if (options.isEmpty()) {
            showMessage(Kind.INFO,R.string.call_log_delete_nothing)
        } else {
            _navigation.trySend(CallLogNavigation.ConfirmDelete(options))
        }
    }

    private suspend fun countFor(range: DeleteRange, now: Long): DeleteOption {
        val cutoff = range.cutoff(now)
        val count = callLogRepository.countCallsOlderThan(cutoff).await()
        return DeleteOption(range, cutoff, count)
    }

    private suspend fun deleteRange(option: DeleteOption) {
        withContext(ioDispatcher) {
            callLogRepository.deleteCallsOlderThan(option.cutoff).await()
        }
        showMessage(UiMessage(Kind.INFO,
            UiText.Plural(R.plurals.call_log_deleted, option.count)
        ))
    }

    private suspend fun deleteNumber(call: CallLogEntity) {
        withContext(ioDispatcher) {
            callLogRepository.deleteCall(call).await()
        }
        showMessage(UiMessage(Kind.INFO,
            UiText(R.string.number_deleted, call.phoneNumber ?: context.getString(R.string.stats_hidden_number)),
            UiMessage.Button(
                UiText(R.string.undo),
                CallLogAction.Undelete(call)
            )
        ))
    }

    private fun navigate(number: String?, block: (String) -> CallLogNavigation) {
        if (number.isNullOrBlank()) {
            showMessage(Kind.INFO, R.string.action_number_hidden)
            return
        }
        _navigation.trySend(block(number))
    }

    private fun reloadBlockUnknown() {
        _state.update { it.copy(blockUnknownCallers = settings.getBoolean(Metadata.BLOCK_UNKNOWN_CALLERS)) }
    }

    private fun selectFilter(filter: ListFilter) {
        settings.setString(Metadata.CALL_LOG_FILTER, filter.name)
        _state.update { it.copy(filter = filter) }
    }

    private fun setBlockUnknown(enabled: Boolean) {
        settings.setBoolean(Metadata.BLOCK_UNKNOWN_CALLERS, enabled)
        _state.update { it.copy(blockUnknownCallers = enabled) }
        showMessage(UiMessage(Kind.INFO,
            UiText(if (enabled) R.string.call_log_block_unknown_on else R.string.call_log_block_unknown_off),
            UiMessage.Button(
                UiText(R.string.undo),
                CallLogAction.SetBlockUnknown(!enabled)
            )
        ))
    }

    private fun showMessage(kind: Kind, @StringRes resId: Int, vararg args: Any) {
        _messages.trySend(UiMessage(kind, resId, *args))
    }

    private fun showMessage(message: UiMessage<CallLogAction>) {
        _messages.trySend(message)
    }

    private fun transformCallsWithFilter(filter: ListFilter): Flow<CallLogData> = callLogRepository.allCalls()
        .map { calls ->
            val sectioned = transformer.fromCallList(calls, filter)
            CallLogData(
                items = sectioned,
                hiddenByFilter = calls.isNotEmpty() && sectioned.isEmpty()
            )
        }
        .catch { ex ->  //NOSONAR
            Utils.logError(TAG, "Failed to build sectioned call list", ex)
            showMessage(Kind.ERROR, R.string.call_log_load_error)
            emit(CallLogData(loadFailed = true))
        }

    private suspend fun unblockNumber(rawNumber: String?) {
        val number = validateNumber(rawNumber) ?: return
        withContext(ioDispatcher) {
            ruleRepository.deleteRuleByNumber(number).await()
        }
    }

    private suspend fun undeleteNumber(call: CallLogEntity) {
        withContext(ioDispatcher) {
            callLogRepository.insertCall(call).await()
        }
    }

    private fun validateNumber(number: String?): String? {
        if (number.isNullOrBlank()) {
            showMessage(Kind.INFO, R.string.action_number_hidden)
            return null
        }
        return number
    }

    private suspend fun whitelistNumber(rawNumber: String?) {
        val number = validateNumber(rawNumber) ?: return
        withContext(ioDispatcher) {
            ruleRepository.addRule(
                RuleEntity.Builder()
                    .type( RuleEntity.TYPE_WHITELIST )
                    .phoneNumber( number )
                    .blockCalls( false )
                    .blockSms( false )
                    .note( "Whitelisted from call log" )
                    .build()
            ).await()
        }
        showMessage(UiMessage(Kind.INFO,
            UiText(R.string.number_whitelisted, number),
            UiMessage.Button(
                UiText(R.string.undo),
                CallLogAction.Unblock(number)
            )
        ))
    }

    companion object {
        private const val TAG = "CallLogViewModel"
    }
}
