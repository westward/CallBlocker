package ua.cv.westward.blocker.model.stats

data class BarChartEntry(
    val label: String,    // e.g. "14:00", "Mon", "15", "Jan"
    val blocked: Int,
    val passed: Int
)
