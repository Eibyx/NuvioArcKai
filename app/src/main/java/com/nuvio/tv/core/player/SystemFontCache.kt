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
 * Both players look up fonts with fontconfig. Neither gave it a folder it may write to, so its list
 * of the fonts was thrown away and every styled video began by opening each font of the TV again:
 * seen on an Android 11 device, 12 to 24 s for the first video and 4 to 7 s for each one after it.
 * With this file the list is made once and read from the disk afterwards. fontconfig makes it again
 * by itself when the fonts change (an update of the TV's system).
 */
object SystemFontCache {
    private const val TAG = "SystemFontCache"
    private val playerUsed = AtomicBoolean()

    private fun folder(context: Context) = File(context.noBackupFilesDir, "fontconfig")

    /** Must run before any player starts: fontconfig reads the setting once per process. */
    fun install(context: Context) {
        runCatching {
            val cache = File(folder(context), "cache").apply { mkdirs() }
            val file = File(folder(context), "fonts.conf")
            val text = configuration(cache.absolutePath)
            if (!file.isFile || file.readText() != text) file.writeText(text)
            Os.setenv("FONTCONFIG_FILE", file.absolutePath, true)
        }.onFailure { Log.w(TAG, "not installed: ${it::class.java.simpleName}") }
    }

    /** A video is being opened: it makes the list itself, and two at once would only slow both. */
    fun onPlayerUsed() = playerUsed.set(true)

    fun isBuilt(context: Context): Boolean =
        File(folder(context), "cache").list().orEmpty().any { ".cache-" in it }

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
        <dir>/product/fonts</dir>
        <cachedir>${cache.replace("&", "&amp;").replace("<", "&lt;")}</cachedir>
        <alias><family>sans-serif</family><prefer><family>Roboto</family><family>Noto Sans</family></prefer></alias>
        <alias><family>serif</family><prefer><family>Noto Serif</family></prefer></alias>
        </fontconfig>
    """.trimIndent() + "\n"
}
