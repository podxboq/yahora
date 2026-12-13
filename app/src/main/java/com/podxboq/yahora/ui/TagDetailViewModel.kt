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

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.podxboq.yahora.data.Entry
import com.podxboq.yahora.data.EntryRepository
import com.podxboq.yahora.data.TagRepository
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What a bulk deletion takes: a month, a day, or the tag's whole history. */
sealed interface DeletionScope {
    data class Month(val month: YearMonth) : DeletionScope
    data class Day(val date: LocalDate) : DeletionScope
    data object AllEntries : DeletionScope
}

/**
 * A block of history waiting to be confirmed for deletion. [entries] are fixed
 * when the dialog opens, so the count it states is the count that goes.
 */
data class PendingBulkDeletion(val scope: DeletionScope, val entries: List<Entry>)

/** A one-shot announcement, kept out of the state so it is never replayed. */
sealed interface TagDetailMessage {
    /** An entry was asked to go after [TagDetailViewModel.DELETE_WINDOW_MILLIS]. */
    data object DeleteWindowClosed : TagDetailMessage
}

data class TagDetailUiState(
    val tagName: String = "",
    val months: List<MonthNode> = emptyList(),
    /** Keys of the nodes the user has opened; see [EntryNode.key]. */
    val expandedKeys: Set<String> = emptySet(),
    /** The entry whose context menu is open, if any. */
    val menuEntryId: Long? = null,
    /** The entry waiting to be confirmed for deletion, if any. */
    val entryPendingDeletion: TimeNode? = null,
    /** Key of the month or day whose context menu is open, if any. */
    val menuBranchKey: String? = null,
    /** The block of history waiting to be confirmed for deletion, if any. */
    val bulkDeletion: PendingBulkDeletion? = null,
) {
    fun isExpanded(key: String): Boolean = key in expandedKeys
}

/**
 * The history of one tag, as a month → day → hour tree.
 *
 * @param zone the calendar the entries are grouped by. Injected so tests pin it
 * instead of inheriting whichever zone the machine happens to sit in.
 */
class TagDetailViewModel(
    tagId: Long,
    tagRepository: TagRepository,
    private val entryRepository: EntryRepository,
    zone: ZoneId = ZoneId.systemDefault(),
    private val now: () -> Long = System::currentTimeMillis,
) : ViewModel() {

    private val _uiState = MutableStateFlow(TagDetailUiState())
    val uiState: StateFlow<TagDetailUiState> = _uiState.asStateFlow()

    private val _messages = Channel<TagDetailMessage>(Channel.BUFFERED)
    val messages: Flow<TagDetailMessage> = _messages.receiveAsFlow()

    init {
        viewModelScope.launch {
            combine(
                tagRepository.observeTag(tagId),
                entryRepository.observeEntriesForTag(tagId),
            ) { tag, entries ->
                // The tag is gone only if it was deleted while this screen was
                // open; keeping the last name avoids an empty title flashing by.
                tag?.name to entries.groupIntoMonths(zone)
            }.collect { (name, months) ->
                _uiState.update { state ->
                    state.copy(tagName = name ?: state.tagName, months = months)
                }
            }
        }
    }

    /**
     * Opens a collapsed node, or closes an open one. Descendants keep whatever
     * state they had, so reopening a month shows it exactly as it was left.
     */
    fun onToggleNode(key: String) {
        _uiState.update { state ->
            val expanded = if (state.isExpanded(key)) {
                state.expandedKeys - key
            } else {
                state.expandedKeys + key
            }
            state.copy(expandedKeys = expanded)
        }
    }

    /**
     * A long press on an entry offers what can be done to it — which, once the
     * deletion window has passed, is nothing at all. No menu opens then, but
     * the reason is said: silence reads as a broken app.
     */
    fun onEntryLongClick(node: TimeNode) {
        if (!isDeletable(node)) {
            explainDeleteWindow()
            return
        }
        _uiState.update { it.copy(menuEntryId = node.entry.id) }
    }

    /**
     * Deleting is for slips of the finger — a chip tapped twice, or the one next
     * to the intended one — and those are noticed within seconds. Entries are
     * never edited, so [Entry.timestamp] is also when the entry was created, and
     * the window can be measured straight from it.
     */
    private fun isDeletable(node: TimeNode): Boolean =
        now() - node.entry.timestamp <= DELETE_WINDOW_MILLIS

    private fun explainDeleteWindow() {
        _messages.trySend(TagDetailMessage.DeleteWindowClosed)
    }

    fun onDismissEntryMenu() {
        _uiState.update { it.copy(menuEntryId = null) }
    }

    /**
     * Deleting an entry does ask first — unlike deleting an empty tag, this one
     * loses history, and nothing brings it back.
     */
    fun onDeleteEntryClick(node: TimeNode) {
        _uiState.update { it.copy(menuEntryId = null, entryPendingDeletion = node) }
    }

    fun onDismissDeleteEntry() {
        _uiState.update { it.copy(entryPendingDeletion = null) }
    }

    fun onConfirmDeleteEntry() {
        val node = _uiState.value.entryPendingDeletion ?: return
        // Checked again here: the dialog may have sat open past the window.
        if (!isDeletable(node)) {
            onDismissDeleteEntry()
            explainDeleteWindow()
            return
        }
        viewModelScope.launch {
            entryRepository.deleteEntry(node.entry.id)
            _uiState.update { it.copy(entryPendingDeletion = null) }
        }
    }

    /**
     * A long press on a month or a day offers to delete it whole. Unlike a
     * single entry, there is no time window: a block is what you clear when a
     * tag logged more than you ended up caring about, and that is only clear
     * long afterwards. What it never allows is picking entries one by one out
     * of the past — a block goes whole, or not at all.
     */
    fun onBranchLongClick(node: BranchNode) {
        _uiState.update { it.copy(menuBranchKey = node.key) }
    }

    fun onDismissBranchMenu() {
        _uiState.update { it.copy(menuBranchKey = null) }
    }

    fun onDeleteBranchClick(node: BranchNode) {
        val scope = when (node) {
            is MonthNode -> DeletionScope.Month(node.month)
            is DayNode -> DeletionScope.Day(node.date)
        }
        _uiState.update {
            it.copy(menuBranchKey = null, bulkDeletion = PendingBulkDeletion(scope, node.entries))
        }
    }

    /** Empties the tag. The tag itself stays: deleting it is the cloud's business. */
    fun onDeleteAllEntriesClick() {
        val entries = _uiState.value.months.flatMap { it.entries }
        if (entries.isEmpty()) return
        _uiState.update {
            it.copy(bulkDeletion = PendingBulkDeletion(DeletionScope.AllEntries, entries))
        }
    }

    fun onDismissBulkDeletion() {
        _uiState.update { it.copy(bulkDeletion = null) }
    }

    fun onConfirmBulkDeletion() {
        val pending = _uiState.value.bulkDeletion ?: return
        onDismissBulkDeletion()
        viewModelScope.launch { entryRepository.deleteEntries(pending.entries) }
    }

    companion object {
        /**
         * How long a single entry stays deletable. Long enough to catch a
         * mistaken tap on the way to pocketing the phone, short enough that
         * history cannot be tidied up entry by entry after the fact. Whole
         * months and days are another matter; see [onBranchLongClick].
         */
        const val DELETE_WINDOW_MILLIS = 5 * 60 * 1000L

        fun factory(
            tagId: Long,
            tagRepository: TagRepository,
            entryRepository: EntryRepository,
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    TagDetailViewModel(tagId, tagRepository, entryRepository) as T
            }
    }
}
