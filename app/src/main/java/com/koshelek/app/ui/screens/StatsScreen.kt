package com.koshelek.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.koshelek.app.data.AppData
import com.koshelek.app.data.Currencies
import com.koshelek.app.data.Formats
import com.koshelek.app.data.TxType
import com.koshelek.app.data.category
import com.koshelek.app.data.currencyOf
import com.koshelek.app.data.parentCategory
import com.koshelek.app.data.rootCategoryId
import com.koshelek.app.ui.components.ChartSlice
import com.koshelek.app.ui.components.DayBarsChart
import com.koshelek.app.ui.components.DonutChart
import com.koshelek.app.ui.components.EmptyState
import com.koshelek.app.ui.components.PeriodSwitcher
import com.koshelek.app.ui.components.ScreenTopBar
import com.koshelek.app.ui.components.SectionTitle
import com.koshelek.app.ui.transactionBaseCents
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters

private enum class StatsMode(val label: String) {
    WEEK("Неделя"),
    MONTH("Месяц"),
    YEAR("Год"),
}

private data class PeriodRange(
    val start: LocalDate,
    val endExclusive: LocalDate,
    val title: String,
)

private fun periodRange(mode: StatsMode, anchor: LocalDate): PeriodRange = when (mode) {
    StatsMode.WEEK -> {
        val start = anchor.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val end = start.plusWeeks(1)
        PeriodRange(start, end, Formats.rangeLabel(start, end))
    }
    StatsMode.MONTH -> {
        val month = YearMonth.from(anchor)
        val start = month.atDay(1)
        val end = start.plusMonths(1)
        PeriodRange(start, end, Formats.monthTitle(month))
    }
    StatsMode.YEAR -> {
        val start = LocalDate.of(anchor.year, 1, 1)
        val end = start.plusYears(1)
        PeriodRange(start, end, anchor.year.toString())
    }
}

@Composable
fun StatsScreen(data: AppData) {
    val today = LocalDate.now()
    var modeName by rememberSaveable { mutableStateOf(StatsMode.MONTH.name) }
    val mode = runCatching { StatsMode.valueOf(modeName) }.getOrDefault(StatsMode.MONTH)
    var anchorEpochDay by rememberSaveable { mutableLongStateOf(today.toEpochDay()) }
    val anchor = LocalDate.ofEpochDay(anchorEpochDay)
    var selectedTypeName by rememberSaveable { mutableStateOf(TxType.EXPENSE.name) }
    val selectedType = runCatching { TxType.valueOf(selectedTypeName) }.getOrDefault(TxType.EXPENSE)

    val range = periodRange(mode, anchor)
    val nextPeriodStart = when (mode) {
        StatsMode.WEEK -> range.start.plusWeeks(1)
        StatsMode.MONTH -> range.start.plusMonths(1)
        StatsMode.YEAR -> range.start.plusYears(1)
    }
    val canGoNext = !nextPeriodStart.isAfter(today)

    fun shiftPeriod(delta: Long) {
        anchorEpochDay = when (mode) {
            StatsMode.WEEK -> anchor.plusWeeks(delta)
            StatsMode.MONTH -> anchor.plusMonths(delta)
            StatsMode.YEAR -> anchor.plusYears(delta)
        }.toEpochDay()
    }

    val periodTransactions = data.transactions.filter {
        val date = Formats.toLocalDate(it.dateMillis)
        !date.isBefore(range.start) && date.isBefore(range.endExclusive)
    }
    val income = periodTransactions
        .filter { it.type == TxType.INCOME }
        .sumOf { transactionBaseCents(data, it) }
    val expense = periodTransactions
        .filter { it.type == TxType.EXPENSE }
        .sumOf { transactionBaseCents(data, it) }
    val net = income - expense
    val hasForeign = periodTransactions.any { data.currencyOf(it.accountId) != Currencies.BASE }

    val typeTransactions = periodTransactions.filter { it.type == selectedType }
    val slices = typeTransactions
        .groupBy { data.rootCategoryId(it.categoryId) }
        .map { (categoryId, transactions) ->
            val category = data.category(categoryId)
            ChartSlice(
                label = category?.name ?: "Без категории",
                value = transactions.sumOf { transactionBaseCents(data, it) },
                color = Color(category?.color ?: 0xFF90A4AEL),
            )
        }
        .filter { it.value > 0L }
        .sortedByDescending { it.value }

    val total = slices.sumOf { it.value }
    val maxCategory = slices.maxOfOrNull { it.value } ?: 1L

    val subcategorySlices = typeTransactions
        .filter { data.category(it.categoryId)?.parentId != null }
        .groupBy { it.categoryId }
        .mapNotNull { (categoryId, transactions) ->
            val child = data.category(categoryId) ?: return@mapNotNull null
            val parent = data.parentCategory(child)
            ChartSlice(
                label = (parent?.name?.let { "$it \u00B7 " } ?: "") + child.name,
                value = transactions.sumOf { transactionBaseCents(data, it) },
                color = Color(child.color),
            )
        }
        .filter { it.value > 0L }
        .sortedByDescending { it.value }
    val maxSubcategory = subcategorySlices.maxOfOrNull { it.value } ?: 1L

    val bucketValues: List<Long> = when (mode) {
        StatsMode.WEEK -> (0L..6L).map { offset ->
            val day = range.start.plusDays(offset)
            typeTransactions
                .filter { Formats.toLocalDate(it.dateMillis) == day }
                .sumOf { transactionBaseCents(data, it) }
        }
        StatsMode.MONTH -> (1..YearMonth.from(range.start).lengthOfMonth()).map { day ->
            typeTransactions
                .filter { Formats.toLocalDate(it.dateMillis).dayOfMonth == day }
                .sumOf { transactionBaseCents(data, it) }
        }
        StatsMode.YEAR -> (1..12).map { month ->
            typeTransactions
                .filter { Formats.toLocalDate(it.dateMillis).monthValue == month }
                .sumOf { transactionBaseCents(data, it) }
        }
    }

    Scaffold(
        topBar = { ScreenTopBar("Статистика") },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
        ) {
            item {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    StatsMode.entries.forEachIndexed { index, value ->
                        SegmentedButton(
                            selected = mode == value,
                            onClick = { modeName = value.name },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = StatsMode.entries.size,
                            ),
                            label = { Text(value.label) },
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                PeriodSwitcher(
                    label = range.title,
                    onPrevious = { shiftPeriod(-1) },
                    onNext = { shiftPeriod(1) },
                    canGoNext = canGoNext,
                )
                Spacer(Modifier.height(12.dp))
                SummaryCard(income = income, expense = expense, net = net)
                Text(
                    buildString {
                        append(Formats.operations(periodTransactions.size))
                        if (hasForeign) append(" \u00B7 в пересчёте на рубли по курсам")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, top = 6.dp),
                )
                Spacer(Modifier.height(16.dp))
            }

            if (periodTransactions.isEmpty()) {
                item {
                    EmptyState(
                        icon = "percent",
                        title = "Нет данных за этот период",
                        text = when (mode) {
                            StatsMode.WEEK -> "За выбранную неделю операций нет."
                            StatsMode.MONTH -> "За выбранный месяц операций нет."
                            StatsMode.YEAR -> "За выбранный год операций нет."
                        },
                    )
                }
            } else {
                item {
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = selectedType == TxType.EXPENSE,
                            onClick = { selectedTypeName = TxType.EXPENSE.name },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            label = { Text("Расходы") },
                        )
                        SegmentedButton(
                            selected = selectedType == TxType.INCOME,
                            onClick = { selectedTypeName = TxType.INCOME.name },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            label = { Text("Доходы") },
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                }

                if (slices.isEmpty()) {
                    item {
                        EmptyState(
                            icon = "other",
                            title = if (selectedType == TxType.EXPENSE) "Расходов нет" else "Доходов нет",
                            text = "За выбранный период операций этого типа не найдено.",
                        )
                    }
                } else {
                    item {
                        CategoryChartCard(
                            slices = slices,
                            total = total,
                            title = if (selectedType == TxType.EXPENSE) "Структура расходов" else "Структура доходов",
                        )
                    }

                    item {
                        Spacer(Modifier.height(16.dp))
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            ),
                        ) {
                            Column(Modifier.padding(18.dp)) {
                                SectionTitle(
                                    when (mode) {
                                        StatsMode.WEEK, StatsMode.MONTH -> "По дням"
                                        StatsMode.YEAR -> "По месяцам"
                                    }
                                )
                                Spacer(Modifier.height(14.dp))
                                DayBarsChart(
                                    values = bucketValues,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(110.dp),
                                    barColor = if (selectedType == TxType.EXPENSE) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.tertiary
                                    },
                                )
                                Spacer(Modifier.height(8.dp))
                                BucketLabels(
                                    mode = mode,
                                    start = range.start,
                                    daysInMonth = YearMonth.from(range.start).lengthOfMonth(),
                                )
                            }
                        }
                    }

                    item {
                        Spacer(Modifier.height(16.dp))
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            ),
                        ) {
                            Column(Modifier.padding(18.dp)) {
                                SectionTitle("Категории по сумме")
                                Spacer(Modifier.height(8.dp))
                                slices.forEach { slice ->
                                    TopCategoryRow(
                                        slice = slice,
                                        total = total,
                                        maxCategory = maxCategory,
                                    )
                                }
                            }
                        }
                    }

                    if (subcategorySlices.isNotEmpty()) {
                        item {
                            Spacer(Modifier.height(16.dp))
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.large,
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                ),
                            ) {
                                Column(Modifier.padding(18.dp)) {
                                    SectionTitle("Подкатегории")
                                    Spacer(Modifier.height(8.dp))
                                    subcategorySlices.forEach { slice ->
                                        TopCategoryRow(
                                            slice = slice,
                                            total = total,
                                            maxCategory = maxSubcategory,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(income: Long, expense: Long, net: Long) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SummaryColumn(
                label = "Доходы",
                amount = "+" + Formats.money(income),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
            )
            SummaryColumn(
                label = "Расходы",
                amount = "\u2212" + Formats.money(expense),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            SummaryColumn(
                label = "Итог",
                amount = (if (net >= 0) "+" else "\u2212") + Formats.money(kotlin.math.abs(net)),
                color = if (net >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SummaryColumn(label: String, amount: String, color: Color, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            amount,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Medium,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CategoryChartCard(
    slices: List<ChartSlice>,
    total: Long,
    title: String,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(Modifier.padding(18.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(16.dp))
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                DonutChart(
                    slices = slices,
                    modifier = Modifier.size(190.dp),
                    strokeWidth = 22.dp,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            Formats.money(total, withSymbol = false),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            "₽",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            slices.forEach { slice ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .size(10.dp)
                            .background(slice.color, CircleShape),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        slice.label,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        Formats.money(slice.value),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
    }
}

@Composable
private fun TopCategoryRow(slice: ChartSlice, total: Long, maxCategory: Long) {
    val percent = if (total > 0) (slice.value * 100.0 / total).toInt() else 0
    Column(Modifier.padding(vertical = 7.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                slice.label,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "$percent%",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.End,
            )
            Spacer(Modifier.width(10.dp))
            Text(
                Formats.money(slice.value),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .weight(1f)
                    .height(6.dp)
                    .background(
                        MaterialTheme.colorScheme.surfaceContainerHighest,
                        CircleShape,
                    ),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(if (maxCategory > 0) (slice.value.toFloat() / maxCategory).coerceIn(0f, 1f) else 0f)
                        .height(6.dp)
                        .background(slice.color, CircleShape),
                )
            }
        }
    }
}

@Composable
private fun BucketLabels(mode: StatsMode, start: LocalDate, daysInMonth: Int) {
    when (mode) {
        StatsMode.WEEK -> {
            Row(Modifier.fillMaxWidth()) {
                (0..6).forEach { offset ->
                    Text(
                        Formats.weekdayShort(start.plusDays(offset.toLong())),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        StatsMode.MONTH -> {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                listOf("1", "10", "20", daysInMonth.toString()).forEach {
                    Text(
                        it,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        StatsMode.YEAR -> {
            Row(Modifier.fillMaxWidth()) {
                (1..12).forEach { month ->
                    Text(
                        Formats.monthShort(month),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
