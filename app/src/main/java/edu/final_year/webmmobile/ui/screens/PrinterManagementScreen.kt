package edu.final_year.webmmobile.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import edu.final_year.webmmobile.data.printer.PrintJobState
import edu.final_year.webmmobile.data.printer.PrinterConnectionType
import edu.final_year.webmmobile.data.printer.PrinterDevice
import edu.final_year.webmmobile.ui.components.EntityListHeader
import edu.final_year.webmmobile.ui.components.EntityRow
import edu.final_year.webmmobile.ui.components.ErrorBanner
import edu.final_year.webmmobile.ui.components.PosPrimaryButton
import edu.final_year.webmmobile.ui.printer.PrinterViewModel
import edu.final_year.webmmobile.ui.theme.BrandGreen
import edu.final_year.webmmobile.ui.theme.BrandGreenDark
import edu.final_year.webmmobile.ui.theme.MintChip
import edu.final_year.webmmobile.ui.theme.MintIconBg
import edu.final_year.webmmobile.ui.theme.MintSelectedBg
import edu.final_year.webmmobile.ui.theme.MintSurface
import edu.final_year.webmmobile.ui.theme.MutedInk

@Composable
fun PrinterManagementScreen(
    viewModel: PrinterViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val state = viewModel.uiState
    val printState = viewModel.printState

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        viewModel.onPermissionsResult(results.values.all { it })
    }

    LaunchedEffect(Unit) {
        if (state.permissionsGranted) viewModel.refreshPairedDevices()
    }
    DisposableEffect(Unit) {
        onDispose { viewModel.stopScan() }
    }

    Column(modifier = Modifier.fillMaxSize().background(MintSurface)) {
        EntityListHeader(
            title = "Printer Management",
            subtitle = "Connect a receipt printer",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ConnectionTypeSelector(
                selected = state.connectionType,
                onSelect = viewModel::selectConnectionType
            )

            if (state.connectionType == PrinterConnectionType.WIFI_DIRECT) {
                ComingSoonCard()
            } else {
                when {
                    !state.bluetoothSupported -> ErrorBanner(
                        title = "No Bluetooth on this device",
                        message = "This device doesn't support Bluetooth, so it can't connect to a thermal printer."
                    )
                    !state.permissionsGranted -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ErrorBanner(
                            title = "Bluetooth permission needed",
                            message = "To find and connect to your printer, allow Bluetooth access."
                        )
                        PosPrimaryButton(
                            text = "Allow Bluetooth access",
                            onClick = { permissionLauncher.launch(viewModel.requiredPermissions()) },
                            showArrow = false
                        )
                    }
                    !state.bluetoothEnabled -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ErrorBanner(
                            title = "Bluetooth is off",
                            message = "Turn on Bluetooth to scan for your printer."
                        )
                        PosPrimaryButton(
                            text = "Open Bluetooth settings",
                            onClick = { context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) },
                            showArrow = false
                        )
                    }
                    else -> BluetoothPrinterPicker(
                        savedPrinter = state.savedPrinter,
                        pairedDevices = state.pairedDevices,
                        discoveredDevices = state.discoveredDevices.filter { d -> state.pairedDevices.none { it.address == d.address } },
                        isScanning = state.isScanning,
                        onScan = viewModel::startScan,
                        onSelect = viewModel::selectPrinter,
                        onForget = viewModel::forgetPrinter
                    )
                }

                if (state.bluetoothSupported && state.permissionsGranted && state.bluetoothEnabled) {
                    PrintTestSection(
                        enabled = state.savedPrinter != null,
                        printState = printState,
                        onPrintTest = viewModel::printTestPage
                    )
                }
            }
        }
    }
}

@Composable
private fun ConnectionTypeSelector(selected: PrinterConnectionType, onSelect: (PrinterConnectionType) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MintChip, RoundedCornerShape(14.dp))
            .padding(4.dp)
    ) {
        ConnectionTypeTab(
            label = "Bluetooth",
            icon = Icons.Filled.Bluetooth,
            selected = selected == PrinterConnectionType.BLUETOOTH,
            onClick = { onSelect(PrinterConnectionType.BLUETOOTH) },
            modifier = Modifier.weight(1f)
        )
        ConnectionTypeTab(
            label = "Wi-Fi Direct",
            icon = Icons.Filled.Wifi,
            selected = selected == PrinterConnectionType.WIFI_DIRECT,
            onClick = { onSelect(PrinterConnectionType.WIFI_DIRECT) },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ConnectionTypeTab(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .background(if (selected) Color.White else Color.Transparent, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (selected) BrandGreen else MutedInk,
            modifier = Modifier.padding(end = 6.dp)
        )
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) MaterialTheme.colorScheme.onSurface else MutedInk
        )
    }
}

@Composable
private fun ComingSoonCard() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White, RoundedCornerShape(16.dp))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text("Wi-Fi Direct — coming soon", style = MaterialTheme.typography.titleMedium)
        Text(
            "Bluetooth is fully supported today. Wi-Fi Direct printing is on the way.",
            style = MaterialTheme.typography.bodySmall,
            color = MutedInk
        )
    }
}

@Composable
private fun BluetoothPrinterPicker(
    savedPrinter: PrinterDevice?,
    pairedDevices: List<PrinterDevice>,
    discoveredDevices: List<PrinterDevice>,
    isScanning: Boolean,
    onScan: () -> Unit,
    onSelect: (PrinterDevice) -> Unit,
    onForget: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (savedPrinter != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MintSelectedBg, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Print, contentDescription = null, tint = BrandGreenDark)
                        Text(savedPrinter.name, style = MaterialTheme.typography.titleMedium)
                    }
                    TextButton(onClick = onForget) { Text("Forget") }
                }
                Text(savedPrinter.address, style = MaterialTheme.typography.bodySmall, color = MutedInk)
            }
        }

        PosPrimaryButton(
            text = if (isScanning) "Scanning…" else "Scan for printers",
            onClick = onScan,
            loading = isScanning,
            showArrow = false,
            containerColor = BrandGreen
        )

        if (pairedDevices.isNotEmpty()) {
            DeviceSection(
                title = "Saved devices",
                devices = pairedDevices,
                selectedAddress = savedPrinter?.address,
                onSelect = onSelect
            )
        }

        if (discoveredDevices.isNotEmpty()) {
            DeviceSection(
                title = "Nearby devices",
                devices = discoveredDevices,
                selectedAddress = savedPrinter?.address,
                onSelect = onSelect
            )
        }

        if (pairedDevices.isEmpty() && discoveredDevices.isEmpty() && !isScanning) {
            Text(
                "No devices found yet. Make sure your printer is on, then tap Scan.",
                style = MaterialTheme.typography.bodySmall,
                color = MutedInk
            )
        }
    }
}

@Composable
private fun DeviceSection(
    title: String,
    devices: List<PrinterDevice>,
    selectedAddress: String?,
    onSelect: (PrinterDevice) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.labelMedium, color = MutedInk)
        devices.forEach { device ->
            EntityRow(
                leadingLabel = device.name.firstOrNull()?.uppercase() ?: "?",
                title = device.name,
                subtitle = device.address,
                leadingBg = MintIconBg,
                onClick = { onSelect(device) },
                trailing = {
                    if (device.address == selectedAddress) {
                        Icon(Icons.Filled.Check, contentDescription = "Selected", tint = BrandGreen)
                    }
                }
            )
        }
    }
}

@Composable
private fun PrintTestSection(enabled: Boolean, printState: PrintJobState, onPrintTest: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PosPrimaryButton(
            text = "Print test page",
            onClick = onPrintTest,
            enabled = enabled && printState !is PrintJobState.Connecting && printState !is PrintJobState.Printing,
            loading = printState is PrintJobState.Connecting || printState is PrintJobState.Printing,
            showArrow = false
        )
        when (printState) {
            is PrintJobState.Success -> Text(
                "Sent to the printer.",
                style = MaterialTheme.typography.bodySmall,
                color = BrandGreenDark
            )
            is PrintJobState.Error -> ErrorBanner(title = "Couldn't print", message = printState.message)
            else -> Unit
        }
    }
}
