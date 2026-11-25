package edu.final_year.webmmobile.ui.screens

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import edu.final_year.webmmobile.data.ApiResult
import edu.final_year.webmmobile.data.remote.dto.CreditNoteItemRequest
import edu.final_year.webmmobile.data.remote.dto.CreditNoteItemResponse
import edu.final_year.webmmobile.data.remote.dto.SaleItemResponse
import edu.final_year.webmmobile.data.remote.dto.SaleResponse
import edu.final_year.webmmobile.data.remote.dto.appliedDiscount
import edu.final_year.webmmobile.data.remote.dto.clientDisplayName
import edu.final_year.webmmobile.ui.components.ConfirmDeleteDialog
import edu.final_year.webmmobile.ui.components.PosTextField
import edu.final_year.webmmobile.ui.components.ZoomableBox
import edu.final_year.webmmobile.ui.inventory.FormState
import edu.final_year.webmmobile.ui.printer.PrinterViewModel
import edu.final_year.webmmobile.ui.sale.SaleViewModel
import edu.final_year.webmmobile.ui.sale.saveReceiptToDownloads
import edu.final_year.webmmobile.ui.theme.BrandGreen
import edu.final_year.webmmobile.ui.theme.BrandGreenDark
import edu.final_year.webmmobile.ui.theme.ErrorBg
import edu.final_year.webmmobile.ui.theme.ErrorRed
import edu.final_year.webmmobile.ui.theme.ErrorRedDark
import edu.final_year.webmmobile.ui.theme.LineMedium
import edu.final_year.webmmobile.ui.theme.MintSurface
import edu.final_year.webmmobile.ui.theme.MutedInk
import edu.final_year.webmmobile.ui.util.formatMoney
import edu.final_year.webmmobile.ui.util.generateQrCodeBitmap
import kotlinx.coroutines.launch

private val DiscountPresets = listOf(5.0, 10.0, 15.0, 20.0, 25.0)
private val CreditNoteBg = Color(0xFFFFF8E1)
private val CreditNoteBorder = Color(0xFFE6CE8A)

@Composable
fun ReceiptViewerScreen(
    viewModel: SaleViewModel,
    printerViewModel: PrinterViewModel,
    storeName: String,
    onNeedPrinterSetup: () -> Unit,
    onClose: () -> Unit
) {
    val state = viewModel.uiState
    val sale = state.viewingSale ?: return
    val currency = state.storeCurrency
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val printState = printerViewModel.printState
    val cancelState = viewModel.cancelState
    val creditNoteState = viewModel.creditNoteState
    val discountState = viewModel.discountState

    var showCancelDialog by remember { mutableStateOf(false) }
    var cancelMotif by remember { mutableStateOf("") }
    var showCreditNoteDialog by remember { mutableStateOf(false) }
    var creditNoteMotif by remember { mutableStateOf("") }
    var creditNoteQuantities by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var showRefundDialog by remember { mutableStateOf(false) }
    var refundMotif by remember { mutableStateOf("") }
    var showDiscountDialog by remember { mutableStateOf(false) }
    var discountPercentageInput by remember { mutableStateOf("10") }
    var discountMotif by remember { mutableStateOf("") }

    LaunchedEffect(cancelState) {
        if (cancelState is FormState.Idle) {
            showCancelDialog = false
            cancelMotif = ""
        }
    }
    LaunchedEffect(creditNoteState) {
        if (creditNoteState is FormState.Idle) {
            showCreditNoteDialog = false
            showRefundDialog = false
            creditNoteMotif = ""
            creditNoteQuantities = emptyMap()
            refundMotif = ""
        }
    }
    LaunchedEffect(discountState) {
        if (discountState is FormState.Idle) {
            showDiscountDialog = false
            discountMotif = ""
        }
    }

    fun downloadPdf(isCreditNote: Boolean) {
        scope.launch {
            val result = if (isCreditNote) {
                viewModel.downloadCreditNoteReceiptPdf(sale.id, context.cacheDir)
            } else {
                viewModel.downloadReceiptPdf(sale.id, context.cacheDir)
            }
            when (result) {
                is ApiResult.Success -> {
                    val fileName = if (isCreditNote) "credit-note-${sale.id}.pdf" else "receipt-${sale.id}.pdf"
                    val outcome = saveReceiptToDownloads(context, result.data, fileName)
                    val message = outcome.fold(
                        onSuccess = { o -> if (o == "saved") "Saved to Downloads" else "Shared" },
                        onFailure = { "Could not save the receipt" }
                    )
                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                }
                is ApiResult.Error -> Toast.makeText(context, result.message, Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun printOriginal() {
        if (printerViewModel.uiState.savedPrinter == null) {
            onNeedPrinterSetup()
        } else {
            printerViewModel.printReceipt(sale, storeName, state.storeNif, currency)
        }
    }

    fun printCreditNote() {
        if (printerViewModel.uiState.savedPrinter == null) {
            onNeedPrinterSetup()
        } else {
            printerViewModel.printCreditNoteReceipt(sale, storeName, state.storeNif, currency)
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MintSurface)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(BrandGreen)
                .padding(horizontal = 8.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Text("Receipt", style = MaterialTheme.typography.headlineSmall, color = Color.White)
        }

        PrintStatusBanner(printState, onDismiss = printerViewModel::resetPrintState)
        if (cancelState is FormState.Error) {
            DismissibleErrorBanner("Couldn't cancel invoice", cancelState.message, onDismiss = viewModel::resetCancelState)
        }
        if (creditNoteState is FormState.Error && !showCreditNoteDialog && !showRefundDialog) {
            DismissibleErrorBanner("Couldn't issue credit note", creditNoteState.message, onDismiss = viewModel::resetCreditNoteState)
        }
        if (discountState is FormState.Error && !showDiscountDialog) {
            DismissibleErrorBanner("Couldn't apply discount", discountState.message, onDismiss = viewModel::resetDiscountState)
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ActionButton("Print", onClick = ::printOriginal)
            ActionButton("Download", onClick = { downloadPdf(isCreditNote = false) })
            if (sale.obrCreditNoteIssued) {
                ActionButton("Print credit note", onClick = ::printCreditNote)
                ActionButton("Download credit note", onClick = { downloadPdf(isCreditNote = true) })
            }
            if (sale.obrSubmitted && !sale.obrCancelled) {
                ActionButton("Cancel invoice", destructive = true, onClick = { showCancelDialog = true })
                if (!sale.obrCreditNoteIssued) {
                    ActionButton("Issue credit note", onClick = {
                        creditNoteQuantities = sale.items.associate { it.id to 0 }
                        showCreditNoteDialog = true
                    })
                    ActionButton("Refund", onClick = { showRefundDialog = true })
                    ActionButton("Apply discount", onClick = { showDiscountDialog = true })
                }
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            ZoomableBox(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ReceiptDetailContent(sale = sale, storeName = storeName, storeNif = state.storeNif, currency = currency)
                }
            }
        }
    }

    if (showCancelDialog) {
        ConfirmDeleteDialog(
            title = "Cancel this invoice?",
            message = "This voids invoice ${sale.obrInvoiceRegisteredNumber ?: ""} with OBR. The sale stays on record, but it's no longer a valid fiscal invoice.",
            onDismiss = { if (cancelState !is FormState.Loading) showCancelDialog = false },
            onConfirm = { viewModel.cancelObrSubmission(sale.id, cancelMotif.trim()) },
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

    if (showCreditNoteDialog) {
        val creditedItems = sale.items.mapNotNull { item ->
            val quantity = creditNoteQuantities[item.id] ?: 0
            if (quantity > 0) CreditNoteItemRequest(item.id, quantity) else null
        }
        val isFullCredit = sale.items.all { (creditNoteQuantities[it.id] ?: 0) == it.quantity }

        ConfirmDeleteDialog(
            title = "Issue a credit note?",
            message = "This creates a facture d'avoir submitted to OBR, crediting the selected items against invoice ${sale.obrInvoiceRegisteredNumber ?: ""}.",
            onDismiss = { if (creditNoteState !is FormState.Loading) showCreditNoteDialog = false },
            onConfirm = {
                viewModel.issueCreditNote(
                    sale.id,
                    creditNoteMotif.trim().takeIf { it.isNotBlank() },
                    creditedItems.takeUnless { isFullCredit }
                )
            },
            confirmText = if (creditNoteState is FormState.Loading) "Issuing…" else "Issue credit note",
            confirmEnabled = creditNoteState !is FormState.Loading && creditedItems.isNotEmpty()
        ) {
            Text("What to credit", style = MaterialTheme.typography.labelMedium)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                sale.items.forEach { item ->
                    CreditNoteItemRow(
                        item = item,
                        currency = currency,
                        quantity = creditNoteQuantities[item.id] ?: 0,
                        onQuantityChange = { newQuantity ->
                            creditNoteQuantities = creditNoteQuantities + (item.id to newQuantity)
                        }
                    )
                }
            }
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

    if (showRefundDialog) {
        ConfirmDeleteDialog(
            title = "Refund this sale?",
            message = "This issues a full credit note for ${formatMoney(sale.totalAmount, currency)}, crediting the entire invoice ${sale.obrInvoiceRegisteredNumber ?: ""} with OBR.",
            onDismiss = { if (creditNoteState !is FormState.Loading) showRefundDialog = false },
            onConfirm = { viewModel.issueCreditNote(sale.id, refundMotif.trim().takeIf { it.isNotBlank() } ?: "Refund", null) },
            confirmText = if (creditNoteState is FormState.Loading) "Refunding…" else "Refund",
            confirmEnabled = creditNoteState !is FormState.Loading
        ) {
            PosTextField(
                value = refundMotif,
                onValueChange = { refundMotif = it },
                label = "Reason (optional)",
                modifier = Modifier.fillMaxWidth()
            )
            if (creditNoteState is FormState.Error) {
                Text(creditNoteState.message, color = ErrorRed, style = MaterialTheme.typography.bodySmall)
            }
        }
    }

    if (showDiscountDialog) {
        val percentage = discountPercentageInput.toDoubleOrNull()
        val previewAmount = percentage?.let { sale.totalAmount * it / 100.0 }

        ConfirmDeleteDialog(
            title = "Apply a discount?",
            message = "This issues a credit note to OBR for the discounted amount against invoice ${sale.obrInvoiceRegisteredNumber ?: ""}.",
            onDismiss = { if (discountState !is FormState.Loading) showDiscountDialog = false },
            onConfirm = { viewModel.applyDiscount(sale.id, percentage!!, discountMotif.trim().takeIf { it.isNotBlank() }) },
            confirmText = if (discountState is FormState.Loading) "Applying…" else "Apply discount",
            confirmEnabled = discountState !is FormState.Loading && percentage != null && percentage > 0 && percentage <= 100
        ) {
            Text("Percentage off", style = MaterialTheme.typography.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DiscountPresets.forEach { preset ->
                    val selected = discountPercentageInput.toDoubleOrNull() == preset
                    TextButton(onClick = { discountPercentageInput = preset.toInt().toString() }) {
                        Text(
                            "${preset.toInt()}%",
                            color = if (selected) BrandGreenDark else MutedInk,
                            style = if (selected) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
            PosTextField(
                value = discountPercentageInput,
                onValueChange = { discountPercentageInput = it },
                label = "Custom percentage",
                keyboardType = KeyboardType.Decimal,
                modifier = Modifier.fillMaxWidth()
            )
            if (previewAmount != null && percentage != null && percentage > 0 && percentage <= 100) {
                Text(
                    "Credits ${formatMoney(previewAmount, currency)} back to the customer",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedInk
                )
            }
            PosTextField(
                value = discountMotif,
                onValueChange = { discountMotif = it },
                label = "Reason (optional)",
                modifier = Modifier.fillMaxWidth()
            )
            if (discountState is FormState.Error) {
                Text(discountState.message, color = ErrorRed, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun ActionButton(text: String, destructive: Boolean = false, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick) {
        Text(text, color = if (destructive) ErrorRed else BrandGreenDark)
    }
}

@Composable
private fun DismissibleErrorBanner(title: String, message: String, onDismiss: () -> Unit) {
    edu.final_year.webmmobile.ui.components.ErrorBanner(
        title = title,
        message = message,
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clickable(onClick = onDismiss)
    )
}

@Composable
private fun ReceiptDetailContent(sale: SaleResponse, storeName: String, storeNif: String, currency: String) {
    Text(storeName.ifBlank { "Store" }, style = MaterialTheme.typography.headlineSmall)
    if (storeNif.isNotBlank()) {
        Text("NIF: $storeNif", style = MaterialTheme.typography.bodySmall, color = MutedInk)
    }
    Spacer8()

    Text(sale.createdAt, style = MaterialTheme.typography.bodyMedium, color = MutedInk)
    Text(sale.clientDisplayName(), style = MaterialTheme.typography.titleMedium)
    if (!sale.clientNif.isNullOrBlank()) {
        Text("Client NIF: ${sale.clientNif}", style = MaterialTheme.typography.bodySmall, color = MutedInk)
    }
    Divider8()

    Text("Items", style = MaterialTheme.typography.labelLarge)
    sale.items.forEach { item -> ItemRow(item.productName, item.quantity, item.unitPrice, item.tvaRate, item.lineTotal, currency) }
    Divider8()

    TotalsBlock(sale.subtotal, sale.tvaAmount, sale.totalAmount, currency)
    val discount = sale.appliedDiscount()
    if (discount != null) {
        Spacer8()
        KeyValueRow(discount.productName, "-${formatMoney(discount.lineTotal, currency)}")
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("NET TOTAL", style = MaterialTheme.typography.titleMedium)
            Text(
                formatMoney(sale.totalAmount - discount.lineTotal, currency),
                style = MaterialTheme.typography.titleMedium,
                color = BrandGreenDark
            )
        }
    }
    Divider8()

    Text("Payment", style = MaterialTheme.typography.labelLarge)
    KeyValueRow("Method", sale.paymentMethod)
    KeyValueRow("Amount paid", formatMoney(sale.paymentAmount, currency))
    if (!sale.paymentReference.isNullOrBlank()) KeyValueRow("Reference", sale.paymentReference)
    if (sale.changeDue > 0) KeyValueRow("Change due", formatMoney(sale.changeDue, currency))
    Divider8()

    Text("OBR status", style = MaterialTheme.typography.labelLarge)
    Text(
        when {
            sale.obrCancelled -> "Cancelled"
            sale.obrSubmitted -> "Submitted to OBR"
            else -> "Not submitted to OBR"
        },
        style = MaterialTheme.typography.bodyMedium,
        color = if (sale.obrSubmitted && !sale.obrCancelled) BrandGreenDark else ErrorRedDark
    )
    if (sale.obrInvoiceRegisteredNumber != null) KeyValueRow("Registered No", sale.obrInvoiceRegisteredNumber)
    if (sale.obrInvoiceRegisteredDate != null) KeyValueRow("Registered", sale.obrInvoiceRegisteredDate)
    QrBlock(sale.obrElectronicSignature)

    if (sale.obrCancelled) {
        Divider8()
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(ErrorBg, RoundedCornerShape(12.dp))
                .padding(12.dp)
        ) {
            Column {
                Text("Invoice cancelled", style = MaterialTheme.typography.titleSmall, color = ErrorRedDark)
                if (!sale.obrCancellationMotif.isNullOrBlank()) {
                    Text("Reason: ${sale.obrCancellationMotif}", style = MaterialTheme.typography.bodySmall, color = ErrorRed)
                }
            }
        }
    }

    if (sale.obrCreditNoteIssued) {
        Divider8()
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(CreditNoteBg, RoundedCornerShape(12.dp))
                .border(1.dp, CreditNoteBorder, RoundedCornerShape(12.dp))
                .padding(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("FACTURE D'AVOIR / CREDIT NOTE", style = MaterialTheme.typography.titleMedium)
                if (sale.obrCreditNoteRegisteredNumber != null) KeyValueRow("Registered No", sale.obrCreditNoteRegisteredNumber)
                if (sale.obrCreditNoteRegisteredDate != null) KeyValueRow("Registered", sale.obrCreditNoteRegisteredDate)
                if (!sale.obrCreditNoteMotif.isNullOrBlank()) KeyValueRow("Reason", sale.obrCreditNoteMotif)
                Spacer8()
                sale.creditNoteItems.forEach { item -> CreditNoteLineRow(item, currency) }
                Divider8()
                TotalsBlock(
                    sale.obrCreditNoteSubtotal ?: 0.0,
                    sale.obrCreditNoteTvaAmount ?: 0.0,
                    sale.obrCreditNoteTotalAmount ?: 0.0,
                    currency,
                    totalLabel = "TOTAL CREDITED"
                )
                QrBlock(sale.obrCreditNoteElectronicSignature)
            }
        }
    }
}

@Composable
private fun ItemRow(name: String, quantity: Int, unitPrice: Double, tvaRate: Double, lineTotal: Double, currency: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Column(modifier = Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.bodyMedium)
            Text(
                "$quantity x ${formatMoney(unitPrice, currency)} (${formatPercent(tvaRate)}%)",
                style = MaterialTheme.typography.bodySmall,
                color = MutedInk
            )
        }
        Text(formatMoney(lineTotal, currency), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun CreditNoteLineRow(item: CreditNoteItemResponse, currency: String) {
    ItemRow(item.productName, item.quantity, item.unitPrice, item.tvaRate, item.lineTotal, currency)
}

@Composable
private fun TotalsBlock(subtotal: Double, tvaAmount: Double, total: Double, currency: String, totalLabel: String = "TOTAL") {
    KeyValueRow("Subtotal", formatMoney(subtotal, currency))
    KeyValueRow("TVA", formatMoney(tvaAmount, currency))
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(totalLabel, style = MaterialTheme.typography.titleMedium)
        Text(formatMoney(total, currency), style = MaterialTheme.typography.titleMedium, color = BrandGreenDark)
    }
}

@Composable
private fun KeyValueRow(key: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(key, style = MaterialTheme.typography.bodyMedium, color = MutedInk)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun QrBlock(signature: String?) {
    if (signature.isNullOrBlank()) return
    val bitmap = remember(signature) { generateQrCodeBitmap(signature) } ?: return
    Spacer8()
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = "Verification QR code",
            modifier = Modifier.size(140.dp)
        )
        Text("Scan to verify", style = MaterialTheme.typography.bodySmall, color = MutedInk)
    }
}

@Composable
private fun Spacer8() {
    Box(modifier = Modifier.padding(top = 6.dp))
}

@Composable
private fun Divider8() {
    HorizontalDivider(color = LineMedium, modifier = Modifier.padding(vertical = 8.dp))
}

private fun formatPercent(value: Double): String =
    if (value == value.toLong().toDouble()) value.toLong().toString() else "%.2f".format(value)

@Composable
private fun CreditNoteItemRow(
    item: SaleItemResponse,
    currency: String,
    quantity: Int,
    onQuantityChange: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(item.productName, style = MaterialTheme.typography.bodyMedium)
            Text(
                "${formatMoney(item.unitPrice, currency)} each · bought ${item.quantity}",
                style = MaterialTheme.typography.bodySmall,
                color = MutedInk
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TextButton(onClick = { if (quantity > 0) onQuantityChange(quantity - 1) }, enabled = quantity > 0) { Text("−") }
            Text(quantity.toString(), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 4.dp))
            TextButton(onClick = { if (quantity < item.quantity) onQuantityChange(quantity + 1) }, enabled = quantity < item.quantity) { Text("+") }
        }
    }
}
