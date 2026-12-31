package com.leprompt.foundit.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.compose.ui.test.swipeLeft
import com.leprompt.foundit.ui.components.PhotoViewer
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class PhotoViewerTest {
    @get:Rule
    val rule = createComposeRule()

    private var closed = false

    private fun show() = rule.setContent {
        PhotoViewer(listOf("a", "b", "c"), initialPage = 0, description = "Foto", onDismiss = { closed = true })
    }

    private fun photo(number: Int) = rule.onNodeWithContentDescription("Foto, $number dari 3")

    @Test
    fun geserBerpindahFotoDanTombolMenutup() {
        show()
        photo(1).performTouchInput { swipeLeft() }
        photo(2).assertIsDisplayed()
        rule.onNodeWithContentDescription("Tutup foto").performClick()
        rule.runOnIdle { assertTrue(closed) }
    }

    @Test
    fun ketukDuaKaliMemperbesarDanMengembalikan() {
        show()
        photo(1).performTouchInput { doubleClick() }
        photo(1).performTouchInput { swipeLeft() }
        photo(1).assertIsDisplayed()
        photo(1).performTouchInput { doubleClick() }
        photo(1).performTouchInput { swipeLeft() }
        photo(2).assertIsDisplayed()
    }

    @Test
    fun cubitMemperbesarSehinggaGeserTidakPindahFoto() {
        show()
        photo(1).performTouchInput {
            pinch(center - Offset(50f, 0f), center - Offset(300f, 0f), center + Offset(50f, 0f), center + Offset(300f, 0f))
        }
        photo(1).performTouchInput { swipeLeft() }
        photo(1).assertIsDisplayed()
    }
}
