package mx.amxshop.movil.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import mx.amxshop.movil.data.ApiError
import mx.amxshop.movil.data.Perfil
import mx.amxshop.movil.data.Repository
import mx.amxshop.movil.data.Resumen
import mx.amxshop.movil.data.TiendaDto
import mx.amxshop.movil.ui.Cargando
import mx.amxshop.movil.ui.MensajeError
import mx.amxshop.movil.ui.Rango
import mx.amxshop.movil.ui.Selector
import mx.amxshop.movil.ui.SelectorRango
import mx.amxshop.movil.ui.dinero
import mx.amxshop.movil.ui.vm

class ResumenVm(private val repo: Repository) : ViewModel() {
    var rango by mutableStateOf(Rango.SEMANA)
    var tienda by mutableStateOf<TiendaDto?>(null)
    var datos by mutableStateOf<Resumen?>(null)
    var cargando by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    private var job: Job? = null

    fun cargar() {
        job?.cancel()
        cargando = true
        error = null
        job = viewModelScope.launch {
            try {
                datos = repo.resumen(tienda?.idTienda, rango.desde(), rango.hasta())
            } catch (e: ApiError) {
                error = e.message
            } finally {
                cargando = false
            }
        }
    }
}

@Composable
fun ResumenScreen(repo: Repository, perfil: Perfil?) {
    val m = vm { ResumenVm(repo) }
    androidx.compose.runtime.LaunchedEffect(Unit) { if (m.datos == null) m.cargar() }
    Column(Modifier.verticalScroll(rememberScrollState())) {
        Row(Modifier.padding(16.dp, 16.dp, 16.dp, 0.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            mx.amxshop.movil.ui.LogoEmpresa(48.dp)
            Column(Modifier.padding(start = 12.dp)) {
                perfil?.let { Text("Hola, ${it.nombreUsuario}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                Text(perfil?.empresa ?: "Resumen", style = MaterialTheme.typography.titleLarge)
            }
        }
        SelectorRango(m.rango) { m.rango = it; m.cargar() }
        if ((perfil?.tiendas?.size ?: 0) > 1) {
            val opciones = listOf<TiendaDto?>(null) + perfil!!.tiendas
            Selector("Tienda", opciones, m.tienda, { it?.nombre ?: "Todas las tiendas" },
                { m.tienda = it; m.cargar() }, Modifier.padding(horizontal = 16.dp))
        }
        when {
            m.cargando && m.datos == null -> Cargando()
            m.error != null -> MensajeError(m.error!!) { m.cargar() }
            else -> m.datos?.let { Contenido(it) }
        }
    }
}

@Composable
private fun Contenido(r: Resumen) {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Kpi("Ventas", dinero(r.total), Modifier.weight(1f))
            Kpi("No. de ventas", r.numVentas.toString(), Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Kpi("Ticket promedio", dinero(r.ticketPromedio), Modifier.weight(1f))
            Kpi("Canceladas", r.canceladas.toString(), Modifier.weight(1f))
        }
        if (r.porDia.size > 1) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("Ventas por día", style = MaterialTheme.typography.titleSmall)
                    Barras(r.porDia.map { it.total })
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(r.porDia.first().etiqueta.takeLast(5), style = MaterialTheme.typography.labelSmall)
                        Text(r.porDia.last().etiqueta.takeLast(5), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
        Lista("Por forma de pago", r.porFormaPago.map { Triple(it.etiqueta, it.num, it.total) })
        if (r.porTienda.size > 1) Lista("Por tienda", r.porTienda.map { Triple(it.etiqueta, it.num, it.total) })
    }
}

@Composable
private fun Kpi(titulo: String, valor: String, modifier: Modifier) {
    Card(modifier) {
        Column(Modifier.padding(12.dp)) {
            Text(titulo, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(valor, style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
private fun Lista(titulo: String, filas: List<Triple<String, Long, Double>>) {
    if (filas.isEmpty()) return
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(titulo, style = MaterialTheme.typography.titleSmall)
            filas.forEach { (n, c, t) ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("$n ($c)")
                    Text(dinero(t))
                }
            }
        }
    }
}

@Composable
private fun Barras(valores: List<Double>) {
    val color = MaterialTheme.colorScheme.primary
    val max = (valores.maxOrNull() ?: 0.0).coerceAtLeast(1.0)
    Canvas(Modifier.fillMaxWidth().height(120.dp).padding(vertical = 8.dp)) {
        val n = valores.size
        val ancho = size.width / (n * 1.5f)
        valores.forEachIndexed { i, v ->
            val alto = (v / max).toFloat() * size.height
            drawRect(color, topLeft = Offset(i * ancho * 1.5f + ancho * 0.25f, size.height - alto), size = Size(ancho, alto))
        }
    }
}
