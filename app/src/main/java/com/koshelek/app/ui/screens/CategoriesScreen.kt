package com.koshelek.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.koshelek.app.data.AppData
import com.koshelek.app.data.Category
import com.koshelek.app.data.Defaults
import com.koshelek.app.data.Formats
import com.koshelek.app.data.TxType
import com.koshelek.app.data.category
import com.koshelek.app.data.childCategories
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
    onAddSubcategory: (String) -> Unit,
    onEditCategory: (String) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onBack: () -> Unit,
) {
    var typeName by rememberSaveable { mutableStateOf(TxType.EXPENSE.name) }
    val type = runCatching { TxType.valueOf(typeName) }.getOrDefault(TxType.EXPENSE)
    val topLevel = data.categories.filter { it.type == type && it.parentId == null }
    var deleteTarget by remember { mutableStateOf<Category?>(null) }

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
            verticalArrangement = Arrangement.spacedBy(10.dp),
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
                Spacer(Modifier.height(4.dp))
            }

            if (topLevel.isEmpty()) {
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

            topLevel.forEach { parent ->
                val children = data.childCategories(parent.id)
                val childIds = children.map { it.id }.toSet()
                val operations = data.transactions.count {
                    it.categoryId == parent.id || it.categoryId in childIds
                }

                item(key = parent.id) {
                    CategoryGroupCard(
                        parent = parent,
                        children = children,
                        operationCount = operations,
                        childOperations = { child ->
                            data.transactions.count { it.categoryId == child.id }
                        },
                        onEdit = { onEditCategory(parent.id) },
                        onEditChild = onEditCategory,
                        onAddSubcategory = { onAddSubcategory(parent.id) },
                        onDelete = { deleteTarget = it },
                    )
                }
            }
        }
    }

    deleteTarget?.let { target ->
        val children = data.childCategories(target.id)
        val childIds = children.map { it.id }.toSet()
        val operations = data.transactions.count {
            it.categoryId == target.id || it.categoryId in childIds
        }
        val hasBudget = data.budgets.any {
            it.categoryId == target.id || it.categoryId in childIds
        }
        val isChild = target.parentId != null

        ConfirmDialog(
            title = when {
                isChild -> "Удалить подкатегорию?"
                children.isNotEmpty() -> "Удалить категорию и подкатегории?"
                else -> "Удалить категорию?"
            },
            text = buildString {
                append("«${target.name}» будет удалена. ")
                if (children.isNotEmpty()) {
                    append("Подкатегории (${children.size}) тоже будут удалены. ")
                }
                if (operations > 0) {
                    append(
                        if (operations == 1) {
                            "1 операция станет «Без категории». "
                        } else {
                            "${Formats.operations(operations)} станут «Без категории». "
                        }
                    )
                }
                if (hasBudget) append("Бюджет категории тоже будет удалён.")
            }.trim(),
            onConfirm = {
                onDeleteCategory(target.id)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null },
        )
    }
}

@Composable
private fun CategoryGroupCard(
    parent: Category,
    children: List<Category>,
    operationCount: Int,
    childOperations: (Category) -> Int,
    onEdit: () -> Unit,
    onEditChild: (String) -> Unit,
    onAddSubcategory: () -> Unit,
    onDelete: (Category) -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onEdit)
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconBadge(parent.icon, parent.color, size = 42.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        parent.name,
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        buildString {
                            append(Formats.operations(operationCount))
                            if (children.isNotEmpty()) {
                                append(" \u00B7 ")
                                append(
                                    "${children.size} " + Formats.plural(
                                        children.size,
                                        "подкатегория",
                                        "подкатегории",
                                        "подкатегорий",
                                    )
                                )
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            Icons.Rounded.MoreVert,
                            contentDescription = "Действия с категорией",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("Изменить") },
                            onClick = {
                                menuExpanded = false
                                onEdit()
                            },
                            leadingIcon = {
                                Icon(Icons.Rounded.Edit, contentDescription = null)
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Добавить подкатегорию") },
                            onClick = {
                                menuExpanded = false
                                onAddSubcategory()
                            },
                            leadingIcon = {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Удалить") },
                            onClick = {
                                menuExpanded = false
                                onDelete(parent)
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            },
                        )
                    }
                }
            }

            if (children.isNotEmpty()) {
                HorizontalDivider(
                    modifier = Modifier.padding(start = 66.dp, end = 14.dp),
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
                children.forEach { child ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onEditChild(child.id) }
                            .padding(start = 58.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconBadge(child.icon, child.color, size = 30.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                child.name,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                Formats.operations(childOperations(child)),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { onDelete(child) }) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Удалить подкатегорию",
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }

            TextButton(
                onClick = onAddSubcategory,
                modifier = Modifier.padding(start = 48.dp),
            ) {
                Icon(
                    Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text("Добавить подкатегорию")
            }
        }
    }
}

@Composable
fun CategoryEditScreen(
    data: AppData,
    categoryId: String?,
    initialTypeName: String?,
    initialParentId: String?,
    onSave: (Category) -> Unit,
    onDelete: (String) -> Unit,
    onBack: () -> Unit,
) {
    val existing = data.categories.firstOrNull { it.id == categoryId }
    val fixedParentId = existing?.parentId ?: initialParentId
    val fixedParent = fixedParentId?.let { data.category(it) }
    val initialType = existing?.type
        ?: fixedParent?.type
        ?: runCatching { TxType.valueOf(initialTypeName ?: "") }.getOrDefault(TxType.EXPENSE)

    var name by rememberSaveable { mutableStateOf(existing?.name ?: "") }
    var icon by rememberSaveable {
        mutableStateOf(existing?.icon ?: fixedParent?.icon ?: "other")
    }
    var color by rememberSaveable {
        mutableStateOf(
            existing?.color
                ?: fixedParent?.color
                ?: Defaults.categoryColors[data.categories.size % Defaults.categoryColors.size]
        )
    }
    var parentId by rememberSaveable {
        mutableStateOf(existing?.parentId ?: initialParentId)
    }
    var showDelete by rememberSaveable { mutableStateOf(false) }

    val selectedParent = parentId?.let { data.category(it) }
    val availableParents = data.categories.filter {
        it.type == initialType && it.parentId == null && it.id != existing?.id
    }
    val isSubcategory = if (existing != null) fixedParent != null else selectedParent != null
    val childCount = if (existing != null) {
        data.categories.count { it.parentId == existing.id }
    } else {
        0
    }
    val childIds = if (existing != null) {
        data.categories.filter { it.parentId == existing.id }.map { it.id }.toSet()
    } else {
        emptySet()
    }
    val usage = if (existing != null) {
        data.transactions.count { it.categoryId == existing.id || it.categoryId in childIds }
    } else {
        0
    }
    val hasBudget = existing != null && (
        data.budgets.any { it.categoryId == existing.id } ||
            data.budgets.any { it.categoryId in childIds }
        )
    val canSave = name.isNotBlank()

    Scaffold(
        topBar = {
            BackTopBar(
                title = when {
                    existing != null && isSubcategory -> "Изменить подкатегорию"
                    existing != null -> "Изменить категорию"
                    isSubcategory -> "Новая подкатегория"
                    else -> "Новая категория"
                },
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
                    when {
                        isSubcategory -> "Подкатегория категории «${selectedParent?.name}»"
                        initialType == TxType.EXPENSE -> "Категория расходов"
                        else -> "Категория доходов"
                    },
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
                placeholder = {
                    Text(if (isSubcategory) "Например, Пятёрочка" else "Например, Продукты")
                },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
            )

            if (existing == null && initialParentId == null) {
                Spacer(Modifier.height(20.dp))
                FieldLabel("Родительская категория")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = parentId == null,
                        onClick = { parentId = null },
                        label = { Text("Без родителя") },
                    )
                    availableParents.forEach { candidate ->
                        FilterChip(
                            selected = parentId == candidate.id,
                            onClick = {
                                parentId = candidate.id
                                icon = candidate.icon
                                color = candidate.color
                            },
                            label = { Text(candidate.name, maxLines = 1) },
                        )
                    }
                }
                Text(
                    "Если выбрать категорию, новая станет её подкатегорией.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp),
                )
            }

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
                            parentId = parentId,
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
                    Text(
                        if (isSubcategory) "Удалить подкатегорию" else "Удалить категорию",
                        color = MaterialTheme.colorScheme.error,
                    )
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
            if (childCount > 0) {
                append("Подкатегории (${childCount}) тоже будут удалены. ")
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
