package ua.cv.westward.blocker.model.stats

/**
 * A single entry in the "Top offenders" list on the Stats screen.
 */
data class TopOffender(
    val phoneNumber: String?,
    val displayName: String,
    val blockedCount: Int
)
