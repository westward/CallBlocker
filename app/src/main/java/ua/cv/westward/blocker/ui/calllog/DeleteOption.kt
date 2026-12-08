package ua.cv.westward.blocker.ui.calllog

/**
 * One selectable row of the call log delete dialog: a range, the exact cutoff that was
 * computed for it, and how many calls fall below that cutoff.
 *
 * The cutoff is carried rather than recomputed so the count shown to the user and the
 * rows actually deleted describe the same set, even if the dialog is open across a
 * midnight or month boundary.
 */
data class DeleteOption(val range: DeleteRange, val cutoff: Long, val count: Int)
