package edu.final_year.webmmobile.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import edu.final_year.webmmobile.data.remote.dto.ClientResponse
import edu.final_year.webmmobile.data.remote.dto.ProductResponse
import edu.final_year.webmmobile.data.remote.dto.displayName
import edu.final_year.webmmobile.ui.components.EntityListHeader
import edu.final_year.webmmobile.ui.components.ErrorBanner
import edu.final_year.webmmobile.ui.components.PosPrimaryButton
import edu.final_year.webmmobile.ui.components.PosTextField
import edu.final_year.webmmobile.ui.components.SearchField
import edu.final_year.webmmobile.ui.inventory.FormState
import edu.final_year.webmmobile.ui.proforma.ProFormaViewModel
import edu.final_year.webmmobile.ui.theme.BrandGreen
import edu.final_year.webmmobile.ui.theme.BrandGreenDark
import edu.final_year.webmmobile.ui.theme.LineMedium
import edu.final_year.webmmobile.ui.theme.LineSoft
import edu.final_year.webmmobile.ui.theme.MintIconBg
import edu.final_year.webmmobile.ui.theme.MintSurface
import edu.final_year.webmmobile.ui.theme.MutedInk
import edu.final_year.webmmobile.ui.util.formatAmount
import edu.final_year.webmmobile.ui.util.formatMoney
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@Composable
fun CreateProFormaScreen(
    viewModel: ProFormaViewModel,
    onBack: () -> Unit,
    onDone: () -> Unit
) {
    val state = viewModel.uiState
    val created = state.createdProForma

    if (created != null) {
        ProFormaCreatedStep(
            pfNumber = created.pfNumber,
            total = formatMoney(created.totalAmount, state.storeCurrency),
            validUntil = created.validUntil,
            onDone = {
                viewModel.resetCreateFlow()
                onDone()
            }
        )
    } else {
        ProFormaFormStep(viewModel = viewModel, onBack = onBack)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProFormaFormStep(viewModel: ProFormaViewModel, onBack: () -> Unit) {
    val state = viewModel.uiState
    val createState = viewModel.createState
    var query by remember { mutableStateOf("") }
    var clientMenuExpanded by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }

    val filtered = remember(state.products, query) {
        state.products.filter { query.isBlank() || it.name.contains(query, ignoreCase = true) }
    }
    val selectedClient = state.clients.find { it.id == state.selectedClientId }
    val currency = state.storeCurrency

    Column(modifier = Modifier.fillMaxSize().background(MintSurface)) {
        EntityListHeader(
            title = "New pro forma",
            subtitle = "Quote a client before the sale",
            onBack = onBack
        )

        Column(
            modifier = Modifier.weight(1f).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ClientPickerField(
                clients = state.clients,
                selectedClient = selectedClient,
                expanded = clientMenuExpanded,
                onExpandedChange = { clientMenuExpanded = it },
                onSelect = viewModel::selectClient
            )

            ValidUntilField(
                value = state.validUntilInput,
                onClick = { showDatePicker = true }
            )

            PosTextField(
                value = state.notesInput,
                onValueChange = viewModel::setNotesInput,
                label = "Notes (optional)",
                modifier = Modifier.fillMaxWidth()
            )

            SearchField(value = query, onValueChange = { query = it }, placeholder = "Search products")

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(Color.White, RoundedCornerShape(16.dp))
            ) {
                if (filtered.isEmpty()) {
                    Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                        Text("No products", color = MutedInk, style = MaterialTheme.typography.bodyMedium)
                    }
                } else {
                    LazyColumn(contentPadding = PaddingValues(horizontal = 14.dp)) {
                        items(filtered, key = { it.id }) { product ->
                            ProductQuantityRow(
                                product = product,
                                currency = currency,
                                quantity = state.cart[product.id] ?: 0,
                                onIncrement = { viewModel.incrementItem(product.id) },
                                onDecrement = { viewModel.decrementItem(product.id) }
                            )
                            HorizontalDivider(color = LineSoft)
                        }
                    }
                }
            }

            if (createState is FormState.Error) {
                ErrorBanner(title = "Could not create pro forma", message = createState.message)
            }
        }

        HorizontalDivider(color = LineSoft)
        Column(
            modifier = Modifier.fillMaxWidth().background(Color.White).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Total · ${viewModel.cartItemCount()} items", style = MaterialTheme.typography.bodyMedium, color = MutedInk)
                Text(formatMoney(viewModel.cartTotal(), currency), style = MaterialTheme.typography.headlineSmall)
            }
            PosPrimaryButton(
                text = "Create pro forma",
                onClick = viewModel::createProForma,
                enabled = state.cart.isNotEmpty() && state.validUntilInput.isNotBlank() && createState !is FormState.Loading,
                loading = createState is FormState.Loading,
                showArrow = false
            )
        }
    }

    if (showDatePicker) {
        val tomorrow = LocalDate.now().plusDays(1)
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = tomorrow.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    val date = Instant.ofEpochMilli(utcTimeMillis).atZone(ZoneOffset.UTC).toLocalDate()
                    return date.isAfter(LocalDate.now())
                }
            }
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        val date = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        viewModel.setValidUntilInput(date.format(DateTimeFormatter.ISO_LOCAL_DATE))
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ClientPickerField(
    clients: List<ClientResponse>,
    selectedClient: ClientResponse?,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSelect: (String?) -> Unit
) {
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = onExpandedChange) {
        OutlinedTextField(
            value = selectedClient?.displayName() ?: "Walk-in (no client)",
            onValueChange = {},
            readOnly = true,
            label = { Text("Client") },
            shape = RoundedCornerShape(12.dp),
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { onExpandedChange(false) }) {
            DropdownMenuItem(
                text = { Text("Walk-in (no client)") },
                onClick = { onSelect(null); onExpandedChange(false) }
            )
            clients.forEach { client ->
                DropdownMenuItem(
                    text = { Text(client.displayName()) },
                    onClick = { onSelect(client.id); onExpandedChange(false) }
                )
            }
        }
    }
}

@Composable
private fun ValidUntilField(value: String, onClick: () -> Unit) {
    Column {
        Text(
            "Valid until",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(bottom = 6.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(RoundedCornerShape(12.dp))
                .border(1.dp, LineMedium, RoundedCornerShape(12.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                value.ifBlank { "Select a date" },
                style = MaterialTheme.typography.bodyLarge,
                color = if (value.isBlank()) MutedInk else MaterialTheme.colorScheme.onSurface
            )
            Icon(Icons.Filled.DateRange, contentDescription = null, tint = MutedInk)
        }
    }
}

@Composable
private fun ProductQuantityRow(
    product: ProductResponse,
    currency: String,
    quantity: Int,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(product.name, style = MaterialTheme.typography.titleMedium)
            Text(
                "${formatMoney(product.sellPricePerUnit, currency)} / ${product.unitOfMeasurement}",
                style = MaterialTheme.typography.bodySmall,
                color = MutedInk
            )
        }
        Row(
            modifier = Modifier
                .height(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MintIconBg),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(36.dp).clickable(onClick = onDecrement),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Remove, contentDescription = null, tint = BrandGreenDark, modifier = Modifier.size(16.dp))
            }
            Text(
                quantity.toString(),
                style = MaterialTheme.typography.titleMedium,
                color = BrandGreenDark,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(28.dp)
            )
            Box(
                modifier = Modifier.size(36.dp).clickable(onClick = onIncrement),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, tint = BrandGreenDark, modifier = Modifier.size(16.dp))
            }
        }
        if (quantity > 0) {
            Spacer(Modifier.width(10.dp))
            Text(
                formatAmount(product.sellPricePerUnit * quantity, currency),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.End,
                modifier = Modifier.width(64.dp)
            )
        }
    }
}

@Composable
private fun ProFormaCreatedStep(pfNumber: String, total: String, validUntil: String, onDone: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BrandGreen)
            .padding(start = 24.dp, end = 24.dp, top = 56.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            Box(
                modifier = Modifier.size(72.dp).background(Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Check, contentDescription = null, tint = BrandGreen, modifier = Modifier.size(36.dp))
            }
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxWidth().weight(1f)
        ) {
            Text("Pro forma created", style = MaterialTheme.typography.headlineMedium, color = Color.White, textAlign = TextAlign.Center)
            Text(pfNumber, style = MaterialTheme.typography.headlineSmall, color = Color.White, textAlign = TextAlign.Center)
            Text(total, style = MaterialTheme.typography.titleLarge, color = Color.White, textAlign = TextAlign.Center)
            Text("Valid until $validUntil", style = MaterialTheme.typography.bodyMedium, color = Color.White, textAlign = TextAlign.Center)
        }
        PosPrimaryButton(
            text = "Done",
            onClick = onDone,
            containerColor = Color.White,
            contentColor = BrandGreen,
            showArrow = false
        )
    }
}
