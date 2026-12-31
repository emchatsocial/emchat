package social.emchat.android

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.view.HapticFeedbackConstants
import android.webkit.MimeTypeMap
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.core.net.toUri
import androidx.core.view.WindowCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import social.emchat.Device
import social.emchat.Feel
import social.emchat.Picked
import social.emchat.cleanName
import java.io.ByteArrayOutputStream
import java.util.Locale
import kotlin.coroutines.resume

/** The phone itself: its storage, photos, sharing, vibration and system bars. */
class AndroidDevice(private val context: Context, override val server: String) : Device {
    /** The screen that is open right now, needed for anything the phone shows on top. */
    var screen: ComponentActivity? = null

    private val safe = Safe(context)

    override val name = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}".trim()
    override val language: String get() = Locale.getDefault().toLanguageTag()
    override val moon = "file:///android_asset/moon.webp"
    override val font = FontFamily(
        listOf(400, 450, 500, 550, 600, 650, 700, 750).map {
            Font("onest.ttf", context.assets, FontWeight(it), variationSettings = FontVariation.Settings(FontVariation.weight(it)))
        },
    )

    override fun load(name: String) = safe.load(name)
    override fun save(name: String, data: ByteArray?) = safe.save(name, data)

    // ---------------------------------------------------------------- choosing photos and files

    private var asked = 0

    /** Opens one of the phone's own screens and waits for what comes back. */
    private suspend fun <I, O> ask(contract: ActivityResultContract<I, O>, input: I): O? {
        val on = screen ?: return null
        return suspendCancellableCoroutine { wait ->
            var launcher: ActivityResultLauncher<I>? = null
            launcher = on.activityResultRegistry.register("ask${asked++}", contract) {
                launcher?.unregister()
                if (wait.isActive) wait.resume(it)
            }
            try {
                launcher.launch(input)
            } catch (_: ActivityNotFoundException) {
                launcher.unregister()
                wait.resume(null)
            }
        }
    }

    override suspend fun pickPhotos(max: Int): List<Picked> {
        val only = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        val chosen = if (max > 1) ask(ActivityResultContracts.PickMultipleVisualMedia(max), only).orEmpty() else listOfNotNull(ask(ActivityResultContracts.PickVisualMedia(), only))
        return withContext(Dispatchers.Default) { chosen.take(max).mapNotNull(::shrink) }
    }

    /** Draws the photo again: smaller, turned the right way, and without the place and camera details stored inside it. */
    private fun shrink(uri: Uri): Picked? = runCatching {
        val image = ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
            val scale = minOf(1.0, 2048.0 / maxOf(info.size.width, info.size.height))
            decoder.setTargetSize((info.size.width * scale).toInt().coerceAtLeast(1), (info.size.height * scale).toInt().coerceAtLeast(1))
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
        val solid = if (!image.hasAlpha()) image else Bitmap.createBitmap(image.width, image.height, Bitmap.Config.ARGB_8888).also { Canvas(it).run { drawColor(Color.WHITE); drawBitmap(image, 0f, 0f, null) } }
        val out = ByteArrayOutputStream()
        solid.compress(Bitmap.CompressFormat.JPEG, 88, out)
        Picked("photo.jpg", "image/jpeg", out.toByteArray(), solid.width, solid.height)
    }.getOrNull()

    override suspend fun pickFile(): Picked? {
        val uri = ask(ActivityResultContracts.OpenDocument(), arrayOf("*/*")) ?: return null
        return withContext(Dispatchers.IO) {
            val name = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null } ?: "file"
            val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
                // One byte over the limit is enough to know that the file is too large
                val out = ByteArrayOutputStream()
                val part = ByteArray(64 * 1024)
                while (out.size() <= 40_000_000) { val n = input.read(part); if (n < 0) break; out.write(part, 0, n) }
                out.toByteArray()
            } ?: return@withContext null
            Picked(name, context.contentResolver.getType(uri) ?: "application/octet-stream", bytes)
        }
    }

    // ---------------------------------------------------------------- handing things to the phone

    override fun open(url: String) {
        if (!url.startsWith("https://") && !url.startsWith("http://")) return
        start(Intent(Intent.ACTION_VIEW, url.toUri()))
    }

    override fun share(text: String) = start(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), null))

    private fun start(intent: Intent) {
        try { screen?.startActivity(intent) } catch (_: ActivityNotFoundException) {}
    }

    override fun copy(text: String) = context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("EMChat", text))

    override suspend fun keep(name: String, mime: String, bytes: ByteArray): Boolean {
        // The sender chooses the name and says what kind of file it is. A name with folders in it would end up outside of
        // EMChat's own, so only a clean name is used, and the phone works out the kind from the ending everybody can see.
        val clean = cleanName(name).ifEmpty { "file" }
        return if (mime.startsWith("image/")) store(clean, mime, bytes)
        else store(clean, MimeTypeMap.getSingleton().getMimeTypeFromExtension(clean.substringAfterLast('.', "").lowercase()) ?: "application/octet-stream", bytes)
    }

    private suspend fun store(name: String, mime: String, bytes: ByteArray): Boolean {
        val files = context.contentResolver
        if (Build.VERSION.SDK_INT < 29) {
            val uri = ask(ActivityResultContracts.CreateDocument(mime), name) ?: return false
            return withContext(Dispatchers.IO) { files.openOutputStream(uri)?.use { it.write(bytes); true } ?: false }
        }
        return withContext(Dispatchers.IO) {
            val photo = mime.startsWith("image/")
            val row = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                put(MediaStore.MediaColumns.MIME_TYPE, mime)
                put(MediaStore.MediaColumns.RELATIVE_PATH, (if (photo) Environment.DIRECTORY_PICTURES else Environment.DIRECTORY_DOWNLOADS) + "/EMChat")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val uri = files.insert(if (photo) MediaStore.Images.Media.EXTERNAL_CONTENT_URI else MediaStore.Downloads.EXTERNAL_CONTENT_URI, row) ?: return@withContext false
            try {
                files.openOutputStream(uri)!!.use { it.write(bytes) }
                files.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
                true
            } catch (e: Exception) {
                files.delete(uri, null, null)
                throw e
            }
        }
    }

    // ---------------------------------------------------------------- touch and looks

    override fun feel(kind: Feel) {
        val new = Build.VERSION.SDK_INT >= 30
        screen?.window?.decorView?.performHapticFeedback(
            when (kind) {
                Feel.TAP -> HapticFeedbackConstants.CLOCK_TICK
                Feel.LIKE -> HapticFeedbackConstants.CONTEXT_CLICK
                Feel.SUCCESS -> if (new) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.CONTEXT_CLICK
                Feel.WARNING -> if (new) HapticFeedbackConstants.REJECT else HapticFeedbackConstants.LONG_PRESS
            },
        )
    }

    override fun bars(dark: Boolean) {
        val window = screen?.window ?: return
        WindowCompat.getInsetsController(window, window.decorView).run { isAppearanceLightStatusBars = !dark; isAppearanceLightNavigationBars = !dark }
        if (Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced = false
    }

    @Composable
    override fun Back(enabled: Boolean, onBack: () -> Unit) = BackHandler(enabled, onBack)
}
