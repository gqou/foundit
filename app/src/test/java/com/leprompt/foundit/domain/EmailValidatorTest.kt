package com.leprompt.foundit.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EmailValidatorTest {

    @Test
    fun `hanya domain kampus yang lolos`() {
        assertTrue("rani@students.uii.ac.id".isCampusEmail())
        assertTrue("dosen@uii.ac.id".isCampusEmail())
        assertTrue("  Rani@Students.UII.ac.id ".isCampusEmail())
    }

    @Test
    fun `domain lain dan format salah ditolak`() {
        assertFalse("rani@gmail.com".isCampusEmail())
        assertFalse("rani@fakeuii.ac.id".isCampusEmail())
        assertFalse("rani@uii.ac.id.evil.com".isCampusEmail())
        assertFalse("rani.uii.ac.id".isCampusEmail())
        assertFalse("".isCampusEmail())
        assertFalse((null as String?).isCampusEmail())
    }

    @Test
    fun `nama dibentuk dari email`() {
        assertEquals("Rani Pratiwi", "rani.pratiwi@students.uii.ac.id".nameFromEmail())
        assertEquals("Bima", "bima@uii.ac.id".nameFromEmail())
    }
}
