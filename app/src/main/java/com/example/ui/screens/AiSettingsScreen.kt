package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import com.example.ai.FoundrySettingsStore
import com.example.ai.FoundryJobCoach
import kotlinx.coroutines.CancellationException

@Composable
fun AiSettingsScreen(store: FoundrySettingsStore) {
    var endpoint by rememberSaveable { mutableStateOf(store.endpoint) }
    var deployment by rememberSaveable { mutableStateOf(store.deployment) }
    var apiKey by remember { mutableStateOf("") }
    var provider by rememberSaveable { mutableStateOf(store.selectedProvider) }
    var message by rememberSaveable { mutableStateOf("") }
    var keyExists by remember { mutableStateOf(store.hasApiKey) }
    val foundryLooksConfigured by remember(endpoint, deployment, keyExists) {
        mutableStateOf(endpoint.trim().startsWith("https://", true) && deployment.isNotBlank() && keyExists)
    }
    var isTesting by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("AI Provider Settings", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Choose the provider for job parsing and job-match analysis. The existing Gemini career-coach features remain available.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Provider", style = MaterialTheme.typography.titleMedium)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = provider == FoundrySettingsStore.PROVIDER_GEMINI,
                        onClick = { provider = FoundrySettingsStore.PROVIDER_GEMINI }
                    )
                    Text("Google Gemini")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = provider == FoundrySettingsStore.PROVIDER_FOUNDRY,
                        onClick = { provider = FoundrySettingsStore.PROVIDER_FOUNDRY }
                    )
                    Text("Microsoft Foundry")
                }
                Text(
                    if (provider == FoundrySettingsStore.PROVIDER_FOUNDRY && foundryLooksConfigured) {
                        "Foundry is configured. Gemini is the automatic fallback if a Foundry request fails."
                    } else if (provider == FoundrySettingsStore.PROVIDER_FOUNDRY) {
                        "Foundry is selected but is not fully configured; Gemini will be used until the API key is saved."
                    } else "Gemini is selected.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        OutlinedTextField(
            value = endpoint, onValueChange = { endpoint = it },
            label = { Text("Foundry base endpoint (HTTPS)") },
            modifier = Modifier.fillMaxWidth(), singleLine = true
        )
        OutlinedTextField(
            value = deployment, onValueChange = { deployment = it },
            label = { Text("Exact Foundry deployment name") },
            modifier = Modifier.fillMaxWidth(), singleLine = true
        )
        OutlinedTextField(
            value = apiKey, onValueChange = { apiKey = it },
            label = { Text(if (keyExists) "New API key (blank keeps saved key)" else "Foundry API key") },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
            visualTransformation = PasswordVisualTransformation()
        )
        Text(
            if (keyExists) "A key is stored encrypted on this device." else "No Foundry API key is saved on this device.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Button(
            onClick = {
                try {
                    store.save(endpoint, deployment, apiKey, provider)
                    apiKey = ""
                    keyExists = store.hasApiKey
                    message = "AI settings saved on this device."
                } catch (e: Exception) {
                    message = e.localizedMessage ?: "Could not save AI settings."
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = endpoint.isNotBlank() && deployment.isNotBlank()
        ) { Text("Save AI settings") }

        OutlinedButton(
            onClick = {
                scope.launch {
                    isTesting = true
                    message = "Testing Foundry connection…"
                    try {
                        val result = FoundryJobCoach(store).testConnection()
                        message = "Connected: $result"
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        message = e.localizedMessage ?: "Foundry connection test failed."
                    } finally {
                        isTesting = false
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = store.isFoundryConfigured() && !isTesting
        ) {
            Text(if (isTesting) "Testing connection…" else "Test Foundry connection")
        }

        OutlinedButton(
            onClick = {
                store.clearApiKey()
                keyExists = false
                apiKey = ""
                provider = FoundrySettingsStore.PROVIDER_GEMINI
                store.save(endpoint, deployment, "", provider)
                message = "Foundry API key removed; Gemini selected."
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = keyExists
        ) { Text("Remove saved Foundry API key") }

        if (message.isNotBlank()) Text(message, color = MaterialTheme.colorScheme.primary)
        Text(
            "Enter the deployment name exactly as shown in your Foundry resource. Model catalog names and deployment names are not always the same.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            "The key is encrypted using Android Keystore and is not committed to GitHub. For public distribution, a server-side proxy is safer than a provider key stored on a client device.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
