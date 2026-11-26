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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import edu.final_year.webmmobile.data.remote.dto.PurchaseResponse
import edu.final_year.webmmobile.data.remote.dto.label
import edu.final_year.webmmobile.data.remote.dto.supplierDisplayName
import edu.final_year.webmmobile.ui.components.EntityListHeader
import edu.final_year.webmmobile.ui.components.NewEntityFab
import edu.final_year.webmmobile.ui.components.RoleBadge
import edu.final_year.webmmobile.ui.components.entityEmptyState
import edu.final_year.webmmobile.ui.purchase.PurchaseViewModel
import edu.final_year.webmmobile.ui.theme.BrandGreenDark
import edu.final_year.webmmobile.ui.theme.LineSoft
import edu.final_year.webmmobile.ui.theme.MintIconBg
import edu.final_year.webmmobile.ui.theme.MintSurface
import edu.final_year.webmmobile.ui.theme.MutedInk
import edu.final_year.webmmobile.ui.util.formatMoney
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun PurchasesScreen(
    viewModel: PurchaseViewModel,
    onBack: () -> Unit,
    onCreateNew: () -> Unit
) {
    val state = viewModel.uiState

    LaunchedEffect(Unit) { viewModel.loadPurchases() }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().background(MintSurface)) {
            EntityListHeader(
                title = "Purchases",
                subtitle = "${state.purchases.size} purchases",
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
                    if (state.purchases.isEmpty()) {
                        entityEmptyState("No purchases yet.")
                    }
                    items(state.purchases, key = { it.id }) { purchase ->
                        PurchaseCard(purchase, state.storeCurrency)
                    }
                }
            }
        }

        NewEntityFab(
            text = "New purchase",
            onClick = onCreateNew,
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
        )
    }
}

@Composable
private fun PurchaseCard(purchase: PurchaseResponse, currency: String) {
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
                Text(purchase.supplierDisplayName(), style = MaterialTheme.typography.titleMedium)
                Text(
                    "${purchase.items.size} item${if (purchase.items.size == 1) "" else "s"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedInk
                )
            }
            Text(
                formatMoney(purchase.subtotal, currency),
                style = MaterialTheme.typography.titleMedium,
                color = BrandGreenDark
            )
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RoleBadge(text = "Entrée", background = MintIconBg, contentColor = BrandGreenDark)
            RoleBadge(text = purchase.movementType.label, background = MintSurface, contentColor = MutedInk)
        }
        HorizontalDivider(color = LineSoft)
        Text(formatPurchaseDate(purchase.purchaseDate), style = MaterialTheme.typography.bodySmall, color = MutedInk)
        if (!purchase.invoiceRef.isNullOrBlank()) {
            Text("Invoice: ${purchase.invoiceRef}", style = MaterialTheme.typography.bodySmall, color = MutedInk)
        }
        if (!purchase.notes.isNullOrBlank()) {
            Text(purchase.notes, style = MaterialTheme.typography.bodySmall, color = MutedInk)
        }
    }
}

private fun formatPurchaseDate(raw: String): String = try {
    Instant.parse(raw)
        .atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm"))
} catch (e: Exception) {
    raw
}
