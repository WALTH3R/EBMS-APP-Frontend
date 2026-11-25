package edu.final_year.webmmobile.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import edu.final_year.webmmobile.data.printer.PrintJobState
import edu.final_year.webmmobile.data.remote.dto.SaleResponse
import edu.final_year.webmmobile.data.remote.dto.clientDisplayName
import edu.final_year.webmmobile.data.remote.dto.matchesSearch
import edu.final_year.webmmobile.ui.components.EntityListHeader
import edu.final_year.webmmobile.ui.components.ErrorBanner
import edu.final_year.webmmobile.ui.components.RoleBadge
import edu.final_year.webmmobile.ui.components.SearchField
import edu.final_year.webmmobile.ui.components.entityEmptyState
import edu.final_year.webmmobile.ui.inventory.FormState
import edu.final_year.webmmobile.ui.printer.PrinterViewModel
import edu.final_year.webmmobile.ui.sale.SaleViewModel
import edu.final_year.webmmobile.ui.util.formatMoney
import edu.final_year.webmmobile.ui.theme.BrandGreenDark
import edu.final_year.webmmobile.ui.theme.ErrorBg
import edu.final_year.webmmobile.ui.theme.ErrorRedDark
import edu.final_year.webmmobile.ui.theme.MintIconBg
import edu.final_year.webmmobile.ui.theme.MintSurface
import edu.final_year.webmmobile.ui.theme.MutedInk

@Composable
fun SalesScreen(
    viewModel: SaleViewModel,
    printerViewModel: PrinterViewModel,
    storeName: String,
    onBack: () -> Unit,
    onNeedPrinterSetup: () -> Unit
) {
    val state = viewModel.uiState
    var query by remember { mutableStateOf("") }

    LaunchedEffect(Unit) { viewModel.loadSales() }

    if (state.viewingSale != null) {
        ReceiptViewerScreen(
            viewModel = viewModel,
            printerViewModel = printerViewModel,
            storeName = storeName,
            onNeedPrinterSetup = onNeedPrinterSetup,
            onClose = viewModel::closeReceiptViewer
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MintSurface)
    ) {
        EntityListHeader(
            title = "Receipts",
            subtitle = "${state.sales.size} sales",
            onBack = onBack
        ) {
            SearchField(
                value = query,
                onValueChange = { query = it },
                placeholder = "Client, NIF, invoice #, item or reference"
            )
        }

        if (viewModel.retryState is FormState.Error) {
            ErrorBanner(
                title = "Couldn't submit to OBR",
                message = (viewModel.retryState as FormState.Error).message,
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .clickable(onClick = viewModel::resetRetryState)
            )
        }

        when {
            state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            state.errorMessage != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(state.errorMessage, color = MaterialTheme.colorScheme.error)
            }
            else -> {
                val filtered = remember(state.sales, query) { state.sales.filter { it.matchesSearch(query) } }
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (filtered.isEmpty()) {
                        entityEmptyState(if (state.sales.isEmpty()) "No sales yet." else "No sales match your search.")
                    }
                    items(filtered, key = { it.id }) { sale ->
                        SaleCard(
                            sale = sale,
                            currency = state.storeCurrency,
                            onViewReceipt = { viewModel.viewReceipt(sale) },
                            onRetrySubmission = { viewModel.retrySubmission(sale.id) },
                            isRetrying = viewModel.retryingSaleId == sale.id && viewModel.retryState is FormState.Loading
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun PrintStatusBanner(printState: PrintJobState, onDismiss: () -> Unit) {
    when (printState) {
        is PrintJobState.Connecting, is PrintJobState.Printing -> Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircularProgressIndicator(modifier = Modifier.padding(2.dp))
            Text("Sending to printer…", style = MaterialTheme.typography.bodySmall, color = MutedInk)
        }
        is PrintJobState.Success -> Text(
            "Printed.",
            color = BrandGreenDark,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
        is PrintJobState.Error -> ErrorBanner(
            title = "Couldn't print",
            message = printState.message,
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .clickable(onClick = onDismiss)
        )
        is PrintJobState.Idle -> Unit
    }
}

@Composable
private fun SaleCard(
    sale: SaleResponse,
    currency: String,
    onViewReceipt: () -> Unit,
    onRetrySubmission: () -> Unit,
    isRetrying: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Column {
                Text(sale.createdAt, style = MaterialTheme.typography.bodySmall, color = MutedInk)
                Text(sale.clientDisplayName(), style = MaterialTheme.typography.titleMedium)
            }
            Text(formatMoney(sale.totalAmount, currency), style = MaterialTheme.typography.titleLarge, color = BrandGreenDark)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RoleBadge(
                text = when {
                    sale.obrCancelled -> "Cancelled"
                    sale.obrSubmitted -> "Submitted to OBR"
                    else -> "Not submitted to OBR"
                },
                background = if (sale.obrSubmitted && !sale.obrCancelled) MintIconBg else ErrorBg,
                contentColor = if (sale.obrSubmitted && !sale.obrCancelled) BrandGreenDark else ErrorRedDark
            )
            if (sale.obrCreditNoteIssued) {
                RoleBadge(text = "Credit note issued", background = MintIconBg, contentColor = BrandGreenDark)
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onViewReceipt) { Text("View receipt") }
            if (!sale.obrSubmitted) {
                TextButton(onClick = onRetrySubmission, enabled = !isRetrying) {
                    Text(if (isRetrying) "Submitting…" else "Retry submission")
                }
            }
        }
    }
}
