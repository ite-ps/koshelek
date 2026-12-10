package com.koshelek.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.koshelek.app.data.AppData
import com.koshelek.app.data.Budget
import com.koshelek.app.data.Formats
import com.koshelek.app.data.TxType
import com.koshelek.app.data.budgetFor
import com.koshelek.app.data.newId
import com.koshelek.app.ui.AppIcons
import com.koshelek.app.ui.budgetProgress
import com.koshelek.app.ui.components.BackTopBar
import com.koshelek.app.ui.components.ConfirmDialog
import com.koshelek.app.ui.components.EmptyState
import com.koshelek.app.ui.components.FieldLabel
import com.koshelek.app.ui.components.IconBadge
import com.koshelek.app.ui.components.ScreenTopBar
import com.koshelek.app.ui.components.SectionTitle
import java.time.YearMonth

@Composable
fun BudgetsScreen(
    data: AppData,
    onAddBudget: () -> Unit,
    onEditBudget: (String) -> Unit,
    onAddTransaction: () -> Unit,
) {
    val month = YearMonth.now()
    val progress = budgetProgress(data, month)
    val totalLimit = progress.sumOf { it.limit }
    val totalSpent = progress.sumOf { it.spent }
    val overallFraction = if (totalLimit > 0) (totalSpent.toFloat() / totalLimit).coerceIn(0f, 1f) else 0f

    Scaffold(
        topBar = { ScreenTopBar("Бюджеты") },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddBudget,
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("Бюджет") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            )
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
        ) {
            if (progress.isEmpty()) {
                item {
                    SpaceTop()
                    EmptyState(
                        icon = "savings",
                        title = "Бюджеты не заданы",
                        text = "Задайте месячный лимит для категории — приложение будет следить за расходами.",
                        actionLabel = "Добавить бюджет",
                        onAction = onAddBudget,
                    )
                    Spacer(Modifier.height(16.dp))
                    EmptyState(
                        icon = "other",
                        title = "Нет операций?",
                        text = "Для контроля бюджета нужны расходы. Добавьте первую операцию.",
                        actionLabel = "Добавить операцию",
                        onAction = onAddTransaction,
                    )
                }
            } else {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.extraLarge,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                        ),
                    ) {
                        Column(Modifier.padding(22.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "Бюджет на ${Formats.monthTitle(month).lowercase()}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "${Formats.money(totalSpent)} из ${Formats.money(totalLimit)}",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(Modifier.height(14.dp))
                            LinearProgressIndicator(
                                progress = { overallFraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp),
                                color = if (totalSpent > totalLimit) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                },
                                trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.2f),
                                strokeCap = androidx.compose.ui.graphics.StrokeCap.Round,
                                gapSize = 0.dp,
                                drawStopIndicator = {},
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                if (totalSpent > totalLimit) {
                                    "Перерасход: ${Formats.money(totalSpent - totalLimit)}"
                                } else {
                                    "Осталось: ${Formats.money(totalLimit - totalSpent)}"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (totalSpent > totalLimit) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                },
                            )
                        }
                    }
                }

                item {
                    Spacer(Modifier.height(20.dp))
                    SectionTitle("По категориям")
                    Spacer(Modifier.height(4.dp))
                }

                progress.forEach { item ->
                    item(key = item.budget.id) {
                        BudgetCard(
                            categoryName = item.category.name,
                            categoryIcon = item.category.icon,
                            categoryColor = item.category.color,
                            spent = item.spent,
                            limit = item.limit,
                            fraction = item.fraction,
                            overspent = item.overspent,
                            onClick = { onEditBudget(item.budget.id) },
                        )
                        Spacer(Modifier.height(10.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SpaceTop() {
    Spacer(Modifier.height(12.dp))
}

@Composable
private fun BudgetCard(
    categoryName: String,
    categoryIcon: String,
    categoryColor: Long,
    spent: Long,
    limit: Long,
    fraction: Float,
    overspent: Boolean,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(categoryIcon, categoryColor, size = 40.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        categoryName,
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        "${Formats.money(spent)} из ${Formats.money(limit)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    "${(fraction * 100).toInt()}%",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                    color = if (overspent) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                )
            }
            Spacer(Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { fraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp),
                color = if (overspent) MaterialTheme.colorScheme.error else androidx.compose.ui.graphics.Color(categoryColor),
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                strokeCap = androidx.compose.ui.graphics.StrokeCap.Round,
                gapSize = 0.dp,
                drawStopIndicator = {},
            )
            Spacer(Modifier.height(8.dp))
            Text(
                if (overspent) {
                    "Перерасход на ${Formats.money(spent - limit)}"
                } else {
                    "Осталось ${Formats.money(limit - spent)}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (overspent) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun BudgetEditScreen(
    data: AppData,
    budgetId: String?,
    preselectedCategoryId: String?,
    onSave: (Budget) -> Unit,
    onDelete: (String) -> Unit,
    onBack: () -> Unit,
) {
    val existing = data.budgets.firstOrNull { it.id == budgetId }
    val expenseCategories = data.categories.filter {
        it.type == TxType.EXPENSE && it.parentId == null
    }

    val availableCategories = if (existing != null) {
        expenseCategories
    } else {
        expenseCategories.filter { data.budgetFor(it.id) == null }
    }

    var selectedCategoryId by rememberSaveable {
        mutableStateOf(
            existing?.categoryId
                ?: preselectedCategoryId?.takeIf { id -> data.budgetFor(id) == null }
                ?: availableCategories.firstOrNull()?.id
        )
    }
    var limitText by rememberSaveable {
        mutableStateOf(existing?.let { Formats.amountForInput(it.limitCents) } ?: "")
    }
    var showDelete by rememberSaveable { mutableStateOf(false) }

    val limitCents = Formats.parseCents(limitText) ?: 0L
    val canSave = selectedCategoryId != null && limitCents > 0L
    val selectedCategory = data.categories.firstOrNull { it.id == selectedCategoryId }

    Scaffold(
        topBar = {
            BackTopBar(
                title = if (existing != null) "Изменить бюджет" else "Новый бюджет",
                onBack = onBack,
            )
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(8.dp))
            FieldLabel("Категория")
            if (availableCategories.isEmpty()) {
                Text(
                    "Все категории расходов уже охвачены бюджетами.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                androidx.compose.foundation.layout.FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    availableCategories.forEach { category ->
                        FilterChip(
                            selected = category.id == selectedCategoryId,
                            onClick = { selectedCategoryId = category.id },
                            label = { Text(category.name, maxLines = 1) },
                            leadingIcon = {
                                Icon(
                                    AppIcons.get(category.icon),
                                    contentDescription = null,
                                    modifier = Modifier.size(FilterChipDefaults.IconSize),
                                )
                            },
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            FieldLabel("Лимит на месяц")
            OutlinedTextField(
                value = limitText,
                onValueChange = { new ->
                    if (new.length <= 14 && new.all { it.isDigit() || it == ',' || it == '.' || it == ' ' }) {
                        limitText = new
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("0") },
                suffix = { Text("₽") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = MaterialTheme.shapes.medium,
                supportingText = {
                    Text("Лимит в рублях. Расходы в других валютах пересчитываются по курсам.")
                },
            )

            Spacer(Modifier.height(24.dp))
            Button(
                onClick = {
                    val categoryId = selectedCategoryId ?: return@Button
                    onSave(
                        Budget(
                            id = existing?.id ?: newId(),
                            categoryId = categoryId,
                            limitCents = limitCents,
                        )
                    )
                },
                enabled = canSave,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = MaterialTheme.shapes.large,
            ) {
                Text("Сохранить")
            }

            if (existing != null) {
                Spacer(Modifier.height(8.dp))
                TextButton(
                    onClick = { showDelete = true },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Удалить бюджет", color = MaterialTheme.colorScheme.error)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showDelete && existing != null) {
        ConfirmDialog(
            title = "Удалить бюджет?",
            text = "Лимит для категории «${selectedCategory?.name ?: existing.categoryId}» будет удалён.",
            onConfirm = {
                showDelete = false
                onDelete(existing.id)
            },
            onDismiss = { showDelete = false },
        )
    }
}
