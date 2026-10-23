package edu.final_year.webmmobile.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import edu.final_year.webmmobile.data.remote.dto.CommuneResponse
import edu.final_year.webmmobile.data.remote.dto.Currency
import edu.final_year.webmmobile.data.remote.dto.ProvinceResponse
import edu.final_year.webmmobile.ui.auth.AuthViewModel
import edu.final_year.webmmobile.ui.components.ErrorBanner
import edu.final_year.webmmobile.ui.components.PosPrimaryButton
import edu.final_year.webmmobile.ui.components.PosTextField
import edu.final_year.webmmobile.ui.components.StepProgressHeader
import edu.final_year.webmmobile.ui.store.StoreUiState
import edu.final_year.webmmobile.ui.store.StoreViewModel
import edu.final_year.webmmobile.ui.theme.BrandGreen
import edu.final_year.webmmobile.ui.theme.LineMedium
import edu.final_year.webmmobile.ui.theme.MintSelectedBg
import edu.final_year.webmmobile.ui.theme.MintSelectedBorder
import edu.final_year.webmmobile.ui.theme.MutedInk
import edu.final_year.webmmobile.ui.theme.TintOnMint

private enum class StoreWizardStep { DETAILS, LOCATION }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateStoreScreen(
    storeViewModel: StoreViewModel,
    authViewModel: AuthViewModel,
    onLoggedOut: () -> Unit,
    onStoreCreated: (storeId: String, storeName: String) -> Unit
) {
    var step by remember { mutableStateOf(StoreWizardStep.DETAILS) }

    var name by remember { mutableStateOf("") }
    var nif by remember { mutableStateOf("") }
    var obrUsername by remember { mutableStateOf("") }
    var obrPassword by remember { mutableStateOf("") }
    var obrPasswordVisible by remember { mutableStateOf(false) }
    var phone by remember { mutableStateOf("") }

    var currency by remember { mutableStateOf<Currency?>(null) }
    var selectedProvince by remember { mutableStateOf<ProvinceResponse?>(null) }
    var selectedCommune by remember { mutableStateOf<CommuneResponse?>(null) }

    val state = storeViewModel.uiState
    val nifError = (state as? StoreUiState.Error)?.fieldErrors?.get("nif")

    // StoreViewModel is created at app start, before login, so its initial provinces
    // fetch runs without an auth token and silently fails. Re-fetch now that we're
    // definitely authenticated (this screen only shows after login).
    LaunchedEffect(Unit) {
        storeViewModel.loadProvinces()
    }

    LaunchedEffect(nifError) {
        if (nifError != null) step = StoreWizardStep.DETAILS
    }

    if (state is StoreUiState.Success) {
        StoreCreatedScreen(
            storeName = state.store.name,
            nif = state.store.nif,
            obrConnected = obrUsername.isNotBlank(),
            locationCurrency = "${state.store.communeName}, ${state.store.provinceName} · ${state.store.currency}",
            onGoToDashboard = { onStoreCreated(state.store.id, state.store.name) },
            onAddFirstProduct = { onStoreCreated(state.store.id, state.store.name) }
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        StepProgressHeader(
            stepIndex = if (step == StoreWizardStep.DETAILS) 0 else 1,
            totalSteps = 2,
            onBack = {
                if (step == StoreWizardStep.LOCATION) {
                    step = StoreWizardStep.DETAILS
                } else {
                    authViewModel.logout(onLoggedOut)
                }
            }
        )

        if (step == StoreWizardStep.DETAILS) {
            StoreDetailsStep(
                name = name,
                onNameChange = { name = it },
                nif = nif,
                onNifChange = { nif = it },
                nifError = nifError,
                obrUsername = obrUsername,
                onObrUsernameChange = { obrUsername = it },
                obrPassword = obrPassword,
                onObrPasswordChange = { obrPassword = it },
                obrPasswordVisible = obrPasswordVisible,
                onToggleObrPasswordVisible = { obrPasswordVisible = !obrPasswordVisible },
                onContinue = { step = StoreWizardStep.LOCATION },
                canContinue = name.isNotBlank() && nif.isNotBlank()
            )
        } else {
            StoreLocationStep(
                storeName = name,
                nif = nif,
                obrConnected = obrUsername.isNotBlank(),
                onEditDetails = { step = StoreWizardStep.DETAILS },
                provinces = storeViewModel.provinces,
                communes = storeViewModel.communes,
                selectedProvince = selectedProvince,
                onProvinceSelected = {
                    selectedProvince = it
                    selectedCommune = null
                    storeViewModel.loadCommunes(it.id)
                },
                selectedCommune = selectedCommune,
                onCommuneSelected = { selectedCommune = it },
                currency = currency,
                onCurrencySelected = { currency = it },
                phone = phone,
                onPhoneChange = { phone = it },
                errorMessage = (state as? StoreUiState.Error)?.takeIf { nifError == null }
                    ?.let { it.fieldErrors?.values?.joinToString("\n") ?: it.message },
                isSubmitting = state is StoreUiState.Loading,
                canSubmit = selectedCommune != null && currency != null,
                onSubmit = {
                    val communeId = selectedCommune?.id
                    val selectedCurrency = currency
                    if (communeId != null && selectedCurrency != null) {
                        storeViewModel.createStore(
                            name.trim(), nif.trim(), communeId, phone.trim(), selectedCurrency,
                            obrUsername.trim(), obrPassword
                        )
                    }
                }
            )
        }
    }
}

@Composable
private fun ColumnScope.StoreDetailsStep(
    name: String,
    onNameChange: (String) -> Unit,
    nif: String,
    onNifChange: (String) -> Unit,
    nifError: String?,
    obrUsername: String,
    onObrUsernameChange: (String) -> Unit,
    obrPassword: String,
    onObrPasswordChange: (String) -> Unit,
    obrPasswordVisible: Boolean,
    onToggleObrPasswordVisible: () -> Unit,
    onContinue: () -> Unit,
    canContinue: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Store & OBR details", style = MaterialTheme.typography.headlineMedium)
        Text(
            "We check these with OBR so every receipt you issue is valid.",
            style = MaterialTheme.typography.bodyMedium,
            color = MutedInk
        )
    }

    if (nifError != null) {
        ErrorBanner(
            title = "We couldn't verify this NIF",
            message = "Check the number on your tax certificate and try again.",
            modifier = Modifier.padding(top = 16.dp)
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.padding(top = if (nifError != null) 14.dp else 0.dp)) {
        PosTextField(value = name, onValueChange = onNameChange, label = "Store name", modifier = Modifier.fillMaxWidth())
        PosTextField(
            value = nif,
            onValueChange = onNifChange,
            label = "NIF (tax ID)",
            keyboardType = KeyboardType.Number,
            isError = nifError != null,
            modifier = Modifier.fillMaxWidth()
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.5.dp, LineMedium, RoundedCornerShape(16.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("OBR eBMS account", style = MaterialTheme.typography.titleMedium)
            PosTextField(
                value = obrUsername,
                onValueChange = onObrUsernameChange,
                label = "OBR username",
                modifier = Modifier.fillMaxWidth()
            )
            PosTextField(
                value = obrPassword,
                onValueChange = onObrPasswordChange,
                label = "OBR password",
                visualTransformation = if (obrPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = onToggleObrPasswordVisible) {
                        Icon(
                            if (obrPasswordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = "Show OBR password"
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                "The login OBR gave you for eBMS. Used only to send your invoices.",
                style = MaterialTheme.typography.bodySmall,
                color = MutedInk
            )
        }
    }

    Spacer(modifier = Modifier.weight(1f))

    PosPrimaryButton(
        text = "Verify & continue",
        onClick = onContinue,
        enabled = canContinue,
        containerColor = MaterialTheme.colorScheme.secondary
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ColumnScope.StoreLocationStep(
    storeName: String,
    nif: String,
    obrConnected: Boolean,
    onEditDetails: () -> Unit,
    provinces: List<ProvinceResponse>,
    communes: List<CommuneResponse>,
    selectedProvince: ProvinceResponse?,
    onProvinceSelected: (ProvinceResponse) -> Unit,
    selectedCommune: CommuneResponse?,
    onCommuneSelected: (CommuneResponse) -> Unit,
    currency: Currency?,
    onCurrencySelected: (Currency) -> Unit,
    phone: String,
    onPhoneChange: (String) -> Unit,
    errorMessage: String?,
    isSubmitting: Boolean,
    canSubmit: Boolean,
    onSubmit: () -> Unit
) {
    var provinceMenuExpanded by remember { mutableStateOf(false) }
    var communeMenuExpanded by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Where do you sell?", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Your location and currency appear on every receipt.",
            style = MaterialTheme.typography.bodyMedium,
            color = MutedInk
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MintSelectedBg, RoundedCornerShape(16.dp))
            .border(1.5.dp, MintSelectedBorder, RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(storeName, style = MaterialTheme.typography.titleMedium)
            TextButton(onClick = onEditDetails) { Text("Edit", style = MaterialTheme.typography.labelMedium) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatusChip("NIF $nif")
            if (obrConnected) StatusChip("OBR connected")
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ExposedDropdownMenuBox(
            expanded = provinceMenuExpanded,
            onExpandedChange = { provinceMenuExpanded = it }
        ) {
            OutlinedTextField(
                value = selectedProvince?.name ?: "",
                onValueChange = {},
                readOnly = true,
                label = { Text("Province") },
                shape = RoundedCornerShape(12.dp),
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = provinceMenuExpanded) },
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
            )
            ExposedDropdownMenu(expanded = provinceMenuExpanded, onDismissRequest = { provinceMenuExpanded = false }) {
                provinces.forEach { province ->
                    DropdownMenuItem(
                        text = { Text(province.name) },
                        onClick = {
                            onProvinceSelected(province)
                            provinceMenuExpanded = false
                        }
                    )
                }
            }
        }

        Column {
            ExposedDropdownMenuBox(
                expanded = communeMenuExpanded,
                onExpandedChange = { if (selectedProvince != null) communeMenuExpanded = it }
            ) {
                OutlinedTextField(
                    value = selectedCommune?.name ?: "",
                    onValueChange = {},
                    readOnly = true,
                    enabled = selectedProvince != null,
                    label = { Text("Commune") },
                    shape = RoundedCornerShape(12.dp),
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = communeMenuExpanded) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                )
                ExposedDropdownMenu(expanded = communeMenuExpanded, onDismissRequest = { communeMenuExpanded = false }) {
                    communes.forEach { commune ->
                        DropdownMenuItem(
                            text = { Text(commune.name) },
                            onClick = {
                                onCommuneSelected(commune)
                                communeMenuExpanded = false
                            }
                        )
                    }
                }
            }
            Text(
                "Communes update when you change the province.",
                style = MaterialTheme.typography.bodySmall,
                color = MutedInk,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        Column {
            Text("Store currency", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(bottom = 8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Currency.entries.forEach { option ->
                    CurrencyOption(
                        currency = option,
                        selected = currency == option,
                        onClick = { onCurrencySelected(option) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        PosTextField(
            value = phone,
            onValueChange = onPhoneChange,
            label = "Phone (optional)",
            keyboardType = KeyboardType.Phone,
            modifier = Modifier.fillMaxWidth()
        )
    }

    if (errorMessage != null) {
        Text(errorMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
    }

    Spacer(modifier = Modifier.weight(1f))

    PosPrimaryButton(
        text = "Create store",
        onClick = onSubmit,
        enabled = canSubmit,
        loading = isSubmitting,
        showArrow = false,
        containerColor = MaterialTheme.colorScheme.secondary
    )
}

@Composable
private fun StatusChip(text: String) {
    Row(
        modifier = Modifier
            .background(Color.White, RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(Icons.Filled.Check, contentDescription = null, tint = BrandGreen, modifier = Modifier.size(14.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = edu.final_year.webmmobile.ui.theme.BrandGreenDark)
    }
}

@Composable
private fun CurrencyOption(currency: Currency, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val label = when (currency) {
        Currency.BIF -> "Franc"
        Currency.USD -> "Dollar"
        Currency.EUR -> "Euro"
    }
    Column(
        modifier = modifier
            .height(64.dp)
            .background(if (selected) MintSelectedBg else Color.White, RoundedCornerShape(14.dp))
            .border(if (selected) 2.dp else 1.5.dp, if (selected) BrandGreen else LineMedium, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(currency.name, style = MaterialTheme.typography.titleMedium)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MutedInk)
    }
}

@Composable
private fun StoreCreatedScreen(
    storeName: String,
    nif: String,
    obrConnected: Boolean,
    locationCurrency: String,
    onGoToDashboard: () -> Unit,
    onAddFirstProduct: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BrandGreen)
            .padding(start = 24.dp, end = 24.dp, top = 96.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(28.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            Column(
                modifier = Modifier
                    .height(88.dp)
                    .background(Color.White, RoundedCornerShape(44.dp))
                    .padding(horizontal = 22.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Filled.Check, contentDescription = null, tint = BrandGreen, modifier = Modifier.size(44.dp))
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Text("Your store is ready", style = MaterialTheme.typography.headlineMedium, color = Color.White, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            Text(
                "Add a few products and you can make your first sale.",
                style = MaterialTheme.typography.bodyLarge,
                color = TintOnMint,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White, RoundedCornerShape(20.dp))
                .padding(horizontal = 18.dp)
        ) {
            SummaryRow("Store", storeName)
            SummaryRow("NIF", "$nif ✓")
            SummaryRow("OBR eBMS", if (obrConnected) "Connected ✓" else "Not connected")
            SummaryRow("Location · Currency", locationCurrency, showDivider = false)
        }

        Spacer(modifier = Modifier.weight(1f))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PosPrimaryButton(
                text = "Go to dashboard",
                onClick = onGoToDashboard,
                containerColor = Color.White,
                contentColor = BrandGreen,
                showArrow = false
            )
            TextButton(onClick = onAddFirstProduct, modifier = Modifier.fillMaxWidth()) {
                Text("Add my first product", color = Color.White, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String, showDivider: Boolean = true) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MutedInk)
            Text(value, style = MaterialTheme.typography.titleMedium)
        }
        if (showDivider) {
            androidx.compose.material3.HorizontalDivider(color = edu.final_year.webmmobile.ui.theme.LineSoft)
        }
    }
}
