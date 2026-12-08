package com.recess.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CartTest {

    @Test
    fun `adding the same item merges quantities`() {
        val cart = Cart()
            .add("a", "Aloo Patty", 3000)
            .add("a", "Aloo Patty", 3000, 2)

        assertEquals(1, cart.lines.size)
        assertEquals(3, cart.quantityOf("a"))
        assertEquals(9000, cart.totalPaise)
        assertEquals(3, cart.itemCount)
    }

    @Test
    fun `quantity is capped and dropping to zero removes the line`() {
        val cart = Cart().add("a", "Patty", 3000, 50)
        assertEquals(Cart.MAX_QUANTITY, cart.quantityOf("a"))

        val reduced = cart.setQuantity("a", 0)
        assertTrue(reduced.isEmpty)
        assertEquals(0, reduced.totalPaise)
    }

    @Test
    fun `line count is capped`() {
        var cart = Cart()
        repeat(Cart.MAX_LINES + 5) { index ->
            cart = cart.add("item-$index", "Item $index", 1000)
        }
        assertEquals(Cart.MAX_LINES, cart.lines.size)
    }

    @Test
    fun `totals add across lines`() {
        val cart = Cart()
            .add("patty", "Aloo Patty", 3000, 2)
            .add("coffee", "Cold Coffee", 4000, 1)
            .add("water", "Water Bottle", 2000, 3)

        assertEquals(6000 + 4000 + 6000, cart.totalPaise)
        assertEquals(6, cart.itemCount)

        val withoutCoffee = cart.remove("coffee")
        assertEquals(2, withoutCoffee.lines.size)
        assertEquals(12000, withoutCoffee.totalPaise)
    }
}
