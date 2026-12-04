package ua.cv.westward.blocker.ui.calllog

import ua.cv.westward.blocker.model.entity.CallLogEntity
import ua.cv.westward.blocker.model.entity.CallLogEntity.TYPE_INCOMING
import kotlin.random.Random

internal fun callEntityOf(
    id: Long,
    phone: String,
    type: Int = TYPE_INCOMING,
    duration: Int = 0
): CallLogEntity {
    return CallLogEntity(
        id,
        phone,
        System.currentTimeMillis() -Random.nextLong(3_000_000, 7_000_001),
        type,
        false,
        duration,
        false,
        false
    )
}
