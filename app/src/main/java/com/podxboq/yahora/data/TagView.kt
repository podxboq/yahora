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
import androidx.core.content.edit

/**
 * How the cloud draws its tags. A matter of how well the user sees and how
 * precisely they can tap; it never changes what a tag does or where it sorts.
 */
enum class TagView {
    /** Small flowing chips, each as wide as its name. The default. */
    TAGS,

    /** Large blocks of one size in columns, drawn to the user's [BlockSettings]. */
    BLOCK,

    /** One tag per row, the whole row to touch. */
    LIST,
}

/**
 * Remembers the chosen [TagView] and how blocks are drawn. They are preferences
 * about this screen and phone, not part of the log, so they live outside the
 * database and its backups.
 */
interface TagViewStore {
    fun read(): TagView
    fun write(view: TagView)
    fun readBlockSettings(): BlockSettings
    fun writeBlockSettings(settings: BlockSettings)
}

class SharedPreferencesTagViewStore(private val preferences: SharedPreferences) : TagViewStore {

    /**
     * Falls back to [TagView.TAGS], which is also where the "COMPACT" and
     * "NORMAL" that 0.3.0 saved belong: tags took the place of both.
     */
    override fun read(): TagView {
        val saved = preferences.getString(KEY, null)
        return TagView.entries.firstOrNull { it.name == saved } ?: TagView.TAGS
    }

    override fun write(view: TagView) {
        preferences.edit().putString(KEY, view.name).apply()
    }

    override fun readBlockSettings(): BlockSettings {
        val defaults = BlockSettings()
        return BlockSettings(
            columns = preferences.getInt(KEY_BLOCK_COLUMNS, defaults.columns),
            height = preferences.getInt(KEY_BLOCK_HEIGHT, defaults.height),
            textSize = preferences.getInt(KEY_BLOCK_TEXT_SIZE, defaults.textSize),
            spacing = preferences.getInt(KEY_BLOCK_SPACING, defaults.spacing),
        ).coercedToLimits()
    }

    override fun writeBlockSettings(settings: BlockSettings) {
        preferences.edit {
            putInt(KEY_BLOCK_COLUMNS, settings.columns)
            putInt(KEY_BLOCK_HEIGHT, settings.height)
            putInt(KEY_BLOCK_TEXT_SIZE, settings.textSize)
            putInt(KEY_BLOCK_SPACING, settings.spacing)
        }
    }

    private companion object {
        const val KEY = "tag_view"
        const val KEY_BLOCK_COLUMNS = "block_columns"
        const val KEY_BLOCK_HEIGHT = "block_height"
        const val KEY_BLOCK_TEXT_SIZE = "block_text_size"
        const val KEY_BLOCK_SPACING = "block_spacing"
    }
}
