package ua.cv.westward.blocker.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import ua.cv.westward.blocker.R
import ua.cv.westward.blocker.model.stats.BarChartEntry
import ua.cv.westward.blocker.model.stats.StatsData
import ua.cv.westward.blocker.model.stats.StatsPeriod
import ua.cv.westward.blocker.model.stats.TopOffender
import ua.cv.westward.blocker.ui.component.BlockStatsBarChart
import ua.cv.westward.blocker.ui.compose.AppTheme

@Composable
fun StatsScreen(state: StatsUiState, onAction: (StatsAction) -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(
                WindowInsets.systemBars
                    .only(WindowInsetsSides.Bottom)
                    .add(WindowInsets(
                        left = 16.dp, right = 16.dp, top = 8.dp,
                        bottom = 8.dp + dimensionResource(R.dimen.bottom_nav_height)
                    ))
                    .asPaddingValues()
            ),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        StatsFilter(state, onAction)
        CardsRow1(state.statsData)
        CardsRow2(state.statsData)
        StatsChart(state.statsData?.chartEntries.orEmpty())
        TopOffenders(state.statsData?.topOffenders.orEmpty(), onAction)
    }
}

@Composable
private fun StatsFilter(
    state: StatsUiState,
    onAction: (StatsAction) -> Unit
) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        StatsPeriod.entries.forEach { period ->
            FilterChip(
                selected = period == state.period,
                onClick = { onAction(StatsAction.SelectPeriod(period)) },
                label = { Text(period.label()) }
            )
        }
    }
}

@Composable
private fun CardsRow1(data: StatsData?) {
    Row(
        modifier = Modifier.height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        StatsCard(
            title = stringResource(R.string.stats_hero_blocked_title),
            value = data?.blockedTotal?.toString() ?: "-",
            subValue = data?.let {
                stringResource(R.string.stats_sms_calls_split,it.blockedSms, it.blockedCalls)
            } ?: "",
            color = MaterialTheme.colorScheme.errorContainer,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        )
        StatsCard(
            title = stringResource(R.string.stats_hero_passed_title),
            value = data?.passedTotal?.toString() ?: "-",
            subValue = data?.let {
                stringResource(R.string.stats_sms_calls_split,it.passedSms, it.passedCalls)
            } ?: "",
            color = MaterialTheme.colorScheme.tertiaryContainer,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        )
    }
}

@Composable
private fun CardsRow2(data: StatsData?) {
    Row(
        modifier = Modifier.height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        StatsCard(
            title = stringResource(R.string.stats_hero_block_rate_title),
            value = data?.let { it.blockRatePercent.toString() + "%" } ?: "-",
            subValue = data?.let {
                stringResource(R.string.stats_block_rate_sub,it.blockedTotal + it.passedTotal)
            } ?: "",
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        )
        StatsCard(
            title = stringResource(R.string.stats_hero_blacklist_title),
            value = data?.blacklistSize?.toString() ?: "-",
            subValue = stringResource(R.string.stats_blacklist_sub),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        )
    }
}

@Composable
private fun StatsCard(title: String, value: String, subValue: String, color: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(color)
    ) {
        Column(
            modifier = Modifier.padding(12.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.labelMedium)
            Text(text = value, style = MaterialTheme.typography.headlineMedium)
            Text(text = subValue, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun StatsChart(entries: List<BarChartEntry>) {
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp)) {
            if (entries.isEmpty()) {
                Text(
                    text = stringResource(R.string.stats_chart_no_data),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            } else {
                ChartLegend()
                AndroidView(
                    factory = { context -> BlockStatsBarChart(context) },
                    update = { chart -> chart.setEntries(entries) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                )
            }
        }
    }
}

@Composable
private fun TopOffenders(entries: List<TopOffender>, onAction: (StatsAction) -> Unit) {
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp)) {
            if (entries.isEmpty()) {
                Text(
                    text = stringResource(R.string.stats_top_offenders_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            } else {
                Text(
                    text = stringResource(R.string.stats_top_offenders_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                entries.forEachIndexed { index, offender ->
                    TopOffenderItem(index, offender, onAction)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TopOffenderItem(index: Int, offender: TopOffender, onAction: (StatsAction) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = (index + 1).toString(),
            modifier = Modifier.width(28.dp),
            textAlign = TextAlign.Center
        )
        Column(modifier = Modifier
            .weight(1f)
            .padding(start = 4.dp)) {
            Text(
                text = offender.displayName,
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                text = pluralStringResource(R.plurals.stats_times_blocked, offender.blockedCount, offender.blockedCount),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        val tooltip = stringResource(R.string.sms_detail_fab_unblock_number)
        TooltipBox(
            positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
            tooltip = { PlainTooltip { Text(tooltip) } },
            state = rememberTooltipState()
        ) {
            FilledTonalIconButton(
                onClick = {
                    offender.phoneNumber?.let { number ->
                        onAction(StatsAction.UnblockNumber(number))
                    }
                },
                enabled = offender.phoneNumber != null,
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_check_circle),
                    contentDescription = tooltip
                )
            }
        }
    }
}

/* Extension functions, Helpers */

@Composable
private fun ColumnScope.ChartLegend() {
    Row(
        modifier = Modifier
            .align(Alignment.End)
            .padding(bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .background(MaterialTheme.colorScheme.errorContainer)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = stringResource(R.string.stats_legend_blocked),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelSmall
        )
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .size(12.dp)
                .background(MaterialTheme.colorScheme.tertiaryContainer)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = stringResource(R.string.stats_legend_passed),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelSmall,
        )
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

private val previewPeriod = StatsPeriod.WEEK

private val previewStatsWeek = StatsData(
    previewPeriod,
    42, 118,     // blockedTotal, passedTotal
    30, 12,      // blockedSms, blockedCalls
    95, 23,      // passedSms, passedCalls
    17,          // blacklistSize
    listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        .mapIndexed { i, day -> BarChartEntry(day, (i * 3) % 10, 10 + i * 2) },
    listOf(
        TopOffender("+380501234567", "1234567", 12),
        TopOffender("+380671112233", "John Week", 7),
        TopOffender("+380930001122", "+380930001122", 3),
    )
)

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun PreviewStats() {
    val state = StatsUiState(period = previewPeriod, statsData = previewStatsWeek)
    AppTheme{ StatsScreen(state, {})  }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun PreviewStatsEmpty() {
    val state = StatsUiState(period = previewPeriod, statsData = null)
    AppTheme{ StatsScreen(state, {}) }
}
