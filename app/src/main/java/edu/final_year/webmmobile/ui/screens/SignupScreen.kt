package edu.final_year.webmmobile.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import edu.final_year.webmmobile.ui.auth.AuthUiState
import edu.final_year.webmmobile.ui.auth.AuthViewModel
import edu.final_year.webmmobile.ui.components.AuthTabs
import edu.final_year.webmmobile.ui.components.FlagWordmark
import edu.final_year.webmmobile.ui.components.PosPrimaryButton
import edu.final_year.webmmobile.ui.components.PosTextField
import edu.final_year.webmmobile.ui.theme.BrandGreen

@Composable
fun SignupScreen(
    viewModel: AuthViewModel,
    onSignupSuccess: () -> Unit,
    onNavigateToLogin: () -> Unit
) {
    val context = LocalContext.current
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmPasswordVisible by remember { mutableStateOf(false) }
    val state = viewModel.uiState

    val passwordsMismatch = confirmPassword.isNotEmpty() && confirmPassword != password

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BrandGreen)
    ) {
        Column(
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 52.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            FlagWordmark()
            Text(
                "Your shop,\nin your pocket.",
                style = MaterialTheme.typography.headlineLarge,
                color = Color.White
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color.White, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            AuthTabs(
                isLoginSelected = false,
                onLoginClick = onNavigateToLogin,
                onSignupClick = {},
                enabled = state !is AuthUiState.Loading
            )

            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                PosTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = "Email",
                    keyboardType = KeyboardType.Email,
                    modifier = Modifier.fillMaxWidth()
                )
                PosTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = "Password",
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = "Show password"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                PosTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it },
                    label = "Confirm password",
                    visualTransformation = if (confirmPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { confirmPasswordVisible = !confirmPasswordVisible }) {
                            Icon(
                                if (confirmPasswordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = "Show confirm password"
                            )
                        }
                    },
                    isError = passwordsMismatch,
                    supportingText = if (passwordsMismatch) "Passwords don't match yet" else null,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (state is AuthUiState.Error) {
                Text(
                    text = state.fieldErrors?.values?.joinToString("\n") ?: state.message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            PosPrimaryButton(
                text = "Continue",
                onClick = {
                    viewModel.signup(email.trim(), password) {
                        Toast.makeText(context, "Account created! Let's set up your store.", Toast.LENGTH_LONG).show()
                        onSignupSuccess()
                    }
                },
                enabled = password.isNotBlank() && password == confirmPassword,
                loading = state is AuthUiState.Loading
            )
        }
    }
}
