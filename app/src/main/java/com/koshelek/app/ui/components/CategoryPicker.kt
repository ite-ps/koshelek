package com.koshelek.app.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.koshelek.app.data.AppData
import com.koshelek.app.data.TxType
import com.koshelek.app.data.category
import com.koshelek.app.data.childCategories
import com.koshelek.app.data.rootCategory
import com.koshelek.app.ui.AppIcons

/**
 * Выбор категории и, если у неё есть подкатегории, конкретной подкатегории.
 * selectedCategoryId может быть id родительской категории или подкатегории.
 */
@Composable
fun CategoryPicker(
    data: AppData,
    type: TxType,
    selectedCategoryId: String?,
    onSelect: (String?) -> Unit,
    modifier: Modifier = Modifier,
    onManageCategories: (() -> Unit)? = null,
) {
    val topLevel = data.categories.filter { it.type == type && it.parentId == null }
    val selected = data.category(selectedCategoryId)
    val selectedRoot = data.rootCategory(selected)
    val children = data.childCategories(selectedRoot?.id)

    Column(modifier.fillMaxWidth()) {
        FieldLabel("Категория")
        if (topLevel.isEmpty()) {
            Text(
                "Категорий пока нет — операцию можно сохранить без категории.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                topLevel.forEach { category ->
                    FilterChip(
                        selected = selectedRoot?.id == category.id,
                        onClick = { onSelect(category.id) },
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

        if (selectedRoot != null && children.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            FieldLabel("Подкатегория")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = selectedCategoryId == selectedRoot.id,
                    onClick = { onSelect(selectedRoot.id) },
                    label = { Text("Без подкатегории", maxLines = 1) },
                )
                children.forEach { child ->
                    FilterChip(
                        selected = selectedCategoryId == child.id,
                        onClick = { onSelect(child.id) },
                        label = { Text(child.name, maxLines = 1) },
                    )
                }
            }
        }

        if (onManageCategories != null) {
            TextButton(
                onClick = onManageCategories,
                modifier = Modifier.padding(top = 2.dp),
            ) {
                Icon(
                    Icons.Rounded.Tune,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text("Управление категориями")
            }
        }
    }
}
