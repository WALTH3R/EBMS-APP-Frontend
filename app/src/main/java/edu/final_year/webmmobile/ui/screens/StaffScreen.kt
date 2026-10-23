package edu.final_year.webmmobile.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import edu.final_year.webmmobile.data.remote.dto.StaffRequest
import edu.final_year.webmmobile.data.remote.dto.StaffResponse
import edu.final_year.webmmobile.data.remote.dto.StaffRole
import edu.final_year.webmmobile.ui.components.ConfirmDeleteDialog
import edu.final_year.webmmobile.ui.components.EntityListHeader
import edu.final_year.webmmobile.ui.components.EntityRow
import edu.final_year.webmmobile.ui.components.FormTopBar
import edu.final_year.webmmobile.ui.components.NewEntityFab
import edu.final_year.webmmobile.ui.components.PinInput
import edu.final_year.webmmobile.ui.components.PosPrimaryButton
import edu.final_year.webmmobile.ui.components.PosTextField
import edu.final_year.webmmobile.ui.components.RoleBadge
import edu.final_year.webmmobile.ui.components.entityEmptyState
import edu.final_year.webmmobile.ui.inventory.FormState
import edu.final_year.webmmobile.ui.staff.StaffViewModel
import edu.final_year.webmmobile.ui.theme.BrandGreen
import edu.final_year.webmmobile.ui.theme.BrandGreenDark
import edu.final_year.webmmobile.ui.theme.ErrorRed
import edu.final_year.webmmobile.ui.theme.Ink
import edu.final_year.webmmobile.ui.theme.LineMedium
import edu.final_year.webmmobile.ui.theme.MintChip
import edu.final_year.webmmobile.ui.theme.MintIconBg
import edu.final_year.webmmobile.ui.theme.MintSelectedBg
import edu.final_year.webmmobile.ui.theme.MutedInk

private sealed class StaffFormTarget {
    data object New : StaffFormTarget()
    data class Edit(val staff: StaffResponse) : StaffFormTarget()
}

private fun roleBadgeColors(role: StaffRole): Pair<Color, Color> = when (role) {
    StaffRole.ADMIN -> BrandGreen to Color.White
    StaffRole.MANAGER -> MintIconBg to BrandGreenDark
    StaffRole.CASHIER -> MintChip to Ink
}

private fun roleDescription(role: StaffRole): String = when (role) {
    StaffRole.CASHIER -> "Makes sales and prints receipts"
    StaffRole.MANAGER -> "Also edits products, prices and clients"
    StaffRole.ADMIN -> "Full access, incl. users, taxes and OBR"
}

@Composable
fun StaffScreen(
    viewModel: StaffViewModel,
    storeName: String,
    onBack: () -> Unit
) {
    val state = viewModel.uiState
    val formState = viewModel.formState

    var formTarget by remember { mutableStateOf<StaffFormTarget?>(null) }
    var deleteTarget by remember { mutableStateOf<StaffResponse?>(null) }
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

    val target = formTarget
    if (target != null) {
        StaffFormScreen(
            editing = (target as? StaffFormTarget.Edit)?.staff,
            formState = formState,
            onClose = { formTarget = null },
            onDelete = { formTarget = null; deleteTarget = (target as? StaffFormTarget.Edit)?.staff },
            onSubmit = { request, editingId ->
                if (editingId == null) viewModel.createStaff(request) else viewModel.updateStaff(editingId, request)
                pendingAction = true
            }
        )
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().background(edu.final_year.webmmobile.ui.theme.MintSurface)) {
            EntityListHeader(
                title = "Users",
                subtitle = "People who can use the till · $storeName",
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
                    if (state.staff.isEmpty()) {
                        entityEmptyState("No users yet.")
                    }
                    items(state.staff, key = { it.id }) { member ->
                        val role = runCatching { StaffRole.valueOf(member.role) }.getOrDefault(StaffRole.CASHIER)
                        val (bg, fg) = roleBadgeColors(role)
                        EntityRow(
                            leadingLabel = initialsOf(member.fullName),
                            title = member.fullName,
                            subtitle = roleDescription(role),
                            onClick = { formTarget = StaffFormTarget.Edit(member) },
                            trailing = {
                                RoleBadge(role.name.lowercase().replaceFirstChar { it.uppercase() }, background = bg, contentColor = fg)
                            }
                        )
                    }
                }
            }
        }

        NewEntityFab(
            text = "New user",
            onClick = { formTarget = StaffFormTarget.New },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
        )
    }

    val toDelete = deleteTarget
    if (toDelete != null) {
        ConfirmDeleteDialog(
            title = "Remove \"${toDelete.fullName}\"?",
            message = "They won't be able to sign in to the till anymore.",
            onDismiss = { deleteTarget = null },
            onConfirm = { viewModel.deleteStaff(toDelete.id); pendingAction = true },
            confirmText = if (formState is FormState.Loading) "Removing…" else "Remove user",
            confirmEnabled = formState !is FormState.Loading
        ) {
            if (formState is FormState.Error) {
                Text(formState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

private fun initialsOf(name: String): String =
    name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }
        .ifBlank { "?" }

@Composable
private fun RoleOption(role: StaffRole, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(if (selected) MintSelectedBg else Color.White, RoundedCornerShape(14.dp))
            .border(if (selected) 2.dp else 1.5.dp, if (selected) BrandGreen else LineMedium, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column {
            Text(role.name.lowercase().replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.titleMedium)
            Text(roleDescription(role), style = MaterialTheme.typography.bodySmall, color = MutedInk)
        }
    }
}

@Composable
private fun StaffFormScreen(
    editing: StaffResponse?,
    formState: FormState,
    onClose: () -> Unit,
    onDelete: () -> Unit,
    onSubmit: (StaffRequest, String?) -> Unit
) {
    var fullName by remember { mutableStateOf(editing?.fullName ?: "") }
    var pin by remember { mutableStateOf("") }
    var selectedRole by remember {
        mutableStateOf(editing?.let { runCatching { StaffRole.valueOf(it.role) }.getOrNull() } ?: StaffRole.CASHIER)
    }

    val canSubmit = fullName.isNotBlank() && pin.length == 4 && formState !is FormState.Loading

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            FormTopBar(title = if (editing == null) "New user" else "Edit user", onClose = onClose)

            PosTextField(value = fullName, onValueChange = { fullName = it }, label = "Full name", modifier = Modifier.fillMaxWidth())

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("4-digit PIN", style = MaterialTheme.typography.labelMedium)
                PinInput(pin = pin, onPinChange = { pin = it })
                Text(
                    "They'll use this PIN to unlock the till.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedInk
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("User type", style = MaterialTheme.typography.labelMedium)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StaffRole.entries.forEach { role ->
                        RoleOption(role = role, selected = selectedRole == role, onClick = { selectedRole = role })
                    }
                }
            }

            if (formState is FormState.Error) {
                Text(formState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            if (editing != null) {
                OutlinedButton(onClick = onDelete, modifier = Modifier.fillMaxWidth()) {
                    Text("Remove user", color = ErrorRed)
                }
            }
        }

        HorizontalDivider()
        Column(modifier = Modifier.padding(20.dp)) {
            PosPrimaryButton(
                text = if (editing == null) "Save user" else "Save changes",
                onClick = {
                    onSubmit(StaffRequest(fullName = fullName.trim(), pin = pin, role = selectedRole.name), editing?.id)
                },
                enabled = canSubmit,
                loading = formState is FormState.Loading,
                showArrow = false
            )
        }
    }
}
