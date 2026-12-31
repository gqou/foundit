package com.leprompt.foundit.ui.screens.create

import androidx.compose.material.icons.rounded.LocalPolice
import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.RemoveCircle
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.leprompt.foundit.FoundItApplication
import com.leprompt.foundit.data.model.Building
import com.leprompt.foundit.data.model.Category
import com.leprompt.foundit.data.model.ReportDraft
import com.leprompt.foundit.data.model.ReportType
import com.leprompt.foundit.domain.toClock
import com.leprompt.foundit.domain.toShortDate
import com.leprompt.foundit.ui.components.EmptyState
import com.leprompt.foundit.ui.components.FormTextField
import com.leprompt.foundit.ui.components.GroupedRow
import com.leprompt.foundit.ui.components.GroupedSection
import com.leprompt.foundit.ui.components.NavBar
import com.leprompt.foundit.ui.components.PrimaryButton
import com.leprompt.foundit.ui.components.RowDivider
import com.leprompt.foundit.ui.components.SegmentedControl
import com.leprompt.foundit.ui.components.TintedButton
import com.leprompt.foundit.ui.screens.feed.CategoryChip
import com.leprompt.foundit.ui.theme.FoundIt
import java.util.Calendar
import com.leprompt.foundit.ui.components.BottomActionBar
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.border

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateReportScreen(
    viewModel: CreateReportViewModel,
    onClose: () -> Unit,
    onSaved: (Long) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showBuildingSheet by rememberSaveable { mutableStateOf(false) }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var showTimePicker by rememberSaveable { mutableStateOf(false) }

    val requesters = remember { RequiredField.entries.associateWith { BringIntoViewRequester() } }
    LaunchedEffect(state.incompleteSubmits) {
        if (state.incompleteSubmits > 0) state.missingFields.firstOrNull()?.let { requesters.getValue(it).bringIntoView() }
    }

    LaunchedEffect(state.savedReportId) {
        state.savedReportId?.let { id ->
            viewModel.onSavedHandled()
            onSaved(id)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            NavBar(
                title = if (state.isEditing) "Edit Laporan" else "Laporan Baru",
                onBack = onClose,
                isModal = true,
            )
        },
        bottomBar = { if (!state.isLoading && !state.isUnavailable) SubmitBar(state, onSubmit = viewModel::submit) },
    ) { inner ->
        if (state.isLoading) Box(Modifier.fillMaxSize().padding(inner), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        else if (state.isUnavailable) EmptyState(
            icon = Icons.Rounded.SearchOff,
            title = "Laporan tidak tersedia",
            message = "Laporan ini mungkin sudah dihapus.",
            modifier = Modifier.padding(inner),
        )
        else Column(
            Modifier
                .fillMaxSize()
                .padding(inner)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            val answeredLost = state.answeredLost
            state.storedAt?.let { post ->
                GroupedSection(footer = "Terisi otomatis dari akun pos ini. Pemilik mengambil barangnya langsung di pos.") {
                    GroupedRow(title = "Dititipkan di", icon = Icons.Rounded.LocalPolice, value = post.label)
                }
            }
            if (answeredLost == null && state.storedAt == null && !state.isEditing) {
                SegmentedControl(
                    options = listOf("Saya kehilangan", "Saya menemukan"),
                    selectedIndex = state.type.ordinal,
                    onSelect = { viewModel.onTypeChange(ReportType.entries[it]) },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            } else if (answeredLost != null) {
                GroupedSection(
                    header = "Barang yang kamu temukan",
                    footer = "Pemiliknya dikabari setelah laporan ini terkirim, walaupun lokasinya berbeda.",
                ) {
                    GroupedRow(title = answeredLost.title, subtitle = "Dilaporkan hilang oleh ${answeredLost.ownerName.substringBefore(" ")}")
                }
            }

            PhotoSection(
                type = state.type,
                photoUris = state.photoUris,
                importing = state.isImportingPhoto,
                onCamera = viewModel::onCameraPhoto,
                onGallery = viewModel::onGalleryPhotos,
                onRemove = viewModel::removePhoto,
            )

            GroupedSection(
                modifier = Modifier.bringIntoViewRequester(requesters.getValue(RequiredField.NAME)),
                header = "Barang",
                error = "Tulis nama barangnya dulu.".takeIf { state.needsAttention(RequiredField.NAME) },
                footer = if (state.type == ReportType.FOUND) "Tulis ciri umum saja. Ciri khusus jangan ditulis di sini, karena itu yang ditanyakan ke pemilik."
                else "Semakin jelas ciri-cirinya, semakin mudah dicocokkan.",
            ) {
                FormTextField(
                    value = state.description,
                    onValueChange = viewModel::onDescriptionChange,
                    placeholder = if (state.type == ReportType.LOST) "Contoh: Dompet kulit cokelat. Hilang setelah kelas."
                    else "Contoh: Dompet cokelat. Ditemukan di bangku lab.",
                    singleLine = false,
                    minLines = 3,
                )
            }

            Column(Modifier.bringIntoViewRequester(requesters.getValue(RequiredField.CATEGORY))) {
                SectionLabel("Kategori")
                FlowRow(
                    Modifier.padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Category.entries.forEach { c ->
                        CategoryChip(c, selected = state.category == c, onClick = { viewModel.onCategoryChange(c) })
                    }
                }
                if (state.needsAttention(RequiredField.CATEGORY)) Text(
                    "Pilih satu kategori.",
                    style = MaterialTheme.typography.bodySmall, color = FoundIt.colors.danger,
                    modifier = Modifier.padding(start = 20.dp, top = 8.dp),
                )
            }

            GroupedSection(
                modifier = Modifier.bringIntoViewRequester(requesters.getValue(RequiredField.LOCATION)),
                header = "Lokasi & waktu",
                error = "Pilih lokasinya dulu.".takeIf { state.needsAttention(RequiredField.LOCATION) },
            ) {
                GroupedRow(
                    title = if (state.storedAt != null) "Ditemukan di" else "Lokasi",
                    icon = Icons.Rounded.LocationOn,
                    value = state.building?.label ?: "Pilih",
                    showChevron = true,
                    onClick = { showBuildingSheet = true },
                )
                RowDivider(60.dp)
                GroupedRow(
                    title = "Tanggal",
                    icon = Icons.Rounded.CalendarMonth,
                    value = state.occurredAt.toShortDate(),
                    showChevron = true,
                    onClick = { showDatePicker = true },
                )
                RowDivider(60.dp)
                GroupedRow(
                    title = "Perkiraan jam",
                    icon = Icons.Rounded.AccessTime,
                    value = state.occurredAt.toClock(),
                    showChevron = true,
                    onClick = { showTimePicker = true },
                )
            }

            AnimatedVisibility(
                visible = state.type == ReportType.FOUND,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                QuestionsSection(state, viewModel)
            }
        }
    }

    if (showBuildingSheet) {
        BuildingSheet(
            selected = state.building,
            onPick = { viewModel.onBuildingChange(it); showBuildingSheet = false },
            onDismiss = { showBuildingSheet = false },
        )
    }

    if (showDatePicker) {
        OccurredDateDialog(state.occurredAt, onPick = viewModel::onOccurredAtChange, onDismiss = { showDatePicker = false })
    }

    if (showTimePicker) {
        OccurredTimeDialog(state.occurredAt, onPick = viewModel::onOccurredAtChange, onDismiss = { showTimePicker = false })
    }
}

@Composable
private fun SubmitBar(state: CreateReportUiState, onSubmit: () -> Unit) = BottomActionBar {
    val missing = state.missingFields.takeIf { it.isNotEmpty() }?.joinToString(", ") { it.label }
    (state.error ?: missing?.let { "Belum diisi: $it" })?.let {
        Text(
            it,
            style = MaterialTheme.typography.bodySmall,
            color = if (state.error != null || state.incompleteSubmits > 0) FoundIt.colors.danger else FoundIt.colors.secondaryLabel,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
        )
    }
    PrimaryButton(
        text = if (state.isEditing) "Simpan perubahan" else "Kirim laporan",
        onClick = onSubmit,
        enabled = !state.isImportingPhoto,
        loading = state.isSaving,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OccurredDateDialog(occurredAt: Long, onPick: (Long) -> Unit, onDismiss: () -> Unit) {
    val now = remember { System.currentTimeMillis() }
    val pickerState = rememberDatePickerState(
        initialSelectedDateMillis = occurredAt,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= now
        },
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                pickerState.selectedDateMillis?.let { picked -> onPick(mergeDate(occurredAt, picked)) }
                onDismiss()
            }) { Text("Selesai") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
    ) { DatePicker(state = pickerState, showModeToggle = false) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OccurredTimeDialog(occurredAt: Long, onPick: (Long) -> Unit, onDismiss: () -> Unit) {
    val cal = remember(occurredAt) { Calendar.getInstance().apply { timeInMillis = occurredAt } }
    val timeState = rememberTimePickerState(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                cal.set(Calendar.HOUR_OF_DAY, timeState.hour)
                cal.set(Calendar.MINUTE, timeState.minute)
                onPick(cal.timeInMillis)
                onDismiss()
            }) { Text("Selesai") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
        text = { TimePicker(state = timeState) },
    )
}

private fun mergeDate(current: Long, pickedUtc: Long): Long {
    val utc = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply { timeInMillis = pickedUtc }
    return Calendar.getInstance().apply {
        timeInMillis = current
        set(utc.get(Calendar.YEAR), utc.get(Calendar.MONTH), utc.get(Calendar.DAY_OF_MONTH))
    }.timeInMillis
}

@Composable
private fun SectionLabel(text: String) = Text(
    text,
    style = MaterialTheme.typography.labelMedium,
    color = FoundIt.colors.secondaryLabel,
    modifier = Modifier.padding(start = 20.dp, bottom = 8.dp),
)

@Composable
private fun PhotoSection(
    type: ReportType,
    photoUris: List<String>,
    importing: Boolean,
    onCamera: (String) -> Unit,
    onGallery: (List<Uri>) -> Unit,
    onRemove: (String) -> Unit,
) {
    val context = LocalContext.current
    val photoStore = remember { (context.applicationContext as FoundItApplication).container.photoStore }
    var pendingCamera by rememberSaveable { mutableStateOf<String?>(null) }
    var permissionDenied by rememberSaveable { mutableStateOf(false) }

    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val file = pendingCamera
        if (ok && file != null) onCamera(Uri.fromFile(java.io.File(file)).toString())
        else file?.let { java.io.File(it).delete() }
        pendingCamera = null
    }
    fun launchCamera() {
        val (file, uri) = photoStore.newCameraTarget()
        pendingCamera = file.absolutePath
        takePicture.launch(uri)
    }
    val cameraPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permissionDenied = !granted
        if (granted) launchCamera()
    }
    val pickOne = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { onGallery(listOf(it)) }
    }
    val pickSeveral = rememberLauncherForActivityResult(
        remember { ActivityResultContracts.PickMultipleVisualMedia(ReportDraft.MAX_PHOTOS) }, onGallery,
    )
    val remaining = ReportDraft.MAX_PHOTOS - photoUris.size
    val canAdd = remaining > 0 && !importing

    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.padding(horizontal = 4.dp)) {
            Text(
                "Foto (opsional)",
                style = MaterialTheme.typography.labelMedium,
                color = FoundIt.colors.secondaryLabel,
                modifier = Modifier.weight(1f),
            )
            Text(
                "${photoUris.size}/${ReportDraft.MAX_PHOTOS}",
                style = MaterialTheme.typography.labelMedium,
                color = FoundIt.colors.secondaryLabel,
            )
        }
        if (importing || photoUris.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                repeat(ReportDraft.MAX_PHOTOS) { index ->
                    val uri = photoUris.getOrNull(index)
                    when {
                        uri != null -> PhotoThumbnail(uri, index + 1, onRemove = { onRemove(uri) }, modifier = Modifier.weight(1f))
                        importing && index == photoUris.size -> Box(
                            Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surface),
                            contentAlignment = Alignment.Center,
                        ) { CircularProgressIndicator(Modifier.size(28.dp)) }
                        else -> Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
        if (photoUris.size > 1) Text(
            "Foto pertama tampil di beranda.",
            style = MaterialTheme.typography.bodySmall,
            color = FoundIt.colors.secondaryLabel,
            modifier = Modifier.padding(start = 4.dp),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TintedButton(
                text = "Kamera", icon = Icons.Rounded.PhotoCamera, modifier = Modifier.weight(1f), enabled = canAdd,
                onClick = {
                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                    if (granted) launchCamera() else cameraPermission.launch(Manifest.permission.CAMERA)
                },
            )
            TintedButton(
                text = "Galeri", icon = Icons.Rounded.PhotoLibrary, modifier = Modifier.weight(1f), enabled = canAdd,
                onClick = {
                    val images = ActivityResultContracts.PickVisualMedia.ImageOnly
                    if (remaining > 1) pickSeveral.launch(PickVisualMediaRequest(images, maxItems = remaining, isOrderedSelection = true))
                    else pickOne.launch(PickVisualMediaRequest(images))
                },
            )
        }
        if (permissionDenied) {
            Text(
                "Izin kamera ditolak. Kamu tetap bisa memilih foto dari galeri.",
                style = MaterialTheme.typography.bodySmall, color = FoundIt.colors.danger,
            )
        }
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(FoundIt.colors.warning.copy(alpha = 0.12f))
                .padding(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(Icons.Rounded.PrivacyTip, contentDescription = null, tint = FoundIt.colors.warning, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Text(
                if (type == ReportType.FOUND) "Pastikan ciri khusus barang tidak terlihat di foto mana pun, karena itu yang ditanyakan ke pemilik. Tutupi juga nama, NIM, dan foto pada KTM/KTP."
                else "Jangan memotret ciri rahasia barang, atau nama, NIM, dan foto pada KTM/KTP.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun PhotoThumbnail(uri: String, number: Int, onRemove: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.aspectRatio(1f).clip(RoundedCornerShape(18.dp)).background(FoundIt.colors.fill)
        .border(1.dp, FoundIt.colors.separator, RoundedCornerShape(18.dp))) {
        AsyncImage(
            model = uri,
            contentDescription = "Foto barang $number",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        IconButton(onClick = onRemove, modifier = Modifier.align(Alignment.TopEnd)) {
            Icon(
                Icons.Rounded.Close, contentDescription = "Hapus foto $number", tint = Color.White,
                modifier = Modifier.size(28.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.6f)).padding(5.dp),
            )
        }
    }
}

@Composable
private fun QuestionsSection(state: CreateReportUiState, vm: CreateReportViewModel) {
    GroupedSection(
        header = "Pertanyaan untuk pemilik",
        footer = when {
            state.storedAt != null && state.questions.any { it.isNotBlank() } ->
                "Tanyakan ini langsung saat pemilik datang ke pos."
            state.questions.any { it.isNotBlank() } ->
                "Kamu yang menilai jawabannya nanti, dengan mengecek barangnya langsung."
            state.category == null -> "Boleh dikosongkan. Nanti dipakai pertanyaan bawaan sesuai kategori."
            else -> "Kalau dikosongkan, yang dipakai: \"${state.category.defaultQuestion}\""
        },
    ) {
        state.questions.forEachIndexed { index, q ->
            if (index > 0) RowDivider()
            Row(verticalAlignment = Alignment.CenterVertically) {
                FormTextField(
                    value = q,
                    onValueChange = { vm.onQuestionChange(index, it) },
                    placeholder = if (index == 0) "Pertanyaan 1 (boleh dikosongkan)" else "Pertanyaan ${index + 1}, mis. \"Ada stiker apa?\"",
                    modifier = Modifier.weight(1f),
                )
                if (state.questions.size > 1) {
                    IconButton(onClick = { vm.removeQuestion(index) }) {
                        Icon(Icons.Rounded.RemoveCircle, contentDescription = "Hapus pertanyaan ${index + 1}", tint = FoundIt.colors.danger)
                    }
                }
            }
        }
        if (state.questions.size < CreateReportViewModel.MAX_QUESTIONS) {
            RowDivider()
            GroupedRow(
                title = "Tambah pertanyaan",
                titleColor = MaterialTheme.colorScheme.primary,
                onClick = vm::addQuestion,
                trailing = { Icon(Icons.Rounded.AddCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BuildingSheet(selected: Building?, onPick: (Building) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.background) {
        Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 16.dp)) {
            Text("Pilih lokasi", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp))
            Spacer(Modifier.height(8.dp))
            GroupedSection {
                Building.entries.forEachIndexed { i, b ->
                    if (i > 0) RowDivider()
                    GroupedRow(
                        title = b.label,
                        onClick = { onPick(b) },
                        trailing = {
                            if (b == selected) Icon(
                                Icons.Rounded.Check, contentDescription = "Dipilih",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        },
                    )
                }
            }
        }
    }
}
