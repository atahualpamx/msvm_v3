package mx.amxshop.movil

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import mx.amxshop.movil.data.Network
import mx.amxshop.movil.data.Repository
import mx.amxshop.movil.data.SecureStore
import mx.amxshop.movil.data.SessionManager

class AmxApp : Application(), ImageLoaderFactory {
    lateinit var repo: Repository
        private set

    companion object {
        lateinit var instancia: AmxApp
            private set
    }
    private lateinit var net: Network

    override fun onCreate() {
        super.onCreate()
        instancia = this
        mx.amxshop.movil.push.Notificaciones.inicializar(this)
        val session = SessionManager(SecureStore(this))
        val dispositivo = "${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}".take(60)
        net = Network(session, dispositivo)
        repo = Repository(net, session)

        // Al cerrar sesión se borran las imágenes en caché: otra cuenta/empresa no debe ver fotos ni logo de la anterior
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            session.conectado.collect { conectado ->
                if (!conectado) {
                    val l = coil.Coil.imageLoader(this@AmxApp)
                    l.memoryCache?.clear()
                    l.diskCache?.clear()
                }
            }
        }
    }

    /** Cargador de imágenes de Coil: usa el cliente HTTP autenticado y guarda caché privada en disco. */
    override fun newImageLoader(): ImageLoader = ImageLoader.Builder(this)
        .okHttpClient(net.httpClient)
        .memoryCache { MemoryCache.Builder(this).maxSizePercent(0.15).build() }
        .diskCache { DiskCache.Builder().directory(cacheDir.resolve("imagenes")).maxSizeBytes(40L * 1024 * 1024).build() }
        .crossfade(true)
        .build()
}
