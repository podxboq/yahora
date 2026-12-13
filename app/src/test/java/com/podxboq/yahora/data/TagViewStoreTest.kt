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
    fun `the normal view is shown until another one is chosen`() {
        assertEquals(TagView.NORMAL, SharedPreferencesTagViewStore(preferences).read())
    }

    @Test
    fun `the chosen view is remembered`() {
        SharedPreferencesTagViewStore(preferences).write(TagView.LIST)

        assertEquals(TagView.LIST, SharedPreferencesTagViewStore(preferences).read())
    }

    @Test
    fun `a view this version does not know falls back to normal`() {
        preferences.edit().putString("tag_view", "MOSAIC").commit()

        assertEquals(TagView.NORMAL, SharedPreferencesTagViewStore(preferences).read())
    }
}
