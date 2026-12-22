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

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.room.Room
import com.podxboq.yahora.data.Entry
import com.podxboq.yahora.data.EntryRepository
import com.podxboq.yahora.data.Tag
import com.podxboq.yahora.data.TagRepository
import com.podxboq.yahora.data.YahoraDatabase
import java.time.LocalDateTime
import java.time.ZoneOffset
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/** The detail screen wired to a real view model and database. */
@RunWith(RobolectricTestRunner::class)
class TagDetailScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var database: YahoraDatabase
    private lateinit var viewModel: TagDetailViewModel

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            RuntimeEnvironment.getApplication(),
            YahoraDatabase::class.java,
        )
            .setQueryExecutor(Runnable::run)
            .setTransactionExecutor(Runnable::run)
            .allowMainThreadQueries()
            .build()
        val loggedAt = LocalDateTime.parse("2026-08-14T09:15:30")
            .toInstant(ZoneOffset.UTC).toEpochMilli()
        val tagId = runBlocking {
            val id = database.tagDao().insert(Tag(name = "Coffee"))
            database.entryDao().insert(Entry(tagId = id, timestamp = loggedAt))
            id
        }
        viewModel = TagDetailViewModel(
            tagId = tagId,
            tagRepository = TagRepository(database.tagDao()),
            // A year after the tap: well past the minutes a slip is noticed in.
            entryRepository = EntryRepository(database.entryDao()) {
                loggedAt + 365L * 24 * 60 * 60 * 1000
            },
            zone = ZoneOffset.UTC,
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `an entry logged long ago can still be deleted`() {
        composeRule.setContent { TagDetailScreen(viewModel, onBack = {}) }

        composeRule.onNodeWithText("August 2026").performClick()
        composeRule.onNodeWithText("Friday 14").performClick()
        composeRule.onNodeWithText("09:15:30").performTouchInput { longClick() }
        composeRule.onNodeWithText("Delete").performClick()
        // The confirmation dialog's own button.
        composeRule.onNodeWithText("Delete").performClick()
        composeRule.waitForIdle()

        composeRule.onAllNodesWithText("09:15:30").assertCountEquals(0)
    }
}
