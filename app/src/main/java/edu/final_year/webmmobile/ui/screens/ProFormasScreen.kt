package edu.final_year.webmmobile.ui.screens

import android.widget.Toast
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import edu.final_year.webmmobile.data.ApiResult
import androidx.compose.ui.unit.dp
import edu.final_year.webmmobile.data.remote.dto.PaymentMethod
import edu.final_year.webmmobile.data.remote.dto.PaymentRequest
import edu.final_year.webmmobile.data.remote.dto.ProFormaItemResponse
import edu.final_year.webmmobile.data.remote.dto.ProFormaResponse
import edu.final_year.webmmobile.data.remote.dto.ProFormaStatus
import edu.final_year.webmmobile.data.remote.dto.clientDisplayName
import edu.final_year.webmmobile.ui.components.ConfirmDeleteDialog
import edu.final_year.webmmobile.ui.components.EntityListHeader
import edu.final_year.webmmobile.ui.components.ErrorBanner
import edu.final_year.webmmobile.ui.components.NewEntityFab
import edu.final_year.webmmobile.ui.components.PosTextField
import edu.final_year.webmmobile.ui.components.RoleBadge
import edu.final_year.webmmobile.ui.components.entityEmptyState
import edu.final_year.webmmobile.ui.inventory.FormState
import edu.final_year.webmmobile.ui.printer.PrinterViewModel
import edu.final_year.webmmobile.ui.proforma.ProFormaViewModel
import edu.final_year.webmmobile.ui.sale.saveReceiptToDownloads
import edu.final_year.webmmobile.ui.theme.BrandGreen
import edu.final_year.webmmobile.ui.theme.BrandGreenDark
import edu.final_year.webmmobile.ui.theme.ErrorBg
import edu.final_year.webmmobile.ui.theme.ErrorRed
import edu.final_year.webmmobile.ui.theme.ErrorRedDark
import edu.final_year.webmmobile.ui.theme.LineSoft
import edu.final_year.webmmobile.ui.theme.MintIconBg
import edu.final_year.webmmobile.ui.theme.MintSurface
import edu.final_year.webmmobile.ui.theme.MutedInk
import edu.final_year.webmmobile.ui.util.formatMoney
import kotlinx.coroutines.launch

@Composable
fun ProFormasScreen(
    viewModel: ProFormaViewModel,
    printerViewModel: PrinterViewModel,
    storeName: String,
    onBack: () -> Unit,
    onCreateNew: () -> Unit,
    onNeedPrinterSetup: () -> Unit
) {
    val state = viewModel.uiState

    LaunchedEffect(Unit) { viewModel.loadProFormas() }

    if (state.viewingProForma != null) {
        ProFormaDetailScreen(
            viewModel = viewModel,
            printerViewModel = printerViewModel,
            storeName = storeName,
            onNeedPrinterSetup = onNeedPrinterSetup,
            onClose = viewModel::closeProFormaViewer
        )
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().background(MintSurface)) {
            EntityListHeader(
                title = "Pro Formas",
                subtitle = "${state.proFormas.size} quotes",
                onBack = onBack
            )

            when {
                state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                state.errorMessage != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(state.errorMessage, color = MaterialTheme.colorScheme.error)
                }
                else -> LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (state.proFormas.isEmpty()) {
                        entityEmptyState("No pro formas yet.")
                    }
                    items(state.proFormas, key = { it.id }) { proForma ->
                        ProFormaCard(proForma = proForma, currency = state.storeCurrency, onView = { viewModel.viewProForma(proForma) })
                    }
                }
            }
        }

        NewEntityFab(
            text = "New quote",
            onClick = onCreateNew,
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
        )
    }
}

@Composable
private fun statusBadge(status: ProFormaStatus): Triple<String, Color, Color> = when (status) {
    ProFormaStatus.ISSUED -> Triple("Open", MintIconBg, BrandGreenDark)
    ProFormaStatus.CONVERTED -> Triple("Converted", BrandGreen, Color.White)
    ProFormaStatus.EXPIRED -> Triple("Expired", LineSoft, MutedInk)
    ProFormaStatus.CANCELLED -> Triple("Cancelled", ErrorBg, ErrorRedDark)
}

@Composable
private fun ProFormaCard(proForma: ProFormaResponse, currency: String, onView: () -> Unit) {
    val (label, bg, fg) = statusBadge(proForma.status)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White, RoundedCornerShape(16.dp))
            .clickable(onClick = onView)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Column {
                Text(proForma.pfNumber, style = MaterialTheme.typography.bodySmall, color = MutedInk)
                Text(proForma.clientDisplayName(), style = MaterialTheme.typography.titleMedium)
            }
            Text(formatMoney(proForma.totalAmount, currency), style = MaterialTheme.typography.titleLarge, color = BrandGreenDark)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RoleBadge(text = label, background = bg, contentColor = fg)
            RoleBadge(text = "Valid until ${proForma.validUntil}", background = MintSurface, contentColor = MutedInk)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProFormaDetailScreen(
    viewModel: ProFormaViewModel,
    printerViewModel: PrinterViewModel,
    storeName: String,
    onNeedPrinterSetup: () -> Unit,
    onClose: () -> Unit
) {
    val state = viewModel.uiState
    val proForma = state.viewingProForma ?: return
    val currency = state.storeCurrency
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val printState = printerViewModel.printState
    val cancelState = viewModel.cancelState
    val convertState = viewModel.convertState

    fun printProForma() {
        if (printerViewModel.uiState.savedPrinter == null) {
            onNeedPrinterSetup()
        } else {
            printerViewModel.printProFormaReceipt(proForma, storeName, state.storeNif, currency)
        }
    }

    var showCancelDialog by remember { mutableStateOf(false) }
    var cancelReason by remember { mutableStateOf("") }
    var showConvertDialog by remember { mutableStateOf(false) }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var methodMenuExpanded by remember { mutableStateOf(false) }
    var paymentAmountInput by remember(proForma.id) { mutableStateOf("%.2f".format(proForma.totalAmount)) }
    var paymentReferenceInput by remember { mutableStateOf("") }

    LaunchedEffect(cancelState) {
        if (cancelState is FormState.Idle) {
            showCancelDialog = false
            cancelReason = ""
        }
    }
    LaunchedEffect(convertState) {
        if (convertState is FormState.Idle) {
            showConvertDialog = false
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MintSurface)) {
        Row(
            modifier = Modifier.fillMaxWidth().background(BrandGreen).padding(horizontal = 8.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Text("Pro forma", style = MaterialTheme.typography.headlineSmall, color = Color.White)
        }

        PrintStatusBanner(printState, onDismiss = printerViewModel::resetPrintState)
        if (cancelState is FormState.Error && !showCancelDialog) {
            DismissibleErrorBanner("Couldn't cancel", cancelState.message, onDismiss = viewModel::resetCancelState)
        }
        if (convertState is FormState.Error && !showConvertDialog) {
            DismissibleErrorBanner("Couldn't convert", convertState.message, onDismiss = viewModel::resetConvertState)
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ActionButton("Print", onClick = ::printProForma)
            ActionButton("Download", onClick = {
                scope.launch {
                    when (val result = viewModel.downloadReceiptPdf(proForma.id, context.cacheDir)) {
                        is ApiResult.Success -> {
                            val outcome = saveReceiptToDownloads(context, result.data, "proforma-${proForma.id}.pdf")
                            val message = outcome.fold(
                                onSuccess = { o -> if (o == "saved") "Saved to Downloads" else "Shared" },
                                onFailure = { "Could not save the pro forma" }
                            )
                            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                        }
                        is ApiResult.Error -> Toast.makeText(context, result.message, Toast.LENGTH_SHORT).show()
                    }
                }
            })
            if (proForma.status == ProFormaStatus.ISSUED) {
                ActionButton("Convert to sale", onClick = { showConvertDialog = true })
                ActionButton("Cancel", destructive = true, onClick = { showCancelDialog = true })
            }
        }

        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val (label, bg, fg) = statusBadge(proForma.status)
            RoleBadge(text = label, background = bg, contentColor = fg)
            Spacer8()
            Text(proForma.pfNumber, style = MaterialTheme.typography.headlineSmall)
            Text(proForma.clientDisplayName(), style = MaterialTheme.typography.titleMedium)
            if (!proForma.clientNif.isNullOrBlank()) {
                Text("Client NIF: ${proForma.clientNif}", style = MaterialTheme.typography.bodySmall, color = MutedInk)
            }
            Divider8()

            KeyValueRow("Issued", proForma.issueDate)
            KeyValueRow("Valid until", proForma.validUntil)
            if (!proForma.notes.isNullOrBlank()) KeyValueRow("Notes", proForma.notes)
            Divider8()

            Text("Items", style = MaterialTheme.typography.labelLarge)
            proForma.items.forEach { item -> ProFormaItemRow(item, currency) }
            Divider8()

            KeyValueRow("Subtotal", formatMoney(proForma.subtotal, currency))
            KeyValueRow("TVA", formatMoney(proForma.tvaAmount, currency))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("TOTAL", style = MaterialTheme.typography.titleMedium)
                Text(formatMoney(proForma.totalAmount, currency), style = MaterialTheme.typography.titleMedium, color = BrandGreenDark)
            }

            if (proForma.status == ProFormaStatus.CONVERTED) {
                Divider8()
                Text(
                    "Converted to a sale. View it in Receipts.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = BrandGreenDark
                )
            }
            if (proForma.status == ProFormaStatus.CANCELLED && !proForma.cancelledReason.isNullOrBlank()) {
                Divider8()
                KeyValueRow("Cancellation reason", proForma.cancelledReason)
            }
        }
    }

    if (showCancelDialog) {
        ConfirmDeleteDialog(
            title = "Cancel this pro forma?",
            message = "The client will no longer be able to accept quote ${proForma.pfNumber}.",
            onDismiss = { if (cancelState !is FormState.Loading) showCancelDialog = false },
            onConfirm = { viewModel.cancelProForma(proForma.id, cancelReason.trim().takeIf { it.isNotBlank() }) },
            confirmText = if (cancelState is FormState.Loading) "Cancelling…" else "Cancel pro forma",
            confirmEnabled = cancelState !is FormState.Loading
        ) {
            PosTextField(
                value = cancelReason,
                onValueChange = { cancelReason = it },
                label = "Reason (optional)",
                modifier = Modifier.fillMaxWidth()
            )
            if (cancelState is FormState.Error) {
                Text(cancelState.message, color = ErrorRed, style = MaterialTheme.typography.bodySmall)
            }
        }
    }

    if (showConvertDialog) {
        val amount = paymentAmountInput.toDoubleOrNull()
        ConfirmDeleteDialog(
            title = "Convert to a sale?",
            message = "This creates a real sale for ${formatMoney(proForma.totalAmount, currency)} and submits it to OBR, same as checking out.",
            onDismiss = { if (convertState !is FormState.Loading) showConvertDialog = false },
            onConfirm = {
                viewModel.convertProForma(
                    proForma.id,
                    PaymentRequest(
                        method = paymentMethod.name,
                        amount = amount ?: 0.0,
                        reference = paymentReferenceInput.takeIf { it.isNotBlank() }
                    )
                )
            },
            confirmText = if (convertState is FormState.Loading) "Converting…" else "Convert & charge",
            confirmEnabled = convertState !is FormState.Loading && amount != null && amount >= proForma.totalAmount
        ) {
            ExposedDropdownMenuBox(expanded = methodMenuExpanded, onExpandedChange = { methodMenuExpanded = it }) {
                OutlinedTextField(
                    value = paymentMethod.name,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Payment method") },
                    shape = RoundedCornerShape(12.dp),
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = methodMenuExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                )
                ExposedDropdownMenu(expanded = methodMenuExpanded, onDismissRequest = { methodMenuExpanded = false }) {
                    PaymentMethod.entries.forEach { method ->
                        DropdownMenuItem(
                            text = { Text(method.name) },
                            onClick = { paymentMethod = method; methodMenuExpanded = false }
                        )
                    }
                }
            }
            PosTextField(
                value = paymentAmountInput,
                onValueChange = { paymentAmountInput = it },
                label = "Amount received",
                keyboardType = KeyboardType.Decimal,
                modifier = Modifier.fillMaxWidth()
            )
            PosTextField(
                value = paymentReferenceInput,
                onValueChange = { paymentReferenceInput = it },
                label = "Reference (optional)",
                modifier = Modifier.fillMaxWidth()
            )
            if (convertState is FormState.Error) {
                Text(convertState.message, color = ErrorRed, style = MaterialTheme.typography.bodySmall)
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
    ErrorBanner(
        title = title,
        message = message,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp).clickable(onClick = onDismiss)
    )
}

@Composable
private fun ProFormaItemRow(item: ProFormaItemResponse, currency: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Column(modifier = Modifier.weight(1f)) {
            Text(item.productName, style = MaterialTheme.typography.bodyMedium)
            Text(
                "${item.quantity} x ${formatMoney(item.unitPrice, currency)}",
                style = MaterialTheme.typography.bodySmall,
                color = MutedInk
            )
        }
        Text(formatMoney(item.lineTotal, currency), style = MaterialTheme.typography.bodyMedium)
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
private fun Spacer8() {
    Box(modifier = Modifier.padding(top = 6.dp))
}

@Composable
private fun Divider8() {
    HorizontalDivider(color = LineSoft, modifier = Modifier.padding(vertical = 8.dp))
}
