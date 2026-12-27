package com.leprompt.foundit.ui.screens.feed

import com.leprompt.foundit.data.repository.NotificationRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leprompt.foundit.data.model.Building
import com.leprompt.foundit.data.model.Category
import com.leprompt.foundit.data.model.DateRange
import com.leprompt.foundit.data.model.Report
import com.leprompt.foundit.data.model.ReportType
import com.leprompt.foundit.data.model.User
import com.leprompt.foundit.data.repository.ReportRepository
import com.leprompt.foundit.data.repository.UserRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.util.concurrent.TimeUnit

enum class StatusFilter(val label: String) { ACTIVE("Aktif"), RESOLVED("Selesai") }

data class FeedFilter(
    val type: ReportType? = null,
    val query: String = "",
    val status: StatusFilter = StatusFilter.ACTIVE,
    val categories: Set<Category> = emptySet(),
    val building: Building? = null,
    val dateRange: DateRange = DateRange.ALL,
) {
    /** Jumlah filter lanjutan yang aktif (untuk lencana di ikon filter). */
    val advancedCount: Int
        get() = listOf(
            status != StatusFilter.ACTIVE,
            categories.isNotEmpty(),
            building != null,
            dateRange != DateRange.ALL,
        ).count { it }
}

data class FeedUiState(
    val isLoading: Boolean = true,
    val user: User? = null,
    val filter: FeedFilter = FeedFilter(),
    val reports: List<Report> = emptyList(),
    val totalActive: Int = 0,
    val unreadCount: Int = 0,
)

@OptIn(ExperimentalCoroutinesApi::class)
class FeedViewModel(
    reports: ReportRepository,
    users: UserRepository,
    notifications: NotificationRepository,
) : ViewModel() {

    private val filter = MutableStateFlow(FeedFilter())

    private val unread = users.currentUser.flatMapLatest { user ->
        user?.let { notifications.observeUnreadCount(it.id) } ?: flowOf(0)
    }

    val uiState: StateFlow<FeedUiState> = combine(
        reports.observeReports(), users.currentUser, filter, unread,
    ) { all, user, f, unreadCount ->
        val visible = all.filterNot { it.isHidden }
        FeedUiState(
            isLoading = false,
            user = user,
            filter = f,
            reports = applyFilter(visible, f),
            totalActive = visible.count { it.isActive },
            unreadCount = unreadCount,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FeedUiState())

    fun onQueryChange(q: String) = filter.update { it.copy(query = q) }
    fun onTypeChange(type: ReportType?) = filter.update { it.copy(type = type) }
    fun onStatusChange(s: StatusFilter) = filter.update { it.copy(status = s) }
    fun onToggleCategory(c: Category) = filter.update {
        it.copy(categories = if (c in it.categories) it.categories - c else it.categories + c)
    }
    fun onBuildingChange(b: Building?) = filter.update { it.copy(building = b) }
    fun onDateRangeChange(d: DateRange) = filter.update { it.copy(dateRange = d) }
    fun resetAdvanced() = filter.update { FeedFilter(type = it.type, query = it.query) }

    companion object {
        /** Semua filter diterapkan bersamaan — fungsi murni agar mudah diuji. */
        fun applyFilter(list: List<Report>, f: FeedFilter, now: Long = System.currentTimeMillis()): List<Report> {
            val minTime = f.dateRange.days?.let { now - TimeUnit.DAYS.toMillis(it.toLong()) }
            val q = f.query.trim().lowercase()
            return list
                .asSequence()
                .filter { f.type == null || it.type == f.type }
                .filter {
                    when (f.status) {
                        StatusFilter.ACTIVE -> it.isActive
                        StatusFilter.RESOLVED -> !it.isActive
                    }
                }
                .filter { f.categories.isEmpty() || it.category in f.categories }
                .filter { b -> f.building?.let { b.building == it } ?: true }
                .filter { r -> minTime?.let { r.occurredAt >= it } ?: true }
                .filter {
                    q.isEmpty() || it.description.lowercase().contains(q) ||
                        it.category.label.lowercase().contains(q) || it.building.label.lowercase().contains(q)
                }
                .sortedByDescending { it.createdAt }
                .toList()
        }
    }
}
