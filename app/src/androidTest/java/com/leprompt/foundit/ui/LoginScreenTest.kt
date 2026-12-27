package com.leprompt.foundit.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextClearance
import com.leprompt.foundit.ui.screens.auth.LoginContent
import com.leprompt.foundit.ui.screens.auth.LoginTestTags
import com.leprompt.foundit.ui.screens.auth.LoginUiState
import com.leprompt.foundit.ui.theme.FoundItTheme
import org.junit.Rule
import org.junit.Test

class LoginScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private fun setContent() = rule.setContent {
        var state by remember { mutableStateOf(LoginUiState()) }
        FoundItTheme {
            LoginContent(
                state = state,
                onEmailChange = { state = state.copy(email = it.trim()) },
                onSubmit = {},
                onDemo = {},
            )
        }
    }

    @Test
    fun tombolMasukNonaktifSaatEmailTidakValid() {
        setContent()
        rule.onNodeWithTag(LoginTestTags.SUBMIT).assertIsNotEnabled()
        rule.onNodeWithTag(LoginTestTags.EMAIL).performTextInput("rani@gmail.com")
        rule.onNodeWithTag(LoginTestTags.SUBMIT).assertIsNotEnabled()
    }

    @Test
    fun tombolMasukAktifSaatEmailKampus() {
        setContent()
        rule.onNodeWithTag(LoginTestTags.EMAIL).performTextInput("rani@students.uii.ac.id")
        rule.onNodeWithTag(LoginTestTags.SUBMIT).assertIsEnabled()
        rule.onNodeWithTag(LoginTestTags.EMAIL).performTextClearance()
        rule.onNodeWithTag(LoginTestTags.SUBMIT).assertIsNotEnabled()
    }
}
