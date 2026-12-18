package mx.amxshop.movil.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import mx.amxshop.movil.data.ApiError
import mx.amxshop.movil.data.Pagina
import java.text.NumberFormat
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val MXN: NumberFormat = NumberFormat.getCurrencyInstance(Locale("es", "MX"))
private val FECHA_HORA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yy HH:mm")

@Composable
inline fun <reified T : ViewModel> vm(key: String? = null, crossinline crear: () -> T): T =
    viewModel(key = key, factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <V : ViewModel> create(modelClass: Class<V>): V = crear() as V
    })

fun dinero(v: Double?): String = if (v == null) "—" else MXN.format(v)

/** 12.0 -> "12"; 12.5 -> "12.5" */
fun cantidad(v: Double?): String = when {
    v == null -> "—"
    v == Math.floor(v) -> v.toLong().toString()
    else -> "%.3f".format(Locale.US, v).trimEnd('0').trimEnd('.')
}

fun fechaHora(iso: String?): String = try {
    if (iso == null) "—" else OffsetDateTime.parse(iso).format(FECHA_HORA)
} catch (_: Exception) {
    iso ?: "—"
}

enum class Rango(val etiqueta: String, val dias: Long) {
    HOY("Hoy", 0), SEMANA("7 días", 6), MES("30 días", 29);

    fun desde(): String = LocalDate.now().minusDays(dias).toString()
    fun hasta(): String = LocalDate.now().toString()
}

/** Lista paginada con "cargar más". Un reinicio descarta las respuestas atrasadas de la consulta anterior. */
class Paged<T>(private val scope: CoroutineScope, private val cargar: suspend (Int) -> Pagina<T>) {
    var items by mutableStateOf(listOf<T>())
        private set
    var cargando by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var hayMas by mutableStateOf(false)
        private set
    var vacio by mutableStateOf(false)
        private set

    private var pagina = 0
    private var generacion = 0

    fun reiniciar() {
        generacion++
        pagina = 0
        items = emptyList()
        hayMas = false
        vacio = false
        error = null
        cargando = false
        siguiente()
    }

    fun siguiente() {
        if (cargando) return
        val g = generacion
        cargando = true
        scope.launch {
            try {
                val r = cargar(pagina)
                if (g == generacion) {
                    items = items + r.items
                    hayMas = r.hayMas
                    pagina++
                    error = null
                    vacio = items.isEmpty()
                }
            } catch (e: ApiError) {
                if (g == generacion) error = e.message
            } finally {
                if (g == generacion) cargando = false
            }
        }
    }
}

/** Atajo para ViewModels: lanza y atrapa ApiError. */
fun ViewModel.lanzar(onError: (String) -> Unit, bloque: suspend () -> Unit) {
    viewModelScope.launch {
        try {
            bloque()
        } catch (e: ApiError) {
            onError(e.message ?: "Error")
        }
    }
}
