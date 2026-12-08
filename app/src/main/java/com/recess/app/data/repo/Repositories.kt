package com.recess.app.data.repo

import com.recess.app.data.db.AccountDao
import com.recess.app.data.db.CategoryEntity
import com.recess.app.data.db.FoodItemEntity
import com.recess.app.data.db.MenuDao
import com.recess.app.data.db.OrderDao
import com.recess.app.data.db.OrderEntity
import com.recess.app.data.db.OrderItemEntity
import com.recess.app.data.db.OrderWithItems
import com.recess.app.data.db.SessionDao
import com.recess.app.data.db.SessionEntity
import com.recess.app.data.db.StatusStat
import com.recess.app.data.db.StudentEntity
import com.recess.app.data.db.TopItemStat
import com.recess.app.domain.Account
import com.recess.app.domain.OrderDataSource
import com.recess.app.domain.OrderStatus
import com.recess.app.domain.Role
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** Backend-ready contracts. The Room implementations below can be swapped for a remote client. */
interface MenuRepository {
    fun observeCategories(): Flow<List<CategoryEntity>>
    fun observeItems(): Flow<List<FoodItemEntity>>
    fun observeItem(id: String): Flow<FoodItemEntity?>
    suspend fun saveItem(item: FoodItemEntity)
    suspend fun setAvailability(id: String, available: Boolean, now: Long)
}

interface AccountRepository {
    fun observeSession(): Flow<SessionEntity?>
    suspend fun signIn(accountId: String, role: Role)
    suspend fun signOut()
    suspend fun accounts(): List<Account>
    fun observeLinkedStudents(parentId: String): Flow<List<StudentEntity>>
    suspend fun linkedStudents(parentId: String): List<StudentEntity>
    fun observeAccountNames(): Flow<Map<String, String>>
    suspend fun account(role: Role, id: String): Account?
}

interface OrderRepository : OrderDataSource {
    fun observeForStudent(studentId: String): Flow<List<OrderWithItems>>
    fun observeForParent(parentId: String): Flow<List<OrderWithItems>>
    fun observeKitchenQueue(): Flow<List<OrderWithItems>>
    fun observeOrder(id: String): Flow<OrderWithItems?>
    fun observeAllOrders(): Flow<List<OrderEntity>>
    fun observeStatusStats(fromMillis: Long): Flow<List<StatusStat>>
    fun observeTopItems(fromMillis: Long): Flow<List<TopItemStat>>
}

class RoomMenuRepository(private val dao: MenuDao) : MenuRepository {
    override fun observeCategories(): Flow<List<CategoryEntity>> = dao.observeCategories()
    override fun observeItems(): Flow<List<FoodItemEntity>> = dao.observeItems()
    override fun observeItem(id: String): Flow<FoodItemEntity?> = dao.observeItem(id)
    override suspend fun saveItem(item: FoodItemEntity) = dao.upsertItem(item)
    override suspend fun setAvailability(id: String, available: Boolean, now: Long) {
        dao.setAvailability(id, available, now)
    }
}

class RoomAccountRepository(
    private val dao: AccountDao,
    private val sessionDao: SessionDao,
) : AccountRepository {

    override fun observeSession(): Flow<SessionEntity?> = sessionDao.observe()

    override suspend fun signIn(accountId: String, role: Role) {
        sessionDao.save(SessionEntity(accountId = accountId, role = role))
    }

    override suspend fun signOut() = sessionDao.clear()

    override suspend fun accounts(): List<Account> =
        dao.students().map {
            Account(it.id, it.name, null, Role.STUDENT, "Class ${it.className}-${it.section} · ${it.admissionNumber}")
        } + dao.parents().map {
            Account(it.id, it.name, it.email, Role.PARENT, it.email)
        } + dao.staff().map {
            Account(it.id, it.name, it.email, Role.STAFF, it.title)
        }

    override fun observeLinkedStudents(parentId: String): Flow<List<StudentEntity>> =
        dao.observeLinkedStudents(parentId)

    override suspend fun linkedStudents(parentId: String): List<StudentEntity> =
        dao.linkedStudents(parentId)

    override fun observeAccountNames(): Flow<Map<String, String>> =
        combine(dao.observeStudents(), dao.observeParents(), dao.observeStaff()) { students, parents, staff ->
            buildMap {
                students.forEach { put(it.id, it.name) }
                parents.forEach { put(it.id, it.name) }
                staff.forEach { put(it.id, it.name) }
            }
        }

    override suspend fun account(role: Role, id: String): Account? = when (role) {
        Role.STUDENT -> dao.student(id)?.let {
            Account(it.id, it.name, null, Role.STUDENT, "Class ${it.className}-${it.section}")
        }
        Role.PARENT -> dao.parent(id)?.let {
            Account(it.id, it.name, it.email, Role.PARENT, it.email)
        }
        Role.STAFF -> dao.staffMember(id)?.let {
            Account(it.id, it.name, it.email, Role.STAFF, it.title)
        }
    }
}

class RoomOrderRepository(
    private val dao: OrderDao,
    private val accountDao: AccountDao,
) : OrderRepository {

    override suspend fun findByRequestId(requestId: String): OrderEntity? = dao.findByRequestId(requestId)
    override suspend fun order(id: String): OrderEntity? = dao.order(id)
    override suspend fun findByToken(token: String): OrderEntity? = dao.findByToken(token)

    override suspend fun insertOrder(order: OrderEntity, items: List<OrderItemEntity>) =
        dao.insertOrderWithItems(order, items)

    override suspend fun menuItems(ids: List<String>): List<FoodItemEntity> = dao.itemsByIds(ids)

    override suspend fun areLinked(parentId: String, studentId: String): Boolean =
        accountDao.isLinked(parentId, studentId)

    override suspend fun isStaff(accountId: String): Boolean = accountDao.isStaff(accountId)

    override suspend fun transition(orderId: String, expected: OrderStatus, next: OrderStatus, now: Long): Int =
        dao.updateStatusConditional(orderId, expected, next, now)

    override suspend fun markCollected(token: String, now: Long): Int = dao.markCollected(token, now)

    override fun observeForStudent(studentId: String): Flow<List<OrderWithItems>> =
        dao.observeForStudent(studentId)

    override fun observeForParent(parentId: String): Flow<List<OrderWithItems>> =
        dao.observeForParent(parentId)

    override fun observeKitchenQueue(): Flow<List<OrderWithItems>> = dao.observeKitchenQueue()
    override fun observeOrder(id: String): Flow<OrderWithItems?> = dao.observeOrderWithItems(id)
    override fun observeAllOrders(): Flow<List<OrderEntity>> = dao.observeAll()

    override fun observeStatusStats(fromMillis: Long): Flow<List<StatusStat>> =
        dao.observeStatusStats(fromMillis)

    override fun observeTopItems(fromMillis: Long): Flow<List<TopItemStat>> =
        dao.observeTopItems(fromMillis)
}
