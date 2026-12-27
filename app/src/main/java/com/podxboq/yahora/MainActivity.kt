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

import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.podxboq.yahora.ui.GridSettings
import com.podxboq.yahora.ui.LocalGrid
import com.podxboq.yahora.ui.LocalEditGrid
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.podxboq.yahora.data.BackupRepository
import com.podxboq.yahora.data.ContentResolverBackupFiles
import com.podxboq.yahora.data.EntryRepository
import com.podxboq.yahora.data.SharedPreferencesTagViewStore
import com.podxboq.yahora.data.TagRepository
import com.podxboq.yahora.data.YahoraDatabase
import com.podxboq.yahora.ui.YahoraApp
import com.podxboq.yahora.ui.theme.YahoraTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = YahoraDatabase.getInstance(applicationContext)
        val tagRepository = TagRepository(database.tagDao())
        val entryRepository = EntryRepository(database.entryDao())
        val backupRepository = BackupRepository(
            database.backupDao(),
            ContentResolverBackupFiles(contentResolver),
        )
        val preferences = getPreferences(MODE_PRIVATE)
        val tagViewStore = SharedPreferencesTagViewStore(preferences)
        setContent {
            var settings by remember { mutableStateOf(GridSettings.read(preferences)) }
            val change: (GridSettings) -> Unit = {
                settings = it
                it.save(preferences)
            }
            LaunchedEffect(settings.night) {
                if (settings.night) {
                    val bars = SystemBarStyle.dark(android.graphics.Color.BLACK)
                    enableEdgeToEdge(bars, bars)
                } else enableEdgeToEdge()
            }
            CompositionLocalProvider(
                LocalGrid provides settings,
                LocalEditGrid provides change,
            ) {
                YahoraTheme {
                    YahoraApp(
                        tagRepository = tagRepository,
                        entryRepository = entryRepository,
                        backupRepository = backupRepository,
                        tagViewStore = tagViewStore,
                    )
                }
            }
        }
    }
}
