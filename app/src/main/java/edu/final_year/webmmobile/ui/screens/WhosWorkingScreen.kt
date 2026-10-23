package edu.final_year.webmmobile.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import edu.final_year.webmmobile.data.remote.dto.StaffResponse
import edu.final_year.webmmobile.data.remote.dto.StaffRole
import edu.final_year.webmmobile.ui.components.EntityListHeader
import edu.final_year.webmmobile.ui.components.EntityRow
import edu.final_year.webmmobile.ui.components.ErrorBanner
import edu.final_year.webmmobile.ui.components.PinInput
import edu.final_year.webmmobile.ui.components.PosPrimaryButton
import edu.final_year.webmmobile.ui.components.RoleBadge
import edu.final_year.webmmobile.ui.components.entityEmptyState
import edu.final_year.webmmobile.ui.session.ActiveStaff
import edu.final_year.webmmobile.ui.session.StaffSessionViewModel
import edu.final_year.webmmobile.ui.staff.WhosWorkingViewModel
import edu.final_year.webmmobile.ui.theme.BrandGreen
import edu.final_year.webmmobile.ui.theme.BrandGreenDark
import edu.final_year.webmmobile.ui.theme.Ink
import edu.final_year.webmmobile.ui.theme.MintChip
import edu.final_year.webmmobile.ui.theme.MintIconBg
import edu.final_year.webmmobile.ui.theme.MintSurface
import edu.final_year.webmmobile.ui.theme.MutedInk

private fun roleBadgeColors(role: StaffRole): Pair<Color, Color> = when (role) {
    StaffRole.ADMIN -> BrandGreen to Color.White
    StaffRole.MANAGER -> MintIconBg to BrandGreenDark
    StaffRole.CASHIER -> MintChip to Ink
}

private fun initialsOf(name: String): String =
    name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }
        .ifBlank { "?" }

@Composable
fun WhosWorkingScreen(
    viewModel: WhosWorkingViewModel,
    storeName: String,
    onPicked: (ActiveStaff) -> Unit
) {
    val state = viewModel.uiState
    var selectedStaff by remember { mutableStateOf<StaffResponse?>(null) }
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(pin, selectedStaff) {
        val staff = selectedStaff
        if (staff != null && pin.length == 4) {
            viewModel.verifyPin(staff.id, pin) { success ->
                if (success) {
                    val role = runCatching { StaffRole.valueOf(staff.role) }.getOrDefault(StaffRole.CASHIER)
                    onPicked(ActiveStaff(staff.id, staff.fullName, role))
                } else {
                    error = "Wrong PIN. Try again."
                    pin = ""
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MintSurface)) {
        EntityListHeader(
            title = "Who's working?",
            subtitle = storeName,
            onBack = { if (selectedStaff != null) { selectedStaff = null; pin = ""; error = null } }
        )

        val staff = selectedStaff
        if (staff != null) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(staff.fullName, style = MaterialTheme.typography.headlineSmall)
                    Text("Enter your 4-digit PIN", style = MaterialTheme.typography.bodyMedium, color = MutedInk)
                }
                PinInput(pin = pin, onPinChange = { pin = it; error = null })
                error?.let { ErrorBanner(title = "Couldn't unlock", message = it) }
                Text(
                    "Use a different user",
                    style = MaterialTheme.typography.labelLarge,
                    color = BrandGreen,
                    modifier = Modifier.clickable { selectedStaff = null; pin = ""; error = null }
                )
            }
        } else {
            when {
                state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                state.errorMessage != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(state.errorMessage, color = MaterialTheme.colorScheme.error)
                }
                else -> LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (state.staff.isEmpty()) {
                        entityEmptyState("No users yet — continue as Owner to add some.")
                    }
                    items(state.staff, key = { it.id }) { member ->
                        val role = runCatching { StaffRole.valueOf(member.role) }.getOrDefault(StaffRole.CASHIER)
                        val (bg, fg) = roleBadgeColors(role)
                        EntityRow(
                            leadingLabel = initialsOf(member.fullName),
                            title = member.fullName,
                            subtitle = "Tap to unlock with PIN",
                            onClick = { selectedStaff = member; pin = ""; error = null },
                            trailing = {
                                RoleBadge(role.name.lowercase().replaceFirstChar { it.uppercase() }, background = bg, contentColor = fg)
                            }
                        )
                    }
                }
            }

            Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
                PosPrimaryButton(
                    text = "Continue as Owner",
                    onClick = { onPicked(StaffSessionViewModel.owner()) },
                    showArrow = false
                )
            }
        }
    }
}
