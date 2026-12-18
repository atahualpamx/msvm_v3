package mx.amxshop.movil.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import mx.amxshop.movil.data.AlmacenDto
import mx.amxshop.movil.data.ApiError
import mx.amxshop.movil.data.Existencia
import mx.amxshop.movil.data.ItemConteo
import mx.amxshop.movil.data.Perfil
import mx.amxshop.movil.data.Repository
import mx.amxshop.movil.ui.ListaPaginada
import mx.amxshop.movil.ui.Paged
import mx.amxshop.movil.ui.Selector
import mx.amxshop.movil.ui.cantidad
import mx.amxshop.movil.ui.escanearCodigo
import mx.amxshop.movil.ui.vm

/** Conteo físico: se busca cada producto, se captura lo contado y todo se envía junto (todo o nada). */
class ConteoVm(private val repo: Repository) : ViewModel() {
    var almacenes by mutableStateOf<List<AlmacenDto>>(emptyList())
    var almacen by mutableStateOf<AlmacenDto?>(null)
    var texto by mutableStateOf("")
    val contados = mutableStateMapOf<Int, Pair<Existencia, Double>>()
    var enviando by mutableStateOf(false)
    var mensaje by mutableStateOf<String?>(null)
    var error by mutableStateOf<String?>(null)
    val resultados = Paged(viewModelScope) { p -> repo.existencias(almacen!!.idAlmacen, texto, false, p) }

    fun cargar() {
        viewModelScope.launch {
            try {
                almacenes = repo.almacenes()
                if (almacen == null) almacen = almacenes.firstOrNull()
            } catch (e: ApiError) {
                error = e.message
            }
        }
    }

    fun buscar() { if (almacen != null && texto.isNotBlank()) resultados.reiniciar() }

    /** Producto por código de barras exacto; si existe en el almacén abre la captura de la cantidad contada. */
    fun buscarCodigo(codigo: String, alEncontrar: (Existencia) -> Unit) {
        val a = almacen ?: return
        error = null
        viewModelScope.launch {
            try {
                alEncontrar(repo.existenciaPorCodigo(a.idAlmacen, codigo))
            } catch (e: ApiError) {
                error = if (e.estado == 404) "No hay producto con el código $codigo en este almacén." else e.message
            }
        }
    }

    fun cambiarAlmacen(a: AlmacenDto) {
        if (a.idAlmacen != almacen?.idAlmacen) { almacen = a; contados.clear(); resultados.reiniciar() }
    }

    fun enviar() {
        val a = almacen ?: return
        enviando = true
        error = null
        viewModelScope.launch {
            try {
                val r = repo.enviarConteo(a.idAlmacen, contados.map { (id, par) -> ItemConteo(id, par.second) }, null)
                mensaje = "Conteo aplicado: ${r.ajustados} ajustados, ${r.sinCambio} sin cambio."
                contados.clear()
            } catch (e: ApiError) {
                error = e.message   // el servidor no aplicó nada si hubo error: se puede corregir y reenviar
            } finally {
                enviando = false
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConteoScreen(repo: Repository, perfil: Perfil?, onAtras: () -> Unit) {
    val m = vm { ConteoVm(repo) }
    LaunchedEffect(Unit) { if (m.almacenes.isEmpty()) m.cargar() }
    val contexto = androidx.compose.ui.platform.LocalContext.current
    var capturando by remember { mutableStateOf<Existencia?>(null) }
    var confirmar by remember { mutableStateOf(false) }

    Scaffold(topBar = {
        TopAppBar(title = { Text("Conteo físico") }, navigationIcon = {
            IconButton(onClick = onAtras) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Atrás") }
        })
    }) { pad ->
        Column(Modifier.padding(pad)) {
            Selector("Almacén", m.almacenes, m.almacen, { "${it.nombre} · ${it.tienda}" }, { m.cambiarAlmacen(it) },
                Modifier.padding(16.dp, 8.dp))
            OutlinedTextField(
                value = m.texto, onValueChange = { m.texto = it.take(60) }, label = { Text("Buscar producto, clave o código") },
                singleLine = true, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { m.buscar() }),
                trailingIcon = {
                    IconButton(onClick = {
                        escanearCodigo(contexto, alLeer = { c -> m.texto = c; m.buscarCodigo(c) { e -> capturando = e } }, alFallar = { m.error = it })
                    }) { Icon(Icons.Filled.QrCodeScanner, contentDescription = "Escanear código") }
                },
            )
            if (m.resultados.items.isNotEmpty() || m.resultados.cargando || m.resultados.error != null) {
                ListaPaginada(m.resultados, "Sin resultados", Modifier.height(240.dp)) { e ->
                    Card(Modifier.fillMaxWidth().clickable { capturando = e }) {
                        Column(Modifier.padding(12.dp)) {
                            Text(e.producto ?: e.clave ?: "Producto", style = MaterialTheme.typography.titleSmall)
                            Text(listOfNotNull(e.clave, e.talla?.let { "Talla $it" }, e.codigoBarras).joinToString(" · "), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            HorizontalDivider()
            Text("Contados (${m.contados.size})", Modifier.padding(16.dp, 8.dp), style = MaterialTheme.typography.titleSmall)
            LazyColumn(Modifier.weight(1f), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(m.contados.entries.toList(), key = { it.key }) { (id, par) ->
                    val (e, q) = par
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(e.producto ?: e.clave ?: "Producto", style = MaterialTheme.typography.bodyMedium)
                            Text("Sistema ${cantidad(e.existencia)} → Contado ${cantidad(q)}", style = MaterialTheme.typography.bodySmall)
                        }
                        TextButton(onClick = { m.contados.remove(id) }) { Text("Quitar") }
                    }
                }
            }
            m.error?.let { Text(it, Modifier.padding(16.dp, 4.dp), color = MaterialTheme.colorScheme.error) }
            m.mensaje?.let { Text(it, Modifier.padding(16.dp, 4.dp), color = MaterialTheme.colorScheme.primary) }
            Button(
                onClick = { m.mensaje = null; confirmar = true },
                enabled = m.contados.isNotEmpty() && !m.enviando,
                modifier = Modifier.fillMaxWidth().padding(16.dp),
            ) { Text(if (m.enviando) "Enviando..." else "Enviar conteo") }
        }
    }

    capturando?.let { e ->
        var valor by remember(e.idAlmacenProducto) { mutableStateOf(m.contados[e.idAlmacenProducto]?.second?.let { cantidad(it) } ?: "") }
        val v = valor.replace(',', '.').toDoubleOrNull()
        val valido = v != null && v >= 0 && (e.granel || v == Math.floor(v))
        AlertDialog(
            onDismissRequest = { capturando = null },
            title = { Text(e.producto ?: e.clave ?: "Producto") },
            text = {
                OutlinedTextField(
                    value = valor, onValueChange = { valor = it.take(12) }, label = { Text("Cantidad contada") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = if (e.granel) KeyboardType.Decimal else KeyboardType.Number),
                )
            },
            confirmButton = {
                Button(enabled = valido, onClick = { m.contados[e.idAlmacenProducto] = e to v!!; capturando = null }) { Text("Agregar") }
            },
            dismissButton = { TextButton(onClick = { capturando = null }) { Text("Cancelar") } },
        )
    }

    if (confirmar) {
        AlertDialog(
            onDismissRequest = { confirmar = false },
            title = { Text("Aplicar conteo") },
            text = { Text("Se cambiará la existencia de ${m.contados.size} producto(s) a las cantidades contadas. Cada cambio queda en el historial de ajustes.") },
            confirmButton = { Button(onClick = { confirmar = false; m.enviar() }) { Text("Aplicar") } },
            dismissButton = { TextButton(onClick = { confirmar = false }) { Text("Cancelar") } },
        )
    }
}
