package ua.cv.westward.blocker.ui.mvi

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import timber.log.Timber
import kotlin.time.Duration
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/**
 * Strategy of how the actions of one lane are passed to the handler.
 * [capacity] configures the lane's channel, [consume] collects it.
 */
interface Lane {
    val capacity: Int
    suspend fun <A> consume(actions: Flow<A>, handle: suspend (A) -> Unit) =
        actions.collect { handle(it) }

    /** One by one, in order, nothing is lost (like Rx concatMap). */
    object Serial : Lane {
        override val capacity = Channel.BUFFERED
    }

    /** A new action cancels the one in progress (like Rx switchMap). */
    object Latest : Lane {
        override val capacity = Channel.BUFFERED
        override suspend fun <A> consume(actions: Flow<A>, handle: suspend (A) -> Unit) =
            actions.collectLatest { handle(it) }
    }

    /** Handle only if idle, drop action otherwise (like exhaustMap). */
    object Drop : Lane {
        override val capacity = Channel.RENDEZVOUS
    }

    /** Handle throttled, actions coming faster than [window] are dropped (like Rx throttleFirst). */
    data class Throttle(
        val window: Duration,
        val timeSource: TimeSource = TimeSource.Monotonic
    ) : Lane {
        override val capacity = Channel.RENDEZVOUS
        override suspend fun <A> consume(actions: Flow<A>, handle: suspend (A) -> Unit) {
            var lastAccepted: TimeMark = timeSource.markNow() - window
            actions.collect { action ->
                if (lastAccepted.elapsedNow() >= window) {
                    lastAccepted = timeSource.markNow()
                    handle(action)
                } else {
                    Timber.tag("Throttle").w("$action action dropped")
                }
            }
        }
    }
}
