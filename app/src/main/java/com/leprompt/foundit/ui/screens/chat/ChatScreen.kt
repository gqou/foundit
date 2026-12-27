package com.leprompt.foundit.ui.screens.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leprompt.foundit.data.model.Message
import com.leprompt.foundit.domain.toClock
import com.leprompt.foundit.domain.toRelativeTime
import com.leprompt.foundit.ui.components.CategoryTile
import com.leprompt.foundit.ui.components.EmptyState
import com.leprompt.foundit.ui.components.NavBar
import com.leprompt.foundit.ui.theme.FoundIt
import java.util.concurrent.TimeUnit

private val QUICK_REPLIES = listOf(
    "Bisa ketemu di pos satpam?",
    "Kapan kamu sempat?",
    "Aku pakai jaket biru ya",
    "Terima kasih banyak! 🙏",
)

@Composable
fun ChatScreen(viewModel: ChatViewModel, onBack: () -> Unit, onHandover: (Long) -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val draft by viewModel.draft.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            NavBar(
                title = state.partnerName,
                onBack = onBack,
                actions = {
                    if (state.isOpen) TextButton(onClick = { onHandover(viewModel.claimId) }) { Text("Serah terima") }
                },
            )
        },
        bottomBar = {
            if (state.isOpen) InputBar(draft, viewModel::onDraftChange, viewModel::send)
        },
    ) { inner ->
        val claim = state.claim
        if (!state.isLoading && (claim == null || !state.isOpen)) {
            EmptyState(
                Icons.Rounded.Lock, "Chat belum terbuka",
                "Chat hanya tersedia setelah penemu menyetujui klaim.",
                Modifier.padding(inner),
            )
            return@Scaffold
        }
        Column(Modifier.fillMaxSize().padding(inner)) {
            claim?.let {
                Row(
                    Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CategoryTile(it.reportCategory, 36.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(it.reportTitle, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                        Text(
                            if (it.handover?.isComplete == true) "Serah terima selesai" else "Klaim disetujui",
                            style = MaterialTheme.typography.labelSmall, color = FoundIt.colors.success,
                        )
                    }
                }
                HorizontalDivider(thickness = 0.5.dp, color = FoundIt.colors.separator)
            }

            LazyColumn(
                Modifier.weight(1f).fillMaxWidth(),
                reverseLayout = true,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                val reversed = state.messages.asReversed()
                itemsIndexed(reversed, key = { _, m -> m.id }) { index, msg ->
                    val older = reversed.getOrNull(index + 1)
                    val showTime = older == null || msg.sentAt - older.sentAt > TimeUnit.MINUTES.toMillis(15)
                    Column(Modifier.animateItem()) {
                        if (showTime) {
                            Text(
                                msg.sentAt.toRelativeTime() + " · " + msg.sentAt.toClock(),
                                style = MaterialTheme.typography.labelSmall,
                                color = FoundIt.colors.secondaryLabel,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                            )
                        }
                        Bubble(msg, mine = msg.senderId == state.me?.id)
                    }
                }
                item(key = "intro") {
                    Column(
                        Modifier.fillMaxWidth().padding(vertical = 16.dp, horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = FoundIt.colors.success, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(
                            "Nomor HP dan email tidak dibagikan. Sepakati waktu serah terima, sebaiknya di Pos Satpam Utama.",
                            style = MaterialTheme.typography.bodySmall,
                            color = FoundIt.colors.secondaryLabel,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            if (state.messages.size < 2) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(QUICK_REPLIES) { text ->
                        Text(
                            text,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                                .clickable { viewModel.sendQuick(text) }
                                .heightIn(min = 36.dp)
                                .padding(horizontal = 14.dp, vertical = 9.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Bubble(msg: Message, mine: Boolean) {
    val bg = if (mine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
        Text(
            msg.body,
            style = MaterialTheme.typography.bodyLarge,
            color = if (mine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .widthIn(max = 280.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = 20.dp, topEnd = 20.dp,
                        bottomStart = if (mine) 20.dp else 6.dp,
                        bottomEnd = if (mine) 6.dp else 20.dp,
                    )
                )
                .background(bg)
                .padding(horizontal = 14.dp, vertical = 9.dp)
                .semantics { contentDescription = (if (mine) "Kamu: " else "Lawan bicara: ") + msg.body },
        )
    }
}

@Composable
private fun InputBar(value: String, onChange: (String) -> Unit, onSend: () -> Unit) {
    Column(Modifier.background(MaterialTheme.colorScheme.background).navigationBarsPadding().imePadding()) {
        HorizontalDivider(thickness = 0.5.dp, color = FoundIt.colors.separator)
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 40.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 16.dp, vertical = 9.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty()) Text("Pesan", style = MaterialTheme.typography.bodyLarge, color = FoundIt.colors.secondaryLabel)
                BasicTextField(
                    value = value,
                    onValueChange = onChange,
                    maxLines = 5,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Tulis pesan" },
                )
            }
            Spacer(Modifier.width(8.dp))
            val canSend = value.isNotBlank()
            val color by animateColorAsState(if (canSend) MaterialTheme.colorScheme.primary else FoundIt.colors.fill, label = "send")
            AnimatedVisibility(visible = true, enter = scaleIn(), exit = scaleOut()) {
                IconButton(
                    onClick = onSend,
                    enabled = canSend,
                    modifier = Modifier.size(40.dp).clip(CircleShape).background(color),
                ) {
                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Kirim", tint = if (canSend) MaterialTheme.colorScheme.onPrimary else FoundIt.colors.secondaryLabel)
                }
            }
        }
    }
}
