package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface GuestDao {
    @Query("SELECT * FROM guest_subscriptions ORDER BY nextRenewalDateMillis ASC")
    fun observeSubscriptions(): Flow<List<GuestSubscriptionEntity>>

    @Query("SELECT * FROM guest_subscriptions")
    suspend fun getAllSubscriptionsOnce(): List<GuestSubscriptionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubscription(entity: GuestSubscriptionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubscriptions(entities: List<GuestSubscriptionEntity>)

    @Update
    suspend fun updateSubscription(entity: GuestSubscriptionEntity)

    @Query("DELETE FROM guest_subscriptions WHERE id = :id")
    suspend fun deleteSubscriptionById(id: String)

    @Query("SELECT * FROM guest_payments ORDER BY paidOnMillis DESC")
    fun observePayments(): Flow<List<GuestPaymentEntity>>

    @Query("SELECT * FROM guest_payments")
    suspend fun getAllPaymentsOnce(): List<GuestPaymentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayment(entity: GuestPaymentEntity)

    @Query("DELETE FROM guest_subscriptions")
    suspend fun clearSubscriptions()

    @Query("DELETE FROM guest_payments")
    suspend fun clearPayments()
}
