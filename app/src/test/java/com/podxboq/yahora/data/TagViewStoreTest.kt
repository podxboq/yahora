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
package com.podxboq.yahora.data

import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class TagViewStoreTest {

    private val preferences = RuntimeEnvironment.getApplication()
        .getSharedPreferences("view-test", Context.MODE_PRIVATE)

    @Test
    fun `the tags view is shown until another one is chosen`() {
        assertEquals(TagView.TAGS, SharedPreferencesTagViewStore(preferences).read())
    }

    @Test
    fun `the chosen view is remembered`() {
        SharedPreferencesTagViewStore(preferences).write(TagView.LIST)

        assertEquals(TagView.LIST, SharedPreferencesTagViewStore(preferences).read())
    }

    @Test
    fun `a view this version does not know falls back to tags`() {
        preferences.edit().putString("tag_view", "MOSAIC").commit()

        assertEquals(TagView.TAGS, SharedPreferencesTagViewStore(preferences).read())
    }

    /** What 0.3.0 wrote, before its two flowing views became one. */
    @Test
    fun `an update moves the compact and normal views to tags and keeps the list`() {
        val moved = listOf("COMPACT", "NORMAL", "LIST").map { saved ->
            preferences.edit().putString("tag_view", saved).commit()
            SharedPreferencesTagViewStore(preferences).read()
        }

        assertEquals(listOf(TagView.TAGS, TagView.TAGS, TagView.LIST), moved)
    }

    @Test
    fun `the block settings have defaults until they are changed`() {
        assertEquals(BlockSettings(), SharedPreferencesTagViewStore(preferences).readBlockSettings())
    }

    @Test
    fun `the block settings are remembered`() {
        val chosen = BlockSettings(columns = 3, height = 96, textSize = 26, spacing = 12)

        SharedPreferencesTagViewStore(preferences).writeBlockSettings(chosen)

        assertEquals(chosen, SharedPreferencesTagViewStore(preferences).readBlockSettings())
    }

    @Test
    fun `block settings out of range are brought back into it`() {
        SharedPreferencesTagViewStore(preferences).writeBlockSettings(
            BlockSettings(columns = 0, height = 9_000, textSize = 1, spacing = 500),
        )

        assertEquals(
            BlockSettings(columns = 1, height = 224, textSize = 14, spacing = 20),
            SharedPreferencesTagViewStore(preferences).readBlockSettings(),
        )
    }
}
