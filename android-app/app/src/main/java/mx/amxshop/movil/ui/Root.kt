package mx.amxshop.movil.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.TextButton
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import mx.amxshop.movil.R
import mx.amxshop.movil.ui.theme.Marca
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import kotlinx.coroutines.launch
import mx.amxshop.movil.data.ApiError
import mx.amxshop.movil.data.Repository
import mx.amxshop.movil.ui.screens.AlmacenScreen
import mx.amxshop.movil.ui.screens.AnalisisScreen
import mx.amxshop.movil.ui.screens.AjustesScreen
import mx.amxshop.movil.ui.screens.ConteoScreen
import mx.amxshop.movil.ui.screens.MasScreen
import mx.amxshop.movil.ui.screens.MovimientosScreen
import mx.amxshop.movil.ui.screens.ResumenScreen
import mx.amxshop.movil.ui.screens.VentaDetalleScreen
import mx.amxshop.movil.ui.screens.VentasScreen

@Composable
fun AmxRoot(repo: Repository) {
    val conectado by repo.session.conectado.collectAsStateWithLifecycle()
    if (!conectado) {
        LoginScreen(repo)
        return
    }
    var listo by remember { mutableStateOf(false) }
    var fallo by remember { mutableStateOf<String?>(null) }
    var intento by remember { mutableStateOf(0) }
    LaunchedEffect(intento) {
        fallo = null
        try {
            listo = repo.restaurarSesion()   // false => la sesión se cerró y se muestra el login
        } catch (e: ApiError) {
            fallo = if (e.estado == 0) e.message else "El servidor no pudo restaurar la sesión. Intente de nuevo."
        }
    }
    when {
        listo -> Principal(repo)
        fallo != null -> Column(Modifier.fillMaxSize().systemBarsPadding().padding(24.dp), Arrangement.Center, Alignment.CenterHorizontally) {
            Text(fallo ?: "", color = MaterialTheme.colorScheme.error)
            Button(onClick = { intento++ }, modifier = Modifier.padding(top = 16.dp)) { Text("Reintentar") }
            TextButton(onClick = { repo.session.cerrar() }) { Text("Iniciar sesión de nuevo") }
        }
        else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
    }
}

@Composable
fun LoginScreen(repo: Repository) {
    var empresa by remember { mutableStateOf("") }
    var usuario by remember { mutableStateOf("") }
    var clave by remember { mutableStateOf("") }
    var cargando by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var mostrarClave by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    // Fondo con los tonos del sistema web (pizarra) y tarjeta blanca con botón azul degradado, como login.xhtml
    Box(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Marca.PizarraOscuro, Marca.Pizarra, Marca.PizarraMedio))),
    ) {
        FondoDinamico(base = null, alfa = 0.55f)
        Column(
            Modifier.fillMaxSize().systemBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.size(104.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
                Image(painterResource(R.drawable.logo_manita), contentDescription = "Mi Sistema Vende Más", modifier = Modifier.height(72.dp))
            }
            Text("Mi Sistema Vende Más", Modifier.padding(top = 16.dp), style = MaterialTheme.typography.headlineSmall, color = Color.White)
            Text("Inicie sesión con su usuario del sistema", Modifier.padding(top = 4.dp, bottom = 20.dp), color = Color(0xFFBDC3C7))
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().widthIn(max = 460.dp),
            ) {
                Column(Modifier.padding(20.dp)) {
                    OutlinedTextField(
                        value = empresa, onValueChange = { empresa = it.filter(Char::isDigit).take(9) },
                        label = { Text("No. de empresa") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color(0xFF2C3E50),      // texto al escribir
                            unfocusedTextColor = Color(0xFF2C3E50),
                            focusedLabelColor = Marca.Azul,
                            unfocusedLabelColor = Color(0xFF7F8C8D),
                            focusedBorderColor = Marca.Azul,
                            unfocusedBorderColor = Color(0xFFB0BEC5),
                            cursorColor = Marca.Azul)
                    )
                    OutlinedTextField(
                        value = usuario, onValueChange = { usuario = it.take(60) },
                        label = { Text("Usuario") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color(0xFF2C3E50),      // texto al escribir
                            unfocusedTextColor = Color(0xFF2C3E50),
                            focusedLabelColor = Marca.Azul,
                            unfocusedLabelColor = Color(0xFF7F8C8D),
                            focusedBorderColor = Marca.Azul,
                            unfocusedBorderColor = Color(0xFFB0BEC5),
                            cursorColor = Marca.Azul)
                    )
                    OutlinedTextField(
                        value = clave, onValueChange = { clave = it.take(200) },
                        label = { Text("Contraseña") }, singleLine = true,
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        visualTransformation = if (mostrarClave) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            IconButton(onClick = { mostrarClave = !mostrarClave }) {
                                Icon(
                                    if (mostrarClave) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (mostrarClave) "Ocultar contraseña" else "Mostrar contraseña",
                                )
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color(0xFF2C3E50),      // texto al escribir
                            unfocusedTextColor = Color(0xFF2C3E50),
                            focusedLabelColor = Marca.Azul,
                            unfocusedLabelColor = Color(0xFF7F8C8D),
                            focusedBorderColor = Marca.Azul,
                            unfocusedBorderColor = Color(0xFFB0BEC5),
                            cursorColor = Marca.Azul)
                    )
                    error?.let { Text(it, color = Marca.Rojo, modifier = Modifier.padding(top = 8.dp)) }
                    val habilitado = !cargando && empresa.isNotEmpty() && usuario.isNotBlank() && clave.isNotEmpty()
                    Box(
                        Modifier.padding(top = 16.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp))
                            .background(
                                if (habilitado) Brush.horizontalGradient(listOf(Marca.AzulBoton, Marca.AzulBotonOscuro))
                                else Brush.horizontalGradient(listOf(Color(0xFFB0BEC5), Color(0xFFB0BEC5))),
                            ),
                    ) {
                        TextButton(
                            onClick = {
                                error = null
                                cargando = true
                                scope.launch {
                                    try {
                                        repo.login(empresa.toInt(), usuario, clave)
                                        clave = ""
                                    } catch (e: ApiError) {
                                        error = e.message
                                    } finally {
                                        cargando = false
                                    }
                                }
                            },
                            enabled = habilitado,
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) { Text(if (cargando) "Entrando..." else "Entrar", color = Color.White, style = MaterialTheme.typography.titleMedium) }
                    }
                }
            }
        }
    }
}

private data class Pestana(val ruta: String, val titulo: String, val icono: androidx.compose.ui.graphics.vector.ImageVector)

@Composable
fun Principal(repo: Repository) {
    val nav = rememberNavController()
    val perfil by repo.session.perfil.collectAsStateWithLifecycle()
    mx.amxshop.movil.ui.screens.PushEfecto(repo, perfil?.pushDisponible == true)
    LaunchedEffect(Unit) {
        try { repo.cargarPerfil() } catch (_: ApiError) { /* se reintenta al navegar; la sesión inválida vuelve al login sola */ }
    }
    val pestanas = listOf(
        Pestana("resumen", "Resumen", Icons.Filled.Home),
        Pestana("ventas", "Ventas", Icons.Filled.ReceiptLong),
        Pestana("analisis", "Análisis", Icons.Filled.BarChart),
        Pestana("almacen", "Almacén", Icons.Filled.Inventory2),
        Pestana("mas", "Más", Icons.Filled.Menu),
    )
    val ruta = nav.currentBackStackEntryAsState().value?.destination?.route

    val esPestana = pestanas.any { it.ruta == ruta }
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
    FondoDinamico(base = null, alfa = if (androidx.compose.foundation.isSystemInDarkTheme()) 0.22f else 0.16f)
    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),   // cada pantalla maneja sus propios márgenes del sistema
        bottomBar = {
            if (pestanas.any { it.ruta == ruta }) {
                NavigationBar {
                    pestanas.forEach { p ->
                        NavigationBarItem(
                            selected = ruta == p.ruta,
                            onClick = {
                                nav.navigate(p.ruta) {
                                    popUpTo("resumen") { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(p.icono, contentDescription = p.titulo) },
                            label = { Text(p.titulo) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding).let { if (esPestana) it.statusBarsPadding() else it }) {
        if (esPestana) BannerSuscripcion(perfil?.suscripcion)
        NavHost(nav, startDestination = "resumen", modifier = Modifier.weight(1f)) {
            composable("resumen") { ResumenScreen(repo, perfil) }
            composable("analisis") { AnalisisScreen(repo, perfil) }
            composable("ventas") { VentasScreen(repo, perfil) { nav.navigate("venta/$it") } }
            composable("venta/{id}", listOf(navArgument("id") { type = NavType.IntType })) {
                VentaDetalleScreen(repo, it.arguments!!.getInt("id")) { nav.popBackStack() }
            }
            composable("almacen") { AlmacenScreen(repo, perfil) { id -> nav.navigate("ajustes/$id") } }
            composable("ajustes/{id}", listOf(navArgument("id") { type = NavType.IntType })) {
                AjustesScreen(repo, it.arguments!!.getInt("id")) { nav.popBackStack() }
            }
            composable("mas") { MasScreen(repo, perfil, onIr = { nav.navigate(it) }) }
            composable("mov/{tipo}", listOf(navArgument("tipo") { type = NavType.StringType })) {
                MovimientosScreen(repo, perfil, it.arguments!!.getString("tipo").orEmpty()) { nav.popBackStack() }
            }
            composable("conteo") { ConteoScreen(repo, perfil) { nav.popBackStack() } }
        }
        }
    }
    }
}

/** Aviso de vencimiento de la suscripción (15, 7, 3, 1 y 0 días, y periodo de gracia). */
@Composable
private fun BannerSuscripcion(a: mx.amxshop.movil.data.AvisoSuscripcion?) {
    val texto = a?.mensaje ?: return
    val (fondo, tinta) = when (a.nivel) {
        "danger" -> androidx.compose.ui.graphics.Color(0xFFFEE2E2) to androidx.compose.ui.graphics.Color(0xFF991B1B)
        "warning" -> androidx.compose.ui.graphics.Color(0xFFFEF3C7) to androidx.compose.ui.graphics.Color(0xFF92400E)
        else -> androidx.compose.ui.graphics.Color(0xFFDBEAFE) to androidx.compose.ui.graphics.Color(0xFF1E40AF)
    }
    androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth().background(fondo).padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(texto, color = tinta, style = MaterialTheme.typography.bodyMedium)
    }
}
