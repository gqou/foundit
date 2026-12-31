package com.leprompt.foundit.ui.screens.feed

import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leprompt.foundit.data.model.Building
import com.leprompt.foundit.data.model.Category
import com.leprompt.foundit.data.model.DateRange
import com.leprompt.foundit.data.model.ReportType
import com.leprompt.foundit.ui.components.EmptyState
import com.leprompt.foundit.ui.components.GroupedRow
import com.leprompt.foundit.ui.components.GroupedSection
import com.leprompt.foundit.ui.components.ReportCard
import com.leprompt.foundit.ui.components.RowDivider
import com.leprompt.foundit.ui.components.SearchField
import com.leprompt.foundit.ui.components.SegmentedControl
import com.leprompt.foundit.ui.components.icon
import com.leprompt.foundit.ui.components.pressScale
import com.leprompt.foundit.ui.theme.FoundIt

private val MinCardWidth = 340.dp

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun FeedScreen(
    viewModel: FeedViewModel,
    contentPadding: PaddingValues,
    onOpenReport: (Long) -> Unit,
    onCreate: (ReportType) -> Unit,
    onOpenNotifications: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    var showFilters by rememberSaveable { mutableStateOf(false) }
    var showCreateSheet by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(state.user?.let { "Halo, ${it.firstName}" } ?: "Temukan", style = MaterialTheme.typography.titleLarge)
                        if (state.user != null) Text(
                            "${state.totalActive} laporan aktif di kampus",
                            style = MaterialTheme.typography.bodySmall,
                            color = FoundIt.colors.secondaryLabel,
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onOpenNotifications) {
                        BadgedBox(badge = {
                            if (state.unreadCount > 0) Badge { Text(if (state.unreadCount > 99) "99+" else "${state.unreadCount}") }
                        }) {
                            Icon(
                                Icons.Rounded.Notifications,
                                contentDescription = if (state.unreadCount > 0) "Notifikasi, ${state.unreadCount} belum dibaca" else "Notifikasi",
                            )
                        }
                    }
                },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        floatingActionButton = {
            if (state.user?.canCreateReport == true) CreateFab(
                onClick = { if (state.user?.isOfficer == true) onCreate(ReportType.FOUND) else showCreateSheet = true },
                modifier = Modifier.padding(bottom = contentPadding.calculateBottomPadding()))
        },
    ) { inner ->
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = MinCardWidth),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = inner.calculateTopPadding(),
                bottom = contentPadding.calculateBottomPadding() + 96.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "header", span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        Modifier.padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SearchField(
                            value = state.filter.query,
                            onValueChange = viewModel::onQueryChange,
                            placeholder = "Cari barang atau lokasi",
                            modifier = Modifier.weight(1f),
                        )
                        FilterButton(state.filter.advancedCount, onClick = { showFilters = true })
                    }
                    val typeIndex = when (state.filter.type) { null -> 0; ReportType.LOST -> 1; ReportType.FOUND -> 2 }
                    SegmentedControl(
                        options = listOf("Semua", "Hilang", "Temuan"),
                        selectedIndex = typeIndex,
                        onSelect = { i -> viewModel.onTypeChange(listOf(null, ReportType.LOST, ReportType.FOUND)[i]) },
                    )
                }
            }

            if (state.filter.advancedCount > 0) {
                item(key = "chips", span = { GridItemSpan(maxLineSpan) }) { ActiveFilterChips(state.filter, viewModel) }
            }

            if (!state.isLoading && state.reports.isEmpty()) {
                item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                    val filtered = state.filter.advancedCount > 0 || state.filter.query.isNotBlank()
                    EmptyState(
                        icon = if (filtered) Icons.Rounded.SearchOff else Icons.Rounded.Inventory2,
                        title = if (filtered) "Tidak ada hasil" else "Belum ada laporan",
                        message = if (filtered) "Coba ubah kata kunci atau atur ulang filter."
                        else "Laporan barang hilang dan temuan akan muncul di sini.",
                    )
                }
            }

            items(state.reports, key = { it.id }) { report ->
                ReportCard(
                    report = report,
                    onClick = { onOpenReport(report.id) },
                    modifier = Modifier.animateItem(),
                    isMine = report.isOwnedBy(state.user?.id),
                )
            }
        }
    }

    if (showFilters) {
        FilterSheet(state.filter, viewModel, onDismiss = { showFilters = false })
    }
    if (showCreateSheet) {
        CreateTypeSheet(
            onDismiss = { showCreateSheet = false },
            onPick = { showCreateSheet = false; onCreate(it) },
        )
    }
}

@Composable
private fun FilterButton(activeCount: Int, onClick: () -> Unit) {
    BadgedBox(badge = { if (activeCount > 0) Badge { Text("$activeCount") } }) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, FoundIt.colors.separator, CircleShape),
        ) {
            Icon(
                Icons.Rounded.Tune,
                contentDescription = if (activeCount > 0) "Filter, $activeCount aktif" else "Filter",
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun CreateFab(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier
            .pressScale(interaction, 0.94f)
            .shadow(8.dp, CircleShape)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .heightIn(min = 54.dp)
            .padding(horizontal = 22.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Add, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
        Spacer(Modifier.width(6.dp))
        Text("Lapor", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimary)
    }
}

@Composable
private fun ActiveFilterChips(filter: FeedFilter, vm: FeedViewModel) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (filter.status != StatusFilter.ACTIVE) item { RemovableChip(filter.status.label) { vm.onStatusChange(StatusFilter.ACTIVE) } }
        items(filter.categories.toList()) { c -> RemovableChip(c.label) { vm.onToggleCategory(c) } }
        filter.building?.let { b -> item { RemovableChip(b.label) { vm.onBuildingChange(null) } } }
        if (filter.dateRange != DateRange.ALL) item { RemovableChip(filter.dateRange.label) { vm.onDateRangeChange(DateRange.ALL) } }
    }
}

@Composable
private fun RemovableChip(label: String, onRemove: () -> Unit) {
    Row(
        Modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
            .clickable(role = Role.Button, onClick = onRemove)
            .heightIn(min = 34.dp)
            .padding(start = 12.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(4.dp))
        Icon(Icons.Rounded.Close, contentDescription = "Hapus filter $label", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun FilterSheet(filter: FeedFilter, vm: FeedViewModel, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 16.dp)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = vm::resetAdvanced, enabled = filter.advancedCount > 0) { Text("Atur ulang") }
                Text("Filter", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                TextButton(onClick = onDismiss) { Text("Selesai", style = MaterialTheme.typography.titleSmall) }
            }
            Spacer(Modifier.height(12.dp))

            SheetLabel("Status")
            SegmentedControl(
                options = StatusFilter.entries.map { it.label },
                selectedIndex = filter.status.ordinal,
                onSelect = { vm.onStatusChange(StatusFilter.entries[it]) },
                modifier = Modifier.padding(horizontal = 16.dp),
            )

            SheetLabel("Waktu kejadian")
            SegmentedControl(
                options = DateRange.entries.map { it.label },
                selectedIndex = filter.dateRange.ordinal,
                onSelect = { vm.onDateRangeChange(DateRange.entries[it]) },
                modifier = Modifier.padding(horizontal = 16.dp),
            )

            SheetLabel("Kategori")
            FlowRow(
                Modifier.padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Category.entries.forEach { c ->
                    CategoryChip(c, selected = c in filter.categories, onClick = { vm.onToggleCategory(c) })
                }
            }

            SheetLabel("Lokasi")
            GroupedSection {
                GroupedRow(
                    title = "Semua lokasi",
                    onClick = { vm.onBuildingChange(null) },
                    trailing = { if (filter.building == null) CheckMark() },
                )
                Building.entries.forEach { b ->
                    RowDivider()
                    GroupedRow(
                        title = b.label,
                        onClick = { vm.onBuildingChange(b) },
                        trailing = { if (filter.building == b) CheckMark() },
                    )
                }
            }
        }
    }
}

@Composable
private fun SheetLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = FoundIt.colors.secondaryLabel,
        modifier = Modifier.padding(start = 20.dp, top = 24.dp, bottom = 8.dp),
    )
}

@Composable
private fun CheckMark() =
    Icon(Icons.Rounded.Check, contentDescription = "Dipilih", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))

@Composable
fun CategoryChip(category: Category, selected: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        Modifier
            .pressScale(interaction, 0.95f)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.surface)
            .clickable(interactionSource = interaction, indication = null, role = Role.Checkbox, onClick = onClick)
            .heightIn(min = 40.dp)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(category.icon, contentDescription = null, tint = if (selected) MaterialTheme.colorScheme.surface else FoundIt.colors.secondaryLabel, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(category.label, style = MaterialTheme.typography.labelMedium, color = if (selected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurface)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateTypeSheet(onDismiss: () -> Unit, onPick: (ReportType) -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.background) {
        Column(Modifier.navigationBarsPadding().padding(bottom = 24.dp)) {
            Text(
                "Apa yang ingin kamu laporkan?",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            )
            Spacer(Modifier.height(12.dp))
            GroupedSection {
                GroupedRow(
                    title = "Saya kehilangan barang",
                    subtitle = "Dapat kabar saat ada temuan yang cocok",
                    icon = Icons.Rounded.SearchOff,
                    showChevron = true,
                    onClick = { onPick(ReportType.LOST) },
                )
                RowDivider(60.dp)
                GroupedRow(
                    title = "Saya menemukan barang",
                    subtitle = "Kembalikan tanpa membagikan nomor HP",
                    icon = Icons.Rounded.Inventory2,
                    showChevron = true,
                    onClick = { onPick(ReportType.FOUND) },
                )
            }
        }
    }
}

