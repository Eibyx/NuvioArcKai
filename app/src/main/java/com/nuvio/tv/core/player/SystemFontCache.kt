package com.nuvio.tv.core.player

import android.content.Context
import android.os.Process
import android.system.Os
import android.util.Log
import com.nuvio.tv.libass.Ass
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

/**
 * The list of the TV's own fonts that styled (ASS) subtitles need, kept between videos.
 *
 * Both players look up fonts with fontconfig, which opens each font of the TV to make its list and
 * then keeps it in a folder, when it has one. Seen on an Android 11 device without it: 12 to 24 s
 * for the first styled video and 4 to 7 s for each one after it.
 *
 *  - The subtitle library of ExoPlayer uses the folder of TMPDIR, which Android sets from 13 on.
 *    Before that there was none, so it is set here.
 *  - mpv reads the "fonts.conf" of its settings folder, but only if it knows the folder before it
 *    starts, and the library of mpv says it afterwards. So it gets the file through the variable
 *    that fontconfig itself reads, FONTCONFIG_FILE. It had none on any version of Android.
 *
 * On an emulator that translates ARM these two do nothing: there the libraries of the app see the
 * variables as they were when the process started.
 *
 * Both are given the same folder, so the list that one makes serves the other. fontconfig makes it
 * again by itself when the fonts change (an update of the TV's system) or the list is deleted.
 */
object SystemFontCache {
    private const val TAG = "SystemFontCache"
    private const val TEMPORARY = "TMPDIR"
    private const val CONFIGURATION = "FONTCONFIG_FILE"
    private val playerUsed = AtomicBoolean()

    /** Where the subtitle library of ExoPlayer keeps the list: the name is its own. */
    private fun folder(context: Context) = File(temporary() ?: context.cacheDir, "fontconfig")

    private fun temporary(): File? = Os.getenv(TEMPORARY)?.takeIf { it.isNotBlank() }?.let(::File)?.takeIf { it.canWrite() }

    /** Must run before any player starts: the libraries read these settings when they are created. */
    fun install(context: Context) {
        runCatching {
            if (temporary() == null) Os.setenv(TEMPORARY, context.cacheDir.absolutePath, true)
            val list = folder(context).apply { mkdirs() }
            val file = File(context.filesDir, "fonts.conf")
            val text = configuration(list.absolutePath)
            if (!file.isFile || file.readText() != text) file.writeText(text)
            Os.setenv(CONFIGURATION, file.absolutePath, true)
        }.onFailure { Log.w(TAG, "not installed: ${it::class.java.simpleName}") }
    }

    /** A video is being opened: it makes the list itself, and two at once would only slow both. */
    fun onPlayerUsed() = playerUsed.set(true)

    fun isBuilt(context: Context): Boolean = folder(context).list().orEmpty().any { ".cache-" in it }

    /** Makes the list ahead of the first video. Only the first time, on a thread that yields to everything else. */
    fun buildIfMissing(context: Context) {
        if (playerUsed.get() || isBuilt(context)) return
        Thread({
            Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND)
            runCatching {
                val library = Ass()
                library.createRender().release()
                library.release()
            }.onFailure { Log.w(TAG, "not built: ${it::class.java.simpleName}") }
        }, "font-list").start()
    }

    internal fun configuration(cache: String): String = """
        <?xml version="1.0"?>
        <!DOCTYPE fontconfig SYSTEM "fonts.dtd">
        <fontconfig>
        <dir>/system/fonts</dir>
        <dir>/system/font</dir>
        <dir>/product/fonts</dir>
        <dir>/data/fonts</dir>
        <cachedir>${cache.replace("&", "&amp;").replace("<", "&lt;")}</cachedir>
        <alias><family>sans-serif</family><prefer><family>Roboto</family><family>Noto Sans</family></prefer></alias>
        <alias><family>serif</family><prefer><family>Noto Serif</family></prefer></alias>
        </fontconfig>
    """.trimIndent() + "\n"
}
