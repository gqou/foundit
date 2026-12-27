package com.leprompt.foundit.data.repository

import com.leprompt.foundit.data.local.entity.NotificationEntity
import com.leprompt.foundit.data.local.entity.PickupEntity
import com.leprompt.foundit.data.model.AppNotification
import com.leprompt.foundit.data.model.Pickup
import com.leprompt.foundit.data.model.UserRole
import com.leprompt.foundit.data.local.entity.ClaimRow
import com.leprompt.foundit.data.local.entity.ReportWithOwner
import com.leprompt.foundit.data.local.entity.UserEntity
import com.leprompt.foundit.data.model.Building
import com.leprompt.foundit.data.model.Category
import com.leprompt.foundit.data.model.Claim
import com.leprompt.foundit.data.model.FoundReport
import com.leprompt.foundit.data.model.FoundStatus
import com.leprompt.foundit.data.model.Handover
import com.leprompt.foundit.data.model.LostReport
import com.leprompt.foundit.data.model.LostStatus
import com.leprompt.foundit.data.model.Report
import com.leprompt.foundit.data.model.ReportType
import com.leprompt.foundit.data.model.User

internal const val SEPARATOR = '\u001F'

internal fun String?.splitQuestions(): List<String> =
    this?.split(SEPARATOR)?.filter { it.isNotBlank() }.orEmpty()

internal fun UserEntity.toModel() = User(
    id, name, email, role, isBlocked,
    postLocation = postLocation.takeIf { role == UserRole.PETUGAS }.toBuilding(),
)

/** Lokasi opsional: nama yang kosong atau tidak dikenal menjadi `null`, bukan lokasi bawaan. */
internal fun String?.toBuilding(): Building? = Building.entries.firstOrNull { it.name == this }

internal fun NotificationEntity.toModel() =
    AppNotification(id, type, title, body, reportId, claimId, createdAt, isRead)

internal fun PickupEntity.toModel() = Pickup(officerName, receiverName, receiverIdNumber, pickedUpAt)

internal fun ReportWithOwner.toModel(): Report = when (type) {
    ReportType.LOST -> LostReport(
        id = id, userId = userId, ownerName = ownerName,
        category = Category.fromName(category), building = Building.fromName(building),
        description = description, photoUri = photoUri, occurredAt = occurredAt,
        createdAt = createdAt, isHidden = isHidden,
        status = LostStatus.entries.firstOrNull { it.name == status } ?: LostStatus.DICARI,
        linkedReportId = linkedReportId,
    )
    ReportType.FOUND -> FoundReport(
        id = id, userId = userId, ownerName = ownerName,
        category = Category.fromName(category), building = Building.fromName(building),
        description = description, photoUri = photoUri, occurredAt = occurredAt,
        createdAt = createdAt, isHidden = isHidden,
        status = FoundStatus.entries.firstOrNull { it.name == status } ?: FoundStatus.DITEMUKAN,
        questions = questions.splitQuestions(),
        linkedReportId = linkedReportId,
        storedAt = storedAt.toBuilding(),
    )
}

/**
 * @param revealAnswers jawaban hanya dibuka untuk penemu, admin, dan pengklaim itu sendiri.
 */
internal fun ClaimRow.toModel(revealAnswers: Boolean): Claim {
    val handover = handoverId?.let {
        Handover(
            id = it,
            claimId = id,
            officerId = officerId,
            ownerConfirmed = ownerConfirmed ?: false,
            finderConfirmed = finderConfirmed ?: false,
            completedAt = completedAt,
        )
    }
    return Claim(
        id = id,
        reportId = reportId,
        reportTitle = reportDescription.substringBefore(". ").take(60),
        reportCategory = Category.fromName(reportCategory),
        finderId = finderId,
        claimantId = claimantId,
        claimantName = claimantName,
        questions = questions.splitQuestions(),
        answers = answers.takeIf { revealAnswers },
        status = status,
        attemptCount = attemptCount,
        rejectReason = rejectReason,
        createdAt = createdAt,
        handover = handover,
    )
}
