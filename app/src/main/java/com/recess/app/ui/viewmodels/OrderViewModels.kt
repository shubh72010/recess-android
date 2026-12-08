package com.recess.app.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.recess.app.domain.OrderStatus
import com.recess.app.data.db.OrderWithItems
import com.recess.app.domain.CollectResult
import com.recess.app.domain.OrderService
import com.recess.app.domain.PaymentStatus
import com.recess.app.domain.Role
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OrderRow(
    val id: String,
    val status: OrderStatus,
    val paymentStatus: PaymentStatus,
    val totalPaise: Int,
    val itemCount: Int,
    val summary: String,
    val studentName: String,
    val parentName: String,
    val createdAt: Long,
    val collectionToken: String,
)

data class OrderListUi(
    val loading: Boolean = true,
    val rows: List<OrderRow> = emptyList(),
    val busy: Boolean = false,
    val notice: String? = null,
    val error: String? = null,
)

private fun OrderWithItems.toRow(names: Map<String, String>) = OrderRow(
    id = order.id,
    status = order.orderStatus,
    paymentStatus = order.paymentStatus,
    totalPaise = order.totalPaise,
    itemCount = items.sumOf { it.quantity },
    summary = items.joinToString { "${it.quantity}× ${it.itemNameSnapshot}${it.size?.let { s -> " ($s)" } ?: ""}" },
    studentName = names[order.studentId] ?: "Unknown student",
    parentName = names[order.parentId] ?: "Unknown parent",
    createdAt = order.createdAt,
    collectionToken = order.collectionToken,
)

class OrderListViewModel(
    private val service: OrderService,
    source: Flow<List<OrderWithItems>>,
    names: Flow<Map<String, String>>,
) : ViewModel() {

    private data class Feedback(val busy: Boolean = false, val notice: String? = null, val error: String? = null)

    private val feedback = MutableStateFlow(Feedback())

    val ui: StateFlow<OrderListUi> = combine(source, names, feedback) { orders, nameMap, state ->
        OrderListUi(
            loading = false,
            rows = orders.map { it.toRow(nameMap) },
            busy = state.busy,
            notice = state.notice,
            error = state.error,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), OrderListUi())

    fun dismissFeedback() = feedback.update { Feedback() }

    fun advance(orderId: String, target: OrderStatus, role: Role) = run {
        feedback.update { it.copy(busy = true) }
        viewModelScope.launch {
            service.advance(orderId, target, role)
                .onSuccess { feedback.update { Feedback(notice = "Order moved to ${target.label}.") } }
                .onFailure { e -> feedback.update { Feedback(error = e.message) } }
        }
    }

    fun cancel(orderId: String, parentId: String) = run {
        feedback.update { it.copy(busy = true) }
        viewModelScope.launch {
            service.cancelByParent(orderId, parentId)
                .onSuccess { feedback.update { Feedback(notice = "Order cancelled.") } }
                .onFailure { e -> feedback.update { Feedback(error = e.message) } }
        }
    }

    fun collect(token: String, staffId: String) {
        if (token.isBlank()) {
            feedback.value = Feedback(error = "Enter the student's collection code.")
            return
        }
        feedback.update { it.copy(busy = true) }
        viewModelScope.launch {
            feedback.value = when (val result = service.collect(token, staffId)) {
                is CollectResult.Collected -> Feedback(
                    notice = "Collected. Token ${result.order.collectionToken} is now used.",
                )
                CollectResult.UnknownToken -> Feedback(error = "No order matches that code.")
                CollectResult.NotReady -> Feedback(error = "That order is not ready for collection yet.")
                CollectResult.AlreadyCollected -> Feedback(error = "That code was already used.")
                CollectResult.Unauthorized -> Feedback(error = "Only cafeteria staff can verify collection codes.")
            }
        }
    }
}

data class OrderDetailUi(
    val loading: Boolean = true,
    val order: OrderWithItems? = null,
    val studentName: String = "",
    val parentName: String = "",
    val busy: Boolean = false,
    val notice: String? = null,
    val error: String? = null,
)

class OrderDetailViewModel(
    private val service: OrderService,
    source: Flow<OrderWithItems?>,
    names: Flow<Map<String, String>>,
) : ViewModel() {

    private val feedback = MutableStateFlow(Feedback())

    private data class Feedback(val busy: Boolean = false, val notice: String? = null, val error: String? = null)

    val ui: StateFlow<OrderDetailUi> = combine(source, names, feedback) { order, nameMap, state ->
        OrderDetailUi(
            loading = false,
            order = order,
            studentName = order?.let { nameMap[it.order.studentId] } ?: "",
            parentName = order?.let { nameMap[it.order.parentId] } ?: "",
            busy = state.busy,
            notice = state.notice,
            error = state.error,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), OrderDetailUi())

    fun dismissFeedback() = feedback.update { Feedback() }

    fun advance(orderId: String, target: OrderStatus, role: Role) {
        feedback.update { it.copy(busy = true) }
        viewModelScope.launch {
            service.advance(orderId, target, role)
                .onSuccess { feedback.update { Feedback(notice = "Order moved to ${target.label}.") } }
                .onFailure { e -> feedback.update { Feedback(error = e.message) } }
        }
    }

    fun cancel(orderId: String, parentId: String) {
        feedback.update { it.copy(busy = true) }
        viewModelScope.launch {
            service.cancelByParent(orderId, parentId)
                .onSuccess { feedback.update { Feedback(notice = "Order cancelled.") } }
                .onFailure { e -> feedback.update { Feedback(error = e.message) } }
        }
    }

    fun collect(token: String, staffId: String) {
        feedback.update { it.copy(busy = true) }
        viewModelScope.launch {
            feedback.value = when (val result = service.collect(token, staffId)) {
                is CollectResult.Collected -> Feedback(notice = "Collected. Token ${result.order.collectionToken} is now used.")
                CollectResult.UnknownToken -> Feedback(error = "No order matches that code.")
                CollectResult.NotReady -> Feedback(error = "That order is not ready for collection yet.")
                CollectResult.AlreadyCollected -> Feedback(error = "That code was already used.")
                CollectResult.Unauthorized -> Feedback(error = "Only cafeteria staff can verify collection codes.")
            }
        }
    }
}
