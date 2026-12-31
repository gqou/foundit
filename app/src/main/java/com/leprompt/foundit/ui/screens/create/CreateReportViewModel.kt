package com.leprompt.foundit.ui.screens.create

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leprompt.foundit.PhotoStore
import com.leprompt.foundit.data.model.Building
import com.leprompt.foundit.data.model.Category
import com.leprompt.foundit.data.model.LostReport
import com.leprompt.foundit.data.model.ReportDraft
import com.leprompt.foundit.data.model.ReportType
import com.leprompt.foundit.data.repository.ReportRepository
import com.leprompt.foundit.data.repository.UserRepository
import com.leprompt.foundit.ui.navigation.Screen
import com.leprompt.foundit.work.WorkScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CreateReportUiState(
    val type: ReportType = ReportType.LOST,
    val description: String = "",
    val category: Category? = null,
    val building: Building? = null,
    val occurredAt: Long = System.currentTimeMillis(),
    val photoUris: List<String> = emptyList(),
    val isImportingPhoto: Boolean = false,
    val questions: List<String> = listOf(""),
    val answeredLost: LostReport? = null,
    val storedAt: Building? = null,
    val isSaving: Boolean = false,
    val error: String? = null,
    val savedReportId: Long? = null,
) {
    val resolvedQuestions: List<String>
        get() = questions.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
            .ifEmpty { listOfNotNull(category?.defaultQuestion) }

    val missingFields: List<String>
        get() = buildList {
            if (description.isBlank()) add("nama barang")
            if (category == null) add("kategori")
            if (building == null) add("lokasi")
        }
    val remainingPhotos: Int get() = ReportDraft.MAX_PHOTOS - photoUris.size
    val canSubmit: Boolean get() = missingFields.isEmpty() && !isSaving && !isImportingPhoto
}

class CreateReportViewModel(
    savedStateHandle: SavedStateHandle,
    private val reports: ReportRepository,
    private val users: UserRepository,
    private val photoStore: PhotoStore,
    private val scheduler: WorkScheduler,
) : ViewModel() {

    private val initialType = savedStateHandle.get<String>(Screen.CreateReport.ARG_TYPE)
        ?.let { arg -> ReportType.entries.firstOrNull { it.name == arg } }
        ?: ReportType.LOST

    private val _uiState = MutableStateFlow(CreateReportUiState(type = initialType))
    val uiState: StateFlow<CreateReportUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val post = users.currentUser.first()?.postLocation ?: return@launch
            _uiState.update { it.copy(type = ReportType.FOUND, storedAt = post) }
        }
        savedStateHandle.get<Long>(Screen.CreateReport.ARG_LOST_ID)?.takeIf { it > 0 }?.let { lostId ->
            viewModelScope.launch {
                val lost = (reports.getReport(lostId) as? LostReport)?.takeIf { it.isActive } ?: return@launch
                _uiState.update { it.copy(type = ReportType.FOUND, answeredLost = lost, category = it.category ?: lost.category) }
            }
        }
    }

    fun onTypeChange(type: ReportType) = _uiState.update {
        if (it.storedAt != null) it else it.copy(type = type, error = null)
    }
    fun onDescriptionChange(v: String) = _uiState.update { it.copy(description = v.take(280)) }
    fun onCategoryChange(c: Category) = _uiState.update { it.copy(category = c) }
    fun onBuildingChange(b: Building) = _uiState.update { it.copy(building = b) }
    fun onOccurredAtChange(t: Long) = _uiState.update {
        it.copy(occurredAt = t.coerceAtMost(System.currentTimeMillis()))
    }

    fun onQuestionChange(index: Int, input: String) = _uiState.update { s ->
        s.copy(questions = s.questions.mapIndexed { i, q -> if (i == index) input else q })
    }

    fun addQuestion() = _uiState.update { s ->
        if (s.questions.size >= MAX_QUESTIONS) s else s.copy(questions = s.questions + "")
    }

    fun removeQuestion(index: Int) = _uiState.update { s ->
        if (s.questions.size <= 1) s else s.copy(questions = s.questions.filterIndexed { i, _ -> i != index })
    }

    fun onCameraPhoto(fileUri: String) {
        if (_uiState.value.remainingPhotos <= 0) return photoStore.delete(fileUri)
        _uiState.update { it.copy(photoUris = it.photoUris + fileUri, error = null) }
    }

    fun onGalleryPhotos(uris: List<Uri>) {
        val picked = uris.take(_uiState.value.remainingPhotos)
        if (picked.isEmpty() || _uiState.value.isImportingPhoto) return
        _uiState.update { it.copy(isImportingPhoto = true) }
        viewModelScope.launch {
            val stored = picked.mapNotNull { photoStore.importFrom(it) }
            _uiState.update {
                it.copy(
                    photoUris = it.photoUris + stored,
                    isImportingPhoto = false,
                    error = when {
                        stored.size < picked.size -> "Sebagian foto tidak bisa dibuka."
                        picked.size < uris.size -> "Maksimal ${ReportDraft.MAX_PHOTOS} foto. Sisanya tidak ditambahkan."
                        else -> null
                    },
                )
            }
        }
    }

    fun removePhoto(uri: String) {
        photoStore.delete(uri)
        _uiState.update { it.copy(photoUris = it.photoUris - uri) }
    }

    fun submit() {
        val s = _uiState.value
        if (!s.canSubmit) {
            _uiState.update { it.copy(error = "Lengkapi ${s.missingFields.joinToString(", ")}.") }
            return
        }
        _uiState.update { it.copy(isSaving = true, error = null) }
        viewModelScope.launch {
            try {
                val user = requireNotNull(users.currentUser.first()) { "Sesi berakhir" }
                check(user.canCreateReport) { "Admin tidak bisa membuat laporan." }
                val draft = ReportDraft(
                    userId = user.id,
                    type = s.type,
                    category = requireNotNull(s.category),
                    building = requireNotNull(s.building),
                    description = s.description,
                    photoUris = s.photoUris,
                    occurredAt = s.occurredAt,
                    questions = if (s.type == ReportType.FOUND) {
                        s.resolvedQuestions
                    } else emptyList(),
                    linkedReportId = s.answeredLost?.id,
                )
                val id = reports.createReport(draft)
                scheduler.scheduleMatching(id)
                _uiState.update { it.copy(isSaving = false, savedReportId = id) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isSaving = false, error = e.message ?: "Gagal menyimpan laporan.") }
            }
        }
    }

    fun onSavedHandled() = _uiState.update { it.copy(savedReportId = null) }

    companion object {
        const val MAX_QUESTIONS = 3
    }
}
