package com.koshelek.app.data

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

object RecurringEngine {

    fun applyDue(data: AppData, today: LocalDate = LocalDate.now()): AppData {
        if (data.recurring.isEmpty()) return data
        var changed = false
        val generated = mutableListOf<Transaction>()

        val rules = data.recurring.map { rule ->
            if (!rule.active) return@map rule
            var date = LocalDate.ofEpochDay(rule.nextDateEpochDay)
            if (date.isAfter(today)) return@map rule

            var guard = 0
            while (!date.isAfter(today) && guard < 366) {
                generated += Transaction(
                    type = rule.type,
                    amountCents = rule.amountCents,
                    accountId = rule.accountId,
                    categoryId = rule.categoryId,
                    note = rule.note,
                    dateMillis = dateToMillis(date),
                )
                date = advance(date, rule.recurrence)
                guard++
            }
            if (guard >= 366 && !date.isAfter(today)) {
                date = today.plusDays(1)
            }
            changed = true
            rule.copy(nextDateEpochDay = date.toEpochDay())
        }

        if (!changed) return data
        return data.copy(
            transactions = data.transactions + generated,
            recurring = rules,
        )
    }

    fun advance(date: LocalDate, recurrence: Recurrence): LocalDate = when (recurrence) {
        Recurrence.DAILY -> date.plusDays(1)
        Recurrence.WEEKLY -> date.plusWeeks(1)
        Recurrence.MONTHLY -> date.plusMonths(1)
    }

    fun dateToMillis(date: LocalDate): Long =
        date.atTime(LocalTime.NOON).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
}
