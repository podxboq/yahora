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

import android.content.SharedPreferences

/**
 * How the cloud draws its tags. A matter of how well the user sees and how
 * precisely they can tap; it never changes what a tag does or where it sorts.
 */
enum class TagView {
    /** Small flowing chips: the most tags on one screen. */
    COMPACT,

    /** Flowing chips tall enough to hit comfortably. The default. */
    NORMAL,

    /** One tag per row, the whole row to touch. */
    LIST,
}

/**
 * Remembers the chosen [TagView]. It is a preference about this screen and
 * phone, not part of the log, so it lives outside the database and its backups.
 */
interface TagViewStore {
    fun read(): TagView
    fun write(view: TagView)
}

class SharedPreferencesTagViewStore(private val preferences: SharedPreferences) : TagViewStore {

    override fun read(): TagView {
        val saved = preferences.getString(KEY, null)
        return TagView.entries.firstOrNull { it.name == saved } ?: TagView.NORMAL
    }

    override fun write(view: TagView) {
        preferences.edit().putString(KEY, view.name).apply()
    }

    private companion object {
        const val KEY = "tag_view"
    }
}
