package mx.amxshop.movil.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import mx.amxshop.movil.data.Perfil
import mx.amxshop.movil.data.Repository

@Composable
fun MasScreen(repo: Repository, perfil: Perfil?, onIr: (String) -> Unit) {
    var confirmar by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Más", style = MaterialTheme.typography.titleLarge)
        perfil?.let {
            androidx.compose.foundation.layout.Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                mx.amxshop.movil.ui.LogoEmpresa(56.dp)
                Column(Modifier.padding(start = 12.dp)) {
                    Text(it.empresa ?: "", style = MaterialTheme.typography.titleMedium)
                    Text(it.nombreUsuario)
                    it.perfil?.let { p -> Text("Perfil: $p", style = MaterialTheme.typography.bodySmall) }
                }
            }
        }
        if (perfil?.pushDisponible == true && mx.amxshop.movil.push.Notificaciones.configurado()) PreferenciasPush(repo)
        Opcion("Entradas de almacén") { onIr("mov/entradas") }
        Opcion("Transferencias") { onIr("mov/transferencias") }
        Opcion("Cortes de caja") { onIr("mov/cortes") }
        if (perfil?.puedeAjustarInventario == true) Opcion("Conteo físico de inventario") { onIr("conteo") }
        OutlinedButton(onClick = { confirmar = true }, modifier = Modifier.fillMaxWidth()) { Text("Cerrar sesión") }
    }
    if (confirmar) {
        AlertDialog(
            onDismissRequest = { confirmar = false },
            title = { Text("Cerrar sesión") },
            text = { Text("Se cerrará la sesión en este dispositivo.") },
            confirmButton = { Button(onClick = { confirmar = false; scope.launch { repo.logout() } }) { Text("Cerrar sesión") } },
            dismissButton = { TextButton(onClick = { confirmar = false }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun Opcion(texto: String, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Text(texto, Modifier.padding(16.dp), style = MaterialTheme.typography.titleSmall)
    }
}
