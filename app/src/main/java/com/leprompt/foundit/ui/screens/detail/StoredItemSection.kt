package com.leprompt.foundit.ui.screens.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalPolice
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.leprompt.foundit.data.model.Building
import com.leprompt.foundit.data.model.FoundReport
import com.leprompt.foundit.data.model.FoundStatus
import com.leprompt.foundit.data.model.Pickup
import com.leprompt.foundit.data.model.PickupForm
import com.leprompt.foundit.domain.toFullDate
import com.leprompt.foundit.ui.components.FormTextField
import com.leprompt.foundit.ui.components.GroupedRow
import com.leprompt.foundit.ui.components.GroupedSection
import com.leprompt.foundit.ui.components.PrimaryButton
import com.leprompt.foundit.ui.components.RowDivider
import com.leprompt.foundit.ui.theme.FoundIt

/** Pengganti kartu klaim untuk barang titipan: tempat ambil, atau tombol serahkan untuk petugas pos itu. */
@Composable
internal fun StoredItemAction(report: FoundReport, post: Building, canHandOver: Boolean, onHandOver: () -> Unit) {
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
            Icon(Icons.Rounded.LocalPolice, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                if (report.status == FoundStatus.DITEMUKAN && !canHandOver) "Ambil di ${post.label}" else "Dititipkan di ${post.label}",
                style = MaterialTheme.typography.titleMedium,
            )
        }
        when (report.status) {
            FoundStatus.DIKEMBALIKAN ->
                Text("Barang ini sudah diserahkan ke pemiliknya.", style = MaterialTheme.typography.bodyMedium, color = FoundIt.colors.success)
            FoundStatus.DITUTUP ->
                Text("Laporan ini sudah ditutup.", style = MaterialTheme.typography.bodyMedium, color = FoundIt.colors.secondaryLabel)
            FoundStatus.DITEMUKAN, FoundStatus.DALAM_KLAIM -> if (canHandOver) {
                Text(
                    "Tanyakan ini ke orang yang mengambil, lalu cocokkan dengan barangnya:",
                    style = MaterialTheme.typography.bodyMedium, color = FoundIt.colors.secondaryLabel,
                )
                report.questions.forEach { Text("• $it", style = MaterialTheme.typography.bodyLarge) }
                Text(
                    "Kalau jawabannya tidak cocok, barang tetap di pos.",
                    style = MaterialTheme.typography.bodySmall, color = FoundIt.colors.secondaryLabel,
                )
                PrimaryButton("Serahkan barang", onClick = onHandOver)
            } else Text(
                "Kalau ini milikmu, datang ke pos dan sebutkan ciri-cirinya. Petugas akan mencocokkannya langsung. Bawa kartu identitas.",
                style = MaterialTheme.typography.bodyMedium, color = FoundIt.colors.secondaryLabel,
            )
        }
    }
}

/** Catatan penyerahan, hanya terlihat oleh pos yang menyerahkan dan Admin. */
@Composable
internal fun PickupSection(pickup: Pickup) {
    GroupedSection(header = "Penyerahan", footer = "Hanya terlihat oleh petugas pos ini dan Admin. Identitas pengambil dihapus setelah 90 hari.") {
        GroupedRow("Pengambil", value = pickup.receiverName ?: "Sudah dihapus")
        RowDivider()
        GroupedRow("NIM/NIP", value = pickup.receiverIdNumber ?: "Sudah dihapus")
        RowDivider()
        GroupedRow("Satpam", value = pickup.officerName)
        RowDivider()
        GroupedRow("Waktu", subtitle = pickup.pickedUpAt.toFullDate())
    }
}

/** Formulir penyerahan. Waktu dicatat otomatis saat disimpan. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PickupSheet(isSaving: Boolean, onSubmit: (PickupForm) -> Unit, onDismiss: () -> Unit) {
    var receiver by rememberSaveable { mutableStateOf("") }
    var idNumber by rememberSaveable { mutableStateOf("") }
    var officer by rememberSaveable { mutableStateOf("") }
    val form = PickupForm(receiver, idNumber, officer)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).imePadding().navigationBarsPadding().padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Text("Serahkan barang", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 24.dp))
            val names = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
            GroupedSection(header = "Pengambil", footer = "Cocokkan dengan kartu identitasnya.") {
                FormTextField(receiver, { receiver = it.take(80) }, placeholder = "Nama pengambil", keyboardOptions = names)
                RowDivider()
                FormTextField(idNumber, { idNumber = it.take(30) }, placeholder = "NIM/NIP")
            }
            GroupedSection(header = "Petugas", footer = "Waktu penyerahan dicatat otomatis.") {
                FormTextField(officer, { officer = it.take(80) }, placeholder = "Nama satpam yang bertugas", keyboardOptions = names)
            }
            PrimaryButton(
                "Simpan penyerahan", onClick = { onSubmit(form) }, enabled = form.isComplete, loading = isSaving,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
    }
}
