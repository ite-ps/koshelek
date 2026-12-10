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
        "travel", "sport", "salary", "freelance", "percent", "marketplace",
        "people", "other"
    )

    val accountIcons = listOf("wallet", "card", "cash", "bank", "savings", "phone")

    private data class CategorySpec(
        val name: String,
        val type: TxType,
        val icon: String,
        val color: Long,
        val subcategories: List<String> = emptyList(),
    )

    private fun categorySpecs(): List<CategorySpec> {
        var colorIndex = 0
        fun nextColor(): Long = categoryColors[colorIndex++ % categoryColors.size]

        return listOf(
            CategorySpec(
                name = "Продукты",
                type = TxType.EXPENSE,
                icon = "groceries",
                color = nextColor(),
                subcategories = listOf(
                    "Магнит", "Пятёрочка", "Перекрёсток", "Лента", "Дикси",
                    "ВкусВилл", "Ашан", "Метро", "О'Кей", "Самокат",
                ),
            ),
            CategorySpec("Кафе и рестораны", TxType.EXPENSE, "cafe", nextColor()),
            CategorySpec(
                name = "Транспорт",
                type = TxType.EXPENSE,
                icon = "transport",
                color = nextColor(),
                subcategories = listOf(
                    "Такси", "Автобус", "Метро", "Электричка", "Каршеринг", "Бензин",
                ),
            ),
            CategorySpec("Жильё", TxType.EXPENSE, "home", nextColor()),
            CategorySpec("Здоровье", TxType.EXPENSE, "health", nextColor()),
            CategorySpec("Развлечения", TxType.EXPENSE, "fun", nextColor()),
            CategorySpec("Одежда", TxType.EXPENSE, "clothes", nextColor()),
            CategorySpec("Связь и интернет", TxType.EXPENSE, "phone", nextColor()),
            CategorySpec("Подписки", TxType.EXPENSE, "subscriptions", nextColor()),
            CategorySpec("Образование", TxType.EXPENSE, "education", nextColor()),
            CategorySpec("Питомцы", TxType.EXPENSE, "pets", nextColor()),
            CategorySpec(
                name = "Маркетплейсы",
                type = TxType.EXPENSE,
                icon = "marketplace",
                color = nextColor(),
                subcategories = listOf(
                    "Ozon", "Wildberries", "AliExpress", "Яндекс Маркет", "Мегамаркет",
                ),
            ),
            CategorySpec(
                name = "Переводы людям",
                type = TxType.EXPENSE,
                icon = "people",
                color = nextColor(),
                subcategories = listOf(
                    "Другу", "Родственникам", "По номеру телефона", "На карту",
                    "Возврат долга", "Другое",
                ),
            ),
            CategorySpec("Другое", TxType.EXPENSE, "other", nextColor()),
            CategorySpec("Подарки", TxType.INCOME, "gift", nextColor()),
            CategorySpec("Зарплата", TxType.INCOME, "salary", nextColor()),
            CategorySpec("Фриланс", TxType.INCOME, "freelance", nextColor()),
            CategorySpec("Проценты", TxType.INCOME, "percent", nextColor()),
            CategorySpec("Другое", TxType.INCOME, "other", nextColor()),
        )
    }

    fun seed(): AppData = AppData(
        accounts = listOf(
            Account(name = "Наличные", icon = "cash", color = accountColors[0]),
            Account(name = "Карта", icon = "card", color = accountColors[1]),
        ),
        categories = defaultCategories(),
        seeded = true,
        schema = 3,
    )

    fun defaultCategories(): List<Category> {
        val result = mutableListOf<Category>()
        categorySpecs().forEach { spec ->
            val parent = Category(
                name = spec.name,
                type = spec.type,
                icon = spec.icon,
                color = spec.color,
            )
            result += parent
            spec.subcategories.forEach { subName ->
                result += Category(
                    name = subName,
                    type = spec.type,
                    icon = spec.icon,
                    color = spec.color,
                    parentId = parent.id,
                )
            }
        }
        return result
    }

    /**
     * Добавляет подкатегории и новые категории к данным версий до 1.3.
     * Выполняется один раз: после миграции schema = 3.
     */
    fun migrateCategories(data: AppData): AppData {
        if (data.schema >= 3) return data

        val categories = data.categories.toMutableList()

        categorySpecs().forEach { spec ->
            val existingParent = categories.firstOrNull {
                it.parentId == null &&
                    it.type == spec.type &&
                    it.name.equals(spec.name, ignoreCase = true)
            }
            val parent = existingParent ?: Category(
                name = spec.name,
                type = spec.type,
                icon = spec.icon,
                color = spec.color,
            ).also { categories += it }

            spec.subcategories.forEach { subName ->
                val exists = categories.any {
                    it.parentId == parent.id && it.name.equals(subName, ignoreCase = true)
                }
                if (!exists) {
                    categories += Category(
                        name = subName,
                        type = spec.type,
                        icon = parent.icon,
                        color = parent.color,
                        parentId = parent.id,
                    )
                }
            }
        }

        return data.copy(categories = categories, schema = 3)
    }
}
