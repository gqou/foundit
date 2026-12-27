package com.leprompt.foundit.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.leprompt.foundit.data.model.Claim
import com.leprompt.foundit.data.model.ClaimStatus
import com.leprompt.foundit.domain.toRelativeTime
import com.leprompt.foundit.ui.theme.FoundIt

/**
 * Kartu klaim. Untuk penemu: tampilkan jawaban + tombol Benar/Tidak.
 * Untuk pengklaim: status, jawabannya sendiri, dan alasan jika ditolak.
 */
@Composable
fun ClaimCard(
    claim: Claim,
    asFinder: Boolean,
    modifier: Modifier = Modifier,
    onOpenReport: (() -> Unit)? = null,
    onApprove: (() -> Unit)? = null,
    onReject: ((reason: String) -> Unit)? = null,
    onChat: (() -> Unit)? = null,
    onHandover: (() -> Unit)? = null,
) {
    var askReason by rememberSaveable(claim.id) { mutableStateOf(false) }
    if (askReason && onReject != null) {
        RejectDialog(onDismiss = { askReason = false }, onConfirm = { askReason = false; onReject(it) })
    }

    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .then(if (onOpenReport != null) Modifier.clickable(role = Role.Button, onClick = onOpenReport) else Modifier)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CategoryTile(claim.reportCategory, 44.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(claim.reportTitle, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    if (asFinder) "Diklaim ${claim.claimantName} · ${claim.createdAt.toRelativeTime()}"
                    else "Klaim kamu · ${claim.createdAt.toRelativeTime()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = FoundIt.colors.secondaryLabel,
                )
            }
            val done = claim.handover?.isComplete == true
            Pill(if (done) "Selesai" else claim.status.label, if (done) FoundIt.colors.success else claim.status.color())
        }

        val answers = claim.answers
        if (answers != null) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(FoundIt.colors.fill).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                claim.questions.forEachIndexed { i, q ->
                    Column {
                        Text(q, style = MaterialTheme.typography.bodySmall, color = FoundIt.colors.secondaryLabel)
                        Text(answers.getOrNull(i).orEmpty().ifBlank { "—" }, style = MaterialTheme.typography.bodyLarge)
                    }
                }
                if (asFinder && claim.status == ClaimStatus.MENUNGGU) Text(
                    "Cek barangnya. Apakah jawaban ini benar?",
                    style = MaterialTheme.typography.labelSmall,
                    color = FoundIt.colors.secondaryLabel,
                )
            }
        }

        when {
            claim.status == ClaimStatus.MENUNGGU && asFinder && onApprove != null && onReject != null ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TintedButton("Tidak", onClick = { askReason = true }, color = FoundIt.colors.danger, modifier = Modifier.weight(1f))
                    TintedButton("Benar", onClick = onApprove, color = FoundIt.colors.success, modifier = Modifier.weight(1f))
                }
            claim.status == ClaimStatus.MENUNGGU && !asFinder ->
                Text(
                    "Menunggu penemu mengecek jawabanmu.",
                    style = MaterialTheme.typography.bodySmall, color = FoundIt.colors.secondaryLabel,
                )
            claim.status == ClaimStatus.DISETUJUI ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    onChat?.let { TintedButton("Chat", onClick = it, icon = Icons.AutoMirrored.Rounded.Chat, modifier = Modifier.weight(1f)) }
                    onHandover?.let {
                        TintedButton(
                            if (claim.handover?.isComplete == true) "Lihat bukti" else "Serah terima",
                            onClick = it, icon = Icons.Rounded.CheckCircle, color = FoundIt.colors.success,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            claim.status == ClaimStatus.DITOLAK ->
                Text(
                    "Ditolak: ${claim.rejectReason ?: "tanpa alasan"}",
                    style = MaterialTheme.typography.bodySmall, color = FoundIt.colors.secondaryLabel,
                )
        }
    }
}

@Composable
private fun RejectDialog(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var reason by rememberSaveable { mutableStateOf("Jawaban tidak sesuai dengan barangnya.") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tolak klaim?") },
        text = {
            OutlinedTextField(
                value = reason,
                onValueChange = { reason = it.take(120) },
                label = { Text("Alasan singkat") },
                supportingText = { Text("Pengklaim bisa membacanya. Jangan tulis jawaban yang benar.") },
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(reason) }, enabled = reason.isNotBlank()) {
                Text("Tolak", color = FoundIt.colors.danger)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
    )
}
