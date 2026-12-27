package com.leprompt.foundit.ui.screens.detail

import com.leprompt.foundit.data.model.CloseReason
import androidx.compose.material.icons.rounded.LocalPolice
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.leprompt.foundit.data.model.ClaimStatus
import com.leprompt.foundit.data.model.FoundReport
import com.leprompt.foundit.data.model.FoundStatus
import com.leprompt.foundit.data.model.LostReport
import com.leprompt.foundit.data.model.Report
import com.leprompt.foundit.domain.ClaimRules
import com.leprompt.foundit.domain.toFullDate
import com.leprompt.foundit.domain.toRelativeTime
import com.leprompt.foundit.ui.components.ClaimCard
import com.leprompt.foundit.ui.components.EmptyState
import com.leprompt.foundit.ui.components.GroupedRow
import com.leprompt.foundit.ui.components.GroupedSection
import com.leprompt.foundit.ui.components.NavBar
import com.leprompt.foundit.ui.components.Pill
import com.leprompt.foundit.ui.components.PrimaryButton
import com.leprompt.foundit.ui.components.ReportCard
import com.leprompt.foundit.ui.components.RowDivider
import com.leprompt.foundit.ui.components.StatusPill
import com.leprompt.foundit.ui.components.TintedButton
import com.leprompt.foundit.ui.components.icon
import com.leprompt.foundit.ui.theme.FoundIt

private val FLAG_REASONS = listOf("Spam atau iklan", "Informasi palsu", "Mengandung data pribadi", "Konten tidak pantas")
private const val LIMIT_FLAG_REASON = "Klaim saya ditolak ${ClaimRules.MAX_ATTEMPTS} kali"

@Composable
fun ReportDetailScreen(
    viewModel: ReportDetailViewModel,
    onBack: () -> Unit,
    onClaim: (Long) -> Unit,
    onFound: (Long) -> Unit,
    onOpenReport: (Long) -> Unit,
    onChat: (Long) -> Unit,
    onHandover: (Long) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var menuOpen by remember { mutableStateOf(false) }
    var showFlagDialog by rememberSaveable { mutableStateOf(false) }
    var confirmClose by rememberSaveable { mutableStateOf(false) }
    var showPickup by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(state.pickup) { if (state.pickup != null) showPickup = false }

    LaunchedEffect(state.message) {
        state.message?.let { snackbar.showSnackbar(it); viewModel.messageShown() }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            NavBar(
                title = state.report?.type?.let { "Barang ${it.label.lowercase()}" } ?: "",
                onBack = onBack,
                actions = {
                    if (state.report != null && state.viewer != null) {
                        Box {
                            IconButton(onClick = { menuOpen = true }) { Icon(Icons.Rounded.MoreHoriz, contentDescription = "Opsi lainnya") }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                if (!state.isOwner) DropdownMenuItem(
                                    text = { Text("Laporkan postingan") },
                                    leadingIcon = { Icon(Icons.Rounded.Flag, null) },
                                    onClick = { menuOpen = false; showFlagDialog = true },
                                )
                                if (state.isAdmin) DropdownMenuItem(
                                    text = { Text(if (state.report?.isHidden == true) "Tampilkan postingan" else "Sembunyikan postingan") },
                                    leadingIcon = { Icon(if (state.report?.isHidden == true) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff, null) },
                                    onClick = { menuOpen = false; viewModel.toggleHidden() },
                                )
                                if (state.isOwner && state.report?.isActive == true) DropdownMenuItem(
                                    text = { Text("Tutup laporan", color = FoundIt.colors.danger) },
                                    onClick = { menuOpen = false; confirmClose = true },
                                )
                            }
                        }
                    }
                },
            )
        },
    ) { inner ->
        val report = state.report
        when {
            state.isLoading -> Box(Modifier.fillMaxSize().padding(inner), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            report == null -> EmptyState(
                icon = Icons.Rounded.SearchOff,
                title = "Laporan tidak tersedia",
                message = "Laporan ini mungkin sudah dihapus atau disembunyikan.",
                modifier = Modifier.padding(inner),
            )
            else -> Column(
                Modifier.fillMaxSize().padding(inner).verticalScroll(rememberScrollState()).padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp),
            ) {
                Hero(report)
                TitleBlock(report, state.isOwner)
                val storedAt = (report as? FoundReport)?.storedAt
                if (report is FoundReport && storedAt != null) {
                    StoredItemAction(report, storedAt, state.canHandOver, onHandOver = { showPickup = true })
                } else ClaimAction(
                    state, onClaim = { onClaim(report.id) }, onChat = onChat, onHandover = onHandover,
                    onReportToAdmin = { viewModel.flag(LIMIT_FLAG_REASON) },
                )
                if (report is LostReport && report.isActive && state.viewer != null && !state.isOwner && !state.isAdmin) {
                    FoundThisAction(onFound = { onFound(report.id) })
                }

                state.pickup?.let { PickupSection(it) }

                GroupedSection(header = "Detail") {
                    GroupedRow("Kategori", icon = report.category.icon, value = report.category.label)
                    RowDivider(60.dp)
                    GroupedRow("Lokasi", icon = Icons.Rounded.Place, value = report.building.label)
                    if (storedAt != null) {
                        RowDivider(60.dp)
                        GroupedRow("Dititipkan di", icon = Icons.Rounded.LocalPolice, value = storedAt.label)
                    }
                    RowDivider(60.dp)
                    GroupedRow(
                        if (report is FoundReport) "Ditemukan" else "Hilang sejak",
                        icon = Icons.Rounded.AccessTime,
                        subtitle = report.occurredAt.toFullDate(),
                    )
                    RowDivider(60.dp)
                    GroupedRow(
                        "Dilaporkan oleh", icon = Icons.Rounded.Person,
                        value = when {
                            state.isOwner -> "Kamu"
                            storedAt != null -> report.ownerName
                            else -> report.ownerName.substringBefore(" ")
                        },
                    )
                }

                GroupedSection(header = "Deskripsi") {
                    Text(report.description, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(16.dp))
                }

                if (state.isOwner && report is FoundReport && storedAt == null) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader("Klaim masuk")
                        if (state.claims.isEmpty()) {
                            Text(
                                "Belum ada klaim. Kamu akan melihatnya di sini setelah seseorang menjawab pertanyaanmu.",
                                style = MaterialTheme.typography.bodySmall, color = FoundIt.colors.secondaryLabel,
                                modifier = Modifier.padding(horizontal = 32.dp),
                            )
                        }
                        state.claims.forEach { claim ->
                            ClaimCard(
                                claim, asFinder = true, modifier = Modifier.padding(horizontal = 16.dp),
                                onApprove = { viewModel.approve(claim.id) },
                                onReject = { reason -> viewModel.reject(claim.id, reason) },
                                onChat = { onChat(claim.id) },
                                onHandover = { onHandover(claim.id) },
                            )
                        }
                    }
                }

                if (state.matches.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader("Mungkin cocok")
                        state.matches.forEach { m ->
                            ReportCard(m, onClick = { onOpenReport(m.id) }, modifier = Modifier.padding(horizontal = 16.dp))
                        }
                    }
                }

                Text(
                    "Diunggah ${report.createdAt.toRelativeTime()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = FoundIt.colors.secondaryLabel,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
    }

    if (showFlagDialog) {
        var selected by rememberSaveable { mutableStateOf(FLAG_REASONS.first()) }
        AlertDialog(
            onDismissRequest = { showFlagDialog = false },
            title = { Text("Laporkan postingan") },
            text = {
                Column {
                    FLAG_REASONS.forEach { reason ->
                        Row(
                            Modifier.fillMaxWidth().selectable(selected == reason, role = Role.RadioButton) { selected = reason }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = selected == reason, onClick = null)
                            Spacer(Modifier.width(8.dp))
                            Text(reason)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showFlagDialog = false; viewModel.flag(selected) }) { Text("Kirim") } },
            dismissButton = { TextButton(onClick = { showFlagDialog = false }) { Text("Batal") } },
        )
    }

    if (showPickup) {
        PickupSheet(isSaving = state.isHandingOver, onSubmit = viewModel::handOver, onDismiss = { showPickup = false })
    }

    if (confirmClose) {
        val canMoveToPost = (state.report as? FoundReport)?.storedAt == null && state.report is FoundReport
        var reason by rememberSaveable { mutableStateOf(CloseReason.OTHER) }
        AlertDialog(
            onDismissRequest = { confirmClose = false },
            title = { Text("Tutup laporan?") },
            text = {
                Column {
                    Text("Laporan tidak akan tampil lagi di feed aktif.")
                    if (canMoveToPost) {
                        Spacer(Modifier.height(12.dp))
                        CloseReason.entries.forEach { r ->
                            Row(
                                Modifier.fillMaxWidth().selectable(reason == r, role = Role.RadioButton) { reason = r }
                                    .padding(vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(selected = reason == r, onClick = null)
                                Spacer(Modifier.width(8.dp))
                                Text(r.label)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { confirmClose = false; viewModel.closeReport(reason) }) { Text("Tutup", color = FoundIt.colors.danger) }
            },
            dismissButton = { TextButton(onClick = { confirmClose = false }) { Text("Batal") } },
        )
    }
}

@Composable
private fun SectionHeader(text: String) = Text(
    text,
    style = MaterialTheme.typography.titleLarge,
    modifier = Modifier.padding(horizontal = 20.dp),
)

@Composable
private fun Hero(report: Report) {
    val shape = RoundedCornerShape(22.dp)
    val photo = report.photoUri
    Box(
        Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .aspectRatio(16f / 10f)
            .clip(shape)
            .background(FoundIt.colors.fill),
        contentAlignment = Alignment.Center,
    ) {
        if (photo != null) {
            AsyncImage(
                model = photo, contentDescription = "Foto ${report.category.label}",
                contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(report.category.icon, contentDescription = report.category.label, tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f), modifier = Modifier.size(72.dp))
        }
        if (report.isHidden) {
            Pill("Disembunyikan", FoundIt.colors.secondaryLabel, Modifier.align(Alignment.TopStart).padding(12.dp), filled = true)
        }
    }
}

@Composable
private fun TitleBlock(report: Report, isOwner: Boolean) {
    Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            StatusPill(report)
            if (isOwner) Pill("Laporanmu", MaterialTheme.colorScheme.primary)
        }
        Text(report.title, style = MaterialTheme.typography.headlineMedium)
    }
}

/** Kartu aksi klaim untuk barang temuan milik orang lain. */
@Composable
private fun ClaimAction(
    state: ReportDetailUiState,
    onClaim: () -> Unit,
    onChat: (Long) -> Unit,
    onHandover: (Long) -> Unit,
    onReportToAdmin: () -> Unit,
) {
    val report = state.report as? FoundReport ?: return
    if (state.isOwner || state.isAdmin || state.viewer?.isOfficer == true) return
    val attempt = state.myAttempt

    Column(
        Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("Verifikasi kepemilikan", style = MaterialTheme.typography.titleMedium)
        }
        when {
            attempt?.status == ClaimStatus.DISETUJUI -> {
                Text("Klaimmu disetujui. Sepakati waktu serah terima lewat chat, sebaiknya di pos satpam.", style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TintedButton("Buka chat", onClick = { onChat(attempt.claimId) }, modifier = Modifier.weight(1f))
                    TintedButton("Serah terima", onClick = { onHandover(attempt.claimId) }, color = FoundIt.colors.success, modifier = Modifier.weight(1f))
                }
            }
            attempt?.status == ClaimStatus.MENUNGGU ->
                Text("Jawabanmu terkirim. Menunggu penemu mengeceknya.", style = MaterialTheme.typography.bodyMedium, color = FoundIt.colors.warning)
            report.status == FoundStatus.DIKEMBALIKAN ->
                Text("Barang ini sudah kembali ke pemiliknya.", style = MaterialTheme.typography.bodyMedium, color = FoundIt.colors.success)
            report.status == FoundStatus.DALAM_KLAIM ->
                Text("Barang sedang diklaim orang lain. Coba cek lagi nanti.", style = MaterialTheme.typography.bodyMedium, color = FoundIt.colors.secondaryLabel)
            report.isClaimable && attempt != null && attempt.attemptsLeft <= 0 -> {
                RejectReason(attempt.rejectReason)
                Text(
                    "Batas ${ClaimRules.MAX_ATTEMPTS} pengajuan sudah habis. Jika barang ini memang milikmu, minta Admin memeriksanya.",
                    style = MaterialTheme.typography.bodyMedium, color = FoundIt.colors.secondaryLabel,
                )
                TintedButton("Lapor ke Admin", onClick = onReportToAdmin, modifier = Modifier.fillMaxWidth())
            }
            report.isClaimable -> {
                RejectReason(attempt?.rejectReason)
                val left = attempt?.attemptsLeft ?: ClaimRules.MAX_ATTEMPTS
                Text(
                    "Jawab ${report.questions.size} pertanyaan, lalu penemu mengecek jawabanmu. Sisa pengajuan: $left dari ${ClaimRules.MAX_ATTEMPTS}.",
                    style = MaterialTheme.typography.bodyMedium, color = FoundIt.colors.secondaryLabel,
                )
                Spacer(Modifier.height(2.dp))
                PrimaryButton("Ini milik saya", onClick = onClaim)
            }
            else -> Text("Laporan ini sudah ditutup.", style = MaterialTheme.typography.bodyMedium, color = FoundIt.colors.secondaryLabel)
        }
    }
}

@Composable
private fun RejectReason(reason: String?) {
    if (reason != null) Text(
        "Klaim sebelumnya ditolak: $reason",
        style = MaterialTheme.typography.bodyMedium, color = FoundIt.colors.danger,
    )
}

/** Tombol di laporan hilang orang lain. Hasilnya laporan temuan yang terhubung ke pemiliknya. */
@Composable
private fun FoundThisAction(onFound: () -> Unit) {
    Column(
        Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Kamu menemukannya?", style = MaterialTheme.typography.titleMedium)
        Text(
            "Buat laporan temuan supaya pemiliknya langsung dikabari. Kamu tetap bisa mengecek kepemilikannya sebelum menyerahkan barang.",
            style = MaterialTheme.typography.bodyMedium, color = FoundIt.colors.secondaryLabel,
        )
        PrimaryButton("Saya menemukan barang ini", onClick = onFound)
    }
}
