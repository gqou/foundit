package com.leprompt.foundit.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Backpack
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.LocalDrink
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.leprompt.foundit.data.model.Category
import com.leprompt.foundit.data.model.ClaimStatus
import com.leprompt.foundit.data.model.FoundReport
import com.leprompt.foundit.data.model.FoundStatus
import com.leprompt.foundit.data.model.LostReport
import com.leprompt.foundit.data.model.LostStatus
import com.leprompt.foundit.data.model.Report
import com.leprompt.foundit.ui.theme.FoundIt

val Category.icon: ImageVector
    get() = when (this) {
        Category.ELEKTRONIK -> Icons.Outlined.Headphones
        Category.DOMPET -> Icons.Outlined.AccountBalanceWallet
        Category.KUNCI -> Icons.Outlined.Key
        Category.KARTU -> Icons.Outlined.Badge
        Category.TAS -> Icons.Outlined.Backpack
        Category.PAKAIAN -> Icons.Outlined.Checkroom
        Category.BOTOL -> Icons.Outlined.LocalDrink
        Category.BUKU -> Icons.AutoMirrored.Outlined.MenuBook
        Category.LAINNYA -> Icons.Outlined.Category
    }

@Composable
@ReadOnlyComposable
fun Report.statusColor(): Color = when (this) {
    is LostReport -> when (status) {
        LostStatus.DICARI -> FoundIt.colors.danger
        LostStatus.DIKEMBALIKAN, LostStatus.DITUTUP -> FoundIt.colors.secondaryLabel
    }
    is FoundReport -> when (status) {
        FoundStatus.DITEMUKAN -> MaterialTheme.colorScheme.primary
        FoundStatus.DALAM_KLAIM -> FoundIt.colors.warning
        FoundStatus.DIKEMBALIKAN, FoundStatus.DITUTUP -> FoundIt.colors.secondaryLabel
    }
    else -> FoundIt.colors.secondaryLabel
}

@Composable
@ReadOnlyComposable
fun Report.typeColor(): Color? = when {
    !isActive -> null
    this is LostReport -> FoundIt.colors.danger
    else -> MaterialTheme.colorScheme.primary
}

@Composable
@ReadOnlyComposable
fun ClaimStatus.color(): Color = when (this) {
    ClaimStatus.MENUNGGU -> FoundIt.colors.warning
    ClaimStatus.DISETUJUI -> FoundIt.colors.success
    ClaimStatus.DITOLAK -> FoundIt.colors.secondaryLabel
}
