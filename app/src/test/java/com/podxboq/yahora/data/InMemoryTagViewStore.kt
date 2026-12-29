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

class InMemoryTagViewStore(private var view: TagView = TagView.TAGS) : TagViewStore {
    private var blockSettings = BlockSettings()

    override fun read(): TagView = view

    override fun write(view: TagView) {
        this.view = view
    }

    override fun readBlockSettings(): BlockSettings = blockSettings

    override fun writeBlockSettings(settings: BlockSettings) {
        blockSettings = settings
    }
}
