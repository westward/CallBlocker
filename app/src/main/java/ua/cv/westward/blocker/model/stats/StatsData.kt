package ua.cv.westward.blocker.model.stats

import kotlin.math.roundToInt

data class StatsData(
    val period: StatsPeriod,
    val blockedTotal: Int,
    val passedTotal: Int,
    val blockedSms: Int,
    val blockedCalls: Int,
    val passedSms: Int,
    val passedCalls: Int,
    val blacklistSize: Int,
    val chartEntries: List<BarChartEntry>,
    val topOffenders: List<TopOffender>
) {
    val blockRatePercent: Int
        get() {
            val total = blockedTotal + passedTotal
            return if (total == 0) 0 else (blockedTotal * 100f / total).roundToInt()
        }
}
