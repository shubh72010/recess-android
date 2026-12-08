package com.recess.app.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OrderWorkflowTest {

    @Test
    fun `staff walk the order forward one step at a time`() {
        assertTrue(OrderWorkflow.canTransition(OrderStatus.PLACED, OrderStatus.ACCEPTED, Role.STAFF))
        assertTrue(OrderWorkflow.canTransition(OrderStatus.ACCEPTED, OrderStatus.PREPARING, Role.STAFF))
        assertTrue(OrderWorkflow.canTransition(OrderStatus.PREPARING, OrderStatus.READY, Role.STAFF))

        assertFalse(OrderWorkflow.canTransition(OrderStatus.PLACED, OrderStatus.READY, Role.STAFF))
        assertFalse(OrderWorkflow.canTransition(OrderStatus.PLACED, OrderStatus.PREPARING, Role.STAFF))
        assertFalse(OrderWorkflow.canTransition(OrderStatus.COLLECTED, OrderStatus.PLACED, Role.STAFF))
        assertFalse(OrderWorkflow.canTransition(OrderStatus.CANCELLED, OrderStatus.PLACED, Role.STAFF))
    }

    @Test
    fun `collection is not a status button`() {
        assertFalse(OrderStatus.COLLECTED in OrderWorkflow.allowedTransitions(OrderStatus.READY, Role.STAFF))
    }

    @Test
    fun `parents can only cancel early orders`() {
        assertTrue(OrderWorkflow.canTransition(OrderStatus.PLACED, OrderStatus.CANCELLED, Role.PARENT))
        assertFalse(OrderWorkflow.canTransition(OrderStatus.PREPARING, OrderStatus.CANCELLED, Role.PARENT))
        assertFalse(OrderWorkflow.canTransition(OrderStatus.READY, OrderStatus.CANCELLED, Role.PARENT))
        assertFalse(OrderWorkflow.canTransition(OrderStatus.PLACED, OrderStatus.ACCEPTED, Role.PARENT))
    }

    @Test
    fun `students and finished orders have no actions`() {
        assertTrue(OrderWorkflow.allowedTransitions(OrderStatus.READY, Role.STUDENT).isEmpty())
        assertTrue(OrderWorkflow.allowedTransitions(OrderStatus.COLLECTED, Role.STAFF).isEmpty())
        assertTrue(OrderWorkflow.allowedTransitions(OrderStatus.CANCELLED, Role.PARENT).isEmpty())
    }
}
