package com.lowkey.stickerstudio.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class EntitiesTest {

    @Test
    fun sticker_propertiesAreAccessible() {
        val sticker = Sticker(
            id = "s1",
            packId = "p1",
            filePath = "/tmp/s1.webp",
            emoji = "😀",
            order = 3
        )

        assertEquals("s1", sticker.id)
        assertEquals("p1", sticker.packId)
        assertEquals("/tmp/s1.webp", sticker.filePath)
        assertEquals("😀", sticker.emoji)
        assertEquals(3, sticker.order)
    }

    @Test
    fun sticker_copy_changesOnlySpecifiedField() {
        val original = Sticker("s1", "p1", "/tmp/s1.webp", "😀", 0)
        val copy = original.copy(emoji = "🎉")

        assertEquals("🎉", copy.emoji)
        assertEquals(original.id, copy.id)
        assertEquals(original.packId, copy.packId)
        assertEquals(original.filePath, copy.filePath)
        assertEquals(original.order, copy.order)
    }

    @Test
    fun sticker_equalsAndHashCode_basedOnAllFields() {
        val a = Sticker("s1", "p1", "/a.webp", "😀", 0)
        val b = Sticker("s1", "p1", "/a.webp", "😀", 0)
        val c = Sticker("s2", "p1", "/a.webp", "😀", 0)

        assertEquals(a, b)
        assertEquals(a.hashCode(), b.hashCode())
        assertNotEquals(a, c)
    }

    @Test
    fun sticker_toString_containsFieldValues() {
        val sticker = Sticker("s1", "p1", "/a.webp", "😀", 0)
        val str = sticker.toString()

        assertEquals(true, str.contains("s1"))
        assertEquals(true, str.contains("p1"))
    }

    @Test
    fun pack_propertiesAreAccessible() {
        val pack = Pack(
            id = "p1",
            name = "My Pack",
            emoji = "🎨",
            coverPath = "/cover.webp",
            createdAt = 12345L
        )

        assertEquals("p1", pack.id)
        assertEquals("My Pack", pack.name)
        assertEquals("🎨", pack.emoji)
        assertEquals("/cover.webp", pack.coverPath)
        assertEquals(12345L, pack.createdAt)
    }

    @Test
    fun pack_copy_changesOnlySpecifiedField() {
        val original = Pack("p1", "Old", "🎨", null, 100L)
        val copy = original.copy(name = "New")

        assertEquals("New", copy.name)
        assertEquals(original.id, copy.id)
        assertEquals(original.emoji, copy.emoji)
        assertEquals(original.coverPath, copy.coverPath)
        assertEquals(original.createdAt, copy.createdAt)
    }

    @Test
    fun pack_equalsAndHashCode_basedOnAllFields() {
        val a = Pack("p1", "Pack", "🎨", null, 100L)
        val b = Pack("p1", "Pack", "🎨", null, 100L)
        val c = Pack("p2", "Pack", "🎨", null, 100L)

        assertEquals(a, b)
        assertEquals(a.hashCode(), b.hashCode())
        assertNotEquals(a, c)
    }

    @Test
    fun pack_nullCoverPath_isAllowed() {
        val pack = Pack("p1", "Pack", "🎨", null, 100L)
        assertEquals(null, pack.coverPath)
    }
}
