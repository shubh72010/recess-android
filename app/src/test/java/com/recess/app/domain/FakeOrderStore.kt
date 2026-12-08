package com.recess.app.domain

import com.recess.app.data.db.FoodItemEntity
import com.recess.app.data.db.OrderEntity
import com.recess.app.data.db.OrderItemEntity

class FakeOrderStore : OrderDataSource {
    val orders = LinkedHashMap<String, OrderEntity>()
    val items = mutableListOf<OrderItemEntity>()
    val menu = LinkedHashMap<String, FoodItemEntity>()
    var linked = true
    var staffIds = setOf("staff-1")

    fun foodItem(id: String, pricePaise: Int, available: Boolean = true, sizes: List<String> = emptyList()) = FoodItemEntity(
        id = id,
        name = id.replaceFirstChar { it.uppercase() },
        description = "test item",
        categoryId = "cat",
        pricePaise = pricePaise,
        isAvailable = available,
        sizes = sizes,
        createdAt = 0,
        updatedAt = 0,
    )

    override suspend fun findByRequestId(requestId: String): OrderEntity? =
        orders.values.firstOrNull { it.clientRequestId == requestId }

    override suspend fun order(id: String): OrderEntity? = orders[id]

    override suspend fun findByToken(token: String): OrderEntity? =
        orders.values.firstOrNull { it.collectionToken == token }

    override suspend fun insertOrder(order: OrderEntity, items: List<OrderItemEntity>) {
        require(orders.values.none { it.clientRequestId == order.clientRequestId }) { "duplicate request id" }
        orders[order.id] = order
        this.items += items
    }

    override suspend fun menuItems(ids: List<String>): List<FoodItemEntity> = ids.mapNotNull { menu[it] }

    override suspend fun areLinked(parentId: String, studentId: String): Boolean = linked

    override suspend fun isStaff(accountId: String): Boolean = accountId in staffIds

    override suspend fun transition(orderId: String, expected: OrderStatus, next: OrderStatus, now: Long): Int {
        val existing = orders[orderId] ?: return 0
        if (existing.orderStatus != expected) return 0
        orders[orderId] = existing.copy(orderStatus = next, updatedAt = now)
        return 1
    }

    override suspend fun markCollected(token: String, now: Long): Int {
        val existing = orders.values.firstOrNull { it.collectionToken == token } ?: return 0
        if (existing.tokenUsedAt != null || existing.orderStatus != OrderStatus.READY) return 0
        orders[existing.id] = existing.copy(orderStatus = OrderStatus.COLLECTED, tokenUsedAt = now, updatedAt = now)
        return 1
    }
}

class FakePayment(private val decline: Boolean = false) : com.recess.app.domain.payment.PaymentProvider {
    override val isSimulated = true
    override suspend fun charge(request: com.recess.app.domain.payment.PaymentRequest) =
        if (decline) com.recess.app.domain.payment.PaymentResult.Declined("declined for test")
        else com.recess.app.domain.payment.PaymentResult.Approved("SIM-TEST")
}
