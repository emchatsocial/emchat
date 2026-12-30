package social.emchat.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import social.emchat.LocalApp
import social.emchat.Page
import social.emchat.T
import kotlin.math.abs

/** Photos on black: pinch or double tap to zoom, drag down to close. */
@Composable
fun ViewerScreen(page: Page.ViewerPage) {
    val app = LocalApp.current
    val pager = rememberPagerState(page.start) { page.images.size }
    var zoomed by remember { mutableStateOf(false) }
    var tools by remember { mutableStateOf(true) }
    val drag = remember { Animatable(0f) }

    Box(Modifier.fillMaxSize().graphicsLayer { alpha = (1f - abs(drag.value) / (size.height * .9f)).coerceIn(.3f, 1f) }.background(Color.Black)) {
        HorizontalPager(pager, Modifier.fillMaxSize().graphicsLayer { translationY = drag.value }, userScrollEnabled = !zoomed, beyondViewportPageCount = 1) { i ->
            Zoomable(page.images[i], { zoomed = it }, drag, { tools = !tools }) { app.nav.back() }
        }
        if (tools) Row(Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Tool(Icons.close, T("Close"), color = Color.White, back = Color(0x66000000)) { app.nav.back() }
            Spacer(Modifier.weight(1f))
            if (page.images.size > 1) Txt("${pager.currentPage + 1} / ${page.images.size}", weight = 600, color = Color.White)
            Spacer(Modifier.weight(1f))
            Tool(Icons.save, T("Save photo"), color = Color.White, back = Color(0x66000000)) {
                val image = page.images[pager.currentPage]
                app.go {
                    val bytes = image as? ByteArray ?: app.api.download(image as String)
                    val name = page.names.getOrNull(pager.currentPage) ?: ("emchat-" + (image as? String)?.substringAfterLast('/').orEmpty().ifEmpty { "photo.jpg" })
                    val mime = when (name.substringAfterLast('.').lowercase()) { "png" -> "image/png"; "webp" -> "image/webp"; "gif" -> "image/gif"; else -> "image/jpeg" }
                    if (app.device.keep(name, mime, bytes)) app.say(T("Photo saved"))
                }
            }
        }
    }
}

@Composable
private fun Zoomable(image: Any, onZoom: (Boolean) -> Unit, drag: Animatable<Float, *>, onTap: () -> Unit, onClose: () -> Unit) {
    val scope = rememberCoroutineScope()
    val scale = remember { Animatable(1f) }
    val at = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    @Suppress("UNCHECKED_CAST") val pull = drag as Animatable<Float, androidx.compose.animation.core.AnimationVector1D>

    Picture(
        image, T("Photo"),
        Modifier.fillMaxSize()
            .pointerInput(image) {
                detectTapGestures(onDoubleTap = { point ->
                    scope.launch {
                        if (scale.value > 1.05f) {
                            onZoom(false)
                            launch { at.animateTo(Offset.Zero) }
                            scale.animateTo(1f)
                        } else {
                            onZoom(true)
                            val middle = Offset(size.width / 2f, size.height / 2f)
                            launch { at.animateTo((middle - point) * 1.5f) }
                            scale.animateTo(2.5f)
                        }
                    }
                }) { onTap() }
            }
            .pointerInput(image) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    var way = 0 // 1 sideways, 2 up or down
                    var moved = Offset.Zero
                    var last = 0f
                    do {
                        val event = awaitPointerEvent()
                        val fingers = event.changes.count { it.pressed }
                        val pan = event.calculatePan()
                        if (fingers > 1 || scale.value > 1.01f) {
                            val next = (scale.value * event.calculateZoom()).coerceIn(1f, 5f)
                            val limit = Offset(size.width * (next - 1) / 2, size.height * (next - 1) / 2)
                            val to = at.value + pan
                            scope.launch { scale.snapTo(next); at.snapTo(Offset(to.x.coerceIn(-limit.x, limit.x), to.y.coerceIn(-limit.y, limit.y))) }
                            onZoom(next > 1.01f)
                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                        } else {
                            moved += pan
                            if (way == 0 && moved.getDistance() > viewConfiguration.touchSlop) way = if (abs(moved.y) > abs(moved.x)) 2 else 1
                            if (way == 2) {
                                last = pan.y
                                scope.launch { pull.snapTo(pull.value + pan.y) }
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                            }
                        }
                    } while (event.changes.any { it.pressed })
                    if (way == 2) {
                        if (abs(pull.value) > size.height * .16f || abs(last) > 22) onClose() else scope.launch { pull.animateTo(0f, spring(stiffness = 500f)) }
                    }
                }
            }
            .graphicsLayer { scaleX = scale.value; scaleY = scale.value; translationX = at.value.x; translationY = at.value.y },
        ContentScale.Fit,
    )
}
