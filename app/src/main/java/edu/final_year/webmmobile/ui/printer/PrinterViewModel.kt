package edu.final_year.webmmobile.ui.printer

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import edu.final_year.webmmobile.data.local.PrinterPreferences
import edu.final_year.webmmobile.data.printer.BluetoothPrinterManager
import edu.final_year.webmmobile.data.printer.PrintJobState
import edu.final_year.webmmobile.data.printer.PrinterConnectionType
import edu.final_year.webmmobile.data.printer.PrinterDevice
import edu.final_year.webmmobile.data.printer.EscPosReceiptRenderer
import edu.final_year.webmmobile.data.remote.dto.ProFormaResponse
import edu.final_year.webmmobile.data.remote.dto.SaleResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PrinterUiState(
    val connectionType: PrinterConnectionType = PrinterConnectionType.BLUETOOTH,
    val bluetoothSupported: Boolean = true,
    val bluetoothEnabled: Boolean = true,
    val permissionsGranted: Boolean = false,
    val pairedDevices: List<PrinterDevice> = emptyList(),
    val discoveredDevices: List<PrinterDevice> = emptyList(),
    val isScanning: Boolean = false,
    val savedPrinter: PrinterDevice? = null
)

class PrinterViewModel(
    private val bluetoothManager: BluetoothPrinterManager,
    private val preferences: PrinterPreferences
) : ViewModel() {

    var uiState by mutableStateOf(PrinterUiState())
        private set

    var printState by mutableStateOf<PrintJobState>(PrintJobState.Idle)
        private set

    private var stopDiscovery: (() -> Unit)? = null

    init {
        uiState = uiState.copy(
            bluetoothSupported = bluetoothManager.isSupported(),
            bluetoothEnabled = bluetoothManager.isEnabled(),
            permissionsGranted = bluetoothManager.hasPermissions()
        )
        viewModelScope.launch {
            preferences.savedPrinter.collect { saved ->
                uiState = uiState.copy(savedPrinter = saved)
            }
        }
    }

    fun requiredPermissions(): Array<String> = bluetoothManager.requiredPermissions()

    fun onPermissionsResult(granted: Boolean) {
        uiState = uiState.copy(permissionsGranted = granted || bluetoothManager.hasPermissions())
        if (uiState.permissionsGranted) refreshPairedDevices()
    }

    fun selectConnectionType(type: PrinterConnectionType) {
        uiState = uiState.copy(connectionType = type)
    }

    fun refreshPairedDevices() {
        uiState = uiState.copy(
            bluetoothEnabled = bluetoothManager.isEnabled(),
            pairedDevices = bluetoothManager.pairedDevices()
        )
    }

    fun startScan() {
        if (!bluetoothManager.hasPermissions() || !bluetoothManager.isEnabled()) {
            refreshPairedDevices()
            return
        }
        stopDiscovery?.invoke()
        uiState = uiState.copy(isScanning = true, discoveredDevices = emptyList())
        stopDiscovery = bluetoothManager.discover(
            onDeviceFound = { device ->
                if (uiState.discoveredDevices.none { it.address == device.address } &&
                    uiState.pairedDevices.none { it.address == device.address }
                ) {
                    uiState = uiState.copy(discoveredDevices = uiState.discoveredDevices + device)
                }
            },
            onFinished = { uiState = uiState.copy(isScanning = false) }
        )
    }

    fun stopScan() {
        stopDiscovery?.invoke()
        stopDiscovery = null
        uiState = uiState.copy(isScanning = false)
    }

    fun selectPrinter(device: PrinterDevice) {
        viewModelScope.launch { preferences.save(device) }
    }

    fun forgetPrinter() {
        viewModelScope.launch { preferences.clear() }
    }

    fun resetPrintState() {
        printState = PrintJobState.Idle
    }

    fun printTestPage() {
        val printer = uiState.savedPrinter ?: return
        printState = PrintJobState.Connecting
        viewModelScope.launch {
            val bytes = withContext(Dispatchers.Default) { EscPosReceiptRenderer.renderTestPage() }
            printState = PrintJobState.Printing
            val result = bluetoothManager.print(printer.address, bytes)
            printState = result.fold(
                onSuccess = { PrintJobState.Success },
                onFailure = { PrintJobState.Error(it.message ?: "Could not print. Is the printer on and in range?") }
            )
        }
    }

    fun printReceipt(sale: SaleResponse, storeName: String, storeNif: String, currency: String) {
        val printer = uiState.savedPrinter
        if (printer == null) {
            printState = PrintJobState.Error("No printer set up yet. Add one in Settings → Printer Management.")
            return
        }
        printState = PrintJobState.Connecting
        viewModelScope.launch {
            val bytes = withContext(Dispatchers.Default) {
                EscPosReceiptRenderer.renderSaleReceipt(sale, storeName, storeNif, currency)
            }
            printState = PrintJobState.Printing
            val result = bluetoothManager.print(printer.address, bytes)
            printState = result.fold(
                onSuccess = { PrintJobState.Success },
                onFailure = { PrintJobState.Error(it.message ?: "Could not print. Is the printer on and in range?") }
            )
        }
    }

    fun printCreditNoteReceipt(sale: SaleResponse, storeName: String, storeNif: String, currency: String) {
        val printer = uiState.savedPrinter
        if (printer == null) {
            printState = PrintJobState.Error("No printer set up yet. Add one in Settings → Printer Management.")
            return
        }
        printState = PrintJobState.Connecting
        viewModelScope.launch {
            val bytes = withContext(Dispatchers.Default) {
                EscPosReceiptRenderer.renderCreditNoteReceipt(sale, storeName, storeNif, currency)
            }
            printState = PrintJobState.Printing
            val result = bluetoothManager.print(printer.address, bytes)
            printState = result.fold(
                onSuccess = { PrintJobState.Success },
                onFailure = { PrintJobState.Error(it.message ?: "Could not print. Is the printer on and in range?") }
            )
        }
    }

    fun printProFormaReceipt(proForma: ProFormaResponse, storeName: String, storeNif: String, currency: String) {
        val printer = uiState.savedPrinter
        if (printer == null) {
            printState = PrintJobState.Error("No printer set up yet. Add one in Settings → Printer Management.")
            return
        }
        printState = PrintJobState.Connecting
        viewModelScope.launch {
            val bytes = withContext(Dispatchers.Default) {
                EscPosReceiptRenderer.renderProFormaReceipt(proForma, storeName, storeNif, currency)
            }
            printState = PrintJobState.Printing
            val result = bluetoothManager.print(printer.address, bytes)
            printState = result.fold(
                onSuccess = { PrintJobState.Success },
                onFailure = { PrintJobState.Error(it.message ?: "Could not print. Is the printer on and in range?") }
            )
        }
    }

    override fun onCleared() {
        stopDiscovery?.invoke()
    }
}

class PrinterViewModelFactory(
    private val bluetoothManager: BluetoothPrinterManager,
    private val preferences: PrinterPreferences
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        @Suppress("UNCHECKED_CAST")
        return PrinterViewModel(bluetoothManager, preferences) as T
    }
}
