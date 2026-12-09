package com.nuvio.tv.core.logging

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
        appendLine("NuvioLiteKai — diagnóstico / diagnostics")
        appendLine("Fecha: $now")
        appendLine()
        appendLine("== App ==")
        appendLine("Versión: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
        appendLine("Paquete: ${context.packageName}")
        appendLine()
        appendLine("== Dispositivo ==")
        appendLine("Modelo: ${Build.MANUFACTURER} ${Build.MODEL} (${Build.DEVICE})")
        appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        appendLine("ABI: ${Build.SUPPORTED_ABIS.joinToString()}")
        memoryLines(context).forEach(::appendLine)
        storageLine(context)?.let(::appendLine)
        appendLine()
        appendLine("== Decisiones del reproductor ==")
        val decisions = KaiPlaybackDiagnostics.lines(60)
        if (decisions.isEmpty()) appendLine("(ninguna todavía)") else decisions.forEach(::appendLine)
        appendLine()
        appendLine("== Tiempos de carga (catálogos, streams, imágenes) ==")
        KaiLoadDiagnostics.lines().forEach(::appendLine)
        appendLine()
        appendLine("== Registro de la app (${logLines.size} líneas) ==")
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
            "RAM: total ${info.totalMem / MB} MB, libre ${info.availMem / MB} MB, poca memoria=${info.lowMemory}",
            "Memoria de la app: usada ${(runtime.totalMemory() - runtime.freeMemory()) / MB} MB de ${runtime.maxMemory() / MB} MB (clase ${manager.memoryClass} MB)"
        )
    }.getOrDefault(emptyList())

    private fun storageLine(context: Context): String? = runCatching {
        val stat = StatFs(context.filesDir.absolutePath)
        "Almacenamiento: libre ${stat.availableBytes / MB} MB de ${stat.totalBytes / MB} MB"
    }.getOrNull()

    private const val MB = 1024L * 1024L
}
