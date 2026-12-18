package mx.amxshop.movil.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import mx.amxshop.movil.data.Pagina
import mx.amxshop.movil.data.Perfil
import mx.amxshop.movil.data.Repository
import mx.amxshop.movil.ui.ListaPaginada
import mx.amxshop.movil.ui.Paged
import mx.amxshop.movil.ui.Rango
import mx.amxshop.movil.ui.SelectorRango
import mx.amxshop.movil.ui.dinero
import mx.amxshop.movil.ui.fechaHora
import mx.amxshop.movil.ui.vm

/** Tipos: entradas, transferencias, cortes. */
class MovVm(private val repo: Repository, val tipo: String) : ViewModel() {
    var rango by mutableStateOf(Rango.SEMANA)
    val entradas = Paged(viewModelScope) { p -> repo.entradas(rango.desde(), rango.hasta(), p) }
    val transferencias = Paged(viewModelScope) { p -> repo.transferencias(rango.desde(), rango.hasta(), p) }
    val cortes = Paged(viewModelScope) { p -> repo.cortes(null, rango.desde(), rango.hasta(), p) }

    fun recargar() = when (tipo) {
        "entradas" -> entradas.reiniciar()
        "transferencias" -> transferencias.reiniciar()
        else -> cortes.reiniciar()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MovimientosScreen(repo: Repository, perfil: Perfil?, tipo: String, onAtras: () -> Unit) {
    val m = vm("mov$tipo") { MovVm(repo, tipo) }
    LaunchedEffect(tipo) { m.recargar() }
    val titulo = when (tipo) { "entradas" -> "Entradas de almacén"; "transferencias" -> "Transferencias"; else -> "Cortes de caja" }
    Scaffold(topBar = {
        TopAppBar(title = { Text(titulo) }, navigationIcon = {
            IconButton(onClick = onAtras) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Atrás") }
        })
    }) { pad ->
        Column(Modifier.padding(pad)) {
            SelectorRango(m.rango) { m.rango = it; m.recargar() }
            when (tipo) {
                "entradas" -> ListaPaginada(m.entradas, "Sin entradas en el periodo") { e ->
                    Tarjeta("Entrada ${e.folio ?: e.idEntrada}", "${fechaHora(e.fecha)} · ${e.almacen ?: ""}",
                        listOfNotNull(e.factura?.let { "Factura $it" }, if (e.aCredito) "A crédito" else null).joinToString(" · "), dinero(e.montoTotal))
                }
                "transferencias" -> ListaPaginada(m.transferencias, "Sin transferencias en el periodo") { t ->
                    Tarjeta("${t.origen ?: "?"} → ${t.destino ?: "?"}", "Enviada ${fechaHora(t.fechaEnvio)}",
                        if (t.recibida) "Recibida ${fechaHora(t.fechaRecepcion)}" else "Pendiente de recibir", null)
                }
                else -> ListaPaginada(m.cortes, "Sin cortes en el periodo") { c ->
                    Tarjeta("Corte ${c.folio ?: c.idCajaCorte} · Caja ${c.caja ?: "-"}", "${c.tienda ?: ""} · ${fechaHora(c.inicio)}",
                        (if (c.finalizado) "Cerrado ${fechaHora(c.fin)}" else "Abierto") +
                            " · Gastos ${dinero(c.gasto)}" + (c.diferencia?.let { " · Dif. ${dinero(it)}" } ?: ""), dinero(c.venta))
                }
            }
        }
    }
}

@Composable
private fun Tarjeta(titulo: String, linea2: String, linea3: String, monto: String?) {
    Card(Modifier.fillMaxWidth()) {
        androidx.compose.foundation.layout.Row(Modifier.padding(12.dp), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f)) {
                Text(titulo, style = MaterialTheme.typography.titleSmall)
                Text(linea2, style = MaterialTheme.typography.bodySmall)
                if (linea3.isNotBlank()) Text(linea3, style = MaterialTheme.typography.bodySmall)
            }
            if (monto != null) Text(monto, style = MaterialTheme.typography.titleMedium)
        }
    }
}
