package com.koshelek.app.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LaptopMac
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Redeem
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.vector.ImageVector

object AppIcons {

    private val icons: Map<String, ImageVector> = mapOf(
        "wallet" to Icons.Rounded.AccountBalanceWallet,
        "card" to Icons.Rounded.CreditCard,
        "cash" to Icons.Rounded.Payments,
        "bank" to Icons.Rounded.AccountBalance,
        "savings" to Icons.Rounded.Savings,
        "phone" to Icons.Rounded.Smartphone,
        "groceries" to Icons.Rounded.ShoppingCart,
        "cafe" to Icons.Rounded.Restaurant,
        "transport" to Icons.Rounded.DirectionsCar,
        "home" to Icons.Rounded.Home,
        "health" to Icons.Rounded.Favorite,
        "fun" to Icons.Rounded.Celebration,
        "clothes" to Icons.Rounded.Checkroom,
        "subscriptions" to Icons.Rounded.Subscriptions,
        "education" to Icons.Rounded.School,
        "pets" to Icons.Rounded.Pets,
        "gift" to Icons.Rounded.Redeem,
        "travel" to Icons.Rounded.Flight,
        "sport" to Icons.Rounded.FitnessCenter,
        "salary" to Icons.Rounded.Work,
        "freelance" to Icons.Rounded.LaptopMac,
        "percent" to Icons.Rounded.Percent,
        "other" to Icons.Rounded.Category,
        "currency" to Icons.Rounded.CurrencyExchange,
        "search" to Icons.Rounded.Search,
        "widget" to Icons.Rounded.Widgets,
        "marketplace" to Icons.Rounded.Storefront,
        "people" to Icons.Rounded.People,
        "export" to Icons.Rounded.FileDownload,
        "import" to Icons.Rounded.FileUpload,
        "palette" to Icons.Rounded.Palette,
        "info" to Icons.Rounded.Info,
        "reset" to Icons.Rounded.RestartAlt,
    )

    fun get(name: String?): ImageVector = icons[name] ?: Icons.Rounded.Category

    val categoryIcons: List<String> = listOf(
        "groceries", "cafe", "transport", "home", "health", "fun",
        "clothes", "subscriptions", "education", "pets", "gift", "travel",
        "sport", "salary", "freelance", "percent", "other",
    )

    val accountIcons: List<String> = listOf("wallet", "card", "cash", "bank", "savings", "phone")
}
