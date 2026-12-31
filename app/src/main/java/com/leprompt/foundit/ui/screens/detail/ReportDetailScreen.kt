package com.leprompt.foundit.ui.screens.detail

import com.leprompt.foundit.data.model.CloseReason
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Upload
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.leprompt.foundit.data.model.Category
import com.leprompt.foundit.data.model.Claim
import com.leprompt.foundit.data.model.ClaimStatus
import com.leprompt.foundit.data.model.FoundReport
import com.leprompt.foundit.data.model.FoundStatus
import com.leprompt.foundit.data.model.Report
import com.leprompt.foundit.domain.ClaimRules
import com.leprompt.foundit.domain.toFullDate
import com.leprompt.foundit.domain.toRelativeTime
import com.leprompt.foundit.ui.components.CategoryTile
import com.leprompt.foundit.ui.components.ClaimCard
import com.leprompt.foundit.ui.components.EmptyState
import com.leprompt.foundit.ui.components.GroupedRow
import com.leprompt.foundit.ui.components.GroupedSection
import com.leprompt.foundit.ui.components.NavBar
import com.leprompt.foundit.ui.components.PhotoViewer
import com.leprompt.foundit.ui.components.Pill
import com.leprompt.foundit.ui.components.PrimaryButton
import com.leprompt.foundit.ui.components.ReportCard
import com.leprompt.foundit.ui.components.RowDivider
import com.leprompt.foundit.ui.components.StatusPill
import com.leprompt.foundit.ui.components.TintedButton
import com.leprompt.foundit.ui.components.icon
import com.leprompt.foundit.ui.components.typeColor
import com.leprompt.foundit.ui.theme.FoundIt
import com.leprompt.foundit.data.model.LostReport
import com.leprompt.foundit.ui.components.BottomActionBar
import com.leprompt.foundit.ui.components.ClaimSteps
import com.leprompt.foundit.domain.ClaimProgress
import androidx.compose.foundation.border

private val FLAG_REASONS = listOf("Spam atau iklan", "Informasi palsu", "Mengandung data pribadi", "Konten tidak pantas")
private const val LIMIT_FLAG_REASON = "Klaim saya ditolak ${ClaimRules.MAX_ATTEMPTS} kali"

@Composable
fun ReportDetailScreen(
    viewModel: ReportDetailViewModel,
    onBack: () -> Unit,
    onClaim: (Long) -> Unit,
    onFound: (Long) -> Unit,
    onEdit: (Long) -> Unit,
    onOpenReport: (Long) -> Unit,
    onChat: (Long) -> Unit,
    onHandover: (Long) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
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
        bottomBar = {
            val report = state.report
            when {
                report == null || state.isLoading -> Unit
                state.canSubmitClaim -> BottomAction("Ini milik saya", onClick = { onClaim(report.id) })
                state.canAnswerLost -> BottomAction("Saya menemukan barang ini", onClick = { onFound(report.id) })
            }
        },
        topBar = {
            NavBar(
                title = state.report?.type?.let { "Barang ${it.label.lowercase()}" } ?: "",
                onBack = onBack,
                actions = {
                    if (state.report != null && state.viewer != null) {
                        OptionsMenu(
                            state,
                            onEdit = { onEdit(viewModel.reportId) },
                            onFlag = { showFlagDialog = true },
                            onToggleHidden = viewModel::toggleHidden,
                            onClose = { confirmClose = true },
                        )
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
                if (report.photoUris.isNotEmpty()) PhotoPager(report.photoUris, report.category)
                TitleBlock(report, state.isOwner)

                report.details?.let { details ->
                    GroupedSection(header = "Deskripsi") {
                        Text(details, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(16.dp))
                    }
                }

                val storedAt = (report as? FoundReport)?.storedAt
                if (report is FoundReport && storedAt != null) {
                    StoredItemAction(report, storedAt, state.canHandOver, onHandOver = { showPickup = true })
                } else ClaimAction(
                    state, onChat = onChat, onHandover = onHandover,
                    onReportToAdmin = { viewModel.flag(LIMIT_FLAG_REASON) },
                )
                if (state.canAnswerLost) FoundThisInfo()

                state.pickup?.let { PickupSection(it) }

                // Pemilik barang hilang paling butuh melihat temuan yang cocok, jadi ditaruh sebelum rincian.
                if (report is LostReport) MatchesSection(state.matches, onOpenReport)

                InfoSection(report, isOwner = state.isOwner)

                if (state.isOwner && report is FoundReport && storedAt == null) {
                    IncomingClaims(
                        state.claims, onApprove = viewModel::approve, onReject = viewModel::reject,
                        onChat = onChat, onHandover = onHandover,
                    )
                }

                if (report !is LostReport) MatchesSection(state.matches, onOpenReport)
            }
        }
    }

    if (showFlagDialog) {
        FlagDialog(onSubmit = { showFlagDialog = false; viewModel.flag(it) }, onDismiss = { showFlagDialog = false })
    }

    if (showPickup) {
        PickupSheet(isSaving = state.isHandingOver, onSubmit = viewModel::handOver, onDismiss = { showPickup = false })
    }

    if (confirmClose) {
        CloseReportDialog(
            canMoveToPost = (state.report as? FoundReport)?.let { it.storedAt == null } == true,
            onSubmit = { confirmClose = false; viewModel.closeReport(it) },
            onDismiss = { confirmClose = false },
        )
    }
}

@Composable
private fun OptionsMenu(
    state: ReportDetailUiState,
    onEdit: () -> Unit,
    onFlag: () -> Unit,
    onToggleHidden: () -> Unit,
    onClose: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { menuOpen = true }) { Icon(Icons.Rounded.MoreHoriz, contentDescription = "Opsi lainnya") }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            if (state.canEdit) DropdownMenuItem(
                text = { Text("Edit laporan") },
                leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                onClick = { menuOpen = false; onEdit() },
            )
            if (!state.isOwner) DropdownMenuItem(
                text = { Text("Laporkan postingan") },
                leadingIcon = { Icon(Icons.Rounded.Flag, null) },
                onClick = { menuOpen = false; onFlag() },
            )
            if (state.isAdmin) DropdownMenuItem(
                text = { Text(if (state.report?.isHidden == true) "Tampilkan postingan" else "Sembunyikan postingan") },
                leadingIcon = { Icon(if (state.report?.isHidden == true) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff, null) },
                onClick = { menuOpen = false; onToggleHidden() },
            )
            if (state.isOwner && state.report?.isActive == true) DropdownMenuItem(
                text = { Text("Tutup laporan", color = FoundIt.colors.danger) },
                leadingIcon = { Icon(Icons.Rounded.Close, null, tint = FoundIt.colors.danger) },
                onClick = { menuOpen = false; onClose() },
            )
        }
    }
}

@Composable
private fun MatchesSection(matches: List<Report>, onOpenReport: (Long) -> Unit) {
    if (matches.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader("Mungkin cocok")
        matches.forEach { m ->
            ReportCard(m, onClick = { onOpenReport(m.id) }, modifier = Modifier.padding(horizontal = 16.dp))
        }
    }
}

@Composable
private fun InfoSection(report: Report, isOwner: Boolean) {
    val storedAt = (report as? FoundReport)?.storedAt
    GroupedSection(header = "Detail") {
        GroupedRow("Kategori", icon = report.category.icon, value = report.category.label)
        // Barang titipan selalu dilaporkan oleh posnya, dan nama pos sudah tampil di atas.
        if (storedAt == null) {
            RowDivider(60.dp)
            GroupedRow(
                "Dilaporkan oleh", icon = Icons.Rounded.Person,
                value = if (isOwner) "Kamu" else report.ownerName.substringBefore(" "),
            )
        }
        RowDivider(60.dp)
        GroupedRow("Diunggah", icon = Icons.Rounded.Upload, value = report.createdAt.toRelativeTime())
    }
}

@Composable
private fun IncomingClaims(
    claims: List<Claim>,
    onApprove: (Long) -> Unit,
    onReject: (Long, String) -> Unit,
    onChat: (Long) -> Unit,
    onHandover: (Long) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader("Klaim masuk")
        if (claims.isEmpty()) {
            Text(
                "Belum ada klaim. Kamu akan melihatnya di sini setelah seseorang menjawab pertanyaanmu.",
                style = MaterialTheme.typography.bodySmall, color = FoundIt.colors.secondaryLabel,
                modifier = Modifier.padding(horizontal = 32.dp),
            )
        }
        claims.forEach { claim ->
            ClaimCard(
                claim, asFinder = true, modifier = Modifier.padding(horizontal = 16.dp),
                onApprove = { onApprove(claim.id) },
                onReject = { reason -> onReject(claim.id, reason) },
                onChat = { onChat(claim.id) },
                onHandover = { onHandover(claim.id) },
            )
        }
    }
}

@Composable
private fun FlagDialog(onSubmit: (String) -> Unit, onDismiss: () -> Unit) {
    var selected by rememberSaveable { mutableStateOf(FLAG_REASONS.first()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Laporkan postingan") },
        text = {
            Column {
                FLAG_REASONS.forEach { reason ->
                    RadioRow(reason, selected = selected == reason, verticalPadding = 4.dp) { selected = reason }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSubmit(selected) }) { Text("Kirim") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
    )
}

@Composable
private fun CloseReportDialog(canMoveToPost: Boolean, onSubmit: (CloseReason) -> Unit, onDismiss: () -> Unit) {
    var reason by rememberSaveable { mutableStateOf(CloseReason.OTHER) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tutup laporan?") },
        text = {
            Column {
                Text("Laporan tidak akan tampil lagi di feed aktif.")
                if (canMoveToPost) {
                    Spacer(Modifier.height(12.dp))
                    CloseReason.entries.forEach { r ->
                        RadioRow(r.label, selected = reason == r, verticalPadding = 12.dp) { reason = r }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSubmit(reason) }) { Text("Tutup", color = FoundIt.colors.danger) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
    )
}

@Composable
private fun RadioRow(label: String, selected: Boolean, verticalPadding: Dp, onSelect: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().selectable(selected, role = Role.RadioButton, onClick = onSelect).padding(vertical = verticalPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.width(8.dp))
        Text(label)
    }
}

@Composable
private fun SectionHeader(text: String) = Text(
    text,
    style = MaterialTheme.typography.titleLarge,
    modifier = Modifier.padding(horizontal = 20.dp),
)

@Composable
private fun PhotoPager(photoUris: List<String>, category: Category) {
    val pager = rememberPagerState { photoUris.size }
    var openedPage by rememberSaveable { mutableStateOf<Int?>(null) }

    openedPage?.let { page ->
        PhotoViewer(photoUris, page, "Foto ${category.label}", onDismiss = { openedPage = null })
    }
    Box {
        HorizontalPager(pager, contentPadding = PaddingValues(horizontal = 16.dp), pageSpacing = 8.dp) { page ->
            AsyncImage(
                model = photoUris[page],
                contentDescription = "Foto ${category.label}, ${page + 1} dari ${photoUris.size}",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f)
                    .clip(RoundedCornerShape(22.dp))
                    .background(FoundIt.colors.fill)
                    .border(1.dp, FoundIt.colors.separator, RoundedCornerShape(22.dp))
                    .clickable(onClickLabel = "Perbesar foto", role = Role.Image) { openedPage = page },
            )
        }
        if (photoUris.size > 1) Text(
            "${pager.currentPage + 1}/${photoUris.size}",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 28.dp, bottom = 12.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.6f))
                .padding(horizontal = 10.dp, vertical = 4.dp)
                .clearAndSetSemantics {},
        )
    }
}

@Composable
private fun TitleBlock(report: Report, isOwner: Boolean) {
    Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        if (report.photoUris.isEmpty()) CategoryTile(report.category, 64.dp, accent = report.typeColor())
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                StatusPill(report)
                if (isOwner) Pill("Laporanmu", MaterialTheme.colorScheme.primary)
                if (report.isHidden) Pill("Disembunyikan", FoundIt.colors.secondaryLabel)
            }
            Text(report.title, style = MaterialTheme.typography.headlineSmall)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                MetaLine(Icons.Rounded.Place, report.building.label)
                MetaLine(Icons.Rounded.AccessTime, report.occurredAt.toFullDate())
            }
        }
    }
}

@Composable
private fun MetaLine(icon: ImageVector, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(icon, contentDescription = null, tint = FoundIt.colors.secondaryLabel, modifier = Modifier.padding(top = 2.dp).size(16.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = FoundIt.colors.secondaryLabel)
    }
}

@Composable
private fun ClaimAction(
    state: ReportDetailUiState,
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
            Text(if (attempt?.status?.isActive == true) "Klaim kamu" else "Verifikasi kepemilikan", style = MaterialTheme.typography.titleMedium)
        }
        val returned = report.status == FoundStatus.DIKEMBALIKAN
        attempt?.let { ClaimProgress.currentStep(it.status, isComplete = returned) }?.let { ClaimSteps(it) }
        when {
            attempt?.status == ClaimStatus.DISETUJUI -> {
                Text(
                    if (returned) "Barang ini sudah kembali kepadamu."
                    else "Klaimmu disetujui. Sepakati waktu serah terima lewat chat, sebaiknya di pos satpam.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TintedButton("Buka chat", onClick = { onChat(attempt.claimId) }, modifier = Modifier.weight(1f))
                    TintedButton(if (returned) "Lihat bukti" else "Serah terima", onClick = { onHandover(attempt.claimId) }, color = FoundIt.colors.success, modifier = Modifier.weight(1f))
                }
            }
            attempt?.status == ClaimStatus.MENUNGGU ->
                Text("Penemu sedang mengecek jawabanmu. Kamu dikabari setelah ada hasilnya.", style = MaterialTheme.typography.bodyMedium)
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

@Composable
private fun FoundThisInfo() {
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
    }
}

@Composable
private fun BottomAction(text: String, onClick: () -> Unit) = BottomActionBar { PrimaryButton(text, onClick = onClick) }
