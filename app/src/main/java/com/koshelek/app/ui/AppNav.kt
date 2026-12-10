package com.koshelek.app.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.koshelek.app.data.AppData
import com.koshelek.app.data.TxType
import com.koshelek.app.ui.screens.AboutScreen
import com.koshelek.app.ui.screens.AccountEditScreen
import com.koshelek.app.ui.screens.AccountsScreen
import com.koshelek.app.ui.screens.AppearanceScreen
import com.koshelek.app.ui.screens.BudgetEditScreen
import com.koshelek.app.ui.screens.BudgetsScreen
import com.koshelek.app.ui.screens.CategoriesScreen
import com.koshelek.app.ui.screens.CategoryEditScreen
import com.koshelek.app.ui.screens.CurrencySettingsScreen
import com.koshelek.app.ui.screens.HomeScreen
import com.koshelek.app.ui.screens.MoreScreen
import com.koshelek.app.ui.screens.RecurringEditScreen
import com.koshelek.app.ui.screens.RecurringScreen
import com.koshelek.app.ui.screens.SearchScreen
import com.koshelek.app.ui.screens.StatsScreen
import com.koshelek.app.ui.screens.TransactionEditScreen

object Routes {
    const val HOME = "home"
    const val STATS = "stats"
    const val BUDGETS = "budgets"
    const val MORE = "more"
    const val ACCOUNTS = "accounts"
    const val CATEGORIES = "categories"
    const val RECURRING = "recurring"
    const val CURRENCIES = "currencies"
    const val SEARCH = "search"
    const val APPEARANCE = "appearance"
    const val ABOUT = "about"

    const val ACCOUNT_EDIT = "accountEdit?accountId={accountId}"
    const val CATEGORY_EDIT = "categoryEdit?categoryId={categoryId}&parentId={parentId}&type={type}"
    const val RECURRING_EDIT = "recurringEdit?ruleId={ruleId}"
    const val BUDGET_EDIT = "budgetEdit?budgetId={budgetId}"
    const val TRANSACTION_EDIT = "transactionEdit?transactionId={transactionId}&type={type}"

    fun accountEdit(id: String? = null) = "accountEdit?accountId=${id.orEmpty()}"
    fun categoryEdit(id: String? = null, type: TxType? = null, parentId: String? = null) =
        "categoryEdit?categoryId=${id.orEmpty()}&parentId=${parentId.orEmpty()}&type=${type?.name.orEmpty()}"
    fun recurringEdit(id: String? = null) = "recurringEdit?ruleId=${id.orEmpty()}"
    fun budgetEdit(id: String? = null) = "budgetEdit?budgetId=${id.orEmpty()}"
    fun transactionEdit(id: String? = null, type: TxType? = null) =
        "transactionEdit?transactionId=${id.orEmpty()}&type=${type?.name.orEmpty()}"
}

private data class BottomDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

private val bottomDestinations = listOf(
    BottomDestination(Routes.HOME, "Главная", Icons.Rounded.Home),
    BottomDestination(Routes.STATS, "Статистика", Icons.Rounded.BarChart),
    BottomDestination(Routes.BUDGETS, "Бюджеты", Icons.Rounded.Savings),
    BottomDestination(Routes.MORE, "Ещё", Icons.Rounded.MoreHoriz),
)

@Composable
fun AppRoot(
    viewModel: WalletViewModel,
    data: AppData,
    openAddTransaction: Boolean = false,
    onOpenAddHandled: () -> Unit = {},
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = bottomDestinations.any { it.route == currentRoute }

    LaunchedEffect(openAddTransaction) {
        if (openAddTransaction) {
            navController.navigate(Routes.transactionEdit(type = TxType.EXPENSE))
            onOpenAddHandled()
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshRecurring()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun switchTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.systemBars,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                    bottomDestinations.forEach { destination ->
                        NavigationBarItem(
                            selected = currentRoute == destination.route,
                            onClick = { switchTab(destination.route) },
                            icon = { Icon(destination.icon, contentDescription = null) },
                            label = { Text(destination.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    data = data,
                    onAddTransaction = {
                        navController.navigate(Routes.transactionEdit(type = TxType.EXPENSE))
                    },
                    onOpenAccounts = { navController.navigate(Routes.ACCOUNTS) },
                    onEditAccount = { navController.navigate(Routes.accountEdit(it)) },
                    onEditTransaction = { navController.navigate(Routes.transactionEdit(it)) },
                    onSearch = { navController.navigate(Routes.SEARCH) },
                )
            }

            composable(Routes.STATS) {
                StatsScreen(data = data)
            }

            composable(Routes.BUDGETS) {
                BudgetsScreen(
                    data = data,
                    onAddBudget = { navController.navigate(Routes.budgetEdit()) },
                    onEditBudget = { navController.navigate(Routes.budgetEdit(it)) },
                    onAddTransaction = {
                        navController.navigate(Routes.transactionEdit(type = TxType.EXPENSE))
                    },
                )
            }

            composable(Routes.MORE) {
                MoreScreen(
                    data = data,
                    viewModel = viewModel,
                    onOpenAccounts = { navController.navigate(Routes.ACCOUNTS) },
                    onOpenCategories = { navController.navigate(Routes.CATEGORIES) },
                    onOpenRecurring = { navController.navigate(Routes.RECURRING) },
                    onOpenCurrencies = { navController.navigate(Routes.CURRENCIES) },
                    onOpenSearch = { navController.navigate(Routes.SEARCH) },
                    onOpenAppearance = { navController.navigate(Routes.APPEARANCE) },
                    onOpenAbout = { navController.navigate(Routes.ABOUT) },
                )
            }

            composable(Routes.ACCOUNTS) {
                AccountsScreen(
                    data = data,
                    onAddAccount = { navController.navigate(Routes.accountEdit()) },
                    onEditAccount = { navController.navigate(Routes.accountEdit(it)) },
                    onBack = { navController.popBackStack() },
                )
            }

            composable(
                route = Routes.ACCOUNT_EDIT,
                arguments = listOf(
                    navArgument("accountId") {
                        type = NavType.StringType
                        defaultValue = ""
                    },
                ),
            ) { entry ->
                val accountId = entry.arguments?.getString("accountId")?.takeIf { it.isNotBlank() }
                AccountEditScreen(
                    data = data,
                    accountId = accountId,
                    onSave = {
                        viewModel.saveAccount(it)
                        navController.popBackStack()
                    },
                    onDelete = {
                        viewModel.deleteAccount(it)
                        navController.popBackStack()
                    },
                    onBack = { navController.popBackStack() },
                )
            }

            composable(Routes.CATEGORIES) {
                CategoriesScreen(
                    data = data,
                    onAddCategory = { navController.navigate(Routes.categoryEdit(type = it)) },
                    onAddSubcategory = { navController.navigate(Routes.categoryEdit(parentId = it)) },
                    onEditCategory = { navController.navigate(Routes.categoryEdit(id = it)) },
                    onDeleteCategory = { viewModel.deleteCategory(it) },
                    onBack = { navController.popBackStack() },
                )
            }

            composable(
                route = Routes.CATEGORY_EDIT,
                arguments = listOf(
                    navArgument("categoryId") {
                        type = NavType.StringType
                        defaultValue = ""
                    },
                    navArgument("parentId") {
                        type = NavType.StringType
                        defaultValue = ""
                    },
                    navArgument("type") {
                        type = NavType.StringType
                        defaultValue = ""
                    },
                ),
            ) { entry ->
                val categoryId = entry.arguments?.getString("categoryId")?.takeIf { it.isNotBlank() }
                val parentId = entry.arguments?.getString("parentId")?.takeIf { it.isNotBlank() }
                val typeName = entry.arguments?.getString("type")?.takeIf { it.isNotBlank() }
                CategoryEditScreen(
                    data = data,
                    categoryId = categoryId,
                    initialTypeName = typeName,
                    initialParentId = parentId,
                    onSave = {
                        viewModel.saveCategory(it)
                        navController.popBackStack()
                    },
                    onDelete = {
                        viewModel.deleteCategory(it)
                        navController.popBackStack()
                    },
                    onBack = { navController.popBackStack() },
                )
            }

            composable(Routes.RECURRING) {
                RecurringScreen(
                    data = data,
                    onAddRule = { navController.navigate(Routes.recurringEdit()) },
                    onEditRule = { navController.navigate(Routes.recurringEdit(it)) },
                    onToggleRule = { id, active -> viewModel.toggleRule(id, active) },
                    onBack = { navController.popBackStack() },
                )
            }

            composable(
                route = Routes.RECURRING_EDIT,
                arguments = listOf(
                    navArgument("ruleId") {
                        type = NavType.StringType
                        defaultValue = ""
                    },
                ),
            ) { entry ->
                val ruleId = entry.arguments?.getString("ruleId")?.takeIf { it.isNotBlank() }
                RecurringEditScreen(
                    data = data,
                    ruleId = ruleId,
                    onSave = {
                        viewModel.saveRule(it)
                        navController.popBackStack()
                    },
                    onDelete = {
                        viewModel.deleteRule(it)
                        navController.popBackStack()
                    },
                    onManageCategories = { navController.navigate(Routes.CATEGORIES) },
                    onBack = { navController.popBackStack() },
                )
            }

            composable(
                route = Routes.BUDGET_EDIT,
                arguments = listOf(
                    navArgument("budgetId") {
                        type = NavType.StringType
                        defaultValue = ""
                    },
                ),
            ) { entry ->
                val budgetId = entry.arguments?.getString("budgetId")?.takeIf { it.isNotBlank() }
                BudgetEditScreen(
                    data = data,
                    budgetId = budgetId,
                    preselectedCategoryId = null,
                    onSave = {
                        viewModel.saveBudget(it)
                        navController.popBackStack()
                    },
                    onDelete = {
                        viewModel.deleteBudget(it)
                        navController.popBackStack()
                    },
                    onBack = { navController.popBackStack() },
                )
            }

            composable(
                route = Routes.TRANSACTION_EDIT,
                arguments = listOf(
                    navArgument("transactionId") {
                        type = NavType.StringType
                        defaultValue = ""
                    },
                    navArgument("type") {
                        type = NavType.StringType
                        defaultValue = ""
                    },
                ),
            ) { entry ->
                val transactionId = entry.arguments?.getString("transactionId")?.takeIf { it.isNotBlank() }
                val typeName = entry.arguments?.getString("type")?.takeIf { it.isNotBlank() }
                TransactionEditScreen(
                    data = data,
                    transactionId = transactionId,
                    initialTypeName = typeName,
                    onSave = {
                        viewModel.saveTransaction(it)
                        navController.popBackStack()
                    },
                    onDelete = {
                        viewModel.deleteTransaction(it)
                        navController.popBackStack()
                    },
                    onManageCategories = { navController.navigate(Routes.CATEGORIES) },
                    onBack = { navController.popBackStack() },
                )
            }

            composable(Routes.APPEARANCE) {
                AppearanceScreen(
                    theme = data.preferences.theme,
                    dynamicColor = data.preferences.dynamicColor,
                    onSetTheme = { viewModel.setTheme(it) },
                    onSetDynamic = { viewModel.setDynamicColor(it) },
                    onBack = { navController.popBackStack() },
                )
            }

            composable(Routes.CURRENCIES) {
                CurrencySettingsScreen(
                    data = data,
                    onSave = {
                        viewModel.setRates(it)
                        navController.popBackStack()
                    },
                    onBack = { navController.popBackStack() },
                )
            }

            composable(Routes.SEARCH) {
                SearchScreen(
                    data = data,
                    onEditTransaction = { navController.navigate(Routes.transactionEdit(it)) },
                    onBack = { navController.popBackStack() },
                )
            }

            composable(Routes.ABOUT) {
                AboutScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}
