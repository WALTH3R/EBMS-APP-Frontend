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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import edu.final_year.webmmobile.data.printer.PrintJobState
import edu.final_year.webmmobile.data.remote.dto.SaleResponse
import edu.final_year.webmmobile.data.remote.dto.clientDisplayName
import edu.final_year.webmmobile.ui.components.ConfirmDeleteDialog
import edu.final_year.webmmobile.ui.components.EntityListHeader
import edu.final_year.webmmobile.ui.components.ErrorBanner
import edu.final_year.webmmobile.ui.components.PosTextField
import edu.final_year.webmmobile.ui.components.RoleBadge
import edu.final_year.webmmobile.ui.components.entityEmptyState
import edu.final_year.webmmobile.ui.inventory.FormState
import edu.final_year.webmmobile.ui.printer.PrinterViewModel
import edu.final_year.webmmobile.ui.sale.ReceiptViewerState
import edu.final_year.webmmobile.ui.sale.SaleViewModel
import edu.final_year.webmmobile.ui.util.formatMoney
import edu.final_year.webmmobile.ui.theme.BrandGreenDark
import edu.final_year.webmmobile.ui.theme.ErrorBg
import edu.final_year.webmmobile.ui.theme.ErrorRed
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
    val context = LocalContext.current
    val state = viewModel.uiState
    val printState = printerViewModel.printState
    val cancelState = viewModel.cancelState
    val creditNoteState = viewModel.creditNoteState

    var cancelTarget by remember { mutableStateOf<SaleResponse?>(null) }
    var cancelMotif by remember { mutableStateOf("") }
    var creditNoteTarget by remember { mutableStateOf<SaleResponse?>(null) }
    var creditNoteMotif by remember { mutableStateOf("") }

    LaunchedEffect(Unit) { viewModel.loadSales() }

    LaunchedEffect(cancelState) {
        if (cancelState is FormState.Idle && cancelTarget != null) {
            cancelTarget = null
            cancelMotif = ""
        }
    }

    LaunchedEffect(creditNoteState) {
        if (creditNoteState is FormState.Idle && creditNoteTarget != null) {
            creditNoteTarget = null
            creditNoteMotif = ""
        }
    }

    if (state.receiptViewer !is ReceiptViewerState.Idle) {
        ReceiptViewerScreen(state = state.receiptViewer, onClose = viewModel::closeReceiptViewer)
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
        )

        PrintStatusBanner(printState, onDismiss = printerViewModel::resetPrintState)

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
            else -> LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (state.sales.isEmpty()) {
                    entityEmptyState("No sales yet.")
                }
                items(state.sales, key = { it.id }) { sale ->
                    SaleCard(
                        sale = sale,
                        currency = state.storeCurrency,
                        onViewReceipt = { viewModel.viewReceipt(sale.id, context.cacheDir) },
                        onPrint = {
                            if (printerViewModel.uiState.savedPrinter == null) {
                                onNeedPrinterSetup()
                            } else {
                                printerViewModel.printReceipt(sale, storeName, state.storeNif, state.storeCurrency)
                            }
                        },
                        onCancelInvoice = { cancelTarget = sale },
                        onRetrySubmission = { viewModel.retrySubmission(sale.id) },
                        isRetrying = viewModel.retryingSaleId == sale.id && viewModel.retryState is FormState.Loading,
                        onIssueCreditNote = { creditNoteTarget = sale }
                    )
                }
            }
        }
    }

    val toCancel = cancelTarget
    if (toCancel != null) {
        ConfirmDeleteDialog(
            title = "Cancel this invoice?",
            message = "This voids invoice ${toCancel.obrInvoiceRegisteredNumber ?: ""} with OBR. The sale stays on record, but it's no longer a valid fiscal invoice.",
            onDismiss = { if (cancelState !is FormState.Loading) cancelTarget = null },
            onConfirm = { viewModel.cancelObrSubmission(toCancel.id, cancelMotif.trim()) },
            confirmText = if (cancelState is FormState.Loading) "Cancelling…" else "Cancel invoice",
            confirmEnabled = cancelState !is FormState.Loading && cancelMotif.isNotBlank()
        ) {
            PosTextField(
                value = cancelMotif,
                onValueChange = { cancelMotif = it },
                label = "Reason",
                supportingText = "OBR requires a reason to cancel an invoice.",
                modifier = Modifier.fillMaxWidth()
            )
            if (cancelState is FormState.Error) {
                Text(cancelState.message, color = ErrorRed, style = MaterialTheme.typography.bodySmall)
            }
        }
    }

    val toCredit = creditNoteTarget
    if (toCredit != null) {
        ConfirmDeleteDialog(
            title = "Issue a credit note?",
            message = "This creates a facture d'avoir crediting invoice ${toCredit.obrInvoiceRegisteredNumber ?: ""} in full, as a separate fiscal document submitted to OBR.",
            onDismiss = { if (creditNoteState !is FormState.Loading) creditNoteTarget = null },
            onConfirm = { viewModel.issueCreditNote(toCredit.id, creditNoteMotif.trim().takeIf { it.isNotBlank() }) },
            confirmText = if (creditNoteState is FormState.Loading) "Issuing…" else "Issue credit note",
            confirmEnabled = creditNoteState !is FormState.Loading
        ) {
            PosTextField(
                value = creditNoteMotif,
                onValueChange = { creditNoteMotif = it },
                label = "Reason (optional)",
                modifier = Modifier.fillMaxWidth()
            )
            if (creditNoteState is FormState.Error) {
                Text(creditNoteState.message, color = ErrorRed, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun PrintStatusBanner(printState: PrintJobState, onDismiss: () -> Unit) {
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
    onPrint: () -> Unit,
    onCancelInvoice: () -> Unit,
    onRetrySubmission: () -> Unit,
    isRetrying: Boolean,
    onIssueCreditNote: () -> Unit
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
            TextButton(onClick = onPrint) { Text("Print") }
            if (!sale.obrSubmitted) {
                TextButton(onClick = onRetrySubmission, enabled = !isRetrying) {
                    Text(if (isRetrying) "Submitting…" else "Retry submission")
                }
            }
            if (sale.obrSubmitted && !sale.obrCancelled) {
                TextButton(onClick = onCancelInvoice) { Text("Cancel invoice", color = ErrorRed) }
                if (!sale.obrCreditNoteIssued) {
                    TextButton(onClick = onIssueCreditNote) { Text("Issue credit note") }
                }
            }
        }
    }
}
