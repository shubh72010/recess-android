package com.recess.app.data.db

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.recess.app.domain.OrderStatus
import com.recess.app.domain.PaymentStatus
import com.recess.app.domain.Role

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val displayOrder: Int,
)

@Entity(tableName = "food_items", indices = [Index("categoryId")])
data class FoodItemEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val categoryId: String,
    val pricePaise: Int,
    val imageUrl: String? = null,
    val isAvailable: Boolean = true,
    /** Empty for food; uniform items list the sizes they come in. */
    val sizes: List<String> = emptyList(),
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(
    tableName = "orders",
    indices = [
        Index("studentId"),
        Index("parentId"),
        Index(value = ["clientRequestId"], unique = true),
        Index(value = ["collectionToken"], unique = true),
    ],
)
data class OrderEntity(
    @PrimaryKey val id: String,
    val parentId: String,
    val studentId: String,
    val totalPaise: Int,
    val paymentStatus: PaymentStatus,
    val paymentMethod: String,
    val paymentReference: String?,
    val orderStatus: OrderStatus,
    val collectionToken: String,
    val tokenUsedAt: Long?,
    val clientRequestId: String,
    val note: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(tableName = "order_items", indices = [Index("orderId")])
data class OrderItemEntity(
    @PrimaryKey val id: String,
    val orderId: String,
    val foodItemId: String,
    /** Snapshot so history never changes when the menu does. */
    val itemNameSnapshot: String,
    val unitPricePaise: Int,
    /** Size chosen at checkout, null for food and other unsized items. */
    val size: String? = null,
    val quantity: Int,
    val subtotalPaise: Int,
)

data class OrderWithItems(
    @Embedded val order: OrderEntity,
    @Relation(parentColumn = "id", entityColumn = "orderId")
    val items: List<OrderItemEntity>,
)

@Entity(tableName = "students")
data class StudentEntity(
    @PrimaryKey val id: String,
    val name: String,
    val admissionNumber: String,
    val className: String,
    val section: String,
)

@Entity(tableName = "parents")
data class ParentEntity(
    @PrimaryKey val id: String,
    val name: String,
    val email: String,
)

@Entity(tableName = "staff")
data class StaffEntity(
    @PrimaryKey val id: String,
    val name: String,
    val email: String,
    val title: String,
)

@Entity(tableName = "parent_student_links", primaryKeys = ["parentId", "studentId"])
data class ParentStudentLinkEntity(
    val parentId: String,
    val studentId: String,
)

/** Exactly one row: the locally simulated signed-in user. */
@Entity(tableName = "session")
data class SessionEntity(
    @PrimaryKey val id: Int = 1,
    val accountId: String,
    val role: Role,
)
