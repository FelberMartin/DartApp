@file:OptIn(ExperimentalMaterial3Api::class)

package com.development_felber.dartapp.ui.screens.historydetails

import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.children
import androidx.hilt.navigation.compose.hiltViewModel
import com.development_felber.dartapp.data.persistent.database.Converters
import com.development_felber.dartapp.data.persistent.database.TestLegData
import com.development_felber.dartapp.data.persistent.database.finished_leg.FakeFinishedLegDao
import com.development_felber.dartapp.data.persistent.database.finished_leg.FinishedLeg
import com.development_felber.dartapp.ui.navigation.NavigationManager
import com.development_felber.dartapp.ui.shared.BackTopAppBar
import com.development_felber.dartapp.ui.shared.MyCard
import com.development_felber.dartapp.ui.theme.DartAppTheme
import com.development_felber.dartapp.util.extensions.toPrettyString
import com.development_felber.dartapp.util.graphs.filter.GamesLegFilter
import com.development_felber.dartapp.util.graphs.statistics.piechart.ServeDistributionStatistic
import com.development_felber.dartapp.views.chart.LineChart
import com.development_felber.dartapp.views.chart.PieChart
import com.development_felber.dartapp.views.chart.data.DataPoint
import com.development_felber.dartapp.views.chart.legend.Legend
import com.development_felber.dartapp.views.chart.util.ColorManager
import com.development_felber.dartapp.views.chart.util.DataSet
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@Composable
fun HistoryDetailsScreenEntry(
    viewModel: HistoryDetailsViewModel = hiltViewModel()
) {
    HistoryDetailsScreen(
        viewModel = viewModel,
        leg = viewModel.leg.observeAsState().value
    )
}

@Composable
fun HistoryDetailsScreen(
    viewModel: HistoryDetailsViewModel,
    leg: FinishedLeg?
) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = { BackTopAppBar(
            title = "History Details",
            onBackClicked = viewModel::navigateBack,
            scrollBehavior = scrollBehavior
        )},
        content = { innerPadding ->
            if (leg == null) {
                Box(
                    modifier = Modifier
                        .padding(innerPadding)
                        .fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else {
                Grid(
                    config = {
                        val spacing = 12.dp
                        val cellSize = (constraints.maxWidth.toDp() - spacing) / 2
                        repeat(2) { column(cellSize) }
                        repeat(6) { row(cellSize) }
                        gap(spacing)
                    },
                    modifier = Modifier
                        .padding(innerPadding)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                        .padding(top = 8.dp, bottom = 16.dp)
                ) {
                    ServeDistributionCard(
                        leg = leg,
                        modifier = Modifier.gridItem(row = 1, column = 1, columnSpan = 2)
                    )
                    KpiCard(
                        title = "Average",
                        value = String.format("%.1f", leg.average),
                        modifier = Modifier.gridItem(row = 2, column = 1)
                    )
                    KpiCard(
                        title = "First 9 Average",
                        value = String.format("%.1f", leg.nineDartsAverage()),
                        modifier = Modifier.gridItem(row = 2, column = 2)
                    )
                    KpiCard(
                        title = "Darts",
                        value = leg.dartCount.toString(),
                        modifier = Modifier.gridItem(row = 3, column = 1)
                    )
                    val doubleRate = if (leg.doubleAttempts > 0) {
                        String.format("%.0f%%", 100.0 / leg.doubleAttempts.toDouble())
                    } else "-"
                    KpiCard(
                        title = "Checkout",
                        value = Converters.toListOfInts(leg.servesList).lastOrNull()?.toString() ?: "-",
                        supportingText = "Double rate: $doubleRate",
                        modifier = Modifier.gridItem(row = 3, column = 2)
                    )
                    ServeProgressCard(
                        leg = leg,
                        modifier = Modifier.gridItem(row = 4, column = 1, columnSpan = 2, rowSpan = 2)
                    )
                    LegDateCard(
                        date = Converters.toLocalDateTime(leg.endTime),
                        modifier = Modifier.gridItem(row = 6, column = 1)
                    )
                    KpiCard(
                        title = "Duration",
                        value = Converters.toDuration(leg.durationSeconds).toPrettyString(),
                        modifier = Modifier.gridItem(row = 6, column = 2)
                    )
                }
            }
        }
    )
}

@Composable
private fun ServeDistributionCard(leg: FinishedLeg, modifier: Modifier = Modifier) {
    DetailElementCard(
        title = "Serve Distribution",
        modifier = modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            ServeDistributionChart(leg = leg)
        }
    }
}

@Composable
fun ServeDistributionChart(leg: FinishedLeg) {
    val dataSet = ServeDistributionStatistic.buildDataSet(listOf(leg), GamesLegFilter.all)
    val materialThemeBasedColorManager = ColorManager.materialThemeBasedColorManager()
    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { context ->
            val chart = PieChart(context).apply {
                colorManager = materialThemeBasedColorManager
                data = dataSet
            }
            val legend = Legend(context).apply {
                linkedChart = chart
            }
            object : LinearLayout(context) {
                override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
                    val chartSize = minOf(
                        View.MeasureSpec.getSize(heightMeasureSpec),
                        View.MeasureSpec.getSize(widthMeasureSpec) * 2 / 3
                    )
                    // Keep the pie square so its view doesn't add empty horizontal space.
                    chart.layoutParams.width = chartSize
                    chart.layoutParams.height = chartSize
                    super.onMeasure(widthMeasureSpec, heightMeasureSpec)
                }
            }.apply {
                orientation = LinearLayout.HORIZONTAL
                addView(chart, LinearLayout.LayoutParams(0, 0))
                addView(
                    legend,
                    LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                )
                gravity = Gravity.CENTER
            }
        },
        update = { layout ->
            val chart = layout.children.first { view -> view is PieChart } as PieChart
            chart.data = dataSet
        }
    )
}

@Composable
private fun DetailElementCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    MyCard(modifier = modifier) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize()
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
            )

            content()
        }
    }
}

@Composable
private fun LegDateCard(date: LocalDateTime, modifier: Modifier = Modifier) {
    SquareKpiCard(modifier = modifier) {
        Text(
            text = "Date",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        WeekdayLabel(date = date)
        DateAndTimeLabels(date = date)
    }
}

@Composable
private fun SquareKpiCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    MyCard(modifier = modifier.fillMaxSize()) {
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            content = content
        )
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    supportingText: String? = null,
    modifier: Modifier = Modifier
) {
    SquareKpiCard(modifier = modifier) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        if (supportingText != null) {
            Text(
                text = supportingText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun WeekdayLabel(
    date: LocalDateTime
) {
    val weekdayFormatter = DateTimeFormatter.ofPattern("EEE")

    Text(
        text = weekdayFormatter.format(date),
        color = MaterialTheme.colorScheme.primary,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun DateAndTimeLabels(
    date: LocalDateTime,
) {
    val dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = dateFormatter.format(date),
            style = MaterialTheme.typography.labelMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        Text(
            text = timeFormatter.format(date),
            style = MaterialTheme.typography.labelMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun ServeProgressCard(leg: FinishedLeg, modifier: Modifier = Modifier) {
    DetailElementCard(
        title = "Serve Progress",
        modifier = modifier.fillMaxSize()
    ) {
        val dataSet: DataSet = DataSet(Converters.toListOfInts(leg.servesList).mapIndexed { index, serve ->
            DataPoint(index + 1, serve)
        })
        dataSet.dataPointXType = DataSet.Type.NUMBER
        val materialThemeBasedColorManager = ColorManager.materialThemeBasedColorManager()

        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            factory = { context ->
                LineChart(context).apply {
                    yStartAtZero = true
                    verticalAutoPadding = false
                    topAutoPadding = true
                    showXAxisMarkers = false
                    showVerticalGrid = false
                    data = dataSet
                    colorManager = materialThemeBasedColorManager
                }
            },
            update = { chart -> chart.data = dataSet }
        )
    }
}


@Preview(name = "Phone", widthDp = 360, heightDp = 800)
@Preview(name = "Wide", widthDp = 840, heightDp = 900)
@Composable
fun PreviewHistoryDetailsScreen() {
    DartAppTheme() {
        val leg = TestLegData.createExampleLegs().first()
        HistoryDetailsScreen(
            viewModel = HistoryDetailsViewModel(NavigationManager(), FakeFinishedLegDao(fillWithTestData = true)),
            leg = leg
        )
    }
}
