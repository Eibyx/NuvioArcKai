package com.nuvio.tv.core.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

/**
 * Opens a web page. Many TVs have no browser: Android then throws, which closed the app from the
 * sign-in screen. What is said instead is where to find it with the phone.
 */
fun Context.openLink(url: String): Boolean {
    val opened = runCatching {
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }.isSuccess
    if (!opened) {
        val address = readableLink(url)
        Toast.makeText(
            this,
            tr("Esta TV no tiene navegador. Ábrelo en tu celular: $address", "This TV has no browser. Open it on your phone: $address"),
            Toast.LENGTH_LONG
        ).show()
    }
    return opened
}

/** "nuvio.tv/terms": what somebody has to type, with nothing else. */
internal fun readableLink(url: String): String =
    url.substringAfter("://").removePrefix("www.").substringBefore('?').substringBefore('#').trimEnd('/')
