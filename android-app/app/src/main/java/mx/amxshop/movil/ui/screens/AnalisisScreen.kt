package mx.amxshop.movil.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import mx.amxshop.movil.data.AnProducto
import mx.amxshop.movil.data.Analisis
import mx.amxshop.movil.data.ApiError
import mx.amxshop.movil.data.Perfil
import mx.amxshop.movil.data.Repository
import mx.amxshop.movil.data.TiendaDto
import mx.amxshop.movil.ui.Cargando
import mx.amxshop.movil.ui.MensajeError
import mx.amxshop.movil.ui.Rango
import mx.amxshop.movil.ui.Selector
import mx.amxshop.movil.ui.SelectorRango
import mx.amxshop.movil.ui.cantidad
import mx.amxshop.movil.ui.dinero
import mx.amxshop.movil.ui.theme.Marca
import mx.amxshop.movil.ui.vm

class AnalisisVm(private val repo: Repository) : ViewModel() {
    var rango by mutableStateOf(Rango.MES)
    var tienda by mutableStateOf<TiendaDto?>(null)
    var metrica by mutableStateOf("INGRESO")
    var datos by mutableStateOf<Analisis?>(null)
    var cargando by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    private var job: Job? = null

    fun cargar() {
        job?.cancel()
        cargando = true
        error = null
        job = viewModelScope.launch {
            try {
                datos = repo.analisis(tienda?.idTienda, rango.desde(), rango.hasta(), metrica)
            } catch (e: ApiError) {
                error = e.message
            } finally {
                cargando = false
            }
        }
    }
}

private val ColA = Marca.Verde
private val ColB = Color(0xFFF39C12)
private val ColC = Marca.Rojo

@Composable
fun AnalisisScreen(repo: Repository, perfil: Perfil?) {
    val m = vm { AnalisisVm(repo) }
    LaunchedEffect(Unit) { if (m.datos == null) m.cargar() }
    Column(Modifier.verticalScroll(rememberScrollState())) {
        Text("Análisis de salidas", Modifier.padding(16.dp, 16.dp, 16.dp, 0.dp), style = MaterialTheme.typography.titleLarge)
        SelectorRango(m.rango) { m.rango = it; m.cargar() }
        if ((perfil?.tiendas?.size ?: 0) > 1) {
            Selector("Tienda", perfil!!.tiendas, m.tienda ?: perfil.tiendas.first(), { it.nombre ?: "Tienda ${it.idTienda}" },
                { m.tienda = it; m.cargar() }, Modifier.padding(horizontal = 16.dp))
        }
        when {
            m.cargando && m.datos == null -> Cargando()
            m.error != null -> MensajeError(m.error!!) { m.cargar() }
            else -> m.datos?.let { Contenido(it, m) }
        }
    }
}

@Composable
private fun Contenido(a: Analisis, m: AnalisisVm) {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("${a.tienda} · ${a.desde} a ${a.hasta}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        val k = a.kpi
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Kpi("Ingresos", dinero(k.ingreso), k.variacionIngreso?.let { "%+.1f%% vs periodo previo".format(it) }, Modifier.weight(1f))
            Kpi("Ticket promedio", dinero(k.ticket), "${k.ventas} ventas", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Kpi("Cobertura", k.cobertura?.let { "%.0f días".format(it) } ?: "—", "inventario / ventas", Modifier.weight(1f))
            Kpi("Productos clase A", k.productosA.toString(), "80% de los ingresos", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Kpi("Agotados", k.agotados.toString(), "con ventas", Modifier.weight(1f), if (k.agotados > 0) ColC else null)
            Kpi("En riesgo", k.enRiesgo.toString(), "por comprar", Modifier.weight(1f), if (k.enRiesgo > 0) ColB else null)
            Kpi("Sin movim.", k.sinMovimiento.toString(), "con existencia", Modifier.weight(1f))
        }

        Tarjeta("Ventas por mes") {
            val h = a.historia
            if (h.ingresos.isEmpty()) Vacio() else {
                GraficaVentasMes(h.ingresos, h.unidades)
                Etiquetas(h.etiquetas.first(), h.etiquetas.last())
                Leyenda(listOf("Ingresos" to MaterialTheme.colorScheme.primary, "Unidades" to MaterialTheme.colorScheme.tertiary))
            }
        }

        Tarjeta("Pareto: productos que más venden") {
            if (a.top.isEmpty()) Vacio() else {
                GraficaPareto(a.top)
                a.top.forEachIndexed { i, p ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${i + 1}. ${p.producto}", Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
                        Text("${dinero(p.ingreso)} · ${"%.0f".format(p.acumulado)}%", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        Tarjeta("Clasificación ABC") {
            val x = a.abc
            if (x.a + x.b + x.c == 0) Vacio() else {
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Dona(listOf(x.ingresoA, x.ingresoB, x.ingresoC), listOf(ColA, ColB, ColC), Modifier.size(120.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        FilaAbc("A", ColA, x.a, x.ingresoA)
                        FilaAbc("B", ColB, x.b, x.ingresoB)
                        FilaAbc("C", ColC, x.c, x.ingresoC)
                    }
                }
            }
        }

        Tarjeta("Rotación: vendido vs existencia") {
            if (a.rotacion.isEmpty()) Vacio() else {
                val max = a.rotacion.maxOf { maxOf(it.unidades, it.existencia) }.coerceAtLeast(1.0)
                a.rotacion.forEach { p -> FilaRotacion(p, max) }
                Leyenda(listOf("Vendido" to MaterialTheme.colorScheme.primary, "Existencia" to MaterialTheme.colorScheme.secondary))
            }
        }

        Tarjeta("Proyección") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(m.metrica == "INGRESO", { m.metrica = "INGRESO"; m.cargar() }, { Text("Ingresos") })
                FilterChip(m.metrica == "UNIDADES", { m.metrica = "UNIDADES"; m.cargar() }, { Text("Unidades") })
            }
            val p = a.proyeccion
            if (p.real.size < 2) Vacio() else {
                GraficaProyeccion(p.real, p.pronostico, p.escenario)
                Etiquetas(p.etiquetas.first(), p.etiquetas.last())
                Leyenda(listOf("Real" to MaterialTheme.colorScheme.primary, "Pronóstico" to ColA, "Escenario (+2%/mes)" to ColB))
                Text(
                    if (p.usaEstacionalidad) "Pronóstico con tendencia y estacionalidad." else "Pronóstico por tendencia (con 24+ meses se añade estacionalidad).",
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Tarjeta("Qué comprar") {
            if (a.comprar.isEmpty()) Text("Sin productos por reabastecer.", style = MaterialTheme.typography.bodySmall) else {
                a.comprar.forEach { c ->
                    val col = if (c.nivel == "AGOTADO") ColC else if (c.nivel == "CRITICO") ColB else MaterialTheme.colorScheme.secondary
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.padding(top = 5.dp).size(10.dp).background(col, RoundedCornerShape(5.dp)))
                        Column(Modifier.weight(1f)) {
                            Text(c.producto, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "Existencia ${cantidad(c.existencia)} · vende ${"%.1f".format(c.demandaDiaria)}/día · " +
                                    (c.diasInventario?.let { "alcanza ${"%.0f".format(it)} d" } ?: "sin ventas"),
                                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text("Comprar ${c.sugerida}", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        Tarjeta("Sin movimiento (${m.datos?.kpi?.sinMovimiento ?: 0})") {
            if (a.sinMovimiento.isEmpty()) Text("Todo el inventario tiene movimiento.", style = MaterialTheme.typography.bodySmall) else {
                a.sinMovimiento.forEach { p ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text(p.producto, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
                            Text("Última venta: ${p.ultimaVenta ?: "sin ventas en el último año"}", style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("${cantidad(p.existencia)} pzas", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------ componentes

@Composable
private fun Kpi(titulo: String, valor: String, nota: String?, modifier: Modifier, acento: Color? = null) {
    Card(modifier) {
        Column(Modifier.padding(12.dp)) {
            Text(titulo, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(valor, style = MaterialTheme.typography.titleLarge, color = acento ?: MaterialTheme.colorScheme.onSurface)
            nota?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}

@Composable
private fun Tarjeta(titulo: String, contenido: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(titulo, style = MaterialTheme.typography.titleSmall)
            contenido()
        }
    }
}

@Composable
private fun Vacio() = Text("Sin datos en el periodo.", style = MaterialTheme.typography.bodySmall)

@Composable
private fun Etiquetas(ini: String, fin: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(ini, style = MaterialTheme.typography.labelSmall)
        Text(fin, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun Leyenda(items: List<Pair<String, Color>>) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items.forEach { (t, c) ->
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(Modifier.size(10.dp).background(c, RoundedCornerShape(2.dp)))
                Text(t, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun FilaAbc(clase: String, color: Color, n: Int, ingreso: Double) {
    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(12.dp).background(color, RoundedCornerShape(2.dp)))
        Text("$clase: $n productos · ${dinero(ingreso)}", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun FilaRotacion(p: AnProducto, max: Double) {
    val vendido = MaterialTheme.colorScheme.primary
    val existencia = MaterialTheme.colorScheme.secondary
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(p.producto, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
            Text(p.diasInventario?.let { "${"%.0f".format(it)} días" } ?: "—", style = MaterialTheme.typography.labelSmall)
        }
        Canvas(Modifier.fillMaxWidth().height(14.dp)) {
            val w1 = (p.unidades / max).toFloat() * size.width
            val w2 = (p.existencia / max).toFloat() * size.width
            drawRect(vendido, Offset(0f, 0f), Size(w1.coerceAtLeast(1f), size.height / 2 - 1f))
            drawRect(existencia, Offset(0f, size.height / 2 + 1f), Size(w2.coerceAtLeast(1f), size.height / 2 - 1f))
        }
    }
}

// ------------------------------------------------------------------ gráficas (Canvas)

@Composable
private fun GraficaVentasMes(ingresos: List<Double>, unidades: List<Double>) {
    val barra = MaterialTheme.colorScheme.primary
    val linea = MaterialTheme.colorScheme.tertiary
    val ejes = MaterialTheme.colorScheme.outlineVariant
    Canvas(Modifier.fillMaxWidth().height(160.dp).padding(vertical = 6.dp)) {
        base(ejes)
        val n = ingresos.size
        val maxI = ingresos.maxOrNull()?.coerceAtLeast(1.0) ?: 1.0
        val paso = size.width / n
        ingresos.forEachIndexed { i, v ->
            val alto = (v / maxI).toFloat() * size.height
            drawRect(barra.copy(alpha = 0.8f), Offset(i * paso + paso * 0.15f, size.height - alto), Size(paso * 0.7f, alto))
        }
        val maxU = unidades.maxOrNull()?.coerceAtLeast(1.0) ?: 1.0
        val ruta = Path()
        unidades.forEachIndexed { i, v ->
            val x = i * paso + paso / 2
            val y = size.height - (v / maxU).toFloat() * size.height
            if (i == 0) ruta.moveTo(x, y) else ruta.lineTo(x, y)
        }
        drawPath(ruta, linea, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
    }
}

@Composable
private fun GraficaPareto(top: List<AnProducto>) {
    val barra = MaterialTheme.colorScheme.primary
    val linea = ColB
    val ejes = MaterialTheme.colorScheme.outlineVariant
    Canvas(Modifier.fillMaxWidth().height(160.dp).padding(vertical = 6.dp)) {
        base(ejes)
        val n = top.size
        val max = top.maxOf { it.ingreso }.coerceAtLeast(1.0)
        val paso = size.width / n
        top.forEachIndexed { i, p ->
            val alto = (p.ingreso / max).toFloat() * size.height
            drawRect(barra.copy(alpha = 0.85f), Offset(i * paso + paso * 0.15f, size.height - alto), Size(paso * 0.7f, alto))
        }
        val ruta = Path()
        top.forEachIndexed { i, p ->
            val x = i * paso + paso / 2
            val y = size.height - (p.acumulado / 100.0).toFloat().coerceIn(0f, 1f) * size.height
            if (i == 0) ruta.moveTo(x, y) else ruta.lineTo(x, y)
            drawCircle(linea, 3.dp.toPx(), Offset(x, y))
        }
        drawPath(ruta, linea, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
        // referencia del 80 %
        val y80 = size.height * 0.2f
        drawLine(ejes, Offset(0f, y80), Offset(size.width, y80), 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f)))
    }
}

@Composable
private fun GraficaProyeccion(real: List<Double>, pron: List<Double>, esc: List<Double>) {
    val cReal = MaterialTheme.colorScheme.primary
    val ejes = MaterialTheme.colorScheme.outlineVariant
    // real = historia; pron/esc = meses futuros
    val todos = real + pron + esc
    val max = todos.maxOrNull()?.coerceAtLeast(1.0) ?: 1.0
    val total = real.size + pron.size
    Canvas(Modifier.fillMaxWidth().height(170.dp).padding(vertical = 6.dp)) {
        base(ejes)
        val paso = if (total > 1) size.width / (total - 1) else size.width
        fun punto(i: Int, v: Double) = Offset(i * paso, size.height - (v / max).toFloat() * size.height)
        fun serie(valores: List<Double>, desde: Int, color: Color, punteada: Boolean) {
            if (valores.isEmpty()) return
            val ruta = Path()
            valores.forEachIndexed { k, v ->
                val o = punto(desde + k, v)
                if (k == 0) ruta.moveTo(o.x, o.y) else ruta.lineTo(o.x, o.y)
            }
            drawPath(
                ruta, color,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, pathEffect = if (punteada) PathEffect.dashPathEffect(floatArrayOf(14f, 10f)) else null),
            )
        }
        serie(real, 0, cReal, false)
        // se une con el último dato real para que no quede hueco
        val ultimo = real.last()
        serie(listOf(ultimo) + pron, real.size - 1, ColA, true)
        serie(listOf(ultimo) + esc, real.size - 1, ColB, true)
        val xs = punto(real.size - 1, 0.0).x
        drawLine(ejes, Offset(xs, 0f), Offset(xs, size.height), 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 6f)))
    }
}

@Composable
private fun Dona(valores: List<Double>, colores: List<Color>, modifier: Modifier) {
    Canvas(modifier) {
        val total = valores.sum()
        if (total <= 0) return@Canvas
        val grosor = size.minDimension * 0.22f
        val lado = size.minDimension - grosor
        var inicio = -90f
        valores.forEachIndexed { i, v ->
            val barrido = (v / total * 360.0).toFloat()
            drawArc(
                colores[i], inicio, barrido - 1f, false,
                topLeft = Offset(grosor / 2, grosor / 2), size = Size(lado, lado), style = Stroke(width = grosor),
            )
            inicio += barrido
        }
    }
}

private fun DrawScope.base(color: Color) {
    drawLine(color, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx())
    drawLine(color, Offset(0f, 0f), Offset(0f, size.height), 1.dp.toPx())
}
