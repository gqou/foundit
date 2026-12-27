package com.leprompt.foundit.ui.screens.moderation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leprompt.foundit.ui.components.Avatar
import com.leprompt.foundit.ui.components.EmptyState
import com.leprompt.foundit.ui.components.GroupedRow
import com.leprompt.foundit.ui.components.GroupedSection
import com.leprompt.foundit.ui.components.NavBar
import com.leprompt.foundit.ui.components.Pill
import com.leprompt.foundit.ui.components.ReportCard
import com.leprompt.foundit.ui.components.RowDivider
import com.leprompt.foundit.ui.components.TintedButton
import com.leprompt.foundit.ui.theme.FoundIt

@Composable
fun ModerationScreen(viewModel: ModerationViewModel, onBack: () -> Unit, onOpenReport: (Long) -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(state.message) { state.message?.let { snackbar.showSnackbar(it); viewModel.messageShown() } }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = { NavBar("Moderasi", onBack = onBack) },
    ) { inner ->
        if (!state.isLoading && !state.isAdmin) {
            EmptyState(Icons.Rounded.Lock, "Khusus admin", "Halaman ini hanya bisa dibuka oleh admin.", Modifier.padding(inner))
            return@Scaffold
        }
        LazyColumn(
            Modifier.fillMaxSize().padding(inner),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(
                    "Dilaporkan pengguna",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
            }
            if (state.flagged.isEmpty()) item {
                EmptyState(Icons.Rounded.VerifiedUser, "Semua aman", "Belum ada postingan yang dilaporkan.")
            }
            items(state.flagged, key = { it.report.id }) { item ->
                Column(
                    Modifier.padding(horizontal = 16.dp).animateItem()
                        .clip(RoundedCornerShape(20.dp)).background(FoundIt.colors.fill).padding(4.dp),
                ) {
                    ReportCard(item.report, onClick = { onOpenReport(item.report.id) })
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Pill("${item.flagCount} laporan", FoundIt.colors.danger)
                            Spacer(Modifier.width(8.dp))
                            if (item.report.isHidden) Pill("Disembunyikan", FoundIt.colors.secondaryLabel)
                        }
                        Text(item.reasons.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = FoundIt.colors.secondaryLabel)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            TintedButton("Abaikan", onClick = { viewModel.dismiss(item) }, color = FoundIt.colors.secondaryLabel, modifier = Modifier.weight(1f))
                            TintedButton(
                                if (item.report.isHidden) "Tampilkan" else "Sembunyikan",
                                onClick = { viewModel.toggleHidden(item) },
                                color = FoundIt.colors.danger, modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
            item { Spacer(Modifier.fillMaxWidth()) }
            item {
                GroupedSection(header = "Pengguna", footer = "Akun yang diblokir tidak bisa masuk atau mengklaim barang.") {
                    state.users.forEachIndexed { i, u ->
                        if (i > 0) RowDivider(68.dp)
                        Row(Modifier.padding(start = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Avatar(u.initials, 36.dp, if (u.isBlocked) FoundIt.colors.secondaryLabel else MaterialTheme.colorScheme.primary)
                            GroupedRow(
                                title = u.name,
                                subtitle = if (u.isBlocked) "Diblokir" else u.email,
                                trailing = {
                                    if (!u.isAdmin) TintedButton(
                                        if (u.isBlocked) "Buka" else "Blokir",
                                        onClick = { viewModel.toggleBlocked(u) },
                                        color = if (u.isBlocked) MaterialTheme.colorScheme.primary else FoundIt.colors.danger,
                                    )
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
