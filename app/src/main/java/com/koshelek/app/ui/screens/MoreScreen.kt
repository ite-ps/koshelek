package com.koshelek.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.style.TextAlign
import com.koshelek.app.data.AppData
import com.koshelek.app.data.AppTheme
import com.koshelek.app.data.Formats
import com.koshelek.app.ui.WalletViewModel
import com.koshelek.app.ui.components.ConfirmDialog
import com.koshelek.app.ui.components.NavRow
import com.koshelek.app.ui.components.ScreenTopBar
import com.koshelek.app.ui.totalBalance
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun MoreScreen(
    data: AppData,
    viewModel: WalletViewModel,
    onOpenAccounts: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenRecurring: () -> Unit,
    onOpenCurrencies: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenAbout: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var showReset by rememberSaveable { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            viewModel.exportCsv(uri) { message ->
                scope.launch { snackbarHostState.showSnackbar(message) }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importCsv(uri) { message ->
                scope.launch { snackbarHostState.showSnackbar(message) }
            }
        }
    }

    Scaffold(
        topBar = { ScreenTopBar("Ещё") },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        androidx.compose.foundation.layout.Box(
                            modifier = Modifier
                                .size(52.dp)
                                .background(
                                    MaterialTheme.colorScheme.primary,
                                    RoundedCornerShape(18.dp),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Rounded.AccountBalanceWallet,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                "Общий баланс",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                            )
                            Text(
                                Formats.money(totalBalance(data)),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                "${Formats.operations(data.transactions.size)} \u00B7 " +
                                    "${data.categories.size} категорий \u00B7 " +
                                    "${data.accounts.size} счетов",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                            )
                        }
                    }
                }
            }

            item {
                SectionLabel("Организация")
                GroupCard {
                    NavRow(
                        icon = "wallet",
                        color = 0xFF4C7B9CL,
                        title = "Счета",
                        subtitle = "${data.accounts.size} " + Formats.plural(
                            data.accounts.size, "счёт", "счёта", "счетов"
                        ),
                        onClick = onOpenAccounts,
                    )
                    NavRow(
                        icon = "other",
                        color = 0xFFFFB74DL,
                        title = "Категории",
                        subtitle = "${data.categories.size} " + Formats.plural(
                            data.categories.size, "категория", "категории", "категорий"
                        ),
                        onClick = onOpenCategories,
                    )
                    NavRow(
                        icon = "subscriptions",
                        color = 0xFFBA68C8L,
                        title = "Регулярные платежи",
                        subtitle = "${data.recurring.count { it.active }} " + Formats.plural(
                            data.recurring.count { it.active },
                            "активное правило",
                            "активных правила",
                            "активных правил",
                        ),
                        onClick = onOpenRecurring,
                    )
                    NavRow(
                        icon = "currency",
                        color = 0xFF4DB6ACL,
                        title = "Валюты и курсы",
                        subtitle = "Базовая валюта — рубль, курсы задаются вручную",
                        onClick = onOpenCurrencies,
                    )
                    NavRow(
                        icon = "search",
                        color = 0xFF64B5F6L,
                        title = "Поиск и история",
                        subtitle = "Все операции с поиском и фильтрами",
                        onClick = onOpenSearch,
                    )
                }
            }

            item {
                SectionLabel("Данные")
                GroupCard {
                    NavRow(
                        icon = "export",
                        color = 0xFF4DB6ACL,
                        title = "Экспорт в CSV",
                        subtitle = "Сохранить все операции в файл",
                        onClick = { exportLauncher.launch("koshelek-${LocalDate.now()}.csv") },
                    )
                    NavRow(
                        icon = "import",
                        color = 0xFF7986CBL,
                        title = "Импорт из CSV",
                        subtitle = "Добавить операции из файла",
                        onClick = { importLauncher.launch(arrayOf("text/*", "application/*")) },
                    )
                    NavRow(
                        icon = "reset",
                        color = 0xFFE57373L,
                        title = "Сбросить данные",
                        subtitle = "Удалить все данные с устройства",
                        onClick = { showReset = true },
                    )
                }
            }

            item {
                SectionLabel("Приложение")
                GroupCard {
                    NavRow(
                        icon = "palette",
                        color = 0xFF81C784L,
                        title = "Оформление",
                        subtitle = when (data.preferences.theme) {
                            AppTheme.SYSTEM -> "Тема как в системе"
                            AppTheme.LIGHT -> "Светлая тема"
                            AppTheme.DARK -> "Тёмная тема"
                        } + if (data.preferences.dynamicColor) ", цвета обоев" else "",
                        onClick = onOpenAppearance,
                    )
                    NavRow(
                        icon = "info",
                        color = 0xFF90A4AEL,
                        title = "О приложении",
                        subtitle = "Версия 1.2",
                        onClick = onOpenAbout,
                    )
                }
            }

            item {
                Spacer(Modifier.height(8.dp))
                Text(
                    "Все данные хранятся только на этом устройстве. " +
                        "Для резервной копии используйте экспорт в CSV.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    if (showReset) {
        ConfirmDialog(
            title = "Сбросить все данные?",
            text = "Будут удалены счета, операции, бюджеты, регулярные платежи и настройки. Это действие нельзя отменить.",
            confirmLabel = "Сбросить",
            onConfirm = {
                showReset = false
                viewModel.resetAll()
                scope.launch { snackbarHostState.showSnackbar("Данные сброшены") }
            },
            onDismiss = { showReset = false },
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp, top = 10.dp, bottom = 2.dp),
    )
}

@Composable
private fun GroupCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(Modifier.padding(6.dp), content = content)
    }
}
