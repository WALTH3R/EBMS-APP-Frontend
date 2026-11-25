package edu.final_year.webmmobile

import android.app.Application
import edu.final_year.webmmobile.data.local.PrinterPreferences
import edu.final_year.webmmobile.data.local.StaffPinStore
import edu.final_year.webmmobile.data.local.TokenStore
import edu.final_year.webmmobile.data.printer.BluetoothPrinterManager
import edu.final_year.webmmobile.data.remote.ApiService
import edu.final_year.webmmobile.data.remote.NetworkModule
import edu.final_year.webmmobile.data.repository.AuditLogRepository
import edu.final_year.webmmobile.data.repository.AuthRepository
import edu.final_year.webmmobile.data.repository.ClientRepository
import edu.final_year.webmmobile.data.repository.InventoryRepository
import edu.final_year.webmmobile.data.repository.ProFormaRepository
import edu.final_year.webmmobile.data.repository.PurchaseRepository
import edu.final_year.webmmobile.data.repository.SaleRepository
import edu.final_year.webmmobile.data.repository.StaffRepository
import edu.final_year.webmmobile.data.repository.StockMovementRepository
import edu.final_year.webmmobile.data.repository.StoreRepository
import edu.final_year.webmmobile.data.repository.SupplierRepository

/**
 * Simple hand-rolled DI container: one instance of each dependency, shared
 * app-wide. Fine at this scale; reach for Hilt if this grows much further.
 */
class WebmApplication : Application() {

    lateinit var tokenStore: TokenStore
        private set
    lateinit var apiService: ApiService
        private set
    lateinit var authRepository: AuthRepository
        private set
    lateinit var storeRepository: StoreRepository
        private set
    lateinit var inventoryRepository: InventoryRepository
        private set
    lateinit var clientRepository: ClientRepository
        private set
    lateinit var staffRepository: StaffRepository
        private set
    lateinit var saleRepository: SaleRepository
        private set
    lateinit var proFormaRepository: ProFormaRepository
        private set
    lateinit var stockMovementRepository: StockMovementRepository
        private set
    lateinit var supplierRepository: SupplierRepository
        private set
    lateinit var purchaseRepository: PurchaseRepository
        private set
    lateinit var auditLogRepository: AuditLogRepository
        private set
    lateinit var bluetoothPrinterManager: BluetoothPrinterManager
        private set
    lateinit var printerPreferences: PrinterPreferences
        private set
    lateinit var staffPinStore: StaffPinStore
        private set

    override fun onCreate() {
        super.onCreate()
        tokenStore = TokenStore(this)
        staffPinStore = StaffPinStore(this)
        apiService = NetworkModule.createApiService(tokenStore)
        authRepository = AuthRepository(apiService, tokenStore)
        storeRepository = StoreRepository(apiService)
        inventoryRepository = InventoryRepository(apiService)
        clientRepository = ClientRepository(apiService)
        staffRepository = StaffRepository(apiService, staffPinStore)
        saleRepository = SaleRepository(apiService)
        proFormaRepository = ProFormaRepository(apiService)
        stockMovementRepository = StockMovementRepository(apiService)
        supplierRepository = SupplierRepository(apiService)
        purchaseRepository = PurchaseRepository(apiService)
        auditLogRepository = AuditLogRepository(apiService)
        bluetoothPrinterManager = BluetoothPrinterManager(this)
        printerPreferences = PrinterPreferences(this)
    }
}
