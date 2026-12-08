package com.recess.app.domain

/** The only place that decides which order status changes are legal. */
object OrderWorkflow {

    fun allowedTransitions(from: OrderStatus, role: Role): List<OrderStatus> = when (role) {
        Role.STAFF -> when (from) {
            OrderStatus.PLACED -> listOf(OrderStatus.ACCEPTED, OrderStatus.CANCELLED)
            OrderStatus.ACCEPTED -> listOf(OrderStatus.PREPARING, OrderStatus.CANCELLED)
            OrderStatus.PREPARING -> listOf(OrderStatus.READY, OrderStatus.CANCELLED)
            // Handing over happens through single-use token verification, never a plain status button.
            OrderStatus.READY -> listOf(OrderStatus.CANCELLED)
            else -> emptyList()
        }
        // A parent may pull an order back only before the kitchen starts on it.
        Role.PARENT -> when (from) {
            OrderStatus.PENDING_PAYMENT, OrderStatus.PLACED -> listOf(OrderStatus.CANCELLED)
            else -> emptyList()
        }
        Role.STUDENT -> emptyList()
    }

    fun canTransition(from: OrderStatus, to: OrderStatus, role: Role): Boolean =
        to in allowedTransitions(from, role)
}
