package com.leprompt.foundit.ui.screens.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leprompt.foundit.data.model.AppNotification
import com.leprompt.foundit.data.model.NotificationType
import com.leprompt.foundit.domain.toRelativeTime
import com.leprompt.foundit.ui.components.EmptyState
import com.leprompt.foundit.ui.components.NavBar
import com.leprompt.foundit.ui.theme.FoundIt
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.VerifiedUser

@Composable
fun NotificationsScreen(
    viewModel: NotificationsViewModel,
    onBack: () -> Unit,
    onOpenReport: (Long) -> Unit,
    onHandover: (Long) -> Unit,
    onChat: (Long) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            NavBar("Notifikasi", onBack = onBack, actions = {
                if (state.hasUnread) TextButton(onClick = viewModel::markAllRead) { Text("Tandai dibaca") }
            })
        },
    ) { inner ->
        if (!state.isLoading && state.items.isEmpty()) {
            EmptyState(
                Icons.Rounded.Notifications, "Belum ada notifikasi",
                "Kabar barang yang cocok, klaim, dan pesan baru akan tersimpan di sini.", Modifier.padding(inner),
            )
            return@Scaffold
        }
        LazyColumn(
            Modifier.fillMaxSize().padding(inner),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(state.items, key = { it.id }) { item ->
                NotificationCard(item, modifier = Modifier.animateItem(), onClick = {
                    viewModel.markRead(item.id)
                    when {
                        item.type == NotificationType.HANDOVER_REMINDER && item.claimId != null -> onHandover(item.claimId)
                        item.type == NotificationType.CHAT && item.claimId != null -> onChat(item.claimId)
                        else -> onOpenReport(item.reportId)
                    }
                })
            }
        }
    }
}

@Composable
private fun NotificationCard(item: AppNotification, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .semantics(mergeDescendants = true) { stateDescription = if (item.isRead) "Sudah dibaca" else "Belum dibaca" }
            .clickable(role = Role.Button, onClick = onClick)
            .padding(16.dp),
    ) {
        Icon(item.type.icon, contentDescription = null, tint = FoundIt.colors.secondaryLabel, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(item.title, style = MaterialTheme.typography.titleMedium)
            Text(item.body, style = MaterialTheme.typography.bodyMedium, color = FoundIt.colors.secondaryLabel)
            Text(item.createdAt.toRelativeTime(), style = MaterialTheme.typography.bodySmall, color = FoundIt.colors.secondaryLabel)
        }
        if (!item.isRead) {
            Spacer(Modifier.width(10.dp))
            Box(Modifier.padding(top = 6.dp).size(9.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
        }
    }
}

private val NotificationType.icon: ImageVector
    get() = when (this) {
        NotificationType.MATCH -> Icons.Rounded.TravelExplore
        NotificationType.CLAIM -> Icons.Rounded.Inbox
        NotificationType.CLAIM_RESULT -> Icons.Rounded.VerifiedUser
        NotificationType.CHAT -> Icons.AutoMirrored.Rounded.Chat
        NotificationType.HANDOVER_REMINDER -> Icons.Rounded.Schedule
        NotificationType.CLOSE_REMINDER -> Icons.Rounded.CheckCircle
    }
