package com.nuvio.tv.ui.navigation

import androidx.navigation.NavController

/**
 * Opens a page asked for from outside the app: a link, or the row of the TV's own home.
 *
 * launchSingleTop is not enough here. When the page on screen is of the same kind it only changes
 * its arguments, and the page keeps showing (and playing) the title that it already had. So a page
 * of another title is a new one, and Back returns to the previous title.
 */
fun NavController.openFromOutside(route: String, page: String, vararg arguments: Pair<String, String>) {
    val current = currentBackStackEntry
    val alreadyOpen = current?.destination?.route == page &&
        arguments.all { (name, value) -> current.arguments?.getString(name) == value }
    if (!alreadyOpen) navigate(route)
}
