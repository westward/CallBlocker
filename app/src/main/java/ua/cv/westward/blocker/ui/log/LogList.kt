package ua.cv.westward.blocker.ui.log

import android.util.Log
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.LiveData
import ua.cv.westward.blocker.R
import ua.cv.westward.blocker.model.entity.LogEntity

fun bindLogList(view: ComposeView, log: LiveData<List<LogEntity>>, state: LiveData<LogState>) {
    view.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
    view.setContent {
        MaterialTheme(
            colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
        ) {
            val entries by log.observeAsState(emptyList())
            val autoScroll = state.observeAsState().value?.autoScroll ?: false
            LogList(entries, autoScroll)
        }
    }
}

@Composable
private fun LogList(entries: List<LogEntity>, autoScroll: Boolean, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        if (entries.isNotEmpty()) {
            LogItems(entries, autoScroll)
        } else {
            EmptyView()
        }
    }
}

@Composable
private fun LogItems(entries: List<LogEntity>, autoScroll: Boolean, modifier: Modifier = Modifier) {
    val listState = rememberLazyListState()
    LaunchedEffect(entries.size) {
        if (autoScroll) {
            listState.scrollToItem(entries.lastIndex)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        state = listState,
        contentPadding = WindowInsets.systemBars
            .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
            .asPaddingValues()
    ) {
        items(entries, key = {it.id} ) { item ->
            LogItem(item)
            HorizontalDivider()
        }
    }
}

@Composable
private fun LogItem(data: LogEntity, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = data.timestamp.toString(), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
            Text(text = data.tag, fontWeight = FontWeight.SemiBold)
        }
        Text(text = data.message, ) //color = data.level.color()
    }
}

@Composable
private fun EmptyView() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            painter = painterResource(R.drawable.outline_log_list_24),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            stringResource(R.string.log_no_entries),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/* Preview */

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun PreviewLog() {
    val time = System.currentTimeMillis()
    val entries = listOf(
        LogEntity(1, time,Log.DEBUG, "DebugTag", "x2 * y2 = z2"),
        LogEntity(2, time,Log.WARN, "AlphaTag", "Oops I did it again Oops I did it again Oops I did it again Oops I did it again Oops I did it again Oops I did it again Oops I did it again Oops I did it again Oops I did it again")
    )
    LogList( entries, false)
}

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun PreviewEmptyLog() {
    LogList( listOf(), false)
}
