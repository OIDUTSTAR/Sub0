package com.example.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [GuestSubscriptionEntity::class, GuestPaymentEntity::class],
    version = 3,
    exportSchema = false
)
abstract class Sub0Database : RoomDatabase() {
    abstract fun guestDao(): GuestDao
}
