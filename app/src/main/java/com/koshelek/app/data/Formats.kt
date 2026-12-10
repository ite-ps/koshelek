package com.koshelek.app.data

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import kotlin.math.abs

object Formats {

    private val MONTHS_NOM = arrayOf(
        "Январь", "Февраль", "Март", "Апрель", "Май", "Июнь",
        "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь"
    )
    private val MONTHS_GEN = arrayOf(
        "января", "февраля", "марта", "апреля", "мая", "июня",
        "июля", "августа", "сентября", "октября", "ноября", "декабря"
    )
    private val MONTHS_SHORT = arrayOf(
        "янв", "фев", "мар", "апр", "май", "июн",
        "июл", "авг", "сен", "окт", "ноя", "дек"
    )
    private val WEEKDAYS = arrayOf("пн", "вт", "ср", "чт", "пт", "сб", "вс")

    private fun groupDigits(value: Long): String {
        val s = value.toString()
        val sb = StringBuilder()
        for ((i, c) in s.withIndex()) {
            if (i > 0 && (s.length - i) % 3 == 0) sb.append('\u00A0')
            sb.append(c)
        }
        return sb.toString()
    }

    fun money(cents: Long, withSymbol: Boolean = true, forceDecimals: Boolean = false): String {
        val negative = cents < 0
        val abs = abs(cents)
        val rub = abs / 100
        val kop = (abs % 100).toInt()
        val decimals = if (forceDecimals || kop != 0) ",%02d".format(kop) else ""
        return buildString {
            if (negative) append('\u2212')
            append(groupDigits(rub))
            append(decimals)
            if (withSymbol) append(" \u20BD")
        }
    }

    fun signedMoney(
        cents: Long,
        type: TxType,
        currency: String = Currencies.BASE,
        withSymbol: Boolean = true,
    ): String {
        val value = abs(cents)
        val formatted = when {
            withSymbol -> moneyIn(value, currency)
            else -> money(value, withSymbol = false)
        }
        return when (type) {
            TxType.EXPENSE -> "\u2212" + formatted
            TxType.INCOME -> "+" + formatted
            TxType.TRANSFER -> formatted
        }
    }

    fun moneyIn(cents: Long, currency: String, forceDecimals: Boolean = false): String =
        money(cents, withSymbol = false, forceDecimals = forceDecimals) +
            " " + Currencies.symbol(currency)

    fun plainAmount(cents: Long): String {
        val neg = if (cents < 0) "-" else ""
        val abs = abs(cents)
        val rub = abs / 100
        val kop = (abs % 100).toInt()
        return neg + rub + "," + "%02d".format(kop)
    }

    fun amountForInput(cents: Long): String {
        val neg = if (cents < 0) "-" else ""
        val abs = abs(cents)
        val rub = abs / 100
        val kop = (abs % 100).toInt()
        return if (kop == 0) "$neg$rub" else "$neg$rub," + "%02d".format(kop)
    }

    fun parseCents(text: String): Long? {
        if (text.isBlank()) return null
        var s = text.trim()
            .replace("\u00A0", "")
            .replace(" ", "")
            .replace("\u20BD", "")
            .replace(',', '.')
        if (s.isEmpty() || s == "-" || s == "." || s == "-.") return null
        if (!Regex("^-?\\d{0,12}(\\.\\d{0,2})?$").matches(s)) return null
        return runCatching {
            BigDecimal(s).setScale(2, RoundingMode.HALF_UP).movePointRight(2).longValueExact()
        }.getOrNull()
    }

    fun parseRate(text: String): Double? {
        val cleaned = text.trim()
            .replace("\u00A0", "")
            .replace(" ", "")
            .replace(',', '.')
        if (cleaned.isEmpty()) return null
        return runCatching { BigDecimal(cleaned).toDouble() }
            .getOrNull()
            ?.takeIf { it > 0.0 && it.isFinite() }
    }

    fun rateForInput(rate: Double): String =
        BigDecimal.valueOf(rate).stripTrailingZeros().toPlainString().replace('.', ',')

    fun monthTitle(month: YearMonth): String = "${MONTHS_NOM[month.monthValue - 1]} ${month.year}"

    fun monthShort(month: YearMonth): String = "${MONTHS_SHORT[month.monthValue - 1]} ${month.year}"

    fun monthName(month: YearMonth): String = MONTHS_NOM[month.monthValue - 1]

    fun toLocalDate(millis: Long): LocalDate =
        Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()

    fun toLocalDateTime(millis: Long): LocalDateTime =
        Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDateTime()

    fun monthOf(millis: Long): YearMonth = YearMonth.from(toLocalDate(millis))

    fun dateToMillis(date: LocalDate): Long =
        date.atTime(LocalTime.NOON).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    fun utcDateMillis(date: LocalDate): Long =
        date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    fun dateLabel(date: LocalDate, withYear: Boolean = false): String {
        val base = "${date.dayOfMonth} ${MONTHS_GEN[date.monthValue - 1]}"
        return if (withYear) "$base ${date.year}" else base
    }

    fun fullDate(millis: Long): String {
        val date = toLocalDate(millis)
        return "${date.dayOfMonth} ${MONTHS_GEN[date.monthValue - 1]} ${date.year}"
    }

    fun dayHeader(date: LocalDate, today: LocalDate = LocalDate.now()): String = when {
        date == today -> "Сегодня"
        date == today.minusDays(1) -> "Вчера"
        date.year == today.year -> "${date.dayOfMonth} ${MONTHS_GEN[date.monthValue - 1]}, ${WEEKDAYS[date.dayOfWeek.value - 1]}"
        else -> "${date.dayOfMonth} ${MONTHS_GEN[date.monthValue - 1]} ${date.year}"
    }

    fun weekdayShort(date: LocalDate): String = WEEKDAYS[date.dayOfWeek.value - 1]

    private val CSV_DATE_TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

    fun csvDateTime(millis: Long): String = toLocalDateTime(millis).format(CSV_DATE_TIME)

    private val CSV_PARSERS = listOf(
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"),
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
        DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"),
        DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm"),
        DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm"),
    )
    private val CSV_DATE_PARSERS = listOf(
        DateTimeFormatter.ofPattern("yyyy-MM-dd"),
        DateTimeFormatter.ofPattern("dd.MM.yyyy"),
    )

    fun parseCsvDate(text: String): Long? {
        val value = text.trim()
        if (value.isEmpty()) return null
        for (fmt in CSV_PARSERS) {
            runCatching { return LocalDateTime.parse(value, fmt).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli() }
        }
        for (fmt in CSV_DATE_PARSERS) {
            runCatching { return dateToMillis(LocalDate.parse(value, fmt)) }
        }
        return null
    }

    fun recurrenceLabel(recurrence: Recurrence): String = when (recurrence) {
        Recurrence.DAILY -> "Каждый день"
        Recurrence.WEEKLY -> "Каждую неделю"
        Recurrence.MONTHLY -> "Каждый месяц"
    }

    fun monthShort(number: Int): String = MONTHS_SHORT[(number - 1).coerceIn(0, 11)]

    fun rangeLabel(start: LocalDate, endExclusive: LocalDate): String {
        val end = endExclusive.minusDays(1)
        return when {
            start.year == end.year && start.monthValue == end.monthValue ->
                "${start.dayOfMonth}\u2013${end.dayOfMonth} ${MONTHS_GEN[end.monthValue - 1]} ${start.year}"
            start.year == end.year ->
                "${start.dayOfMonth} ${MONTHS_GEN[start.monthValue - 1]} \u2013 " +
                    "${end.dayOfMonth} ${MONTHS_GEN[end.monthValue - 1]} ${start.year}"
            else ->
                "${dateLabel(start, withYear = true)} \u2013 ${dateLabel(end, withYear = true)}"
        }
    }

    fun recurrenceShort(recurrence: Recurrence): String = when (recurrence) {
        Recurrence.DAILY -> "день"
        Recurrence.WEEKLY -> "неделя"
        Recurrence.MONTHLY -> "месяц"
    }

    fun plural(count: Int, one: String, few: String, many: String): String {
        val n = abs(count) % 100
        if (n in 11..14) return many
        return when (n % 10) {
            1 -> one
            2, 3, 4 -> few
            else -> many
        }
    }

    fun operations(count: Int): String =
        "$count " + plural(count, "операция", "операции", "операций")
}
