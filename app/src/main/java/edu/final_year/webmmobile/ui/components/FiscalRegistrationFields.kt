package edu.final_year.webmmobile.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import edu.final_year.webmmobile.data.remote.dto.TaxpayerType
import edu.final_year.webmmobile.ui.theme.BrandGreen
import edu.final_year.webmmobile.ui.theme.LineMedium
import edu.final_year.webmmobile.ui.theme.MintSelectedBg

/**
 * The OBR taxpayer-registration fields a store needs before any of its sales can be submitted
 * to OBR (see backend ObrReceiptSubmissionService.missingFiscalData). Shared between the
 * store-creation wizard and the fiscal-details edit screen so the two don't drift apart.
 */
@Composable
fun FiscalRegistrationFields(
    taxpayerType: TaxpayerType?,
    onTaxpayerTypeChange: (TaxpayerType) -> Unit,
    tradeNumber: String,
    onTradeNumberChange: (String) -> Unit,
    postalNumber: String,
    onPostalNumberChange: (String) -> Unit,
    fiscalCenter: String,
    onFiscalCenterChange: (String) -> Unit,
    activitySector: String,
    onActivitySectorChange: (String) -> Unit,
    legalForm: String,
    onLegalFormChange: (String) -> Unit,
    addressQuartier: String,
    onAddressQuartierChange: (String) -> Unit,
    addressAvenue: String,
    onAddressAvenueChange: (String) -> Unit,
    addressRue: String,
    onAddressRueChange: (String) -> Unit,
    addressNumber: String,
    onAddressNumberChange: (String) -> Unit,
    vatTaxpayer: Boolean,
    onVatTaxpayerChange: (Boolean) -> Unit,
    ctTaxpayer: Boolean,
    onCtTaxpayerChange: (Boolean) -> Unit,
    tlTaxpayer: Boolean,
    onTlTaxpayerChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Taxpayer type", style = MaterialTheme.typography.labelMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                TaxpayerTypeOption(
                    label = "Individual",
                    selected = taxpayerType == TaxpayerType.INDIVIDUAL,
                    onClick = { onTaxpayerTypeChange(TaxpayerType.INDIVIDUAL) },
                    modifier = Modifier.weight(1f)
                )
                TaxpayerTypeOption(
                    label = "Company",
                    selected = taxpayerType == TaxpayerType.COMPANY,
                    onClick = { onTaxpayerTypeChange(TaxpayerType.COMPANY) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        PosTextField(
            value = tradeNumber,
            onValueChange = onTradeNumberChange,
            label = "Trade number",
            supportingText = "Your Registre de Commerce number. Example: 3333",
            modifier = Modifier.fillMaxWidth()
        )
        PosTextField(
            value = postalNumber,
            onValueChange = onPostalNumberChange,
            label = "Postal number (optional)",
            supportingText = "Your P.O. Box number, if you have one. Example: 3256",
            modifier = Modifier.fillMaxWidth()
        )
        PosTextField(
            value = fiscalCenter,
            onValueChange = onFiscalCenterChange,
            label = "Fiscal center",
            supportingText = "The OBR tax center code on your registration certificate. Example: DGC",
            modifier = Modifier.fillMaxWidth()
        )
        PosTextField(
            value = activitySector,
            onValueChange = onActivitySectorChange,
            label = "Activity sector",
            supportingText = "Your main business activity, as registered with OBR. Example: SERVICE MARCHAND",
            modifier = Modifier.fillMaxWidth()
        )
        PosTextField(
            value = legalForm,
            onValueChange = onLegalFormChange,
            label = "Legal form",
            supportingText = "Your company's legal structure. Example: SPRL",
            modifier = Modifier.fillMaxWidth()
        )
        PosTextField(
            value = addressQuartier,
            onValueChange = onAddressQuartierChange,
            label = "Address (quartier)",
            supportingText = "The neighborhood of your business address. Example: GIKUNGU",
            modifier = Modifier.fillMaxWidth()
        )
        PosTextField(
            value = addressAvenue,
            onValueChange = onAddressAvenueChange,
            label = "Avenue (optional)",
            supportingText = "The avenue of your business address. Example: MUYINGA",
            modifier = Modifier.fillMaxWidth()
        )
        PosTextField(
            value = addressRue,
            onValueChange = onAddressRueChange,
            label = "Street / rue (optional)",
            modifier = Modifier.fillMaxWidth()
        )
        PosTextField(
            value = addressNumber,
            onValueChange = onAddressNumberChange,
            label = "Building/plot number (optional)",
            modifier = Modifier.fillMaxWidth()
        )

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            FiscalFlagRow(
                label = "VAT taxpayer",
                subtitle = "Registered for TVA (Taxe sur la Valeur Ajoutée)",
                checked = vatTaxpayer,
                onCheckedChange = onVatTaxpayerChange
            )
            FiscalFlagRow(
                label = "CT taxpayer",
                subtitle = "Subject to the Taxe de Consommation",
                checked = ctTaxpayer,
                onCheckedChange = onCtTaxpayerChange
            )
            FiscalFlagRow(
                label = "TL taxpayer",
                subtitle = "Under the Prélèvement Forfaitaire Libératoire (small-taxpayer flat rate)",
                checked = tlTaxpayer,
                onCheckedChange = onTlTaxpayerChange
            )
        }
    }
}

@Composable
private fun TaxpayerTypeOption(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .height(56.dp)
            .background(if (selected) MintSelectedBg else Color.White, RoundedCornerShape(14.dp))
            .border(if (selected) 2.dp else 1.5.dp, if (selected) BrandGreen else LineMedium, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun FiscalFlagRow(label: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = edu.final_year.webmmobile.ui.theme.MutedInk)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
