package edu.final_year.webmmobile.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import edu.final_year.webmmobile.data.remote.dto.StaffRole
import edu.final_year.webmmobile.data.remote.dto.StoreResponse
import edu.final_year.webmmobile.data.remote.dto.hasFiscalDetails
import edu.final_year.webmmobile.ui.auth.AuthViewModel
import edu.final_year.webmmobile.ui.sale.SaleViewModel
import edu.final_year.webmmobile.ui.util.formatMoney
import edu.final_year.webmmobile.ui.theme.BrandGreen
import edu.final_year.webmmobile.ui.theme.ErrorBg
import edu.final_year.webmmobile.ui.theme.ErrorRed
import edu.final_year.webmmobile.ui.theme.ErrorRedDark
import edu.final_year.webmmobile.ui.theme.MintIconBg
import edu.final_year.webmmobile.ui.theme.MintSelectedBorder
import edu.final_year.webmmobile.ui.theme.MintSurface
import edu.final_year.webmmobile.ui.theme.MutedInk
import edu.final_year.webmmobile.ui.theme.TintOnMint
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

private data class DashboardTile(
    val title: String,
    val icon: ImageVector,
    val enabled: Boolean,
    val onClick: () -> Unit = {}
)

@Composable
fun StoreDashboardScreen(
    storeName: String,
    store: StoreResponse?,
    activeStaffName: String,
    activeRole: StaffRole,
    authViewModel: AuthViewModel,
    saleViewModel: SaleViewModel,
    onLoggedOut: () -> Unit,
    onSwitchUser: () -> Unit,
    onManageCategories: () -> Unit,
    onManageProducts: () -> Unit,
    onManageClients: () -> Unit,
    onManageSuppliers: () -> Unit,
    onManageStaff: () -> Unit,
    onMakeSale: () -> Unit,
    onViewReceipts: () -> Unit,
    onViewProFormas: () -> Unit,
    onViewStockMovements: () -> Unit,
    onViewPurchases: () -> Unit,
    onViewAuditLogs: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenFiscalDetails: () -> Unit
) {
    LaunchedEffect(Unit) { saleViewModel.loadSales() }

    val todaysSales = remember(saleViewModel.uiState.sales) {
        saleViewModel.uiState.sales.filter { isToday(it.createdAt) }
    }
    val todaysTotal = todaysSales.sumOf { it.totalAmount }
    val todaysCount = todaysSales.size

    val tiles = buildList {
        if (activeRole != StaffRole.CASHIER) {
            add(DashboardTile("Products", Icons.Filled.Inventory2, enabled = true, onClick = onManageProducts))
            add(DashboardTile("Categories", Icons.Filled.GridView, enabled = true, onClick = onManageCategories))
            add(DashboardTile("Clients", Icons.Filled.Groups, enabled = true, onClick = onManageClients))
            add(DashboardTile("Suppliers", Icons.Filled.Storefront, enabled = true, onClick = onManageSuppliers))
        }
        add(DashboardTile("Receipts", Icons.AutoMirrored.Filled.ReceiptLong, enabled = true, onClick = onViewReceipts))
        add(DashboardTile("Pro Formas", Icons.Filled.Description, enabled = true, onClick = onViewProFormas))
        if (activeRole != StaffRole.CASHIER) {
            add(DashboardTile("Stock Movements", Icons.Filled.SwapVert, enabled = true, onClick = onViewStockMovements))
            add(DashboardTile("Purchases", Icons.Filled.LocalShipping, enabled = true, onClick = onViewPurchases))
        }
        if (activeRole == StaffRole.ADMIN) {
            add(DashboardTile("Reports", Icons.Filled.BarChart, enabled = true, onClick = onViewAuditLogs))
            add(DashboardTile("Users", Icons.Filled.Badge, enabled = true, onClick = onManageStaff))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MintSurface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(BrandGreen, RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                .padding(start = 20.dp, end = 20.dp, top = 36.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Store", style = MaterialTheme.typography.bodySmall, color = TintOnMint)
                    Text(storeName, style = MaterialTheme.typography.headlineSmall, color = Color.White)
                }
                Row(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .border(2.dp, Color.White, CircleShape)
                        .clickable { authViewModel.logout(onLoggedOut) },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        storeName.firstOrNull()?.uppercase() ?: "S",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "$activeStaffName · ${activeRole.name.lowercase().replaceFirstChar { it.uppercase() }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TintOnMint
                )
                Text(
                    "Switch user",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    modifier = Modifier.clickable(onClick = onSwitchUser)
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Today's sales", style = MaterialTheme.typography.bodySmall, color = TintOnMint)
                    Text(
                        formatMoney(todaysTotal, saleViewModel.uiState.storeCurrency),
                        style = MaterialTheme.typography.headlineLarge,
                        color = Color.White
                    )
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Sales", style = MaterialTheme.typography.bodySmall, color = TintOnMint)
                    Text(todaysCount.toString(), style = MaterialTheme.typography.headlineLarge, color = Color.White)
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (activeRole == StaffRole.ADMIN && store != null && !store.hasFiscalDetails()) {
                item(span = { GridItemSpan(2) }) {
                    NotFiscallyRegisteredBanner(onClick = onOpenFiscalDetails)
                }
            }
            item(span = { GridItemSpan(2) }) {
                MakeSaleTile(onClick = onMakeSale)
            }
            items(tiles) { tile ->
                GridTile(tile)
            }
            if (activeRole == StaffRole.ADMIN) {
                item(span = { GridItemSpan(2) }) {
                    SettingsTile(onClick = onOpenSettings)
                }
            }
        }
    }
}

@Composable
private fun NotFiscallyRegisteredBanner(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(ErrorBg, RoundedCornerShape(16.dp))
            .border(1.5.dp, ErrorRed, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(Icons.Filled.Warning, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(22.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Not yet fiscally registered", style = MaterialTheme.typography.titleMedium, color = ErrorRedDark)
            Text("Receipts won't submit to OBR. Tap to add your Taxpayer Info.", style = MaterialTheme.typography.bodySmall, color = ErrorRed)
        }
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = ErrorRed)
    }
}

@Composable
private fun MakeSaleTile(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White, RoundedCornerShape(20.dp))
            .border(2.dp, MintSelectedBorder, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier
                .size(52.dp)
                .background(BrandGreen.copy(alpha = 0.4f), RoundedCornerShape(16.dp)),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Filled.ShoppingCart,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(26.dp)
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Make a sale", style = MaterialTheme.typography.titleLarge, color = MutedInk)
            Text("Start a new sale", style = MaterialTheme.typography.bodySmall, color = MutedInk)
        }
    }
}

@Composable
private fun GridTile(tile: DashboardTile) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(104.dp)
            .background(Color.White, RoundedCornerShape(20.dp))
            .then(
                if (tile.enabled) Modifier.clickable(onClick = tile.onClick)
                else Modifier
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier
                .size(44.dp)
                .background(if (tile.enabled) MintIconBg else MintSurface, RoundedCornerShape(12.dp)),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                tile.icon,
                contentDescription = null,
                tint = if (tile.enabled) BrandGreen else MutedInk.copy(alpha = 0.5f),
                modifier = Modifier.size(22.dp)
            )
        }
        Column {
            Text(
                tile.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (tile.enabled) Color.Black.copy(alpha = 0.87f) else MutedInk.copy(alpha = 0.6f)
            )
            if (!tile.enabled) {
                Text("Coming soon", style = MaterialTheme.typography.bodySmall, color = MutedInk.copy(alpha = 0.6f))
            }
        }
    }
}

@Composable
private fun SettingsTile(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .background(Color.White, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier
                .size(40.dp)
                .background(MintIconBg, RoundedCornerShape(12.dp)),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Filled.Settings,
                contentDescription = null,
                tint = BrandGreen,
                modifier = Modifier.size(20.dp)
            )
        }
        Text("Settings", style = MaterialTheme.typography.titleMedium)
    }
}

private fun isToday(rawIso: String): Boolean = try {
    Instant.parse(rawIso).atZone(ZoneId.systemDefault()).toLocalDate() == LocalDate.now()
} catch (e: Exception) {
    false
}
