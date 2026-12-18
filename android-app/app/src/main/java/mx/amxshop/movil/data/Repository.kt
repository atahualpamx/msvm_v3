package mx.amxshop.movil.data

import android.os.Build
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException

/** Error ya traducido a un mensaje para el usuario. [codigo] es el código del API ("conflicto", "sin_permiso", ...). */
class ApiError(val estado: Int, val codigo: String, mensaje: String) : Exception(mensaje)

/** Ejecuta una llamada y convierte los fallos de red/HTTP en [ApiError] con mensajes claros. */
suspend fun <T> llamar(bloque: suspend () -> T): T {
    try {
        return bloque()
    } catch (e: HttpException) {
        val cuerpo = try { e.response()?.errorBody()?.string() } catch (_: Exception) { null }
        val err = cuerpo?.let { runCatching { JsonApi.decodeFromString(ErrorApi.serializer(), it) }.getOrNull() }
        val msg = err?.mensaje?.takeIf { it.isNotBlank() } ?: when (e.code()) {
            401 -> "Su sesión expiró. Inicie sesión de nuevo."
            403 -> "No tiene permiso para esta operación."
            404 -> "No se encontró lo solicitado."
            429 -> "Demasiados intentos. Espere unos minutos."
            in 500..599 -> "El servidor no está disponible por ahora."
            else -> "No se pudo completar la operación (${e.code()})."
        }
        throw ApiError(e.code(), err?.error ?: "http_${e.code()}", msg)
    } catch (e: java.net.UnknownServiceException) {
        // OkHttp lo lanza cuando la URL es http:// y la configuración de red solo permite HTTPS
        throw ApiError(0, "http_no_permitido", "La app solo permite conexiones HTTPS (en depuración, solo http://10.0.2.2). Revise la URL del servidor.")
    } catch (e: java.net.ConnectException) {
        throw ApiError(0, "sin_conexion", "No se pudo conectar al servidor (${e.message ?: "conexión rechazada"}). Verifique que esté encendido y la URL.")
    } catch (e: javax.net.ssl.SSLException) {
        throw ApiError(0, "ssl", "Error de certificado/HTTPS con el servidor: ${e.message ?: ""}")
    } catch (e: IOException) {
        throw ApiError(0, "sin_conexion", "Sin conexión con el servidor. Revise su internet.")
    } catch (e: SerializationException) {
        throw ApiError(0, "respuesta_invalida", "Respuesta inesperada del servidor.")
    }
}

class Repository(private val net: Network, val session: SessionManager) {

    private val api get() = net.api

    private val dispositivo: String = "${Build.MANUFACTURER} ${Build.MODEL}".take(60)

    suspend fun login(empresa: Int, usuario: String, password: String) {
        val s = llamar { api.login(LoginRequest(empresa, usuario.trim(), password, dispositivo)) }
        session.iniciar(s)
    }

    // ------------------------------------------------------------------ notificaciones push

    private val kToken = "fcm_token"

    /** Obtiene el token de Firebase de este teléfono y lo registra en el servidor para el usuario actual. */
    suspend fun pushSincronizar(): PushPrefs? {
        val t = mx.amxshop.movil.push.Notificaciones.token() ?: return null
        return pushRegistrar(t)
    }

    /** Firebase cambió el token: si hay sesión, se registra el nuevo. */
    suspend fun pushNuevoToken(token: String) {
        if (session.conectado.value) pushRegistrar(token)
    }

    private suspend fun pushRegistrar(token: String): PushPrefs {
        val p = llamar { api.pushRegistro(PushIn(token, dispositivo)) }
        session.guardarAux(kToken, token)
        return p
    }

    suspend fun pushPreferencias(): PushPrefs? {
        val t = session.leerAux(kToken) ?: return null
        return llamar { api.pushPreferencias(t) }
    }

    suspend fun pushGuardar(venta: Boolean?, corte: Boolean?): PushPrefs? {
        val t = session.leerAux(kToken) ?: return null
        return llamar { api.pushGuardar(PushIn(t, venta = venta, corte = corte)) }
    }

    /** Quita este teléfono de las notificaciones del usuario (al cerrar sesión). */
    private suspend fun pushBaja() {
        val t = session.leerAux(kToken) ?: return
        try {
            llamar { api.pushBaja(PushIn(t)) }
        } catch (_: ApiError) {
            // si no hay red, el servidor lo depura cuando Firebase rechace el token
        }
        session.borrarAux(kToken)
    }

    suspend fun logout() {
        pushBaja()
        val r = session.refreshToken
        try {
            if (r != null) llamar { api.logout(RefreshRequest(r)) }
        } catch (_: ApiError) {
            // aunque el servidor no responda, la sesión local se cierra siempre
        } finally {
            session.cerrar()
        }
    }

    /** Restaura la sesión al abrir la app. true = lista; false = hay que iniciar sesión (ya se mostró el login). */
    suspend fun restaurarSesion(): Boolean = llamar {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { net.restaurar() }
    }

    suspend fun cargarPerfil(): Perfil = llamar { api.me() }.also { session.ponerPerfil(it) }

    suspend fun almacenes() = llamar { api.almacenes() }
    suspend fun resumen(tienda: Int?, desde: String, hasta: String) = llamar { api.resumen(tienda, desde, hasta) }
    suspend fun analisis(tienda: Int?, desde: String, hasta: String, metrica: String) =
        llamar { api.analisis(tienda, desde, hasta, metrica) }
    suspend fun ventas(tienda: Int?, desde: String, hasta: String, pagina: Int) = llamar { api.ventas(tienda, desde, hasta, pagina) }
    suspend fun venta(id: Int) = llamar { api.venta(id) }
    suspend fun existencias(almacen: Int, q: String?, bajoMinimo: Boolean, pagina: Int) =
        llamar { api.existencias(almacen, q?.takeIf { it.isNotBlank() }, bajoMinimo, pagina) }
    suspend fun existenciaPorCodigo(almacen: Int, codigo: String) = llamar { api.porCodigo(almacen, codigo.trim()) }
    suspend fun ajustesAlmacen(almacen: Int, pagina: Int) = llamar { api.ajustes(almacen, pagina) }
    suspend fun entradas(desde: String, hasta: String, pagina: Int) = llamar { api.entradas(desde, hasta, pagina) }
    suspend fun transferencias(desde: String, hasta: String, pagina: Int) = llamar { api.transferencias(desde, hasta, pagina) }
    suspend fun cortes(tienda: Int?, desde: String, hasta: String, pagina: Int) = llamar { api.cortes(tienda, desde, hasta, pagina) }
    suspend fun ajustar(r: AjusteRequest) = llamar { api.ajustar(r) }
    suspend fun enviarConteo(almacen: Int, items: List<ItemConteo>, motivo: String?) =
        llamar { api.conteo(almacen, ConteoRequest(motivo, items)) }
}
