package com.nuvio.tv.ui.navigation

import android.os.Bundle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.Test

class OpenFromOutsideTest {
    private fun showing(page: String?, id: String?): NavController {
        val bundle = mockk<Bundle> {
            every { getString("itemId") } returns id
            every { getString("itemType") } returns "movie"
        }
        val entry = mockk<NavBackStackEntry> {
            every { destination.route } returns page
            every { arguments } returns bundle
        }
        return mockk(relaxed = true) { every { currentBackStackEntry } returns entry }
    }

    private fun NavController.open(id: String) =
        openFromOutside("detail/$id/movie", "detail", "itemId" to id, "itemType" to "movie")

    @Test
    fun `another title gets a page of its own`() {
        val controller = showing("detail", "tt1")
        controller.open("tt2")
        // Without options: launchSingleTop would keep the page of the first title.
        verify(exactly = 1) { controller.navigate("detail/tt2/movie") }
    }

    @Test
    fun `the title that is already open is not opened twice`() {
        val controller = showing("detail", "tt1")
        controller.open("tt1")
        verify(exactly = 0) { controller.navigate(any<String>()) }
    }

    @Test
    fun `a title opens from any other page`() {
        val controller = showing("home", null)
        controller.open("tt1")
        verify(exactly = 1) { controller.navigate("detail/tt1/movie") }
    }
}
