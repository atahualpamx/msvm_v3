package mx.amxshop.movil.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import mx.amxshop.movil.data.AjusteRequest
import mx.amxshop.movil.data.AlmacenDto
import mx.amxshop.movil.data.ApiError
import mx.amxshop.movil.data.Existencia
import mx.amxshop.movil.data.Perfil
import mx.amxshop.movil.data.Repository
import mx.amxshop.movil.ui.Cargando
import mx.amxshop.movil.ui.ListaPaginada
import mx.amxshop.movil.ui.MensajeError
import mx.amxshop.movil.ui.Paged
import mx.amxshop.movil.ui.Selector
import mx.amxshop.movil.ui.cantidad
import mx.amxshop.movil.ui.escanearCodigo
import mx.amxshop.movil.ui.fechaHora
import mx.amxshop.movil.ui.vm

class AlmacenVm(private val repo: Repository) : ViewModel() {
    var almacenes by mutableStateOf<List<AlmacenDto>?>(null)
    var almacen by mutableStateOf<AlmacenDto?>(null)
    var texto by mutableStateOf("")
    var soloBajo by mutableStateOf(false)
    var errorCatalogo by mutableStateOf<String?>(null)
    val lista = Paged(viewModelScope) { p -> repo.existencias(almacen!!.idAlmacen, texto, soloBajo, p) }

    fun cargarAlmacenes() {
        errorCatalogo = null
        viewModelScope.launch {
            try {
                val l = repo.almacenes()
                almacenes = l
                if (almacen == null) almacen = l.firstOrNull()
                if (almacen != null) lista.reiniciar()
            } catch (e: ApiError) {
                errorCatalogo = e.message
            }
        }
    }

    fun buscar() { if (almacen != null) lista.reiniciar() }
}

@Composable
fun AlmacenScreen(repo: Repository, perfil: Perfil?, onHistorial: (Int) -> Unit) {
    val m = vm { AlmacenVm(repo) }
    LaunchedEffect(Unit) { if (m.almacenes == null) m.cargarAlmacenes() }
    val contexto = androidx.compose.ui.platform.LocalContext.current
    var editando by remember { mutableStateOf<Existencia?>(null) }
    val puedeAjustar = perfil?.puedeAjustarInventario == true

    Column {
        Text("Almacén", Modifier.padding(16.dp, 16.dp, 16.dp, 0.dp), style = MaterialTheme.typography.titleLarge)
        when {
            m.errorCatalogo != null -> MensajeError(m.errorCatalogo!!) { m.cargarAlmacenes() }
            m.almacenes == null -> Cargando()
            m.almacenes!!.isEmpty() -> Text("No tiene almacenes asignados.", Modifier.padding(16.dp))
            else -> {
                Selector("Almacén", m.almacenes!!, m.almacen, { "${it.nombre} · ${it.tienda}" },
                    { m.almacen = it; m.buscar() }, Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                OutlinedTextField(
                    value = m.texto, onValueChange = { m.texto = it.take(60) },
                    label = { Text("Buscar producto, clave o código") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { m.buscar() }),
                    trailingIcon = {
                        IconButton(onClick = {
                            escanearCodigo(contexto, alLeer = { c -> m.texto = c; m.buscar() }, alFallar = { m.errorCatalogo = it })
                        }) { Icon(Icons.Filled.QrCodeScanner, contentDescription = "Escanear código") }
                    },
                )
                Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = m.soloBajo, onCheckedChange = { m.soloBajo = it; m.buscar() })
                    Text("  Solo bajo mínimo", Modifier.weight(1f))
                    TextButton(onClick = { m.almacen?.let { onHistorial(it.idAlmacen) } }) { Text("Historial de ajustes") }
                }
                ListaPaginada(m.lista, "Sin productos") { e ->
                    FilaExistencia(e, if (puedeAjustar) ({ editando = e }) else null)
                }
            }
        }
    }

    editando?.let { e ->
        DialogoAjuste(repo, e, onCerrar = { hubo ->
            editando = null
            if (hubo) m.buscar()
        })
    }
}

@Composable
fun FilaExistencia(e: Existencia, onClick: (() -> Unit)?) {
    Card(Modifier.fillMaxWidth().let { if (onClick != null) it.clickable(onClick = onClick) else it }) {
        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            mx.amxshop.movil.ui.ImagenProducto(e.idProducto, 56.dp, modifier = Modifier.padding(end = 12.dp))
            Column(Modifier.weight(1f)) {
                Text(e.producto ?: e.clave ?: "Producto", style = MaterialTheme.typography.titleSmall)
                Text(listOfNotNull(e.clave, e.talla?.let { "Talla $it" }, e.codigoBarras).joinToString(" · "), style = MaterialTheme.typography.bodySmall)
                if (e.minima != null && e.minima > 0) Text("Mín ${cantidad(e.minima)}" + (e.maxima?.takeIf { it > 0 }?.let { " · Máx ${cantidad(it)}" } ?: ""), style = MaterialTheme.typography.labelSmall)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(cantidad(e.existencia), style = MaterialTheme.typography.titleLarge,
                    color = if (e.bajoMinimo) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
                if (e.bajoMinimo) Text("BAJO MÍNIMO", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

/** Diálogo de ajuste de existencia. Envía la cantidad que vio el usuario para detectar cambios concurrentes (409). */
@Composable
private fun DialogoAjuste(repo: Repository, e: Existencia, onCerrar: (Boolean) -> Unit) {
    var nueva by remember { mutableStateOf(cantidad(e.existencia)) }
    var motivo by remember { mutableStateOf("") }
    var enviando by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val valor = nueva.replace(',', '.').toDoubleOrNull()
    val valida = valor != null && valor >= 0 && (e.granel || valor == Math.floor(valor)) && motivo.trim().length >= 3

    AlertDialog(
        onDismissRequest = { if (!enviando) onCerrar(false) },
        title = { Text("Ajustar existencia") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                mx.amxshop.movil.ui.ImagenProducto(e.idProducto, 96.dp, px = 512)
                Text(e.producto ?: e.clave ?: "", style = MaterialTheme.typography.titleSmall)
                Text("Existencia actual: ${cantidad(e.existencia)}")
                OutlinedTextField(
                    value = nueva, onValueChange = { nueva = it.take(12) }, label = { Text("Nueva existencia") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = if (e.granel) KeyboardType.Decimal else KeyboardType.Number),
                )
                OutlinedTextField(value = motivo, onValueChange = { motivo = it.take(100) }, label = { Text("Motivo (obligatorio)") })
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            Button(enabled = valida && !enviando, onClick = {
                enviando = true
                error = null
                scope.launch {
                    try {
                        repo.ajustar(AjusteRequest(e.idAlmacenProducto, valor!!, e.existencia, motivo.trim()))
                        onCerrar(true)
                    } catch (x: ApiError) {
                        error = x.message
                        if (x.codigo == "conflicto") { /* la lista se recarga al cerrar para ver la existencia nueva */ }
                    } finally {
                        enviando = false
                    }
                }
            }) { Text(if (enviando) "Guardando..." else "Guardar") }
        },
        dismissButton = { TextButton(enabled = !enviando, onClick = { onCerrar(error != null && error!!.contains("cambió")) }) { Text("Cancelar") } },
    )
}

class AjustesVm(private val repo: Repository, private val id: Int) : ViewModel() {
    val lista = Paged(viewModelScope) { p -> repo.ajustesAlmacen(id, p) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AjustesScreen(repo: Repository, idAlmacen: Int, onAtras: () -> Unit) {
    val m = vm("ajustes$idAlmacen") { AjustesVm(repo, idAlmacen) }
    LaunchedEffect(idAlmacen) { if (m.lista.items.isEmpty() && !m.lista.cargando) m.lista.reiniciar() }
    Scaffold(topBar = {
        TopAppBar(title = { Text("Historial de ajustes") }, navigationIcon = {
            IconButton(onClick = onAtras) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Atrás") }
        })
    }) { pad ->
        ListaPaginada(m.lista, "Sin ajustes registrados", Modifier.padding(pad)) { a ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text(a.producto ?: "Producto", style = MaterialTheme.typography.titleSmall)
                    Text("${cantidad(a.cantidadAnterior)} → ${cantidad(a.cantidadNueva)}", style = MaterialTheme.typography.titleMedium)
                    Text("${fechaHora(a.fecha)} · ${a.usuario ?: ""}", style = MaterialTheme.typography.bodySmall)
                    a.motivo?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                }
            }
        }
    }
}
