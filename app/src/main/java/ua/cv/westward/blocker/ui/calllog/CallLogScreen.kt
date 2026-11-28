package ua.cv.westward.blocker.ui.calllog

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ua.cv.westward.blocker.R
import ua.cv.westward.blocker.model.entity.CallLogEntity
import ua.cv.westward.blocker.model.entity.CallLogEntity.TYPE_BLOCKED
import ua.cv.westward.blocker.model.entity.CallLogEntity.TYPE_INCOMING
import ua.cv.westward.blocker.model.entity.CallLogEntity.TYPE_MISSED
import ua.cv.westward.blocker.model.entity.CallLogEntity.TYPE_OUTGOING
import ua.cv.westward.blocker.ui.compose.AppTheme
import ua.cv.westward.blocker.ui.sms.list.TimeFormatter
import ua.cv.westward.blocker.utils.DateUtils

private data class CallTypeUi(
    @DrawableRes val icon: Int,
    @StringRes val label: Int,
    val color: Color
)

private val timeFormatter = TimeFormatter()

@Composable
private fun CallRow(item: CallDisplayItem.Call, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Avatar()
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Row {
                Text(
                    text = item.displayName,
                    modifier = Modifier.weight(1f).padding(start = 16.dp),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = timeFormatter.formatTimestamp( item.entity.timestamp ),
                    modifier = Modifier.widthIn(max = 140.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.MiddleEllipsis
                )
            }
            val type = callType(item.entity)
            if (type != null ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(type.icon),
                        contentDescription = null,
                        modifier = Modifier.padding(start = 16.dp).size(16.dp),
                        tint = Color.Unspecified
                    )
                    Text(
                        text = stringResource(type.label),
                        modifier = Modifier.padding(start = 8.dp),
                        color = type.color,
                        style = MaterialTheme.typography.bodyMedium

                    )
                    if (item.entity.duration > 0 ) {
                        Text(
                            text = DateUtils.formatDuration( item.entity.duration ),
                            modifier = Modifier.padding(start = 8.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    if (item.sequenceCount > 1) {
                        Text(
                            text = "(${item.sequenceCount})",
                            modifier = Modifier.padding(start = 8.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Avatar() {
    Box(
        modifier = Modifier
            .size(40.dp)
            .background(MaterialTheme.colorScheme.primaryContainer)
    ) {
    }
}

@Composable
private fun callType(entity: CallLogEntity): CallTypeUi? {
    if (entity.isBlacklisted) return CallTypeUi(
        R.drawable.outline_phone_cancel_24,
        R.string.call_type_blacklist,
        colorResource(R.color.color_blocked)
    )

    return when (entity.callType) {
        TYPE_INCOMING -> CallTypeUi(
            R.drawable.outline_phone_callback_24,
            R.string.call_type_incoming,
            colorResource(R.color.color_incoming)
        )
        TYPE_OUTGOING -> CallTypeUi(
            R.drawable.outline_phone_forwarded_24,
            R.string.call_type_outgoing,
            colorResource(R.color.color_outgoing)
        )
        TYPE_MISSED -> CallTypeUi(
            R.drawable.outline_phone_missed_24,
            R.string.call_type_missed,
            colorResource(R.color.color_missed)
        )
        TYPE_BLOCKED -> CallTypeUi(
            R.drawable.outline_phone_cancel_24,
            R.string.call_type_blocked,
            colorResource(R.color.color_blocked)
        )
        else -> null
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 64)
@Composable
private fun PreviewCallRow() {
    val now = System.currentTimeMillis()
    val entity = CallLogEntity(1,"0991234567", now, TYPE_INCOMING,
        false, 90, false,false)
    val item = CallDisplayItem.Call(entity, null, 0, 1, 3)
    AppTheme { CallRow(item) }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 64)
@Composable
private fun PreviewBlacklistRow() {
    val now = System.currentTimeMillis()
    val entity = CallLogEntity(1,"0991234567", now+100000, TYPE_INCOMING,
        false, 0, true,false)
    val item = CallDisplayItem.Call(entity, null, 0, 1, 3)
    AppTheme { CallRow(item) }
}
