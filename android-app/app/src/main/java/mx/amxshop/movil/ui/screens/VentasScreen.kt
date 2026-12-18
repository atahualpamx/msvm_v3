package mx.amxshop.movil.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import mx.amxshop.movil.data.ApiError
import mx.amxshop.movil.data.Perfil
import mx.amxshop.movil.data.Repository
import mx.amxshop.movil.data.TiendaDto
import mx.amxshop.movil.data.VentaDetalle
import mx.amxshop.movil.data.VentaResumen
import mx.amxshop.movil.ui.Cargando
import mx.amxshop.movil.ui.ListaPaginada
import mx.amxshop.movil.ui.MensajeError
import mx.amxshop.movil.ui.Paged
import mx.amxshop.movil.ui.Rango
import mx.amxshop.movil.ui.Selector
import mx.amxshop.movil.ui.SelectorRango
import mx.amxshop.movil.ui.cantidad
import mx.amxshop.movil.ui.dinero
import mx.amxshop.movil.ui.fechaHora
import mx.amxshop.movil.ui.vm

class VentasVm(private val repo: Repository) : ViewModel() {
    var rango by mutableStateOf(Rango.HOY)
    var tienda by mutableStateOf<TiendaDto?>(null)
    val lista = Paged(viewModelScope) { p -> repo.ventas(tienda?.idTienda, rango.desde(), rango.hasta(), p) }
}

@Composable
fun VentasScreen(repo: Repository, perfil: Perfil?, onAbrir: (Int) -> Unit) {
    val m = vm { VentasVm(repo) }
    LaunchedEffect(Unit) { if (m.lista.items.isEmpty() && !m.lista.cargando) m.lista.reiniciar() }
    Column {
        Text("Ventas", Modifier.padding(16.dp, 16.dp, 16.dp, 0.dp), style = MaterialTheme.typography.titleLarge)
        SelectorRango(m.rango) { m.rango = it; m.lista.reiniciar() }
        if ((perfil?.tiendas?.size ?: 0) > 1) {
            val opciones = listOf<TiendaDto?>(null) + perfil!!.tiendas
            Selector("Tienda", opciones, m.tienda, { it?.nombre ?: "Todas las tiendas" },
                { m.tienda = it; m.lista.reiniciar() }, Modifier.padding(horizontal = 16.dp))
        }
        ListaPaginada(m.lista, "No hay ventas en este periodo") { v -> FilaVenta(v) { onAbrir(v.idVenta) } }
    }
}

@Composable
private fun FilaVenta(v: VentaResumen, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text("Venta ${v.folio ?: v.idVenta}", style = MaterialTheme.typography.titleSmall)
                Text("${fechaHora(v.fecha)} · ${v.tienda ?: ""}", style = MaterialTheme.typography.bodySmall)
                Text(listOfNotNull(v.formaPago, v.usuario).joinToString(" · "), style = MaterialTheme.typography.bodySmall)
            }
            Column(horizontalAlignment = androidx.compose.ui.Alignment.End) {
                Text(dinero(v.total), style = MaterialTheme.typography.titleMedium)
                if (v.cancelada) Text("CANCELADA", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                if (v.apartado) Text("APARTADO", color = MaterialTheme.colorScheme.tertiary, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VentaDetalleScreen(repo: Repository, id: Int, onAtras: () -> Unit) {
    var intento by remember { mutableStateOf(0) }
    val estado = produceState<Result<VentaDetalle>?>(null, id, intento) {
        value = null
        value = try { Result.success(repo.venta(id)) } catch (e: ApiError) { Result.failure(e) }
    }
    Scaffold(topBar = {
        TopAppBar(title = { Text("Detalle de venta") }, navigationIcon = {
            IconButton(onClick = onAtras) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Atrás") }
        })
    }) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val r = estado.value
            when {
                r == null -> Cargando()
                r.isFailure -> MensajeError(r.exceptionOrNull()?.message ?: "Error") { intento++ }
                else -> {
                    val v = r.getOrThrow()
                    Text("Venta ${v.folio ?: v.idVenta}", style = MaterialTheme.typography.titleLarge)
                    Text("${fechaHora(v.fecha)} · ${v.tienda ?: ""}")
                    Text("Atendió: ${v.usuario ?: "—"} · Pago: ${v.formaPago ?: "—"}")
                    if (v.cancelada) Text("VENTA CANCELADA", color = MaterialTheme.colorScheme.error)
                    v.lineas.forEach { l ->
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp)) {
                                Text(l.producto ?: l.clave ?: "Producto", style = MaterialTheme.typography.titleSmall)
                                val talla = l.talla?.let { " · Talla $it" } ?: ""
                                Text("${cantidad(l.cantidad)} × ${dinero(l.precio)}$talla" + if (l.oferta) " · OFERTA" else "")
                                if ((l.descuento ?: 0.0) > 0) Text("Descuento: ${dinero(l.descuento)}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    Text("Subtotal: ${dinero(v.subTotal)}")
                    if ((v.montoDescuento ?: 0.0) > 0) Text("Descuento: ${dinero(v.montoDescuento)}")
                    Text("Total: ${dinero(v.total)}", style = MaterialTheme.typography.titleLarge)
                    v.observaciones?.takeIf { it.isNotBlank() }?.let { Text("Observaciones: $it") }
                }
            }
        }
    }
}
