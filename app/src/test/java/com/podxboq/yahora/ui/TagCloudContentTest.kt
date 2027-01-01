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

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import com.podxboq.yahora.data.Backup
import com.podxboq.yahora.data.BlockSettings
import com.podxboq.yahora.data.Entry
import com.podxboq.yahora.data.Tag
import com.podxboq.yahora.data.TagView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TagCloudContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `tapping add tag asks for a new tag`() {
        var addClicked = false
        composeRule.setContent {
            TagCloudContent(
                state = TagCloudUiState(),
                callbacks = noopCallbacks.copy(onAddTagClick = { addClicked = true }),
            )
        }

        composeRule.onNodeWithText("Add tag").performClick()

        assert(addClicked) { "Expected the add-tag action to be invoked" }
    }

    @Test
    fun `existing tags are listed`() {
        composeRule.setContent {
            TagCloudContent(
                state = TagCloudUiState(
                    tags = listOf(Tag(id = 1, name = "Coffee"), Tag(id = 2, name = "Tea")),
                ),
                callbacks = noopCallbacks,
            )
        }

        composeRule.onNodeWithText("Coffee").assertIsDisplayed()
        composeRule.onNodeWithText("Tea").assertIsDisplayed()
    }

    @Test
    fun `tapping a tag reports it, with no dialog in between`() {
        var tapped: Tag? = null
        val coffee = Tag(id = 1, name = "Coffee")
        composeRule.setContent {
            TagCloudContent(
                state = TagCloudUiState(tags = listOf(coffee)),
                callbacks = noopCallbacks.copy(onTagClick = { tapped = it }),
            )
        }

        composeRule.onNodeWithText("Coffee").performClick()

        assert(tapped == coffee) { "Expected the tapped tag to be reported, was $tapped" }
        // A short tap must not open anything: no confirmation, no dialog.
        composeRule.onNodeWithText("Create").assertDoesNotExist()
    }

    @Test
    fun `only favorite tags carry the star`() {
        composeRule.setContent {
            TagCloudContent(
                state = TagCloudUiState(
                    tags = listOf(
                        Tag(id = 1, name = "Coffee", isFavorite = true),
                        Tag(id = 2, name = "Tea"),
                    ),
                ),
                callbacks = noopCallbacks,
            )
        }

        // The star is described for screen readers, so favorites are not
        // signalled by shape alone.
        composeRule.onAllNodesWithContentDescription("Favorite").assertCountEquals(1)
    }

    @Test
    fun `the dialog reports a duplicate name`() {
        composeRule.setContent {
            TagCloudContent(
                state = TagCloudUiState(
                    isAddDialogVisible = true,
                    draftName = "Coffee",
                    nameError = TagNameError.DUPLICATE,
                ),
                callbacks = noopCallbacks,
            )
        }

        composeRule.onNodeWithText("A tag with that name already exists").assertIsDisplayed()
    }

    @Test
    fun `the dialog reports a blank name`() {
        composeRule.setContent {
            TagCloudContent(
                state = TagCloudUiState(isAddDialogVisible = true, nameError = TagNameError.BLANK),
                callbacks = noopCallbacks,
            )
        }

        composeRule.onNodeWithText("Enter a name").assertIsDisplayed()
    }

    @Test
    fun `the counter appears only as the limit approaches`() {
        composeRule.setContent {
            TagCloudContent(
                state = TagCloudUiState(isAddDialogVisible = true, draftName = "a".repeat(120)),
                callbacks = noopCallbacks,
            )
        }

        composeRule.onNodeWithText("120/128").assertIsDisplayed()
    }

    @Test
    fun `no counter while the name is comfortably short`() {
        composeRule.setContent {
            TagCloudContent(
                state = TagCloudUiState(isAddDialogVisible = true, draftName = "Coffee"),
                callbacks = noopCallbacks,
            )
        }

        composeRule.onNodeWithText("6/128").assertDoesNotExist()
    }

    @Test
    fun `typing a name and confirming reports it`() {
        var typed: String? = null
        var confirmed = false
        composeRule.setContent {
            TagCloudContent(
                state = TagCloudUiState(isAddDialogVisible = true),
                callbacks = noopCallbacks.copy(
                    onDraftNameChange = { typed = it },
                    onConfirmAddTag = { confirmed = true },
                ),
            )
        }

        composeRule.onNodeWithText("Name").performTextInput("Coffee")
        composeRule.onNodeWithText("Create").performClick()

        assert(typed == "Coffee") { "Expected the typed name to be reported, was $typed" }
        assert(confirmed) { "Expected the confirm action to be invoked" }
    }

    /** In landscape the keyboard covers the dialog's buttons, but never its own key. */
    @Test
    fun `the keyboard's done key creates the tag`() {
        var confirmations = 0
        composeRule.setContent {
            TagCloudContent(
                state = TagCloudUiState(isAddDialogVisible = true, draftName = "Coffee"),
                callbacks = noopCallbacks.copy(onConfirmAddTag = { confirmations++ }),
            )
        }

        composeRule.onNodeWithText("Name").performImeAction()

        assertEquals(1, confirmations)
    }

    @Test
    fun `the keyboard's done key renames the tag`() {
        var confirmations = 0
        composeRule.setContent {
            TagCloudContent(
                state = TagCloudUiState(
                    renamingTag = Tag(id = 1, name = "Coffee"),
                    draftName = "Tea",
                ),
                callbacks = noopCallbacks.copy(onConfirmRename = { confirmations++ }),
            )
        }

        composeRule.onNodeWithText("Name").performImeAction()

        assertEquals(1, confirmations)
    }

    @Test
    fun `long pressing a tag opens its menu instead of logging an entry`() {
        var longPressed: Tag? = null
        var tapped: Tag? = null
        val coffee = Tag(id = 1, name = "Coffee")
        composeRule.setContent {
            TagCloudContent(
                state = TagCloudUiState(tags = listOf(coffee)),
                callbacks = noopCallbacks.copy(
                    onTagClick = { tapped = it },
                    onTagLongClick = { longPressed = it },
                ),
            )
        }

        composeRule.onNodeWithText("Coffee").performTouchInput { longClick() }

        assert(longPressed == coffee) { "Expected the long press to be reported, was $longPressed" }
        assert(tapped == null) { "A long press must not log an entry" }
    }

    @Test
    fun `no context menu is shown until a tag asks for one`() {
        composeRule.setContent {
            TagCloudContent(
                state = TagCloudUiState(tags = listOf(Tag(id = 1, name = "Coffee"))),
                callbacks = noopCallbacks,
            )
        }

        composeRule.onNodeWithText("View entries").assertDoesNotExist()
    }

    @Test
    fun `the context menu opens the tag detail`() {
        var opened: Tag? = null
        val coffee = Tag(id = 1, name = "Coffee")
        composeRule.setContent {
            TagCloudContent(
                state = TagCloudUiState(
                    tags = listOf(coffee),
                    menuTagId = coffee.id,
                    tagIdsWithEntries = setOf(coffee.id),
                ),
                callbacks = noopCallbacks.copy(onViewEntries = { opened = it }),
            )
        }

        composeRule.onNodeWithText("View entries").performClick()

        assert(opened == coffee) { "Expected the detail action to report the tag, was $opened" }
    }

    @Test
    fun `the context menu omits viewing the entries of a tag with none`() {
        val coffee = Tag(id = 1, name = "Coffee")
        composeRule.setContent {
            TagCloudContent(
                state = TagCloudUiState(tags = listOf(coffee), menuTagId = coffee.id),
                callbacks = noopCallbacks,
            )
        }

        // Nothing to show, so the action is left out — as with delete, the
        // inapplicable half of the pair simply is not there.
        composeRule.onNodeWithText("View entries").assertDoesNotExist()
        composeRule.onNodeWithText("Delete").assertIsDisplayed()
    }

    @Test
    fun `only the long pressed tag shows a menu`() {
        val coffee = Tag(id = 1, name = "Coffee")
        val tea = Tag(id = 2, name = "Tea")
        composeRule.setContent {
            TagCloudContent(
                state = TagCloudUiState(
                    tags = listOf(coffee, tea),
                    menuTagId = tea.id,
                    tagIdsWithEntries = setOf(coffee.id, tea.id),
                ),
                callbacks = noopCallbacks,
            )
        }

        composeRule.onAllNodesWithText("View entries").assertCountEquals(1)
    }

    @Test
    fun `the context menu offers renaming the tag`() {
        var renaming: Tag? = null
        val coffee = Tag(id = 1, name = "Coffee")
        composeRule.setContent {
            TagCloudContent(
                state = TagCloudUiState(tags = listOf(coffee), menuTagId = coffee.id),
                callbacks = noopCallbacks.copy(onRenameClick = { renaming = it }),
            )
        }

        composeRule.onNodeWithText("Rename").performClick()

        assert(renaming == coffee) { "Expected the rename action to report the tag, was $renaming" }
    }

    @Test
    fun `the rename dialog opens on the current name`() {
        var confirmed = false
        val coffee = Tag(id = 1, name = "Coffee")
        composeRule.setContent {
            TagCloudContent(
                state = TagCloudUiState(renamingTag = coffee, draftName = "Coffee"),
                callbacks = noopCallbacks.copy(onConfirmRename = { confirmed = true }),
            )
        }

        composeRule.onNodeWithText("Rename Coffee").assertIsDisplayed()
        composeRule.onNodeWithText("Coffee").assertIsDisplayed()

        composeRule.onNodeWithText("Rename", substring = false).performClick()

        assert(confirmed) { "Expected the rename to be confirmed" }
    }

    @Test
    fun `the rename dialog reports a duplicate name`() {
        composeRule.setContent {
            TagCloudContent(
                state = TagCloudUiState(
                    renamingTag = Tag(id = 1, name = "Coffee"),
                    draftName = "Tea",
                    nameError = TagNameError.DUPLICATE,
                ),
                callbacks = noopCallbacks,
            )
        }

        composeRule.onNodeWithText("A tag with that name already exists").assertIsDisplayed()
    }

    @Test
    fun `no rename dialog until a tag is being renamed`() {
        composeRule.setContent {
            TagCloudContent(
                state = TagCloudUiState(tags = listOf(Tag(id = 1, name = "Coffee"))),
                callbacks = noopCallbacks,
            )
        }

        composeRule.onNodeWithText("Rename Coffee").assertDoesNotExist()
    }

    @Test
    fun `the context menu offers deleting a tag with no entries`() {
        var deleted: Tag? = null
        val coffee = Tag(id = 1, name = "Coffee")
        composeRule.setContent {
            TagCloudContent(
                state = TagCloudUiState(tags = listOf(coffee), menuTagId = coffee.id),
                callbacks = noopCallbacks.copy(onDeleteClick = { deleted = it }),
            )
        }

        composeRule.onNodeWithText("Delete").performClick()

        assert(deleted == coffee) { "Expected the delete action to report the tag, was $deleted" }
        // Nothing is lost, so nothing is confirmed.
        composeRule.onNodeWithText("Cancel").assertDoesNotExist()
    }

    @Test
    fun `the context menu omits deleting a tag that has entries`() {
        val coffee = Tag(id = 1, name = "Coffee")
        composeRule.setContent {
            TagCloudContent(
                state = TagCloudUiState(
                    tags = listOf(coffee),
                    menuTagId = coffee.id,
                    tagIdsWithEntries = setOf(coffee.id),
                ),
                callbacks = noopCallbacks,
            )
        }

        // Omitted, never greyed out.
        composeRule.onNodeWithText("Delete").assertDoesNotExist()
        composeRule.onNodeWithText("View entries").assertIsDisplayed()
        composeRule.onNodeWithText("Rename").assertIsDisplayed()
    }

    @Test
    fun `the context menu offers starring a plain tag`() {
        var starred: Tag? = null
        val coffee = Tag(id = 1, name = "Coffee")
        composeRule.setContent {
            TagCloudContent(
                state = TagCloudUiState(tags = listOf(coffee), menuTagId = coffee.id),
                callbacks = noopCallbacks.copy(onToggleFavorite = { starred = it }),
            )
        }

        composeRule.onNodeWithText("Mark as favorite").performClick()

        assert(starred == coffee) { "Expected the favorite action to report the tag, was $starred" }
    }

    @Test
    fun `the context menu offers unstarring a favorite`() {
        val coffee = Tag(id = 1, name = "Coffee", isFavorite = true)
        composeRule.setContent {
            TagCloudContent(
                state = TagCloudUiState(tags = listOf(coffee), menuTagId = coffee.id),
                callbacks = noopCallbacks,
            )
        }

        // The action names what it will do, not what the tag currently is.
        composeRule.onNodeWithText("Remove from favorites").assertIsDisplayed()
        composeRule.onNodeWithText("Mark as favorite").assertDoesNotExist()
    }

    @Test
    fun `a tag with entries is never offered for deletion`() {
        val coffee = Tag(id = 1, name = "Coffee")
        composeRule.setContent {
            TagCloudContent(
                state = TagCloudUiState(
                    tags = listOf(coffee),
                    menuTagId = coffee.id,
                    tagIdsWithEntries = setOf(coffee.id),
                ),
                callbacks = noopCallbacks,
            )
        }

        // History outlives tags: the menu holds no way to delete this one.
        composeRule.onNodeWithText("Delete").assertDoesNotExist()
        composeRule.onNodeWithText("View entries").assertIsDisplayed()
    }

    @Test
    fun `the overflow menu offers to back up and to restore`() {
        var saved = false
        var restored = false
        composeRule.setContent {
            TagCloudContent(
                state = TagCloudUiState(),
                callbacks = noopCallbacks.copy(
                    onSaveBackupClick = { saved = true },
                    onRestoreClick = { restored = true },
                ),
            )
        }

        composeRule.onNodeWithContentDescription("More options").performClick()
        composeRule.onNodeWithText("Back up").performClick()
        composeRule.onNodeWithContentDescription("More options").performClick()
        composeRule.onNodeWithText("Restore backup").performClick()

        assert(saved && restored) { "Expected both backup actions to be invoked" }
    }

    @Test
    fun `the overflow menu opens about, the contributors among it`() {
        composeRule.setContent {
            TagCloudContent(state = TagCloudUiState(), callbacks = noopCallbacks)
        }

        composeRule.onNodeWithContentDescription("More options").performClick()
        composeRule.onNodeWithText("About").performClick()
        composeRule.onNodeWithText("Author: podxboq").assertIsDisplayed()
        composeRule.onNodeWithText("Contributors").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Done").performClick()
        composeRule.onNodeWithText("Author: podxboq").assertDoesNotExist()

        composeRule.onNodeWithContentDescription("More options").performClick()
        composeRule.onNodeWithText("About").assertIsDisplayed()
        composeRule.onNodeWithText("Contributors").assertDoesNotExist()
    }

    @Test
    fun `the restore dialog says what the backup holds before replacing anything`() {
        var confirmed = false
        val backup = Backup(
            tags = listOf(Tag(id = 1, name = "Coffee"), Tag(id = 2, name = "Tea")),
            entries = listOf(Entry(tagId = 1, timestamp = 1), Entry(tagId = 2, timestamp = 2)),
            exportedAt = 1_700_000_000_000,
        )
        composeRule.setContent {
            TagCloudContent(
                state = TagCloudUiState(pendingRestore = backup),
                callbacks = noopCallbacks.copy(onConfirmRestore = { confirmed = true }),
            )
        }

        composeRule.onNodeWithText("Replace your log?").assertIsDisplayed()
        composeRule.onNodeWithText("2 tags and 2 entries", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Restore").performClick()

        assert(confirmed) { "Expected the restore to be confirmed" }
    }

    @Test
    fun `restoring is coloured as a warning, cancelling is not`() {
        var warning = Color.Unspecified
        composeRule.setContent {
            warning = MaterialTheme.colorScheme.error
            TagCloudContent(
                state = TagCloudUiState(pendingRestore = Backup(emptyList(), emptyList(), 0)),
                callbacks = noopCallbacks,
            )
        }

        assertEquals(warning, composeRule.styleOf("Restore").color)
        assertTrue(composeRule.styleOf("Cancel").color != warning)
    }

    @Test
    fun `an uncoloured tag offers a colour, a coloured one offers to remove it`() {
        val plain = Tag(id = 1, name = "Coffee")
        val coloured = Tag(id = 2, name = "Tea", color = 0xFF43A047.toInt())
        var menuFor by mutableStateOf<Long?>(plain.id)
        composeRule.setContent {
            TagCloudContent(
                state = TagCloudUiState(tags = listOf(plain, coloured), menuTagId = menuFor),
                callbacks = noopCallbacks,
            )
        }

        composeRule.onNodeWithText("Color").assertIsDisplayed()
        composeRule.onNodeWithText("Remove color").assertDoesNotExist()

        menuFor = coloured.id
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Remove color").assertIsDisplayed()
        composeRule.onNodeWithText("Color").assertDoesNotExist()
    }

    @Test
    fun `a hex code typed in the picker is the colour applied`() {
        var applied: Int? = null
        composeRule.setContent {
            TagCloudContent(
                state = TagCloudUiState(
                    tags = listOf(Tag(id = 1, name = "Coffee")),
                    colouringTag = Tag(id = 1, name = "Coffee"),
                ),
                callbacks = noopCallbacks.copy(onConfirmColor = { applied = it }),
            )
        }

        composeRule.onNodeWithText("Color for Coffee").assertIsDisplayed()
        composeRule.onNode(hasSetTextAction()).performTextReplacement("2e7d32")
        composeRule.onNodeWithText("Apply").performClick()

        assertEquals(0xFF2E7D32.toInt(), applied)
    }

    @Test
    fun `a swatch picked in the picker is the colour applied`() {
        var applied: Int? = null
        composeRule.setContent {
            TagCloudContent(
                state = TagCloudUiState(colouringTag = Tag(id = 1, name = "Coffee")),
                callbacks = noopCallbacks.copy(onConfirmColor = { applied = it }),
            )
        }

        composeRule.onNodeWithContentDescription("Color #1E88E5").performClick()
        composeRule.onNodeWithText("Apply").performClick()

        assertEquals(0xFF1E88E5.toInt(), applied)
    }

    @Test
    fun `no tag is ever covered by the add button, however far the cloud scrolls`() {
        val tags = (1L..200L).map { Tag(id = it, name = "Tag $it") }
        composeRule.setContent {
            TagCloudContent(state = TagCloudUiState(tags = tags), callbacks = noopCallbacks)
        }

        val last = composeRule.onNodeWithText("Tag 200").performScrollTo()

        val lastBottom = last.getUnclippedBoundsInRoot().bottom
        val buttonTop = composeRule.onNodeWithText("Add tag").getUnclippedBoundsInRoot().top
        assert(lastBottom <= buttonTop) {
            "The last tag ends at $lastBottom, under the button that starts at $buttonTop"
        }
    }

    @Test
    fun `a snackbar appears above the add button, not over it`() {
        val snackbarHostState = SnackbarHostState()
        composeRule.setContent {
            TagCloudContent(
                state = TagCloudUiState(),
                callbacks = noopCallbacks,
                snackbarHostState = snackbarHostState,
            )
            LaunchedEffect(Unit) { snackbarHostState.showSnackbar("Logged") }
        }

        val snackbarBottom = composeRule.onNodeWithText("Logged").getUnclippedBoundsInRoot().bottom
        val buttonTop = composeRule.onNodeWithText("Add tag").getUnclippedBoundsInRoot().top
        assert(snackbarBottom <= buttonTop) {
            "The snackbar ends at $snackbarBottom, over the button that starts at $buttonTop"
        }
    }

    @Test
    fun `the top bar offers the three views and marks the current one`() {
        composeRule.setContent {
            TagCloudContent(
                state = TagCloudUiState(tagView = TagView.LIST),
                callbacks = noopCallbacks,
            )
        }

        composeRule.onNodeWithContentDescription("List view").assertIsSelected()
        composeRule.onNodeWithContentDescription("Block view").assertIsNotSelected()
        composeRule.onNodeWithContentDescription("Tags view").assertIsNotSelected()
    }

    @Test
    fun `tapping a view button asks for that view`() {
        val asked = mutableListOf<TagView>()
        composeRule.setContent {
            TagCloudContent(
                state = TagCloudUiState(),
                callbacks = noopCallbacks.copy(onViewSelected = { asked += it }),
            )
        }

        composeRule.onNodeWithContentDescription("Block view").performClick()
        composeRule.onNodeWithContentDescription("List view").performClick()

        assertEquals(listOf(TagView.BLOCK, TagView.LIST), asked)
    }

    @Test
    fun `the tags view keeps the small chips`() {
        showTea(TagView.TAGS)

        val height = boundsOf("Tea").let { it.bottom - it.top }
        assertTrue("A chip should stay small, was $height", height < 48.dp)
    }

    @Test
    fun `the list view gives each tag a whole row`() {
        composeRule.setContent {
            TagCloudContent(
                state = TagCloudUiState(
                    tags = listOf(
                        Tag(id = 1, name = "Coffee"),
                        Tag(id = 2, name = "Tea", isFavorite = true),
                    ),
                    tagView = TagView.LIST,
                ),
                callbacks = noopCallbacks,
            )
        }

        val screen = composeRule.onRoot().getUnclippedBoundsInRoot()
        val coffee = composeRule.onNodeWithText("Coffee")
        val tea = composeRule.onNodeWithText("Tea")
        coffee.assertHeightIsAtLeast(56.dp)
        coffee.assertWidthIsEqualTo(screen.right - screen.left - 32.dp)
        tea.assertWidthIsEqualTo(screen.right - screen.left - 32.dp)
        // Alphabetical still: a favorite does not climb the list.
        assert(coffee.getUnclippedBoundsInRoot().bottom <= tea.getUnclippedBoundsInRoot().top)
    }

    @Test
    fun `the block view lays tags out in equal columns, alphabetical row by row`() {
        showBlocks(BlockSettings(columns = 2, height = 96))

        val coffee = boundsOf("Coffee")
        val tea = boundsOf("Tea")
        val water = boundsOf("Water")

        assertEquals(coffee.top, tea.top)
        assertTrue(coffee.right < tea.left)
        assertEquals((coffee.right - coffee.left).value, (tea.right - tea.left).value, 1f)
        assertTrue(water.top > coffee.bottom)
        assertEquals(coffee.left, water.left)
        composeRule.onNodeWithText("Tea").assertHeightIsAtLeast(96.dp)
    }

    @Test
    fun `a tap on a block logs once and a long press only opens its menu`() {
        val taps = mutableListOf<String>()
        val longPresses = mutableListOf<String>()
        showBlocks(
            BlockSettings(),
            noopCallbacks.copy(
                onTagClick = { taps += it.name },
                onTagLongClick = { longPresses += it.name },
            ),
        )

        composeRule.onNodeWithText("Tea").performClick()
        composeRule.onNodeWithText("Water").performTouchInput { longClick() }

        assertEquals(listOf("Tea"), taps)
        assertEquals(listOf("Water"), longPresses)
    }

    @Test
    fun `the block settings are offered only in the block view`() {
        var view by mutableStateOf(TagView.TAGS)
        composeRule.setContent {
            TagCloudContent(state = TagCloudUiState(tagView = view), callbacks = noopCallbacks)
        }
        composeRule.onNodeWithContentDescription("More options").performClick()

        composeRule.onNodeWithText("Block settings").assertDoesNotExist()
        view = TagView.LIST
        composeRule.onNodeWithText("Block settings").assertDoesNotExist()
        view = TagView.BLOCK
        composeRule.onNodeWithText("Block settings").assertIsDisplayed()
    }

    @Test
    fun `the three view buttons stay in place in the block view`() {
        showBlocks(BlockSettings())

        composeRule.onNodeWithContentDescription("Tags view").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Block view").assertIsSelected()
        composeRule.onNodeWithContentDescription("List view").assertIsDisplayed()
    }

    @Test
    fun `the block settings step each value and stop at their limits`() {
        var settings by mutableStateOf(BlockSettings(columns = 3))
        composeRule.setContent {
            TagCloudContent(
                state = TagCloudUiState(
                    tagView = TagView.BLOCK,
                    blockSettings = settings,
                    isBlockSettingsVisible = true,
                ),
                callbacks = noopCallbacks.copy(onBlockSettingsChange = { settings = it }),
            )
        }

        composeRule.onNodeWithContentDescription("Increase Columns").performClick()
        composeRule.onNodeWithContentDescription("Increase Columns").assertIsNotEnabled()
        composeRule.onNodeWithContentDescription("Decrease Height (dp)").performClick()
        composeRule.onNodeWithContentDescription("Increase Text (sp)").performClick()
        composeRule.onNodeWithContentDescription("Decrease Spacing (dp)").performClick()

        assertEquals(BlockSettings(columns = 4, height = 96, textSize = 22, spacing = 4), settings)
        composeRule.onNodeWithContentDescription("Decrease Spacing (dp)").assertIsNotEnabled()
    }

    @Test
    fun `night mode is a check in the overflow menu, in every view`() {
        val asked = mutableListOf<Boolean>()
        var isNightMode by mutableStateOf(false)
        composeRule.setContent {
            TagCloudContent(
                state = TagCloudUiState(),
                callbacks = noopCallbacks.copy(
                    onNightModeChange = {
                        asked += it
                        isNightMode = it
                    },
                ),
                isNightMode = isNightMode,
            )
        }

        composeRule.onNodeWithContentDescription("More options").performClick()
        composeRule.onNodeWithText("Night mode").assertIsOff().performClick()
        composeRule.onNodeWithContentDescription("More options").performClick()
        composeRule.onNodeWithText("Night mode").assertIsOn().performClick()

        assertEquals(listOf(true, false), asked)
    }

    private fun boundsOf(name: String) =
        composeRule.onNodeWithText(name).getUnclippedBoundsInRoot()

    private fun showBlocks(
        settings: BlockSettings,
        callbacks: TagCloudCallbacks = noopCallbacks,
    ) {
        composeRule.setContent {
            TagCloudContent(
                state = TagCloudUiState(
                    tags = listOf(
                        Tag(id = 2, name = "Coffee"),
                        Tag(id = 1, name = "Tea"),
                        Tag(id = 3, name = "Water", isFavorite = true),
                    ),
                    tagView = TagView.BLOCK,
                    blockSettings = settings,
                ),
                callbacks = callbacks,
            )
        }
    }

    private fun showTea(view: TagView) {
        composeRule.setContent {
            TagCloudContent(
                state = TagCloudUiState(tags = listOf(Tag(id = 1, name = "Tea")), tagView = view),
                callbacks = noopCallbacks,
            )
        }
    }

    private val noopCallbacks = TagCloudCallbacks(
        onViewSelected = {},
        onBlockSettingsClick = {},
        onBlockSettingsChange = {},
        onDismissBlockSettings = {},
        onNightModeChange = {},
        onAddTagClick = {},
        onDraftNameChange = {},
        onConfirmAddTag = {},
        onDismissAddDialog = {},
        onTagClick = {},
        onTagLongClick = {},
        onDismissMenu = {},
        onViewEntries = {},
        onRenameClick = {},
        onConfirmRename = {},
        onDismissRenameDialog = {},
        onDeleteClick = {},
        onToggleFavorite = {},
        onColorClick = {},
        onConfirmColor = {},
        onDismissColorDialog = {},
        onRemoveColor = {},
        onStatisticsClick = {},
        onSaveBackupClick = {},
        onRestoreClick = {},
        onConfirmRestore = {},
        onDismissRestoreDialog = {},
    )
}
