package edu.final_year.webmmobile.ui.screens

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import edu.final_year.webmmobile.ui.sale.ReceiptViewerState
import edu.final_year.webmmobile.ui.sale.saveReceiptToDownloads
import edu.final_year.webmmobile.ui.theme.BrandGreen
import edu.final_year.webmmobile.ui.theme.LineMedium
import edu.final_year.webmmobile.ui.theme.MintSurface
import kotlinx.coroutines.launch

@Composable
fun ReceiptViewerScreen(
    state: ReceiptViewerState,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    Column(modifier = Modifier.fillMaxSize().background(MintSurface)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(BrandGreen)
                .padding(horizontal = 8.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(onClick = onClose) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Text("Receipt", style = MaterialTheme.typography.headlineSmall, color = Color.White)
            }
            if (state is ReceiptViewerState.Loaded) {
                IconButton(onClick = {
                    scope.launch {
                        val result = saveReceiptToDownloads(context, state.file, "receipt-${state.saleId}.pdf")
                        val message = result.fold(
                            onSuccess = { outcome -> "saved".takeIf { it == outcome }?.let { "Saved to Downloads" } },
                            onFailure = { "Could not save the receipt" }
                        )
                        if (message != null) Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                    }
                }) {
                    Icon(Icons.Filled.Download, contentDescription = "Download", tint = Color.White)
                }
            }
        }

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            when (state) {
                is ReceiptViewerState.Loaded -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(state.pages) { page ->
                        Image(
                            bitmap = page.asImageBitmap(),
                            contentDescription = "Receipt page",
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(page.width.toFloat() / page.height.toFloat())
                                .background(Color.White)
                                .border(1.dp, LineMedium)
                        )
                    }
                }
                is ReceiptViewerState.Error -> Text(
                    state.message,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(24.dp)
                )
                ReceiptViewerState.Idle, ReceiptViewerState.Loading -> CircularProgressIndicator()
            }
        }
    }
}
