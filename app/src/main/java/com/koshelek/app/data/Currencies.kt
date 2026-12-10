package com.koshelek.app.data

import kotlinx.serialization.Serializable

@Serializable
data class CurrencyRate(
    val code: String,
    val rateToBase: Double,
)

data class CurrencyInfo(
    val code: String,
    val symbol: String,
    val name: String,
)

object Currencies {

    const val BASE = "RUB"

    val all: List<CurrencyInfo> = listOf(
        CurrencyInfo("RUB", "\u20BD", "Российский рубль"),
        CurrencyInfo("USD", "$", "Доллар США"),
        CurrencyInfo("EUR", "\u20AC", "Евро"),
        CurrencyInfo("KZT", "\u20B8", "Казахстанский тенге"),
        CurrencyInfo("BYN", "Br", "Белорусский рубль"),
        CurrencyInfo("AMD", "\u058F", "Армянский драм"),
        CurrencyInfo("GEL", "\u20BE", "Грузинский лари"),
        CurrencyInfo("TRY", "\u20BA", "Турецкая лира"),
        CurrencyInfo("CNY", "\u00A5", "Китайский юань"),
        CurrencyInfo("AED", "\u062F.\u0625", "Дирхам ОАЭ"),
    )

    fun info(code: String): CurrencyInfo =
        all.firstOrNull { it.code == code } ?: CurrencyInfo(code, code, code)

    fun symbol(code: String): String = info(code).symbol

    fun name(code: String): String = info(code).name

    fun display(code: String): String = "$code \u00B7 ${symbol(code)}"

    fun defaultRates(): List<CurrencyRate> = listOf(
        CurrencyRate("RUB", 1.0),
        CurrencyRate("USD", 90.0),
        CurrencyRate("EUR", 100.0),
        CurrencyRate("KZT", 0.18),
        CurrencyRate("BYN", 27.5),
        CurrencyRate("AMD", 0.23),
        CurrencyRate("GEL", 33.0),
        CurrencyRate("TRY", 2.2),
        CurrencyRate("CNY", 12.5),
        CurrencyRate("AED", 24.5),
    )

    fun rateFor(rates: List<CurrencyRate>, code: String): Double {
        if (code == BASE) return 1.0
        return rates.firstOrNull { it.code == code }?.rateToBase?.takeIf { it > 0.0 } ?: 1.0
    }
}
