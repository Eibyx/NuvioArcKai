package com.nuvio.tv.core.fonts

import android.content.Context
import android.graphics.Typeface
import android.os.Build
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.nuvio.tv.core.player.isSupportedSubtitleFont
import java.io.File
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** One file of a font the user brought. The files of one [family] are its weights. */
@Serializable
data class OwnFontFile(
    val id: String,
    val family: String,
    val weight: Int = 400,
    val italic: Boolean = false,
    val variable: Boolean = false
)

/**
 * The fonts the user brought for the texts of the whole app. They are copied to the app's own
 * folder, so the USB drive or the file they came from can go. Only this TV has them: they are not
 * part of what the account keeps.
 */
class OwnFontStore internal constructor(
    private val dir: File,
    /** Whether the TV can draw with it: a broken font must never reach the texts of the app. */
    private val opens: (File) -> Boolean = ::androidOpens
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val mutableFiles = MutableStateFlow(readIndex())
    val files: StateFlow<List<OwnFontFile>> = mutableFiles.asStateFlow()

    /** Keeps the font and says what it is, or null when the file cannot be used. */
    @Synchronized
    fun import(fileName: String, bytes: ByteArray): OwnFontFile? {
        if (!isSupportedSubtitleFont(fileName, bytes)) return null
        val look = FontLook.read(bytes) ?: return null
        val family = look.family ?: fileName.substringBeforeLast('.').trim().take(60).ifEmpty { return null }
        val font = OwnFontFile("own-${UUID.randomUUID()}", family, look.weight, look.italic, look.variable)
        dir.mkdirs()
        val target = file(font)
        val written = runCatching {
            target.writeBytes(bytes)
            check(opens(target))
            val replaced = files.value.filter { it.sameFace(font) }
            write(files.value - replaced.toSet() + font)
            replaced.forEach { file(it).delete() }
        }.isSuccess
        if (!written) target.delete()
        return font.takeIf { written }
    }

    @Synchronized
    fun remove(family: String) {
        val gone = files.value.filter { it.family == family }
        write(files.value - gone.toSet())
        gone.forEach { file(it).delete() }
    }

    /** What the texts are drawn with; null when it is not here any more, and the app keeps its own. */
    @OptIn(ExperimentalTextApi::class)
    fun fontFamily(family: String): FontFamily? {
        val usable = files.value.filter { it.family == family && opens(file(it)) }
        val fonts = usable.flatMap { font ->
            val style = if (font.italic) FontStyle.Italic else FontStyle.Normal
            if (font.variable && Build.VERSION.SDK_INT >= 26) {
                WEIGHTS.map { Font(file(font), it, style, FontVariation.Settings(FontVariation.weight(it.weight))) }
            } else {
                listOf(Font(file(font), FontWeight(font.weight), style))
            }
        }
        return fonts.takeIf { it.isNotEmpty() }?.let(::FontFamily)
    }

    private fun OwnFontFile.sameFace(other: OwnFontFile) =
        family == other.family && weight == other.weight && italic == other.italic

    private fun readIndex(): List<OwnFontFile> = runCatching {
        json.decodeFromString<List<OwnFontFile>>(index().readText()).filter { it.id.matches(ID) && file(it).isFile }
    }.getOrDefault(emptyList())

    private fun write(files: List<OwnFontFile>) {
        dir.mkdirs()
        val temporary = File(dir, "index.tmp")
        temporary.writeText(json.encodeToString(files))
        check(temporary.renameTo(index()))
        mutableFiles.value = files
    }

    private fun index() = File(dir, "index.json")

    private fun file(font: OwnFontFile) = File(dir, font.id)

    companion object {
        private val ID = Regex("own-[a-f0-9-]{36}")
        private val WEIGHTS = listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold)

        @Volatile
        private var instance: OwnFontStore? = null

        fun get(context: Context): OwnFontStore = instance ?: synchronized(this) {
            instance ?: OwnFontStore(File(context.applicationContext.filesDir, "app-fonts")).also { instance = it }
        }
    }
}

private fun androidOpens(file: File): Boolean = runCatching {
    file.isFile && (if (Build.VERSION.SDK_INT >= 26) Typeface.Builder(file).build() else Typeface.createFromFile(file)) != null
}.getOrDefault(false)

/**
 * The files next to [picked] that are other weights of the same family: with them the titles are
 * drawn with the real bold and not with a thickened one.
 */
internal fun siblingWeights(picked: File): List<File> {
    val family = FontLook.read(picked)?.takeIf { !it.variable }?.family ?: return emptyList()
    return picked.parentFile?.listFiles().orEmpty()
        .filter { it != picked && it.isFile && it.extension.lowercase() in setOf("ttf", "otf") }
        .take(MAX_NEIGHBOURS)
        .filter { other ->
            val look = FontLook.read(other)
            look != null && look.family == family && !look.italic && !look.variable && look.weight in 400..700
        }
}

private const val MAX_NEIGHBOURS = 200
