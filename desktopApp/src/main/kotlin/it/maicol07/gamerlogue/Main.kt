package it.maicol07.gamerlogue

import com.github.panpf.sketch.BitmapImage
import com.github.panpf.sketch.SingletonSketch
import com.github.panpf.sketch.Sketch
import com.github.panpf.sketch.request.ImageData
import com.github.panpf.sketch.request.Interceptor
import com.github.panpf.sketch.util.setMainThreadChecker
import dev.nucleusframework.application.nucleusApplication
import gamerlogue.desktopapp.generated.resources.Res
import gamerlogue.desktopapp.generated.resources.app_icon
import it.maicol07.gamerlogue.desktop.DesktopApp
import it.maicol07.gamerlogue.desktop.initDesktopProcess
import org.jetbrains.compose.resources.painterResource
import com.github.panpf.zoomimage.util.setMainThreadChecker as setZoomMainThreadChecker

fun main(args: Array<String>) {
    initDesktopProcess()

    // Sketch and ZoomImage take the AWT event thread for the UI one; under Nucleus the UI runs on the
    // thread calling nucleusApplication, and both refuse to work off it.
    val uiThread = Thread.currentThread()
    val isUiThread = { Thread.currentThread() === uiThread }
    setMainThreadChecker(isUiThread)
    setZoomMainThreadChecker(isUiThread)
    // Sketch's SkiaDecoder leaves decoded Bitmaps mutable; Compose's SkiaBackedCanvas calls
    // Image.makeFromBitmap(bitmap) on every draw, which deep-copies mutable pixels on CPU and
    // misses Skia's GPU texture cache every frame. Marking them immutable once lets Skia reuse
    // the uploaded texture and mipmaps across frames.
    SingletonSketch.setSafe { context ->
        Sketch.Builder(context)
            .components { add(ImmutableBitmapInterceptor) }
            .build()
    }

    nucleusApplication(args, dockIconFollowsWindows = true) {
        DesktopApp(args, painterResource(Res.drawable.app_icon))
    }
}

private const val IMMUTABLE_BITMAP_INTERCEPTOR_WEIGHT = 50

/** Marks decoded Skia bitmaps immutable after transforms and before memory caching. */
private data object ImmutableBitmapInterceptor : Interceptor {
    override val key: String? = null
    override val sortWeight: Int = IMMUTABLE_BITMAP_INTERCEPTOR_WEIGHT

    override suspend fun intercept(chain: Interceptor.Chain): Result<ImageData> =
        chain.proceed(chain.request).onSuccess { data ->
            (data.image as? BitmapImage)?.bitmap?.setImmutable()
        }
}
