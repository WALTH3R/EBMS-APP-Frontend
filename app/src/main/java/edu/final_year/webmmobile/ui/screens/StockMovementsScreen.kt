package edu.final_year.webmmobile.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import edu.final_year.webmmobile.data.remote.dto.StockMovementResponse
import edu.final_year.webmmobile.data.remote.dto.isEntry
import edu.final_year.webmmobile.data.remote.dto.label
import edu.final_year.webmmobile.ui.components.EntityListHeader
import edu.final_year.webmmobile.ui.components.NewEntityFab
import edu.final_year.webmmobile.ui.components.RoleBadge
import edu.final_year.webmmobile.ui.components.entityEmptyState
import edu.final_year.webmmobile.ui.stockmovement.StockMovementViewModel
import edu.final_year.webmmobile.ui.theme.BrandGreen
import edu.final_year.webmmobile.ui.theme.BrandGreenDark
import edu.final_year.webmmobile.ui.theme.ErrorBg
import edu.final_year.webmmobile.ui.theme.ErrorRedDark
import edu.final_year.webmmobile.ui.theme.LineSoft
import edu.final_year.webmmobile.ui.theme.MintIconBg
import edu.final_year.webmmobile.ui.theme.MintSurface
import edu.final_year.webmmobile.ui.theme.MutedInk
import edu.final_year.webmmobile.ui.util.formatAmount
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun StockMovementsScreen(
    viewModel: StockMovementViewModel,
    onBack: () -> Unit,
    onCreateNew: () -> Unit
) {
    val state = viewModel.uiState

    LaunchedEffect(Unit) { viewModel.loadMovements() }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().background(MintSurface)) {
            EntityListHeader(
                title = "Stock Movements",
                subtitle = "${state.movements.size} reported to OBR",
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
                    if (state.movements.isEmpty()) {
                        entityEmptyState("No stock movements yet.")
                    }
                    items(state.movements, key = { it.id }) { movement ->
                        StockMovementCard(movement)
                    }
                }
            }
        }

        NewEntityFab(
            text = "New movement",
            onClick = onCreateNew,
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
        )
    }
}

@Composable
private fun StockMovementCard(movement: StockMovementResponse) {
    val entry = movement.movementType.isEntry
    val directionLabel = if (entry) "Entrée" else "Sortie"
    val directionBg = if (entry) MintIconBg else ErrorBg
    val directionFg = if (entry) BrandGreenDark else ErrorRedDark

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Column {
                Text(movement.itemDesignation, style = MaterialTheme.typography.titleMedium)
                Text("Code: ${movement.itemCode}", style = MaterialTheme.typography.bodySmall, color = MutedInk)
            }
            Text(
                "${if (entry) "+" else "-"}${formatAmount(movement.itemQuantity, "")} ${movement.itemMeasurementUnit}",
                style = MaterialTheme.typography.titleMedium,
                color = directionFg
            )
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RoleBadge(text = directionLabel, background = directionBg, contentColor = directionFg)
            RoleBadge(text = movement.movementType.label, background = MintSurface, contentColor = MutedInk)
            if (movement.importer) {
                RoleBadge(text = "Importateur", background = MintSurface, contentColor = MutedInk)
            }
        }
        HorizontalDivider8()
        Text(formatMovementDate(movement.movementDate), style = MaterialTheme.typography.bodySmall, color = MutedInk)
        if (!movement.movementDescription.isNullOrBlank()) {
            Text(movement.movementDescription, style = MaterialTheme.typography.bodySmall, color = MutedInk)
        }
    }
}

@Composable
private fun HorizontalDivider8() {
    androidx.compose.material3.HorizontalDivider(color = LineSoft)
}

private fun formatMovementDate(raw: String): String = try {
    Instant.parse(raw)
        .atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm"))
} catch (e: Exception) {
    raw
}
