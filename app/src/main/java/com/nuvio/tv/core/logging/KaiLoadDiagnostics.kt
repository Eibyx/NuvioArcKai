package com.nuvio.tv.core.logging

import com.nuvio.tv.core.util.tr
import android.os.SystemClock
import com.nuvio.tv.core.subtitlelibrary.LibraryRedaction
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Kai: how long the home catalogues, the addon stream searches and the images take on this device,
 * for the exported diagnostics file. Memory only, bounded, nothing runs in the background, and
 * addon names go through [LibraryRedaction] (no links or tokens).
 */
object KaiLoadDiagnostics {
    private data class Event(val atMs: Long, val kind: String, val message: String)

    private const val MAX_EVENTS = 80
    private const val SLOW_IMAGE_MS = 2_000L
    private val events = ArrayDeque<Event>()

    private var imagesFromNetwork = 0
    private var imagesFromCache = 0
    private var imageFailures = 0
    private var slowImages = 0
    private var imageNetworkTotalMs = 0L
    private var slowestImageMs = 0L

    fun now(): Long = SystemClock.elapsedRealtime()

    @Synchronized
    fun record(kind: String, message: String) {
        events.addLast(Event(System.currentTimeMillis(), kind, LibraryRedaction.text(message).take(160)))
        while (events.size > MAX_EVENTS) events.removeFirst()
    }

    /** One home row: [queuedMs] waiting for a free slot, then [fetchMs] for the addon to answer. */
    fun catalog(addon: String, catalog: String, queuedMs: Long, fetchMs: Long, result: String) =
        record(tr("catálogo", "catalog"), "$addon / $catalog: " + waited(queuedMs, fetchMs) + " → $result")

    fun streams(addon: String, queuedMs: Long, fetchMs: Long, result: String) =
        record("streams", "$addon: " + waited(queuedMs, fetchMs) + " → $result")

    private fun waited(queuedMs: Long, fetchMs: Long): String =
        tr("espera ${sec(queuedMs)}, carga ${sec(fetchMs)}", "waits ${sec(queuedMs)}, loads ${sec(fetchMs)}")

    @Synchronized
    fun image(elapsedMs: Long, fromNetwork: Boolean, failed: Boolean) {
        when {
            failed -> imageFailures++
            fromNetwork -> {
                imagesFromNetwork++
                imageNetworkTotalMs += elapsedMs
                if (elapsedMs > slowestImageMs) slowestImageMs = elapsedMs
                if (elapsedMs >= SLOW_IMAGE_MS) slowImages++
            }
            else -> imagesFromCache++
        }
    }

    @Synchronized
    fun lines(limit: Int = MAX_EVENTS): List<String> {
        val format = SimpleDateFormat("HH:mm:ss", Locale.ROOT)
        val out = events.toList().asReversed().take(limit)
            .map { "${format.format(Date(it.atMs))}  ${it.kind}: ${it.message}" }
            .toMutableList()
        val average = if (imagesFromNetwork > 0) imageNetworkTotalMs / imagesFromNetwork else 0L
        out.add(
            0,
            tr(
                "Imágenes: $imagesFromNetwork de internet (promedio ${sec(average)}, la más lenta ${sec(slowestImageMs)}, " +
                    "$slowImages de más de ${SLOW_IMAGE_MS / 1000} s), $imagesFromCache de la caché, $imageFailures fallidas",
                "Images: $imagesFromNetwork from the internet (average ${sec(average)}, slowest ${sec(slowestImageMs)}, " +
                    "$slowImages over ${SLOW_IMAGE_MS / 1000} s), $imagesFromCache from the cache, $imageFailures failed"
            )
        )
        return out
    }

    private fun sec(ms: Long): String = String.format(Locale.ROOT, "%.1f s", ms / 1000.0)
}
