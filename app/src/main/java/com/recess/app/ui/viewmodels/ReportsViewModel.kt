package com.recess.app.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.recess.app.data.db.StatusStat
import com.recess.app.data.db.TopItemStat
import com.recess.app.data.repo.OrderRepository
import com.recess.app.domain.OrderStatus
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.util.Calendar

data class ReportsUi(
    val loading: Boolean = true,
    val orderCount: Int = 0,
    val revenuePaise: Int = 0,
    val openCount: Int = 0,
    val readyCount: Int = 0,
    val collectedCount: Int = 0,
    val cancelledCount: Int = 0,
    val topItems: List<TopItemStat> = emptyList(),
    val stats: List<StatusStat> = emptyList(),
)

private fun startOfToday(): Long = Calendar.getInstance().apply {
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
}.timeInMillis

class ReportsViewModel(repository: OrderRepository) : ViewModel() {

    private val since = startOfToday()

    val ui: StateFlow<ReportsUi> = combine(
        repository.observeStatusStats(since),
        repository.observeTopItems(since),
    ) { stats, top ->
        val byStatus = stats.associate { it.status to it }
        fun count(status: OrderStatus) = byStatus[status.name]?.count ?: 0
        val cancelled = count(OrderStatus.CANCELLED)
        ReportsUi(
            loading = false,
            orderCount = stats.sumOf { it.count },
            // Cancelled orders are refunded in the simulator, so they are not revenue.
            revenuePaise = stats.filterNot { it.status == OrderStatus.CANCELLED.name }.sumOf { it.revenuePaise },
            openCount = count(OrderStatus.PLACED) + count(OrderStatus.ACCEPTED) +
                count(OrderStatus.PREPARING) + count(OrderStatus.READY),
            readyCount = count(OrderStatus.READY),
            collectedCount = count(OrderStatus.COLLECTED),
            cancelledCount = cancelled,
            topItems = top,
            stats = stats,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReportsUi())
}
