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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.clip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import edu.final_year.webmmobile.data.remote.dto.SupplierRequest
import edu.final_year.webmmobile.data.remote.dto.SupplierResponse
import edu.final_year.webmmobile.data.remote.dto.displayName
import edu.final_year.webmmobile.ui.supplier.SupplierViewModel
import edu.final_year.webmmobile.ui.supplier.SupplierTinCheckState
import edu.final_year.webmmobile.ui.components.ConfirmDeleteDialog
import edu.final_year.webmmobile.ui.components.EntityListHeader
import edu.final_year.webmmobile.ui.components.EntityRow
import edu.final_year.webmmobile.ui.components.FormTopBar
import edu.final_year.webmmobile.ui.components.NewEntityFab
import edu.final_year.webmmobile.ui.components.PosPrimaryButton
import edu.final_year.webmmobile.ui.components.PosTextField
import edu.final_year.webmmobile.ui.components.RoleBadge
import edu.final_year.webmmobile.ui.components.SearchField
import edu.final_year.webmmobile.ui.components.entityEmptyState
import edu.final_year.webmmobile.ui.inventory.FormState
import edu.final_year.webmmobile.ui.theme.BrandGreenDark
import edu.final_year.webmmobile.ui.theme.ErrorRed
import edu.final_year.webmmobile.ui.theme.LineMedium
import edu.final_year.webmmobile.ui.theme.MintIconBg
import edu.final_year.webmmobile.ui.theme.MutedInk
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import java.time.Instant

private sealed class SupplierFormTarget {
    data object New : SupplierFormTarget()
    data class Edit(val supplier: SupplierResponse) : SupplierFormTarget()
}

private fun initialsOf(name: String): String =
    name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }
        .ifBlank { "?" }

private fun parseInstantOrNull(value: String): Instant? = runCatching { Instant.parse(value) }.getOrNull()

@Composable
fun SuppliersScreen(
    viewModel: SupplierViewModel,
    onBack: () -> Unit
) {
    val state = viewModel.uiState
    val formState = viewModel.formState

    var query by remember { mutableStateOf("") }
    var formTarget by remember { mutableStateOf<SupplierFormTarget?>(null) }
    var deleteTarget by remember { mutableStateOf<SupplierResponse?>(null) }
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

    val filtered = remember(state.suppliers, query) {
        state.suppliers.filter {
            query.isBlank() ||
                it.displayName().contains(query, ignoreCase = true) ||
                it.phone?.contains(query, ignoreCase = true) == true ||
                it.email?.contains(query, ignoreCase = true) == true ||
                it.nif?.contains(query, ignoreCase = true) == true
        }
    }

    val recentSuppliers = remember(state.suppliers) {
        state.suppliers.sortedByDescending { parseInstantOrNull(it.createdAt) }.take(10)
    }

    val target = formTarget
    if (target != null) {
        LaunchedEffect(target) { viewModel.resetTinCheck() }
        SupplierFormScreen(
            editing = (target as? SupplierFormTarget.Edit)?.supplier,
            formState = formState,
            tinCheckState = viewModel.tinCheckState,
            onCheckNif = viewModel::checkTin,
            onClose = { formTarget = null },
            onDelete = { formTarget = null; deleteTarget = (target as? SupplierFormTarget.Edit)?.supplier },
            onCreate = { request -> viewModel.createSupplier(request); pendingAction = true },
            onUpdate = { supplierId, patch -> viewModel.updateSupplier(supplierId, patch); pendingAction = true }
        )
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().background(edu.final_year.webmmobile.ui.theme.MintSurface)) {
            EntityListHeader(
                title = "Suppliers",
                subtitle = "${state.suppliers.size} suppliers",
                onBack = onBack
            ) {
                SearchField(value = query, onValueChange = { query = it }, placeholder = "Name, phone, email or NIF")
            }

            if (query.isBlank() && recentSuppliers.isNotEmpty()) {
                Column(
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Recent suppliers", style = MaterialTheme.typography.labelMedium, color = MutedInk)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        recentSuppliers.forEach { supplier ->
                            RecentSupplierChip(supplier = supplier, onClick = { formTarget = SupplierFormTarget.Edit(supplier) })
                        }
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
                        entityEmptyState("No suppliers yet.")
                    }
                    items(filtered, key = { it.id }) { supplier ->
                        EntityRow(
                            leadingLabel = initialsOf(supplier.displayName()),
                            title = supplier.displayName(),
                            subtitle = listOfNotNull(supplier.phone, supplier.email).joinToString(" · ").ifBlank {
                                supplier.nif ?: "No contact info"
                            },
                            onClick = { formTarget = SupplierFormTarget.Edit(supplier) },
                            trailing = {
                                if (supplier.verifiedAt != null) {
                                    RoleBadge("Verified", background = MintIconBg, contentColor = BrandGreenDark)
                                }
                            }
                        )
                    }
                }
            }
        }

        NewEntityFab(
            text = "New supplier",
            onClick = { formTarget = SupplierFormTarget.New },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
        )
    }

    val toDelete = deleteTarget
    if (toDelete != null) {
        ConfirmDeleteDialog(
            title = "Delete \"${toDelete.displayName()}\"?",
            message = "This supplier will no longer appear when you record a purchase. Past purchases are kept.",
            onDismiss = { deleteTarget = null },
            onConfirm = { viewModel.deleteSupplier(toDelete.id); pendingAction = true },
            confirmText = if (formState is FormState.Loading) "Deleting…" else "Delete supplier",
            confirmEnabled = formState !is FormState.Loading
        ) {
            if (formState is FormState.Error) {
                Text(formState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun RecentSupplierChip(supplier: SupplierResponse, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .widthIn(min = 76.dp, max = 92.dp)
            .background(androidx.compose.ui.graphics.Color.White, RoundedCornerShape(14.dp))
            .border(1.dp, LineMedium, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier.size(36.dp).clip(CircleShape).background(MintIconBg),
            contentAlignment = Alignment.Center
        ) {
            Text(
                initialsOf(supplier.displayName()),
                style = MaterialTheme.typography.labelMedium,
                color = BrandGreenDark
            )
        }
        Text(
            supplier.displayName(),
            style = MaterialTheme.typography.bodySmall,
            maxLines = 1,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

@Composable
private fun SupplierFormScreen(
    editing: SupplierResponse?,
    formState: FormState,
    tinCheckState: SupplierTinCheckState,
    onCheckNif: (String) -> Unit,
    onClose: () -> Unit,
    onDelete: () -> Unit,
    onCreate: (SupplierRequest) -> Unit,
    onUpdate: (String, JsonObject) -> Unit
) {
    var nif by remember { mutableStateOf(editing?.nif ?: "") }
    var fiscalName by remember { mutableStateOf(editing?.fiscalName ?: "") }
    var verifiedForNif by remember { mutableStateOf(editing?.nif) }
    var phone by remember { mutableStateOf(editing?.phone ?: "") }
    var email by remember { mutableStateOf(editing?.email ?: "") }

    LaunchedEffect(tinCheckState) {
        val resolved = tinCheckState as? SupplierTinCheckState.Resolved
        if (resolved != null && resolved.nif == nif.trim()) {
            fiscalName = resolved.fiscalName
            verifiedForNif = resolved.nif
        }
    }

    val nifBlank = nif.isBlank()
    val fiscalNameVerified = !nifBlank && verifiedForNif == nif.trim()
    val canSubmit = (nif.isNotBlank() || fiscalName.isNotBlank()) &&
        formState !is FormState.Loading && tinCheckState !is SupplierTinCheckState.Loading

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            FormTopBar(title = if (editing == null) "New supplier" else "Edit supplier", onClose = onClose)

            PosTextField(
                value = nif,
                onValueChange = { nif = it },
                label = "NIF (optional)",
                keyboardType = KeyboardType.Number,
                supportingText = "Leave blank for a supplier with a typed name",
                modifier = Modifier.fillMaxWidth()
            )

            if (!nifBlank) {
                OutlinedButton(
                    onClick = { onCheckNif(nif.trim()) },
                    enabled = tinCheckState !is SupplierTinCheckState.Loading
                ) {
                    Text(if (tinCheckState is SupplierTinCheckState.Loading) "Checking…" else "Verify NIF with OBR")
                }
                if (tinCheckState is SupplierTinCheckState.Error) {
                    Text(tinCheckState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }

            PosTextField(
                value = fiscalName,
                onValueChange = { fiscalName = it },
                label = if (nifBlank) "Supplier name" else "Fiscal name (registered with OBR)",
                readOnly = !nifBlank,
                supportingText = when {
                    nifBlank -> null
                    fiscalNameVerified -> "Confirmed by OBR"
                    else -> "Tap \"Verify NIF with OBR\" to resolve the registered name"
                },
                modifier = Modifier.fillMaxWidth()
            )

            PosTextField(
                value = phone,
                onValueChange = { phone = it },
                label = "Phone number",
                keyboardType = KeyboardType.Phone,
                modifier = Modifier.fillMaxWidth()
            )
            PosTextField(
                value = email,
                onValueChange = { email = it },
                label = "Email",
                keyboardType = KeyboardType.Email,
                modifier = Modifier.fillMaxWidth()
            )

            if (formState is FormState.Error) {
                Text(formState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            if (editing != null) {
                OutlinedButton(onClick = onDelete, modifier = Modifier.fillMaxWidth()) {
                    Text("Delete supplier", color = ErrorRed)
                }
            }
        }

        HorizontalDivider()
        Column(modifier = Modifier.padding(20.dp)) {
            PosPrimaryButton(
                text = if (editing == null) "Save supplier" else "Save changes",
                onClick = {
                    val newNif = nif.trim().takeIf { it.isNotBlank() }
                    val newPhone = phone.trim().takeIf { it.isNotBlank() }
                    val newEmail = email.trim().takeIf { it.isNotBlank() }

                    if (editing == null) {
                        onCreate(
                            SupplierRequest(
                                nif = newNif,
                                fiscalName = if (newNif == null) fiscalName.trim().takeIf { it.isNotBlank() } else null,
                                phone = newPhone,
                                email = newEmail
                            )
                        )
                    } else {
                        val patch = buildJsonObject {
                            if (newNif != editing.nif) {
                                put("nif", newNif?.let { JsonPrimitive(it) } ?: JsonNull)
                            }
                            if (newNif == null) {
                                val newFiscalName = fiscalName.trim().takeIf { it.isNotBlank() }
                                if (newFiscalName != editing.fiscalName) {
                                    put("fiscalName", newFiscalName?.let { JsonPrimitive(it) } ?: JsonNull)
                                }
                            }
                            if (newPhone != editing.phone) put("phone", newPhone?.let { JsonPrimitive(it) } ?: JsonNull)
                            if (newEmail != editing.email) put("email", newEmail?.let { JsonPrimitive(it) } ?: JsonNull)
                        }
                        onUpdate(editing.id, patch)
                    }
                },
                enabled = canSubmit,
                loading = formState is FormState.Loading,
                showArrow = false
            )
        }
    }
}
