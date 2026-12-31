package com.leprompt.foundit.data.model

abstract class Report(
    val id: Long,
    val userId: Long,
    val ownerName: String,
    val category: Category,
    val building: Building,
    val description: String,
    val photoUris: List<String>,
    val occurredAt: Long,
    val createdAt: Long,
    val isHidden: Boolean,
) {
    abstract val type: ReportType

    val coverPhoto: String? get() = photoUris.firstOrNull()

    abstract val statusLabel: String

    abstract val isActive: Boolean

    abstract val isResolved: Boolean

    open val title: String
        get() = description.lineSequence().firstOrNull()?.takeIf { it.isNotBlank() }
            ?.substringBefore(". ")?.take(60)
            ?: category.label

    val details: String?
        get() {
            val rest = description.removePrefix(title)
            val titleIsWholeSentence = rest.isEmpty() || rest.startsWith(".") || rest.startsWith("\n")
            return (if (titleIsWholeSentence) rest.removePrefix(".") else description).trim().ifEmpty { null }
        }

    fun isOwnedBy(userId: Long?): Boolean = userId != null && this.userId == userId
}

class LostReport(
    id: Long,
    userId: Long,
    ownerName: String,
    category: Category,
    building: Building,
    description: String,
    photoUris: List<String>,
    occurredAt: Long,
    createdAt: Long,
    isHidden: Boolean,
    val status: LostStatus,
    val linkedReportId: Long?,
) : Report(id, userId, ownerName, category, building, description, photoUris, occurredAt, createdAt, isHidden) {
    override val type = ReportType.LOST
    override val statusLabel: String get() = status.label
    override val isActive: Boolean get() = status == LostStatus.DICARI
    override val isResolved: Boolean get() = status == LostStatus.DIKEMBALIKAN
}

class FoundReport(
    id: Long,
    userId: Long,
    ownerName: String,
    category: Category,
    building: Building,
    description: String,
    photoUris: List<String>,
    occurredAt: Long,
    createdAt: Long,
    isHidden: Boolean,
    val status: FoundStatus,
    val questions: List<String>,
    val linkedReportId: Long? = null,
    val storedAt: Building? = null,
) : Report(id, userId, ownerName, category, building, description, photoUris, occurredAt, createdAt, isHidden) {
    override val type = ReportType.FOUND
    override val statusLabel: String get() = status.label
    override val isActive: Boolean
        get() = status == FoundStatus.DITEMUKAN || status == FoundStatus.DALAM_KLAIM
    override val isResolved: Boolean get() = status == FoundStatus.DIKEMBALIKAN

    val isClaimable: Boolean get() = status == FoundStatus.DITEMUKAN && storedAt == null
}
