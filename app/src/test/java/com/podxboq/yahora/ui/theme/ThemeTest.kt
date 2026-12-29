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
package com.podxboq.yahora.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ThemeTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `night mode is black whatever the system theme`() {
        var background = Color.Unspecified
        composeRule.setContent {
            YahoraTheme(isNightMode = true, darkTheme = false) {
                background = MaterialTheme.colorScheme.background
            }
        }
        composeRule.waitForIdle()

        assertEquals(Color.Black, background)
    }

    /** The usual actions are warm at night, so a pale warning would pass for one. */
    @Test
    fun `at night a warning is legible and stands apart from other actions`() {
        var contrast = 0f
        var saturationGap = 0f
        composeRule.setContent {
            YahoraTheme(isNightMode = true) {
                val scheme = MaterialTheme.colorScheme
                contrast = (scheme.error.luminance() + 0.05f) /
                    (scheme.surfaceContainerHigh.luminance() + 0.05f)
                saturationGap = scheme.primary.green - scheme.error.green
            }
        }
        composeRule.waitForIdle()

        assertTrue("contrast was $contrast", contrast >= 4.5f)
        assertTrue("green gap was $saturationGap", saturationGap > 0.2f)
    }

    @Test
    fun `a tag colour is untouched by day`() {
        assertEquals(Color.Yellow, tagColorIn(isNightMode = false))
    }

    @Test
    fun `a tag colour is dimmer at night and keeps its hue`() {
        val night = tagColorIn(isNightMode = true)

        assertTrue(night.luminance() < Color.Yellow.luminance())
        assertEquals(night.red, night.green, 0.01f)
        assertTrue(night.red > night.blue)
    }

    private fun tagColorIn(isNightMode: Boolean): Color {
        var shown = Color.Unspecified
        composeRule.setContent {
            YahoraTheme(isNightMode = isNightMode, darkTheme = false) {
                shown = tagColor(Color.Yellow)
            }
        }
        composeRule.waitForIdle()
        return shown
    }
}
