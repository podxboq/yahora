/*
 * Copyright (C) 2026 podxboq
 *
 * This file is part of Yahora.
 *
 * Yahora is free software: you can redistribute it and/or modify it under the
 * terms of the GNU General Public License as published by the Free Software
 * Foundation, either version 3 of the License, or (at your option) any later
 * version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT
 * ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS
 * FOR A PARTICULAR PURPOSE. See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with
 * this program. If not, see <https://www.gnu.org/licenses/>.
 */
package com.podxboq.yahora.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import com.podxboq.yahora.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class AboutDialogTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val application = shadowOf(RuntimeEnvironment.getApplication())

    /** The link just handed to the system, or null if there was none. */
    private fun nextOpened(): String? = application.nextStartedActivity?.dataString

    @Test
    fun `about names the version, the licence and both authors`() {
        composeRule.setContent { AboutDialog(onDismiss = {}, version = "9.8.7") }

        listOf(
            "Version 9.8.7",
            "Author: podxboq",
            "Co-author: Claude, by Anthropic",
            "GNU General Public License v3.0 or later",
        ).forEach { composeRule.onNodeWithText(it).performScrollTo().assertIsDisplayed() }
    }

    @Test
    fun `about links to every place the app can be downloaded from`() {
        composeRule.setContent { AboutDialog(onDismiss = {}) }

        mapOf(
            "F-Droid" to "https://f-droid.org/packages/com.podxboq.yahora/",
            "Google Play" to "https://play.google.com/store/apps/details?id=com.podxboq.yahora",
            "GitHub" to "https://github.com/podxboq/yahora/releases",
        ).forEach { (place, url) ->
            composeRule.onNodeWithText(place).performScrollTo().performClick()
            assertEquals(url, nextOpened())
        }
    }

    @Test
    fun `a contributor links to their GitHub profile`() {
        composeRule.setContent { AboutDialog(onDismiss = {}) }

        composeRule.onNodeWithText("decitre").performScrollTo().performClick()

        assertEquals("https://github.com/decitre", nextOpened())
    }

    @Test
    fun `contributors are drawn as small chips, side by side`() {
        composeRule.setContent { AboutDialog(onDismiss = {}) }

        val first = composeRule.onNodeWithText("decitre").getUnclippedBoundsInRoot()
        val second = composeRule.onNodeWithText("Grazouillis").getUnclippedBoundsInRoot()

        assertEquals(first.top, second.top)
        assertTrue(first.right < second.left)
        assertTrue(first.bottom - first.top < 48.dp)
    }

    @Test
    fun `contributors are listed alphabetically, each one once`() {
        val names = RuntimeEnvironment.getApplication().resources
            .getStringArray(R.array.contributors).toList()

        assertTrue(names.isNotEmpty())
        assertEquals(names.distinct().sortedWith(String.CASE_INSENSITIVE_ORDER), names)
    }

    @Test
    fun `a link on a phone with no browser does nothing`() {
        // Has Robolectric refuse, as Android does, what no installed app handles.
        application.checkActivities(true)
        composeRule.setContent { AboutDialog(onDismiss = {}) }

        composeRule.onNodeWithText("F-Droid").performScrollTo().performClick()

        assertNull(nextOpened())
        composeRule.onNodeWithText("F-Droid").assertIsDisplayed()
    }
}
