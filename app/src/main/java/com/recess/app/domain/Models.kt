package com.recess.app.domain

import kotlin.math.abs

enum class Role { STUDENT, PARENT, STAFF }

enum class OrderStatus {
    PENDING_PAYMENT, PLACED, ACCEPTED, PREPARING, READY, COLLECTED, CANCELLED;

    val label: String
        get() = when (this) {
            PENDING_PAYMENT -> "Pending payment"
            PLACED -> "Placed"
            ACCEPTED -> "Accepted"
            PREPARING -> "Preparing"
            READY -> "Ready for pickup"
            COLLECTED -> "Collected"
            CANCELLED -> "Cancelled"
        }

    /** Orders the student/parent still cares about. */
    val isOpen: Boolean
        get() = this == PENDING_PAYMENT || this == PLACED || this == ACCEPTED || this == PREPARING || this == READY
}

enum class PaymentStatus { UNPAID, PAID, REFUNDED, FAILED }

data class Account(
    val id: String,
    val name: String,
    val email: String?,
    val role: Role,
    val subtitle: String,
)

/** Money is stored in paise so totals never drift. */
fun formatPaise(paise: Int): String {
    val sign = if (paise < 0) "-" else ""
    val abs = abs(paise)
    val rupees = abs / 100
    val fraction = abs % 100
    return if (fraction == 0) "$sign₹$rupees" else "$sign₹$rupees.${fraction.toString().padStart(2, '0')}"
}
