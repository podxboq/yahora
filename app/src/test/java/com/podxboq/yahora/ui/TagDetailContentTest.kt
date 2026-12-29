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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.podxboq.yahora.data.Entry
import java.time.LocalDateTime
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TagDetailContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `the tag name titles the screen`() {
        composeRule.setContent {
            TagDetailContent(state = stateOf(), callbacks = noopCallbacks)
        }

        composeRule.onNodeWithText("Coffee").assertIsDisplayed()
    }

    @Test
    fun `months are listed with how many days they hold`() {
        composeRule.setContent {
            TagDetailContent(state = stateOf(), callbacks = noopCallbacks)
        }

        composeRule.onNodeWithText("August 2026").assertIsDisplayed()
        composeRule.onNodeWithText("2 days · 4 entries").assertIsDisplayed()
    }

    @Test
    fun `a collapsed month hides its days`() {
        composeRule.setContent {
            TagDetailContent(state = stateOf(), callbacks = noopCallbacks)
        }

        composeRule.onNodeWithText("Friday 14").assertDoesNotExist()
    }

    @Test
    fun `an expanded month shows its days with how many entries they hold`() {
        composeRule.setContent {
            TagDetailContent(state = stateOf(expanded = setOf("2026-08")), callbacks = noopCallbacks)
        }

        composeRule.onNodeWithText("Friday 14").assertIsDisplayed()
        composeRule.onNodeWithText("3 entries").assertIsDisplayed()
        // The entries themselves stay folded until their day is opened.
        composeRule.onNodeWithText("09:15:30").assertDoesNotExist()
    }

    @Test
    fun `an expanded day lists every entry down to the second`() {
        composeRule.setContent {
            TagDetailContent(
                state = stateOf(expanded = setOf("2026-08", "2026-08-14")),
                callbacks = noopCallbacks,
            )
        }

        composeRule.onNodeWithText("18:00:00").assertIsDisplayed()
        composeRule.onNodeWithText("09:47:02").assertIsDisplayed()
        composeRule.onNodeWithText("09:15:30").assertIsDisplayed()
    }

    @Test
    fun `an entry carries no count of its own`() {
        composeRule.setContent {
            TagDetailContent(
                state = stateOf(expanded = setOf("2026-08", "2026-08-14")),
                callbacks = noopCallbacks,
            )
        }

        // The count belongs to the day: opening it must not repeat it per entry.
        composeRule.onAllNodesWithText("3 entries").assertCountEquals(1)
        composeRule.onAllNodesWithText("1 entry").assertCountEquals(1)
    }

    @Test
    fun `tapping a month reports the node to toggle`() {
        var toggled: String? = null
        composeRule.setContent {
            TagDetailContent(
                state = stateOf(),
                callbacks = noopCallbacks.copy(onToggleNode = { toggled = it }),
            )
        }

        composeRule.onNodeWithText("August 2026").performClick()

        assert(toggled == "2026-08") { "Expected the month key to be reported, was $toggled" }
    }

    @Test
    fun `tapping an entry toggles nothing`() {
        var toggled: String? = null
        composeRule.setContent {
            TagDetailContent(
                state = stateOf(expanded = setOf("2026-08", "2026-08-14")),
                callbacks = noopCallbacks.copy(onToggleNode = { toggled = it }),
            )
        }

        composeRule.onNodeWithText("09:15:30").performClick()

        assert(toggled == null) { "An entry is a leaf: it has nothing to open, was $toggled" }
    }

    @Test
    fun `going back is offered`() {
        var back = false
        composeRule.setContent {
            TagDetailContent(
                state = stateOf(),
                callbacks = noopCallbacks.copy(onBack = { back = true }),
            )
        }

        composeRule.onNodeWithContentDescription("Back").performClick()

        assert(back) { "Expected the back action to be invoked" }
    }

    @Test
    fun `a tag with no entries says so`() {
        composeRule.setContent {
            TagDetailContent(
                state = TagDetailUiState(tagName = "Coffee"),
                callbacks = noopCallbacks,
            )
        }

        composeRule.onNodeWithText("No entries yet").assertIsDisplayed()
    }

    @Test
    fun `long pressing an entry opens its menu`() {
        var pressed: TimeNode? = null
        composeRule.setContent {
            TagDetailContent(
                state = stateOf(expanded = setOf("2026-08", "2026-08-14")),
                callbacks = noopCallbacks.copy(onEntryLongClick = { pressed = it }),
            )
        }

        composeRule.onNodeWithText("09:15:30").performTouchInput { longClick() }

        assert(pressed?.entry?.id == 1L) { "Expected the entry to be reported, was $pressed" }
    }

    @Test
    fun `long pressing a branch opens nothing`() {
        var pressed: TimeNode? = null
        composeRule.setContent {
            TagDetailContent(
                state = stateOf(),
                callbacks = noopCallbacks.copy(onEntryLongClick = { pressed = it }),
            )
        }

        composeRule.onNodeWithText("August 2026").performTouchInput { longClick() }

        assert(pressed == null) { "A month is not an entry: nothing to delete, was $pressed" }
    }

    @Test
    fun `the entry menu offers deleting it`() {
        var deleting: TimeNode? = null
        composeRule.setContent {
            TagDetailContent(
                state = stateOf(expanded = setOf("2026-08", "2026-08-14"), menuEntryId = 1L),
                callbacks = noopCallbacks.copy(onDeleteEntryClick = { deleting = it }),
            )
        }

        composeRule.onNodeWithText("Delete").performClick()

        assert(deleting?.entry?.id == 1L) { "Expected the delete action to report the entry" }
    }

    @Test
    fun `deleting an entry is confirmed first`() {
        var confirmed = false
        val doomed = stateOf(expanded = setOf("2026-08", "2026-08-14"))
            .months.single().days.first().times.last()
        composeRule.setContent {
            TagDetailContent(
                state = stateOf(
                    expanded = setOf("2026-08", "2026-08-14"),
                    pendingDeletion = doomed,
                ),
                callbacks = noopCallbacks.copy(onConfirmDeleteEntry = { confirmed = true }),
            )
        }

        // The dialog names the entry it is about to remove — the row behind it
        // shows that time too, so the whole sentence is what identifies it.
        composeRule.onNodeWithText("Delete this entry?").assertIsDisplayed()
        composeRule.onNodeWithText("It was logged at 09:15:30. This cannot be undone.")
            .assertIsDisplayed()

        composeRule.onNodeWithText("Delete").performClick()

        assert(confirmed) { "Expected the deletion to be confirmed" }
    }

    @Test
    fun `no confirmation dialog until one is asked for`() {
        composeRule.setContent {
            TagDetailContent(
                state = stateOf(expanded = setOf("2026-08", "2026-08-14")),
                callbacks = noopCallbacks,
            )
        }

        composeRule.onNodeWithText("Delete this entry?").assertDoesNotExist()
    }

    /** Three entries on 14 August, one on 2 August. */
    @Test
    fun `a long press on a month offers to delete it, counting its entries`() {
        var longPressed: BranchNode? = null
        composeRule.setContent {
            TagDetailContent(
                state = stateOf(),
                callbacks = noopCallbacks.copy(onBranchLongClick = { longPressed = it }),
            )
        }

        composeRule.onNodeWithText("August 2026").performTouchInput { longClick() }

        assert(longPressed?.key == "2026-08") { "Expected the month to be long-pressed" }
    }

    @Test
    fun `the month menu names how many entries would go`() {
        var deleted: BranchNode? = null
        composeRule.setContent {
            TagDetailContent(
                state = stateOf(menuBranchKey = "2026-08"),
                callbacks = noopCallbacks.copy(onDeleteBranchClick = { deleted = it }),
            )
        }

        composeRule.onNodeWithText("Delete 4 entries").performClick()

        assert(deleted?.key == "2026-08") { "Expected the month to be deleted" }
    }

    @Test
    fun `the bulk deletion dialog names the tag, the month and the count`() {
        var confirmed = false
        val august = stateOf().months.single()
        composeRule.setContent {
            TagDetailContent(
                state = stateOf(
                    bulkDeletion = PendingBulkDeletion(
                        DeletionScope.Month(august.month),
                        august.entries,
                    ),
                ),
                callbacks = noopCallbacks.copy(onConfirmBulkDeletion = { confirmed = true }),
            )
        }

        composeRule.onNodeWithText("Delete 4 entries?").assertIsDisplayed()
        composeRule.onNodeWithText("Every entry of Coffee in August 2026", substring = true)
            .assertIsDisplayed()
        composeRule.onNodeWithText("Delete").performClick()

        assert(confirmed) { "Expected the deletion to be confirmed" }
    }

    @Test
    fun `the overflow menu offers to empty the tag`() {
        var emptied = false
        composeRule.setContent {
            TagDetailContent(
                state = stateOf(),
                callbacks = noopCallbacks.copy(onDeleteAllEntriesClick = { emptied = true }),
            )
        }

        composeRule.onNodeWithContentDescription("More options").performClick()
        composeRule.onNodeWithText("Delete all entries").performClick()

        assert(emptied) { "Expected the tag to be emptied" }
    }

    @Test
    fun `a tag without history has no overflow menu`() {
        composeRule.setContent {
            TagDetailContent(
                state = TagDetailUiState(tagName = "Coffee"),
                callbacks = noopCallbacks,
            )
        }

        composeRule.onNodeWithContentDescription("More options").assertDoesNotExist()
    }

    @Test
    fun `each level of the history has a weight of its own`() {
        composeRule.setContent {
            TagDetailContent(
                state = stateOf(expanded = setOf("2026-08", "2026-08-14")),
                callbacks = noopCallbacks,
            )
        }

        val weights = listOf("August 2026", "Friday 14", "18:00:00")
            .map { composeRule.styleOf(it).fontWeight!!.weight }

        assertTrue("Expected each level lighter than the last, was $weights", weights[0] > weights[1])
        assertTrue("Expected each level lighter than the last, was $weights", weights[1] > weights[2])
    }

    @Test
    fun `deleting an entry is coloured as a warning, cancelling is not`() {
        val entry = entryAt(1, "2026-08-14T18:00:00")
        assertWarns(stateOf(pendingDeletion = TimeNode(LocalDateTime.parse("2026-08-14T18:00:00"), entry)))
    }

    @Test
    fun `deleting a block is coloured as a warning, cancelling is not`() {
        assertWarns(
            stateOf(
                bulkDeletion = PendingBulkDeletion(
                    scope = DeletionScope.AllEntries,
                    entries = listOf(entryAt(1, "2026-08-14T18:00:00")),
                ),
            ),
        )
    }

    private fun assertWarns(state: TagDetailUiState) {
        var warning = Color.Unspecified
        composeRule.setContent {
            warning = MaterialTheme.colorScheme.error
            TagDetailContent(state = state, callbacks = noopCallbacks)
        }

        assertEquals(warning, composeRule.styleOf("Delete").color)
        assertTrue(composeRule.styleOf("Cancel").color != warning)
    }

    private fun stateOf(
        expanded: Set<String> = emptySet(),
        menuEntryId: Long? = null,
        pendingDeletion: TimeNode? = null,
        menuBranchKey: String? = null,
        bulkDeletion: PendingBulkDeletion? = null,
    ) = TagDetailUiState(
        tagName = "Coffee",
        months = listOf(
            entryAt(1, "2026-08-14T09:15:30"),
            entryAt(2, "2026-08-14T09:47:02"),
            entryAt(3, "2026-08-14T18:00:00"),
            entryAt(4, "2026-08-02T07:30:11"),
        ).groupIntoMonths(ZoneOffset.UTC),
        expandedKeys = expanded,
        menuEntryId = menuEntryId,
        entryPendingDeletion = pendingDeletion,
        menuBranchKey = menuBranchKey,
        bulkDeletion = bulkDeletion,
    )

    private fun entryAt(id: Long, localDateTime: String): Entry =
        Entry(
            id = id,
            tagId = 1,
            timestamp = LocalDateTime.parse(localDateTime).toInstant(ZoneOffset.UTC).toEpochMilli(),
        )

    private val noopCallbacks = TagDetailCallbacks(
        onToggleNode = {},
        onBack = {},
        onEntryLongClick = {},
        onDismissEntryMenu = {},
        onDeleteEntryClick = {},
        onConfirmDeleteEntry = {},
        onDismissDeleteEntry = {},
        onBranchLongClick = {},
        onDismissBranchMenu = {},
        onDeleteBranchClick = {},
        onDeleteAllEntriesClick = {},
        onConfirmBulkDeletion = {},
        onDismissBulkDeletion = {},
    )
}
