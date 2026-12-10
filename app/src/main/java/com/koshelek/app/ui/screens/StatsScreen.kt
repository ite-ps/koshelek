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
import androidx.compose.runtime.mutableIntStateOf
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
import com.koshelek.app.data.Formats
import com.koshelek.app.data.TxType
import com.koshelek.app.data.category
import com.koshelek.app.ui.components.ChartSlice
import com.koshelek.app.ui.components.DayBarsChart
import com.koshelek.app.ui.components.DonutChart
import com.koshelek.app.ui.components.EmptyState
import com.koshelek.app.ui.components.MonthSwitcher
import com.koshelek.app.ui.components.ScreenTopBar
import com.koshelek.app.ui.components.SectionTitle
import com.koshelek.app.ui.expenseOfMonth
import com.koshelek.app.ui.incomeOfMonth
import com.koshelek.app.ui.transactionsOfMonth
import java.time.YearMonth

@Composable
fun StatsScreen(data: AppData) {
    val now = YearMonth.now()
    var year by rememberSaveable { mutableIntStateOf(now.year) }
    var monthValue by rememberSaveable { mutableIntStateOf(now.monthValue) }
    var selectedTypeName by rememberSaveable { mutableStateOf(TxType.EXPENSE.name) }
    val selectedType = runCatching { TxType.valueOf(selectedTypeName) }.getOrDefault(TxType.EXPENSE)

    val month = YearMonth.of(year, monthValue)
    val income = incomeOfMonth(data, month)
    val expense = expenseOfMonth(data, month)
    val net = income - expense
    val monthTransactions = transactionsOfMonth(data, month)

    fun shiftMonth(delta: Long) {
        val shifted = month.plusMonths(delta)
        year = shifted.year
        monthValue = shifted.monthValue
    }

    val typeTransactions = monthTransactions.filter { it.type == selectedType }
    val slices = typeTransactions
        .groupBy { it.categoryId }
        .map { (categoryId, transactions) ->
            val category = data.category(categoryId)
            ChartSlice(
                label = category?.name ?: "Без категории",
                value = transactions.sumOf { it.amountCents },
                color = Color(category?.color ?: 0xFF90A4AEL),
            )
        }
        .sortedByDescending { it.value }

    val maxCategory = slices.maxOfOrNull { it.value } ?: 1L
    val selectedTotal = slices.sumOf { it.value }
    val dailyValues = (1..month.lengthOfMonth()).map { day ->
        typeTransactions
            .filter { Formats.toLocalDate(it.dateMillis).dayOfMonth == day }
            .sumOf { it.amountCents }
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
                MonthSwitcher(
                    month = month,
                    onPrevious = { shiftMonth(-1) },
                    onNext = { shiftMonth(1) },
                    canGoNext = month < now,
                )
            }

            item {
                Spacer(Modifier.height(12.dp))
                SummaryCard(income = income, expense = expense, net = net)
                Spacer(Modifier.height(16.dp))
            }

            if (monthTransactions.isEmpty()) {
                item {
                    EmptyState(
                        icon = "percent",
                        title = "Нет данных за этот месяц",
                        text = "Добавьте операции, и здесь появятся графики по категориям и дням.",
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
                            text = "За выбранный месяц операций этого типа не найдено.",
                        )
                    }
                } else {
                    item {
                        CategoryChartCard(
                            slices = slices,
                            total = selectedTotal,
                            title = if (selectedType == TxType.EXPENSE) "Структура расходов" else "Структура доходов",
                            maxCategory = maxCategory,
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
                                SectionTitle("По дням")
                                Spacer(Modifier.height(14.dp))
                                DayBarsChart(
                                    values = dailyValues,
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
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("1", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("10", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("20", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        "${month.lengthOfMonth()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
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
                                SectionTitle("Крупнейшие категории")
                                Spacer(Modifier.height(8.dp))
                                slices.forEach { slice ->
                                    TopCategoryRow(
                                        slice = slice,
                                        total = selectedTotal,
                                        maxCategory = maxCategory,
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
    maxCategory: Long,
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
