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
package com.podxboq.yahora

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.podxboq.yahora.data.BackupRepository
import com.podxboq.yahora.data.ContentResolverBackupFiles
import com.podxboq.yahora.data.EntryRepository
import com.podxboq.yahora.data.NightModeStore
import com.podxboq.yahora.data.SharedPreferencesTagViewStore
import com.podxboq.yahora.data.TagRepository
import com.podxboq.yahora.data.YahoraDatabase
import com.podxboq.yahora.ui.YahoraApp
import com.podxboq.yahora.ui.theme.YahoraTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val database = YahoraDatabase.getInstance(applicationContext)
        val tagRepository = TagRepository(database.tagDao())
        val entryRepository = EntryRepository(database.entryDao())
        val backupRepository = BackupRepository(
            database.backupDao(),
            ContentResolverBackupFiles(contentResolver),
        )
        val preferences = getPreferences(MODE_PRIVATE)
        val tagViewStore = SharedPreferencesTagViewStore(preferences)
        val nightModeStore = NightModeStore(preferences)

        showSystemBars(nightModeStore.read())
        setContent {
            var isNightMode by remember { mutableStateOf(nightModeStore.read()) }

            YahoraTheme(isNightMode = isNightMode) {
                YahoraApp(
                    tagRepository = tagRepository,
                    entryRepository = entryRepository,
                    backupRepository = backupRepository,
                    tagViewStore = tagViewStore,
                    isNightMode = isNightMode,
                    onNightModeChange = {
                        nightModeStore.write(it)
                        isNightMode = it
                        showSystemBars(it)
                    },
                )
            }
        }
    }

    /**
     * Draws behind the system bars. Their icons follow the system theme, except
     * in night mode, which is dark even when the system is not.
     */
    private fun showSystemBars(isNightMode: Boolean) {
        if (isNightMode) {
            val dark = SystemBarStyle.dark(Color.TRANSPARENT)
            enableEdgeToEdge(statusBarStyle = dark, navigationBarStyle = dark)
        } else {
            enableEdgeToEdge()
        }
    }
}
