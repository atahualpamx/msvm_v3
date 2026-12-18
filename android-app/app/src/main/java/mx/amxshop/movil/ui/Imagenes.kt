package mx.amxshop.movil.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import mx.amxshop.movil.BuildConfig
import mx.amxshop.movil.R

// Las imágenes salen del API (con el mismo token de la sesión, vía el cliente HTTP de AmxApp) y solo son de la empresa del usuario.

/** Foto del producto; si no tiene (o no se puede cargar) muestra un ícono. */
@Composable
fun ImagenProducto(idProducto: Int?, tamano: Dp, px: Int = 256, modifier: Modifier = Modifier) {
    val forma = RoundedCornerShape(10.dp)
    val base = modifier.size(tamano).clip(forma).background(MaterialTheme.colorScheme.surfaceVariant)
    @Composable fun hueco() = Box(base, contentAlignment = Alignment.Center) {
        Icon(Icons.Filled.Inventory2, null, Modifier.size(tamano / 2), tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
    }
    if (idProducto == null) {
        hueco()
        return
    }
    SubcomposeAsyncImage(
        model = "${BuildConfig.BASE_URL}v1/productos/$idProducto/imagen?px=$px",
        contentDescription = null,
        modifier = base,
        contentScale = ContentScale.Crop,
        loading = { Box(Modifier.size(tamano)) },
        error = { hueco() },
    )
}

/** Logotipo de la empresa del usuario; si no tiene, se usa la manita de Mi Sistema Vende Más. */
@Composable
fun LogoEmpresa(tamano: Dp, modifier: Modifier = Modifier) {
    val forma = RoundedCornerShape(12.dp)
    val marco = modifier.size(tamano).clip(forma).background(Color.White).padding(4.dp)
    @Composable fun respaldo() = Image(painterResource(R.drawable.logo_manita), null, marco, contentScale = ContentScale.Fit)
    SubcomposeAsyncImage(
        model = "${BuildConfig.BASE_URL}v1/empresa/logo?px=${(tamano.value * 4).toInt().coerceIn(128, 512)}",
        contentDescription = "Logotipo de la empresa",
        modifier = marco,
        contentScale = ContentScale.Fit,
        loading = { Box(Modifier.size(tamano)) },
        error = { respaldo() },
    )
}
