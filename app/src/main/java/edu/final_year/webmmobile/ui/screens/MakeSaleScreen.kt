package edu.final_year.webmmobile.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import edu.final_year.webmmobile.data.printer.PrintJobState
import edu.final_year.webmmobile.data.remote.dto.CategoryResponse
import edu.final_year.webmmobile.data.remote.dto.ClientResponse
import edu.final_year.webmmobile.data.remote.dto.displayName
import edu.final_year.webmmobile.data.remote.dto.PaymentMethod
import edu.final_year.webmmobile.data.remote.dto.ProductResponse
import edu.final_year.webmmobile.data.remote.dto.SaleResponse
import edu.final_year.webmmobile.ui.components.ErrorBanner
import edu.final_year.webmmobile.ui.components.PosPrimaryButton
import edu.final_year.webmmobile.ui.components.PosTextField
import edu.final_year.webmmobile.ui.components.RoleBadge
import edu.final_year.webmmobile.ui.components.SearchField
import edu.final_year.webmmobile.ui.inventory.FormState
import edu.final_year.webmmobile.ui.printer.PrinterViewModel
import edu.final_year.webmmobile.ui.sale.ReceiptViewerState
import edu.final_year.webmmobile.ui.sale.SaleUiState
import edu.final_year.webmmobile.ui.sale.SaleViewModel
import edu.final_year.webmmobile.ui.util.formatAmount
import edu.final_year.webmmobile.ui.util.formatMoney
import edu.final_year.webmmobile.ui.theme.BrandGreen
import edu.final_year.webmmobile.ui.theme.BrandGreenDark
import edu.final_year.webmmobile.ui.theme.ErrorBg
import edu.final_year.webmmobile.ui.theme.ErrorRed
import edu.final_year.webmmobile.ui.theme.ErrorRedDark
import edu.final_year.webmmobile.ui.theme.Ink
import edu.final_year.webmmobile.ui.theme.LineMedium
import edu.final_year.webmmobile.ui.theme.LineSoft
import edu.final_year.webmmobile.ui.theme.MintChip
import edu.final_year.webmmobile.ui.theme.MintIconBg
import edu.final_year.webmmobile.ui.theme.MintSelectedBorder
import edu.final_year.webmmobile.ui.theme.MintSurface
import edu.final_year.webmmobile.ui.theme.MutedInk
import edu.final_year.webmmobile.ui.theme.TintOnMint

@Composable
fun MakeSaleScreen(
    viewModel: SaleViewModel,
    printerViewModel: PrinterViewModel,
    storeName: String,
    onBack: () -> Unit,
    onDone: () -> Unit,
    onNeedPrinterSetup: () -> Unit
) {
    var step by remember { mutableStateOf(0) }
    val state = viewModel.uiState
    val formState = viewModel.formState
    val completedSale = state.completedSale

    if (state.receiptViewer !is ReceiptViewerState.Idle) {
        ReceiptViewerScreen(state = state.receiptViewer, onClose = viewModel::closeReceiptViewer)
        return
    }

    when {
        completedSale != null -> SaleCompleteStep(
            viewModel = viewModel,
            printerViewModel = printerViewModel,
            sale = completedSale,
            storeName = storeName,
            currency = state.storeCurrency,
            onNeedPrinterSetup = onNeedPrinterSetup,
            onDone = {
                viewModel.resetSaleFlow()
                printerViewModel.resetPrintState()
                onDone()
            }
        )

        step == 0 -> PickItemsScreen(
            state = state,
            cartTotal = viewModel.cartTotal(),
            cartItemCount = viewModel.cartItemCount(),
            onIncrement = viewModel::incrementItem,
            onDecrement = viewModel::decrementItem,
            onBack = onBack,
            onViewBasket = {
                viewModel.prefillPaymentAmount()
                step = 1
            }
        )

        else -> BasketScreen(
            viewModel = viewModel,
            state = state,
            formState = formState,
            cartTotal = viewModel.cartTotal(),
            cartSubtotal = viewModel.cartSubtotal(),
            cartTax = viewModel.cartTax(),
            cartItemCount = viewModel.cartItemCount(),
            onBack = { step = 0 },
            onCleared = { step = 0 }
        )
    }
}

// ---------- Pick items ----------

@Composable
private fun PickItemsScreen(
    state: SaleUiState,
    cartTotal: Double,
    cartItemCount: Int,
    onIncrement: (String) -> Unit,
    onDecrement: (String) -> Unit,
    onBack: () -> Unit,
    onViewBasket: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var categoryFilter by remember { mutableStateOf<CategoryResponse?>(null) }

    val filtered = remember(state.products, query, categoryFilter) {
        state.products
            .filter { categoryFilter == null || it.categoryId == categoryFilter?.id }
            .filter { query.isBlank() || it.name.contains(query, ignoreCase = true) }
    }

    Box(modifier = Modifier.fillMaxSize().background(MintSurface)) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BrandGreen, RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
                    .padding(start = 12.dp, end = 16.dp, top = 24.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onBack),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                        Text("New sale", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                    }
                    BasketIconButton(count = cartItemCount, onClick = onViewBasket)
                }

                SearchField(value = query, onValueChange = { query = it }, placeholder = "Search products")
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CategoryChip("All", selected = categoryFilter == null, onClick = { categoryFilter = null })
                state.categories.forEach { category ->
                    CategoryChip(
                        category.name,
                        selected = categoryFilter?.id == category.id,
                        onClick = { categoryFilter = category }
                    )
                }
            }

            when {
                state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }

                state.products.isEmpty() -> Box(Modifier.fillMaxWidth().padding(16.dp)) {
                    ErrorBanner(title = "No products yet", message = "Add products before you can make a sale.")
                }

                else -> LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 110.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(filtered, key = { it.id }) { product ->
                        ProductPickCard(
                            product = product,
                            currency = state.storeCurrency,
                            quantity = state.cart[product.id] ?: 0,
                            onIncrement = { onIncrement(product.id) },
                            onDecrement = { onDecrement(product.id) }
                        )
                    }
                }
            }
        }

        if (cartItemCount > 0) {
            ViewBasketBar(
                count = cartItemCount,
                total = formatMoney(cartTotal, state.storeCurrency),
                onClick = onViewBasket,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 16.dp)
            )
        }
    }
}

@Composable
private fun BasketIconButton(count: Int, onClick: () -> Unit) {
    Box {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(Color.White)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.ShoppingCart, contentDescription = "Basket", tint = BrandGreen, modifier = Modifier.size(20.dp))
        }
        if (count > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(ErrorRed),
                contentAlignment = Alignment.Center
            ) {
                Text(count.toString(), style = MaterialTheme.typography.labelSmall, color = Color.White)
            }
        }
    }
}

@Composable
private fun CategoryChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .height(36.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) BrandGreen else Color.White)
            .border(if (selected) 0.dp else 1.5.dp, BrandGreen, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = if (selected) Color.White else BrandGreen)
    }
}

@Composable
private fun ProductPickCard(
    product: ProductResponse,
    currency: String,
    quantity: Int,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit
) {
    val inCart = quantity > 0
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White, RoundedCornerShape(16.dp))
            .border(if (inCart) 2.dp else 1.dp, if (inCart) BrandGreen else LineSoft, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(product.name, style = MaterialTheme.typography.titleMedium, maxLines = 1)
            Text("per ${product.unitOfMeasurement}", style = MaterialTheme.typography.bodySmall, color = MutedInk)
        }
        Text(formatMoney(product.sellPricePerUnit, currency), style = MaterialTheme.typography.titleMedium, color = BrandGreenDark)

        if (inCart) {
            QuantityPill(
                quantity = quantity,
                onIncrement = onIncrement,
                onDecrement = onDecrement,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            AddButton(onClick = onIncrement, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun QuantityPill(quantity: Int, onIncrement: () -> Unit, onDecrement: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MintIconBg),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        PillIconButton(icon = Icons.Filled.Remove, onClick = onDecrement)
        Text(
            quantity.toString(),
            style = MaterialTheme.typography.titleMedium,
            color = BrandGreenDark,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f)
        )
        PillIconButton(icon = Icons.Filled.Add, onClick = onIncrement)
    }
}

@Composable
private fun PillIconButton(icon: ImageVector, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = BrandGreenDark, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun AddButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .border(1.5.dp, BrandGreen, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.Add, contentDescription = null, tint = BrandGreen, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text("Add", style = MaterialTheme.typography.labelLarge, color = BrandGreen)
    }
}

@Composable
private fun ViewBasketBar(count: Int, total: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Ink)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(
                modifier = Modifier.size(28.dp).clip(CircleShape).background(BrandGreen),
                contentAlignment = Alignment.Center
            ) {
                Text(count.toString(), style = MaterialTheme.typography.labelMedium, color = Color.White)
            }
            Column {
                Text("View basket", style = MaterialTheme.typography.bodySmall, color = TintOnMint)
                Text(total, style = MaterialTheme.typography.titleMedium, color = Color.White)
            }
        }
        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = Color.White)
    }
}

// ---------- Basket (client & payment) ----------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BasketScreen(
    viewModel: SaleViewModel,
    state: SaleUiState,
    formState: FormState,
    cartTotal: Double,
    cartSubtotal: Double,
    cartTax: Double,
    cartItemCount: Int,
    onBack: () -> Unit,
    onCleared: () -> Unit
) {
    var clientMenuExpanded by remember { mutableStateOf(false) }
    var methodMenuExpanded by remember { mutableStateOf(false) }
    val selectedClient = state.clients.find { it.id == state.selectedClientId }
    val currency = state.storeCurrency
    val change = (state.paymentAmountInput.toDoubleOrNull() ?: 0.0) - cartTotal
    val vatPercent = if (cartSubtotal > 0) cartTax / cartSubtotal * 100 else 0.0

    Column(modifier = Modifier.fillMaxSize().background(MintSurface)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MintChip)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", modifier = Modifier.size(18.dp))
                }
                Text("Basket", style = MaterialTheme.typography.headlineSmall)
            }
            Text(
                "Clear",
                style = MaterialTheme.typography.labelLarge,
                color = if (state.cart.isNotEmpty()) ErrorRed else MutedInk,
                modifier = Modifier.clickable(enabled = state.cart.isNotEmpty()) {
                    viewModel.clearCart()
                    onCleared()
                }
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ClientPickerCard(
                clients = state.clients,
                selectedClient = selectedClient,
                expanded = clientMenuExpanded,
                onExpandedChange = { clientMenuExpanded = it },
                onSelect = viewModel::selectClient
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White, RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp)
            ) {
                val entries = state.cart.entries.toList()
                entries.forEachIndexed { index, (productId, quantity) ->
                    val product = state.products.find { it.id == productId }
                    if (product != null) {
                        BasketItemRow(
                            product = product,
                            currency = currency,
                            quantity = quantity,
                            onIncrement = { viewModel.incrementItem(productId) },
                            onDecrement = { viewModel.decrementItem(productId) }
                        )
                        if (index < entries.lastIndex) HorizontalDivider(color = LineSoft)
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SummaryLine("Subtotal (excl. VAT)", formatMoney(cartSubtotal, currency))
                SummaryLine(
                    if (vatPercent > 0) "VAT (${"%.0f".format(vatPercent)}%)" else "VAT",
                    formatMoney(cartTax, currency)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Payment", style = MaterialTheme.typography.titleMedium)

                ExposedDropdownMenuBox(
                    expanded = methodMenuExpanded,
                    onExpandedChange = { methodMenuExpanded = it }
                ) {
                    OutlinedTextField(
                        value = state.paymentMethod.name,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Payment method") },
                        shape = RoundedCornerShape(12.dp),
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = methodMenuExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = methodMenuExpanded,
                        onDismissRequest = { methodMenuExpanded = false }
                    ) {
                        PaymentMethod.entries.forEach { method ->
                            DropdownMenuItem(
                                text = { Text(method.name) },
                                onClick = {
                                    viewModel.setPaymentMethod(method)
                                    methodMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                PosTextField(
                    value = state.paymentAmountInput,
                    onValueChange = viewModel::setPaymentAmountInput,
                    label = "Amount received",
                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal,
                    modifier = Modifier.fillMaxWidth()
                )

                PosTextField(
                    value = state.paymentReferenceInput,
                    onValueChange = viewModel::setPaymentReferenceInput,
                    label = "Reference (optional)",
                    modifier = Modifier.fillMaxWidth()
                )

                SummaryLine(
                    "Change due",
                    formatMoney(change, currency),
                    valueColor = if (change < 0) ErrorRed else Ink
                )
            }

            if (formState is FormState.Error) {
                ErrorBanner(title = "Could not complete sale", message = formState.message)
            }
        }

        HorizontalDivider(color = LineSoft)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Total · $cartItemCount items", style = MaterialTheme.typography.bodyMedium, color = MutedInk)
                Text(formatMoney(cartTotal, currency), style = MaterialTheme.typography.headlineSmall)
            }
            PosPrimaryButton(
                text = "Charge ${formatMoney(cartTotal, currency)}",
                onClick = viewModel::submitSale,
                enabled = state.paymentAmountInput.toDoubleOrNull() != null && formState !is FormState.Loading,
                loading = formState is FormState.Loading,
                showArrow = false
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ClientPickerCard(
    clients: List<ClientResponse>,
    selectedClient: ClientResponse?,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSelect: (String?) -> Unit
) {
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = onExpandedChange) {
        Row(
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White)
                .then(
                    if (selectedClient != null) {
                        Modifier.border(1.5.dp, MintSelectedBorder, RoundedCornerShape(16.dp))
                    } else {
                        Modifier.dashedBorder(LineMedium, 16.dp)
                    }
                )
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier.size(36.dp).clip(CircleShape).background(MintIconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Person, contentDescription = null, tint = BrandGreen, modifier = Modifier.size(18.dp))
                }
                Column {
                    Text(selectedClient?.displayName() ?: "Add client", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (selectedClient != null) "Tap to change" else "Optional · needed for an invoice with NIF",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedInk
                    )
                }
            }
            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MutedInk)
        }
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
private fun BasketItemRow(
    product: ProductResponse,
    currency: String,
    quantity: Int,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(product.name, style = MaterialTheme.typography.titleMedium)
            Text(
                "${formatMoney(product.sellPricePerUnit, currency)} / ${product.unitOfMeasurement}",
                style = MaterialTheme.typography.bodySmall,
                color = MutedInk
            )
        }
        QuantityPill(
            quantity = quantity,
            onIncrement = onIncrement,
            onDecrement = onDecrement,
            modifier = Modifier.width(116.dp)
        )
        Spacer(Modifier.width(12.dp))
        Text(
            formatAmount(product.sellPricePerUnit * quantity, currency),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.End,
            modifier = Modifier.width(64.dp)
        )
    }
}

@Composable
private fun SummaryLine(label: String, value: String, valueColor: Color = Ink) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MutedInk)
        Text(value, style = MaterialTheme.typography.titleMedium, color = valueColor)
    }
}

private fun Modifier.dashedBorder(color: Color, cornerRadius: Dp, strokeWidth: Dp = 1.5.dp): Modifier = drawWithContent {
    drawContent()
    drawRoundRect(
        color = color,
        style = Stroke(
            width = strokeWidth.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 7f), 0f)
        ),
        cornerRadius = CornerRadius(cornerRadius.toPx())
    )
}

// ---------- Sale complete ----------

@Composable
private fun SaleCompleteStep(
    viewModel: SaleViewModel,
    printerViewModel: PrinterViewModel,
    sale: SaleResponse,
    storeName: String,
    currency: String,
    onNeedPrinterSetup: () -> Unit,
    onDone: () -> Unit
) {
    val context = LocalContext.current
    val printState = printerViewModel.printState

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BrandGreen)
            .padding(start = 24.dp, end = 24.dp, top = 56.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .background(Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Check, contentDescription = null, tint = BrandGreen, modifier = Modifier.size(36.dp))
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                "Sale complete",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Text(
                formatMoney(sale.totalAmount, currency),
                style = MaterialTheme.typography.headlineSmall,
                color = TintOnMint,
                textAlign = TextAlign.Center
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color.White, RoundedCornerShape(20.dp))
                .padding(18.dp)
        ) {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(sale.items, key = { it.id }) { item ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${item.productName} x${item.quantity}", style = MaterialTheme.typography.bodyMedium)
                        Text(formatMoney(item.lineTotal, currency), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            HorizontalDivider(color = LineSoft, modifier = Modifier.padding(vertical = 10.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Change due", style = MaterialTheme.typography.bodyMedium, color = MutedInk)
                Text(formatMoney(sale.changeDue, currency), style = MaterialTheme.typography.titleMedium)
            }

            RoleBadge(
                text = if (sale.obrSubmitted) "Submitted to OBR" else "Not submitted to OBR",
                background = if (sale.obrSubmitted) MintIconBg else ErrorBg,
                contentColor = if (sale.obrSubmitted) BrandGreenDark else ErrorRedDark,
                modifier = Modifier.padding(top = 12.dp)
            )
        }

        when (printState) {
            is PrintJobState.Connecting, is PrintJobState.Printing ->
                Text("Sending to printer…", style = MaterialTheme.typography.bodySmall, color = TintOnMint)
            is PrintJobState.Success ->
                Text("Printed.", style = MaterialTheme.typography.bodySmall, color = Color.White)
            is PrintJobState.Error -> StatusCard(message = printState.message, color = ErrorRed)
            is PrintJobState.Idle -> Unit
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedOnBrand(
                text = "View receipt",
                enabled = true,
                modifier = Modifier.weight(1f),
                onClick = { viewModel.viewReceipt(sale.id, context.cacheDir) }
            )
            OutlinedOnBrand(
                text = "Print",
                enabled = printState !is PrintJobState.Connecting && printState !is PrintJobState.Printing,
                modifier = Modifier.weight(1f),
                onClick = {
                    if (printerViewModel.uiState.savedPrinter == null) {
                        onNeedPrinterSetup()
                    } else {
                        printerViewModel.printReceipt(sale, storeName, viewModel.uiState.storeNif, viewModel.uiState.storeCurrency)
                    }
                }
            )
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

@Composable
private fun OutlinedOnBrand(text: String, enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White, disabledContentColor = TintOnMint),
        border = BorderStroke(1.5.dp, if (enabled) Color.White else TintOnMint),
        modifier = modifier
    ) {
        Text(text)
    }
}

@Composable
private fun StatusCard(message: String, color: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White, RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Text(message, style = MaterialTheme.typography.bodySmall, color = color)
    }
}
