package social.emchat.android

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import java.io.File
import java.io.FileNotFoundException
import java.security.GeneralSecurityException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Keeps the sign-in and the chat keys on this phone. Every file is encrypted with a key that the phone's
 * own key store made and never hands out, so the files are useless anywhere else.
 */
class Safe(context: Context) {
    private val folder = File(context.noBackupFilesDir, "safe").apply { mkdirs() }

    private val key: SecretKey by lazy {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(KEY, null) as SecretKey?) ?: KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").run {
            init(
                KeyGenParameterSpec.Builder(KEY, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setKeySize(256)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .build(),
            )
            generateKey()
        }
    }

    @Synchronized
    fun load(name: String): ByteArray? {
        val file = File(folder, name)
        val data = try { AtomicFile(file).readFully() } catch (_: FileNotFoundException) { return null }
        return try {
            Cipher.getInstance(KIND).run {
                init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, data, 0, IV))
                updateAAD(name.toByteArray())
                doFinal(data, IV, data.size - IV)
            }
        } catch (_: GeneralSecurityException) {
            // Can't be opened any more. It is set aside instead of being overwritten.
            file.renameTo(File(folder, "$name.unreadable"))
            null
        }
    }

    @Synchronized
    fun save(name: String, data: ByteArray?) {
        val file = AtomicFile(File(folder, name))
        if (data == null) return file.delete()
        val cipher = Cipher.getInstance(KIND).apply { init(Cipher.ENCRYPT_MODE, key); updateAAD(name.toByteArray()) }
        val locked = cipher.iv + cipher.doFinal(data)
        val out = file.startWrite()
        try {
            out.write(locked)
            file.finishWrite(out)
        } catch (e: Exception) {
            file.failWrite(out)
            throw e
        }
    }

    private companion object {
        const val KEY = "emchat"
        const val KIND = "AES/GCM/NoPadding"
        const val IV = 12
    }
}
