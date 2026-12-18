package mx.amxshop.movil.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Estado de la sesión. El token de acceso (corto) vive solo en memoria; el de renovación se guarda cifrado.
 * [conectado] pasa a false cuando la sesión ya no se puede renovar (expiró, usuario dado de baja, token reutilizado...).
 */
class SessionManager(private val store: SecureStore) {

    @Volatile
    var accessToken: String? = null
        private set

    private val _conectado = MutableStateFlow(store.leer(K_REFRESH) != null)
    val conectado: StateFlow<Boolean> = _conectado

    private val _perfil = MutableStateFlow<Perfil?>(null)
    val perfil: StateFlow<Perfil?> = _perfil

    val refreshToken: String? get() = store.leer(K_REFRESH)

    @Synchronized
    fun iniciar(s: Sesion) {
        accessToken = s.accessToken
        store.guardar(K_REFRESH, s.refreshToken)
        s.usuario?.let { _perfil.value = it }
        _conectado.value = true
    }

    /** Tras renovar: nuevos tokens (el de renovación es de un solo uso y se reemplaza). */
    @Synchronized
    fun actualizarTokens(access: String, refresh: String) {
        accessToken = access
        store.guardar(K_REFRESH, refresh)
    }

    fun ponerPerfil(p: Perfil) {
        _perfil.value = p
    }

    @Synchronized
    /** Valores auxiliares cifrados (p. ej. el token de notificaciones de este teléfono). */
    fun leerAux(nombre: String): String? = store.leer(nombre)
    fun guardarAux(nombre: String, valor: String) = store.guardar(nombre, valor)
    fun borrarAux(nombre: String) = store.borrar(nombre)

    fun cerrar() {
        accessToken = null
        store.borrar(K_REFRESH)
        _perfil.value = null
        _conectado.value = false
    }

    private companion object {
        const val K_REFRESH = "refresh"
    }
}
