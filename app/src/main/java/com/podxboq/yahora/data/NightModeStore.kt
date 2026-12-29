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
 * Remembers whether night mode is on. Like the chosen view, a preference about
 * this phone: outside the database and its backups.
 */
class NightModeStore(private val preferences: SharedPreferences) {

    fun read(): Boolean = preferences.getBoolean(KEY, false)

    fun write(isNightMode: Boolean) {
        preferences.edit { putBoolean(KEY, isNightMode) }
    }

    private companion object {
        const val KEY = "night_mode"
    }
}
