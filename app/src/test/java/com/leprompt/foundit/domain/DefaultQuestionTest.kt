package com.leprompt.foundit.domain

import com.leprompt.foundit.data.model.Building
import com.leprompt.foundit.data.model.Category
import com.leprompt.foundit.data.model.ReportType
import com.leprompt.foundit.ui.screens.create.CreateReportUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Menguji pertanyaan bawaan per kategori di formulir laporan temuan. */
class DefaultQuestionTest {
    private fun form(category: Category?, vararg questions: String) = CreateReportUiState(
        type = ReportType.FOUND, description = "Barang", category = category,
        building = Building.PARKIRAN, questions = questions.toList(),
    )

    @Test
    fun `pertanyaan kosong diganti pertanyaan bawaan sesuai kategori`() {
        val state = form(Category.KUNCI, "", " ")
        assertEquals(listOf(Category.KUNCI.defaultQuestion), state.resolvedQuestions)
        assertTrue(state.canSubmit)
    }

    @Test
    fun `pertanyaan yang ditulis sendiri tidak diganti atau ditambah`() {
        assertEquals(listOf("Ada stiker apa?"), form(Category.KUNCI, "", "Ada stiker apa?").resolvedQuestions)
    }

    @Test
    fun `tanpa kategori laporan belum bisa dikirim`() = assertFalse(form(null, "").canSubmit)

    @Test
    fun `tas dan buku memakai pertanyaan umum`() {
        listOf(Category.TAS, Category.BUKU, Category.LAINNYA).forEach {
            assertEquals(Category.GENERAL_QUESTION, it.defaultQuestion)
        }
        assertTrue(Category.entries.all { it.defaultQuestion.isNotBlank() })
    }
}
