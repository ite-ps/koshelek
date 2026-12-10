package com.koshelek.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.koshelek.app.ui.AppIcons
import com.koshelek.app.ui.components.BackTopBar
import com.koshelek.app.ui.components.IconBadge

@Composable
fun AboutScreen(onBack: () -> Unit) {
    Scaffold(
        topBar = { BackTopBar("О приложении", onBack) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(20.dp))
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .background(
                        MaterialTheme.colorScheme.primaryContainer,
                        RoundedCornerShape(28.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = AppIcons.get("wallet"),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(44.dp),
                )
            }
            Spacer(Modifier.height(14.dp))
            Text("Кошелёк", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Версия 1.4",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(20.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
            ) {
                Text(
                    "Простой и быстрый учёт доходов и расходов в стиле Material You. " +
                        "Подкатегории магазинов и транспорта, несколько валют, поиск, бюджеты и виджет. " +
                        "Без рекламы, без регистрации и без интернета.",
                    modifier = Modifier.padding(18.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(Modifier.height(16.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                FeatureRow(
                    icon = "palette",
                    color = 0xFF81C784L,
                    title = "Material You",
                    text = "Динамические цвета из обоев на Android 12+ и фирменная палитра на старых версиях.",
                )
                FeatureRow(
                    icon = "marketplace",
                    color = 0xFFFFB74DL,
                    title = "Подкатегории и сети",
                    text = "Магнит, Пятёрочка, Ozon, такси и переводы людям. Добавляйте и удаляйте категории и подкатегории через меню.",
                )
                FeatureRow(
                    icon = "currency",
                    color = 0xFF4DB6ACL,
                    title = "Несколько валют",
                    text = "Счета в рублях, долларах, евро и других валютах. Курсы задаются вручную.",
                )
                FeatureRow(
                    icon = "search",
                    color = 0xFF64B5F6L,
                    title = "Поиск и история",
                    text = "Мгновенный поиск по заметкам, категориям, счетам, суммам и датам.",
                )
                FeatureRow(
                    icon = "widget",
                    color = 0xFF7986CBL,
                    title = "Виджет",
                    text = "Баланс и расходы за месяц на главном экране, плюс быстрая кнопка добавления.",
                )
                FeatureRow(
                    icon = "savings",
                    color = 0xFFFFB74DL,
                    title = "Бюджеты",
                    text = "Месячные лимиты по категориям с контролем перерасхода.",
                )
                FeatureRow(
                    icon = "subscriptions",
                    color = 0xFFBA68C8L,
                    title = "Регулярные платежи",
                    text = "Аренда, подписки и зарплата добавляются автоматически по расписанию.",
                )
                FeatureRow(
                    icon = "export",
                    color = 0xFF4DB6ACL,
                    title = "CSV",
                    text = "Экспорт и импорт операций с валютами для резервной копии или переезда.",
                )
                FeatureRow(
                    icon = "info",
                    color = 0xFF90A4AEL,
                    title = "Приватность",
                    text = "Все данные хранятся только на устройстве и никуда не отправляются.",
                )
            }

            Spacer(Modifier.height(24.dp))
            Text(
                "Kotlin \u00B7 Jetpack Compose \u00B7 Material 3",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun FeatureRow(icon: String, color: Long, title: String, text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        IconBadge(icon, color, size = 40.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
