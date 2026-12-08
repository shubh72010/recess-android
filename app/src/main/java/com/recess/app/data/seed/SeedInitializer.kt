package com.recess.app.data.seed

import com.recess.app.data.db.RecessDatabase

class SeedInitializer(private val database: RecessDatabase) {

    suspend fun seedIfNeeded() {
        if (database.menuDao().itemCount() > 0) return
        val now = System.currentTimeMillis()
        database.menuDao().insertCategories(SeedData.categories)
        database.menuDao().insertItems(SeedData.items(now))
        database.accountDao().insertStudents(SeedData.students)
        database.accountDao().insertParents(SeedData.parents)
        database.accountDao().insertStaff(SeedData.staff)
        database.accountDao().insertLinks(SeedData.links)
        SeedData.orders(now).forEach { (order, items) ->
            database.orderDao().insertOrderWithItems(order, items)
        }
    }
}
