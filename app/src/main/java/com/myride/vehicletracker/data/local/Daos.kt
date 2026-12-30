package com.myride.vehicletracker.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface VehicleDao {
    @Query("SELECT * FROM vehicles WHERE isDeleted = 0 ORDER BY name ASC")
    fun observeAll(): Flow<List<VehicleEntity>>

    @Query("SELECT * FROM vehicles WHERE isDeleted = 0 ORDER BY name ASC")
    suspend fun allActive(): List<VehicleEntity>

    @Query("SELECT * FROM vehicles")
    suspend fun allRaw(): List<VehicleEntity>

    @Query("SELECT * FROM vehicles WHERE syncPending = 1")
    suspend fun pendingSync(): List<VehicleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(vehicle: VehicleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(vehicles: List<VehicleEntity>)

    @Query("UPDATE vehicles SET isDeleted = 1, syncPending = 1, updatedAt = :updatedAt WHERE id = :id")
    suspend fun softDelete(id: String, updatedAt: Long = System.currentTimeMillis())

    @Query("SELECT COUNT(*) FROM vehicles")
    suspend fun countAll(): Int
}

@Dao
interface RecordDao {
    @Query("SELECT * FROM vehicle_records WHERE isDeleted = 0 ORDER BY date DESC, odometerKm DESC, updatedAt DESC")
    fun observeAll(): Flow<List<VehicleRecord>>

    @Query("SELECT * FROM vehicle_records WHERE isDeleted = 0 ORDER BY date DESC, odometerKm DESC, updatedAt DESC")
    suspend fun all(): List<VehicleRecord>

    @Query("SELECT * FROM vehicle_records")
    suspend fun allRaw(): List<VehicleRecord>

    @Query("SELECT * FROM vehicle_records WHERE syncPending = 1")
    suspend fun pendingSync(): List<VehicleRecord>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: VehicleRecord)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(records: List<VehicleRecord>)

    @Query("UPDATE vehicle_records SET isDeleted = 1, syncPending = 1, updatedAt = :updatedAt WHERE id = :id")
    suspend fun softDelete(id: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE vehicle_records SET isDeleted = 0, syncPending = 1, updatedAt = :updatedAt WHERE id = :id")
    suspend fun restore(id: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE vehicle_records SET isDeleted = 1, syncPending = 1, updatedAt = :updatedAt WHERE vehicleId = :vehicleId AND isDeleted = 0")
    suspend fun softDeleteForVehicle(vehicleId: String, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM vehicle_records")
    suspend fun clear()
}

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders WHERE isDeleted = 0 ORDER BY isCompleted ASC, updatedAt DESC")
    fun observeAll(): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders")
    suspend fun allRaw(): List<ReminderEntity>

    @Query("SELECT * FROM reminders WHERE syncPending = 1")
    suspend fun pendingSync(): List<ReminderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(reminder: ReminderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(reminders: List<ReminderEntity>)

    @Query("UPDATE reminders SET isDeleted = 1, syncPending = 1, updatedAt = :updatedAt WHERE id = :id")
    suspend fun softDelete(id: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE reminders SET isDeleted = 0, syncPending = 1, updatedAt = :updatedAt WHERE id = :id")
    suspend fun restore(id: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE reminders SET isDeleted = 1, syncPending = 1, updatedAt = :updatedAt WHERE vehicleId = :vehicleId AND isDeleted = 0")
    suspend fun softDeleteForVehicle(vehicleId: String, updatedAt: Long = System.currentTimeMillis())
}
