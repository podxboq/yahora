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
package com.podxboq.yahora.data

/** How the block view draws its blocks. The other two views ignore it. */
data class BlockSettings(
    val columns: Int = 2,
    /** The least a block measures, in dp: a long name still makes it taller. */
    val height: Int = 112,
    /** In sp, so it grows with the system font size too. */
    val textSize: Int = 20,
    /** The gap between blocks, in dp. */
    val spacing: Int = 8,
) {
    fun coercedToLimits() = BlockSettings(
        columns = columns.coerceIn(COLUMNS),
        height = height.coerceIn(HEIGHT),
        textSize = textSize.coerceIn(TEXT_SIZE),
        spacing = spacing.coerceIn(SPACING),
    )

    companion object {
        val COLUMNS = 1..4
        val HEIGHT = 64..224
        val TEXT_SIZE = 14..32
        val SPACING = 4..20
    }
}
