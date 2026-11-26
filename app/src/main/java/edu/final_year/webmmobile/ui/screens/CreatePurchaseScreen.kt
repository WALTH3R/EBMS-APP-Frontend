package edu.final_year.webmmobile.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import edu.final_year.webmmobile.data.remote.dto.ProductResponse
import edu.final_year.webmmobile.data.remote.dto.StockMovementType
import edu.final_year.webmmobile.data.remote.dto.SupplierResponse
import edu.final_year.webmmobile.data.remote.dto.displayName
import edu.final_year.webmmobile.data.remote.dto.isEntry
import edu.final_year.webmmobile.data.remote.dto.label
import edu.final_year.webmmobile.ui.components.EntityListHeader
import edu.final_year.webmmobile.ui.components.ErrorBanner
import edu.final_year.webmmobile.ui.components.PosPrimaryButton
import edu.final_year.webmmobile.ui.components.PosTextField
import edu.final_year.webmmobile.ui.inventory.FormState
import edu.final_year.webmmobile.ui.purchase.PurchaseLineItem
import edu.final_year.webmmobile.ui.purchase.PurchaseViewModel
import edu.final_year.webmmobile.ui.theme.BrandGreen
import edu.final_year.webmmobile.ui.theme.LineSoft
import edu.final_year.webmmobile.ui.theme.MintSurface
import edu.final_year.webmmobile.ui.theme.MutedInk
import edu.final_year.webmmobile.ui.util.formatMoney
import java.time.Instant
import java.time.ZoneId

private val ENTREE_TYPES = StockMovementType.entries.filter { it.isEntry }

@Composable
fun CreatePurchaseScreen(
    viewModel: PurchaseViewModel,
    onBack: () -> Unit,
    onDone: () -> Unit
) {
    val state = viewModel.uiState
    val created = state.createdPurchase

    if (created != null) {
        PurchaseCreatedStep(
            supplierLabel = state.suppliers.find { it.id == created.supplierId }?.displayName() ?: "supplier",
            itemCount = created.items.size,
            subtotal = created.subtotal,
            currency = state.storeCurrency,
            onDone = {
                viewModel.resetCreateFlow()
                onDone()
            }
        )
    } else {
        PurchaseFormStep(viewModel = viewModel, onBack = onBack)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PurchaseFormStep(viewModel: PurchaseViewModel, onBack: () -> Unit) {
    val state = viewModel.uiState
    val createState = viewModel.createState
    var showDatePicker by remember { mutableStateOf(false) }
    var supplierMenuExpanded by remember { mutableStateOf(false) }
    var productMenuExpanded by remember { mutableStateOf(false) }
    var typeMenuExpanded by remember { mutableStateOf(false) }

    val selectedSupplier = state.suppliers.find { it.id == state.selectedSupplierId }
    val pendingProduct = state.products.find { it.id == state.pendingProductId }

    Column(modifier = Modifier.fillMaxSize().background(MintSurface)) {
        EntityListHeader(
            title = "New purchase",
            subtitle = "Record stock received from a supplier",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SupplierPickerField(
                suppliers = state.suppliers,
                selectedSupplier = selectedSupplier,
                expanded = supplierMenuExpanded,
                onExpandedChange = { supplierMenuExpanded = it },
                onSelect = { viewModel.selectSupplier(it?.id) }
            )

            HorizontalDivider(color = LineSoft)
            Text("Items", style = MaterialTheme.typography.titleMedium)

            if (state.items.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.items.forEach { item ->
                        PurchaseItemRow(item = item, currency = state.storeCurrency, onRemove = { viewModel.removeItem(item.productId) })
                    }
                }
            }

            ProductPickerField(
                products = state.products,
                selectedProduct = pendingProduct,
                expanded = productMenuExpanded,
                onExpandedChange = { productMenuExpanded = it },
                onSelect = viewModel::selectPendingProduct
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PosTextField(
                    value = state.pendingQuantityInput,
                    onValueChange = viewModel::setPendingQuantityInput,
                    label = "Quantity",
                    keyboardType = KeyboardType.Decimal,
                    modifier = Modifier.weight(1f)
                )
                PosTextField(
                    value = state.pendingUnitCostPriceInput,
                    onValueChange = viewModel::setPendingUnitCostPriceInput,
                    label = "Unit cost price",
                    keyboardType = KeyboardType.Decimal,
                    modifier = Modifier.weight(1f)
                )
            }

            val pendingQuantity = state.pendingQuantityInput.toDoubleOrNull()
            val pendingCost = state.pendingUnitCostPriceInput.toDoubleOrNull()
            val canAddItem = pendingProduct != null && pendingQuantity != null && pendingQuantity > 0 &&
                pendingCost != null && pendingCost >= 0

            androidx.compose.material3.OutlinedButton(
                onClick = viewModel::addPendingItem,
                enabled = canAddItem,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Add item")
            }

            if (state.items.isNotEmpty()) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Subtotal", style = MaterialTheme.typography.titleMedium, color = MutedInk)
                    Text(
                        formatMoney(viewModel.itemsSubtotal(), state.storeCurrency),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }

            HorizontalDivider(color = LineSoft)

            MovementTypeField(
                options = ENTREE_TYPES,
                selected = state.movementType,
                expanded = typeMenuExpanded,
                onExpandedChange = { typeMenuExpanded = it },
                onSelect = viewModel::setMovementType,
                enabled = !state.importer
            )

            PosTextField(
                value = state.invoiceRef,
                onValueChange = viewModel::setInvoiceRef,
                label = "Invoice reference (optional)",
                modifier = Modifier.fillMaxWidth()
            )

            PosTextField(
                value = state.notes,
                onValueChange = viewModel::setNotes,
                label = "Notes (optional)",
                modifier = Modifier.fillMaxWidth()
            )

            PurchaseDateField(
                value = state.purchaseDateInput,
                onClick = { showDatePicker = true }
            )

            HorizontalDivider(color = LineSoft)

            ImporterToggleRow(checked = state.importer, onCheckedChange = viewModel::setImporter)

            if (state.importer) {
                Text(
                    "Importer movements (AddStockMovementImporters) are restricted to type EN and require the customs declaration details below.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedInk
                )
                PosTextField(
                    value = state.referenceDmc,
                    onValueChange = viewModel::setReferenceDmc,
                    label = "Reference DMC",
                    supportingText = "Ex: 2025BIPORC4672",
                    modifier = Modifier.fillMaxWidth()
                )
                PosTextField(
                    value = state.rubriqueTarifaire,
                    onValueChange = viewModel::setRubriqueTarifaire,
                    label = "Rubrique tarifaire",
                    modifier = Modifier.fillMaxWidth()
                )
                PosTextField(
                    value = state.nombreParPaquet,
                    onValueChange = viewModel::setNombreParPaquet,
                    label = "Nombre de pièces par paquet",
                    keyboardType = KeyboardType.Decimal,
                    modifier = Modifier.fillMaxWidth()
                )
                PosTextField(
                    value = state.descriptionPaquet,
                    onValueChange = viewModel::setDescriptionPaquet,
                    label = "Description paquet",
                    supportingText = "Ex: CARTON / 24 / 500 / ML",
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (createState is FormState.Error) {
                ErrorBanner(title = "Could not record purchase", message = createState.message)
            }
        }

        HorizontalDivider(color = LineSoft)
        Column(
            modifier = Modifier.fillMaxWidth().background(Color.White).padding(16.dp)
        ) {
            PosPrimaryButton(
                text = "Record purchase",
                onClick = viewModel::submitPurchase,
                enabled = viewModel.isFormValid() && createState !is FormState.Loading,
                loading = createState is FormState.Loading,
                showArrow = false
            )
        }
    }

    if (showDatePicker) {
        val initialMillis = runCatching { Instant.parse(state.purchaseDateInput) }
            .getOrDefault(Instant.now())
            .toEpochMilli()
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        val date = Instant.ofEpochMilli(millis).atZone(ZoneId.of("UTC")).toLocalDate()
                        viewModel.setPurchaseDate(date)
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

@Composable
private fun PurchaseItemRow(item: PurchaseLineItem, currency: String, onRemove: () -> Unit) {
    val quantity = item.quantityInput.toDoubleOrNull() ?: 0.0
    val unitCost = item.unitCostPriceInput.toDoubleOrNull() ?: 0.0
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White, RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(item.productName, style = MaterialTheme.typography.bodyMedium)
            Text(
                "$quantity ${item.unitOfMeasurement} × ${formatMoney(unitCost, currency)}",
                style = MaterialTheme.typography.bodySmall,
                color = MutedInk
            )
        }
        Text(formatMoney(quantity * unitCost, currency), style = MaterialTheme.typography.bodyMedium)
        IconButton(onClick = onRemove) {
            Icon(Icons.Filled.Close, contentDescription = "Remove item", tint = MutedInk)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SupplierPickerField(
    suppliers: List<SupplierResponse>,
    selectedSupplier: SupplierResponse?,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSelect: (SupplierResponse?) -> Unit
) {
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = onExpandedChange) {
        OutlinedTextField(
            value = selectedSupplier?.displayName() ?: "No supplier",
            onValueChange = {},
            readOnly = true,
            label = { Text("Supplier (optional)") },
            shape = RoundedCornerShape(12.dp),
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { onExpandedChange(false) }) {
            DropdownMenuItem(
                text = { Text("No supplier") },
                onClick = { onSelect(null); onExpandedChange(false) }
            )
            suppliers.forEach { supplier ->
                DropdownMenuItem(
                    text = { Text(supplier.displayName()) },
                    onClick = { onSelect(supplier); onExpandedChange(false) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProductPickerField(
    products: List<ProductResponse>,
    selectedProduct: ProductResponse?,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSelect: (ProductResponse?) -> Unit
) {
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = onExpandedChange) {
        OutlinedTextField(
            value = selectedProduct?.name ?: "Pick a product to add",
            onValueChange = {},
            readOnly = true,
            label = { Text("Product") },
            shape = RoundedCornerShape(12.dp),
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { onExpandedChange(false) }) {
            products.forEach { product ->
                DropdownMenuItem(
                    text = { Text(product.name) },
                    onClick = { onSelect(product); onExpandedChange(false) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MovementTypeField(
    options: List<StockMovementType>,
    selected: StockMovementType,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSelect: (StockMovementType) -> Unit,
    enabled: Boolean
) {
    ExposedDropdownMenuBox(expanded = expanded && enabled, onExpandedChange = { if (enabled) onExpandedChange(it) }) {
        OutlinedTextField(
            value = "${selected.name} · ${selected.label}",
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            label = { Text("Movement type") },
            shape = RoundedCornerShape(12.dp),
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded && enabled) },
            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
        )
        ExposedDropdownMenu(expanded = expanded && enabled, onDismissRequest = { onExpandedChange(false) }) {
            options.forEach { type ->
                DropdownMenuItem(
                    text = { Text("${type.name} · ${type.label}") },
                    onClick = { onSelect(type); onExpandedChange(false) }
                )
            }
        }
    }
}

@Composable
private fun PurchaseDateField(value: String, onClick: () -> Unit) {
    val display = runCatching {
        Instant.parse(value).atZone(ZoneId.systemDefault()).toLocalDate().toString()
    }.getOrDefault(value)

    Column {
        Text(
            "Purchase date",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(bottom = 6.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .background(Color.White, RoundedCornerShape(12.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(display, style = MaterialTheme.typography.bodyLarge)
            Icon(Icons.Filled.DateRange, contentDescription = null, tint = MutedInk)
        }
    }
}

@Composable
private fun ImporterToggleRow(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("Importer movement", style = MaterialTheme.typography.bodyMedium)
            Text(
                "Submits via /AddStockMovementImporters/ instead of /AddStockMovement/",
                style = MaterialTheme.typography.bodySmall,
                color = MutedInk
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun PurchaseCreatedStep(supplierLabel: String, itemCount: Int, subtotal: Double, currency: String, onDone: () -> Unit) {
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
            Text("Purchase recorded", style = MaterialTheme.typography.headlineMedium, color = Color.White, textAlign = TextAlign.Center)
            Text(
                "$itemCount item${if (itemCount == 1) "" else "s"} from $supplierLabel",
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Text(formatMoney(subtotal, currency), style = MaterialTheme.typography.titleLarge, color = Color.White, textAlign = TextAlign.Center)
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
