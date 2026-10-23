package edu.final_year.webmmobile.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import edu.final_year.webmmobile.data.printer.PrinterDevice
import edu.final_year.webmmobile.data.remote.dto.StoreResponse
import edu.final_year.webmmobile.data.remote.dto.hasFiscalDetails
import edu.final_year.webmmobile.ui.components.EntityListHeader
import edu.final_year.webmmobile.ui.components.EntityRow
import edu.final_year.webmmobile.ui.theme.MintSurface

private data class SettingRow(val title: String, val subtitle: String, val onClick: () -> Unit)

@Composable
fun SettingsScreen(
    savedPrinter: PrinterDevice?,
    store: StoreResponse?,
    onBack: () -> Unit,
    onOpenPrinterManagement: () -> Unit,
    onOpenFiscalDetails: () -> Unit
) {
    val rows = listOf(
        SettingRow(
            title = "Printer Management",
            subtitle = savedPrinter?.let { "Connected: ${it.name}" } ?: "No printer set up",
            onClick = onOpenPrinterManagement
        ),
        SettingRow(
            title = "Taxpayer Info",
            subtitle = when {
                store == null -> "Required before receipts can be submitted to OBR"
                store.hasFiscalDetails() -> "Complete ✓"
                else -> "Setup needed — receipts aren't being submitted to OBR"
            },
            onClick = onOpenFiscalDetails
        )
    )

    Column(modifier = Modifier.fillMaxSize().background(MintSurface)) {
        EntityListHeader(title = "Settings", subtitle = "App preferences", onBack = onBack)

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(rows) { row ->
                EntityRow(
                    leadingLabel = row.title.first().uppercase(),
                    title = row.title,
                    subtitle = row.subtitle,
                    onClick = row.onClick
                )
            }
        }
    }
}
