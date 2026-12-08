package com.recess.app.domain

/** Cart identity: the same item in two sizes is two lines. */
data class CartKey(val foodItemId: String, val size: String? = null)

data class CartLine(
    val foodItemId: String,
    val name: String,
    val unitPricePaise: Int,
    val quantity: Int,
    val size: String? = null,
) {
    val key: CartKey get() = CartKey(foodItemId, size)
    val subtotalPaise: Int get() = unitPricePaise * quantity
}

/** Pure cart state. Holds catalogue snapshots only until checkout re-prices against the database. */
data class Cart(val lines: List<CartLine> = emptyList()) {

    val totalPaise: Int get() = lines.sumOf { it.subtotalPaise }
    val itemCount: Int get() = lines.sumOf { it.quantity }
    val isEmpty: Boolean get() = lines.isEmpty()

    fun quantityOf(foodItemId: String): Int = lines.filter { it.foodItemId == foodItemId }.sumOf { it.quantity }

    fun add(
        foodItemId: String,
        name: String,
        unitPricePaise: Int,
        quantity: Int = 1,
        size: String? = null,
    ): Cart {
        val key = CartKey(foodItemId, size)
        val existing = lines.firstOrNull { it.key == key }
        return if (existing == null) {
            if (lines.size >= MAX_LINES) this
            else copy(lines = lines + CartLine(foodItemId, name, unitPricePaise, quantity.coerceIn(1, MAX_QUANTITY), size))
        } else {
            copy(lines = lines.map {
                if (it.key == key) it.copy(
                    unitPricePaise = unitPricePaise,
                    name = name,
                    quantity = (it.quantity + quantity).coerceIn(1, MAX_QUANTITY),
                ) else it
            })
        }
    }

    fun setQuantity(key: CartKey, quantity: Int): Cart =
        if (quantity <= 0) remove(key)
        else copy(lines = lines.map {
            if (it.key == key) it.copy(quantity = quantity.coerceAtMost(MAX_QUANTITY)) else it
        })

    fun remove(key: CartKey): Cart = copy(lines = lines.filterNot { it.key == key })

    fun clear(): Cart = Cart()

    companion object {
        const val MAX_QUANTITY = 20
        const val MAX_LINES = 20
    }
}

class CartStore {
    private val _cart = kotlinx.coroutines.flow.MutableStateFlow(Cart())
    val cart: kotlinx.coroutines.flow.StateFlow<Cart> = _cart

    fun add(
        foodItemId: String,
        name: String,
        unitPricePaise: Int,
        quantity: Int = 1,
        size: String? = null,
    ) {
        _cart.value = _cart.value.add(foodItemId, name, unitPricePaise, quantity, size)
    }

    fun setQuantity(key: CartKey, quantity: Int) {
        _cart.value = _cart.value.setQuantity(key, quantity)
    }

    fun remove(key: CartKey) {
        _cart.value = _cart.value.remove(key)
    }

    fun clear() {
        _cart.value = Cart()
    }
}
