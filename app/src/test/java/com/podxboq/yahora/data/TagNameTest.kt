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

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** How a typed search finds a tag by its name. */
class TagNameTest {

    @Test
    fun `a search ignores letter case`() {
        assertTrue(TagName.matches("Coffee", "COF"))
    }

    @Test
    fun `a search finds the text anywhere in the name`() {
        assertTrue(TagName.matches("Coffee", "fee"))
    }

    @Test
    fun `a search ignores accents, either way round`() {
        // Typing without accents is the norm on a phone keyboard.
        assertTrue(TagName.matches("Árbol", "arbol"))
        assertTrue(TagName.matches("Cafe", "café"))
    }

    @Test
    fun `a search ignores surrounding whitespace`() {
        assertTrue(TagName.matches("Coffee", "  cof "))
    }

    @Test
    fun `a blank search matches every tag`() {
        assertTrue(TagName.matches("Coffee", "   "))
    }

    @Test
    fun `a search that is not in the name does not match`() {
        assertFalse(TagName.matches("Coffee", "tea"))
    }
}
