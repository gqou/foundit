package com.leprompt.foundit.ui.screens.claim

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leprompt.foundit.data.model.ClaimResult
import com.leprompt.foundit.domain.ClaimRules
import com.leprompt.foundit.ui.components.FormTextField
import com.leprompt.foundit.ui.components.GroupedSection
import com.leprompt.foundit.ui.components.NavBar
import com.leprompt.foundit.ui.components.PrimaryButton
import com.leprompt.foundit.ui.components.ReportThumbnail
import com.leprompt.foundit.ui.theme.FoundIt

@Composable
fun ClaimScreen(viewModel: ClaimViewModel, onBack: () -> Unit, onDone: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { NavBar(title = "Klaim barang", onBack = onBack) },
    ) { inner ->
        val report = state.report
        if (state.isLoading || report == null) {
            Box(Modifier.fillMaxSize().padding(inner), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Scaffold
        }

        // Hasil final menggantikan form dengan transisi lembut.
        AnimatedContent(
            targetState = state.form.result,
            transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.92f)) togetherWith fadeOut() },
            label = "claimResult",
            modifier = Modifier.padding(inner),
        ) { result ->
            when (result) {
                is ClaimResult.Success -> ResultView(
                    icon = Icons.Rounded.Check, color = FoundIt.colors.success,
                    title = "Jawaban terkirim",
                    message = "Penemu akan mengecek jawabanmu. Chat terbuka setelah klaim disetujui.",
                    action = "Selesai", onAction = onDone,
                )
                ClaimResult.LimitReached -> ResultView(
                    icon = Icons.Rounded.Lock, color = FoundIt.colors.danger,
                    title = "Batas pengajuan habis",
                    message = "Klaimmu sudah ditolak ${ClaimRules.MAX_ATTEMPTS} kali. Jika barang ini memang milikmu, pilih Lapor ke Admin di halaman barang.",
                    action = "Kembali", onAction = onBack,
                )
                ClaimResult.AlreadySubmitted -> ResultView(
                    icon = Icons.Rounded.HourglassTop, color = FoundIt.colors.warning,
                    title = "Klaim sudah diajukan",
                    message = "Tunggu penemu mengecek jawabanmu.",
                    action = "Kembali", onAction = onBack,
                )
                ClaimResult.AlreadyClaimed -> ResultView(
                    icon = Icons.Rounded.HourglassTop, color = FoundIt.colors.warning,
                    title = "Barang sedang diklaim",
                    message = "Klaim orang lain sudah disetujui. Coba lagi jika serah terimanya batal.",
                    action = "Kembali", onAction = onBack,
                )
                ClaimResult.NotAllowed -> ResultView(
                    icon = Icons.Rounded.Block, color = FoundIt.colors.secondaryLabel,
                    title = "Tidak bisa diklaim",
                    message = "Barang ini tidak bisa kamu klaim.",
                    action = "Kembali", onAction = onBack,
                )
                null -> Column(
                    Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(22.dp),
                ) {
                    Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                        ReportThumbnail(report, 56.dp)
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(report.title, style = MaterialTheme.typography.titleMedium)
                            Text(report.building.label, style = MaterialTheme.typography.bodySmall, color = FoundIt.colors.secondaryLabel)
                        }
                    }

                    InfoBanner(attemptsLeft = state.attempt?.attemptsLeft ?: ClaimRules.MAX_ATTEMPTS)

                    Column {
                        state.questions.forEachIndexed { i, q ->
                            GroupedSection(header = "Pertanyaan ${i + 1}", modifier = Modifier.padding(bottom = 18.dp)) {
                                Text(q, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp))
                                FormTextField(
                                    value = state.form.answers.getOrElse(i) { "" },
                                    onValueChange = { viewModel.onAnswerChange(i, it) },
                                    placeholder = "Jawabanmu",
                                )
                            }
                        }
                    }

                    Column(Modifier.padding(horizontal = 16.dp)) {
                        PrimaryButton(
                            text = "Kirim jawaban",
                            onClick = viewModel::submit,
                            enabled = state.canSubmit,
                            loading = state.form.isSubmitting,
                        )
                        Text(
                            "Jawaban hanya dilihat oleh penemu dan admin.",
                            style = MaterialTheme.typography.bodySmall,
                            color = FoundIt.colors.secondaryLabel,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoBanner(attemptsLeft: Int) {
    val color = MaterialTheme.colorScheme.primary
    Row(
        Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(color.copy(alpha = 0.1f))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Info, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(
            "Sisa pengajuan: $attemptsLeft. Jawab sedetail mungkin, karena penemu mengeceknya langsung ke barang.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun ResultView(icon: ImageVector, color: Color, title: String, message: String, action: String, onAction: () -> Unit) {
    val scale = remember { Animatable(0.4f) }
    LaunchedEffect(Unit) { scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)) }
    Column(
        Modifier.fillMaxSize().padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier.size(96.dp).graphicsLayer { scaleX = scale.value; scaleY = scale.value }
                .clip(CircleShape).background(color.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(48.dp)) }
        Spacer(Modifier.height(24.dp))
        Text(title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(message, style = MaterialTheme.typography.bodyLarge, color = FoundIt.colors.secondaryLabel, textAlign = TextAlign.Center)
        Spacer(Modifier.height(36.dp))
        PrimaryButton(action, onClick = onAction)
    }
}
