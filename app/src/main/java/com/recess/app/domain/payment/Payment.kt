package com.recess.app.domain.payment

/** Swap this for a real gateway client later; the app never trusts a client-reported "paid". */
interface PaymentProvider {
    val isSimulated: Boolean
    suspend fun charge(request: PaymentRequest): PaymentResult
}

data class PaymentRequest(
    val idempotencyKey: String,
    val amountPaise: Int,
    val description: String,
)

sealed interface PaymentResult {
    data class Approved(val reference: String) : PaymentResult
    data class Declined(val reason: String) : PaymentResult
}

/**
 * Offline simulator. Clearly marked as simulated through [isSimulated] and the `SIM-` reference prefix.
 * No money moves and nothing talks to a network.
 */
class MockPaymentProvider(
    private val delayMillis: Long = 650,
    private val forceDecline: Boolean = false,
) : PaymentProvider {

    override val isSimulated: Boolean = true

    override suspend fun charge(request: PaymentRequest): PaymentResult {
        kotlinx.coroutines.delay(delayMillis)
        if (forceDecline) return PaymentResult.Declined("Simulated card decline")
        if (request.amountPaise <= 0) return PaymentResult.Declined("Nothing to pay")
        return PaymentResult.Approved("SIM-${request.idempotencyKey.take(8).uppercase()}")
    }
}
