package mx.amxshop.movil.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Guarda secretos (el token de renovación) cifrados con AES-GCM; la clave vive en el Android Keystore
 * (no sale del dispositivo ni se respalda). Si el descifrado falla (clave perdida, datos alterados) devuelve null.
 */
class SecureStore(context: Context) {

    private val prefs = context.getSharedPreferences("amx_secure", Context.MODE_PRIVATE)

    fun guardar(nombre: String, valor: String) {
        val c = Cipher.getInstance(TRANSFORMACION)
        c.init(Cipher.ENCRYPT_MODE, clave())
        val cifrado = c.doFinal(valor.toByteArray(Charsets.UTF_8))
        val paquete = c.iv + cifrado
        prefs.edit().putString(nombre, Base64.encodeToString(paquete, Base64.NO_WRAP)).apply()
    }

    fun leer(nombre: String): String? {
        val b64 = prefs.getString(nombre, null) ?: return null
        return try {
            val paquete = Base64.decode(b64, Base64.NO_WRAP)
            val iv = paquete.copyOfRange(0, IV_BYTES)
            val c = Cipher.getInstance(TRANSFORMACION)
            c.init(Cipher.DECRYPT_MODE, clave(), GCMParameterSpec(128, iv))
            String(c.doFinal(paquete.copyOfRange(IV_BYTES, paquete.size)), Charsets.UTF_8)
        } catch (e: Exception) {
            borrar(nombre)
            null
        }
    }

    fun borrar(nombre: String) {
        prefs.edit().remove(nombre).apply()
    }

    private fun clave(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return gen.generateKey()
    }

    private companion object {
        const val ALIAS = "amx_refresh_key"
        const val TRANSFORMACION = "AES/GCM/NoPadding"
        const val IV_BYTES = 12
    }
}
