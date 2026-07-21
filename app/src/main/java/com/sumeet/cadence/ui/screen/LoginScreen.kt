package com.sumeet.cadence.ui.screen

import android.app.Activity
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.sumeet.cadence.data.repository.AuthRepository
import com.sumeet.cadence.ui.component.AppCard
import com.sumeet.cadence.ui.theme.LocalAppColors
import com.sumeet.cadence.ui.theme.LocalAppTypography
import com.sumeet.cadence.ui.theme.Spacing
import kotlinx.coroutines.launch
import java.security.MessageDigest
import java.util.UUID

@Composable
fun LoginScreen(
    authRepository: AuthRepository,
    onLoginSuccess: () -> Unit
) {
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // The actual client ID provided by the user from Google Cloud Console.
    val webClientId = "134427567467-6bfmgk5o6feqg9cem8alluv24hmm1g32.apps.googleusercontent.com"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(Spacing.screen),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Welcome to Cadence",
            style = typo.headingLarge.copy(color = colors.textPrimary, fontWeight = FontWeight.Bold)
        )
        Spacer(Modifier.height(Spacing.sm))
        Text(
            text = "Sign in to sync your routines and goals",
            style = typo.bodyMedium.copy(color = colors.textSecondary)
        )

        Spacer(Modifier.height(Spacing.xxl))

        AppCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(Spacing.md),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (errorMessage != null) {
                    Text(
                        text = errorMessage ?: "",
                        style = typo.caption.copy(color = colors.warning),
                        modifier = Modifier.padding(bottom = Spacing.md)
                    )
                }

                Button(
                    onClick = {
                        isLoading = true
                        errorMessage = null
                        scope.launch {
                            try {
                                val credentialManager = CredentialManager.create(context)
                                
                                // Generate a nonce (a random value used to prevent replay attacks)
                                val rawNonce = UUID.randomUUID().toString()
                                val bytes = rawNonce.toByteArray()
                                val md = MessageDigest.getInstance("SHA-256")
                                val digest = md.digest(bytes)
                                val hashedNonce = digest.fold("") { str, it -> str + "%02x".format(it) }

                                val googleIdOption = GetGoogleIdOption.Builder()
                                    .setFilterByAuthorizedAccounts(false)
                                    .setServerClientId(webClientId)
                                    .setAutoSelectEnabled(true)
                                    .setNonce(hashedNonce)
                                    .build()

                                val request = GetCredentialRequest.Builder()
                                    .addCredentialOption(googleIdOption)
                                    .build()

                                val result = credentialManager.getCredential(
                                    request = request,
                                    context = context as Activity
                                )

                                val credential = result.credential
                                if (credential is GoogleIdTokenCredential) {
                                    val idToken = credential.idToken
                                    val success = authRepository.signInWithGoogle(idToken, rawNonce)
                                    if (success) {
                                        onLoginSuccess()
                                    } else {
                                        errorMessage = "Failed to sign in with Supabase."
                                    }
                                } else {
                                    errorMessage = "Unexpected credential type."
                                }
                            } catch (e: GetCredentialCancellationException) {
                                Log.d("LoginScreen", "Google Sign-In cancelled.")
                            } catch (e: Exception) {
                                Log.e("LoginScreen", "Google Sign-In error", e)
                                errorMessage = "Sign-in failed: ${e.message}"
                            } finally {
                                isLoading = false
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    enabled = !isLoading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primary,
                        contentColor = colors.onPrimary
                    )
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = colors.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("Continue with Google", style = typo.labelLarge)
                    }
                }
            }
        }
    }
}
