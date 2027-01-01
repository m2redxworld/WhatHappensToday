package com.m2redx.whtandroid.domain.shopping

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InviteCodeTest {

    @Test
    fun `a new code is one that the server takes and that can be typed again`() {
        // The same as in firebase/firestore.rules.
        val allowed = Regex("^[A-HJ-NP-Z2-9]{8}$")
        repeat(200) {
            val code = InviteCode.create(Random(it))
            assertTrue(code, allowed.matches(code))
            assertEquals(code, InviteCode.parse(InviteCode.format(code)))
        }
    }

    @Test
    fun `it is read however it is written`() {
        assertEquals("ABCD-2345", InviteCode.format("ABCD2345"))
        listOf("ABCD2345", "abcd-2345", " ABCD 2345\n").forEach { assertEquals("ABCD2345", InviteCode.parse(it)) }
        listOf("", "ABCD234", "ABCD23456", "ABCD-O345", "ABÇD2345").forEach { assertNull(it, InviteCode.parse(it)) }
    }
}
