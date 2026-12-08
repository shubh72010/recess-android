package com.recess.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.recess.app.domain.OrderStatus
import com.recess.app.domain.PaymentStatus
import com.recess.app.domain.Role

class Converters {
    @TypeConverter fun roleToString(value: Role): String = value.name
    @TypeConverter fun stringToRole(value: String): Role = Role.valueOf(value)

    @TypeConverter fun statusToString(value: OrderStatus): String = value.name
    @TypeConverter fun stringToStatus(value: String): OrderStatus = OrderStatus.valueOf(value)

    @TypeConverter fun paymentToString(value: PaymentStatus): String = value.name
    @TypeConverter fun stringToPayment(value: String): PaymentStatus = PaymentStatus.valueOf(value)

    @TypeConverter fun sizesToString(value: List<String>): String = value.joinToString(",")
    @TypeConverter fun stringToSizes(value: String): List<String> =
        if (value.isBlank()) emptyList() else value.split(",").map { it.trim() }.filter { it.isNotEmpty() }
}

@Database(
    entities = [
        CategoryEntity::class,
        FoodItemEntity::class,
        OrderEntity::class,
        OrderItemEntity::class,
        StudentEntity::class,
        ParentEntity::class,
        StaffEntity::class,
        ParentStudentLinkEntity::class,
        SessionEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class RecessDatabase : RoomDatabase() {
    abstract fun menuDao(): MenuDao
    abstract fun orderDao(): OrderDao
    abstract fun accountDao(): AccountDao
    abstract fun sessionDao(): SessionDao

    companion object {
        /** v2: uniform catalogue with sizes; burgers and Chinese are gone. Orders keep their snapshots. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE food_items ADD COLUMN sizes TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE order_items ADD COLUMN size TEXT")
                db.execSQL("DELETE FROM food_items WHERE categoryId IN ('cat-burgers', 'cat-chinese')")
                db.execSQL("DELETE FROM categories WHERE id IN ('cat-burgers', 'cat-chinese')")
                db.execSQL(
                    "INSERT OR REPLACE INTO categories (id, name, displayOrder) VALUES ('cat-uniforms', 'Uniforms', 4)",
                )
                val now = System.currentTimeMillis()
                val sizes = "24,26,28,30,32,34,36,38,40"
                listOf(
                    arrayOf("uniform-shirt", "School Shirt", "White cotton shirt with the school crest on the pocket.", "cat-uniforms", 45000, sizes),
                    arrayOf("uniform-trousers", "School Trousers", "Navy trousers, reinforced knees, straight fit.", "cat-uniforms", 50000, sizes),
                    arrayOf("uniform-pinafore", "School Pinafore", "Navy pinafore with adjustable shoulder straps.", "cat-uniforms", 56000, sizes),
                    arrayOf("uniform-sports-tee", "Sports T-shirt", "House-colour PE shirt in breathable cotton.", "cat-uniforms", 38000, sizes),
                    arrayOf("uniform-sweater", "School Sweater", "Navy V-neck sweater with school colours at the collar.", "cat-uniforms", 65000, sizes),
                ).forEach { row ->
                    db.execSQL(
                        "INSERT OR REPLACE INTO food_items (id, name, description, categoryId, pricePaise, imageUrl, isAvailable, sizes, createdAt, updatedAt) VALUES (?, ?, ?, ?, ?, NULL, 1, ?, ?, ?)",
                        arrayOf(row[0], row[1], row[2], row[3], row[4], row[5], now, now),
                    )
                }
            }
        }

        fun build(context: Context): RecessDatabase =
            Room.databaseBuilder(context, RecessDatabase::class.java, "recess.db")
                .addMigrations(MIGRATION_1_2)
                .build()
    }
}
