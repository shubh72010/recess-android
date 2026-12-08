package com.recess.app.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.recess.app.data.db.StudentEntity
import com.recess.app.data.repo.AccountRepository
import com.recess.app.data.repo.MenuRepository
import com.recess.app.domain.CartKey
import com.recess.app.domain.CartStore
import com.recess.app.domain.PlaceOrderRequest
import com.recess.app.domain.PlaceOrderResult
import com.recess.app.domain.OrderService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class CheckoutLine(
    val foodItemId: String,
    val name: String,
    val unitPricePaise: Int,
    val quantity: Int,
    val available: Boolean,
    val subtotalPaise: Int,
    val size: String? = null,
)

data class CheckoutUi(
    val loading: Boolean = true,
    val children: List<StudentEntity> = emptyList(),
    val selectedChildId: String? = null,
    val lines: List<CheckoutLine> = emptyList(),
    val note: String = "",
    val totalPaise: Int = 0,
    val blocked: Boolean = true,
    val submitting: Boolean = false,
    val error: String? = null,
) {
    val selectedChild: StudentEntity? get() = children.firstOrNull { it.id == selectedChildId }
    val unavailableNames: List<String> = lines.filterNot { it.available }.map { it.name }
}

class CheckoutViewModel(
    private val parentId: String,
    private val accounts: AccountRepository,
    private val menu: MenuRepository,
    private val orderService: OrderService,
    private val cartStore: CartStore,
) : ViewModel() {

    private data class Form(
        val selectedChildId: String? = null,
        val note: String = "",
        val submitting: Boolean = false,
        val error: String? = null,
    )

    private val form = MutableStateFlow(Form())

    /** One idempotency key per checkout attempt; a retry can never create a second order. */
    private var requestId: String = UUID.randomUUID().toString()

    private val _placedOrderId = MutableStateFlow<String?>(null)
    val placedOrderId: StateFlow<String?> = _placedOrderId.asStateFlow()

    val ui: StateFlow<CheckoutUi> = combine(
        cartStore.cart,
        menu.observeItems(),
        accounts.observeLinkedStudents(parentId),
        form,
    ) { cart, items, children, state ->
        val byId = items.associateBy { it.id }
        val lines = cart.lines.map { line ->
            val live = byId[line.foodItemId]
            if (live == null) {
                CheckoutLine(line.foodItemId, line.name, line.unitPricePaise, line.quantity, false, line.subtotalPaise, line.size)
            } else {
                CheckoutLine(live.id, live.name, live.pricePaise, line.quantity, live.isAvailable, live.pricePaise * line.quantity, line.size)
            }
        }
        val selected = state.selectedChildId ?: children.firstOrNull()?.id
        CheckoutUi(
            loading = false,
            children = children,
            selectedChildId = selected,
            lines = lines,
            note = state.note,
            totalPaise = lines.sumOf { it.subtotalPaise },
            blocked = lines.isEmpty() || lines.any { !it.available },
            submitting = state.submitting,
            error = state.error,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CheckoutUi())

    fun selectChild(studentId: String) = form.update { it.copy(selectedChildId = studentId) }

    fun updateNote(note: String) = form.update { it.copy(note = note.take(140)) }

    fun submit() {
        val state = ui.value
        val childId = state.selectedChildId ?: run {
            form.update { it.copy(error = "Choose which child this order is for.") }
            return
        }
        if (state.lines.isEmpty() || state.submitting) return
        viewModelScope.launch {
            form.update { it.copy(submitting = true, error = null) }
            val result = orderService.placeOrder(
                PlaceOrderRequest(
                    parentId = parentId,
                    studentId = childId,
                    quantities = state.lines.associate { CartKey(it.foodItemId, it.size) to it.quantity },
                    clientRequestId = requestId,
                    note = state.note,
                ),
            )
            form.update { it.copy(submitting = false) }
            when (result) {
                is PlaceOrderResult.Placed -> {
                    cartStore.clear()
                    _placedOrderId.value = result.orderId
                }
                is PlaceOrderResult.Duplicate -> {
                    cartStore.clear()
                    _placedOrderId.value = result.orderId
                }
                is PlaceOrderResult.Rejected -> form.update { it.copy(error = result.message) }
            }
        }
    }

    fun onErrorShown() = form.update { it.copy(error = null) }
}
