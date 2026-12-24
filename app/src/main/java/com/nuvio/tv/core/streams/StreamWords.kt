package com.nuvio.tv.core.streams

import com.nuvio.tv.core.util.tr
import android.content.Context
import android.hardware.display.DisplayManager
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.os.Build
import android.util.LruCache
import android.view.Display
import androidx.compose.runtime.Immutable
import com.nuvio.tv.core.debrid.DebridProviders
import com.nuvio.tv.core.device.DeviceMemoryTier
import com.nuvio.tv.domain.model.Stream
import com.nuvio.tv.domain.model.StreamDebridCacheState
import java.util.Locale
import java.util.regex.Pattern

/** Whether a source starts as soon as it is chosen. */
enum class StreamReady { NOW, AFTER_DOWNLOAD, CHECKING, UNKNOWN }

/** What the name, the description and the file of a source say about it. */
@Immutable
data class StreamFacts(
    val height: Int,
    val origin: StreamReleaseQuality,
    val codec: String,
    val tenBit: Boolean,
    val hdr: Boolean,
    val dolbyVision: Boolean,
    val languages: List<String>,
    val subtitled: Boolean,
    val sizeBytes: Long?,
    val service: String?,
    val ready: StreamReady,
    val seeds: Int?
) {
    /** Megabits per second it needs on average, when its size and its length are known. */
    fun megabits(runtimeMinutes: Int?): Double? {
        val bytes = sizeBytes ?: return null
        val seconds = (runtimeMinutes ?: return null) * 60L
        if (seconds <= 0L || bytes <= 0L) return null
        return bytes * 8.0 / seconds / 1_000_000.0
    }
}

/** Reads the free text the add-ons send and says it in plain Spanish. */
object StreamWords {
    private val cache = LruCache<String, StreamFacts>(600)

    private fun words(value: String): Pattern =
        Pattern.compile("(?:^|[^\\p{L}0-9])(?:$value)(?:\\z|[^\\p{L}0-9])", Pattern.CASE_INSENSITIVE or Pattern.UNICODE_CASE)

    private fun Pattern.isIn(text: String) = matcher(text).find()

    // Only words that cannot be part of a title: "de", "es" or "it" would be found everywhere.
    private val spoken = listOf(
        "español latino" to words("latino|latam|lat[ ._-]?spa|es-?419|es-?la|es-?mx|dual[ ._-]?lat|lat"),
        "español" to words("spanish|español|espanol|castellano|castillian|spa|esp"),
        "japonés" to words("japanese|japon[eé]s|jpn|jap"),
        "inglés" to words("english|ingl[eé]s|eng"),
        "coreano" to words("korean|coreano|kor"),
        "chino" to words("chinese|mandarin|chino|zho"),
        "portugués" to words("portuguese|portugu[eê]s|dublado|pt-?br|ptbr"),
        "francés" to words("french|fran[cç]ais|truefrench|vff|vfq|fra|fre"),
        "alemán" to words("german|deutsch|ger|deu"),
        "italiano" to words("italian|italiano|ita"),
        "ruso" to words("russian|rus"),
        "hindi" to words("hindi|hin"),
        "árabe" to words("arabic|ara"),
        "turco" to words("turkish|tur"),
        "polaco" to words("polish|pol")
    )
    private val flags = listOf(
        "español latino" to listOf("🇲🇽", "🇵🇪", "🇦🇷", "🇨🇴", "🇨🇱"),
        "español" to listOf("🇪🇸"),
        "japonés" to listOf("🇯🇵"),
        "inglés" to listOf("🇬🇧", "🇺🇸"),
        "coreano" to listOf("🇰🇷"),
        "chino" to listOf("🇨🇳", "🇹🇼", "🇭🇰"),
        "portugués" to listOf("🇧🇷", "🇵🇹"),
        "francés" to listOf("🇫🇷"),
        "alemán" to listOf("🇩🇪"),
        "italiano" to listOf("🇮🇹"),
        "ruso" to listOf("🇷🇺"),
        "hindi" to listOf("🇮🇳"),
        "árabe" to listOf("🇸🇦", "🇦🇪", "🇪🇬"),
        "turco" to listOf("🇹🇷"),
        "polaco" to listOf("🇵🇱")
    )
    private val several = words("multi|multi[ ._-]?audio|multi[ ._-]?lang")
    private val two = words("dual|dual[ ._-]?audio")
    private val subtitles = words(
        "multi[ ._-]?subs?|e?subs?|subbed|softsubs?|hardsubs?|vose|vostfr|subtitulad[oa]s?|subt[ií]tulos?|sub[ ._-]?(?:esp|spa|eng|es|latino)"
    )
    private val tenBit = words("10[ ._-]?bits?|hi10p?|main10|10b")
    private val size = Pattern.compile("([0-9]{1,4}(?:[.,][0-9]{1,3})?)\\s?(TB|GB|GiB|MB|MiB)(?![a-z/])", Pattern.CASE_INSENSITIVE)
    private val seeds = Pattern.compile("(?:👤|👥|🌱|seeders?:?|semillas:?)\\s*([0-9]{1,6})", Pattern.CASE_INSENSITIVE)
    private val serviceTag = Pattern.compile("\\[?\\b(TORBOX|TRB|TB|RD|AD|PM|DL|OC|ED|PKP)(?=[ +⚡⬇⏳✓\\]️]|\\b)", 0)
    private val readyTag = Pattern.compile("\\[[A-Z]{2,6}\\s?(?:\\+|⚡️?|✓)\\s*]|⚡|\\binstant\\b|\\bcached\\b", Pattern.CASE_INSENSITIVE)
    private val waitTag = Pattern.compile("\\[[A-Z]{2,6}\\s(?:download|⬇️?|⏳)\\s*]|⬇|⏳|\\buncached\\b", Pattern.CASE_INSENSITIVE)
    private val services = mapOf(
        "TORBOX" to "TorBox", "TRB" to "TorBox", "TB" to "TorBox", "RD" to "Real-Debrid", "AD" to "AllDebrid",
        "PM" to "Premiumize", "DL" to "Debrid-Link", "OC" to "Offcloud", "ED" to "EasyDebrid", "PKP" to "PikPak"
    )

    fun read(stream: Stream): StreamFacts {
        val resolve = stream.clientResolve
        val head = listOfNotNull(stream.name, stream.title, stream.description?.takeIf { it != stream.title }).joinToString("\n")
        val file = stream.behaviorHints?.filename ?: resolve?.filename ?: resolve?.torrentName
        val key = "$head\u0000${file.orEmpty()}\u0000${stream.quality.orEmpty()}"
        val parsed = cache.get(key) ?: parse(head, file, stream.quality).also { cache.put(key, it) }
        val state = stream.debridCacheStatus?.state
        val ready = when {
            stream.isDirectDebrid() || state == StreamDebridCacheState.CACHED -> StreamReady.NOW
            state == StreamDebridCacheState.NOT_CACHED || resolve?.isCached == false -> StreamReady.AFTER_DOWNLOAD
            state == StreamDebridCacheState.CHECKING -> StreamReady.CHECKING
            parsed.ready != StreamReady.UNKNOWN -> parsed.ready
            // A plain link has nothing to prepare.
            !stream.isTorrent() && !stream.isUsenet() && stream.getStreamUrl() != null -> StreamReady.NOW
            else -> StreamReady.UNKNOWN
        }
        return parsed.copy(
            sizeBytes = stream.behaviorHints?.videoSize?.takeIf { it > 0L }
                ?: stream.debridCacheStatus?.cachedSize?.takeIf { it > 0L }
                ?: resolve?.stream?.raw?.size?.takeIf { it > 0L }
                ?: parsed.sizeBytes,
            service = stream.debridCacheStatus?.providerName?.let(::prettyService)
                ?: resolve?.service?.takeIf { DebridProviders.isSupported(it) }?.let { prettyService(DebridProviders.displayName(it)) }
                ?: parsed.service,
            ready = ready
        )
    }

    private fun prettyService(name: String): String = if (name.equals("torbox", ignoreCase = true)) "TorBox" else name

    private fun parse(head: String, file: String?, quality: String?): StreamFacts {
        val everything = listOfNotNull(head, file, quality).joinToString("\n").take(2048)
        val release = StreamRankingFacts.parse(everything)
        val heard = LinkedHashSet<String>()
        flags.forEach { (name, marks) -> if (marks.any { it in everything }) heard += name }
        spoken.forEach { (name, pattern) -> if (pattern.isIn(everything)) heard += name }
        if ("español latino" in heard) heard -= "español"
        val languages = when {
            heard.isNotEmpty() -> spoken.map { it.first }.filter { it in heard }
            several.isIn(everything) -> listOf("varios idiomas")
            two.isIn(everything) -> listOf("dos idiomas")
            else -> emptyList()
        }
        val tag = serviceTag.matcher(head.substringBefore('\n') + "\n")
        return StreamFacts(
            height = release.resolution,
            origin = release.quality,
            codec = release.codec,
            tenBit = tenBit.isIn(everything),
            hdr = "HDR" in release.visual,
            dolbyVision = "DV" in release.visual,
            languages = languages,
            subtitled = subtitles.isIn(everything),
            sizeBytes = sizeIn(head),
            service = if (tag.find()) services[tag.group(1).orEmpty().uppercase(Locale.ROOT)] else null,
            ready = when {
                waitTag.matcher(head).find() -> StreamReady.AFTER_DOWNLOAD
                readyTag.matcher(head).find() -> StreamReady.NOW
                else -> StreamReady.UNKNOWN
            },
            seeds = seeds.matcher(head).let { if (it.find()) it.group(1)?.toIntOrNull() else null }
        )
    }

    private fun sizeIn(text: String): Long? {
        val found = size.matcher(text)
        if (!found.find()) return null
        val number = found.group(1).orEmpty().replace(',', '.').toDoubleOrNull() ?: return null
        val unit = when (found.group(2).orEmpty().uppercase(Locale.ROOT)) {
            "TB" -> 1024.0 * 1024 * 1024 * 1024
            "GB", "GIB" -> 1024.0 * 1024 * 1024
            else -> 1024.0 * 1024
        }
        return (number * unit).toLong().takeIf { it > 0L }
    }

    /** "4K", "1080p"; null when the source does not say it. */
    fun quality(facts: StreamFacts): String? = when (facts.height) {
        0 -> null
        2160 -> "4K"
        1440 -> "2K"
        else -> "${facts.height}p"
    }

    /** "HEVC 10 bits, japonés y español, con subtítulos"; null when nothing of it is known. */
    fun about(facts: StreamFacts): String? {
        val video = listOfNotNull(
            when (facts.codec) {
                "HEVC" -> "HEVC"
                "AVC" -> "H.264"
                "AV1" -> "AV1"
                else -> null
            },
            "Dolby Vision".takeIf { facts.dolbyVision },
            "HDR".takeIf { facts.hdr && !facts.dolbyVision },
            tr("10 bits", "10-bit").takeIf { facts.tenBit && !facts.hdr && !facts.dolbyVision }
        ).joinToString(" ").ifEmpty { originWord(facts.origin) }
        val audio = when (facts.languages.size) {
            0 -> null
            1 -> languageName(facts.languages.first())
            // "japonés e inglés": "y" changes before the sound of an i.
            2 -> facts.languages.map(::languageName).let { (first, second) ->
                val and = if (second.startsWith("i", ignoreCase = true)) "e" else "y"
                tr("$first $and $second", "$first and $second")
            }
            else -> facts.languages.take(2).joinToString(", ", transform = ::languageName) +
                tr(" y ${facts.languages.size - 2} más", " and ${facts.languages.size - 2} more")
        }
        return listOfNotNull(video, audio, tr("con subtítulos", "with subtitles").takeIf { facts.subtitled })
            .joinToString(", ")
            .replaceFirstChar { it.uppercase() }
            .ifEmpty { null }
    }

    /** [facts][StreamFacts.languages] keep the Spanish names; this is how each one is shown. */
    private fun languageName(name: String): String = tr(name, englishNames[name] ?: name)

    private val englishNames = mapOf(
        "español latino" to "Latin Spanish", "español" to "Spanish", "japonés" to "Japanese", "inglés" to "English",
        "coreano" to "Korean", "chino" to "Chinese", "portugués" to "Portuguese", "francés" to "French",
        "alemán" to "German", "italiano" to "Italian", "ruso" to "Russian", "hindi" to "Hindi", "árabe" to "Arabic",
        "turco" to "Turkish", "polaco" to "Polish", "varios idiomas" to "several languages", "dos idiomas" to "two languages"
    )

    private fun originWord(origin: StreamReleaseQuality): String? = when (origin) {
        StreamReleaseQuality.REMUX, StreamReleaseQuality.BLURAY -> "Blu-ray"
        StreamReleaseQuality.WEB_DL, StreamReleaseQuality.WEBRIP -> "Web"
        StreamReleaseQuality.HDTV -> "TV"
        StreamReleaseQuality.DVD -> "DVD"
        StreamReleaseQuality.CAM -> tr("Grabada en el cine", "Filmed in a cinema")
        StreamReleaseQuality.UNKNOWN -> null
    }

    /** "TorBox, carga al instante". */
    fun state(stream: Stream, facts: StreamFacts, tooHeavy: Boolean): String {
        if (tooHeavy) return tr("Muy pesado para tu internet", "Too heavy for your internet")
        val from = facts.service ?: stream.pluginSourceName?.takeIf { it.isNotBlank() } ?: stream.addonName
        return when {
            stream.isExternal() -> tr("Se abre en otra aplicación", "Opens in another app")
            stream.isYouTube() -> "YouTube"
            stream.isUsenet() -> tr("Usenet, se prepara al abrirla", "Usenet, prepared when you open it")
            facts.ready == StreamReady.AFTER_DOWNLOAD -> tr("$from, hay que descargarlo primero", "$from, has to download first")
            facts.ready == StreamReady.CHECKING -> tr("$from, comprobando", "$from, checking")
            facts.ready == StreamReady.NOW -> tr("$from, carga al instante", "$from, starts right away")
            stream.isTorrent() && (facts.seeds ?: 0) > 0 -> tr("Torrent, ${facts.seeds} personas lo comparten", "Torrent, shared by ${facts.seeds} people")
            stream.isTorrent() -> "Torrent"
            else -> from
        }
    }

    fun size(bytes: Long?): String? {
        if (bytes == null || bytes <= 0L) return null
        val gib = bytes / (1024.0 * 1024.0 * 1024.0)
        return if (gib >= 1.0) String.format(Locale.getDefault(), "%.1f GB", gib)
        else "${(gib * 1024.0).toInt().coerceAtLeast(1)} MB"
    }
}

/** What this TV plays without trouble. */
@Immutable
data class TvLimits(
    val height: Int,
    val hevc: Boolean,
    val hevc10: Boolean,
    val av1: Boolean,
    val megabits: Int
) {
    /** A film whose average takes nearly all of the connection stops at its busiest scenes. */
    fun tooHeavy(facts: StreamFacts, runtimeMinutes: Int?): Boolean =
        facts.megabits(runtimeMinutes)?.let { it > megabits * 0.8 } == true

    private fun plays(facts: StreamFacts): Boolean = when (facts.codec) {
        "HEVC" -> hevc && (hevc10 || !(facts.tenBit || facts.hdr || facts.dolbyVision))
        "AV1" -> av1
        "AVC" -> !facts.tenBit
        else -> true
    }

    /** The source that looks best among those that start at once and never stop, or null. */
    fun best(streams: List<Stream>, runtimeMinutes: Int?): Stream? {
        var best: Stream? = null
        var bestRank = Double.NEGATIVE_INFINITY
        for (stream in streams) {
            if (stream.isExternal() || stream.isUsenet()) continue
            val facts = StreamWords.read(stream)
            if (facts.ready != StreamReady.NOW || facts.height == 0 || facts.height > height) continue
            if (facts.origin == StreamReleaseQuality.CAM || !plays(facts)) continue
            if (tooHeavy(facts, runtimeMinutes)) continue
            val needs = facts.megabits(runtimeMinutes)
            // Beyond 60% of the connection a larger file only brings pauses.
            val comfort = when {
                needs == null -> 0.0
                needs <= megabits * 0.6 -> 1.0 + needs / megabits
                else -> 0.5
            }
            val origin = when (facts.origin) {
                StreamReleaseQuality.REMUX, StreamReleaseQuality.BLURAY -> 0.6
                StreamReleaseQuality.WEB_DL -> 0.5
                StreamReleaseQuality.WEBRIP -> 0.4
                else -> 0.0
            }
            val rank = facts.height / 100.0 + comfort + origin
            // Equal ones keep the order of the list, which is the order the user chose.
            if (rank > bestRank + 0.0001) {
                best = stream
                bestRank = rank
            }
        }
        return best
    }

    companion object {
        @Volatile
        private var known: TvLimits? = null

        /** Asks the TV once. Not for the main thread: listing the decoders takes a while. */
        fun of(context: Context): TvLimits {
            val megabits = ConnectionSpeed.megabits(context)
            known?.let { return if (it.megabits == megabits) it else it.copy(megabits = megabits).also { new -> known = new } }
            val decoders = runCatching {
                MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos.filter { !it.isEncoder && it.isInHardware() }
            }.getOrDefault(emptyList())
            val hevc = decoders.firstOrNull { "video/hevc" in it.supportedTypes }
            val screen = runCatching {
                val display = context.getSystemService(DisplayManager::class.java)?.getDisplay(Display.DEFAULT_DISPLAY)
                display?.supportedModes?.maxOf { minOf(it.physicalHeight, it.physicalWidth) }
            }.getOrNull() ?: 1080
            return TvLimits(
                // A 4K file fills the memory of a TV with 1 GB, whatever its screen is.
                height = if (DeviceMemoryTier.isLowRam) minOf(screen, 1080) else maxOf(screen, 1080),
                hevc = hevc != null,
                hevc10 = hevc?.let { info ->
                    runCatching {
                        info.getCapabilitiesForType("video/hevc").profileLevels.any {
                            it.profile == MediaCodecInfo.CodecProfileLevel.HEVCProfileMain10
                        }
                    }.getOrDefault(false)
                } ?: false,
                av1 = decoders.any { "video/av01" in it.supportedTypes },
                megabits = megabits
            ).also { known = it }
        }

        private fun MediaCodecInfo.isInHardware(): Boolean =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                isHardwareAccelerated
            } else {
                !name.startsWith("OMX.google.") && !name.startsWith("c2.android.")
            }
    }
}

/** The speed of the internet at home, as the user said it or as the speed test measured it. */
object ConnectionSpeed {
    private const val PREFS = "kai_connection"
    private const val KEY_MEGABITS = "megabits"
    const val DEFAULT_MEGABITS = 30
    val CHOICES = listOf(10, 20, 30, 50, 100, 200, 500)

    fun megabits(context: Context): Int = context.applicationContext
        .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        .getInt(KEY_MEGABITS, DEFAULT_MEGABITS)

    fun choose(context: Context, megabits: Int) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putInt(KEY_MEGABITS, megabits.coerceIn(1, 10_000)).apply()
    }
}
