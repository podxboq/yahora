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

import androidx.room.Room
import com.podxboq.yahora.data.Entry
import com.podxboq.yahora.data.EntryRepository
import com.podxboq.yahora.data.Tag
import com.podxboq.yahora.data.TagRepository
import com.podxboq.yahora.data.YahoraDatabase
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneOffset
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class TagDetailViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private lateinit var database: YahoraDatabase

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        database = Room.inMemoryDatabaseBuilder(
            RuntimeEnvironment.getApplication(),
            YahoraDatabase::class.java,
        )
            .setQueryExecutor(dispatcher.asExecutor())
            .setTransactionExecutor(dispatcher.asExecutor())
            .build()
    }

    @After
    fun tearDown() {
        database.close()
        Dispatchers.resetMain()
    }

    @Test
    fun `the screen is titled after the tag`() = runTest(dispatcher) {
        val tagId = database.tagDao().insert(Tag(name = "Coffee"))

        val viewModel = viewModelFor(tagId)
        advanceUntilIdle()

        assertEquals("Coffee", viewModel.uiState.value.tagName)
    }

    @Test
    fun `entries are exposed as a month and day tree`() = runTest(dispatcher) {
        val tagId = database.tagDao().insert(Tag(name = "Coffee"))
        logEntries(tagId, "2026-08-14T09:15:30", "2026-08-14T09:47:02", "2026-07-02T18:00:00")

        val viewModel = viewModelFor(tagId)
        advanceUntilIdle()

        val months = viewModel.uiState.value.months
        assertEquals(listOf("2026-08", "2026-07"), months.map { it.key })
        assertEquals(2, months.first().days.single().childCount)
    }

    @Test
    fun `a tag with no entries has an empty tree`() = runTest(dispatcher) {
        val tagId = database.tagDao().insert(Tag(name = "Coffee"))

        val viewModel = viewModelFor(tagId)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.months.isEmpty())
    }

    @Test
    fun `the tree starts fully collapsed`() = runTest(dispatcher) {
        val tagId = database.tagDao().insert(Tag(name = "Coffee"))
        logEntries(tagId, "2026-08-14T09:15")

        val viewModel = viewModelFor(tagId)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.expandedKeys.isEmpty())
    }

    @Test
    fun `toggling a node expands it and toggling again collapses it`() = runTest(dispatcher) {
        val tagId = database.tagDao().insert(Tag(name = "Coffee"))
        logEntries(tagId, "2026-08-14T09:15")
        val viewModel = viewModelFor(tagId)
        advanceUntilIdle()

        viewModel.onToggleNode("2026-08")
        assertTrue(viewModel.uiState.value.isExpanded("2026-08"))

        viewModel.onToggleNode("2026-08")
        assertFalse(viewModel.uiState.value.isExpanded("2026-08"))
    }

    @Test
    fun `expanding a day keeps its month expanded`() = runTest(dispatcher) {
        val tagId = database.tagDao().insert(Tag(name = "Coffee"))
        logEntries(tagId, "2026-08-14T09:15")
        val viewModel = viewModelFor(tagId)
        advanceUntilIdle()

        viewModel.onToggleNode("2026-08")
        viewModel.onToggleNode("2026-08-14")

        val state = viewModel.uiState.value
        assertTrue(state.isExpanded("2026-08"))
        assertTrue(state.isExpanded("2026-08-14"))
    }

    @Test
    fun `a new entry shows up in the tree`() = runTest(dispatcher) {
        val tagId = database.tagDao().insert(Tag(name = "Coffee"))
        val viewModel = viewModelFor(tagId)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.months.isEmpty())

        logEntries(tagId, "2026-08-14T09:15")
        advanceUntilIdle()

        assertEquals("2026-08", viewModel.uiState.value.months.single().key)
    }

    @Test
    fun `long pressing a fresh entry opens its menu`() = runTest(dispatcher) {
        val tagId = database.tagDao().insert(Tag(name = "Coffee"))
        logEntries(tagId, "2026-08-14T09:15:30")
        val viewModel = viewModelFor(tagId)
        advanceUntilIdle()
        val entry = viewModel.uiState.value.months.single().days.single().times.single()

        viewModel.onEntryLongClick(entry)

        assertEquals(entry.entry.id, viewModel.uiState.value.menuEntryId)
    }

    @Test
    fun `long pressing an entry past the window opens nothing`() = runTest(dispatcher) {
        val tagId = database.tagDao().insert(Tag(name = "Coffee"))
        logEntries(tagId, "2026-08-14T09:15:30")
        val viewModel = viewModelFor(tagId)
        advanceUntilIdle()
        val entry = viewModel.uiState.value.months.single().days.single().times.single()

        now = at("2026-08-14T09:20:31")

        // Deleting is for slips of the finger, which are noticed at once. Past
        // the window there is nothing on offer, so no menu opens.
        viewModel.onEntryLongClick(entry)

        assertNull(viewModel.uiState.value.menuEntryId)
    }

    @Test
    fun `long pressing an entry past the window says why nothing opens`() = runTest(dispatcher) {
        val tagId = database.tagDao().insert(Tag(name = "Coffee"))
        logEntries(tagId, "2026-08-14T09:15:30")
        val viewModel = viewModelFor(tagId)
        advanceUntilIdle()
        val entry = viewModel.uiState.value.months.single().days.single().times.single()

        now = at("2026-08-14T09:20:31")
        viewModel.onEntryLongClick(entry)

        assertEquals(TagDetailMessage.DeleteWindowClosed, viewModel.messages.first())
    }

    @Test
    fun `confirming a deletion too late says why nothing was deleted`() = runTest(dispatcher) {
        val tagId = database.tagDao().insert(Tag(name = "Coffee"))
        logEntries(tagId, "2026-08-14T09:15:30")
        val viewModel = viewModelFor(tagId)
        advanceUntilIdle()
        val entry = viewModel.uiState.value.months.single().days.single().times.single()
        viewModel.onDeleteEntryClick(entry)

        now = at("2026-08-14T09:20:31")
        viewModel.onConfirmDeleteEntry()

        assertEquals(TagDetailMessage.DeleteWindowClosed, viewModel.messages.first())
    }

    @Test
    fun `the window is open right up to its edge`() = runTest(dispatcher) {
        val tagId = database.tagDao().insert(Tag(name = "Coffee"))
        logEntries(tagId, "2026-08-14T09:15:30")
        val viewModel = viewModelFor(tagId)
        advanceUntilIdle()
        val entry = viewModel.uiState.value.months.single().days.single().times.single()

        now = at("2026-08-14T09:20:30")

        viewModel.onEntryLongClick(entry)

        assertEquals(entry.entry.id, viewModel.uiState.value.menuEntryId)
    }

    @Test
    fun `an entry that ages out while the dialog is up is not deleted`() = runTest(dispatcher) {
        val tagId = database.tagDao().insert(Tag(name = "Coffee"))
        logEntries(tagId, "2026-08-14T09:15:30")
        val viewModel = viewModelFor(tagId)
        advanceUntilIdle()
        val entry = viewModel.uiState.value.months.single().days.single().times.single()
        viewModel.onDeleteEntryClick(entry)

        // The confirmation was opened in time but sat there too long.
        now = at("2026-08-14T09:21:00")
        viewModel.onConfirmDeleteEntry()
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.entryPendingDeletion)
        assertEquals(1, database.entryDao().countForTag(tagId))
    }

    @Test
    fun `deleting an entry asks first`() = runTest(dispatcher) {
        val tagId = database.tagDao().insert(Tag(name = "Coffee"))
        logEntries(tagId, "2026-08-14T09:15:30")
        val viewModel = viewModelFor(tagId)
        advanceUntilIdle()
        val entry = viewModel.uiState.value.months.single().days.single().times.single()

        viewModel.onEntryLongClick(entry)
        viewModel.onDeleteEntryClick(entry)
        advanceUntilIdle()

        // Nothing is gone yet: losing a record is not undoable, so it is asked
        // about first — unlike deleting an empty tag.
        val state = viewModel.uiState.value
        assertEquals(entry, state.entryPendingDeletion)
        assertNull(state.menuEntryId)
        assertEquals(1, database.entryDao().countForTag(tagId))
    }

    @Test
    fun `confirming removes the entry from the tree`() = runTest(dispatcher) {
        val tagId = database.tagDao().insert(Tag(name = "Coffee"))
        logEntries(tagId, "2026-08-14T09:15:30", "2026-08-14T18:00:00")
        val viewModel = viewModelFor(tagId)
        advanceUntilIdle()
        val day = viewModel.uiState.value.months.single().days.single()
        val newest = day.times.first()
        now = at("2026-08-14T18:00:05")

        viewModel.onDeleteEntryClick(newest)
        viewModel.onConfirmDeleteEntry()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNull(state.entryPendingDeletion)
        assertEquals(
            listOf(LocalDateTime.parse("2026-08-14T09:15:30")),
            state.months.single().days.single().times.map { it.time },
        )
    }

    @Test
    fun `cancelling keeps the entry`() = runTest(dispatcher) {
        val tagId = database.tagDao().insert(Tag(name = "Coffee"))
        logEntries(tagId, "2026-08-14T09:15:30")
        val viewModel = viewModelFor(tagId)
        advanceUntilIdle()
        val entry = viewModel.uiState.value.months.single().days.single().times.single()

        viewModel.onDeleteEntryClick(entry)
        viewModel.onDismissDeleteEntry()
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.entryPendingDeletion)
        assertEquals(1, database.entryDao().countForTag(tagId))
    }

    @Test
    fun `deleting the last entry empties the tree`() = runTest(dispatcher) {
        val tagId = database.tagDao().insert(Tag(name = "Coffee"))
        logEntries(tagId, "2026-08-14T09:15:30")
        val viewModel = viewModelFor(tagId)
        advanceUntilIdle()
        val entry = viewModel.uiState.value.months.single().days.single().times.single()

        viewModel.onDeleteEntryClick(entry)
        viewModel.onConfirmDeleteEntry()
        advanceUntilIdle()

        // The month and day go with it: a branch only exists for its entries.
        assertTrue(viewModel.uiState.value.months.isEmpty())
    }

    @Test
    fun `a whole month goes, however old, and only that month`() = runTest(dispatcher) {
        val tagId = database.tagDao().insert(Tag(name = "Door locked"))
        logEntries(tagId, "2025-03-01T08:00", "2025-03-31T22:00", "2025-04-01T08:00")
        // A year and more later: far past the single-entry window.
        now = at("2026-08-14T09:15:30")
        val viewModel = viewModelFor(tagId)
        advanceUntilIdle()

        val march = viewModel.uiState.value.months.single { it.key == "2025-03" }
        viewModel.onBranchLongClick(march)
        assertEquals("2025-03", viewModel.uiState.value.menuBranchKey)

        viewModel.onDeleteBranchClick(march)
        val pending = viewModel.uiState.value.bulkDeletion
        assertNull(viewModel.uiState.value.menuBranchKey)
        assertEquals(DeletionScope.Month(YearMonth.of(2025, 3)), pending?.scope)
        assertEquals(2, pending?.entries?.size)

        viewModel.onConfirmBulkDeletion()
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.bulkDeletion)
        assertEquals(listOf("2025-04"), viewModel.uiState.value.months.map { it.key })
    }

    @Test
    fun `a whole day goes and leaves the rest of its month`() = runTest(dispatcher) {
        val tagId = database.tagDao().insert(Tag(name = "Coffee"))
        logEntries(tagId, "2026-07-02T08:00", "2026-07-02T18:00", "2026-07-03T08:00")
        val viewModel = viewModelFor(tagId)
        advanceUntilIdle()

        val day = viewModel.uiState.value.months.single().days.single { it.key == "2026-07-02" }
        viewModel.onDeleteBranchClick(day)
        assertEquals(DeletionScope.Day(LocalDate.of(2026, 7, 2)), viewModel.uiState.value.bulkDeletion?.scope)
        viewModel.onConfirmBulkDeletion()
        advanceUntilIdle()

        val days = viewModel.uiState.value.months.single().days
        assertEquals(listOf("2026-07-03"), days.map { it.key })
    }

    @Test
    fun `emptying a tag keeps the tag`() = runTest(dispatcher) {
        val tagId = database.tagDao().insert(Tag(name = "Coffee"))
        logEntries(tagId, "2026-06-01T08:00", "2026-07-02T08:00")
        val viewModel = viewModelFor(tagId)
        advanceUntilIdle()

        viewModel.onDeleteAllEntriesClick()
        assertEquals(DeletionScope.AllEntries, viewModel.uiState.value.bulkDeletion?.scope)
        viewModel.onConfirmBulkDeletion()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.months.isEmpty())
        assertEquals("Coffee", database.tagDao().findById(tagId)?.name)
    }

    @Test
    fun `an empty tag has nothing to empty`() = runTest(dispatcher) {
        val tagId = database.tagDao().insert(Tag(name = "Coffee"))
        val viewModel = viewModelFor(tagId)
        advanceUntilIdle()

        viewModel.onDeleteAllEntriesClick()

        assertNull(viewModel.uiState.value.bulkDeletion)
    }

    @Test
    fun `dismissing a bulk deletion keeps every entry`() = runTest(dispatcher) {
        val tagId = database.tagDao().insert(Tag(name = "Coffee"))
        logEntries(tagId, "2026-07-02T08:00")
        val viewModel = viewModelFor(tagId)
        advanceUntilIdle()

        viewModel.onDeleteAllEntriesClick()
        viewModel.onDismissBulkDeletion()
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.bulkDeletion)
        assertEquals(1, database.entryDao().countForTag(tagId))
    }

    @Test
    fun `an entry logged while the dialog is open is not swept away`() = runTest(dispatcher) {
        val tagId = database.tagDao().insert(Tag(name = "Coffee"))
        logEntries(tagId, "2026-08-14T08:00")
        val viewModel = viewModelFor(tagId)
        advanceUntilIdle()

        viewModel.onDeleteAllEntriesClick()
        logEntries(tagId, "2026-08-14T09:00")
        viewModel.onConfirmBulkDeletion()
        advanceUntilIdle()

        assertEquals(1, database.entryDao().countForTag(tagId))
    }

    private suspend fun logEntries(tagId: Long, vararg localDateTimes: String) {
        localDateTimes.forEach { localDateTime ->
            database.entryDao().insert(
                Entry(
                    tagId = tagId,
                    timestamp = LocalDateTime.parse(localDateTime)
                        .toInstant(ZoneOffset.UTC)
                        .toEpochMilli(),
                ),
            )
        }
    }

    private fun viewModelFor(tagId: Long) = TagDetailViewModel(
        tagId = tagId,
        tagRepository = TagRepository(database.tagDao()),
        entryRepository = EntryRepository(database.entryDao()),
        // Pinned so grouping never depends on where the test machine sits.
        zone = ZoneOffset.UTC,
        now = { now },
    )

    /** Moved by the tests to walk past the deletion window. */
    private var now = at("2026-08-14T09:15:30")

    private fun at(localDateTime: String): Long =
        LocalDateTime.parse(localDateTime).toInstant(ZoneOffset.UTC).toEpochMilli()
}
