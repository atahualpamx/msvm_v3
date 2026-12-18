package mx.amxshop.movil.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Paleta del sistema web (amxstyle.css / styles.css) y del logotipo. */
object Marca {
    val Pizarra = Color(0xFF2C3E50)      // menú lateral
    val PizarraOscuro = Color(0xFF1A252F) // pie / fondos oscuros
    val PizarraMedio = Color(0xFF34495E)
    val Azul = Color(0xFF2980B9)         // acento del sistema
    val AzulBoton = Color(0xFF007BFF)    // botón de login web
    val AzulBotonOscuro = Color(0xFF0056B3)
    val Verde = Color(0xFF27AE60)
    val Rojo = Color(0xFFE74C3C)
    val Turquesa = Color(0xFF00A0B0)     // manita del logotipo
    val Marino = Color(0xFF003452)       // círculo del logotipo
}

private val Claro = lightColorScheme(
    primary = Marca.Azul, onPrimary = Color.White,
    primaryContainer = Color(0xFFEBF5FB), onPrimaryContainer = Color(0xFF1F618D),
    secondary = Marca.Turquesa, onSecondary = Color.White,
    tertiary = Marca.Verde, onTertiary = Color.White,
    error = Marca.Rojo,
    background = Color(0xFFF4F6F8), surface = Color.White,
    onBackground = Marca.Pizarra, onSurface = Marca.Pizarra,
    surfaceVariant = Color(0xFFE5EAEF), onSurfaceVariant = Marca.PizarraMedio,
)
private val Oscuro = darkColorScheme(
    primary = Color(0xFF5DADE2), onPrimary = Marca.PizarraOscuro,
    primaryContainer = Marca.PizarraMedio, onPrimaryContainer = Color(0xFFEBF5FB),
    secondary = Color(0xFF4DD0DC), tertiary = Color(0xFF58D68D),
    error = Color(0xFFFF8A80),
    background = Marca.PizarraOscuro, surface = Marca.Pizarra,
    onBackground = Color(0xFFECF0F1), onSurface = Color(0xFFECF0F1),
    surfaceVariant = Marca.PizarraMedio, onSurfaceVariant = Color(0xFFBDC3C7),
)

@Composable
fun AmxTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Oscuro else Claro, content = content)
}
