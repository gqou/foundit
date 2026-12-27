package com.leprompt.foundit.domain

import com.leprompt.foundit.data.model.Building
import com.leprompt.foundit.data.model.FoundStatus
import com.leprompt.foundit.data.model.PickupForm
import com.leprompt.foundit.data.model.PickupResult

/** Aturan penyerahan barang titipan, dipisah dari Room agar mudah diuji (PickupRulesTest). */
object PickupRules {
    /**
     * @param officerPost pos milik akun petugas, `null` jika pengguna bukan petugas.
     * @param storedAt pos tempat barang dititipkan, `null` jika barang disimpan penemu.
     * @return alasan penolakan, atau `null` jika barang boleh diserahkan.
     */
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
