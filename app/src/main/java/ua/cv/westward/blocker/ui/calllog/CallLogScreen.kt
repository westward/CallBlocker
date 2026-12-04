package ua.cv.westward.blocker.ui.calllog

import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxDefaults
import androidx.compose.material3.SwipeToDismissBoxState
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch
import ua.cv.westward.blocker.R
import ua.cv.westward.blocker.model.entity.CallLogEntity
import ua.cv.westward.blocker.model.entity.CallLogEntity.TYPE_BLOCKED
import ua.cv.westward.blocker.model.entity.CallLogEntity.TYPE_INCOMING
import ua.cv.westward.blocker.model.entity.CallLogEntity.TYPE_MISSED
import ua.cv.westward.blocker.model.entity.CallLogEntity.TYPE_OUTGOING
import ua.cv.westward.blocker.ui.calllog.CallLogAction.AddContact
import ua.cv.westward.blocker.ui.calllog.CallLogAction.Block
import ua.cv.westward.blocker.ui.calllog.CallLogAction.CallBack
import ua.cv.westward.blocker.ui.calllog.CallLogAction.CopyNumber
import ua.cv.westward.blocker.ui.calllog.CallLogAction.Delete
import ua.cv.westward.blocker.ui.calllog.CallLogAction.FindInBrowser
import ua.cv.westward.blocker.ui.calllog.CallLogAction.Whitelist
import ua.cv.westward.blocker.ui.component.ContactInitialsDrawable
import ua.cv.westward.blocker.ui.compose.AppTheme
import ua.cv.westward.blocker.ui.sms.list.TimeFormatter
import ua.cv.westward.blocker.utils.DateUtils
import kotlin.math.abs
import kotlin.random.Random

private data class CallTypeUi(
    @DrawableRes val icon: Int,
    @StringRes val label: Int,
    val color: Color
)

private data class MenuEntry(
    @StringRes val label: Int,
    @DrawableRes val icon: Int,
    val action: CallLogAction
)

private val timeFormatter = TimeFormatter()

@Composable
fun CallLogContent(data: CallLogData, onAction: (CallLogAction) -> Unit, modifier: Modifier = Modifier) {
    if (data.items.isEmpty()) {
        if (data.loadFailed) {
            ErrorView(onAction, modifier = modifier)
        } else {
            EmptyView(data.hiddenByFilter, modifier = modifier)
        }
    } else {
        CallList(data.items, onAction, modifier = modifier)
    }
}

@Composable
fun DeleteRangeDialog(
    options: List<DeleteOption>,
    onConfirm: (DeleteOption) -> Unit,
    onDismiss: () -> Unit
) {
    var selected by remember { mutableIntStateOf(0) }
    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
        title = { Text(stringResource(R.string.call_log_delete_title)) },
        text = {
            Column(Modifier.selectableGroup()) {
                options.forEachIndexed { index, option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.small)
                            .selectable(
                                selected = index == selected,
                                onClick = { selected = index },
                                role = Role.RadioButton
                            )
                            .padding(start = 4.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = index == selected, onClick = null)
                        Column(Modifier.padding(start = 16.dp)) {
                            Text(stringResource(option.range.labelRes))
                            Text(
                                text = pluralStringResource(
                                    R.plurals.call_log_delete_range_count, option.count, option.count
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(options[selected]) }) { Text(stringResource(R.string.delete)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@Composable
private fun CallList(items: List<CallDisplayItem>, onAction: (CallLogAction) -> Unit, modifier: Modifier = Modifier) {
    val listState = rememberLazyListState()
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        state = listState,
        contentPadding = WindowInsets.systemBars
            .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
            .add(WindowInsets(left = 8.dp, right = 8.dp, bottom = 8.dp + 80.dp))
            .asPaddingValues(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        for (item: CallDisplayItem in items) {
            when (item) {
                is CallDisplayItem.Header -> stickyHeader(key = "header_${item.dateLabel}") {
                    SectionHeader(item.dateLabel)
                }
                is CallDisplayItem.Call -> item(key = item.entity.id) {
                    val top = if (item.indexInSection == 0) 16.dp else 4.dp
                    val bottom = if (item.indexInSection == item.sectionCount-1) 16.dp else 4.dp
                    val shape = RoundedCornerShape(
                        topStart = top, topEnd = top,
                        bottomStart = bottom, bottomEnd = bottom
                    )
                    CallCard(item, shape, onAction)
                }
            }
        }
    }
}

@Composable
private fun CallCard(item: CallDisplayItem.Call, shape: Shape, onAction: (CallLogAction) -> Unit ) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        val scope = rememberCoroutineScope()
        // Not rememberSwipeToDismissBoxState(): it is saveable, so LazyColumn restores the dismissed
        // position when Undo brings the row back under the same key, and onDismiss fires again.
        val threshold = SwipeToDismissBoxDefaults.positionalThreshold
        val swipeState = remember {
            SwipeToDismissBoxState(SwipeToDismissBoxValue.Settled, threshold)
        }
        SwipeToDismissBox(
            state = swipeState,
            backgroundContent = { SwipeBackground(swipeState) },
            onDismiss = { direction ->
                when (direction) {
                    SwipeToDismissBoxValue.StartToEnd -> onAction(Block(item.entity.phoneNumber))
                    SwipeToDismissBoxValue.EndToStart -> onAction(Delete(item.entity))
                    SwipeToDismissBoxValue.Settled -> Unit
                }
                scope.launch { swipeState.reset() }
            }
        ) {
            Card(
                onClick = { expanded = true },
                shape = shape,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceBright)
            ) {
                CallRow(item, Modifier.padding(horizontal = 16.dp, vertical = 12.dp))
            }
        }
        CallCardMenu(expanded = expanded, item = item, onDismiss = {expanded = false}, onAction = onAction)
    }
}

@Composable
private fun SectionHeader(label: String) {
    Text(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary
    )
}

@Composable
private fun CallRow(item: CallDisplayItem.Call, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Avatar(item.displayName, item.photoUri)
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
                    modifier = Modifier.padding(start = 16.dp).widthIn(max = 140.dp),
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
private fun Avatar(name: String, photoUri: Uri?) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(colorResource(R.color.contact_background)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = ContactInitialsDrawable.extractInitials(name),
            color = colorResource(R.color.contact_initials)
        )
        AsyncImage(
            model = photoUri,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )
    }
}

@Composable
private fun CallCardMenu(
    expanded: Boolean,
    item: CallDisplayItem.Call,
    onDismiss: () -> Unit,
    onAction: (CallLogAction) -> Unit
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        val number = item.entity.phoneNumber
        val menu = listOf(
            MenuEntry(R.string.call_log_call_back, R.drawable.outline_call_24, CallBack(number)),
            MenuEntry(
                R.string.call_log_copy_number,
                R.drawable.outline_content_copy_24,
                CopyNumber(number)
            ),
            MenuEntry(
                R.string.call_log_add_to_contacts,
                R.drawable.outline_person_add_24,
                AddContact(number)
            ),
            MenuEntry(
                R.string.call_log_find_number,
                R.drawable.outline_person_search_24,
                FindInBrowser(number)
            ),
            MenuEntry(R.string.call_log_block_number, R.drawable.outline_block_24, Block(number)),
            MenuEntry(
                R.string.call_log_whitelist_number,
                R.drawable.outline_check_circle_24,
                Whitelist(number)
            ),
            MenuEntry(
                R.string.call_log_delete_number,
                R.drawable.outline_delete_24,
                Delete(item.entity)
            )
        )
        for ((label, icon, action) in menu) {
            DropdownMenuItem(
                text = { Text(stringResource(label)) },
                leadingIcon = { Icon(painterResource(icon), contentDescription = null) },
                onClick = {
                    onDismiss()
                    onAction(action)
                }
            )
        }
    }
}

@Composable
private fun SwipeBackground(swipeState: SwipeToDismissBoxState) {
    val toEnd = swipeState.dismissDirection == SwipeToDismissBoxValue.StartToEnd
    val bg = if (toEnd) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
    val fg = if (toEnd) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onError
    val icon = if (toEnd) R.drawable.outline_block_24 else R.drawable.outline_delete_24
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 4.dp)
            .drawBehind {
                val w = (abs(swipeState.requireOffset()) - 4.dp.toPx()).coerceAtLeast(0f)
                val x = if (toEnd) 0f else size.width - w
                drawRoundRect(
                    color = bg,
                    topLeft = Offset(x, 0f),
                    size = Size(w, size.height),
                    cornerRadius = CornerRadius(size.height / 2)
                )
            }
            .padding(horizontal = 24.dp),
        contentAlignment = if (toEnd) Alignment.CenterStart else Alignment.CenterEnd
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = fg
        )
    }
}

@Composable
private fun EmptyView(hiddenByFilter: Boolean, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_call_empty),
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = Color.Unspecified
        )
        Text(
            text = stringResource(if (hiddenByFilter) R.string.call_log_empty_filtered else R.string.no_call_logs),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ErrorView(onAction: (CallLogAction) -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(R.string.call_log_load_error),
            modifier = Modifier.padding(bottom = 16.dp),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        TextButton(
            onClick = { onAction(CallLogAction.Reload) },
        ) {
            Text(text = stringResource(R.string.reload))
        }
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

/* Preview */

private fun callEntityOf(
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

@Preview(showBackground = true, widthDp = 360, heightDp = 400)
@Composable
private fun PreviewCallList() {
    val items = listOf(
        CallDisplayItem.Header("Сегодня"),
        CallDisplayItem.Call(
            listOf(callEntityOf(1, "0503332200", TYPE_BLOCKED, 90)),
            null, 0, 3
        ),
        CallDisplayItem.Call(
            listOf(
                callEntityOf(2, "0501112233", TYPE_MISSED),
                callEntityOf(5, "0501112233", TYPE_MISSED),
            ),
            null, 1, 3
        ),
        CallDisplayItem.Call(
            listOf(callEntityOf(3, "0677654321", TYPE_OUTGOING, 245)),
            null, 2, 3
        ),
        CallDisplayItem.Header("Вчера"),
        CallDisplayItem.Call(
            listOf(callEntityOf(4, "0441234567")),
            null, 0, 1
        )
    )
    val data = CallLogData(items, hiddenByFilter = false, loadFailed = false)
    AppTheme { CallLogContent(data, {}) }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 200)
@Composable
private fun PreviewEmptyList() {
    val data = CallLogData(listOf(), hiddenByFilter = false, loadFailed = false)
    AppTheme { CallLogContent(data, {}) }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 200)
@Composable
private fun PreviewFilteredList() {
    val data = CallLogData(listOf(), hiddenByFilter = true, loadFailed = false)
    AppTheme { CallLogContent(data, {}) }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 200)
@Composable
private fun PreviewError() {
    val data = CallLogData(listOf(), hiddenByFilter = false, loadFailed = true)
    AppTheme { CallLogContent(data, {}) }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 400)
@Composable
private fun PreviewDialog() {
    val options = listOf(
        DeleteOption(DeleteRange.ALL, 1, 3),
        DeleteOption(DeleteRange.BEFORE_PREV_MONTH, 2, 3),
        DeleteOption(DeleteRange.BEFORE_THIS_YEAR, 1, 2)
    )
    AppTheme { DeleteRangeDialog(options, {}, {}) }
}
