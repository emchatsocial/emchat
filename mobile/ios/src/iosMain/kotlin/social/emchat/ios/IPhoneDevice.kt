package social.emchat.ios

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.Font
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.autoreleasepool
import kotlinx.cinterop.useContents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGSizeMake
import platform.Foundation.NSBundle
import platform.Foundation.NSData
import platform.Foundation.NSFileHandle
import platform.Foundation.NSFileManager
import platform.Foundation.NSLocale
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.dataWithContentsOfFile
import platform.Foundation.fileHandleForReadingFromURL
import platform.Foundation.preferredLanguages
import platform.Foundation.writeToURL
import platform.Photos.PHAccessLevelAddOnly
import platform.Photos.PHAssetCreationRequest
import platform.Photos.PHAssetResourceTypePhoto
import platform.Photos.PHAuthorizationStatusAuthorized
import platform.Photos.PHAuthorizationStatusLimited
import platform.Photos.PHPhotoLibrary
import platform.PhotosUI.PHPickerConfiguration
import platform.PhotosUI.PHPickerFilter
import platform.PhotosUI.PHPickerResult
import platform.PhotosUI.PHPickerViewController
import platform.PhotosUI.PHPickerViewControllerDelegateProtocol
import platform.SafariServices.SFSafariViewController
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIColor
import platform.UIKit.UIDevice
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UIKit.UIGraphicsImageRenderer
import platform.UIKit.UIGraphicsImageRendererFormat
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.UIKit.UIImpactFeedbackGenerator
import platform.UIKit.UIImpactFeedbackStyle
import platform.UIKit.UINotificationFeedbackGenerator
import platform.UIKit.UINotificationFeedbackType
import platform.UIKit.UIPasteboard
import platform.UIKit.UISelectionFeedbackGenerator
import platform.UIKit.UIViewController
import platform.UIKit.popoverPresentationController
import platform.UniformTypeIdentifiers.UTType
import platform.UniformTypeIdentifiers.UTTypeImage
import platform.UniformTypeIdentifiers.UTTypeItem
import platform.darwin.NSObject
import social.emchat.ApiError
import social.emchat.Device
import social.emchat.Feel
import social.emchat.Picked
import social.emchat.T
import social.emchat.array
import social.emchat.cleanName
import social.emchat.data
import kotlin.coroutines.resume

/** The phone's safe for small secrets (the keychain). See iPhone/Safe.swift. Not "save": Swift would get a different name because of [Device.save]. */
interface Safe {
    fun load(name: String): NSData?
    fun keep(name: String, data: NSData?)
}

/** The iPhone itself: its safe, photos, sharing, vibration and status bar. */
@OptIn(ExperimentalForeignApi::class)
class IPhoneDevice(override val server: String, private val safe: Safe) : Device {
    /** The screen the app draws on, needed for anything the phone shows on top. */
    var screen: UIViewController? = null

    /** Whether the time and battery at the top have to be white. */
    var dark = true
        private set

    override val name: String = UIDevice.currentDevice.model
    override val language: String get() = NSLocale.preferredLanguages.firstOrNull() as? String ?: "en"
    override val moon: Any = asset("moon.webp")
    override val font = asset("onest.ttf").let { file ->
        FontFamily(listOf(400, 450, 500, 550, 600, 650, 700, 750).map { Font("onest-$it", file, FontWeight(it), variationSettings = FontVariation.Settings(FontVariation.weight(it))) })
    }

    private fun asset(name: String): ByteArray = NSData.dataWithContentsOfFile(NSBundle.mainBundle.resourcePath + "/" + name)!!.array()

    override fun load(name: String) = safe.load(name)?.array()
    override fun save(name: String, data: ByteArray?) = safe.keep(name, data?.data())

    // ---------------------------------------------------------------- the phone's own screens

    /** Listeners the system itself doesn't hold on to. */
    private var listener: NSObject? = null

    private fun show(what: UIViewController): Boolean {
        var top = screen ?: return false
        while (true) top = top.presentedViewController?.takeIf { !it.beingDismissed } ?: break
        // On an iPad, panels need a place to point at
        what.popoverPresentationController?.let { panel ->
            panel.sourceView = top.view
            panel.sourceRect = top.view.bounds.useContents { CGRectMake(size.width / 2, size.height - 90, 1.0, 1.0) }
        }
        top.presentViewController(what, true, null)
        return true
    }

    override suspend fun pickPhotos(max: Int): List<Picked> {
        val chosen = suspendCancellableCoroutine<List<PHPickerResult>> { wait ->
            val picker = PHPickerViewController(PHPickerConfiguration().apply { filter = PHPickerFilter.imagesFilter; selectionLimit = max.toLong() })
            val done = object : NSObject(), PHPickerViewControllerDelegateProtocol {
                override fun picker(picker: PHPickerViewController, didFinishPicking: List<*>) {
                    picker.dismissViewControllerAnimated(true, null)
                    listener = null
                    if (wait.isActive) wait.resume(didFinishPicking.filterIsInstance<PHPickerResult>())
                }
            }
            listener = done
            picker.delegate = done
            if (!show(picker)) wait.resume(emptyList())
        }
        return chosen.take(max).mapNotNull { photo ->
            val data = suspendCancellableCoroutine<NSData?> { wait ->
                photo.itemProvider.loadDataRepresentationForTypeIdentifier(UTTypeImage.identifier) { data, _ -> if (wait.isActive) wait.resume(data) }
            }
            withContext(Dispatchers.Default) { data?.let(::shrink) }
        }
    }

    /** Draws the photo again: smaller, turned the right way, and without the place and camera details stored inside it. */
    private fun shrink(data: NSData): Picked? = autoreleasepool {
        val image = UIImage(data = data)
        val (w, h) = image.size.useContents { width to height }
        if (w < 1 || h < 1) return@autoreleasepool null
        val scale = minOf(1.0, 2048.0 / maxOf(w, h))
        val width = (w * scale).toInt().coerceAtLeast(1)
        val height = (h * scale).toInt().coerceAtLeast(1)
        val size = CGSizeMake(width.toDouble(), height.toDouble())
        val small = image.imageByPreparingThumbnailOfSize(size) ?: image
        val format = UIGraphicsImageRendererFormat().apply { setScale(1.0); setOpaque(true) }
        val drawn = UIGraphicsImageRenderer(size, format).imageWithActions { page ->
            UIColor.whiteColor.setFill()
            page?.fillRect(CGRectMake(0.0, 0.0, width.toDouble(), height.toDouble()))
            small.drawInRect(CGRectMake(0.0, 0.0, width.toDouble(), height.toDouble()))
        }
        UIImageJPEGRepresentation(drawn, .88)?.let { Picked("photo.jpg", "image/jpeg", it.array(), width, height) }
    }

    /** Waits until something was chosen in the Files app, or nothing. */
    private suspend fun files(picker: UIDocumentPickerViewController): NSURL? = suspendCancellableCoroutine { wait ->
        val done = object : NSObject(), UIDocumentPickerDelegateProtocol {
            override fun documentPicker(controller: UIDocumentPickerViewController, didPickDocumentsAtURLs: List<*>) = end(didPickDocumentsAtURLs.firstOrNull() as? NSURL)
            override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) = end(null)
            private fun end(file: NSURL?) { listener = null; if (wait.isActive) wait.resume(file) }
        }
        listener = done
        picker.delegate = done
        if (!show(picker)) wait.resume(null)
    }

    override suspend fun pickFile(): Picked? {
        val file = files(UIDocumentPickerViewController(forOpeningContentTypes = listOf(UTTypeItem), asCopy = true)) ?: return null
        return withContext(Dispatchers.Default) {
            // One byte over the limit is enough to know that the file is too large
            val data = NSFileHandle.fileHandleForReadingFromURL(file, null)?.readDataUpToLength(40_000_001uL, null) ?: return@withContext null
            val kind = file.pathExtension?.let { UTType.typeWithFilenameExtension(it)?.preferredMIMEType }
            Picked(file.lastPathComponent ?: "file", kind ?: "application/octet-stream", data.array())
        }
    }

    override suspend fun keep(name: String, mime: String, bytes: ByteArray): Boolean = if (mime.startsWith("image/")) keepPhoto(bytes) else {
        val file = NSURL.fileURLWithPath(NSTemporaryDirectory() + cleanName(name).ifEmpty { "file" })
        if (!bytes.data().writeToURL(file, true)) false else {
            val saved = files(UIDocumentPickerViewController(forExportingURLs = listOf(file), asCopy = true)) != null
            NSFileManager.defaultManager.removeItemAtURL(file, null)
            saved
        }
    }

    private suspend fun keepPhoto(bytes: ByteArray): Boolean {
        val allowed = suspendCancellableCoroutine<Boolean> { wait ->
            PHPhotoLibrary.requestAuthorizationForAccessLevel(PHAccessLevelAddOnly) { wait.resume(it == PHAuthorizationStatusAuthorized || it == PHAuthorizationStatusLimited) }
        }
        if (!allowed) throw ApiError(T("EMChat isn't allowed to add photos. You can change this in the settings of your iPhone."), 0)
        val saved = suspendCancellableCoroutine<Boolean> { wait ->
            PHPhotoLibrary.sharedPhotoLibrary().performChanges({ PHAssetCreationRequest.creationRequestForAsset().addResourceWithType(PHAssetResourceTypePhoto, bytes.data(), null) }) { ok, _ -> wait.resume(ok) }
        }
        if (!saved) throw ApiError(T("Something went wrong. Please try again."), 0)
        return true
    }

    override val savedFile get() = T("File saved")

    override fun open(url: String) {
        if (!url.startsWith("https://") && !url.startsWith("http://")) return
        NSURL.URLWithString(url)?.let { show(SFSafariViewController(uRL = it)) }
    }

    override fun share(text: String) { show(UIActivityViewController(listOf(NSURL.URLWithString(text) ?: text), null)) }

    override fun copy(text: String) { UIPasteboard.generalPasteboard.string = text }

    // ---------------------------------------------------------------- touch and looks

    override fun feel(kind: Feel) = when (kind) {
        Feel.TAP -> UISelectionFeedbackGenerator().selectionChanged()
        Feel.LIKE -> UIImpactFeedbackGenerator(UIImpactFeedbackStyle.UIImpactFeedbackStyleLight).impactOccurred()
        Feel.SUCCESS -> UINotificationFeedbackGenerator().notificationOccurred(UINotificationFeedbackType.UINotificationFeedbackTypeSuccess)
        Feel.WARNING -> UINotificationFeedbackGenerator().notificationOccurred(UINotificationFeedbackType.UINotificationFeedbackTypeWarning)
    }

    override fun bars(dark: Boolean) {
        if (this.dark == dark) return
        this.dark = dark
        screen?.setNeedsStatusBarAppearanceUpdate()
    }

    /** iPhones have no back button: screens have an arrow, and a swipe from the left edge goes back. */
    @Composable
    override fun Back(enabled: Boolean, onBack: () -> Unit) {}
}