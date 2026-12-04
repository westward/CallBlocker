package ua.cv.westward.blocker.ui.calllog

import android.content.Context
import ua.cv.westward.blocker.R
import ua.cv.westward.blocker.model.entity.CallLogEntity
import ua.cv.westward.blocker.model.entity.CallLogEntity.TYPE_BLOCKED
import ua.cv.westward.blocker.model.ui.ListFilter
import ua.cv.westward.blocker.model.ui.ListFilters
import ua.cv.westward.blocker.utils.ContactsUtils
import ua.cv.westward.blocker.utils.TimeRanges
import ua.cv.westward.blocker.utils.TimeSection

/**
 * Transforms a flat list of [CallLogEntity] items into a list of [CallDisplayItem]
 * with section headers.
 *
 * Calls are bucketed into 6 fixed time sections (Today, Yesterday, This Month,
 * Last Month, This Year, Older), mirroring the approach used by `SmsItemsTransformer`.
 * Consecutive calls from the same number are merged into one item with a count.
 * The input list is expected to be sorted by timestamp descending (most recent first).
 */
class CallLogItemsTransformer(private val context: Context) {

    /* CallGroup */

    private class CallGroup(first: CallLogEntity) {
        val calls = mutableListOf(first)
        val entity: CallLogEntity get() = calls.first()
    }

    /* Transformer */

    // Section header titles, indexed by TimeSection.ordinal
    private val sectionTitles = TimeSection.entries.map { it.title() }

    private fun TimeSection.title(): String = context.getString(
        when(this) {
            TimeSection.TODAY -> R.string.list_section_today
            TimeSection.YESTERDAY -> R.string.list_section_yesterday
            TimeSection.THIS_MONTH -> R.string.list_section_this_month
            TimeSection.PREV_MONTH -> R.string.list_section_prev_month
            TimeSection.THIS_YEAR -> R.string.list_section_this_year
            TimeSection.OLDER -> R.string.list_section_older
        }
    )

    /**
     * Transforms a flat list of [CallLogEntity] items into a list of [CallDisplayItem]
     * with section headers.
     * The input list is expected to be sorted by timestamp descending (most recent first).
     */
    fun fromCallList(calls: List<CallLogEntity>, filter: ListFilter): List<CallDisplayItem> {
        if (calls.isEmpty()) return emptyList()

        val bounds = TimeRanges.Boundaries(System.currentTimeMillis())
        val result = mutableListOf<CallDisplayItem>()
        val accumulator = mutableListOf<CallGroup>()
        var section: TimeSection? = null

        for (item in calls) {
            if (!ListFilters.matchesCall(item.callType == TYPE_BLOCKED, filter)) continue

            val itemSection = TimeRanges.sectionOf(bounds, item.timestamp)
            if (section == null) {
                section = itemSection
            }
            if (itemSection != section) {
                appendGroupSection(result, section, accumulator)
                accumulator.clear()
                section = itemSection
            }

            if (accumulator.isNotEmpty()) {
                val lastGroup = accumulator.last()
                if (item.phoneNumber == lastGroup.entity.phoneNumber) {
                    lastGroup.calls += item
                    continue
                }
            }
            accumulator.add(CallGroup(item))
        }

        if (section == null) return emptyList()
        appendGroupSection(result, section, accumulator)
        return result
    }

    /**
     * Appends a section header and its call items to the result list.
     * Each [CallDisplayItem.Call] is annotated with its index and total count
     * within the section (for proper Material 3 segmented-corner styling).
     */
    private fun appendGroupSection(
        result: MutableList<CallDisplayItem>,
        section: TimeSection,
        items: List<CallGroup>
    ) {
        result.add(CallDisplayItem.Header(sectionTitles[section.ordinal]))
        items.forEachIndexed { index, group ->
            val info = ContactsUtils.getContactInfo(context, group.entity.phoneNumber)
            result.add(CallDisplayItem.Call(group.calls, info, index, items.size))
        }
    }
}
