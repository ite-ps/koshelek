package com.koshelek.app.data

import kotlin.math.abs
import kotlin.math.roundToLong

object Csv {

    data class ImportResult(val added: Int, val skipped: Int)

    private const val SEP = ';'

    fun export(data: AppData): String {
        val accountNames = data.accounts.associate { it.id to it.name }
        val accountCurrencies = data.accounts.associate { it.id to it.currency }

        val header = listOf(
            "Дата", "Тип", "Сумма", "Категория", "Счёт", "Счёт получателя",
            "Заметка", "Валюта", "Сумма получателя", "Валюта получателя",
            "Подкатегория",
        ).joinToString(SEP.toString())

        val rows = data.transactions
            .sortedBy { it.dateMillis }
            .map { tx ->
                val sourceCurrency = accountCurrencies[tx.accountId] ?: Currencies.BASE
                val destinationCurrency = tx.toAccountId?.let { accountCurrencies[it] }.orEmpty()
                val category = data.category(tx.categoryId)
                val parentCategory = category?.let { data.rootCategory(it) }
                val subcategoryName = if (category?.parentId != null) category.name else ""
                val received = if (tx.type == TxType.TRANSFER) {
                    tx.toAmountCents ?: if (sourceCurrency == destinationCurrency) {
                        tx.amountCents
                    } else {
                        convert(tx.amountCents, sourceCurrency, destinationCurrency, data.rates)
                    }
                } else {
                    null
                }
                listOf(
                    Formats.csvDateTime(tx.dateMillis),
                    typeLabel(tx.type),
                    Formats.plainAmount(tx.amountCents),
                    parentCategory?.name ?: "",
                    accountNames[tx.accountId] ?: "",
                    tx.toAccountId?.let { accountNames[it] } ?: "",
                    tx.note,
                    sourceCurrency,
                    received?.let { Formats.plainAmount(it) } ?: "",
                    if (tx.type == TxType.TRANSFER) destinationCurrency else "",
                    subcategoryName,
                ).joinToString(SEP.toString()) { escape(it) }
            }

        return "\uFEFF" + (listOf(header) + rows).joinToString("\r\n")
    }

    fun import(text: String, data: AppData): Pair<AppData, ImportResult> {
        val lines = text.removePrefix("\uFEFF").split('\n').map { it.trimEnd('\r') }
        val contentLines = lines.filter { it.isNotBlank() }
        if (contentLines.isEmpty()) return data to ImportResult(0, 0)

        val delimiter = detectDelimiter(contentLines.first())
        var start = 0
        val firstRow = parseLine(contentLines.first(), delimiter)
        val firstCell = firstRow.firstOrNull()?.trim()?.lowercase().orEmpty()
        if (firstCell.contains("дата") || firstCell.contains("date")) start = 1

        val accounts = data.accounts.toMutableList()
        val categories = data.categories.toMutableList()
        val imported = mutableListOf<Transaction>()
        var skipped = 0

        fun validCurrency(code: String, fallback: String = Currencies.BASE): String {
            val normalized = code.trim().uppercase()
            return if (Currencies.all.any { it.code == normalized }) normalized else fallback
        }

        fun accountByName(name: String, currencyHint: String): Account {
            val existing = accounts.firstOrNull { it.name.equals(name, ignoreCase = true) }
            if (existing != null) return existing
            val created = Account(
                name = name,
                icon = "wallet",
                color = Defaults.accountColors[accounts.size % Defaults.accountColors.size],
                currency = validCurrency(currencyHint),
            )
            accounts.add(created)
            return created
        }

        fun categoryByName(name: String, type: TxType): Category? {
            if (name.isBlank()) return null
            val existing = categories.firstOrNull {
                it.parentId == null && it.type == type && it.name.equals(name, ignoreCase = true)
            }
            if (existing != null) return existing
            val created = Category(
                name = name,
                type = type,
                icon = guessIcon(name, type),
                color = Defaults.categoryColors[abs(name.hashCode()) % Defaults.categoryColors.size],
            )
            categories.add(created)
            return created
        }

        fun subcategoryByName(parent: Category?, name: String, type: TxType): Category? {
            if (parent == null || name.isBlank()) return null
            val existing = categories.firstOrNull {
                it.parentId == parent.id && it.name.equals(name, ignoreCase = true)
            }
            if (existing != null) return existing
            val created = Category(
                name = name,
                type = type,
                icon = parent.icon,
                color = parent.color,
                parentId = parent.id,
            )
            categories.add(created)
            return created
        }

        for (index in start until contentLines.size) {
            val cells = parseLine(contentLines[index], delimiter)
            if (cells.all { it.isBlank() }) continue
            fun cell(i: Int): String = cells.getOrNull(i)?.trim().orEmpty()

            val type = parseType(cell(1))
            val amount = Formats.parseCents(cell(2))
            val date = Formats.parseCsvDate(cell(0)) ?: System.currentTimeMillis()
            val rowCurrency = cell(7).ifBlank { Currencies.BASE }

            if (type == null || amount == null || amount <= 0) {
                skipped++
                continue
            }

            val accountName = cell(4)
            if (accountName.isBlank()) {
                skipped++
                continue
            }

            when (type) {
                TxType.EXPENSE, TxType.INCOME -> {
                    val account = accountByName(accountName, rowCurrency)
                    val parentCategory = categoryByName(cell(3), type)
                    val subcategory = subcategoryByName(parentCategory, cell(10), type)
                    val category = subcategory ?: parentCategory
                    imported += Transaction(
                        type = type,
                        amountCents = amount,
                        accountId = account.id,
                        categoryId = category?.id,
                        note = cell(6),
                        dateMillis = date,
                    )
                }
                TxType.TRANSFER -> {
                    val toName = cell(5)
                    if (toName.isBlank() || toName.equals(accountName, ignoreCase = true)) {
                        skipped++
                        continue
                    }
                    val toCurrencyHint = cell(9).ifBlank { rowCurrency }
                    val from = accountByName(accountName, rowCurrency)
                    val to = accountByName(toName, toCurrencyHint)
                    val explicitReceived = Formats.parseCents(cell(8))?.takeIf { it > 0 }
                    imported += Transaction(
                        type = TxType.TRANSFER,
                        amountCents = amount,
                        accountId = from.id,
                        toAccountId = to.id,
                        toAmountCents = explicitReceived
                            ?: if (from.currency == to.currency) amount else null,
                        categoryId = null,
                        note = cell(6),
                        dateMillis = date,
                    )
                }
            }
        }

        if (imported.isEmpty()) return data to ImportResult(0, skipped)
        return data.copy(
            accounts = accounts,
            categories = categories,
            transactions = data.transactions + imported,
        ) to ImportResult(imported.size, skipped)
    }

    private fun convert(
        cents: Long,
        from: String,
        to: String,
        rates: List<CurrencyRate>,
    ): Long {
        val fromRate = Currencies.rateFor(rates, from)
        val toRate = Currencies.rateFor(rates, to)
        if (fromRate <= 0.0 || toRate <= 0.0) return cents
        return (cents.toDouble() * fromRate / toRate).roundToLong()
    }

    private fun typeLabel(type: TxType): String = when (type) {
        TxType.EXPENSE -> "Расход"
        TxType.INCOME -> "Доход"
        TxType.TRANSFER -> "Перевод"
    }

    private fun parseType(value: String): TxType? {
        val v = value.trim().lowercase()
        return when {
            v.startsWith("расход") || v.startsWith("exp") -> TxType.EXPENSE
            v.startsWith("доход") || v.startsWith("inc") -> TxType.INCOME
            v.startsWith("перевод") || v.startsWith("trans") -> TxType.TRANSFER
            else -> null
        }
    }

    private fun detectDelimiter(header: String): Char {
        val semicolons = header.count { it == ';' }
        val commas = header.count { it == ',' }
        return if (semicolons >= commas) ';' else ','
    }

    private fun parseLine(line: String, delimiter: Char): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                inQuotes && c == '"' && i + 1 < line.length && line[i + 1] == '"' -> {
                    current.append('"')
                    i++
                }
                c == '"' -> inQuotes = !inQuotes
                c == delimiter && !inQuotes -> {
                    result.add(current.toString())
                    current.clear()
                }
                else -> current.append(c)
            }
            i++
        }
        result.add(current.toString())
        return result
    }

    private fun escape(value: String): String {
        return if (value.any { it == SEP || it == '"' || it == '\n' || it == '\r' }) {
            "\"" + value.replace("\"", "\"\"") + "\""
        } else {
            value
        }
    }

    private fun guessIcon(name: String, type: TxType): String {
        val n = name.lowercase()
        return when {
            "продукт" in n || "еда" in n || "магазин" in n -> "groceries"
            "кафе" in n || "ресторан" in n || "обед" in n -> "cafe"
            "транспорт" in n || "такси" in n || "бензин" in n -> "transport"
            "жиль" in n || "аренд" in n || "квартир" in n -> "home"
            "здоров" in n || "аптек" in n || "врач" in n -> "health"
            "развлеч" in n || "игр" in n -> "fun"
            "одежд" in n || "обувь" in n -> "clothes"
            "связ" in n || "интернет" in n -> "phone"
            "подпис" in n -> "subscriptions"
            "образован" in n || "учёб" in n || "учеб" in n -> "education"
            "питом" in n || "животн" in n -> "pets"
            "подар" in n -> "gift"
            "путеш" in n || "отпуск" in n -> "travel"
            "спорт" in n || "фитнес" in n -> "sport"
            "зарплат" in n -> "salary"
            "фриланс" in n || "подработ" in n -> "freelance"
            "процент" in n || "вклад" in n -> "percent"
            "дивид" in n -> "percent"
            type == TxType.INCOME -> "salary"
            else -> "other"
        }
    }
}
