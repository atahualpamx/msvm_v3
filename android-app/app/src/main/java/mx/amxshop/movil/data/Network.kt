package mx.amxshop.movil.data

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.serialization.json.Json
import mx.amxshop.movil.BuildConfig
import okhttp3.Authenticator
import okhttp3.CertificatePinner
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.Route
import retrofit2.Retrofit
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

interface AmxApi {
    @POST("v1/auth/login") suspend fun login(@Body r: LoginRequest): Sesion
    @POST("v1/auth/logout") suspend fun logout(@Body r: RefreshRequest)

    @POST("v1/push/registro") suspend fun pushRegistro(@Body r: PushIn): PushPrefs
    @POST("v1/push/baja") suspend fun pushBaja(@Body r: PushIn)
    @GET("v1/push/preferencias") suspend fun pushPreferencias(@Query("token") token: String): PushPrefs
    @POST("v1/push/preferencias") suspend fun pushGuardar(@Body r: PushIn): PushPrefs

    @GET("v1/me") suspend fun me(): Perfil
    @GET("v1/almacenes") suspend fun almacenes(): List<AlmacenDto>

    @GET("v1/resumen") suspend fun resumen(@Query("tienda") tienda: Int?, @Query("desde") desde: String?, @Query("hasta") hasta: String?): Resumen

    @GET("v1/analisis") suspend fun analisis(
        @Query("tienda") tienda: Int?, @Query("desde") desde: String?, @Query("hasta") hasta: String?,
        @Query("metrica") metrica: String, @Query("diasSinMovimiento") diasSinMovimiento: Int = 60,
    ): Analisis

    @GET("v1/ventas") suspend fun ventas(
        @Query("tienda") tienda: Int?, @Query("desde") desde: String?, @Query("hasta") hasta: String?,
        @Query("pagina") pagina: Int, @Query("tam") tam: Int = 30,
    ): Pagina<VentaResumen>

    @GET("v1/ventas/{id}") suspend fun venta(@Path("id") id: Int): VentaDetalle

    @GET("v1/almacenes/{id}/existencias") suspend fun existencias(
        @Path("id") id: Int, @Query("q") q: String?, @Query("bajoMinimo") bajoMinimo: Boolean,
        @Query("pagina") pagina: Int, @Query("tam") tam: Int = 30,
    ): Pagina<Existencia>

    @GET("v1/almacenes/{id}/existencias/codigo/{codigo}")
    suspend fun porCodigo(@Path("id") id: Int, @Path("codigo") codigo: String): Existencia

    @GET("v1/almacenes/{id}/ajustes") suspend fun ajustes(@Path("id") id: Int, @Query("pagina") pagina: Int, @Query("tam") tam: Int = 30): Pagina<AjusteHist>

    @GET("v1/entradas") suspend fun entradas(
        @Query("desde") desde: String?, @Query("hasta") hasta: String?, @Query("pagina") pagina: Int, @Query("tam") tam: Int = 30,
    ): Pagina<EntradaDto>

    @GET("v1/transferencias") suspend fun transferencias(
        @Query("desde") desde: String?, @Query("hasta") hasta: String?, @Query("pagina") pagina: Int, @Query("tam") tam: Int = 30,
    ): Pagina<TransferenciaDto>

    @GET("v1/cortes") suspend fun cortes(
        @Query("tienda") tienda: Int?, @Query("desde") desde: String?, @Query("hasta") hasta: String?,
        @Query("pagina") pagina: Int, @Query("tam") tam: Int = 30,
    ): Pagina<CorteDto>

    @POST("v1/inventario/ajuste") suspend fun ajustar(@Body r: AjusteRequest): AjusteResultado
    @POST("v1/almacenes/{id}/conteo") suspend fun conteo(@Path("id") id: Int, @Body r: ConteoRequest): ConteoResultado
}

val JsonApi = Json { ignoreUnknownKeys = true; coerceInputValues = true; explicitNulls = false }

/** Construye el cliente HTTP: solo HTTPS, tiempos acotados, token Bearer y renovación automática ante 401. */
class Network(private val session: SessionManager, private val dispositivo: String) {

    private val refrescoLock = Any()
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()
    private val base = BuildConfig.BASE_URL

    private val pinner: CertificatePinner? = BuildConfig.CERT_PIN.takeIf { it.isNotBlank() }?.let { pins ->
        val host = base.toHttpUrl().host
        CertificatePinner.Builder().apply { pins.split(',').map { it.trim() }.filter { it.isNotEmpty() }.forEach { add(host, it) } }.build()
    }

    private fun clienteBase() = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .apply { pinner?.let { certificatePinner(it) } }

    /** Cliente SIN autenticador, para llamar a /refresh sin recursión. */
    private val clienteRefresh = clienteBase().build()

    private val ponerToken = Interceptor { chain ->
        val t = session.accessToken
        val req = if (t != null) chain.request().newBuilder().header("Authorization", "Bearer $t").build() else chain.request()
        chain.proceed(req)
    }

    private val renovar = Authenticator { _: Route?, respuesta: Response ->
        // Ya se reintentó con un token recién renovado y volvió a fallar: rendirse
        if (respuesta.priorResponse != null) return@Authenticator null
        // Los endpoints de login/refresh no se reintentan
        if (respuesta.request.url.encodedPath.contains("/v1/auth/")) return@Authenticator null
        synchronized(refrescoLock) {
            val enviado = respuesta.request.header("Authorization")?.removePrefix("Bearer ")
            val actual = session.accessToken
            // Otro hilo ya renovó mientras esperábamos: reintenta con el nuevo
            if (actual != null && actual != enviado) {
                return@Authenticator respuesta.request.newBuilder().header("Authorization", "Bearer $actual").build()
            }
            val refresh = session.refreshToken ?: run { session.cerrar(); return@Authenticator null }
            val nuevo = llamarRefresh(refresh)
            if (nuevo == null) {
                return@Authenticator null
            }
            session.actualizarTokens(nuevo.accessToken, nuevo.refreshToken)
            respuesta.request.newBuilder().header("Authorization", "Bearer ${nuevo.accessToken}").build()
        }
    }

    /** null = no se pudo renovar. Si el servidor rechaza el token (401/403) se cierra la sesión; si solo falló la red, se conserva. */
    private fun llamarRefresh(refresh: String, lanzarSiFalla: Boolean = false): Sesion? {
        val cuerpo = JsonApi.encodeToString(RefreshRequest.serializer(), RefreshRequest(refresh, dispositivo))
        val req = Request.Builder().url(base + "v1/auth/refresh").post(cuerpo.toRequestBody(jsonMedia)).build()
        return try {
            clienteRefresh.newCall(req).execute().use { r ->
                if (r.isSuccessful) {
                    JsonApi.decodeFromString(Sesion.serializer(), r.body?.string().orEmpty())
                } else {
                    if (r.code == 401 || r.code == 403) session.cerrar()
                    else if (lanzarSiFalla) throw java.io.IOException("refresh_http_${r.code}")
                    null
                }
            }
        } catch (e: java.io.IOException) {
            if (lanzarSiFalla) throw e
            null
        }
    }

    /**
     * Al abrir la app solo existe el token de renovación (el de acceso vive en memoria): se renueva de forma
     * proactiva antes de la primera consulta. Devuelve true si hay sesión usable, false si hay que iniciar sesión
     * y lanza IOException si solo falló la red o el servidor (la sesión se conserva).
     */
    fun restaurar(): Boolean = synchronized(refrescoLock) {
        if (session.accessToken != null) return true
        val refresh = session.refreshToken ?: return false
        val nuevo = llamarRefresh(refresh, lanzarSiFalla = true) ?: return false
        session.actualizarTokens(nuevo.accessToken, nuevo.refreshToken)
        true
    }

    /** Cliente HTTP con token y renovación; lo reutiliza el cargador de imágenes. */
    val httpClient: OkHttpClient get() = cliente

    private val cliente = clienteBase()
        .addInterceptor(ponerToken)
        .authenticator(renovar)
        .build()

    val api: AmxApi = Retrofit.Builder()
        .baseUrl(base)
        .client(cliente)
        .addConverterFactory(JsonApi.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(AmxApi::class.java)
}
