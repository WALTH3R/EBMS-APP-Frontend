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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import edu.final_year.webmmobile.data.remote.dto.AuditAction
import edu.final_year.webmmobile.data.remote.dto.AuditLogResponse
import edu.final_year.webmmobile.data.remote.dto.label
import edu.final_year.webmmobile.ui.auditlog.AuditLogViewModel
import edu.final_year.webmmobile.ui.components.EntityListHeader
import edu.final_year.webmmobile.ui.components.RoleBadge
import edu.final_year.webmmobile.ui.components.entityEmptyState
import edu.final_year.webmmobile.ui.theme.BrandGreenDark
import edu.final_year.webmmobile.ui.theme.ErrorBg
import edu.final_year.webmmobile.ui.theme.ErrorRedDark
import edu.final_year.webmmobile.ui.theme.LineSoft
import edu.final_year.webmmobile.ui.theme.MintSurface
import edu.final_year.webmmobile.ui.theme.MutedInk
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun AuditLogsScreen(
    viewModel: AuditLogViewModel,
    onBack: () -> Unit
) {
    val state = viewModel.uiState

    LaunchedEffect(Unit) { viewModel.loadAuditLogs() }

    Column(modifier = Modifier.fillMaxSize().background(MintSurface)) {
        EntityListHeader(
            title = "Reports",
            subtitle = "${state.entries.size} activity ${if (state.entries.size == 1) "entry" else "entries"}",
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
                if (state.entries.isEmpty()) {
                    entityEmptyState("No activity recorded yet.")
                }
                items(state.entries, key = { it.id }) { entry ->
                    AuditLogCard(entry)
                }
                if (state.canLoadMore) {
                    item {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            OutlinedButton(onClick = { viewModel.loadMore() }, enabled = !state.isLoadingMore) {
                                Text(if (state.isLoadingMore) "Loading…" else "Load more")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuditLogCard(entry: AuditLogResponse) {
    val (badgeBg, badgeFg) = colorsFor(entry.action)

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
            Text(entry.action.label, style = MaterialTheme.typography.titleMedium)
            RoleBadge(text = entry.actorEmail, background = badgeBg, contentColor = badgeFg)
        }
        if (!entry.description.isNullOrBlank()) {
            Text(entry.description, style = MaterialTheme.typography.bodyMedium, color = MutedInk)
        }
        HorizontalDivider(color = LineSoft)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(formatLogDate(entry.createdAt), style = MaterialTheme.typography.bodySmall, color = MutedInk)
            if (entry.ipAddress != null) {
                Text(entry.ipAddress, style = MaterialTheme.typography.bodySmall, color = MutedInk)
            }
        }
    }
}

private fun colorsFor(action: AuditAction): Pair<Color, Color> = when {
    action.name.startsWith("LOGIN_FAILED") || action.name.contains("DELETED") || action.name.contains("CANCELLED") ->
        ErrorBg to ErrorRedDark
    else -> MintSurface to BrandGreenDark
}

private fun formatLogDate(raw: String): String = try {
    Instant.parse(raw)
        .atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm"))
} catch (e: Exception) {
    raw
}
