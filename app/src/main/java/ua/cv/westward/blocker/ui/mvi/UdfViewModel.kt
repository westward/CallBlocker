package ua.cv.westward.blocker.ui.mvi

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.onFailure
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import ua.cv.westward.blocker.R
import ua.cv.westward.blocker.ui.mvi.UiMessage.Kind
import ua.cv.westward.blocker.utils.brief
import ua.cv.westward.blocker.utils.suspendRunCatching

/**
 * Base ViewModel for Kotlin screens: unidirectional data flow, MVI-like
 * (no pure reducer: [handle] performs side effects and updates the state itself).
 *
 * Flows:
 * 1. State, VM -> View: [uiState], changed only through [updateState].
 * 2. Actions, View -> VM: [onAction] queues an action, [handle] processes it.
 *    Actions are handled according to the [Lane] strategies, defined per-action.
 * 3. Navigation, VM -> View: [navigation], one-off, sent by [navigate].
 * 4. Messages, VM -> View: [messages], one-off snackbars, sent by [showMessage].
 *
 * A failing action does not terminate the actions flow: the error goes to [onActionError]
 * (logs it and shows a generic error message by default) and the next action is handled.
 * Dropped actions, navigation and messages are logged.
 *
 * Concurrency: everything runs on the main thread, so there are no thread races.
 * But coroutines interleave at every suspension point. Order is guaranteed
 * only within one lane, so:
 * - actions that write the same part of the state must go through the same lane;
 * - inside [updateState] write only the fields the action owns, and do not carry values
 *   read before a suspension point across it (they may be stale by then).
 *
 * @param S screen state, normally an immutable data class.
 * @param A UI actions (events).
 * @param N navigation destinations, `Nothing` if the screen does not navigate.
 */
abstract class UdfViewModel<S: Any, A: Any, N: Any>(initialState: S) : ViewModel()  {

    protected open val logTag: String = javaClass.simpleName

    // 1. State: VM -> View
    private val  _uiState = MutableStateFlow(initialState)
    val uiState: StateFlow<S> = _uiState.asStateFlow()
    protected val currentState: S get() = _uiState.value
    protected fun updateState(reducer: S.() -> S) = _uiState.update { it.reducer() }

    // 2. Actions: View -> VM, through lanes
    private val lanes = mutableMapOf<Lane, Channel<A>>()

    fun onAction(action: A) {
        laneChannel(laneFor(action))
            .trySend(action)
            .onFailure { cause -> logWarn("$action action dropped", cause) }
    }

    protected open fun laneFor(action: A): Lane = Lane.Serial

    // UNDISPATCHED runs the collector immediately, up to its first suspension (waiting on the channel).
    // Otherwise, a trySend right after laneChannel() loses the very first action on a RENDEZVOUS channel.
    private fun laneChannel(lane: Lane): Channel<A> = lanes.getOrPut(lane) {
        val channel = Channel<A>(lane.capacity)
        viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
            lane.consume(channel.receiveAsFlow()) { action ->
                suspendRunCatching { handle(action) }
                    .onFailure { error -> onActionError(action, error) }
            }
        }
        channel
    }

    @Suppress("kotlin:S6313") // protected, called only by the base inside viewModelScope
    protected abstract suspend fun handle(action: A)

    protected open fun onActionError(action: A, error: Throwable) {
        logError("$action action failure", error)
        showMessage(Kind.ERROR, R.string.ui_event_failed)
    }

    // 3. Navigation: VM - > View
    private val _navigation = Channel<N>(Channel.BUFFERED)
    val navigation: Flow<N> = _navigation.receiveAsFlow()

    protected fun navigate(destination: N) {
        _navigation.trySend(destination)
            .onFailure { cause -> logWarn("Navigation to $destination dropped", cause) }
    }

    // 4. Messages: VM -> View
    private val _messages = Channel<UiMessage<A>>(Channel.BUFFERED)
    val messages: Flow<UiMessage<A>> = _messages.receiveAsFlow()

    protected fun showMessage(message: UiMessage<A>) {
        _messages.trySend(message)
            .onFailure { cause -> logWarn("Message $message dropped", cause) }
    }

    protected fun showMessage(kind: Kind, @StringRes resId: Int, vararg args: Any) =
        showMessage(UiMessage(kind, resId, *args))

    // 5. Utility
    protected fun logError(message: String, error: Throwable? = null) =
        Timber.tag(logTag).e(if (error == null) message else "$message, ${error.brief}")

    protected fun logWarn(message: String, error: Throwable? = null) =
        Timber.tag(logTag).w(if (error == null) message else "$message, ${error.brief}")
}
