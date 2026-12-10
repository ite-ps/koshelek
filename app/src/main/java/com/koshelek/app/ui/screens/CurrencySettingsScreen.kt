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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.koshelek.app.data.AppData
import com.koshelek.app.data.Currencies
import com.koshelek.app.data.CurrencyInfo
import com.koshelek.app.data.CurrencyRate
import com.koshelek.app.data.Formats
import com.koshelek.app.ui.components.BackTopBar

@Composable
fun CurrencySettingsScreen(
    data: AppData,
    onSave: (List<CurrencyRate>) -> Unit,
    onBack: () -> Unit,
) {
    val inputs = remember(data.rates) {
        mutableStateMapOf<String, String>().apply {
            Currencies.all.forEach { info ->
                val rate = data.rates.firstOrNull { it.code == info.code }?.rateToBase
                    ?: Currencies.defaultRates().first { it.code == info.code }.rateToBase
                put(info.code, Formats.rateForInput(rate))
            }
        }
    }

    val foreign = Currencies.all.filter { it.code != Currencies.BASE }
    val allValid = foreign.all {
        (Formats.parseRate(inputs[it.code].orEmpty()) ?: 0.0) > 0.0
    }

    Scaffold(
        topBar = { BackTopBar("Валюты и курсы", onBack) },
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

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                ),
            ) {
                Column(Modifier.padding(18.dp)) {
                    Text(
                        "Базовая валюта — рубль",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Все итоги, бюджеты и графики считаются в рублях. " +
                            "Операции в других валютах пересчитываются по курсам ниже.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                "Курсы задаются вручную и не загружаются из интернета. " +
                    "Укажите, сколько рублей стоит одна единица валюты.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            Spacer(Modifier.height(12.dp))

            foreign.forEach { info ->
                CurrencyRow(
                    info = info,
                    value = inputs[info.code].orEmpty(),
                    onChange = { new ->
                        if (new.length <= 12 && new.all { it.isDigit() || it == ',' || it == '.' || it == ' ' }) {
                            inputs[info.code] = new
                        }
                    },
                )
                Spacer(Modifier.height(8.dp))
            }

            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    val rates = Currencies.all.map { info ->
                        val rate = if (info.code == Currencies.BASE) {
                            1.0
                        } else {
                            Formats.parseRate(inputs[info.code].orEmpty()) ?: 1.0
                        }
                        CurrencyRate(info.code, rate)
                    }
                    onSave(rates)
                },
                enabled = allValid,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = MaterialTheme.shapes.large,
            ) {
                Text("Сохранить курсы")
            }
            if (!allValid) {
                Text(
                    "Проверьте, что у всех валют указан положительный курс.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(start = 4.dp, top = 6.dp),
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun CurrencyRow(
    info: CurrencyInfo,
    value: String,
    onChange: (String) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    info.symbol,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Column(Modifier.weight(1f)) {
                Text(info.name, style = MaterialTheme.typography.bodyLarge)
                Text(
                    info.code,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            OutlinedTextField(
                value = value,
                onValueChange = onChange,
                modifier = Modifier.width(132.dp),
                suffix = { Text("₽") },
                singleLine = true,
                textStyle = MaterialTheme.typography.titleMedium,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = MaterialTheme.shapes.medium,
                isError = (Formats.parseRate(value) ?: 0.0) <= 0.0,
            )
        }
    }
}
