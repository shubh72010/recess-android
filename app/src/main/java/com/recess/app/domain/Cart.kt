package com.recess.app.domain

data class CartLine(
    val foodItemId: String,
    val name: String,
    val unitPricePaise: Int,
    val quantity: Int,
) {
    val subtotalPaise: Int get() = unitPricePaise * quantity
}

/** Pure cart state. Holds catalogue snapshots only until checkout re-prices against the database. */
data class Cart(val lines: List<CartLine> = emptyList()) {

    val totalPaise: Int get() = lines.sumOf { it.subtotalPaise }
    val itemCount: Int get() = lines.sumOf { it.quantity }
    val isEmpty: Boolean get() = lines.isEmpty()

    fun quantityOf(foodItemId: String): Int = lines.firstOrNull { it.foodItemId == foodItemId }?.quantity ?: 0

    fun add(foodItemId: String, name: String, unitPricePaise: Int, quantity: Int = 1): Cart {
        val existing = lines.firstOrNull { it.foodItemId == foodItemId }
        return if (existing == null) {
            if (lines.size >= MAX_LINES) this
            else copy(lines = lines + CartLine(foodItemId, name, unitPricePaise, quantity.coerceIn(1, MAX_QUANTITY)))
        } else {
            copy(lines = lines.map {
                if (it.foodItemId == foodItemId) it.copy(
                    unitPricePaise = unitPricePaise,
                    name = name,
                    quantity = (it.quantity + quantity).coerceIn(1, MAX_QUANTITY),
                ) else it
            })
        }
    }

    fun setQuantity(foodItemId: String, quantity: Int): Cart =
        if (quantity <= 0) remove(foodItemId)
        else copy(lines = lines.map {
            if (it.foodItemId == foodItemId) it.copy(quantity = quantity.coerceAtMost(MAX_QUANTITY)) else it
        })

    fun remove(foodItemId: String): Cart = copy(lines = lines.filterNot { it.foodItemId == foodItemId })

    fun clear(): Cart = Cart()

    companion object {
        const val MAX_QUANTITY = 20
        const val MAX_LINES = 20
    }
}

class CartStore {
    private val _cart = kotlinx.coroutines.flow.MutableStateFlow(Cart())
    val cart: kotlinx.coroutines.flow.StateFlow<Cart> = _cart

    fun add(foodItemId: String, name: String, unitPricePaise: Int, quantity: Int = 1) {
        _cart.value = _cart.value.add(foodItemId, name, unitPricePaise, quantity)
    }

    fun setQuantity(foodItemId: String, quantity: Int) {
        _cart.value = _cart.value.setQuantity(foodItemId, quantity)
    }

    fun remove(foodItemId: String) {
        _cart.value = _cart.value.remove(foodItemId)
    }

    fun clear() {
        _cart.value = Cart()
    }
}
