package edu.final_year.webmmobile.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import edu.final_year.webmmobile.ui.theme.BrandGreen
import edu.final_year.webmmobile.ui.theme.LineMedium
import edu.final_year.webmmobile.ui.theme.MintSelectedBg

/** 4-digit PIN entry: four dot slots backed by an invisible text field. */
@Composable
fun PinInput(pin: String, onPinChange: (String) -> Unit, modifier: Modifier = Modifier) {
    Box(modifier = modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            repeat(4) { index ->
                val filled = index < pin.length
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(60.dp)
                        .background(if (filled) MintSelectedBg else Color.White, RoundedCornerShape(14.dp))
                        .border(2.dp, if (filled) BrandGreen else LineMedium, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (filled) {
                        Text("•", style = MaterialTheme.typography.headlineSmall, color = BrandGreen)
                    }
                }
            }
        }
        BasicTextField(
            value = pin,
            onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) onPinChange(it) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            textStyle = TextStyle(color = Color.Transparent),
            cursorBrush = SolidColor(Color.Transparent),
            modifier = Modifier
                .matchParentSize()
                .alpha(0f)
        )
    }
}
