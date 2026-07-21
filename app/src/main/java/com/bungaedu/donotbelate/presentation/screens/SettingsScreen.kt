package com.bungaedu.donotbelate.presentation.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.bungaedu.donotbelate.navigation.Screen
import com.bungaedu.donotbelate.presentation.viewmodel.SettingsViewModel
import org.koin.androidx.compose.koinViewModel

private const val TAG = "*SettingsScreen"

/**
 * ANTES: los dos switches de esta pantalla eran placeholders sin backing real
 * ("Notificaciones" / "Tema oscuro", con onCheckedChange = { /* TODO */ }).
 * Los sustituyo por los dos ajustes que SÍ existen en el código desde el principio
 * (TtsManager los lee en speak()), pero que hasta ahora nadie podía cambiar desde la UI.
 */
@Composable
fun SettingsScreen(navController: NavController) {
    val viewModel: SettingsViewModel = koinViewModel()
    val muteDuringCall by viewModel.muteDuringCall.collectAsState()
    val outputAlwaysPhone by viewModel.outputAlwaysPhone.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        ) {
            IconButton(onClick = {
                navController.popBackStack(Screen.Profile.route, false)
            }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
            }
            Text(
                text = "Ajustes",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(start = 8.dp)
            )
        }

        HorizontalDivider(Modifier, DividerDefaults.Thickness, DividerDefaults.color)

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.weight(1f)) {
                Text("Silenciar durante llamadas", style = MaterialTheme.typography.bodyLarge)
                Text(
                    "No reproducir avisos de voz mientras hay una llamada en curso",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Switch(
                checked = muteDuringCall,
                onCheckedChange = { viewModel.onMuteDuringCallChanged(it) }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.weight(1f)) {
                Text("Salida siempre por altavoz de llamada", style = MaterialTheme.typography.bodyLarge)
                Text(
                    "Útil si sueles tener el móvil en modo llamada / manos libres",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Switch(
                checked = outputAlwaysPhone,
                onCheckedChange = { viewModel.onOutputAlwaysPhoneChanged(it) }
            )
        }

        // Aquí puedes seguir añadiendo más ajustes...
    }
}
