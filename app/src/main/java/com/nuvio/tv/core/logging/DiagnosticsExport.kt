package com.nuvio.tv.core.logging

import com.nuvio.tv.core.util.tr
import android.app.ActivityManager
import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.MediaStore
import com.nuvio.tv.BuildConfig
import com.nuvio.tv.ui.screens.player.KaiPlaybackDiagnostics
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * NuvioLiteKai: one text file with everything needed to see what happened in the app: the device,
 * the player's recent decisions and the app's own log lines. Every log line already went through
 * [LibraryRedaction] (links, tokens, cookies and account ids hidden), so the file can be sent as is.
 * Written on demand only; nothing runs in the background.
 */
object DiagnosticsExport {

    /** The report text (also served to the phone by [AppLogShareServer]). */
    fun report(context: Context, logLines: List<AppLogLine> = AppLogReader.read()): String = buildString {
        val now = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        appendLine(tr("NuvioLiteKai — diagnóstico", "NuvioLiteKai — diagnostics"))
        appendLine(tr("Fecha", "Date") + ": $now")
        appendLine()
        appendLine("== App ==")
        appendLine(tr("Versión", "Version") + ": ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
        appendLine(tr("Paquete", "Package") + ": ${context.packageName}")
        appendLine()
        appendLine(tr("== Dispositivo ==", "== Device =="))
        appendLine(tr("Modelo", "Model") + ": ${Build.MANUFACTURER} ${Build.MODEL} (${Build.DEVICE})")
        appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        appendLine("ABI: ${Build.SUPPORTED_ABIS.joinToString()}")
        memoryLines(context).forEach(::appendLine)
        storageLine(context)?.let(::appendLine)
        appendLine()
        appendLine(tr("== Decisiones del reproductor ==", "== Player decisions =="))
        val decisions = KaiPlaybackDiagnostics.lines(60)
        if (decisions.isEmpty()) appendLine(tr("(ninguna todavía)", "(none yet)")) else decisions.forEach(::appendLine)
        appendLine()
        appendLine(tr("== Tiempos de carga (catálogos, streams, imágenes) ==", "== Loading times (catalogs, streams, images) =="))
        KaiLoadDiagnostics.lines().forEach(::appendLine)
        appendLine()
        appendLine(tr("== Registro de la app (${logLines.size} líneas) ==", "== App log (${logLines.size} lines) =="))
        logLines.forEach { appendLine(it.text()) }
    }

    /**
     * Saves the report in Downloads (Android 10+) or in the app's own external folder, and returns
     * where it went, as the user can find it; null when nothing could be written.
     */
    fun save(context: Context): String? {
        val text = report(context)
        val name = "NuvioLiteKai-diagnostico-" + SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date()) + ".txt"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val saved = runCatching {
                val resolver = context.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                    put(MediaStore.MediaColumns.MIME_TYPE, "text/plain")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: error("no uri")
                resolver.openOutputStream(uri)?.use { it.write(text.toByteArray()) } ?: error("no stream")
                "${Environment.DIRECTORY_DOWNLOADS}/$name"
            }.getOrNull()
            if (saved != null) return saved
        }
        return runCatching {
            val dir = context.getExternalFilesDir(null) ?: context.filesDir
            val file = File(dir, name)
            file.writeText(text)
            file.absolutePath
        }.getOrNull()
    }

    private fun memoryLines(context: Context): List<String> = runCatching {
        val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val info = ActivityManager.MemoryInfo().also(manager::getMemoryInfo)
        val runtime = Runtime.getRuntime()
        listOf(
            tr(
                "RAM: total ${info.totalMem / MB} MB, libre ${info.availMem / MB} MB, poca memoria=${info.lowMemory}",
                "RAM: total ${info.totalMem / MB} MB, free ${info.availMem / MB} MB, low memory=${info.lowMemory}"
            ),
            tr("Memoria de la app: usada", "App memory: used") + " ${(runtime.totalMemory() - runtime.freeMemory()) / MB} MB / ${runtime.maxMemory() / MB} MB (${manager.memoryClass} MB)"
        )
    }.getOrDefault(emptyList())

    private fun storageLine(context: Context): String? = runCatching {
        val stat = StatFs(context.filesDir.absolutePath)
        tr("Almacenamiento: libre", "Storage: free") + " ${stat.availableBytes / MB} MB / ${stat.totalBytes / MB} MB"
    }.getOrNull()

    private const val MB = 1024L * 1024L
}
