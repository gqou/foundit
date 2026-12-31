package com.leprompt.foundit.domain

import com.leprompt.foundit.data.model.Building
import com.leprompt.foundit.data.model.FoundStatus
import com.leprompt.foundit.data.model.PickupForm
import com.leprompt.foundit.data.model.PickupResult

object PickupRules {
    fun precheck(
        officerPost: Building?,
        storedAt: Building?,
        status: FoundStatus,
        form: PickupForm,
    ): PickupResult? = when {
        storedAt == null || officerPost != storedAt -> PickupResult.NotAllowed
        status != FoundStatus.DITEMUKAN -> PickupResult.AlreadyProcessed
        !form.isComplete -> PickupResult.Incomplete
        else -> null
    }
}
