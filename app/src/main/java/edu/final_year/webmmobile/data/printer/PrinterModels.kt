package edu.final_year.webmmobile.data.printer

enum class PrinterConnectionType {
    BLUETOOTH, WIFI_DIRECT
}

data class PrinterDevice(
    val name: String,
    val address: String,
    val bonded: Boolean
)

sealed class PrintJobState {
    data object Idle : PrintJobState()
    data object Connecting : PrintJobState()
    data object Printing : PrintJobState()
    data object Success : PrintJobState()
    data class Error(val message: String) : PrintJobState()
}
