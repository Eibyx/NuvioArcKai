package com.nuvio.tv.core.fonts

import android.content.Context
import android.os.Environment
import android.os.storage.StorageManager
import java.io.File

/** The storage of the TV and every USB drive in it, with the name the system gives to each. */
internal fun tvStorageRoots(context: Context): List<Pair<File, String>> {
    val roots = linkedSetOf<String>()
    @Suppress("DEPRECATION")
    Environment.getExternalStorageDirectory()?.let { roots += it.absolutePath }
    context.getExternalFilesDirs(null).filterNotNull()
        .map { it.absolutePath.substringBefore("/Android/data/") }
        .filterTo(roots) { it.isNotBlank() }
    File("/storage").listFiles()
        ?.filter { it.isDirectory && it.canRead() && it.name != "emulated" && it.name != "self" }
        ?.mapTo(roots) { it.absolutePath }
    val storage = context.getSystemService(StorageManager::class.java)
    return roots.map { path ->
        val file = File(path)
        val name = runCatching { storage?.getStorageVolume(file)?.getDescription(context) }.getOrNull()
        file to (name?.takeIf { it.isNotBlank() } ?: file.name)
    }
}
