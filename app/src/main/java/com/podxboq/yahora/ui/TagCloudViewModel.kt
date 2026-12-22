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
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.podxboq.yahora.data.AddTagResult
import com.podxboq.yahora.data.Backup
import com.podxboq.yahora.data.BackupProblem
import com.podxboq.yahora.data.BackupRepository
import com.podxboq.yahora.data.DeleteTagResult
import com.podxboq.yahora.data.EntryRepository
import com.podxboq.yahora.data.LogEntryResult
import com.podxboq.yahora.data.ReadBackupResult
import com.podxboq.yahora.data.RenameTagResult
import com.podxboq.yahora.data.RestoreBackupResult
import com.podxboq.yahora.data.SaveBackupResult
import com.podxboq.yahora.data.Tag
import com.podxboq.yahora.data.TagName
import com.podxboq.yahora.data.TagRepository
import com.podxboq.yahora.data.TagView
import com.podxboq.yahora.data.TagViewStore
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Why a typed tag name was refused. */
enum class TagNameError {
    BLANK,
    DUPLICATE,
    TOO_LONG,
}

data class TagCloudUiState(
    val tags: List<Tag> = emptyList(),
    val tagView: TagView = TagView.NORMAL,
    val isAddDialogVisible: Boolean = false,
    val draftName: String = "",
    val nameError: TagNameError? = null,
    /** The tag whose context menu is open, if any. */
    val menuTagId: Long? = null,
    /**
     * The tag being renamed, if any. It shares [draftName] with the add dialog,
     * since only one of the two can be on screen at a time, and it is kept whole
     * so a failure can still name the tag the user was editing.
     */
    val renamingTag: Tag? = null,
    /** The tags that hold entries. They are the ones that cannot be deleted. */
    val tagIdsWithEntries: Set<Long> = emptySet(),
    /**
     * A backup already read and checked, waiting for the user to confirm that
     * it may replace the log. Null when no restore is pending.
     */
    val pendingRestore: Backup? = null,
    /** The tag whose colour is being picked, if any. */
    val colouringTag: Tag? = null,
    /** What the search field holds while it is open; null when it is closed. */
    val searchQuery: String? = null,
) {
    /**
     * The tags the cloud draws: all of them, or those the search finds. Filtered
     * from [tags], so the order stays alphabetical and favorites never climb.
     */
    val visibleTags: List<Tag>
        get() = if (searchQuery.isNullOrBlank()) {
            tags
        } else {
            tags.filter { TagName.matches(it.name, searchQuery) }
        }

    val renamingTagId: Long? get() = renamingTag?.id

    /**
     * Whether a tag has any history. It decides both halves of a pair of menu
     * actions that can never apply at once: with history there are entries to
     * view and the tag cannot be deleted; without it there is nothing to show
     * and deleting is safe. The inapplicable one is left out of the menu
     * entirely rather than shown greyed out.
     */
    fun hasEntries(tagId: Long): Boolean = tagId in tagIdsWithEntries
}

/**
 * A one-shot announcement for the user, shown and forgotten. Kept out of
 * [TagCloudUiState] so it cannot be replayed when the screen recomposes.
 */
sealed interface TagCloudMessage {
    /**
     * Carries [entryId] so the announcement can offer to take the tap back:
     * this is the only chance to undo one without going to the tag's history.
     */
    data class EntryLogged(
        val entryId: Long,
        val tagName: String,
        val timestamp: Long,
    ) : TagCloudMessage
    data class EntryFailed(val tagName: String) : TagCloudMessage
    data class RenameFailed(val tagName: String) : TagCloudMessage
    data class DeleteFailed(val tagName: String) : TagCloudMessage
    data class BackupSaved(val entryCount: Int) : TagCloudMessage
    data object BackupFailed : TagCloudMessage
    data class BackupRefused(val problem: BackupProblem) : TagCloudMessage
    data class RestoreDone(val entryCount: Int) : TagCloudMessage
    data object RestoreFailed : TagCloudMessage
}

class TagCloudViewModel(
    private val tagRepository: TagRepository,
    private val entryRepository: EntryRepository,
    private val backupRepository: BackupRepository,
    private val tagViewStore: TagViewStore,
) : ViewModel() {

    private val _uiState = MutableStateFlow(TagCloudUiState(tagView = tagViewStore.read()))
    val uiState: StateFlow<TagCloudUiState> = _uiState.asStateFlow()

    private val _messages = Channel<TagCloudMessage>(Channel.BUFFERED)
    val messages: Flow<TagCloudMessage> = _messages.receiveAsFlow()

    init {
        viewModelScope.launch {
            tagRepository.observeTags().collect { tags ->
                _uiState.update { it.copy(tags = tags) }
            }
        }
        viewModelScope.launch {
            entryRepository.observeTagIdsWithEntries().collect { ids ->
                _uiState.update { it.copy(tagIdsWithEntries = ids.toSet()) }
            }
        }
    }

    /** Redraws the cloud another way, now and on every later start. */
    fun onViewSelected(view: TagView) {
        tagViewStore.write(view)
        _uiState.update { it.copy(tagView = view) }
    }

    /**
     * A short tap logs an entry straight away: no intermediate screen and no
     * confirmation dialog, per the product spec.
     */
    fun onTagClick(tag: Tag) {
        viewModelScope.launch {
            val message = when (val result = entryRepository.logEntry(tag.id)) {
                is LogEntryResult.Logged ->
                    TagCloudMessage.EntryLogged(result.entryId, tag.name, result.timestamp)

                LogEntryResult.TagNotFound ->
                    TagCloudMessage.EntryFailed(tag.name)
            }
            _messages.send(message)
        }
    }

    /**
     * A long press opens the tag's context menu — and logs nothing: only a short
     * tap records an entry.
     */
    fun onTagLongClick(tag: Tag) {
        _uiState.update { it.copy(menuTagId = tag.id) }
    }

    fun onDismissMenu() {
        _uiState.update { it.copy(menuTagId = null) }
    }

    /**
     * Takes back a tap, while its announcement is still on screen. Later on, an
     * entry is moved or deleted from the tag's own history, where removing one
     * does ask for confirmation.
     */
    fun onUndoEntry(entryId: Long) {
        viewModelScope.launch { entryRepository.deleteEntry(entryId) }
    }

    /** Stars a tag, or unstars it. Emphasis only: the cloud's order is untouched. */
    fun onToggleFavorite(tag: Tag) {
        onDismissMenu()
        viewModelScope.launch { tagRepository.toggleFavorite(tag.id) }
    }

    /** Opens the colour picker for a tag that has no colour yet. */
    fun onColorClick(tag: Tag) {
        _uiState.update { it.copy(menuTagId = null, colouringTag = tag) }
    }

    fun onDismissColorDialog() {
        _uiState.update { it.copy(colouringTag = null) }
    }

    fun onConfirmColor(color: Int) {
        val tag = _uiState.value.colouringTag ?: return
        onDismissColorDialog()
        viewModelScope.launch { tagRepository.setColor(tag.id, color) }
    }

    /**
     * Takes the colour away, with no confirmation: nothing is lost that cannot
     * be picked again. It is also how a colour is changed — removed, then
     * another one chosen.
     */
    fun onRemoveColor(tag: Tag) {
        onDismissMenu()
        viewModelScope.launch { tagRepository.setColor(tag.id, null) }
    }

    /**
     * Deletes a tag outright: no confirmation dialog, because a tag that can be
     * deleted at all holds no history to lose. The menu is closed first, since
     * the chip it hangs from is about to disappear.
     */
    fun onDeleteClick(tag: Tag) {
        onDismissMenu()
        viewModelScope.launch {
            when (tagRepository.deleteTag(tag.id)) {
                DeleteTagResult.Deleted -> Unit

                // The menu hides the action, but an entry may have landed while
                // it was open. The foreign key is the guarantee, not the UI.
                DeleteTagResult.HasEntries ->
                    _messages.send(TagCloudMessage.DeleteFailed(tag.name))
            }
        }
    }

    /** Opens the rename dialog on the name the tag has now, ready to be edited. */
    fun onRenameClick(tag: Tag) {
        _uiState.update {
            it.copy(
                menuTagId = null,
                renamingTag = tag,
                draftName = tag.name,
                nameError = null,
            )
        }
    }

    fun onDismissRenameDialog() {
        _uiState.update { it.copy(renamingTag = null, draftName = "", nameError = null) }
    }

    fun onConfirmRename() {
        val tag = _uiState.value.renamingTag ?: return
        val name = _uiState.value.draftName
        viewModelScope.launch {
            when (tagRepository.renameTag(tag.id, name)) {
                RenameTagResult.Renamed -> onDismissRenameDialog()

                RenameTagResult.DuplicateName ->
                    _uiState.update { it.copy(nameError = TagNameError.DUPLICATE) }

                RenameTagResult.BlankName ->
                    _uiState.update { it.copy(nameError = TagNameError.BLANK) }

                RenameTagResult.NameTooLong ->
                    _uiState.update { it.copy(nameError = TagNameError.TOO_LONG) }

                // Nothing left to edit: report it and close rather than leaving
                // a dialog that can never succeed.
                RenameTagResult.TagNotFound -> {
                    onDismissRenameDialog()
                    _messages.send(TagCloudMessage.RenameFailed(tag.name))
                }
            }
        }
    }

    /**
     * Opens the search field, empty: until something is typed, every tag shows.
     * Asking again while it is open keeps what was typed.
     */
    fun onSearchClick() {
        _uiState.update { it.copy(searchQuery = it.searchQuery ?: "") }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    /** Closes the search and forgets it, so the whole cloud is back. */
    fun onCloseSearch() {
        _uiState.update { it.copy(searchQuery = null) }
    }

    fun onAddTagClick() {
        _uiState.update { it.copy(isAddDialogVisible = true, draftName = "", nameError = null) }
    }

    fun onDraftNameChange(name: String) {
        // Pasting an oversized name keeps what fits rather than rejecting it all.
        // Typing is also the user correcting themselves: drop any previous complaint.
        _uiState.update { it.copy(draftName = TagName.truncate(name), nameError = null) }
    }

    fun onDismissAddDialog() {
        _uiState.update { it.copy(isAddDialogVisible = false, draftName = "", nameError = null) }
    }

    fun onConfirmAddTag() {
        val name = _uiState.value.draftName
        viewModelScope.launch {
            when (tagRepository.addTag(name)) {
                is AddTagResult.Created ->
                    _uiState.update {
                        it.copy(isAddDialogVisible = false, draftName = "", nameError = null)
                    }

                AddTagResult.DuplicateName ->
                    _uiState.update { it.copy(nameError = TagNameError.DUPLICATE) }

                AddTagResult.BlankName ->
                    _uiState.update { it.copy(nameError = TagNameError.BLANK) }

                AddTagResult.NameTooLong ->
                    _uiState.update { it.copy(nameError = TagNameError.TOO_LONG) }
            }
        }
    }

    /** What the file picker proposes when saving a backup. */
    fun suggestedBackupFileName(): String = backupRepository.suggestedFileName()

    /** Writes the whole log to the document the user just picked. */
    fun onSaveBackup(uri: Uri) {
        viewModelScope.launch {
            val message = when (val result = backupRepository.save(uri)) {
                is SaveBackupResult.Saved -> TagCloudMessage.BackupSaved(result.entryCount)
                SaveBackupResult.Failed -> TagCloudMessage.BackupFailed
            }
            _messages.send(message)
        }
    }

    /**
     * Reads the picked file and, if it is a backup this version can restore,
     * asks before replacing the log with it. A file that is refused never gets
     * as far as the question.
     */
    fun onRestoreFrom(uri: Uri) {
        viewModelScope.launch {
            when (val result = backupRepository.read(uri)) {
                is ReadBackupResult.Valid ->
                    _uiState.update { it.copy(pendingRestore = result.backup) }

                is ReadBackupResult.Invalid ->
                    _messages.send(TagCloudMessage.BackupRefused(result.problem))
            }
        }
    }

    fun onDismissRestoreDialog() {
        _uiState.update { it.copy(pendingRestore = null) }
    }

    fun onConfirmRestore() {
        val backup = _uiState.value.pendingRestore ?: return
        onDismissRestoreDialog()
        viewModelScope.launch {
            val message = when (val result = backupRepository.restore(backup)) {
                is RestoreBackupResult.Restored -> TagCloudMessage.RestoreDone(result.entryCount)
                RestoreBackupResult.Failed -> TagCloudMessage.RestoreFailed
            }
            _messages.send(message)
        }
    }

    companion object {
        fun factory(
            tagRepository: TagRepository,
            entryRepository: EntryRepository,
            backupRepository: BackupRepository,
            tagViewStore: TagViewStore,
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    TagCloudViewModel(
                        tagRepository,
                        entryRepository,
                        backupRepository,
                        tagViewStore,
                    ) as T
            }
    }
}
