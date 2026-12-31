package com.leprompt.foundit.data.model

data class User(
    val id: Long,
    val name: String,
    val email: String,
    val role: UserRole,
    val isBlocked: Boolean,
    val postLocation: Building? = null,
) {
    val isAdmin: Boolean get() = role == UserRole.ADMIN
    val isOfficer: Boolean get() = role == UserRole.PETUGAS
    val canCreateReport: Boolean get() = !isAdmin
    val canClaim: Boolean get() = role == UserRole.USER
    val initials: String
        get() = name.split(" ").filter { it.isNotBlank() }.take(2)
            .joinToString("") { it.first().uppercase() }
            .ifEmpty { "?" }
    val firstName: String get() = if (isOfficer) name else name.substringBefore(" ")
}

data class ReportDraft(
    val userId: Long,
    val type: ReportType,
    val category: Category,
    val building: Building,
    val description: String,
    val photoUris: List<String>,
    val occurredAt: Long,
    val questions: List<String> = emptyList(),
    val linkedReportId: Long? = null,
) {
    init {
        require(photoUris.size <= MAX_PHOTOS) { "Maksimal $MAX_PHOTOS foto." }
    }

    companion object {
        const val MAX_PHOTOS = 3
    }
}

data class Claim(
    val id: Long,
    val reportId: Long,
    val reportTitle: String,
    val reportCategory: Category,
    val finderId: Long,
    val claimantId: Long,
    val claimantName: String,
    val questions: List<String>,
    val answers: List<String>?,
    val status: ClaimStatus,
    val attemptCount: Int,
    val rejectReason: String?,
    val createdAt: Long,
    val handover: Handover?,
)

data class Message(
    val id: Long,
    val claimId: Long,
    val senderId: Long,
    val body: String,
    val sentAt: Long,
)

data class Handover(
    val id: Long,
    val claimId: Long,
    val officerId: String?,
    val ownerConfirmed: Boolean,
    val finderConfirmed: Boolean,
    val completedAt: Long?,
) {
    val isComplete: Boolean get() = ownerConfirmed && finderConfirmed
}

data class FlaggedReport(
    val report: Report,
    val flagCount: Int,
    val reasons: List<String>,
)

data class AppNotification(
    val id: Long,
    val type: NotificationType,
    val title: String,
    val body: String,
    val reportId: Long,
    val claimId: Long?,
    val createdAt: Long,
    val isRead: Boolean,
)

data class PickupForm(
    val receiverName: String = "",
    val receiverIdNumber: String = "",
    val officerName: String = "",
) {
    val isComplete: Boolean
        get() = receiverName.isNotBlank() && receiverIdNumber.isNotBlank() && officerName.isNotBlank()
}

data class Pickup(
    val officerName: String,
    val receiverName: String?,
    val receiverIdNumber: String?,
    val pickedUpAt: Long,
)

sealed interface PickupResult {
    data object Success : PickupResult
    data object NotAllowed : PickupResult
    data object AlreadyProcessed : PickupResult
    data object Incomplete : PickupResult
}

sealed interface ClaimResult {
    data class Success(val claimId: Long) : ClaimResult
    data object AlreadySubmitted : ClaimResult
    data object LimitReached : ClaimResult
    data object AlreadyClaimed : ClaimResult
    data object NotAllowed : ClaimResult
}
