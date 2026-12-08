package com.recess.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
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
    version = 1,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class RecessDatabase : RoomDatabase() {
    abstract fun menuDao(): MenuDao
    abstract fun orderDao(): OrderDao
    abstract fun accountDao(): AccountDao
    abstract fun sessionDao(): SessionDao

    companion object {
        fun build(context: Context): RecessDatabase =
            Room.databaseBuilder(context, RecessDatabase::class.java, "recess.db").build()
    }
}
