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

import android.net.Uri
import androidx.room.Room
import com.podxboq.yahora.data.BackupProblem
import com.podxboq.yahora.data.BackupRepository
import com.podxboq.yahora.data.Entry
import com.podxboq.yahora.data.EntryRepository
import com.podxboq.yahora.data.InMemoryBackupFiles
import com.podxboq.yahora.data.InMemoryTagViewStore
import com.podxboq.yahora.data.Tag
import com.podxboq.yahora.data.TagName
import com.podxboq.yahora.data.TagRepository
import com.podxboq.yahora.data.TagView
import com.podxboq.yahora.data.YahoraDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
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
class TagCloudViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private lateinit var database: YahoraDatabase
    private lateinit var viewModel: TagCloudViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        database = Room.inMemoryDatabaseBuilder(
            RuntimeEnvironment.getApplication(),
            YahoraDatabase::class.java,
        )
            // Route Room's own threads through the test scheduler as well, so
            // that advanceUntilIdle() also drains database work and the tests
            // stay deterministic instead of racing background executors.
            .setQueryExecutor(dispatcher.asExecutor())
            .setTransactionExecutor(dispatcher.asExecutor())
            .build()
        viewModel = TagCloudViewModel(
            tagRepository = TagRepository(database.tagDao()),
            entryRepository = EntryRepository(database.entryDao()) { NOW },
            backupRepository = backupRepository(),
            tagViewStore = InMemoryTagViewStore(),
        )
    }

    @After
    fun tearDown() {
        database.close()
        Dispatchers.resetMain()
    }

    @Test
    fun `the cloud opens in the view chosen last time`() = runTest(dispatcher) {
        val remembering = TagCloudViewModel(
            tagRepository = TagRepository(database.tagDao()),
            entryRepository = EntryRepository(database.entryDao()) { NOW },
            backupRepository = backupRepository(),
            tagViewStore = InMemoryTagViewStore(TagView.LIST),
        )

        assertEquals(TagView.LIST, remembering.uiState.value.tagView)
    }

    @Test
    fun `choosing a view shows it and remembers it`() = runTest(dispatcher) {
        val store = InMemoryTagViewStore()
        val choosing = TagCloudViewModel(
            tagRepository = TagRepository(database.tagDao()),
            entryRepository = EntryRepository(database.entryDao()) { NOW },
            backupRepository = backupRepository(),
            tagViewStore = store,
        )

        choosing.onViewSelected(TagView.COMPACT)

        assertEquals(TagView.COMPACT, choosing.uiState.value.tagView)
        assertEquals(TagView.COMPACT, store.read())
    }

    @Test
    fun `the dialog starts hidden and opens on request`() = runTest(dispatcher) {
        assertFalse(viewModel.uiState.value.isAddDialogVisible)

        viewModel.onAddTagClick()

        assertTrue(viewModel.uiState.value.isAddDialogVisible)
        assertEquals("", viewModel.uiState.value.draftName)
    }

    @Test
    fun `confirming a valid name creates the tag and closes the dialog`() = runTest(dispatcher) {
        viewModel.onAddTagClick()
        viewModel.onDraftNameChange("Coffee")
        viewModel.onConfirmAddTag()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isAddDialogVisible)
        assertNull(state.nameError)
        assertEquals(listOf("Coffee"), state.tags.map { it.name })
    }

    @Test
    fun `confirming a duplicate name keeps the dialog open and reports the error`() = runTest(dispatcher) {
        viewModel.onAddTagClick()
        viewModel.onDraftNameChange("Coffee")
        viewModel.onConfirmAddTag()
        advanceUntilIdle()

        viewModel.onAddTagClick()
        viewModel.onDraftNameChange("  coffee ")
        viewModel.onConfirmAddTag()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.isAddDialogVisible)
        assertEquals(TagNameError.DUPLICATE, state.nameError)
        assertEquals(1, state.tags.size)
    }

    @Test
    fun `confirming a blank name reports the error without creating anything`() = runTest(dispatcher) {
        viewModel.onAddTagClick()
        viewModel.onDraftNameChange("   ")
        viewModel.onConfirmAddTag()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.isAddDialogVisible)
        assertEquals(TagNameError.BLANK, state.nameError)
        assertTrue(state.tags.isEmpty())
    }

    @Test
    fun `editing the name clears a previous error`() = runTest(dispatcher) {
        viewModel.onAddTagClick()
        viewModel.onDraftNameChange("")
        viewModel.onConfirmAddTag()
        advanceUntilIdle()
        assertEquals(TagNameError.BLANK, viewModel.uiState.value.nameError)

        viewModel.onDraftNameChange("Tea")

        assertNull(viewModel.uiState.value.nameError)
    }

    @Test
    fun `the draft never grows past the maximum length`() = runTest(dispatcher) {
        viewModel.onAddTagClick()

        viewModel.onDraftNameChange("a".repeat(TagName.MAX_LENGTH + 50))

        // Pasting an oversized name keeps what fits instead of dropping it all.
        assertEquals(TagName.MAX_LENGTH, viewModel.uiState.value.draftName.length)
    }

    @Test
    fun `truncating the draft does not split an emoji in half`() = runTest(dispatcher) {
        viewModel.onAddTagClick()

        viewModel.onDraftNameChange("👍".repeat(TagName.MAX_LENGTH + 10))

        val draft = viewModel.uiState.value.draftName
        assertEquals(TagName.MAX_LENGTH, draft.codePointCount(0, draft.length))
        assertTrue(draft.endsWith("👍"))
    }

    @Test
    fun `dismissing the dialog discards the draft`() = runTest(dispatcher) {
        viewModel.onAddTagClick()
        viewModel.onDraftNameChange("Tea")
        viewModel.onDismissAddDialog()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isAddDialogVisible)
        assertEquals("", state.draftName)
        assertTrue(state.tags.isEmpty())
    }

    @Test
    fun `tapping a tag logs an entry and announces it`() = runTest(dispatcher) {
        viewModel.onAddTagClick()
        viewModel.onDraftNameChange("Coffee")
        viewModel.onConfirmAddTag()
        advanceUntilIdle()
        val tag = viewModel.uiState.value.tags.single()

        viewModel.onTagClick(tag)
        advanceUntilIdle()

        val entryId = database.entryDao().observeForTag(tag.id).first().single().id
        assertEquals(
            // The id travels with the announcement so the tap can be undone.
            TagCloudMessage.EntryLogged(entryId = entryId, tagName = "Coffee", timestamp = NOW),
            viewModel.messages.first(),
        )
        assertEquals(1, database.entryDao().countForTag(tag.id))
    }

    @Test
    fun `undoing a logged entry removes it`() = runTest(dispatcher) {
        val tag = addTag("Coffee")
        viewModel.onTagClick(tag)
        advanceUntilIdle()
        val logged = viewModel.messages.first() as TagCloudMessage.EntryLogged

        viewModel.onUndoEntry(logged.entryId)
        advanceUntilIdle()

        assertEquals(0, database.entryDao().countForTag(tag.id))
    }

    @Test
    fun `undoing one tap leaves the earlier ones alone`() = runTest(dispatcher) {
        val tag = addTag("Coffee")
        database.entryDao().insert(Entry(tagId = tag.id, timestamp = NOW - 60_000))
        viewModel.onTagClick(tag)
        advanceUntilIdle()
        val logged = viewModel.messages.first() as TagCloudMessage.EntryLogged

        viewModel.onUndoEntry(logged.entryId)
        advanceUntilIdle()

        // Undo takes back the last tap, never the history behind it.
        assertEquals(1, database.entryDao().countForTag(tag.id))
    }

    @Test
    fun `undoing the only entry makes the tag deletable again`() = runTest(dispatcher) {
        val tag = addTag("Coffee")
        viewModel.onTagClick(tag)
        advanceUntilIdle()
        val logged = viewModel.messages.first() as TagCloudMessage.EntryLogged
        assertTrue(viewModel.uiState.value.hasEntries(tag.id))

        viewModel.onUndoEntry(logged.entryId)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.hasEntries(tag.id))
    }

    @Test
    fun `tapping the same tag twice logs two entries`() = runTest(dispatcher) {
        viewModel.onAddTagClick()
        viewModel.onDraftNameChange("Coffee")
        viewModel.onConfirmAddTag()
        advanceUntilIdle()
        val tag = viewModel.uiState.value.tags.single()

        viewModel.onTagClick(tag)
        advanceUntilIdle()
        viewModel.onTagClick(tag)
        advanceUntilIdle()

        assertEquals(2, database.entryDao().countForTag(tag.id))
    }

    @Test
    fun `tapping a tag that no longer exists announces the failure`() = runTest(dispatcher) {
        val ghost = Tag(id = 404, name = "Ghost")

        viewModel.onTagClick(ghost)
        advanceUntilIdle()

        assertEquals(TagCloudMessage.EntryFailed(tagName = "Ghost"), viewModel.messages.first())
    }

    @Test
    fun `long pressing a tag opens its menu and dismissing closes it`() = runTest(dispatcher) {
        val tag = Tag(id = 7, name = "Coffee")

        viewModel.onTagLongClick(tag)
        assertEquals(7L, viewModel.uiState.value.menuTagId)

        viewModel.onDismissMenu()
        assertNull(viewModel.uiState.value.menuTagId)
    }

    @Test
    fun `a long press does not log an entry`() = runTest(dispatcher) {
        viewModel.onAddTagClick()
        viewModel.onDraftNameChange("Coffee")
        viewModel.onConfirmAddTag()
        advanceUntilIdle()
        val tag = viewModel.uiState.value.tags.single()

        viewModel.onTagLongClick(tag)
        advanceUntilIdle()

        assertEquals(0, database.entryDao().countForTag(tag.id))
    }

    @Test
    fun `only one menu is open at a time`() = runTest(dispatcher) {
        viewModel.onTagLongClick(Tag(id = 1, name = "Coffee"))
        viewModel.onTagLongClick(Tag(id = 2, name = "Tea"))

        assertEquals(2L, viewModel.uiState.value.menuTagId)
    }

    @Test
    fun `renaming starts from the current name and closes the menu`() = runTest(dispatcher) {
        val tag = addTag("Coffee")

        viewModel.onTagLongClick(tag)
        viewModel.onRenameClick(tag)

        val state = viewModel.uiState.value
        assertEquals(tag.id, state.renamingTagId)
        assertEquals("Coffee", state.draftName)
        assertNull(state.menuTagId)
        assertNull(state.nameError)
    }

    @Test
    fun `confirming a rename replaces the name and closes the dialog`() = runTest(dispatcher) {
        val tag = addTag("Coffee")

        viewModel.onRenameClick(tag)
        viewModel.onDraftNameChange("Morning coffee")
        viewModel.onConfirmRename()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNull(state.renamingTagId)
        assertNull(state.nameError)
        assertEquals(listOf("Morning coffee"), state.tags.map { it.name })
    }

    @Test
    fun `renaming onto another tag's name keeps the dialog open`() = runTest(dispatcher) {
        val coffee = addTag("Coffee")
        addTag("Tea")

        viewModel.onRenameClick(coffee)
        viewModel.onDraftNameChange("tea")
        viewModel.onConfirmRename()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(coffee.id, state.renamingTagId)
        assertEquals(TagNameError.DUPLICATE, state.nameError)
        assertEquals(listOf("Coffee", "Tea"), state.tags.map { it.name })
    }

    @Test
    fun `renaming to a blank name reports the error`() = runTest(dispatcher) {
        val tag = addTag("Coffee")

        viewModel.onRenameClick(tag)
        viewModel.onDraftNameChange("   ")
        viewModel.onConfirmRename()
        advanceUntilIdle()

        assertEquals(TagNameError.BLANK, viewModel.uiState.value.nameError)
        assertEquals(listOf("Coffee"), viewModel.uiState.value.tags.map { it.name })
    }

    @Test
    fun `dismissing the rename dialog leaves the name alone`() = runTest(dispatcher) {
        val tag = addTag("Coffee")

        viewModel.onRenameClick(tag)
        viewModel.onDraftNameChange("Tea")
        viewModel.onDismissRenameDialog()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNull(state.renamingTagId)
        assertEquals("", state.draftName)
        assertEquals(listOf("Coffee"), state.tags.map { it.name })
    }

    @Test
    fun `renaming a tag that no longer exists announces the failure`() = runTest(dispatcher) {
        val ghost = Tag(id = 404, name = "Ghost")

        viewModel.onRenameClick(ghost)
        viewModel.onDraftNameChange("Coffee")
        viewModel.onConfirmRename()
        advanceUntilIdle()

        assertEquals(TagCloudMessage.RenameFailed(tagName = "Ghost"), viewModel.messages.first())
        assertNull(viewModel.uiState.value.renamingTagId)
    }

    @Test
    fun `a renamed tag takes its new place in the cloud`() = runTest(dispatcher) {
        addTag("Coffee")
        val water = addTag("Water")

        viewModel.onRenameClick(water)
        viewModel.onDraftNameChange("Ache")
        viewModel.onConfirmRename()
        advanceUntilIdle()

        // Sorting is alphabetical and nothing pins a tag to where it was.
        assertEquals(listOf("Ache", "Coffee"), viewModel.uiState.value.tags.map { it.name })
    }

    @Test
    fun `a fresh tag has no history`() = runTest(dispatcher) {
        val tag = addTag("Coffee")

        // Nothing to view, and safe to delete.
        assertFalse(viewModel.uiState.value.hasEntries(tag.id))
    }

    @Test
    fun `logging an entry gives a tag history straight away`() = runTest(dispatcher) {
        val tag = addTag("Coffee")

        viewModel.onTagClick(tag)
        advanceUntilIdle()

        // From this tap on there are entries to view and the tag is undeletable.
        assertTrue(viewModel.uiState.value.hasEntries(tag.id))
    }

    @Test
    fun `history is tracked per tag`() = runTest(dispatcher) {
        val coffee = addTag("Coffee")
        val tea = addTag("Tea")

        viewModel.onTagClick(coffee)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.hasEntries(coffee.id))
        assertFalse(viewModel.uiState.value.hasEntries(tea.id))
    }

    @Test
    fun `deleting a tag removes it and closes the menu`() = runTest(dispatcher) {
        val coffee = addTag("Coffee")
        addTag("Tea")

        viewModel.onTagLongClick(coffee)
        viewModel.onDeleteClick(coffee)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(listOf("Tea"), state.tags.map { it.name })
        assertNull(state.menuTagId)
    }

    @Test
    fun `deleting a tag that has entries announces the failure and keeps it`() =
        runTest(dispatcher) {
            val tag = addTag("Coffee")
            // Straight through the DAO: a tap would queue a message of its own
            // ahead of the one under test.
            database.entryDao().insert(Entry(tagId = tag.id, timestamp = NOW))
            advanceUntilIdle()

            // The menu hides the action, but a tap could have landed since it
            // opened: the database is what actually refuses.
            viewModel.onDeleteClick(tag)
            advanceUntilIdle()

            assertEquals(
                TagCloudMessage.DeleteFailed(tagName = "Coffee"),
                viewModel.messages.first(),
            )
            assertEquals(listOf("Coffee"), viewModel.uiState.value.tags.map { it.name })
        }

    @Test
    fun `favoriting a tag marks it and closes the menu`() = runTest(dispatcher) {
        val tag = addTag("Coffee")

        viewModel.onTagLongClick(tag)
        viewModel.onToggleFavorite(tag)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.tags.single().isFavorite)
        assertNull(state.menuTagId)
    }

    @Test
    fun `favoriting twice leaves the tag as it was`() = runTest(dispatcher) {
        val tag = addTag("Coffee")

        viewModel.onToggleFavorite(tag)
        advanceUntilIdle()
        viewModel.onToggleFavorite(viewModel.uiState.value.tags.single())
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.tags.single().isFavorite)
    }

    @Test
    fun `a favorite keeps its alphabetical place`() = runTest(dispatcher) {
        addTag("Coffee")
        val water = addTag("Water")

        viewModel.onToggleFavorite(water)
        advanceUntilIdle()

        // The star is emphasis, not precedence.
        assertEquals(listOf("Coffee", "Water"), viewModel.uiState.value.tags.map { it.name })
    }

    @Test
    fun `tags are exposed alphabetically`() = runTest(dispatcher) {
        listOf("Water", "coffee", "Tea").forEach { name ->
            viewModel.onAddTagClick()
            viewModel.onDraftNameChange(name)
            viewModel.onConfirmAddTag()
            advanceUntilIdle()
        }

        assertEquals(
            listOf("coffee", "Tea", "Water"),
            viewModel.uiState.value.tags.map { it.name },
        )
    }

    @Test
    fun `a colour is picked from the menu and removed from it`() = runTest(dispatcher) {
        val tag = addTag("Coffee")

        viewModel.onTagLongClick(tag)
        viewModel.onColorClick(tag)
        assertNull(viewModel.uiState.value.menuTagId)
        assertEquals(tag.id, viewModel.uiState.value.colouringTag?.id)

        viewModel.onConfirmColor(0xFF43A047.toInt())
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.colouringTag)
        assertEquals(0xFF43A047.toInt(), viewModel.uiState.value.tags.single().color)

        viewModel.onRemoveColor(viewModel.uiState.value.tags.single())
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.tags.single().color)
    }

    @Test
    fun `cancelling the colour picker leaves the tag uncoloured`() = runTest(dispatcher) {
        val tag = addTag("Coffee")

        viewModel.onColorClick(tag)
        viewModel.onDismissColorDialog()
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.colouringTag)
        assertNull(viewModel.uiState.value.tags.single().color)
    }

    @Test
    fun `a saved backup restores the log it was taken from`() = runTest(dispatcher) {
        val coffee = addTag("Coffee")
        viewModel.onTagClick(coffee)
        advanceUntilIdle()
        viewModel.onToggleFavorite(coffee)
        advanceUntilIdle()
        viewModel.messages.first() // The tap's own announcement.

        viewModel.onSaveBackup(BACKUP)
        advanceUntilIdle()
        assertEquals(TagCloudMessage.BackupSaved(entryCount = 1), viewModel.messages.first())

        // The log moves on after the backup: a new tag, and the old one emptied.
        addTag("Tea")
        database.backupDao().deleteAllEntries()

        viewModel.onRestoreFrom(BACKUP)
        advanceUntilIdle()
        // Nothing is replaced until the user says so.
        assertEquals(listOf("Coffee", "Tea"), viewModel.uiState.value.tags.map { it.name })
        assertEquals(1, viewModel.uiState.value.pendingRestore?.entries?.size)

        viewModel.onConfirmRestore()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNull(state.pendingRestore)
        assertEquals(listOf("Coffee"), state.tags.map { it.name })
        assertTrue(state.tags.single().isFavorite)
        assertEquals(1, database.entryDao().countForTag(state.tags.single().id))
        assertEquals(TagCloudMessage.RestoreDone(entryCount = 1), viewModel.messages.first())
    }

    @Test
    fun `dismissing the restore dialog leaves the log alone`() = runTest(dispatcher) {
        addTag("Coffee")
        viewModel.onSaveBackup(BACKUP)
        advanceUntilIdle()
        addTag("Tea")

        viewModel.onRestoreFrom(BACKUP)
        advanceUntilIdle()
        viewModel.onDismissRestoreDialog()
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.pendingRestore)
        assertEquals(listOf("Coffee", "Tea"), viewModel.uiState.value.tags.map { it.name })
    }

    @Test
    fun `a file that is not a backup is refused without asking`() = runTest(dispatcher) {
        addTag("Coffee")
        files[BACKUP] = "{\"some\": \"other app\"}"

        viewModel.onRestoreFrom(BACKUP)
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.pendingRestore)
        assertEquals(
            TagCloudMessage.BackupRefused(BackupProblem.NOT_A_BACKUP),
            viewModel.messages.first(),
        )
        assertEquals(listOf("Coffee"), viewModel.uiState.value.tags.map { it.name })
    }

    @Test
    fun `the suggested file name carries the date`() {
        // NOW is 14 November 2023 in every time zone that is not far east of UTC.
        assertTrue(viewModel.suggestedBackupFileName().matches(Regex("yahora-2023-11-1[45]\\.json")))
    }

    @Test
    fun `searching narrows the cloud and keeps it alphabetical`() = runTest(dispatcher) {
        addTag("Tea")
        addTag("Coffee")
        val cocoa = addTag("Cocoa")
        addTag("Water")
        viewModel.onToggleFavorite(cocoa)
        advanceUntilIdle()

        viewModel.onSearchClick()
        viewModel.onSearchQueryChange("co")

        assertEquals(
            listOf("Cocoa", "Coffee"),
            viewModel.uiState.value.visibleTags.map { it.name },
        )
    }

    @Test
    fun `an open search with nothing typed shows every tag`() = runTest(dispatcher) {
        addTag("Tea")
        addTag("Coffee")

        viewModel.onSearchClick()

        assertEquals("", viewModel.uiState.value.searchQuery)
        assertEquals(listOf("Coffee", "Tea"), viewModel.uiState.value.visibleTags.map { it.name })
    }

    @Test
    fun `closing the search shows every tag again`() = runTest(dispatcher) {
        addTag("Tea")
        addTag("Coffee")
        viewModel.onSearchClick()
        viewModel.onSearchQueryChange("tea")

        viewModel.onCloseSearch()

        assertNull(viewModel.uiState.value.searchQuery)
        assertEquals(listOf("Coffee", "Tea"), viewModel.uiState.value.visibleTags.map { it.name })
    }

    @Test
    fun `a tag added while searching shows up if it matches`() = runTest(dispatcher) {
        addTag("Coffee")
        viewModel.onSearchClick()
        viewModel.onSearchQueryChange("co")

        addTag("Cocoa")

        assertEquals(listOf("Cocoa", "Coffee"), viewModel.uiState.value.visibleTags.map { it.name })
    }

    private val files = InMemoryBackupFiles()

    private fun backupRepository() =
        BackupRepository(database.backupDao(), files, now = { NOW }, io = dispatcher)

    /** Creates a tag through the ViewModel and hands back the stored one. */
    private fun TestScope.addTag(name: String): Tag {
        viewModel.onAddTagClick()
        viewModel.onDraftNameChange(name)
        viewModel.onConfirmAddTag()
        advanceUntilIdle()
        return viewModel.uiState.value.tags.single { it.name == name }
    }

    private companion object {
        const val NOW = 1_700_000_000_000L
        val BACKUP: Uri = Uri.parse("content://test/yahora.json")
    }
}
