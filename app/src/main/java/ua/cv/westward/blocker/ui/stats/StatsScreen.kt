package ua.cv.westward.blocker.ui.stats

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import ua.cv.westward.blocker.R
import ua.cv.westward.blocker.model.stats.StatsPeriod
import ua.cv.westward.blocker.ui.compose.AppTheme

@Composable
fun StatsScreen(state: StatsUiState, onAction: (StatsAction) -> Unit) {
    Column(
        modifier = Modifier.verticalScroll(rememberScrollState())
    ) {
        // filter chips
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState())
        ) {
            StatsPeriod.entries.forEach { period ->
                FilterChip(
                    selected = period == state.period,
                    onClick = { onAction(StatsAction.SelectPeriod(period)) },
                    label = { Text(period.label()) }
                )
            }
        }
        // 4 cards 2x2
        Row(
        ) {
            StatsCard(
                title = stringResource(R.string.stats_hero_blocked_title),
                value = "",
                subValue = "",
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.weight(1f)
            )
            StatsCard(
                title = stringResource(R.string.stats_hero_passed_title),
                value = "",
                subValue = "",
                color = MaterialTheme.colorScheme.tertiaryContainer,
                modifier = Modifier.weight(1f)
            )
        }
        Row() {
            StatsCard(
                title = stringResource(R.string.stats_hero_block_rate_title),
                value = "",
                subValue = "",
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.weight(1f)
            )
            StatsCard(
                title = stringResource(R.string.stats_hero_blacklist_title),
                value = "",
                subValue = "",
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun StatsCard(title: String, value: String, subValue: String, color: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(color)
    ) {
        Column(

        ) {
            Text(text = title)
            Text(text = value)
            Text(text = subValue)
        }
    }
}

@Composable
private fun StatsPeriod.label(): String {
    return stringResource( when (this) {
        StatsPeriod.TODAY -> R.string.stats_period_today
        StatsPeriod.WEEK -> R.string.stats_period_7days
        StatsPeriod.MONTH -> R.string.stats_period_30days
        StatsPeriod.ALL -> R.string.stats_period_all
    })
}

/* Preview */

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun PreviewStats() {
    val state = StatsUiState(period = StatsPeriod.MONTH)
    AppTheme{ StatsScreen(state) {} }
}
