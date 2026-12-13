package ua.cv.westward.blocker.ui.mvi

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest

/**
 * Strategy of how the actions of one lane are passed to the handler.
 * [capacity] configures the lane's channel, [run] collects it.
 */
interface Lane {
    val capacity: Int
    suspend fun <A> run(actions: Flow<A>, handle: suspend (A) -> Unit) =
        actions.collect { handle(it) }

    /** One by one, in order, nothing is lost (like Rx concatMap). */
    object Serial : Lane {
        override val capacity = Channel.BUFFERED
    }

    /** A new action cancels the one in progress (like Rx switchMap). */
    object Latest : Lane {
        override val capacity = Channel.BUFFERED
        override suspend fun <A> run(actions: Flow<A>, handle: suspend (A) -> Unit) =
            actions.collectLatest { handle(it) }
    }

    /** Handle only if idle, drop action otherwise (like exhaustMap). */
    object Drop : Lane {
        override val capacity = Channel.RENDEZVOUS
    }
}
