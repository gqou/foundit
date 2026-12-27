package com.leprompt.foundit.ui.screens.handover

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LocalPolice
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leprompt.foundit.domain.toFullDate
import com.leprompt.foundit.ui.components.CategoryTile
import com.leprompt.foundit.ui.components.EmptyState
import com.leprompt.foundit.ui.components.GroupedRow
import com.leprompt.foundit.ui.components.GroupedSection
import com.leprompt.foundit.ui.components.NavBar
import com.leprompt.foundit.ui.components.PrimaryButton
import com.leprompt.foundit.ui.theme.FoundIt

@Composable
fun HandoverScreen(viewModel: HandoverViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(state.justCompleted) {
        if (state.justCompleted) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    LaunchedEffect(state.isCancelled) { if (state.isCancelled) onBack() }
    var confirmCancel by rememberSaveable { mutableStateOf(false) }
    if (confirmCancel) {
        AlertDialog(
            onDismissRequest = { confirmCancel = false },
            title = { Text("Batalkan serah terima?") },
            text = { Text("Chat ditutup dan barang bisa diklaim lagi oleh siapa pun.") },
            confirmButton = {
                TextButton(onClick = { confirmCancel = false; viewModel.cancel() }) { Text("Batalkan", color = FoundIt.colors.danger) }
            },
            dismissButton = { TextButton(onClick = { confirmCancel = false }) { Text("Kembali") } },
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { NavBar("Serah terima", onBack = onBack) },
    ) { inner ->
        val claim = state.claim
        when {
            state.isLoading -> Box(Modifier.fillMaxSize().padding(inner), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            claim == null || claim.handover == null -> EmptyState(
                Icons.Rounded.Lock, "Belum bisa serah terima",
                "Serah terima tersedia setelah klaim disetujui penemu.", Modifier.padding(inner),
            )
            else -> AnimatedContent(
                targetState = state.isComplete,
                transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.9f)) togetherWith fadeOut() },
                label = "handover",
                modifier = Modifier.padding(inner),
            ) { complete ->
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Spacer(Modifier.height(8.dp))
                    if (complete) Celebration() else CategoryTile(claim.reportCategory, 88.dp)
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 32.dp)) {
                        Text(
                            if (complete) "Barang sudah kembali" else claim.reportTitle,
                            style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            if (complete) "Terima kasih sudah jujur dan saling membantu. Laporan ditandai Dikembalikan."
                            else "Kedua pihak perlu mengonfirmasi agar kasus ini selesai.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = FoundIt.colors.secondaryLabel, textAlign = TextAlign.Center,
                        )
                    }

                    GroupedSection(header = "Konfirmasi") {
                        StepRow(
                            title = "Penemu menyerahkan barang",
                            done = state.finderConfirmed,
                            you = state.isFinder,
                        )
                        StepRow(
                            title = "Pemilik menerima barang",
                            done = state.ownerConfirmed,
                            you = state.isOwner,
                        )
                    }

                    if (complete) {
                        claim.handover.completedAt?.let {
                            GroupedSection(header = "Bukti") {
                                GroupedRow("Selesai pada", subtitle = it.toFullDate())
                            }
                        }
                    } else {
                        GroupedSection(footer = "Untuk keamanan, lakukan serah terima di tempat ramai seperti Pos Satpam Utama.") {
                            GroupedRow(
                                "Pos Satpam Utama", icon = Icons.Rounded.LocalPolice,
                                subtitle = "Disarankan · buka 24 jam",
                            )
                        }
                        Column(Modifier.padding(horizontal = 16.dp)) {
                            when {
                                state.myConfirmed -> Text(
                                    "Kamu sudah konfirmasi. Menunggu pihak lain.",
                                    style = MaterialTheme.typography.bodyMedium, color = FoundIt.colors.warning,
                                    textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                                )
                                state.isOwner || state.isFinder -> PrimaryButton(
                                    text = if (state.isOwner) "Saya sudah menerima barang" else "Saya sudah menyerahkan barang",
                                    onClick = viewModel::confirm,
                                    loading = state.isConfirming,
                                    color = FoundIt.colors.success,
                                )
                            }
                            if (state.canCancel) {
                                TextButton(onClick = { confirmCancel = true }, modifier = Modifier.fillMaxWidth()) {
                                    Text("Batalkan serah terima", color = FoundIt.colors.danger)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StepRow(title: String, done: Boolean, you: Boolean) {
    val bg by animateColorAsState(if (done) FoundIt.colors.success else Color.Transparent, label = "step")
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)
            .semantics(mergeDescendants = true) { contentDescription = "$title, ${if (done) "sudah" else "belum"} dikonfirmasi" },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(28.dp).clip(CircleShape).background(bg)
                .border(1.5.dp, if (done) Color.Transparent else FoundIt.colors.separator, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (done) Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(14.dp))
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        if (you) Text("Kamu", style = MaterialTheme.typography.labelMedium, color = FoundIt.colors.secondaryLabel)
    }
}

@Composable
private fun Celebration() {
    val scale = remember { Animatable(0.3f) }
    LaunchedEffect(Unit) {
        scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
    }
    Box(
        Modifier.size(112.dp).graphicsLayer { scaleX = scale.value; scaleY = scale.value }
            .clip(CircleShape).background(FoundIt.colors.success),
        contentAlignment = Alignment.Center,
    ) { Icon(Icons.Rounded.Check, contentDescription = "Selesai", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(64.dp)) }
}
