package edu.final_year.webmmobile.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import edu.final_year.webmmobile.data.remote.dto.CategoryResponse
import edu.final_year.webmmobile.ui.components.ConfirmDeleteDialog
import edu.final_year.webmmobile.ui.components.EntityListHeader
import edu.final_year.webmmobile.ui.components.EntityRow
import edu.final_year.webmmobile.ui.components.FormTopBar
import edu.final_year.webmmobile.ui.components.NewEntityFab
import edu.final_year.webmmobile.ui.components.PosPrimaryButton
import edu.final_year.webmmobile.ui.components.PosTextField
import edu.final_year.webmmobile.ui.components.RowEditDeleteActions
import edu.final_year.webmmobile.ui.components.SearchField
import edu.final_year.webmmobile.ui.components.entityEmptyState
import edu.final_year.webmmobile.ui.inventory.FormState
import edu.final_year.webmmobile.ui.inventory.InventoryViewModel
import edu.final_year.webmmobile.ui.theme.MintSurface
import edu.final_year.webmmobile.ui.theme.MutedInk

private sealed class CategoryFormTarget {
    data object New : CategoryFormTarget()
    data class Edit(val category: CategoryResponse) : CategoryFormTarget()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoriesScreen(
    viewModel: InventoryViewModel,
    storeName: String,
    onBack: () -> Unit
) {
    val state = viewModel.uiState
    val formState = viewModel.formState

    var query by remember { mutableStateOf("") }
    var formTarget by remember { mutableStateOf<CategoryFormTarget?>(null) }
    var deleteTarget by remember { mutableStateOf<CategoryResponse?>(null) }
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

    val productCounts = remember(state.products) { state.products.groupingBy { it.categoryId }.eachCount() }
    val filtered = remember(state.categories, query) {
        if (query.isBlank()) state.categories
        else state.categories.filter { it.name.contains(query, ignoreCase = true) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().background(MintSurface)) {
            EntityListHeader(
                title = "Categories",
                subtitle = "${state.categories.size} categories · $storeName",
                onBack = onBack
            ) {
                SearchField(value = query, onValueChange = { query = it }, placeholder = "Search categories")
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
                        entityEmptyState("No categories yet.")
                    }
                    items(filtered, key = { it.id }) { category ->
                        EntityRow(
                            leadingLabel = category.name.firstOrNull()?.uppercase() ?: "?",
                            title = category.name,
                            subtitle = "${productCounts[category.id] ?: 0} products",
                            trailing = {
                                RowEditDeleteActions(
                                    onEdit = { formTarget = CategoryFormTarget.Edit(category) },
                                    onDelete = { deleteTarget = category }
                                )
                            }
                        )
                    }
                }
            }
        }

        NewEntityFab(
            text = "New category",
            onClick = { formTarget = CategoryFormTarget.New },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
        )
    }

    val target = formTarget
    if (target != null) {
        val sheetState = rememberModalBottomSheetState()
        val editing = (target as? CategoryFormTarget.Edit)?.category
        var name by remember(target) { mutableStateOf(editing?.name ?: "") }

        ModalBottomSheet(onDismissRequest = { formTarget = null }, sheetState = sheetState) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                FormTopBar(
                    title = if (editing == null) "New category" else "Edit category",
                    onClose = { formTarget = null }
                )
                PosTextField(value = name, onValueChange = { name = it }, label = "Category name", modifier = Modifier.fillMaxWidth())

                if (editing != null) {
                    Text(
                        "${productCounts[editing.id] ?: 0} products are in this category",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedInk
                    )
                }

                if (formState is FormState.Error) {
                    Text(formState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                if (editing != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { formTarget = null; deleteTarget = editing },
                            modifier = Modifier.weight(1f)
                        ) { Text("Delete", color = edu.final_year.webmmobile.ui.theme.ErrorRed) }
                        PosPrimaryButton(
                            text = "Save",
                            onClick = {
                                viewModel.updateCategory(editing.id, name.trim())
                                pendingAction = true
                            },
                            enabled = name.isNotBlank() && formState !is FormState.Loading,
                            loading = formState is FormState.Loading,
                            showArrow = false,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    PosPrimaryButton(
                        text = "Create category",
                        onClick = {
                            viewModel.createCategory(name.trim())
                            pendingAction = true
                        },
                        enabled = name.isNotBlank() && formState !is FormState.Loading,
                        loading = formState is FormState.Loading,
                        showArrow = false
                    )
                }
            }
        }
    }

    val toDelete = deleteTarget
    if (toDelete != null) {
        val count = productCounts[toDelete.id] ?: 0
        val otherCategories = state.categories.filter { it.id != toDelete.id }
        var reassignTo by remember(toDelete.id) { mutableStateOf<CategoryResponse?>(null) }
        var menuExpanded by remember(toDelete.id) { mutableStateOf(false) }

        ConfirmDeleteDialog(
            title = "Delete \"${toDelete.name}\"?",
            message = if (count > 0) {
                val verb = if (count == 1) "uses" else "use"
                "$count product${if (count == 1) "" else "s"} $verb this category. Choose where they go — they won't be deleted."
            } else {
                "This category has no products."
            },
            onDismiss = { deleteTarget = null },
            onConfirm = {
                viewModel.deleteCategory(toDelete.id, reassignTo?.id)
                pendingAction = true
            },
            confirmEnabled = (count == 0 || reassignTo != null) && formState !is FormState.Loading,
            confirmText = if (formState is FormState.Loading) "Deleting…" else "Delete"
        ) {
            if (count > 0) {
                if (otherCategories.isEmpty()) {
                    Text(
                        "Create another category first so these products have somewhere to go.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                } else {
                    ExposedDropdownMenuBox(expanded = menuExpanded, onExpandedChange = { menuExpanded = it }) {
                        OutlinedTextField(
                            value = reassignTo?.name ?: "",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Move products to") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = menuExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                            otherCategories.forEach { category ->
                                DropdownMenuItem(
                                    text = { Text(category.name) },
                                    onClick = { reassignTo = category; menuExpanded = false }
                                )
                            }
                        }
                    }
                }
            }
            if (formState is FormState.Error) {
                Text(formState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
