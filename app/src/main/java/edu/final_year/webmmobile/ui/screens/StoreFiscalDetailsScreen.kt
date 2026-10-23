package edu.final_year.webmmobile.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import edu.final_year.webmmobile.data.remote.dto.TaxpayerType
import edu.final_year.webmmobile.data.remote.dto.UpdateStoreFiscalDetailsRequest
import edu.final_year.webmmobile.ui.components.FiscalRegistrationFields
import edu.final_year.webmmobile.ui.components.FormTopBar
import edu.final_year.webmmobile.ui.components.PosPrimaryButton
import edu.final_year.webmmobile.ui.components.PosTextField
import edu.final_year.webmmobile.ui.store.StoreUiState
import edu.final_year.webmmobile.ui.store.StoreViewModel
import edu.final_year.webmmobile.ui.theme.MintSurface
import edu.final_year.webmmobile.ui.theme.MutedInk

@Composable
fun StoreFiscalDetailsScreen(
    viewModel: StoreViewModel,
    storeId: String,
    onBack: () -> Unit
) {
    val store = viewModel.currentStore
    val state = viewModel.fiscalDetailsState

    var phone by remember { mutableStateOf("") }
    var taxpayerType by remember { mutableStateOf<TaxpayerType?>(null) }
    var tradeNumber by remember { mutableStateOf("") }
    var postalNumber by remember { mutableStateOf("") }
    var fiscalCenter by remember { mutableStateOf("") }
    var activitySector by remember { mutableStateOf("") }
    var legalForm by remember { mutableStateOf("") }
    var addressQuartier by remember { mutableStateOf("") }
    var addressAvenue by remember { mutableStateOf("") }
    var addressRue by remember { mutableStateOf("") }
    var addressNumber by remember { mutableStateOf("") }
    var vatTaxpayer by remember { mutableStateOf(false) }
    var ctTaxpayer by remember { mutableStateOf(false) }
    var tlTaxpayer by remember { mutableStateOf(false) }
    var seeded by remember { mutableStateOf(false) }

    LaunchedEffect(storeId) { viewModel.loadStore(storeId) }

    LaunchedEffect(store) {
        if (store != null && !seeded) {
            phone = store.phone ?: ""
            taxpayerType = store.taxpayerType?.let { runCatching { TaxpayerType.valueOf(it) }.getOrNull() }
            tradeNumber = store.tradeNumber ?: ""
            postalNumber = store.postalNumber ?: ""
            fiscalCenter = store.fiscalCenter ?: ""
            activitySector = store.activitySector ?: ""
            legalForm = store.legalForm ?: ""
            addressQuartier = store.addressQuartier ?: ""
            addressAvenue = store.addressAvenue ?: ""
            addressRue = store.addressRue ?: ""
            addressNumber = store.addressNumber ?: ""
            vatTaxpayer = store.vatTaxpayer ?: false
            ctTaxpayer = store.ctTaxpayer ?: false
            tlTaxpayer = store.tlTaxpayer ?: false
            seeded = true
        }
    }

    LaunchedEffect(state) {
        if (state is StoreUiState.Success) {
            viewModel.resetFiscalDetailsState()
            onBack()
        }
    }

    val canSubmit = phone.isNotBlank() && taxpayerType != null && tradeNumber.isNotBlank() &&
        fiscalCenter.isNotBlank() && activitySector.isNotBlank() && legalForm.isNotBlank() &&
        addressQuartier.isNotBlank() && state !is StoreUiState.Loading

    Column(modifier = Modifier.fillMaxSize().background(MintSurface)) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            FormTopBar(title = "Taxpayer Info", onClose = onBack)
            Text(
                "OBR needs all of this before any sale can be submitted as a fiscal invoice.",
                style = MaterialTheme.typography.bodyMedium,
                color = MutedInk
            )

            PosTextField(
                value = phone,
                onValueChange = { phone = it },
                label = "Phone number",
                keyboardType = KeyboardType.Phone,
                modifier = Modifier.fillMaxWidth()
            )

            FiscalRegistrationFields(
                taxpayerType = taxpayerType,
                onTaxpayerTypeChange = { taxpayerType = it },
                tradeNumber = tradeNumber,
                onTradeNumberChange = { tradeNumber = it },
                postalNumber = postalNumber,
                onPostalNumberChange = { postalNumber = it },
                fiscalCenter = fiscalCenter,
                onFiscalCenterChange = { fiscalCenter = it },
                activitySector = activitySector,
                onActivitySectorChange = { activitySector = it },
                legalForm = legalForm,
                onLegalFormChange = { legalForm = it },
                addressQuartier = addressQuartier,
                onAddressQuartierChange = { addressQuartier = it },
                addressAvenue = addressAvenue,
                onAddressAvenueChange = { addressAvenue = it },
                addressRue = addressRue,
                onAddressRueChange = { addressRue = it },
                addressNumber = addressNumber,
                onAddressNumberChange = { addressNumber = it },
                vatTaxpayer = vatTaxpayer,
                onVatTaxpayerChange = { vatTaxpayer = it },
                ctTaxpayer = ctTaxpayer,
                onCtTaxpayerChange = { ctTaxpayer = it },
                tlTaxpayer = tlTaxpayer,
                onTlTaxpayerChange = { tlTaxpayer = it }
            )

            if (state is StoreUiState.Error) {
                Text(
                    state.fieldErrors?.values?.joinToString("\n") ?: state.message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        HorizontalDivider()
        Column(modifier = Modifier.padding(20.dp)) {
            PosPrimaryButton(
                text = "Save taxpayer info",
                onClick = {
                    taxpayerType?.let { type ->
                        viewModel.updateFiscalDetails(
                            storeId,
                            UpdateStoreFiscalDetailsRequest(
                                phone = phone.trim(),
                                taxpayerType = type.name,
                                tradeNumber = tradeNumber.trim(),
                                postalNumber = postalNumber.trim().takeIf { it.isNotBlank() },
                                fiscalCenter = fiscalCenter.trim(),
                                activitySector = activitySector.trim(),
                                legalForm = legalForm.trim(),
                                addressQuartier = addressQuartier.trim(),
                                addressAvenue = addressAvenue.trim().takeIf { it.isNotBlank() },
                                addressRue = addressRue.trim().takeIf { it.isNotBlank() },
                                addressNumber = addressNumber.trim().takeIf { it.isNotBlank() },
                                vatTaxpayer = vatTaxpayer,
                                ctTaxpayer = ctTaxpayer,
                                tlTaxpayer = tlTaxpayer
                            )
                        )
                    }
                },
                enabled = canSubmit,
                loading = state is StoreUiState.Loading,
                showArrow = false
            )
        }
    }
}
