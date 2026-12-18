package mx.amxshop.movil.push

import android.app.PendingIntent
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import mx.amxshop.movil.AmxApp
import mx.amxshop.movil.MainActivity
import mx.amxshop.movil.R

class AmxMessagingService : FirebaseMessagingService() {

    /** Firebase renovó el token del teléfono: se vuelve a registrar en el servidor si hay sesión. */
    override fun onNewToken(token: String) {
        val repo = (application as AmxApp).repo
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch { runCatching { repo.pushNuevoToken(token) } }
    }

    /**
     * Con la app abierta Firebase no dibuja la notificación: se muestra aquí.
     * Con la app en segundo plano la muestra el sistema con el mismo canal.
     */
    override fun onMessageReceived(m: RemoteMessage) {
        if (!Notificaciones.permitido(this)) return
        val titulo = m.notification?.title ?: m.data["titulo"] ?: return
        val cuerpo = m.notification?.body ?: m.data["cuerpo"].orEmpty()
        val abrir = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(this, Notificaciones.CANAL)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setColor(0xFF2980B9.toInt())
            .setContentTitle(titulo)
            .setContentText(cuerpo)
            .setStyle(NotificationCompat.BigTextStyle().bigText(cuerpo))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(abrir)
            .build()
        try {
            NotificationManagerCompat.from(this).notify((System.nanoTime() and 0x7FFFFFFF).toInt(), n)
        } catch (_: SecurityException) {
            // permiso retirado entre la comprobación y el envío
        }
    }
}
