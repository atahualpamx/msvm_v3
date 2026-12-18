package mx.amxshop.movil

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import mx.amxshop.movil.ui.AmxRoot
import mx.amxshop.movil.ui.theme.AmxTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Datos comerciales: impide capturas de pantalla y la vista previa en "recientes"
        window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        enableEdgeToEdge()
        val repo = (application as AmxApp).repo
        setContent { AmxTheme { AmxRoot(repo) } }
    }
}
