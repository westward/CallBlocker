package ua.cv.westward.blocker.model.stats

/**
 * A row of getTopOffenders() DAO
 */
data class TopOffenderRow(
    val phoneNumber: String?,
    val blockedCount: Int
)

