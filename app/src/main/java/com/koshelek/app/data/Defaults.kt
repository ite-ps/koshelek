package com.koshelek.app.data

object Defaults {

    val categoryColors = listOf(
        0xFFE57373L, 0xFFFFB74DL, 0xFFFFD54FL, 0xFFAED581L, 0xFF81C784L,
        0xFF4DB6ACL, 0xFF4FC3F7L, 0xFF64B5F6L, 0xFF7986CBL, 0xFFBA68C8L,
        0xFFF06292L, 0xFFA1887FL, 0xFF90A4AEL
    )

    val accountColors = listOf(
        0xFF4E7B62L, 0xFF4C7B9CL, 0xFF8C6E45L, 0xFF7B5C9CL,
        0xFF9C4C5EL, 0xFF4C9C8FL, 0xFF5C6D9CL, 0xFF8C8C45L
    )

    val categoryIcons = listOf(
        "groceries", "cafe", "transport", "home", "health", "fun",
        "clothes", "phone", "subscriptions", "education", "pets", "gift",
        "travel", "sport", "salary", "freelance", "percent", "other"
    )

    val accountIcons = listOf("wallet", "card", "cash", "bank", "savings", "phone")

    fun seed(): AppData {
        val categories = defaultCategories()
        return AppData(
            accounts = listOf(
                Account(name = "Наличные", icon = "cash", color = accountColors[0]),
                Account(name = "Карта", icon = "card", color = accountColors[1]),
            ),
            categories = categories,
            seeded = true,
        )
    }

    fun defaultCategories(): List<Category> {
        var color = 0
        fun col(): Long = categoryColors[color % categoryColors.size].also { color++ }
        return listOf(
            Category(name = "Продукты", type = TxType.EXPENSE, icon = "groceries", color = col()),
            Category(name = "Кафе и рестораны", type = TxType.EXPENSE, icon = "cafe", color = col()),
            Category(name = "Транспорт", type = TxType.EXPENSE, icon = "transport", color = col()),
            Category(name = "Жильё", type = TxType.EXPENSE, icon = "home", color = col()),
            Category(name = "Здоровье", type = TxType.EXPENSE, icon = "health", color = col()),
            Category(name = "Развлечения", type = TxType.EXPENSE, icon = "fun", color = col()),
            Category(name = "Одежда", type = TxType.EXPENSE, icon = "clothes", color = col()),
            Category(name = "Связь и интернет", type = TxType.EXPENSE, icon = "phone", color = col()),
            Category(name = "Подписки", type = TxType.EXPENSE, icon = "subscriptions", color = col()),
            Category(name = "Образование", type = TxType.EXPENSE, icon = "education", color = col()),
            Category(name = "Питомцы", type = TxType.EXPENSE, icon = "pets", color = col()),
            Category(name = "Подарки", type = TxType.INCOME, icon = "gift", color = col()),
            Category(name = "Зарплата", type = TxType.INCOME, icon = "salary", color = col()),
            Category(name = "Фриланс", type = TxType.INCOME, icon = "freelance", color = col()),
            Category(name = "Проценты", type = TxType.INCOME, icon = "percent", color = col()),
            Category(name = "Другое", type = TxType.EXPENSE, icon = "other", color = col()),
            Category(name = "Другое", type = TxType.INCOME, icon = "other", color = col()),
        )
    }
}
