package edu.final_year.webmmobile.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.clip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import edu.final_year.webmmobile.data.remote.dto.CategoryResponse
import edu.final_year.webmmobile.data.remote.dto.ProductRequest
import edu.final_year.webmmobile.data.remote.dto.ProductResponse
import edu.final_year.webmmobile.data.remote.dto.TvaResponse
import edu.final_year.webmmobile.ui.components.ConfirmDeleteDialog
import edu.final_year.webmmobile.ui.components.EntityListHeader
import edu.final_year.webmmobile.ui.components.FilterPill
import edu.final_year.webmmobile.ui.components.FormTopBar
import edu.final_year.webmmobile.ui.components.NewEntityFab
import edu.final_year.webmmobile.ui.components.PosPrimaryButton
import edu.final_year.webmmobile.ui.components.PosTextField
import edu.final_year.webmmobile.ui.components.RowEditDeleteActions
import edu.final_year.webmmobile.ui.components.SearchField
import edu.final_year.webmmobile.ui.components.entityEmptyState
import edu.final_year.webmmobile.ui.inventory.FormState
import edu.final_year.webmmobile.ui.inventory.InventoryViewModel
import edu.final_year.webmmobile.ui.util.formatMoney
import edu.final_year.webmmobile.ui.theme.BrandGreen
import edu.final_year.webmmobile.ui.theme.BrandGreenDark
import edu.final_year.webmmobile.ui.theme.LineMedium
import edu.final_year.webmmobile.ui.theme.MintSelectedBg
import edu.final_year.webmmobile.ui.theme.MintSurface
import edu.final_year.webmmobile.ui.theme.MutedInk

private sealed class ProductFormTarget {
    data object New : ProductFormTarget()
    data class Edit(val product: ProductResponse) : ProductFormTarget()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductsScreen(
    viewModel: InventoryViewModel,
    storeName: String,
    onBack: () -> Unit
) {
    val state = viewModel.uiState
    val formState = viewModel.formState

    var query by remember { mutableStateOf("") }
    var categoryFilter by remember { mutableStateOf<CategoryResponse?>(null) }
    var formTarget by remember { mutableStateOf<ProductFormTarget?>(null) }
    var deleteTarget by remember { mutableStateOf<ProductResponse?>(null) }
    var pendingAction by remember { mutableStateOf(false) }

    LaunchedEffect(formState) {
        if (pendingAction && formState is FormState.Idle) {
            formTarget = null
            deleteTarget = null
            pendingAction = false
        } else if (formState is FormState.Error) {
            pendingAction = false
        }
    }

    val filtered = remember(state.products, query, categoryFilter) {
        state.products
            .filter { categoryFilter == null || it.categoryId == categoryFilter?.id }
            .filter { query.isBlank() || it.name.contains(query, ignoreCase = true) }
    }

    val target = formTarget
    if (target != null) {
        ProductFormScreen(
            editing = (target as? ProductFormTarget.Edit)?.product,
            categories = state.categories,
            tvaOptions = state.tvaOptions,
            currency = state.storeCurrency,
            formState = formState,
            onClose = { formTarget = null },
            onDelete = { formTarget = null; deleteTarget = (target as? ProductFormTarget.Edit)?.product },
            onSubmit = { request, editingId ->
                if (editingId == null) viewModel.createProduct(request) else viewModel.updateProduct(editingId, request)
                pendingAction = true
            }
        )
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().background(MintSurface)) {
            EntityListHeader(
                title = "Products",
                subtitle = "${state.products.size} products · $storeName",
                onBack = onBack
            ) {
                SearchField(value = query, onValueChange = { query = it }, placeholder = "Search by name")
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterPill("All", selected = categoryFilter == null, onClick = { categoryFilter = null })
                    state.categories.forEach { category ->
                        FilterPill(category.name, selected = categoryFilter?.id == category.id, onClick = { categoryFilter = category })
                    }
                }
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
                    if (filtered.isEmpty()) {
                        entityEmptyState("No products yet.")
                    }
                    items(filtered, key = { it.id }) { product ->
                        ProductRow(
                            product = product,
                            currency = state.storeCurrency,
                            onEdit = { formTarget = ProductFormTarget.Edit(product) },
                            onDelete = { deleteTarget = product }
                        )
                    }
                }
            }
        }

        NewEntityFab(
            text = "New product",
            onClick = {
                formTarget = if (state.categories.isEmpty()) null else ProductFormTarget.New
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
        )
    }

    val toDelete = deleteTarget
    if (toDelete != null) {
        ConfirmDeleteDialog(
            title = "Delete \"${toDelete.name}\"?",
            message = "It will no longer appear when you make a sale. Past receipts with this product are kept.",
            onDismiss = { deleteTarget = null },
            onConfirm = {
                viewModel.deleteProduct(toDelete.id)
                pendingAction = true
            },
            confirmText = if (formState is FormState.Loading) "Deleting…" else "Delete product",
            confirmEnabled = formState !is FormState.Loading
        ) {
            if (formState is FormState.Error) {
                Text(formState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun ProductRow(product: ProductResponse, currency: String, onEdit: () -> Unit, onDelete: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(androidx.compose.ui.graphics.Color.White, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(product.name, style = MaterialTheme.typography.titleMedium)
            Text(
                "${product.categoryName} · per ${product.unitOfMeasurement} · ${product.tvaName}",
                style = MaterialTheme.typography.bodySmall,
                color = MutedInk
            )
            Text(
                formatMoney(product.sellPricePerUnit, currency),
                style = MaterialTheme.typography.titleMedium,
                color = BrandGreenDark
            )
        }
        RowEditDeleteActions(onEdit = onEdit, onDelete = onDelete)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProductFormScreen(
    editing: ProductResponse?,
    categories: List<CategoryResponse>,
    tvaOptions: List<TvaResponse>,
    currency: String,
    formState: FormState,
    onClose: () -> Unit,
    onDelete: () -> Unit,
    onSubmit: (ProductRequest, String?) -> Unit
) {
    var name by remember { mutableStateOf(editing?.name ?: "") }
    var unit by remember { mutableStateOf(editing?.unitOfMeasurement ?: "") }
    var costText by remember { mutableStateOf(editing?.costPerUnit?.toString() ?: "") }
    var sellText by remember { mutableStateOf(editing?.sellPricePerUnit?.toString() ?: "") }
    var selectedCategory by remember { mutableStateOf(categories.find { it.id == editing?.categoryId } ?: categories.firstOrNull()) }
    var selectedTva by remember { mutableStateOf(tvaOptions.find { it.id == editing?.tvaId } ?: tvaOptions.firstOrNull()) }
    var categoryMenuExpanded by remember { mutableStateOf(false) }

    val cost = costText.toDoubleOrNull()
    val sell = sellText.toDoubleOrNull()
    val canSubmit = name.isNotBlank() && unit.isNotBlank() && cost != null && sell != null &&
        selectedCategory != null && selectedTva != null && formState !is FormState.Loading

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            FormTopBar(title = if (editing == null) "New product" else "Edit product", onClose = onClose)

            PosTextField(value = name, onValueChange = { name = it }, label = "Product name", modifier = Modifier.fillMaxWidth())

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                ExposedDropdownMenuBox(
                    expanded = categoryMenuExpanded,
                    onExpandedChange = { categoryMenuExpanded = it },
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = selectedCategory?.name ?: "",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Category") },
                        shape = RoundedCornerShape(12.dp),
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryMenuExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(expanded = categoryMenuExpanded, onDismissRequest = { categoryMenuExpanded = false }) {
                        categories.forEach { category ->
                            DropdownMenuItem(
                                text = { Text(category.name) },
                                onClick = { selectedCategory = category; categoryMenuExpanded = false }
                            )
                        }
                    }
                }
                PosTextField(
                    value = unit,
                    onValueChange = { unit = it },
                    label = "Unit of measure",
                    modifier = Modifier.weight(1f)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.5.dp, LineMedium, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Price per $unit".takeIf { unit.isNotBlank() } ?: "Price", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PosTextField(
                        value = costText,
                        onValueChange = { costText = it },
                        label = "Cost price",
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.weight(1f)
                    )
                    PosTextField(
                        value = sellText,
                        onValueChange = { sellText = it },
                        label = "Selling price",
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (cost != null && sell != null && cost > 0) {
                    val profit = sell - cost
                    val percent = (profit / cost) * 100
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Profit", style = MaterialTheme.typography.bodySmall, color = MutedInk)
                        Text(
                            "${if (profit >= 0) "+" else ""}${formatMoney(profit, currency)} (${"%.0f".format(percent)}%)",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (profit >= 0) BrandGreenDark else MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Tax rate", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    tvaOptions.forEach { tva ->
                        val selected = selectedTva?.id == tva.id
                        Box(
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) MintSelectedBg else androidx.compose.ui.graphics.Color.White)
                                .border(if (selected) 2.dp else 1.5.dp, if (selected) BrandGreen else LineMedium, RoundedCornerShape(12.dp))
                                .clickable { selectedTva = tva }
                                .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("${tva.name} (${tva.rate}%)", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                Text("Tax rates are set up by your administrator.", style = MaterialTheme.typography.bodySmall, color = MutedInk)
            }

            if (formState is FormState.Error) {
                Text(formState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            if (editing != null) {
                androidx.compose.material3.OutlinedButton(onClick = onDelete, modifier = Modifier.fillMaxWidth()) {
                    Text("Delete product", color = edu.final_year.webmmobile.ui.theme.ErrorRed)
                }
            }
        }

        HorizontalDivider()
        Column(modifier = Modifier.padding(20.dp)) {
            PosPrimaryButton(
                text = if (editing == null) "Save product" else "Save changes",
                onClick = {
                    onSubmit(
                        ProductRequest(
                            name = name.trim(),
                            categoryId = selectedCategory!!.id,
                            unitOfMeasurement = unit.trim(),
                            costPerUnit = cost!!,
                            sellPricePerUnit = sell!!,
                            tvaId = selectedTva!!.id
                        ),
                        editing?.id
                    )
                },
                enabled = canSubmit,
                loading = formState is FormState.Loading,
                showArrow = false
            )
        }
    }
}
