package com.koshelek.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import com.koshelek.app.data.Category
import com.koshelek.app.data.Defaults
import com.koshelek.app.data.Formats
import com.koshelek.app.data.TxType
import com.koshelek.app.data.newId
import com.koshelek.app.ui.AppIcons
import com.koshelek.app.ui.components.BackTopBar
import com.koshelek.app.ui.components.ColorPicker
import com.koshelek.app.ui.components.ConfirmDialog
import com.koshelek.app.ui.components.EmptyState
import com.koshelek.app.ui.components.FieldLabel
import com.koshelek.app.ui.components.IconBadge
import com.koshelek.app.ui.components.IconPicker
import com.koshelek.app.ui.components.ScreenTopBar

@Composable
fun CategoriesScreen(
    data: AppData,
    onAddCategory: (TxType) -> Unit,
    onEditCategory: (String) -> Unit,
    onBack: () -> Unit,
) {
    var typeName by rememberSaveable { mutableStateOf(TxType.EXPENSE.name) }
    val type = runCatching { TxType.valueOf(typeName) }.getOrDefault(TxType.EXPENSE)
    val categories = data.categories.filter { it.type == type }

    Scaffold(
        topBar = { BackTopBar("Категории", onBack) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { onAddCategory(type) },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("Категория") },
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
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = type == TxType.EXPENSE,
                        onClick = { typeName = TxType.EXPENSE.name },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        label = { Text("Расходы") },
                    )
                    SegmentedButton(
                        selected = type == TxType.INCOME,
                        onClick = { typeName = TxType.INCOME.name },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        label = { Text("Доходы") },
                    )
                }
                Spacer(Modifier.height(8.dp))
            }

            if (categories.isEmpty()) {
                item {
                    EmptyState(
                        icon = "other",
                        title = "Нет категорий",
                        text = "Создайте категорию, чтобы группировать операции и строить отчёты.",
                        actionLabel = "Добавить категорию",
                        onAction = { onAddCategory(type) },
                    )
                }
            }

            items(categories, key = { it.id }) { category ->
                val usage = data.transactions.count { it.categoryId == category.id }
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onEditCategory(category.id) },
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconBadge(category.icon, category.color, size = 42.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                category.name,
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                Formats.operations(usage),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            if (type == TxType.EXPENSE) "\u2212" else "+",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CategoryEditScreen(
    data: AppData,
    categoryId: String?,
    initialTypeName: String?,
    onSave: (Category) -> Unit,
    onDelete: (String) -> Unit,
    onBack: () -> Unit,
) {
    val existing = data.categories.firstOrNull { it.id == categoryId }
    val initialType = existing?.type
        ?: runCatching { TxType.valueOf(initialTypeName ?: "") }.getOrDefault(TxType.EXPENSE)

    var name by rememberSaveable { mutableStateOf(existing?.name ?: "") }
    var icon by rememberSaveable { mutableStateOf(existing?.icon ?: "other") }
    var color by rememberSaveable {
        mutableStateOf(
            existing?.color
                ?: Defaults.categoryColors[data.categories.size % Defaults.categoryColors.size]
        )
    }
    var showDelete by rememberSaveable { mutableStateOf(false) }

    val usage = if (existing != null) {
        data.transactions.count { it.categoryId == existing.id }
    } else {
        0
    }
    val hasBudget = existing != null && data.budgets.any { it.categoryId == existing.id }
    val canSave = name.isNotBlank()

    Scaffold(
        topBar = {
            BackTopBar(
                title = if (existing != null) "Изменить категорию" else "Новая категория",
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(icon, color, size = 48.dp)
                Spacer(Modifier.width(12.dp))
                Text(
                    if (initialType == TxType.EXPENSE) "Категория расходов" else "Категория доходов",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= 40) name = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Название") },
                placeholder = { Text("Например, Продукты") },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
            )

            Spacer(Modifier.height(20.dp))
            FieldLabel("Иконка")
            IconPicker(
                selected = icon,
                icons = AppIcons.categoryIcons,
                onSelect = { icon = it },
            )

            Spacer(Modifier.height(20.dp))
            FieldLabel("Цвет")
            ColorPicker(
                selected = color,
                colors = Defaults.categoryColors,
                onSelect = { color = it },
            )

            Spacer(Modifier.height(24.dp))
            Button(
                onClick = {
                    onSave(
                        Category(
                            id = existing?.id ?: newId(),
                            name = name.trim(),
                            type = initialType,
                            icon = icon,
                            color = color,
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
                    Text("Удалить категорию", color = MaterialTheme.colorScheme.error)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showDelete && existing != null) {
        val extra = buildString {
            if (usage > 0) {
                append("У ${Formats.operations(usage)} категория станет «Без категории». ")
            }
            if (hasBudget) append("Бюджет категории тоже будет удалён.")
        }.trim()
        ConfirmDialog(
            title = "Удалить категорию?",
            text = "Категория «${existing.name}» будет удалена. $extra".trim(),
            onConfirm = {
                showDelete = false
                onDelete(existing.id)
            },
            onDismiss = { showDelete = false },
        )
    }
}
