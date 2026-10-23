package edu.final_year.webmmobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import edu.final_year.webmmobile.ui.auth.AuthViewModel
import edu.final_year.webmmobile.ui.auth.AuthViewModelFactory
import edu.final_year.webmmobile.ui.client.ClientViewModel
import edu.final_year.webmmobile.ui.client.ClientViewModelFactory
import edu.final_year.webmmobile.ui.inventory.InventoryViewModel
import edu.final_year.webmmobile.ui.inventory.InventoryViewModelFactory
import edu.final_year.webmmobile.ui.printer.PrinterViewModel
import edu.final_year.webmmobile.ui.printer.PrinterViewModelFactory
import edu.final_year.webmmobile.ui.sale.SaleViewModel
import edu.final_year.webmmobile.ui.sale.SaleViewModelFactory
import edu.final_year.webmmobile.ui.screens.CategoriesScreen
import edu.final_year.webmmobile.ui.screens.ClientsScreen
import edu.final_year.webmmobile.ui.screens.CreateStoreScreen
import edu.final_year.webmmobile.ui.screens.LoginScreen
import edu.final_year.webmmobile.ui.screens.MakeSaleScreen
import edu.final_year.webmmobile.ui.screens.PrinterManagementScreen
import edu.final_year.webmmobile.ui.screens.ProductsScreen
import edu.final_year.webmmobile.ui.screens.SalesScreen
import edu.final_year.webmmobile.ui.screens.SettingsScreen
import edu.final_year.webmmobile.ui.screens.StoreFiscalDetailsScreen
import edu.final_year.webmmobile.ui.screens.SignupScreen
import edu.final_year.webmmobile.ui.screens.StaffScreen
import edu.final_year.webmmobile.ui.screens.StoreDashboardScreen
import edu.final_year.webmmobile.ui.screens.WhosWorkingScreen
import edu.final_year.webmmobile.ui.session.StaffSessionViewModel
import edu.final_year.webmmobile.ui.staff.StaffViewModel
import edu.final_year.webmmobile.ui.staff.StaffViewModelFactory
import edu.final_year.webmmobile.ui.staff.WhosWorkingViewModel
import edu.final_year.webmmobile.ui.staff.WhosWorkingViewModelFactory
import edu.final_year.webmmobile.ui.store.StoreViewModel
import edu.final_year.webmmobile.ui.store.StoreViewModelFactory
import edu.final_year.webmmobile.ui.theme.Webm_mobileTheme

private object Routes {
    const val SIGNUP = "signup"
    const val LOGIN = "login"
    const val CREATE_STORE = "create_store"
    const val WHOS_WORKING = "whos_working/{storeId}/{storeName}"
    const val STORE_DASHBOARD = "store_dashboard/{storeId}/{storeName}"
    const val CATEGORIES = "categories/{storeId}/{storeName}"
    const val PRODUCTS = "products/{storeId}/{storeName}"
    const val CLIENTS = "clients/{storeId}"
    const val STAFF = "staff/{storeId}/{storeName}"
    const val MAKE_SALE = "make_sale/{storeId}/{storeName}"
    const val SALES = "sales/{storeId}/{storeName}"
    const val SETTINGS = "settings/{storeId}"
    const val STORE_FISCAL_DETAILS = "store_fiscal_details/{storeId}"
    const val PRINTER_MANAGEMENT = "printer_management"

    fun whosWorking(storeId: String, storeName: String) =
        "whos_working/$storeId/${java.net.URLEncoder.encode(storeName, "UTF-8")}"
    fun storeDashboard(storeId: String, storeName: String) =
        "store_dashboard/$storeId/${java.net.URLEncoder.encode(storeName, "UTF-8")}"
    fun categories(storeId: String, storeName: String) =
        "categories/$storeId/${java.net.URLEncoder.encode(storeName, "UTF-8")}"
    fun products(storeId: String, storeName: String) =
        "products/$storeId/${java.net.URLEncoder.encode(storeName, "UTF-8")}"
    fun clients(storeId: String) = "clients/$storeId"
    fun staff(storeId: String, storeName: String) =
        "staff/$storeId/${java.net.URLEncoder.encode(storeName, "UTF-8")}"
    fun makeSale(storeId: String, storeName: String) =
        "make_sale/$storeId/${java.net.URLEncoder.encode(storeName, "UTF-8")}"
    fun sales(storeId: String, storeName: String) =
        "sales/$storeId/${java.net.URLEncoder.encode(storeName, "UTF-8")}"
    fun settings(storeId: String) = "settings/$storeId"
    fun storeFiscalDetails(storeId: String) = "store_fiscal_details/$storeId"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as WebmApplication

        setContent {
            Webm_mobileTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    WebmNavHost(app = app, modifier = Modifier.padding(innerPadding))
                }
            }
        }
    }
}

@Composable
private fun WebmNavHost(app: WebmApplication, modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    val authViewModel: AuthViewModel = viewModel(factory = AuthViewModelFactory(app.authRepository))
    val storeViewModel: StoreViewModel = viewModel(factory = StoreViewModelFactory(app.storeRepository))
    val staffSessionViewModel: StaffSessionViewModel = viewModel()
    val printerViewModel: PrinterViewModel = viewModel(
        factory = PrinterViewModelFactory(app.bluetoothPrinterManager, app.printerPreferences)
    )

    NavHost(navController = navController, startDestination = Routes.LOGIN, modifier = modifier) {
        composable(Routes.SIGNUP) {
            SignupScreen(
                viewModel = authViewModel,
                onSignupSuccess = {
                    navController.navigate(Routes.CREATE_STORE) {
                        popUpTo(Routes.LOGIN) { inclusive = true }
                    }
                },
                onNavigateToLogin = { navController.navigate(Routes.LOGIN) }
            )
        }
        composable(Routes.LOGIN) {
            LoginScreen(
                viewModel = authViewModel,
                onLoginSuccess = {
                    storeViewModel.checkForExistingStore { store ->
                        if (store != null) {
                            navController.navigate(Routes.whosWorking(store.id, store.name)) {
                                popUpTo(Routes.LOGIN) { inclusive = true }
                            }
                        } else {
                            navController.navigate(Routes.CREATE_STORE) {
                                popUpTo(Routes.LOGIN) { inclusive = true }
                            }
                        }
                    }
                },
                onNavigateToSignup = { navController.navigate(Routes.SIGNUP) }
            )
        }
        composable(Routes.CREATE_STORE) {
            CreateStoreScreen(
                storeViewModel = storeViewModel,
                authViewModel = authViewModel,
                onLoggedOut = {
                    staffSessionViewModel.clear()
                    navController.navigate(Routes.LOGIN) {
                        popUpTo(0)
                    }
                },
                onStoreCreated = { storeId, storeName ->
                    navController.navigate(Routes.whosWorking(storeId, storeName)) {
                        popUpTo(Routes.CREATE_STORE) { inclusive = true }
                    }
                }
            )
        }
        composable(
            Routes.WHOS_WORKING,
            arguments = listOf(
                navArgument("storeId") { type = NavType.StringType },
                navArgument("storeName") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val storeId = backStackEntry.arguments?.getString("storeId") ?: return@composable
            val storeName = backStackEntry.arguments?.getString("storeName")
                ?.let { java.net.URLDecoder.decode(it, "UTF-8") } ?: ""
            val whosWorkingViewModel: WhosWorkingViewModel =
                viewModel(factory = WhosWorkingViewModelFactory(app.staffRepository, storeId))
            WhosWorkingScreen(
                viewModel = whosWorkingViewModel,
                storeName = storeName,
                onPicked = { activeStaff ->
                    staffSessionViewModel.signIn(activeStaff)
                    navController.navigate(Routes.storeDashboard(storeId, storeName)) {
                        popUpTo(Routes.WHOS_WORKING) { inclusive = true }
                    }
                }
            )
        }
        composable(
            Routes.STORE_DASHBOARD,
            arguments = listOf(
                navArgument("storeId") { type = NavType.StringType },
                navArgument("storeName") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val storeId = backStackEntry.arguments?.getString("storeId") ?: return@composable
            val storeName = backStackEntry.arguments?.getString("storeName")
                ?.let { java.net.URLDecoder.decode(it, "UTF-8") } ?: ""
            val dashboardSaleViewModel: SaleViewModel = viewModel(
                factory = SaleViewModelFactory(
                    app.saleRepository,
                    app.inventoryRepository,
                    app.clientRepository,
                    app.storeRepository,
                    storeId
                )
            )
            val activeStaff = staffSessionViewModel.active ?: StaffSessionViewModel.owner()
            LaunchedEffect(storeId) { storeViewModel.loadStore(storeId) }
            StoreDashboardScreen(
                storeName = storeName,
                store = storeViewModel.currentStore,
                activeStaffName = activeStaff.fullName,
                activeRole = activeStaff.role,
                authViewModel = authViewModel,
                saleViewModel = dashboardSaleViewModel,
                onLoggedOut = {
                    staffSessionViewModel.clear()
                    navController.navigate(Routes.LOGIN) {
                        popUpTo(0)
                    }
                },
                onSwitchUser = {
                    staffSessionViewModel.clear()
                    navController.navigate(Routes.whosWorking(storeId, storeName)) {
                        popUpTo(Routes.STORE_DASHBOARD) { inclusive = true }
                    }
                },
                onManageCategories = { navController.navigate(Routes.categories(storeId, storeName)) },
                onManageProducts = { navController.navigate(Routes.products(storeId, storeName)) },
                onManageClients = { navController.navigate(Routes.clients(storeId)) },
                onManageStaff = { navController.navigate(Routes.staff(storeId, storeName)) },
                onMakeSale = { navController.navigate(Routes.makeSale(storeId, storeName)) },
                onViewReceipts = { navController.navigate(Routes.sales(storeId, storeName)) },
                onOpenSettings = { navController.navigate(Routes.settings(storeId)) },
                onOpenFiscalDetails = { navController.navigate(Routes.storeFiscalDetails(storeId)) }
            )
        }
        composable(
            Routes.CATEGORIES,
            arguments = listOf(
                navArgument("storeId") { type = NavType.StringType },
                navArgument("storeName") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val storeId = backStackEntry.arguments?.getString("storeId") ?: return@composable
            val storeName = backStackEntry.arguments?.getString("storeName")
                ?.let { java.net.URLDecoder.decode(it, "UTF-8") } ?: ""
            val inventoryViewModel: InventoryViewModel =
                viewModel(factory = InventoryViewModelFactory(app.inventoryRepository, app.storeRepository, storeId))
            CategoriesScreen(
                viewModel = inventoryViewModel,
                storeName = storeName,
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            Routes.PRODUCTS,
            arguments = listOf(
                navArgument("storeId") { type = NavType.StringType },
                navArgument("storeName") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val storeId = backStackEntry.arguments?.getString("storeId") ?: return@composable
            val storeName = backStackEntry.arguments?.getString("storeName")
                ?.let { java.net.URLDecoder.decode(it, "UTF-8") } ?: ""
            val inventoryViewModel: InventoryViewModel =
                viewModel(factory = InventoryViewModelFactory(app.inventoryRepository, app.storeRepository, storeId))
            ProductsScreen(
                viewModel = inventoryViewModel,
                storeName = storeName,
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            Routes.CLIENTS,
            arguments = listOf(navArgument("storeId") { type = NavType.StringType })
        ) { backStackEntry ->
            val storeId = backStackEntry.arguments?.getString("storeId") ?: return@composable
            val clientViewModel: ClientViewModel =
                viewModel(factory = ClientViewModelFactory(app.clientRepository, storeId))
            ClientsScreen(
                viewModel = clientViewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            Routes.STAFF,
            arguments = listOf(
                navArgument("storeId") { type = NavType.StringType },
                navArgument("storeName") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val storeId = backStackEntry.arguments?.getString("storeId") ?: return@composable
            val storeName = backStackEntry.arguments?.getString("storeName")
                ?.let { java.net.URLDecoder.decode(it, "UTF-8") } ?: ""
            val staffViewModel: StaffViewModel =
                viewModel(factory = StaffViewModelFactory(app.staffRepository, storeId))
            StaffScreen(
                viewModel = staffViewModel,
                storeName = storeName,
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            Routes.MAKE_SALE,
            arguments = listOf(
                navArgument("storeId") { type = NavType.StringType },
                navArgument("storeName") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val storeId = backStackEntry.arguments?.getString("storeId") ?: return@composable
            val storeName = backStackEntry.arguments?.getString("storeName")
                ?.let { java.net.URLDecoder.decode(it, "UTF-8") } ?: ""
            val saleViewModel: SaleViewModel = viewModel(
                factory = SaleViewModelFactory(
                    app.saleRepository,
                    app.inventoryRepository,
                    app.clientRepository,
                    app.storeRepository,
                    storeId
                )
            )
            MakeSaleScreen(
                viewModel = saleViewModel,
                printerViewModel = printerViewModel,
                storeName = storeName,
                onBack = { navController.popBackStack() },
                onDone = { navController.popBackStack() },
                onNeedPrinterSetup = { navController.navigate(Routes.PRINTER_MANAGEMENT) }
            )
        }
        composable(
            Routes.SALES,
            arguments = listOf(
                navArgument("storeId") { type = NavType.StringType },
                navArgument("storeName") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val storeId = backStackEntry.arguments?.getString("storeId") ?: return@composable
            val storeName = backStackEntry.arguments?.getString("storeName")
                ?.let { java.net.URLDecoder.decode(it, "UTF-8") } ?: ""
            val saleViewModel: SaleViewModel = viewModel(
                factory = SaleViewModelFactory(
                    app.saleRepository,
                    app.inventoryRepository,
                    app.clientRepository,
                    app.storeRepository,
                    storeId
                )
            )
            SalesScreen(
                viewModel = saleViewModel,
                printerViewModel = printerViewModel,
                storeName = storeName,
                onBack = { navController.popBackStack() },
                onNeedPrinterSetup = { navController.navigate(Routes.PRINTER_MANAGEMENT) }
            )
        }
        composable(
            Routes.SETTINGS,
            arguments = listOf(navArgument("storeId") { type = NavType.StringType })
        ) { backStackEntry ->
            val storeId = backStackEntry.arguments?.getString("storeId") ?: return@composable
            LaunchedEffect(storeId) { storeViewModel.loadStore(storeId) }
            SettingsScreen(
                savedPrinter = printerViewModel.uiState.savedPrinter,
                store = storeViewModel.currentStore,
                onBack = { navController.popBackStack() },
                onOpenPrinterManagement = { navController.navigate(Routes.PRINTER_MANAGEMENT) },
                onOpenFiscalDetails = { navController.navigate(Routes.storeFiscalDetails(storeId)) }
            )
        }
        composable(Routes.PRINTER_MANAGEMENT) {
            PrinterManagementScreen(
                viewModel = printerViewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            Routes.STORE_FISCAL_DETAILS,
            arguments = listOf(navArgument("storeId") { type = NavType.StringType })
        ) { backStackEntry ->
            val storeId = backStackEntry.arguments?.getString("storeId") ?: return@composable
            StoreFiscalDetailsScreen(
                viewModel = storeViewModel,
                storeId = storeId,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
