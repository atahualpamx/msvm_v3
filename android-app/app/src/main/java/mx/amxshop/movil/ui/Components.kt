package mx.amxshop.movil.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun Cargando(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}

@Composable
fun MensajeError(texto: String, onReintentar: (() -> Unit)? = null) {
    Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(texto, color = MaterialTheme.colorScheme.error)
        if (onReintentar != null) TextButton(onClick = onReintentar) { Text("Reintentar") }
    }
}

@Composable
fun SelectorRango(actual: Rango, onCambio: (Rango) -> Unit) {
    Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Rango.values().forEach { r ->
            FilterChip(selected = r == actual, onClick = { onCambio(r) }, label = { Text(r.etiqueta) })
        }
    }
}

/** Lista desplegable genérica; [seleccion] null = nada elegido. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> Selector(
    etiqueta: String,
    opciones: List<T>,
    seleccion: T?,
    texto: (T) -> String,
    onElegir: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    var abierto by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = abierto, onExpandedChange = { abierto = it }, modifier = modifier) {
        OutlinedTextField(
            value = seleccion?.let(texto) ?: "",
            onValueChange = {},
            readOnly = true,
            label = { Text(etiqueta) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = abierto) },
            modifier = Modifier.menuAnchor().fillMaxWidth(),
        )
        ExposedDropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            opciones.forEach { o ->
                DropdownMenuItem(text = { Text(texto(o)) }, onClick = { onElegir(o); abierto = false })
            }
        }
    }
}

/** Lista paginada: muestra cargando/errores y el botón "Cargar más". */
@Composable
fun <T> ListaPaginada(paged: Paged<T>, vacioTexto: String, modifier: Modifier = Modifier, fila: @Composable (T) -> Unit) {
    LazyColumn(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
        items(paged.items) { fila(it) }
        pie(paged, vacioTexto)
    }
}

private fun <T> LazyListScope.pie(paged: Paged<T>, vacioTexto: String) {
    item {
        when {
            paged.cargando -> Cargando()
            paged.error != null -> MensajeError(paged.error!!) { paged.siguiente() }
            paged.vacio -> Text(vacioTexto, Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            paged.hayMas -> Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Button(onClick = { paged.siguiente() }) { Text("Cargar más") }
            }
        }
    }
}
