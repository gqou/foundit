package com.leprompt.foundit.ui.screens.profile

import com.leprompt.foundit.data.model.User
import com.leprompt.foundit.data.model.UserRole
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leprompt.foundit.ui.components.Avatar
import com.leprompt.foundit.ui.components.GroupedRow
import com.leprompt.foundit.ui.components.GroupedSection
import com.leprompt.foundit.ui.components.Pill
import com.leprompt.foundit.ui.components.RowDivider
import com.leprompt.foundit.ui.theme.FoundIt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel,
    contentPadding: PaddingValues,
    onOpenModeration: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    var confirmLogout by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            LargeTopAppBar(
                title = { Text("Profil") },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { inner ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(top = inner.calculateTopPadding())
                .verticalScroll(rememberScrollState())
                .padding(bottom = contentPadding.calculateBottomPadding() + 24.dp),
            verticalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            state.user?.let { user ->
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Avatar(user.initials, size = 88.dp)
                    Spacer(Modifier.height(12.dp))
                    Text(user.name, style = MaterialTheme.typography.headlineSmall)
                    Text(user.email, style = MaterialTheme.typography.bodyMedium, color = FoundIt.colors.secondaryLabel)
                    user.roleLabel?.let {
                        Spacer(Modifier.height(8.dp))
                        Pill(it, FoundIt.colors.secondaryLabel)
                    }
                }
            }

            GroupedSection(
                header = "Pengaturan",
                footer = "Munculkan pop-up saat ada barang yang cocok, klaim masuk, atau pengingat. Kalau dimatikan, kabarnya tetap tersimpan di halaman Notifikasi.",
            ) {
                GroupedRow(
                    title = "Pop-up notifikasi",
                    icon = Icons.Rounded.Notifications,
                    trailing = {
                        Switch(
                            checked = state.notificationsEnabled,
                            onCheckedChange = viewModel::setNotifications,
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedBorderColor = Color.Transparent,
                            ),
                        )
                    },
                )
            }

            if (state.user?.isAdmin == true) {
                GroupedSection(header = "Admin") {
                    GroupedRow(
                        title = "Moderasi laporan",
                        icon = Icons.Rounded.AdminPanelSettings,
                        showChevron = true,
                        onClick = onOpenModeration,
                    )
                }
            }

            if (state.demoAccounts.isNotEmpty()) {
                GroupedSection(
                    header = "Ganti akun demo",
                    footer = "Data tersimpan di perangkat ini. Ganti akun untuk mencoba alur pemilik, penemu, petugas, dan admin.",
                ) {
                    state.demoAccounts.forEachIndexed { i, u ->
                        if (i > 0) RowDivider(68.dp)
                        GroupedRow(
                            title = u.name,
                            subtitle = u.email,
                            showChevron = true,
                            onClick = { viewModel.switchTo(u.id) },
                            modifier = Modifier,
                            trailing = { u.roleLabel?.let { Pill(it, FoundIt.colors.secondaryLabel) } },
                            icon = null,
                        )
                    }
                }
            }

            GroupedSection(footer = "foundIt 1.0 · Data pribadi dikelola sesuai UU PDP.") {
                GroupedRow(
                    title = "Privasi & keamanan",
                    icon = Icons.Rounded.Shield,
                    subtitle = "Nomor HP tidak pernah dibagikan. Jawaban klaim hanya dilihat penemu dan Admin.",
                )
                RowDivider()
                GroupedRow(
                    title = "Kredit foto demo",
                    icon = Icons.Rounded.PhotoLibrary,
                    subtitle = "Wikimedia Commons: Oleksij Kołomijczuk (CC BY-SA 4.0), BIEK, Jasonlee9102, dan Nicholas Gemini (CC BY-SA 3.0), MediaPhoto.Org (CC BY 3.0), Yovt dan Byoung82 (CC0). Foto diperkecil, sebagian dipotong.",
                )
            }

            GroupedSection {
                GroupedRow(
                    title = "Keluar",
                    titleColor = FoundIt.colors.danger,
                    onClick = { confirmLogout = true },
                )
            }
        }
    }

    if (confirmLogout) {
        AlertDialog(
            onDismissRequest = { confirmLogout = false },
            title = { Text("Keluar dari foundIt?") },
            text = { Text("Laporan dan klaimmu tetap tersimpan.") },
            confirmButton = { TextButton(onClick = { confirmLogout = false; viewModel.logout() }) { Text("Keluar", color = FoundIt.colors.danger) } },
            dismissButton = { TextButton(onClick = { confirmLogout = false }) { Text("Batal") } },
        )
    }
}

private val User.roleLabel: String?
    get() = when (role) {
        UserRole.ADMIN -> "Admin"
        UserRole.PETUGAS -> "Petugas"
        UserRole.USER -> null
    }
