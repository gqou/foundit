package com.leprompt.foundit.ui.screens.activity

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leprompt.foundit.ui.components.ClaimCard
import com.leprompt.foundit.ui.components.EmptyState
import com.leprompt.foundit.ui.components.ReportCard
import com.leprompt.foundit.ui.components.SegmentedControl
import com.leprompt.foundit.ui.theme.FoundIt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyActivityScreen(
    viewModel: MyActivityViewModel,
    contentPadding: PaddingValues,
    onOpenReport: (Long) -> Unit,
    onChat: (Long) -> Unit,
    onHandover: (Long) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            LargeTopAppBar(
                title = { Text("Aktivitas") },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { inner ->
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = inner.calculateTopPadding(), bottom = contentPadding.calculateBottomPadding() + 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (state.showClaimTabs) item(key = "tabs") {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                    SegmentedControl(
                        options = ActivityTab.entries.map {
                            if (it == ActivityTab.INCOMING && state.pendingIncoming > 0) "${it.label} (${state.pendingIncoming})" else it.label
                        },
                        selectedIndex = state.tab.ordinal,
                        onSelect = { viewModel.selectTab(ActivityTab.entries[it]) },
                    )
                }
            }

            when (state.tab) {
                ActivityTab.REPORTS -> {
                    if (!state.isLoading && state.reports.isEmpty()) item(key = "e1") {
                        EmptyState(Icons.Rounded.Inventory2, "Belum ada laporan", "Laporan yang kamu buat akan muncul di sini.")
                    }
                    items(state.reports, key = { "r${it.id}" }) { r ->
                        ReportCard(r, onClick = { onOpenReport(r.id) }, modifier = Modifier.padding(horizontal = 16.dp).animateItem())
                    }
                }
                ActivityTab.INCOMING -> {
                    item(key = "hint") {
                        Text(
                            "Cek jawabannya dengan barang yang kamu pegang, lalu pilih Benar atau Tidak.",
                            style = MaterialTheme.typography.bodySmall, color = FoundIt.colors.secondaryLabel,
                            modifier = Modifier.padding(horizontal = 32.dp),
                        )
                    }
                    if (!state.isLoading && state.incoming.isEmpty()) item(key = "e2") {
                        EmptyState(Icons.Rounded.Inbox, "Tidak ada klaim masuk", "Saat seseorang mengklaim barang temuanmu, kamu bisa meninjaunya di sini.")
                    }
                    items(state.incoming, key = { "i${it.id}" }) { c ->
                        ClaimCard(
                            c, asFinder = true, modifier = Modifier.padding(horizontal = 16.dp).animateItem(),
                            onOpenReport = { onOpenReport(c.reportId) },
                            onApprove = { viewModel.approve(c.id) },
                            onReject = { reason -> viewModel.reject(c.id, reason) },
                            onChat = { onChat(c.id) },
                            onHandover = { onHandover(c.id) },
                        )
                    }
                }
                ActivityTab.MINE -> {
                    if (!state.isLoading && state.mine.isEmpty()) item(key = "e3") {
                        EmptyState(Icons.Rounded.VerifiedUser, "Belum ada klaim", "Klaim barang temuan yang kamu ajukan akan muncul di sini.")
                    }
                    items(state.mine, key = { "m${it.id}" }) { c ->
                        ClaimCard(
                            c, asFinder = false, modifier = Modifier.padding(horizontal = 16.dp).animateItem(),
                            onOpenReport = { onOpenReport(c.reportId) },
                            onChat = { onChat(c.id) },
                            onHandover = { onHandover(c.id) },
                        )
                    }
                }
            }
        }
    }
}
