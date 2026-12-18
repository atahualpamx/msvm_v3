package mx.amxshop.movil.ui

import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import mx.amxshop.movil.ui.theme.Marca

private data class Mancha(val color: Color, val fx: Int, val fy: Int, val fase: Float, val ax: Float, val ay: Float, val radio: Float)

private val Manchas = listOf(
    Mancha(Marca.Azul, 1, 2, 0.0f, 0.38f, 0.30f, 0.70f),
    Mancha(Marca.Turquesa, 2, 1, 1.7f, 0.40f, 0.34f, 0.62f),
    Mancha(Color(0xFF8E6BD8), 1, 1, 3.4f, 0.34f, 0.38f, 0.58f),
    Mancha(Color(0xFF1F8FBF), 2, 3, 5.0f, 0.42f, 0.28f, 0.50f),
)

/**
 * Fondo dinámico tipo "malla de degradados": manchas de color de la marca que se desplazan despacio.
 * Si [base] es null no pinta fondo propio (se usa sobre otro degradado). Respeta el ajuste del sistema
 * "Quitar animaciones": en ese caso queda quieto.
 */
@Composable
fun FondoDinamico(modifier: Modifier = Modifier.fillMaxSize(), base: Color?, alfa: Float) {
    val ctx = LocalContext.current
    val animar = remember {
        runCatching { Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f }.getOrDefault(true)
    }
    val t: State<Float> = if (animar) {
        rememberInfiniteTransition(label = "fondo").animateFloat(
            initialValue = 0f, targetValue = (2 * Math.PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(48_000, easing = LinearEasing), RepeatMode.Restart), label = "t",
        )
    } else remember { mutableFloatStateOf(0.8f) }

    Canvas(modifier) {
        base?.let { drawRect(it) }
        val w = size.width
        val h = size.height
        val lado = max(w, h)
        val tt = t.value   // se lee aquí: solo se vuelve a dibujar, no a recomponer
        Manchas.forEach { m ->
            val c = Offset(
                w * (0.5f + m.ax * sin(tt * m.fx + m.fase)),
                h * (0.5f + m.ay * cos(tt * m.fy + m.fase)),
            )
            val r = lado * m.radio
            drawCircle(
                brush = Brush.radialGradient(listOf(m.color.copy(alpha = alfa), Color.Transparent), center = c, radius = r),
                radius = r, center = c,
            )
        }
    }
}
