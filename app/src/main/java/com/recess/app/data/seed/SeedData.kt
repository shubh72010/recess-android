package com.recess.app.data.seed

import com.recess.app.data.db.CategoryEntity
import com.recess.app.data.db.FoodItemEntity
import com.recess.app.data.db.OrderEntity
import com.recess.app.data.db.OrderItemEntity
import com.recess.app.data.db.ParentEntity
import com.recess.app.data.db.ParentStudentLinkEntity
import com.recess.app.data.db.StaffEntity
import com.recess.app.data.db.StudentEntity
import com.recess.app.domain.OrderStatus
import com.recess.app.domain.PaymentStatus
import java.util.concurrent.TimeUnit

/**
 * Development seed. Prices are fictional demo values, not real cafeteria prices.
 * Everything here can be replaced by a backend without touching the UI.
 */
object SeedData {

    const val CAT_PATTIES = "cat-patties"
    const val CAT_SNACKS = "cat-snacks"
    const val CAT_BEVERAGES = "cat-beverages"
    const val CAT_UNIFORMS = "cat-uniforms"

    val categories = listOf(
        CategoryEntity(CAT_PATTIES, "Patties", 1),
        CategoryEntity(CAT_SNACKS, "Snacks", 2),
        CategoryEntity(CAT_BEVERAGES, "Beverages", 3),
        CategoryEntity(CAT_UNIFORMS, "Uniforms", 4),
    )

    fun items(now: Long): List<FoodItemEntity> = listOf(
        item("aloo-patty", "Aloo Patty", "Crisp potato patty in a soft bun, served warm with mint chutney.", CAT_PATTIES, 3000, true, now),
        item("paneer-patty", "Paneer Patty", "Golden paneer patty with spiced onion and fresh coriander.", CAT_PATTIES, 4000, true, now),
        item("veg-sandwich", "Veg Sandwich", "Grilled sandwich with cucumber, tomato and mint butter.", CAT_SNACKS, 3500, true, now),
        item("samosa", "Samosa", "Two crisp samosas with tamarind chutney.", CAT_SNACKS, 2000, false, now),
        item("cold-coffee", "Cold Coffee", "Chilled coffee blended with milk, no ice cream.", CAT_BEVERAGES, 4000, true, now),
        item("sprite", "Sprite", "Chilled 250 ml bottle.", CAT_BEVERAGES, 3000, true, now),
        item("water-bottle", "Water Bottle", "500 ml packaged drinking water.", CAT_BEVERAGES, 2000, true, now),
        item("chocolate-milkshake", "Chocolate Milkshake", "Thick chocolate shake finished with cocoa.", CAT_BEVERAGES, 5000, false, now),
        item("uniform-shirt", "School Shirt", "White cotton shirt with the school crest on the pocket.", CAT_UNIFORMS, 45000, true, now, UNIFORM_SIZES),
        item("uniform-trousers", "School Trousers", "Navy trousers, reinforced knees, straight fit.", CAT_UNIFORMS, 50000, true, now, UNIFORM_SIZES),
        item("uniform-pinafore", "School Pinafore", "Navy pinafore with adjustable shoulder straps.", CAT_UNIFORMS, 56000, true, now, UNIFORM_SIZES),
        item("uniform-sports-tee", "Sports T-shirt", "House-colour PE shirt in breathable cotton.", CAT_UNIFORMS, 38000, true, now, UNIFORM_SIZES),
        item("uniform-sweater", "School Sweater", "Navy V-neck sweater with school colours at the collar.", CAT_UNIFORMS, 65000, true, now, UNIFORM_SIZES),
    )

    private val UNIFORM_SIZES = listOf("24", "26", "28", "30", "32", "34", "36", "38", "40")

    private fun item(
        id: String,
        name: String,
        description: String,
        categoryId: String,
        pricePaise: Int,
        available: Boolean,
        now: Long,
        sizes: List<String> = emptyList(),
    ) = FoodItemEntity(
        id = id,
        name = name,
        description = description,
        categoryId = categoryId,
        pricePaise = pricePaise,
        imageUrl = null,
        isAvailable = available,
        sizes = sizes,
        createdAt = now,
        updatedAt = now,
    )

    val students = listOf(
        StudentEntity("student-aarav", "Aarav Sharma", "REC-2024-0117", "7", "B"),
        StudentEntity("student-diya", "Diya Patel", "REC-2024-0208", "6", "A"),
        StudentEntity("student-kabir", "Kabir Nair", "REC-2023-0410", "8", "C"),
    )

    val parents = listOf(
        ParentEntity("parent-meera", "Meera Sharma", "meera.sharma@example.com"),
        ParentEntity("parent-rohan", "Rohan Patel", "rohan.patel@example.com"),
        ParentEntity("parent-ananya", "Ananya Nair", "ananya.nair@example.com"),
    )

    val staff = listOf(
        StaffEntity("staff-suman", "Suman Kulkarni", "suman.kulkarni@example.com", "Cafeteria Manager"),
        StaffEntity("staff-rajesh", "Rajesh Iyer", "rajesh.iyer@example.com", "Counter Staff"),
    )

    val links = listOf(
        ParentStudentLinkEntity("parent-meera", "student-aarav"),
        ParentStudentLinkEntity("parent-rohan", "student-diya"),
        ParentStudentLinkEntity("parent-ananya", "student-kabir"),
    )

    /** Orders spread across the workflow so every role has something to look at on first launch. */
    fun orders(now: Long): List<Pair<OrderEntity, List<OrderItemEntity>>> {
        val catalogue = items(now).associateBy { it.id }
        val minute = TimeUnit.MINUTES.toMillis(1)
        val hour = TimeUnit.HOURS.toMillis(1)
        val day = TimeUnit.DAYS.toMillis(1)
        return listOf(
            seedOrder("order-placed", "parent-meera", "student-aarav", OrderStatus.PLACED, "RC-4K7PD", now - 25 * minute, catalogue, listOf("paneer-patty" to 1, "cold-coffee" to 1)),
            seedOrder("order-preparing", "parent-rohan", "student-diya", OrderStatus.PREPARING, "RC-9WQ2M", now - 70 * minute, catalogue, listOf("aloo-patty" to 2, "water-bottle" to 2)),
            seedOrder("order-ready", "parent-rohan", "student-diya", OrderStatus.READY, "RC-7T3HN", now - 2 * hour, catalogue, listOf("veg-sandwich" to 1, "sprite" to 1)),
            seedOrder("order-collected", "parent-meera", "student-aarav", OrderStatus.COLLECTED, "RC-2XL8V", now - day, catalogue, listOf("aloo-patty" to 2, "water-bottle" to 1)),
            seedOrder("order-collected-old", "parent-ananya", "student-kabir", OrderStatus.COLLECTED, "RC-6BY4S", now - 2 * day, catalogue, listOf("veg-sandwich" to 1, "cold-coffee" to 1)),
            seedOrder("order-cancelled", "parent-ananya", "student-kabir", OrderStatus.CANCELLED, "RC-8NR5J", now - 3 * day, catalogue, listOf("cold-coffee" to 1)),
        )
    }

    private fun seedOrder(
        id: String,
        parentId: String,
        studentId: String,
        status: OrderStatus,
        token: String,
        createdAt: Long,
        catalogue: Map<String, FoodItemEntity>,
        items: List<Pair<String, Int>>,
    ): Pair<OrderEntity, List<OrderItemEntity>> {
        val lines = items.mapIndexed { index, (foodItemId, quantity) ->
            val food = catalogue.getValue(foodItemId)
            OrderItemEntity(
                id = "$id-item-$index",
                orderId = id,
                foodItemId = food.id,
                itemNameSnapshot = food.name,
                unitPricePaise = food.pricePaise,
                quantity = quantity,
                subtotalPaise = food.pricePaise * quantity,
            )
        }
        val used = status == OrderStatus.COLLECTED
        val order = OrderEntity(
            id = id,
            parentId = parentId,
            studentId = studentId,
            totalPaise = lines.sumOf { it.subtotalPaise },
            paymentStatus = if (status == OrderStatus.CANCELLED) PaymentStatus.REFUNDED else PaymentStatus.PAID,
            paymentMethod = "MOCK_SIMULATED",
            paymentReference = "SIM-${id.uppercase().take(8)}",
            orderStatus = status,
            collectionToken = token,
            tokenUsedAt = if (used) createdAt + TimeUnit.HOURS.toMillis(2) else null,
            clientRequestId = "seed-$id",
            note = if (studentId == "student-aarav" && status == OrderStatus.PLACED) "Please pack the coffee separately." else null,
            createdAt = createdAt,
            updatedAt = if (used) createdAt + TimeUnit.HOURS.toMillis(2) else createdAt,
        )
        return order to lines
    }
}
