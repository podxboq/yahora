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

import android.content.Context
import android.os.Build
import android.text.format.DateFormat
import android.view.HapticFeedbackConstants
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.width
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.podxboq.yahora.R
import com.podxboq.yahora.data.Backup
import com.podxboq.yahora.data.BackupProblem
import com.podxboq.yahora.data.BlockSettings
import com.podxboq.yahora.data.Tag
import com.podxboq.yahora.data.TagName
import com.podxboq.yahora.data.TagView
import com.podxboq.yahora.ui.theme.YahoraTheme
import com.podxboq.yahora.ui.theme.tagColor
import kotlinx.coroutines.flow.collectLatest
import java.util.Date

/**
 * Everything the tag cloud can ask of its host. Grouped in one type so the
 * stateless content is easy to drive from tests.
 */
data class TagCloudCallbacks(
    val onViewSelected: (TagView) -> Unit,
    val onBlockSettingsClick: () -> Unit,
    val onBlockSettingsChange: (BlockSettings) -> Unit,
    val onDismissBlockSettings: () -> Unit,
    val onNightModeChange: (Boolean) -> Unit,
    val onAddTagClick: () -> Unit,
    val onDraftNameChange: (String) -> Unit,
    val onConfirmAddTag: () -> Unit,
    val onDismissAddDialog: () -> Unit,
    val onTagClick: (Tag) -> Unit,
    val onTagLongClick: (Tag) -> Unit,
    val onDismissMenu: () -> Unit,
    val onViewEntries: (Tag) -> Unit,
    val onRenameClick: (Tag) -> Unit,
    val onConfirmRename: () -> Unit,
    val onDismissRenameDialog: () -> Unit,
    val onDeleteClick: (Tag) -> Unit,
    val onToggleFavorite: (Tag) -> Unit,
    val onColorClick: (Tag) -> Unit,
    val onConfirmColor: (Int) -> Unit,
    val onDismissColorDialog: () -> Unit,
    val onRemoveColor: (Tag) -> Unit,
    val onStatisticsClick: () -> Unit,
    val onSaveBackupClick: () -> Unit,
    val onRestoreClick: () -> Unit,
    val onConfirmRestore: () -> Unit,
    val onDismissRestoreDialog: () -> Unit,
)

@Composable
fun TagCloudScreen(
    viewModel: TagCloudViewModel,
    onOpenTagDetail: (Tag) -> Unit,
    onOpenStatistics: () -> Unit,
    modifier: Modifier = Modifier,
    isNightMode: Boolean = false,
    onNightModeChange: (Boolean) -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val undoLabel = stringResource(R.string.action_undo)

    // The system picker hands back a document the app may use, and nothing
    // else: no storage permission is ever requested.
    val saveBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(BACKUP_MIME_TYPE),
    ) { uri -> uri?.let(viewModel::onSaveBackup) }
    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let(viewModel::onRestoreFrom) }

    LaunchedEffect(viewModel) {
        // collectLatest, so a second tap replaces the first announcement instead
        // of queueing behind it: the offer to undo must be about the last tap.
        viewModel.messages.collectLatest { message ->
            val undoable = message as? TagCloudMessage.EntryLogged
            val result = snackbarHostState.showSnackbar(
                message = message.toText(context),
                actionLabel = undoable?.let { undoLabel },
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed && undoable != null) {
                viewModel.onUndoEntry(undoable.entryId)
            }
        }
    }

    TagCloudContent(
        state = state,
        snackbarHostState = snackbarHostState,
        callbacks = TagCloudCallbacks(
            onViewSelected = viewModel::onViewSelected,
            onBlockSettingsClick = viewModel::onBlockSettingsClick,
            onBlockSettingsChange = viewModel::onBlockSettingsChange,
            onDismissBlockSettings = viewModel::onDismissBlockSettings,
            onNightModeChange = onNightModeChange,
            onAddTagClick = viewModel::onAddTagClick,
            onDraftNameChange = viewModel::onDraftNameChange,
            onConfirmAddTag = viewModel::onConfirmAddTag,
            onDismissAddDialog = viewModel::onDismissAddDialog,
            onTagClick = viewModel::onTagClick,
            onTagLongClick = viewModel::onTagLongClick,
            onDismissMenu = viewModel::onDismissMenu,
            onViewEntries = { tag ->
                viewModel.onDismissMenu()
                onOpenTagDetail(tag)
            },
            onRenameClick = viewModel::onRenameClick,
            onConfirmRename = viewModel::onConfirmRename,
            onDismissRenameDialog = viewModel::onDismissRenameDialog,
            onDeleteClick = viewModel::onDeleteClick,
            onToggleFavorite = viewModel::onToggleFavorite,
            onColorClick = viewModel::onColorClick,
            onConfirmColor = viewModel::onConfirmColor,
            onDismissColorDialog = viewModel::onDismissColorDialog,
            onRemoveColor = viewModel::onRemoveColor,
            onStatisticsClick = onOpenStatistics,
            onSaveBackupClick = {
                saveBackupLauncher.launch(viewModel.suggestedBackupFileName())
            },
            // Some providers label a .json file as plain text or as bytes, and a
            // backup that cannot be picked cannot be restored.
            onRestoreClick = { restoreLauncher.launch(RESTORE_MIME_TYPES) },
            onConfirmRestore = viewModel::onConfirmRestore,
            onDismissRestoreDialog = viewModel::onDismissRestoreDialog,
        ),
        modifier = modifier,
        isNightMode = isNightMode,
    )
}

private fun TagCloudMessage.toText(context: Context): String = when (this) {
    is TagCloudMessage.EntryLogged -> context.getString(
        R.string.entry_logged,
        tagName,
        // The device's own 12h/24h preference, not a hardcoded pattern.
        DateFormat.getTimeFormat(context).format(Date(timestamp)),
    )

    is TagCloudMessage.EntryFailed -> context.getString(R.string.entry_failed, tagName)

    is TagCloudMessage.RenameFailed -> context.getString(R.string.rename_failed, tagName)

    is TagCloudMessage.DeleteFailed -> context.getString(R.string.delete_failed, tagName)

    is TagCloudMessage.BackupSaved ->
        context.getString(R.string.backup_saved, context.entryCount(entryCount))

    TagCloudMessage.BackupFailed -> context.getString(R.string.backup_failed)

    is TagCloudMessage.BackupRefused -> context.getString(
        when (problem) {
            BackupProblem.NOT_A_BACKUP -> R.string.restore_refused_not_a_backup
            BackupProblem.NEWER_VERSION -> R.string.restore_refused_newer_version
            BackupProblem.DAMAGED -> R.string.restore_refused_damaged
            BackupProblem.UNREADABLE -> R.string.restore_refused_unreadable
        },
    )

    is TagCloudMessage.RestoreDone ->
        context.getString(R.string.restore_done, context.entryCount(entryCount))

    TagCloudMessage.RestoreFailed -> context.getString(R.string.restore_failed)
}

private fun Context.entryCount(count: Int): String =
    resources.getQuantityString(R.plurals.entry_count, count, count)

private const val BACKUP_MIME_TYPE = "application/json"
private val RESTORE_MIME_TYPES =
    arrayOf(BACKUP_MIME_TYPE, "text/plain", "application/octet-stream")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TagCloudContent(
    state: TagCloudUiState,
    callbacks: TagCloudCallbacks,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    isNightMode: Boolean = false,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                actions = {
                    ViewSwitcher(state.tagView, callbacks.onViewSelected)
                    OverflowMenu(state.tagView, isNightMode, callbacks)
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = { CloudActionBar(callbacks) },
    ) { innerPadding ->
        val chipStyle = state.tagView.chipStyle(state.blockSettings)

        if (state.tags.isEmpty()) {
            EmptyTagCloud(modifier = Modifier.padding(innerPadding))
        } else if (state.tagView == TagView.BLOCK) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(state.blockSettings.columns),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(state.blockSettings.spacing.dp),
                verticalArrangement = Arrangement.spacedBy(state.blockSettings.spacing.dp),
            ) {
                items(state.tags, key = { it.id }) { tag ->
                    TagChip(
                        tag = tag,
                        style = chipStyle,
                        isMenuOpen = state.menuTagId == tag.id,
                        hasEntries = state.hasEntries(tag.id),
                        callbacks = callbacks,
                    )
                }
            }
        } else {
            FlowRow(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(
                    if (state.tagView == TagView.LIST) 8.dp else 4.dp,
                ),
            ) {
                state.tags.forEach { tag ->
                    TagChip(
                        tag = tag,
                        style = chipStyle,
                        isMenuOpen = state.menuTagId == tag.id,
                        hasEntries = state.hasEntries(tag.id),
                        callbacks = callbacks,
                    )
                }
            }
        }
    }

    if (state.isBlockSettingsVisible) {
        BlockSettingsDialog(
            settings = state.blockSettings,
            onChange = callbacks.onBlockSettingsChange,
            onDismiss = callbacks.onDismissBlockSettings,
        )
    }

    if (state.isAddDialogVisible) {
        TagNameDialog(
            title = stringResource(R.string.add_tag_dialog_title),
            confirmLabel = stringResource(R.string.action_create),
            state = state,
            onConfirm = callbacks.onConfirmAddTag,
            onDismiss = callbacks.onDismissAddDialog,
            onDraftNameChange = callbacks.onDraftNameChange,
        )
    }

    state.colouringTag?.let { tag ->
        ColorPickerDialog(
            tag = tag,
            chipStyle = state.tagView.chipStyle(state.blockSettings),
            onConfirm = callbacks.onConfirmColor,
            onDismiss = callbacks.onDismissColorDialog,
        )
    }

    state.pendingRestore?.let { backup ->
        RestoreDialog(
            backup = backup,
            onConfirm = callbacks.onConfirmRestore,
            onDismiss = callbacks.onDismissRestoreDialog,
        )
    }

    // Only ever one of the two: renaming and creating share the draft name.
    state.renamingTag?.let { tag ->
        TagNameDialog(
            title = stringResource(R.string.rename_tag_dialog_title, tag.name),
            confirmLabel = stringResource(R.string.action_rename),
            state = state,
            onConfirm = callbacks.onConfirmRename,
            onDismiss = callbacks.onDismissRenameDialog,
            onDraftNameChange = callbacks.onDraftNameChange,
        )
    }
}

/**
 * One tag in the cloud, and the anchor its context menu hangs from. Favorites
 * carry a star: the highlight must not rely on color alone, and the star is
 * described so screen readers announce it too.
 *
 * Built on [Surface] rather than `SuggestionChip` because the chip owns its
 * click handling and never reports a long press, which is the gesture the
 * context menu needs. Every tag shares one [style], which is what the spec's
 * "uniform size" means.
 */
@Composable
private fun TagChip(
    tag: Tag,
    style: TagChipStyle,
    isMenuOpen: Boolean,
    hasEntries: Boolean,
    callbacks: TagCloudCallbacks,
) {
    val hostView = LocalView.current

    val width = if (style.fillsWidth) Modifier.fillMaxWidth() else Modifier

    Box(width) {
        TagChipFace(
            name = tag.name,
            isFavorite = tag.isFavorite,
            color = tag.color?.let(::Color),
            style = style,
            modifier = width
                // So the press ripple keeps to the chip's rounded corners.
                .clip(MaterialTheme.shapes.small)
                .combinedClickable(
                    role = Role.Button,
                    onClick = {
                        // The tap is the whole interaction and nothing moves on
                        // screen, so a haptic tick is the confirmation you get
                        // without having to look.
                        hostView.performHapticFeedback(
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                HapticFeedbackConstants.CONFIRM
                            } else {
                                HapticFeedbackConstants.VIRTUAL_KEY
                            },
                        )
                        callbacks.onTagClick(tag)
                    },
                    onLongClick = {
                        hostView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        callbacks.onTagLongClick(tag)
                    },
                ),
        )

        // DropdownMenu brings its own open and close transition, so the menu
        // grows out of the chip it belongs to instead of appearing whole.
        DropdownMenu(expanded = isMenuOpen, onDismissRequest = callbacks.onDismissMenu) {
            // Two actions, one condition: history means there is something to
            // show and nothing that may be deleted, and the reverse. Neither is
            // ever greyed out — the one that does not apply is simply absent.
            if (hasEntries) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.tag_menu_view_entries)) },
                    onClick = { callbacks.onViewEntries(tag) },
                )
            }
            DropdownMenuItem(
                text = { Text(stringResource(R.string.tag_menu_rename)) },
                onClick = { callbacks.onRenameClick(tag) },
            )
            DropdownMenuItem(
                // The item names what it will do, not what the tag is now.
                text = {
                    Text(
                        stringResource(
                            if (tag.isFavorite) {
                                R.string.tag_menu_unfavorite
                            } else {
                                R.string.tag_menu_favorite
                            },
                        ),
                    )
                },
                onClick = { callbacks.onToggleFavorite(tag) },
            )
            // Add or remove, never "change": a colour the user has tired of is
            // taken away and another one picked.
            if (tag.color == null) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.tag_menu_color)) },
                    onClick = { callbacks.onColorClick(tag) },
                )
            } else {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.tag_menu_remove_color)) },
                    onClick = { callbacks.onRemoveColor(tag) },
                )
            }
            if (!hasEntries) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.tag_menu_delete)) },
                    onClick = { callbacks.onDeleteClick(tag) },
                )
            }
        }
    }
}

/**
 * How a tag looks: the chip itself, and — when the tag has a colour — a tab of
 * that colour lying underneath it, showing on the left by as much as the chip
 * pads its text. The border takes the colour too, so tab and chip read as one.
 *
 * Shared by the cloud and the colour picker's preview, so what is previewed is
 * exactly what the cloud will draw.
 *
 * Only a coloured tag is widened by the tab: a cloud without colours lays out
 * exactly as it always did, and the tab never reaches into the gap next to it.
 */
@Composable
fun TagChipFace(
    name: String,
    isFavorite: Boolean,
    color: Color?,
    style: TagChipStyle,
    modifier: Modifier = Modifier,
) {
    val shape = MaterialTheme.shapes.small
    val shownColor = color?.let { tagColor(it) }

    Box(modifier = modifier) {
        if (shownColor != null) {
            Box(
                Modifier
                    .matchParentSize()
                    .background(shownColor, shape),
            )
        }
        Surface(
            modifier = Modifier
                .then(if (style.fillsWidth) Modifier.fillMaxWidth() else Modifier)
                .padding(start = if (shownColor != null) ChipPaddingStart else 0.dp)
                .heightIn(min = style.minHeight),
            shape = shape,
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            border = BorderStroke(1.dp, shownColor ?: MaterialTheme.colorScheme.outline),
        ) {
            Row(
                modifier = Modifier.padding(start = ChipPaddingStart, top = 4.dp, end = 12.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(
                    4.dp,
                    if (style.isCentered) Alignment.CenterHorizontally else Alignment.Start,
                ),
            ) {
                if (isFavorite) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = stringResource(R.string.favorite_tag),
                        modifier = Modifier.size(SuggestionChipDefaults.IconSize),
                    )
                }
                // A safety net for narrow screens and large accessibility fonts:
                // the length cap alone does not guarantee the name fits.
                Text(
                    text = name,
                    style = style.textStyle,
                    maxLines = style.maxLines,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** What tells one way of drawing a chip from another; everything else is shared. */
data class TagChipStyle(
    val minHeight: Dp,
    val textStyle: TextStyle,
    /** Whether the chip takes the width it is given instead of its name's. */
    val fillsWidth: Boolean = false,
    /**
     * A chip with a width of its own can grow downwards, so there the whole name
     * shows however large the system font is.
     */
    val maxLines: Int = if (fillsWidth) Int.MAX_VALUE else 1,
    val isCentered: Boolean = false,
)

@Composable
private fun TagView.chipStyle(blockSettings: BlockSettings): TagChipStyle = when (this) {
    TagView.TAGS -> compactChipStyle()

    TagView.BLOCK -> TagChipStyle(
        minHeight = blockSettings.height.dp,
        textStyle = MaterialTheme.typography.titleLarge.copy(
            fontSize = blockSettings.textSize.sp,
            lineHeight = (blockSettings.textSize + 4).sp,
            textAlign = TextAlign.Center,
            // Four columns leave long words no choice but to break; this has
            // them break between syllables.
            hyphens = Hyphens.Auto,
        ),
        fillsWidth = true,
        isCentered = true,
    )

    TagView.LIST -> TagChipStyle(
        minHeight = 56.dp,
        textStyle = MaterialTheme.typography.titleLarge,
        fillsWidth = true,
    )
}

/** The small chip of the tags view, which the statistics draw too. */
@Composable
internal fun compactChipStyle() = TagChipStyle(32.dp, MaterialTheme.typography.labelLarge)

/** The chip's padding before its content, and so also how far a colour tab shows. */
private val ChipPaddingStart = 12.dp

/**
 * The cloud's actions, in a bar of their own so that no tag can ever end up
 * underneath one. A row, so later actions have somewhere to go.
 */
@Composable
private fun CloudActionBar(callbacks: TagCloudCallbacks) {
    BottomAppBar {
        Button(
            onClick = callbacks.onAddTagClick,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp),
        ) {
            Text(stringResource(R.string.add_tag))
        }
    }
}

/**
 * The three ways of drawing the cloud, one tap apart. The current one is filled
 * with the strongest colour of the theme: a faint tint is exactly what someone
 * with poor eyesight, who most needs these buttons, would not see.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ViewSwitcher(selected: TagView, onSelect: (TagView) -> Unit) {
    SingleChoiceSegmentedButtonRow(modifier = Modifier.width(144.dp)) {
        TagView.entries.forEachIndexed { index, view ->
            SegmentedButton(
                selected = view == selected,
                onClick = { onSelect(view) },
                shape = SegmentedButtonDefaults.itemShape(index, TagView.entries.size),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = MaterialTheme.colorScheme.primary,
                    activeContentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                contentPadding = PaddingValues(0.dp),
                // No check mark: there is only room for the view's own icon.
                icon = {},
            ) {
                Icon(
                    painter = painterResource(view.icon),
                    contentDescription = stringResource(view.label),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

private val TagView.icon: Int
    get() = when (this) {
        TagView.TAGS -> R.drawable.ic_view_tags
        TagView.BLOCK -> R.drawable.ic_view_block
        TagView.LIST -> R.drawable.ic_view_list
    }

private val TagView.label: Int
    get() = when (this) {
        TagView.TAGS -> R.string.view_tags
        TagView.BLOCK -> R.string.view_block
        TagView.LIST -> R.string.view_list
    }

/**
 * How the app looks and what it does with the log as a whole, rather than with
 * one tag. Out of the way on purpose: it is used once in a long while, and the
 * cloud is for tapping.
 */
@Composable
private fun OverflowMenu(view: TagView, isNightMode: Boolean, callbacks: TagCloudCallbacks) {
    var expanded by remember { mutableStateOf(false) }
    // Fixed text with nothing to decide, so it never reaches the ViewModel.
    var isAboutVisible by rememberSaveable { mutableStateOf(false) }

    if (isAboutVisible) AboutDialog(onDismiss = { isAboutVisible = false })

    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                imageVector = Icons.Filled.MoreVert,
                contentDescription = stringResource(R.string.more_options),
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            // Only the block view has anything to tune, so only there is it offered.
            if (view == TagView.BLOCK) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.block_settings)) },
                    onClick = {
                        expanded = false
                        callbacks.onBlockSettingsClick()
                    },
                )
            }
            DropdownMenuItem(
                text = { Text(stringResource(R.string.night_mode)) },
                onClick = {
                    expanded = false
                    callbacks.onNightModeChange(!isNightMode)
                },
                // The whole row is the check, for touch and screen readers alike.
                modifier = Modifier.semantics {
                    role = Role.Checkbox
                    toggleableState = ToggleableState(isNightMode)
                },
                trailingIcon = { Checkbox(checked = isNightMode, onCheckedChange = null) },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.menu_statistics)) },
                onClick = {
                    expanded = false
                    callbacks.onStatisticsClick()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.menu_save_backup)) },
                onClick = {
                    expanded = false
                    callbacks.onSaveBackupClick()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.menu_restore_backup)) },
                onClick = {
                    expanded = false
                    callbacks.onRestoreClick()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.menu_about)) },
                onClick = {
                    expanded = false
                    isAboutVisible = true
                },
            )
        }
    }
}

/**
 * The last chance before the log is replaced. It says what the file holds and
 * when it was made, so restoring last month's backup over this month's log is
 * a choice and not an accident.
 */
@Composable
private fun RestoreDialog(backup: Backup, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val exportedAt = Date(backup.exportedAt)
    val date = DateFormat.getMediumDateFormat(context).format(exportedAt)
    val time = DateFormat.getTimeFormat(context).format(exportedAt)
    val tags = context.resources.getQuantityString(
        R.plurals.tag_count,
        backup.tags.size,
        backup.tags.size,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.restore_dialog_title)) },
        text = {
            Text(
                stringResource(
                    R.string.restore_dialog_text,
                    date,
                    time,
                    tags,
                    context.entryCount(backup.entries.size),
                ),
            )
        },
        confirmButton = {
            DestructiveButton(stringResource(R.string.action_restore), onClick = onConfirm)
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

@Composable
private fun EmptyTagCloud(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(R.string.tag_cloud_empty),
            style = MaterialTheme.typography.titleMedium,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.tag_cloud_empty_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * Naming a tag, whether it is being created or renamed: same field, same limit,
 * same errors. Only the title and the confirm label tell the two apart.
 */
@Composable
private fun TagNameDialog(
    title: String,
    confirmLabel: String,
    state: TagCloudUiState,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    onDraftNameChange: (String) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = state.draftName,
                onValueChange = onDraftNameChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.tag_name_label)) },
                singleLine = true,
                // In landscape the keyboard covers the buttons, so its own key
                // confirms too. It also hides, or an error would stay behind it.
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = {
                        defaultKeyboardAction(ImeAction.Done)
                        onConfirm()
                    },
                ),
                isError = state.nameError != null,
                supportingText = supportingTextFor(state),
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(confirmLabel) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

/**
 * An error, if there is one; otherwise a character counter, but only once the
 * limit is close enough to be worth mentioning. Below that the dialog stays bare.
 */
private fun supportingTextFor(state: TagCloudUiState): (@Composable () -> Unit)? {
    state.nameError?.let { error ->
        return { Text(stringResource(error.messageRes())) }
    }

    val length = TagName.lengthOf(state.draftName)
    if (TagName.MAX_LENGTH - length > TagName.COUNTER_THRESHOLD) return null

    return {
        Text(stringResource(R.string.tag_name_counter, length, TagName.MAX_LENGTH))
    }
}

private fun TagNameError.messageRes(): Int = when (this) {
    TagNameError.BLANK -> R.string.tag_name_error_blank
    TagNameError.DUPLICATE -> R.string.tag_name_error_duplicate
    TagNameError.TOO_LONG -> R.string.tag_name_error_too_long
}

@Preview(showBackground = true)
@Composable
private fun TagCloudContentPreview() {
    YahoraTheme(dynamicColor = false) {
        TagCloudContent(
            state = TagCloudUiState(
                tags = listOf(Tag(id = 1, name = "Coffee"), Tag(id = 2, name = "Medication")),
            ),
            callbacks = TagCloudCallbacks(
                {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {},
                {}, {}, {}, {}, {}, {}, {}, {}, {}, {},
            ),
        )
    }
}
