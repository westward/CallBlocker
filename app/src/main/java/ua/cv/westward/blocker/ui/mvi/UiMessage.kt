package ua.cv.westward.blocker.ui.mvi

import android.os.SystemClock
import androidx.annotation.StringRes

/**
 * Snackbar UI message.
 */
data class UiMessage<A: Any>(
    val kind: Kind = Kind.INFO,
    val text: UiText,
    val button: Button<A>? = null,
    val createdAt: Long = SystemClock.elapsedRealtime()
) {
    constructor(kind: Kind = Kind.INFO, @StringRes resId: Int, vararg args: Any):
            this(kind, UiText(resId, *args))

    constructor(kind: Kind = Kind.INFO, text: String):
            this(kind, UiText(text))

    /**
     * A kind of snackbar message, to represent different styles.
     */
    enum class Kind { INFO, ERROR }

    /**
     * Optional action button on snackbar.
     */
    data class Button<A: Any>(
        val label: UiText,
        val action: A
    )
}
