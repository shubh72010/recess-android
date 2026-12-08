package com.recess.app.domain

import com.recess.app.data.db.FoodItemEntity
import com.recess.app.data.db.OrderEntity
import com.recess.app.data.db.OrderItemEntity
import com.recess.app.domain.payment.PaymentProvider
import com.recess.app.domain.payment.PaymentRequest
import com.recess.app.domain.payment.PaymentResult
import java.util.UUID

/** The narrow storage contract the trusted order logic needs. Swappable for a server client. */
interface OrderDataSource {
    suspend fun findByRequestId(requestId: String): OrderEntity?
    suspend fun order(id: String): OrderEntity?
    suspend fun findByToken(token: String): OrderEntity?
    suspend fun insertOrder(order: OrderEntity, items: List<OrderItemEntity>)
    suspend fun menuItems(ids: List<String>): List<FoodItemEntity>
    suspend fun areLinked(parentId: String, studentId: String): Boolean
    suspend fun isStaff(accountId: String): Boolean
    suspend fun transition(orderId: String, expected: OrderStatus, next: OrderStatus, now: Long): Int
    suspend fun markCollected(token: String, now: Long): Int
}

data class PlaceOrderRequest(
    val parentId: String,
    val studentId: String,
    /** Keyed by item and chosen size so the same shirt in two sizes stays two lines. */
    val quantities: Map<CartKey, Int>,
    val clientRequestId: String,
    val note: String? = null,
)

sealed interface PlaceOrderResult {
    data class Placed(val orderId: String, val totalPaise: Int, val collectionToken: String) : PlaceOrderResult

    /** The same checkout was submitted twice; the original order is returned instead of charging again. */
    data class Duplicate(val orderId: String, val collectionToken: String) : PlaceOrderResult
    data class Rejected(val message: String, val reason: Reason) : PlaceOrderResult

    enum class Reason { EMPTY_CART, INVALID_QUANTITY, INVALID_SIZE, ITEM_UNAVAILABLE, NOT_LINKED, PAYMENT_DECLINED }
}

sealed interface CollectResult {
    data class Collected(val order: OrderEntity) : CollectResult
    data object UnknownToken : CollectResult
    data object NotReady : CollectResult
    data object AlreadyCollected : CollectResult
    data object Unauthorized : CollectResult
}

/**
 * Owns all order rules: re-prices against the catalogue, charges through the payment provider,
 * writes name/price snapshots, and only allows legal status moves.
 */
class OrderService(
    private val data: OrderDataSource,
    private val payments: PaymentProvider,
    private val now: () -> Long = System::currentTimeMillis,
    private val newId: () -> String = { UUID.randomUUID().toString() },
    private val newToken: () -> String = { CollectionTokens.generate() },
) {

    suspend fun placeOrder(request: PlaceOrderRequest): PlaceOrderResult {
        if (request.quantities.isEmpty()) {
            return PlaceOrderResult.Rejected("Your cart is empty.", PlaceOrderResult.Reason.EMPTY_CART)
        }
        if (request.quantities.values.any { it !in 1..Cart.MAX_QUANTITY }) {
            return PlaceOrderResult.Rejected("Quantity must be between 1 and ${Cart.MAX_QUANTITY}.", PlaceOrderResult.Reason.INVALID_QUANTITY)
        }

        // Idempotency: a retried checkout returns the first order instead of charging twice.
        data.findByRequestId(request.clientRequestId)?.let { existing ->
            return PlaceOrderResult.Duplicate(existing.id, existing.collectionToken)
        }

        if (!data.areLinked(request.parentId, request.studentId)) {
            return PlaceOrderResult.Rejected("That student is not linked to this parent account.", PlaceOrderResult.Reason.NOT_LINKED)
        }

        val catalogue = data.menuItems(request.quantities.keys.map { it.foodItemId }.distinct()).associateBy { it.id }
        if (catalogue.size != request.quantities.keys.map { it.foodItemId }.distinct().size) {
            return PlaceOrderResult.Rejected("An item is no longer on the menu.", PlaceOrderResult.Reason.ITEM_UNAVAILABLE)
        }
        val unavailable = catalogue.values.firstOrNull { !it.isAvailable }
        if (unavailable != null) {
            return PlaceOrderResult.Rejected("${unavailable.name} is sold out right now.", PlaceOrderResult.Reason.ITEM_UNAVAILABLE)
        }
        val badSize = request.quantities.keys.firstOrNull { key ->
            val item = catalogue.getValue(key.foodItemId)
            key.size != null && key.size !in item.sizes || item.sizes.isNotEmpty() && key.size == null
        }
        if (badSize != null) {
            return PlaceOrderResult.Rejected(
                "Choose a valid size for ${catalogue.getValue(badSize.foodItemId).name}.",
                PlaceOrderResult.Reason.INVALID_SIZE,
            )
        }

        // Prices always come from the catalogue, never from the client.
        val lines = request.quantities.map { (key, quantity) ->
            val item = catalogue.getValue(key.foodItemId)
            OrderItemEntity(
                id = newId(),
                orderId = "",
                foodItemId = item.id,
                itemNameSnapshot = item.name,
                unitPricePaise = item.pricePaise,
                size = key.size,
                quantity = quantity,
                subtotalPaise = item.pricePaise * quantity,
            )
        }
        val total = lines.sumOf { it.subtotalPaise }

        val orderId = newId()
        val payment = payments.charge(
            PaymentRequest(
                idempotencyKey = request.clientRequestId,
                amountPaise = total,
                description = "Recess cafeteria order",
            ),
        )
        if (payment is PaymentResult.Declined) {
            return PlaceOrderResult.Rejected("Payment declined: ${payment.reason}", PlaceOrderResult.Reason.PAYMENT_DECLINED)
        }
        val reference = (payment as PaymentResult.Approved).reference

        val timestamp = now()
        // shortcut: token collisions are not retried; 33M-code space is ample for a single-school app.
        val token = newToken()
        val order = OrderEntity(
            id = orderId,
            parentId = request.parentId,
            studentId = request.studentId,
            totalPaise = total,
            paymentStatus = PaymentStatus.PAID,
            paymentMethod = if (payments.isSimulated) PAYMENT_METHOD_MOCK else PAYMENT_METHOD_GATEWAY,
            paymentReference = reference,
            orderStatus = OrderStatus.PLACED,
            collectionToken = token,
            tokenUsedAt = null,
            clientRequestId = request.clientRequestId,
            note = request.note?.takeIf { it.isNotBlank() },
            createdAt = timestamp,
            updatedAt = timestamp,
        )
        data.insertOrder(order, lines.map { it.copy(orderId = orderId) })
        return PlaceOrderResult.Placed(orderId, total, token)
    }

    suspend fun advance(orderId: String, target: OrderStatus, actorRole: Role): Result<Unit> {
        val order = data.order(orderId)
            ?: return Result.failure(IllegalStateException("Order not found."))
        if (target == OrderStatus.COLLECTED) {
            return Result.failure(IllegalStateException("Collect via token verification, not a status change."))
        }
        if (!OrderWorkflow.canTransition(order.orderStatus, target, actorRole)) {
            return Result.failure(IllegalStateException("Cannot move ${order.orderStatus.label} to ${target.label}."))
        }
        val changed = data.transition(order.id, order.orderStatus, target, now())
        return if (changed == 1) Result.success(Unit)
        else Result.failure(IllegalStateException("Order changed elsewhere. Refresh and try again."))
    }

    suspend fun cancelByParent(orderId: String, parentId: String): Result<Unit> {
        val order = data.order(orderId)
            ?: return Result.failure(IllegalStateException("Order not found."))
        if (order.parentId != parentId) return Result.failure(IllegalStateException("This order belongs to another parent."))
        if (!OrderWorkflow.canTransition(order.orderStatus, OrderStatus.CANCELLED, Role.PARENT)) {
            return Result.failure(IllegalStateException("The cafeteria has already started this order."))
        }
        val changed = data.transition(order.id, order.orderStatus, OrderStatus.CANCELLED, now())
        return if (changed == 1) Result.success(Unit)
        else Result.failure(IllegalStateException("Order changed elsewhere. Refresh and try again."))
    }

    suspend fun collect(token: String, staffId: String): CollectResult {
        if (!data.isStaff(staffId)) return CollectResult.Unauthorized
        val normalized = CollectionTokens.normalize(token)
        val order = data.findByToken(normalized) ?: return CollectResult.UnknownToken
        if (order.tokenUsedAt != null || order.orderStatus == OrderStatus.COLLECTED) return CollectResult.AlreadyCollected
        if (order.orderStatus != OrderStatus.READY) return CollectResult.NotReady
        val changed = data.markCollected(normalized, now())
        return if (changed == 1) CollectResult.Collected(order)
        else CollectResult.AlreadyCollected
    }

    companion object {
        const val PAYMENT_METHOD_MOCK = "MOCK_SIMULATED"
        const val PAYMENT_METHOD_GATEWAY = "GATEWAY"
    }
}
