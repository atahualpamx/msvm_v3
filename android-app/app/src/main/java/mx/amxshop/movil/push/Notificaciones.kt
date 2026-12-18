package mx.amxshop.movil.push

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.messaging.FirebaseMessaging
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import mx.amxshop.movil.BuildConfig

/** Notificaciones push (Firebase). Solo se activan si en gradle.properties se configuraron los datos del proyecto Firebase. */
object Notificaciones {
    const val CANAL = "movimientos"

    fun configurado(): Boolean = BuildConfig.FCM_PROJECT_ID.isNotBlank() && BuildConfig.FCM_APP_ID.isNotBlank() &&
        BuildConfig.FCM_API_KEY.isNotBlank() && BuildConfig.FCM_SENDER_ID.isNotBlank()

    /** Inicializa Firebase por código (sin google-services.json) y crea el canal de notificaciones. */
    fun inicializar(ctx: Context): Boolean {
        if (!configurado()) return false
        return try {
            if (FirebaseApp.getApps(ctx).isEmpty()) {
                FirebaseApp.initializeApp(
                    ctx,
                    FirebaseOptions.Builder()
                        .setProjectId(BuildConfig.FCM_PROJECT_ID)
                        .setApplicationId(BuildConfig.FCM_APP_ID)
                        .setApiKey(BuildConfig.FCM_API_KEY)
                        .setGcmSenderId(BuildConfig.FCM_SENDER_ID)
                        .build(),
                )
            }
            crearCanal(ctx)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun crearCanal(ctx: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val c = NotificationChannel(CANAL, "Ventas y cortes de caja", NotificationManager.IMPORTANCE_HIGH)
        c.description = "Avisos de ventas y de apertura o cierre de corte"
        ctx.getSystemService(NotificationManager::class.java).createNotificationChannel(c)
    }

    /** En Android 13+ hay que tener el permiso concedido; antes se da por hecho. */
    fun permitido(ctx: Context): Boolean =
        Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    suspend fun token(): String? {
        if (FirebaseApp.getApps(mx.amxshop.movil.AmxApp.instancia).isEmpty()) return null
        return suspendCancellableCoroutine { c ->
            FirebaseMessaging.getInstance().token.addOnCompleteListener { t ->
                if (c.isActive) c.resume(if (t.isSuccessful) t.result else null)
            }
        }
    }
}
