package com.nuvio.tv.ui.screens.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.OpenableColumns
import android.provider.Settings
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nuvio.tv.R
import com.nuvio.tv.core.fonts.OwnFontFile
import com.nuvio.tv.core.fonts.OwnFontStore
import com.nuvio.tv.core.fonts.siblingWeights
import com.nuvio.tv.core.fonts.tvStorageRoots
import com.nuvio.tv.core.player.SubtitleFonts
import com.nuvio.tv.core.qr.QrCodeGenerator
import com.nuvio.tv.core.server.DeviceIpAddress
import com.nuvio.tv.core.server.SubtitleFontUploadServer
import com.nuvio.tv.core.util.readAppLogoBytes
import com.nuvio.tv.core.util.tr
import com.nuvio.tv.core.util.withAppLocale
import com.nuvio.tv.ui.kai.KaiAppearance
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** A folder of the TV while a font is looked for in it. [folder] is null at the list of drives. */
internal data class FontFolder(
    val folder: File? = null,
    val folders: List<Pair<File, String>> = emptyList(),
    val fonts: List<File> = emptyList(),
    val loading: Boolean = false
)

/** Brings a font of the user into the app, from a drive of the TV or from the phone, and puts it on. */
@HiltViewModel
internal class AppFontViewModel @Inject constructor(@ApplicationContext private val context: Context) : ViewModel() {
    private val store = OwnFontStore.get(context)
    val files: StateFlow<List<OwnFontFile>> = store.files

    private val mutableFolder = MutableStateFlow<FontFolder?>(null)
    val folder: StateFlow<FontFolder?> = mutableFolder.asStateFlow()

    private val mutablePhone = MutableStateFlow(SubtitleFontImportState())
    val phone: StateFlow<SubtitleFontImportState> = mutablePhone.asStateFlow()

    private val mutableMessage = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = mutableMessage.asStateFlow()

    private var roots: List<Pair<File, String>> = emptyList()
    private var server: SubtitleFontUploadServer? = null

    fun choose(family: String) = KaiAppearance.chooseOwnFont(family)

    fun fontFamily(family: String) = store.fontFamily(family)

    fun remove(family: String) {
        if (KaiAppearance.ownFont == family) KaiAppearance.chooseOwnFont(null)
        viewModelScope.launch(Dispatchers.IO) { runCatching { store.remove(family) } }
    }

    fun clearMessage() { mutableMessage.value = null }

    // ---- From the TV or a USB drive -------------------------------------------------------------

    /** Whether the files of the drives can be read without asking for anything. */
    fun canReadFiles(): Boolean = if (Build.VERSION.SDK_INT >= 30) {
        // The system itself fails when it has no storage to answer for.
        runCatching { Environment.isExternalStorageManager() }.getOrDefault(false)
    } else {
        context.checkSelfPermission(android.Manifest.permission.READ_EXTERNAL_STORAGE) == android.content.pm.PackageManager.PERMISSION_GRANTED
    }

    /** The file picker of the system, on the TVs that have one. */
    fun pickerIntent(): Intent? = Intent(Intent.ACTION_OPEN_DOCUMENT)
        .addCategory(Intent.CATEGORY_OPENABLE)
        .setType("*/*")
        .takeIf { it.resolveActivity(context.packageManager) != null }

    fun allFilesIntent(): Intent? {
        if (Build.VERSION.SDK_INT < 30) return null
        return Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:${context.packageName}"))
            .takeIf { it.resolveActivity(context.packageManager) != null }
    }

    fun openDrives() {
        roots = tvStorageRoots(context)
        mutableFolder.value = FontFolder(folders = roots)
    }

    fun open(target: File) {
        mutableFolder.value = FontFolder(folder = target, loading = true)
        viewModelScope.launch {
            val found = withContext(Dispatchers.IO) {
                val all = target.listFiles().orEmpty().filterNot { it.isHidden }.sortedBy { it.name.lowercase() }
                FontFolder(
                    folder = target,
                    folders = all.filter { it.isDirectory }.map { it to it.name },
                    fonts = all.filter { it.isFile && it.extension.lowercase() in setOf("ttf", "otf") }
                )
            }
            if (mutableFolder.value?.folder == target) mutableFolder.value = found
        }
    }

    /** One folder up; from the top of a drive, back to the list of drives; from there, closes it. */
    fun up() {
        val current = mutableFolder.value?.folder
        when {
            current == null -> mutableFolder.value = null
            roots.any { it.first == current } -> openDrives()
            else -> current.parentFile?.let(::open) ?: openDrives()
        }
    }

    fun use(file: File) {
        viewModelScope.launch {
            val font = withContext(Dispatchers.IO) {
                bring(file.name, file.length()) { file.readBytes() }?.also {
                    siblingWeights(file).forEach { other -> bring(other.name, other.length()) { other.readBytes() } }
                }
            }
            if (put(font)) mutableFolder.value = null
        }
    }

    fun use(uri: Uri?) {
        uri ?: return
        viewModelScope.launch {
            val font = withContext(Dispatchers.IO) {
                runCatching {
                    val columns = arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE)
                    val (name, size) = context.contentResolver.query(uri, columns, null, null, null)?.use { row ->
                        if (row.moveToFirst()) row.getString(0) to row.getLong(1) else null
                    } ?: ((uri.lastPathSegment ?: "").substringAfterLast('/') to 0L)
                    bring(name, size) { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } }
                }.getOrNull()
            }
            put(font)
        }
    }

    private fun bring(name: String, size: Long, read: () -> ByteArray?): OwnFontFile? = runCatching {
        if (size > SubtitleFonts.MAX_BYTES) null else read()?.let { store.import(name, it) }
    }.getOrNull()

    private fun put(font: OwnFontFile?): Boolean {
        if (font == null) {
            mutableMessage.value = tr(
                "Ese archivo no se puede usar. Tiene que ser una letra .ttf u .otf de hasta 10 MB.",
                "That file cannot be used. It has to be a .ttf or .otf font of up to 10 MB."
            )
            return false
        }
        KaiAppearance.chooseOwnFont(font.family)
        mutableMessage.value = tr("Toda la app usa ahora ${font.family}", "The whole app now uses ${font.family}")
        return true
    }

    // ---- From the phone -------------------------------------------------------------------------

    fun startPhone() {
        stopServer()
        val ip = DeviceIpAddress.get(context)
        val started = ip?.let {
            val logo by lazy { context.readAppLogoBytes() }
            SubtitleFontUploadServer.startOnAvailablePort(
                context = context,
                onFontUploaded = ::received,
                logoProvider = { logo },
                purpose = tr("Letra de la app", "App font") to tr(
                    "Elige el archivo .ttf u .otf. Toda la app de la TV cambia a esa letra. Si la letra viene en varios archivos, envía también el de la negrita (Bold).",
                    "Choose the .ttf or .otf file. The whole app on the TV changes to that font. If the font comes in several files, send the bold one too."
                )
            )
        }
        if (started == null) {
            val problem = if (ip == null) R.string.error_network_required else R.string.error_server_ports_unavailable
            mutablePhone.value = SubtitleFontImportState(isActive = true, error = context.withAppLocale().getString(problem))
            return
        }
        server = started
        val url = "http://$ip:${started.listeningPort}"
        mutablePhone.value = SubtitleFontImportState(isActive = true, qrCodeBitmap = QrCodeGenerator.generate(url, 512), serverUrl = url)
    }

    fun stopPhone() {
        stopServer()
        mutablePhone.value = SubtitleFontImportState()
    }

    private fun received(name: String, bytes: ByteArray): Boolean {
        val font = runCatching { store.import(name, bytes) }.getOrNull() ?: return false
        viewModelScope.launch { put(font) }
        return true
    }

    private fun stopServer() {
        server?.stop()
        server = null
    }

    override fun onCleared() = stopServer()
}
