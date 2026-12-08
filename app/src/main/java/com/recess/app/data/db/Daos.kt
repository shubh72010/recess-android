package com.recess.app.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.recess.app.domain.OrderStatus
import com.recess.app.domain.Role
import kotlinx.coroutines.flow.Flow

@Dao
interface MenuDao {
    @Query("SELECT * FROM categories ORDER BY displayOrder")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM food_items ORDER BY name")
    fun observeItems(): Flow<List<FoodItemEntity>>

    @Query("SELECT * FROM food_items WHERE id = :id")
    fun observeItem(id: String): Flow<FoodItemEntity?>

    @Query("SELECT * FROM food_items WHERE id = :id")
    suspend fun item(id: String): FoodItemEntity?

    @Query("SELECT * FROM food_items WHERE id IN (:ids)")
    suspend fun itemsByIds(ids: List<String>): List<FoodItemEntity>

    @Query("SELECT COUNT(*) FROM food_items")
    suspend fun itemCount(): Int

    @Upsert
    suspend fun upsertItem(item: FoodItemEntity)

    @Query("UPDATE food_items SET isAvailable = :available, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setAvailability(id: String, available: Boolean, updatedAt: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(categories: List<CategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<FoodItemEntity>)
}

@Dao
interface OrderDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertOrder(order: OrderEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertItems(items: List<OrderItemEntity>)

    @Transaction
    suspend fun insertOrderWithItems(order: OrderEntity, items: List<OrderItemEntity>) {
        insertOrder(order)
        insertItems(items)
    }

    @Query("SELECT * FROM food_items WHERE id IN (:ids)")
    suspend fun itemsByIds(ids: List<String>): List<FoodItemEntity>

    @Query("SELECT * FROM orders WHERE clientRequestId = :requestId LIMIT 1")
    suspend fun findByRequestId(requestId: String): OrderEntity?

    @Query("SELECT * FROM orders WHERE id = :id")
    suspend fun order(id: String): OrderEntity?

    @Query("SELECT * FROM orders WHERE collectionToken = :token")
    suspend fun findByToken(token: String): OrderEntity?

    @Transaction
    @Query("SELECT * FROM orders WHERE id = :id")
    suspend fun orderWithItems(id: String): OrderWithItems?

    @Transaction
    @Query("SELECT * FROM orders WHERE id = :id")
    fun observeOrderWithItems(id: String): Flow<OrderWithItems?>

    @Transaction
    @Query("SELECT * FROM orders WHERE studentId = :studentId ORDER BY createdAt DESC")
    fun observeForStudent(studentId: String): Flow<List<OrderWithItems>>

    @Transaction
    @Query("SELECT * FROM orders WHERE parentId = :parentId ORDER BY createdAt DESC")
    fun observeForParent(parentId: String): Flow<List<OrderWithItems>>

    @Transaction
    @Query(
        "SELECT * FROM orders WHERE orderStatus IN ('PLACED','ACCEPTED','PREPARING','READY') " +
            "ORDER BY CASE orderStatus WHEN 'PLACED' THEN 0 WHEN 'ACCEPTED' THEN 1 WHEN 'PREPARING' THEN 2 ELSE 3 END, createdAt"
    )
    fun observeKitchenQueue(): Flow<List<OrderWithItems>>

    @Query("SELECT * FROM orders ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<OrderEntity>>

    @Query(
        "UPDATE orders SET orderStatus = :next, updatedAt = :now " +
            "WHERE id = :id AND orderStatus = :expected"
    )
    suspend fun updateStatusConditional(
        id: String,
        expected: OrderStatus,
        next: OrderStatus,
        now: Long,
    ): Int

    @Query(
        "UPDATE orders SET orderStatus = 'COLLECTED', tokenUsedAt = :now, updatedAt = :now " +
            "WHERE collectionToken = :token AND tokenUsedAt IS NULL AND orderStatus = 'READY'"
    )
    suspend fun markCollected(token: String, now: Long): Int

    @Query(
        "SELECT orderStatus AS status, COUNT(*) AS count, COALESCE(SUM(totalPaise), 0) AS revenuePaise " +
            "FROM orders WHERE createdAt >= :fromMillis GROUP BY orderStatus"
    )
    fun observeStatusStats(fromMillis: Long): Flow<List<StatusStat>>

    @Query(
        "SELECT itemNameSnapshot AS name, SUM(quantity) AS quantity, SUM(subtotalPaise) AS revenuePaise " +
            "FROM order_items WHERE orderId IN (SELECT id FROM orders WHERE createdAt >= :fromMillis) " +
            "GROUP BY itemNameSnapshot ORDER BY quantity DESC LIMIT 5"
    )
    fun observeTopItems(fromMillis: Long): Flow<List<TopItemStat>>
}

data class StatusStat(val status: String, val count: Int, val revenuePaise: Int)

data class TopItemStat(val name: String, val quantity: Int, val revenuePaise: Int)

@Dao
interface AccountDao {
    @Query("SELECT * FROM students ORDER BY name")
    fun observeStudents(): Flow<List<StudentEntity>>

    @Query("SELECT * FROM students ORDER BY name")
    suspend fun students(): List<StudentEntity>

    @Query("SELECT * FROM parents ORDER BY name")
    fun observeParents(): Flow<List<ParentEntity>>

    @Query("SELECT * FROM parents ORDER BY name")
    suspend fun parents(): List<ParentEntity>

    @Query("SELECT * FROM staff ORDER BY name")
    fun observeStaff(): Flow<List<StaffEntity>>

    @Query("SELECT * FROM staff ORDER BY name")
    suspend fun staff(): List<StaffEntity>

    @Query("SELECT s.* FROM students s INNER JOIN parent_student_links l ON l.studentId = s.id WHERE l.parentId = :parentId ORDER BY s.name")
    fun observeLinkedStudents(parentId: String): Flow<List<StudentEntity>>

    @Query("SELECT s.* FROM students s INNER JOIN parent_student_links l ON l.studentId = s.id WHERE l.parentId = :parentId ORDER BY s.name")
    suspend fun linkedStudents(parentId: String): List<StudentEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM parent_student_links WHERE parentId = :parentId AND studentId = :studentId)")
    suspend fun isLinked(parentId: String, studentId: String): Boolean

    @Query("SELECT * FROM students WHERE id = :id")
    suspend fun student(id: String): StudentEntity?

    @Query("SELECT * FROM parents WHERE id = :id")
    suspend fun parent(id: String): ParentEntity?

    @Query("SELECT * FROM staff WHERE id = :id")
    suspend fun staffMember(id: String): StaffEntity?

    @Query("SELECT EXISTS(SELECT 1 FROM staff WHERE id = :id)")
    suspend fun isStaff(id: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudents(students: List<StudentEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertParents(parents: List<ParentEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStaff(staff: List<StaffEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLinks(links: List<ParentStudentLinkEntity>)
}

@Dao
interface SessionDao {
    @Query("SELECT * FROM session WHERE id = 1")
    fun observe(): Flow<SessionEntity?>

    @Query("SELECT * FROM session WHERE id = 1")
    suspend fun current(): SessionEntity?

    @Upsert
    suspend fun save(session: SessionEntity)

    @Query("DELETE FROM session")
    suspend fun clear()
}
