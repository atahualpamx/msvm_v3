package mx.amxshop.movil.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import mx.amxshop.movil.data.PushPrefs
import mx.amxshop.movil.data.Repository
import mx.amxshop.movil.push.Notificaciones

/**
 * Al entrar con sesión: si el servidor tiene las notificaciones activas, pide el permiso (una sola vez; Android 13+)
 * y registra este teléfono. No muestra nada en pantalla.
 */
@Composable
fun PushEfecto(repo: Repository, disponible: Boolean) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val lanzador = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) scope.launch { runCatching { repo.pushSincronizar() } }
    }
    LaunchedEffect(disponible) {
        if (!disponible || !Notificaciones.configurado()) return@LaunchedEffect
        if (Notificaciones.permitido(ctx)) {
            runCatching { repo.pushSincronizar() }
        } else if (Build.VERSION.SDK_INT >= 33) {
            val p = ctx.getSharedPreferences("amx_ui", Context.MODE_PRIVATE)
            if (!p.getBoolean("push_preguntado", false)) {
                p.edit().putBoolean("push_preguntado", true).apply()
                lanzador.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}

/** Tarjeta de "Más": activar o apagar los avisos de venta y de corte en este teléfono. */
@Composable
fun PreferenciasPush(repo: Repository) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var prefs by remember { mutableStateOf<PushPrefs?>(null) }
    var permiso by remember { mutableStateOf(Notificaciones.permitido(ctx)) }
    LaunchedEffect(Unit) {
        permiso = Notificaciones.permitido(ctx)
        prefs = runCatching { repo.pushPreferencias() }.getOrNull()
    }
    val lanzador = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        permiso = ok
        if (ok) scope.launch { prefs = runCatching { repo.pushSincronizar() }.getOrNull() }
    }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Notificaciones", style = MaterialTheme.typography.titleSmall)
            if (!permiso) {
                Text("Las notificaciones están bloqueadas en este teléfono.", style = MaterialTheme.typography.bodySmall)
                TextButton(onClick = {
                    if (Build.VERSION.SDK_INT >= 33) lanzador.launch(Manifest.permission.POST_NOTIFICATIONS)
                    else ctx.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName))
                }) { Text("Permitir notificaciones") }
                TextButton(onClick = {
                    ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}")))
                }) { Text("Abrir ajustes de la app") }
            } else {
                val p = prefs
                if (p == null) {
                    Text("Cargando…", style = MaterialTheme.typography.bodySmall)
                } else {
                    Fila("Ventas", p.venta) { v -> scope.launch { prefs = runCatching { repo.pushGuardar(v, null) }.getOrNull() ?: p } }
                    Fila("Apertura y cierre de corte", p.corte) { v -> scope.launch { prefs = runCatching { repo.pushGuardar(null, v) }.getOrNull() ?: p } }
                    Text("Se aplica solo a este teléfono.", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun Fila(texto: String, activo: Boolean, alCambiar: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(texto, Modifier.weight(1f))
        Switch(checked = activo, onCheckedChange = alCambiar)
    }
}
