package com.leprompt.foundit.ui.screens.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.shape.CircleShape
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leprompt.foundit.ui.components.PrimaryButton
import com.leprompt.foundit.ui.components.TintedButton
import com.leprompt.foundit.ui.theme.FoundIt
import com.leprompt.foundit.ui.theme.FoundItTheme

object LoginTestTags {
    const val EMAIL = "login_email"
    const val SUBMIT = "login_submit"
}

private val DEMO_ACCOUNTS = listOf(
    "Rani" to "rani@students.uii.ac.id",
    "Bima" to "bima@students.uii.ac.id",
    "Satpam" to "pos.satpam@uii.ac.id",
    "Admin" to "admin@uii.ac.id",
)

@Composable
fun LoginScreen(viewModel: AuthViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LoginContent(
        state = state,
        onEmailChange = viewModel::onEmailChange,
        onSubmit = viewModel::login,
        onDemo = viewModel::loginAsDemo,
    )
}

/** Layar login stateless (state hoisting) — dipakai juga oleh LoginScreenTest. */
@Composable
fun LoginContent(
    state: LoginUiState,
    onEmailChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onDemo: (String) -> Unit,
) {
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }

    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.Start,
        ) {
            Spacer(Modifier.height(64.dp))
            AnimatedVisibility(
                visible = appeared,
                enter = fadeIn() + slideInVertically(spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessLow)) { it / 3 },
                exit = fadeOut(),
            ) {
                Column(Modifier.fillMaxWidth()) {
                    Wordmark()
                    Spacer(Modifier.height(20.dp))
                    Text(
                        "Yang hilang di kampus,\nkembali ke pemiliknya.",
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Lapor, cari, dan klaim barang dengan aman. Khusus civitas UII.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = FoundIt.colors.secondaryLabel,
                    )
                }
            }
            Spacer(Modifier.height(48.dp))

            TextField(
                value = state.email,
                onValueChange = onEmailChange,
                placeholder = { Text("nama@students.uii.ac.id") },
                label = { Text("Email kampus") },
                singleLine = true,
                isError = state.showDomainHint,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { if (state.isEmailValid) onSubmit() }),
                shape = RoundedCornerShape(18.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    errorContainerColor = MaterialTheme.colorScheme.surface,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    errorIndicatorColor = Color.Transparent,
                ),
                modifier = Modifier.fillMaxWidth().testTag(LoginTestTags.EMAIL),
            )

            val hint = state.error ?: if (state.showDomainHint) "Hanya @students.uii.ac.id atau @uii.ac.id"
            else "Kami hanya menerima email kampus agar semua pengguna terverifikasi."
            Text(
                hint,
                style = MaterialTheme.typography.bodySmall,
                color = if (state.error != null || state.showDomainHint) FoundIt.colors.danger else FoundIt.colors.secondaryLabel,
                modifier = Modifier.fillMaxWidth().padding(start = 4.dp, top = 8.dp, end = 4.dp),
            )

            Spacer(Modifier.height(24.dp))

            PrimaryButton(
                text = "Lanjutkan",
                onClick = onSubmit,
                enabled = state.isEmailValid,
                loading = state.isLoading,
                modifier = Modifier.testTag(LoginTestTags.SUBMIT),
            )

            Spacer(Modifier.height(48.dp))

            Text(
                "Coba dengan akun demo",
                style = MaterialTheme.typography.labelMedium,
                color = FoundIt.colors.secondaryLabel,
            )
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DEMO_ACCOUNTS.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { (name, email) ->
                            TintedButton(text = name, onClick = { onDemo(email) }, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}

/** Logo berupa tipografi: "found" + titik toska — barang yang akhirnya ditemukan. */
@Composable
private fun Wordmark() {
    Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = "foundIt" }) {
        Text("foundIt", style = MaterialTheme.typography.displaySmall.copy(fontSize = 40.sp, lineHeight = 44.sp))
        Box(
            Modifier
                .padding(start = 3.dp, bottom = 9.dp)
                .size(10.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun LoginPreview() {
    FoundItTheme { LoginContent(LoginUiState(email = "rani@students.uii.ac.id"), {}, {}, {}) }
}
