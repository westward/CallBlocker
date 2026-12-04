package ua.cv.westward.blocker.ui.calllog

import android.net.Uri
import ua.cv.westward.blocker.model.entity.CallLogEntity
import ua.cv.westward.blocker.utils.ContactInfo

sealed interface CallDisplayItem {

    data class Header(val dateLabel: String) : CallDisplayItem

    data class Call(
        /** Consecutive calls from the same caller, most recent first; never empty. */
        val calls: List<CallLogEntity>,
        val contactInfo: ContactInfo?,
        /** Position of this item within its day-section (0-based). */
        val indexInSection: Int,
        /** Total number of items in this day-section. */
        val sectionCount: Int,
    ) : CallDisplayItem {

        /** The most recent call of the group; the row shows it. */
        val entity: CallLogEntity
            get() = calls.first()

        /** Number of consecutive calls from the same caller. */
        val sequenceCount: Int
            get() = calls.size

        val displayName: String
            get() = contactInfo?.displayName ?: entity.phoneNumber.orEmpty()

        val photoUri: Uri?
            get() = contactInfo?.photoUri
    }
}
