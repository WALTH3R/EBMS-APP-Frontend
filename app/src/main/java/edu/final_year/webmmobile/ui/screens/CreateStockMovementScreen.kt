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
import edu.final_year.webmmobile.data.remote.dto.isEntry
import edu.final_year.webmmobile.data.remote.dto.label
import edu.final_year.webmmobile.ui.components.EntityListHeader
import edu.final_year.webmmobile.ui.components.ErrorBanner
import edu.final_year.webmmobile.ui.components.PosPrimaryButton
import edu.final_year.webmmobile.ui.components.PosTextField
import edu.final_year.webmmobile.ui.inventory.FormState
import edu.final_year.webmmobile.ui.stockmovement.StockMovementViewModel
import edu.final_year.webmmobile.ui.theme.BrandGreen
import edu.final_year.webmmobile.ui.theme.LineSoft
import edu.final_year.webmmobile.ui.theme.MintSurface
import edu.final_year.webmmobile.ui.theme.MutedInk
import java.time.Instant
import java.time.ZoneId

private val ENTRY_TYPES = StockMovementType.entries.filter { it.isEntry }
private val EXIT_TYPES = StockMovementType.entries.filter { !it.isEntry }
private val CURRENCIES = listOf("BIF", "USD", "EUR")

@Composable
fun CreateStockMovementScreen(
    viewModel: StockMovementViewModel,
    onBack: () -> Unit,
    onDone: () -> Unit
) {
    val state = viewModel.uiState
    val created = state.createdMovement

    if (created != null) {
        StockMovementCreatedStep(
            itemDesignation = created.itemDesignation,
            quantity = created.itemQuantity,
            unit = created.itemMeasurementUnit,
            onDone = {
                viewModel.resetCreateFlow()
                onDone()
            }
        )
    } else {
        StockMovementFormStep(viewModel = viewModel, onBack = onBack)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StockMovementFormStep(viewModel: StockMovementViewModel, onBack: () -> Unit) {
    val state = viewModel.uiState
    val createState = viewModel.createState
    var showDatePicker by remember { mutableStateOf(false) }
    var productMenuExpanded by remember { mutableStateOf(false) }
    var typeMenuExpanded by remember { mutableStateOf(false) }
    var currencyMenuExpanded by remember { mutableStateOf(false) }

    val isEntry = state.movementType.isEntry
    val typeOptions = if (isEntry) ENTRY_TYPES else EXIT_TYPES
    val selectedProduct = state.products.find { it.id == state.selectedProductId }

    Column(modifier = Modifier.fillMaxSize().background(MintSurface)) {
        EntityListHeader(
            title = "New stock movement",
            subtitle = "Report a stock in/out to OBR",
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
            DirectionToggle(
                isEntry = isEntry,
                onSelect = { entry -> viewModel.setMovementType(if (entry) StockMovementType.EN else StockMovementType.SN) },
                enabled = !state.importer
            )

            MovementTypeField(
                options = typeOptions,
                selected = state.movementType,
                expanded = typeMenuExpanded,
                onExpandedChange = { typeMenuExpanded = it },
                onSelect = viewModel::setMovementType,
                enabled = !state.importer
            )

            ProductPickerField(
                products = state.products,
                selectedProduct = selectedProduct,
                expanded = productMenuExpanded,
                onExpandedChange = { productMenuExpanded = it },
                onSelect = viewModel::selectProduct
            )

            PosTextField(
                value = state.itemCode,
                onValueChange = viewModel::setItemCode,
                label = "Item code",
                modifier = Modifier.fillMaxWidth()
            )

            PosTextField(
                value = state.itemDesignation,
                onValueChange = viewModel::setItemDesignation,
                label = "Item designation",
                modifier = Modifier.fillMaxWidth()
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PosTextField(
                    value = state.itemQuantityInput,
                    onValueChange = viewModel::setItemQuantityInput,
                    label = "Quantity",
                    keyboardType = KeyboardType.Decimal,
                    modifier = Modifier.weight(1f)
                )
                PosTextField(
                    value = state.itemMeasurementUnit,
                    onValueChange = viewModel::setItemMeasurementUnit,
                    label = "Unit",
                    modifier = Modifier.weight(1f)
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PosTextField(
                    value = state.itemCostPriceInput,
                    onValueChange = viewModel::setItemCostPriceInput,
                    label = "Cost price",
                    keyboardType = KeyboardType.Decimal,
                    modifier = Modifier.weight(1f)
                )
                CurrencyField(
                    selected = state.itemCostPriceCurrency,
                    expanded = currencyMenuExpanded,
                    onExpandedChange = { currencyMenuExpanded = it },
                    onSelect = viewModel::setItemCostPriceCurrency,
                    modifier = Modifier.weight(1f)
                )
            }

            PosTextField(
                value = state.systemOrDeviceId,
                onValueChange = viewModel::setSystemOrDeviceId,
                label = "System/device id",
                supportingText = "Your store's OBR username - pre-filled, but editable if you report from a different system",
                modifier = Modifier.fillMaxWidth()
            )

            MovementDateField(
                value = state.movementDateInput,
                onClick = { showDatePicker = true }
            )

            PosTextField(
                value = state.movementInvoiceRef,
                onValueChange = viewModel::setMovementInvoiceRef,
                label = "Invoice reference (optional)",
                modifier = Modifier.fillMaxWidth()
            )

            PosTextField(
                value = state.movementDescription,
                onValueChange = viewModel::setMovementDescription,
                label = "Description (optional)",
                modifier = Modifier.fillMaxWidth()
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
                ErrorBanner(title = "Could not record movement", message = createState.message)
            }
        }

        HorizontalDivider(color = LineSoft)
        Column(
            modifier = Modifier.fillMaxWidth().background(Color.White).padding(16.dp)
        ) {
            PosPrimaryButton(
                text = "Record movement",
                onClick = viewModel::createStockMovement,
                enabled = viewModel.isFormValid() && createState !is FormState.Loading,
                loading = createState is FormState.Loading,
                showArrow = false
            )
        }
    }

    if (showDatePicker) {
        val initialMillis = runCatching { Instant.parse(state.movementDateInput) }
            .getOrDefault(Instant.now())
            .toEpochMilli()
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        val date = Instant.ofEpochMilli(millis).atZone(ZoneId.of("UTC")).toLocalDate()
                        viewModel.setMovementDate(date)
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
private fun DirectionToggle(isEntry: Boolean, onSelect: (Boolean) -> Unit, enabled: Boolean) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        DirectionOption(
            label = "Entrée",
            selected = isEntry,
            enabled = enabled,
            onClick = { onSelect(true) },
            modifier = Modifier.weight(1f)
        )
        DirectionOption(
            label = "Sortie",
            selected = !isEntry,
            enabled = enabled,
            onClick = { onSelect(false) },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun DirectionOption(label: String, selected: Boolean, enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .height(48.dp)
            .background(if (selected) BrandGreen else Color.White, RoundedCornerShape(12.dp))
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = if (selected) Color.White else MutedInk, style = MaterialTheme.typography.titleMedium)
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
            value = selectedProduct?.name ?: "None (enter details manually)",
            onValueChange = {},
            readOnly = true,
            label = { Text("Link to a product (optional)") },
            shape = RoundedCornerShape(12.dp),
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { onExpandedChange(false) }) {
            DropdownMenuItem(
                text = { Text("None (enter details manually)") },
                onClick = { onSelect(null); onExpandedChange(false) }
            )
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
private fun CurrencyField(
    selected: String,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = onExpandedChange, modifier = modifier) {
        OutlinedTextField(
            value = selected,
            onValueChange = {},
            readOnly = true,
            label = { Text("Currency") },
            shape = RoundedCornerShape(12.dp),
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { onExpandedChange(false) }) {
            CURRENCIES.forEach { currency ->
                DropdownMenuItem(
                    text = { Text(currency) },
                    onClick = { onSelect(currency); onExpandedChange(false) }
                )
            }
        }
    }
}

@Composable
private fun MovementDateField(value: String, onClick: () -> Unit) {
    val display = runCatching {
        Instant.parse(value).atZone(ZoneId.systemDefault()).toLocalDate().toString()
    }.getOrDefault(value)

    Column {
        Text(
            "Movement date",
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
private fun StockMovementCreatedStep(itemDesignation: String, quantity: Double, unit: String, onDone: () -> Unit) {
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
            Text("Reported to OBR", style = MaterialTheme.typography.headlineMedium, color = Color.White, textAlign = TextAlign.Center)
            Text(itemDesignation, style = MaterialTheme.typography.headlineSmall, color = Color.White, textAlign = TextAlign.Center)
            Text("$quantity $unit", style = MaterialTheme.typography.titleLarge, color = Color.White, textAlign = TextAlign.Center)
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
