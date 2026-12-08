package com.recess.app.domain

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OrderServiceTest {

    private val store = FakeOrderStore()
    private val idSequence = generateSequence(1) { it + 1 }.map { "id-$it" }.iterator()
    private val tokenSequence = listOf("RC-AAAAA", "RC-BBBBB", "RC-CCCCC").iterator()

    private fun service(declinePayment: Boolean = false) = OrderService(
        data = store,
        payments = FakePayment(declinePayment),
        now = { 1_000L },
        newId = { idSequence.next() },
        newToken = { tokenSequence.next() },
    )

    private fun request(requestId: String = "req-1") = PlaceOrderRequest(
        parentId = "parent-1",
        studentId = "student-1",
        quantities = mapOf(CartKey("paneer-patty") to 2, CartKey("cold-coffee") to 1),
        clientRequestId = requestId,
    )

    @Test
    fun `prices come from the catalogue and snapshots are frozen`() = runBlocking {
        store.menu["paneer-patty"] = store.foodItem("paneer-patty", 4000)
        store.menu["cold-coffee"] = store.foodItem("cold-coffee", 4000)

        val result = service().placeOrder(request())

        assertTrue(result is PlaceOrderResult.Placed)
        result as PlaceOrderResult.Placed
        assertEquals(12_000, result.totalPaise)
        assertEquals(12_000, store.orders.getValue(result.orderId).totalPaise)
        assertEquals(PaymentStatus.PAID, store.orders.getValue(result.orderId).paymentStatus)
        assertEquals(OrderStatus.PLACED, store.orders.getValue(result.orderId).orderStatus)
        assertEquals(2, store.items.size)
        assertTrue(store.items.all { it.itemNameSnapshot.isNotBlank() })
        assertEquals(8000, store.items.first { it.foodItemId == "paneer-patty" }.subtotalPaise)
    }

    @Test
    fun `sold out items are rejected before payment`() = runBlocking {
        store.menu["paneer-patty"] = store.foodItem("paneer-patty", 4000, available = false)
        store.menu["cold-coffee"] = store.foodItem("cold-coffee", 4000)

        val result = service().placeOrder(request())

        assertTrue(result is PlaceOrderResult.Rejected)
        assertEquals(PlaceOrderResult.Reason.ITEM_UNAVAILABLE, (result as PlaceOrderResult.Rejected).reason)
        assertTrue(store.orders.isEmpty())
    }

    @Test
    fun `unknown menu item is rejected`() = runBlocking {
        store.menu["paneer-patty"] = store.foodItem("paneer-patty", 4000)
        val result = service().placeOrder(request())
        assertEquals(PlaceOrderResult.Reason.ITEM_UNAVAILABLE, (result as PlaceOrderResult.Rejected).reason)
    }

    @Test
    fun `unlinked student is rejected`() = runBlocking {
        store.menu["paneer-patty"] = store.foodItem("paneer-patty", 4000)
        store.menu["cold-coffee"] = store.foodItem("cold-coffee", 4000)
        store.linked = false

        val result = service().placeOrder(request())

        assertEquals(PlaceOrderResult.Reason.NOT_LINKED, (result as PlaceOrderResult.Rejected).reason)
        assertTrue(store.orders.isEmpty())
    }

    @Test
    fun `retried checkout cannot create a second order`() = runBlocking {
        store.menu["paneer-patty"] = store.foodItem("paneer-patty", 4000)
        store.menu["cold-coffee"] = store.foodItem("cold-coffee", 4000)
        val service = service()

        val first = service.placeOrder(request()) as PlaceOrderResult.Placed
        val second = service.placeOrder(request())

        assertTrue(second is PlaceOrderResult.Duplicate)
        assertEquals(first.orderId, (second as PlaceOrderResult.Duplicate).orderId)
        assertEquals(1, store.orders.size)
        assertEquals(2, store.items.size)
    }

    @Test
    fun `declined payment leaves no order behind`() = runBlocking {
        store.menu["paneer-patty"] = store.foodItem("paneer-patty", 4000)
        store.menu["cold-coffee"] = store.foodItem("cold-coffee", 4000)

        val result = service(declinePayment = true).placeOrder(request())

        assertEquals(PlaceOrderResult.Reason.PAYMENT_DECLINED, (result as PlaceOrderResult.Rejected).reason)
        assertTrue(store.orders.isEmpty())
    }

    @Test
    fun `empty cart and bad quantities are rejected`() = runBlocking {
        val empty = service().placeOrder(request().copy(quantities = emptyMap()))
        assertEquals(PlaceOrderResult.Reason.EMPTY_CART, (empty as PlaceOrderResult.Rejected).reason)

        val tooMany = service().placeOrder(
            request().copy(quantities = mapOf(CartKey("paneer-patty") to Cart.MAX_QUANTITY + 1)),
        )
        assertEquals(PlaceOrderResult.Reason.INVALID_QUANTITY, (tooMany as PlaceOrderResult.Rejected).reason)

        val zero = service().placeOrder(request().copy(quantities = mapOf(CartKey("paneer-patty") to 0)))
        assertEquals(PlaceOrderResult.Reason.INVALID_QUANTITY, (zero as PlaceOrderResult.Rejected).reason)
        assertTrue(store.orders.isEmpty())
    }

    @Test
    fun `parent can cancel only before the kitchen starts`() = runBlocking {
        store.menu["paneer-patty"] = store.foodItem("paneer-patty", 4000)
        store.menu["cold-coffee"] = store.foodItem("cold-coffee", 4000)
        val service = service()
        val placed = service.placeOrder(request()) as PlaceOrderResult.Placed

        assertTrue(service.cancelByParent(placed.orderId, "parent-1").isSuccess)
        assertEquals(OrderStatus.CANCELLED, store.orders.getValue(placed.orderId).orderStatus)

        assertTrue(service.cancelByParent(placed.orderId, "parent-1").isFailure)
    }

    @Test
    fun `another parent cannot cancel someone else's order`() = runBlocking {
        store.menu["paneer-patty"] = store.foodItem("paneer-patty", 4000)
        store.menu["cold-coffee"] = store.foodItem("cold-coffee", 4000)
        val service = service()
        val placed = service.placeOrder(request()) as PlaceOrderResult.Placed

        assertTrue(service.cancelByParent(placed.orderId, "parent-2").isFailure)
        assertEquals(OrderStatus.PLACED, store.orders.getValue(placed.orderId).orderStatus)
    }

    @Test
    fun `staff follow the legal status path and skip nothing`() = runBlocking {
        store.menu["paneer-patty"] = store.foodItem("paneer-patty", 4000)
        store.menu["cold-coffee"] = store.foodItem("cold-coffee", 4000)
        val service = service()
        val placed = service.placeOrder(request()) as PlaceOrderResult.Placed

        assertTrue(service.advance(placed.orderId, OrderStatus.READY, Role.STAFF).isFailure)
        assertTrue(service.advance(placed.orderId, OrderStatus.ACCEPTED, Role.STAFF).isSuccess)
        assertTrue(service.advance(placed.orderId, OrderStatus.PREPARING, Role.STAFF).isSuccess)
        assertTrue(service.advance(placed.orderId, OrderStatus.READY, Role.STAFF).isSuccess)
        assertTrue(service.advance(placed.orderId, OrderStatus.PREPARING, Role.STAFF).isFailure)

        // Collection is only through token verification.
        assertTrue(service.advance(placed.orderId, OrderStatus.COLLECTED, Role.STAFF).isFailure)
    }

    @Test
    fun `students can never change an order`() = runBlocking {
        store.menu["paneer-patty"] = store.foodItem("paneer-patty", 4000)
        store.menu["cold-coffee"] = store.foodItem("cold-coffee", 4000)
        val service = service()
        val placed = service.placeOrder(request()) as PlaceOrderResult.Placed

        assertTrue(service.advance(placed.orderId, OrderStatus.ACCEPTED, Role.STUDENT).isFailure)
        assertEquals(OrderStatus.PLACED, store.orders.getValue(placed.orderId).orderStatus)
    }

    @Test
    fun `collection code works once and only when ready`() = runBlocking {
        store.menu["paneer-patty"] = store.foodItem("paneer-patty", 4000)
        store.menu["cold-coffee"] = store.foodItem("cold-coffee", 4000)
        val service = service()
        val placed = service.placeOrder(request()) as PlaceOrderResult.Placed

        assertEquals(CollectResult.NotReady, service.collect(placed.collectionToken, "staff-1"))

        service.advance(placed.orderId, OrderStatus.ACCEPTED, Role.STAFF)
        service.advance(placed.orderId, OrderStatus.PREPARING, Role.STAFF)
        service.advance(placed.orderId, OrderStatus.READY, Role.STAFF)

        assertTrue(service.collect(placed.collectionToken, "staff-2") is CollectResult.Unauthorized)
        assertTrue(service.collect("rc-aaaaa", "staff-1") is CollectResult.Collected)
        assertEquals(CollectResult.AlreadyCollected, service.collect(placed.collectionToken, "staff-1"))
        assertEquals(OrderStatus.COLLECTED, store.orders.getValue(placed.orderId).orderStatus)
    }

    @Test
    fun `unknown collection code is reported`() = runBlocking {
        assertEquals(CollectResult.UnknownToken, service().collect("RC-ZZZZZ", "staff-1"))
        assertNull(store.orders["id-1"])
    }

    @Test
    fun `uniform sizes are required, validated and frozen on the line`() = runBlocking {
        store.menu["uniform-shirt"] = store.foodItem("uniform-shirt", 45000, sizes = listOf("32", "34"))

        val missing = service().placeOrder(
            request("req-1").copy(quantities = mapOf(CartKey("uniform-shirt") to 1)),
        )
        assertEquals(PlaceOrderResult.Reason.INVALID_SIZE, (missing as PlaceOrderResult.Rejected).reason)

        val wrong = service().placeOrder(
            request("req-2").copy(quantities = mapOf(CartKey("uniform-shirt", "99") to 1)),
        )
        assertEquals(PlaceOrderResult.Reason.INVALID_SIZE, (wrong as PlaceOrderResult.Rejected).reason)

        val twoSizes = service().placeOrder(
            request("req-3").copy(
                quantities = mapOf(CartKey("uniform-shirt", "32") to 1, CartKey("uniform-shirt", "34") to 2),
            ),
        )
        assertTrue(twoSizes is PlaceOrderResult.Placed)
        assertEquals(135_000, (twoSizes as PlaceOrderResult.Placed).totalPaise)
        assertEquals(2, store.items.size)
        assertEquals(setOf("32", "34"), store.items.mapNotNull { it.size }.toSet())
        assertEquals(2, store.items.first { it.size == "34" }.quantity)
    }
}
