package com.maxrave.simpmusic.widget

import com.maxrave.domain.mediaservice.handler.MediaPlayerHandler
import com.maxrave.logger.Logger
import com.sun.jna.Callback
import com.sun.jna.NativeLibrary
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.mp.KoinPlatform.getKoin
import java.io.File
import kotlin.time.Duration.Companion.seconds

/** `nn_command_callback`. Top-level, like [com.maxrave.simpmusic.ui.component.MacMainQueueWork], so JNA can reach it. */
internal interface MacWidgetCommandCallback : Callback {
    fun invoke(command: String)
}

/**
 * The Mac app's widgets (macWidgets/). A small Swift library inside the app reloads WidgetKit and hears
 * the Darwin notifications the widget extension posts for its buttons; the data goes through files in
 * ~/Library/Application Support/NhacNheoWidgets, which the sandboxed extension may only read.
 *
 * Does nothing off macOS, and in dev runs, where the app bundle holds no library.
 */
internal object MacWidgets {
    private const val TAG = "Widget"
    private const val LIBRARY = "libNhacNheoWidgets.dylib"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var feed: WidgetFeed? = null
    private var library: NativeLibrary? = null

    // One instance for the whole process: JNA frees a callback's native stub once its object is collected.
    private val onCommand =
        object : MacWidgetCommandCallback {
            override fun invoke(command: String) {
                val parsed = WidgetCommand.of(command) ?: return
                scope.launch {
                    runCatching {
                        val handler = getKoin().get<MediaPlayerHandler>()
                        feed?.publishAfter(parsed) { sendWidgetCommand(scope, handler, parsed) }
                    }.onFailure { Logger.w(TAG, "Widget command $command failed: ${it.message}") }
                }
            }
        }

    fun start() {
        if (!System.getProperty("os.name", "").contains("Mac", ignoreCase = true)) return
        val path = findLibrary() ?: return
        runCatching {
            val native = NativeLibrary.getInstance(path.absolutePath)
            native.getFunction("nn_widgets_start").invokeVoid(arrayOf(onCommand))
            library = native
            val directory = System.getProperty("user.home") + "/Library/Application Support/NhacNheoWidgets"
            feed = WidgetFeed(directory, ::reload).also { it.start() }
            // Every way out (menu, tray, restart) runs the hooks, so widgets stop saying "playing".
            Runtime.getRuntime().addShutdownHook(
                Thread {
                    runBlocking {
                        withTimeoutOrNull(2.seconds) { feed?.publishStopped() }
                        // The reload is a message to another process: let it leave before this one dies.
                        delay(300)
                    }
                },
            )
        }.onFailure { Logger.w(TAG, "Mac widgets unavailable: $it") }
    }

    private fun reload(kinds: Set<String>) {
        runCatching { library?.getFunction("nn_widgets_reload")?.invokeVoid(arrayOf(kinds.joinToString(","))) }
    }

    /** `Contents/Frameworks` of the bundle this code runs from, or null outside an app bundle. */
    private fun findLibrary(): File? {
        val code = runCatching { File(MacWidgets::class.java.protectionDomain.codeSource.location.toURI()) }.getOrNull()
        return generateSequence(code) { it.parentFile }
            .map { File(it, "Frameworks/$LIBRARY") }
            .firstOrNull { it.isFile }
    }
}
