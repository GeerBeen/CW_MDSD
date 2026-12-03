package com.example.coursework.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.coursework.data.local.entity.ApplianceEntity
import com.example.coursework.data.local.entity.ConsumptionLogEntity
import com.example.coursework.data.local.entity.MeterReadingEntity
import kotlinx.coroutines.flow.Flow

data class RoomAggregationTuple(
    val room: String,
    val totalKwh: Double,
    val totalCost: Double
)

data class ApplianceAggregationTuple(
    val applianceName: String,
    val totalKwh: Double,
    val totalCost: Double
)

@Dao
interface ApplianceDao {

    @Query("SELECT * FROM appliances ORDER BY id ASC")
    fun observeAll(): Flow<List<ApplianceEntity>>

    @Query("SELECT * FROM appliances ORDER BY id ASC")
    suspend fun getAll(): List<ApplianceEntity>

    @Query("SELECT * FROM appliances WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ApplianceEntity?

    @Query("SELECT COUNT(*) FROM appliances")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: ApplianceEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<ApplianceEntity>)

    @Update
    suspend fun update(entity: ApplianceEntity)

    @Query("UPDATE appliances SET is_active_now = :active, active_since_timestamp = :since, updated_at = :updatedAt WHERE id = :id")
    suspend fun updateTimerState(id: Long, active: Boolean, since: Long?, updatedAt: Long)

    @Query("DELETE FROM appliances WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM appliances")
    suspend fun deleteAll()
}

@Dao
interface ConsumptionLogDao {

    @Query("SELECT * FROM consumption_logs ORDER BY date_timestamp DESC, id DESC")
    fun observeAll(): Flow<List<ConsumptionLogEntity>>

    @Query("SELECT * FROM consumption_logs ORDER BY date_timestamp DESC, id DESC")
    suspend fun getAll(): List<ConsumptionLogEntity>

    @Query("SELECT COALESCE(SUM(total_kwh), 0.0) FROM consumption_logs WHERE date_timestamp >= :sinceTimestamp")
    suspend fun getTotalKwhSince(sinceTimestamp: Long): Double

    @Query(
        """
        SELECT room, SUM(total_kwh) AS totalKwh, SUM(cost_uah) AS totalCost
        FROM consumption_logs
        WHERE date_timestamp >= :sinceTimestamp
        GROUP BY room
        ORDER BY totalKwh DESC
        """
    )
    suspend fun getBreakdownByRoom(sinceTimestamp: Long): List<RoomAggregationTuple>

    @Query(
        """
        SELECT appliance_name AS applianceName, SUM(total_kwh) AS totalKwh, SUM(cost_uah) AS totalCost
        FROM consumption_logs
        WHERE date_timestamp >= :sinceTimestamp
        GROUP BY appliance_name
        ORDER BY totalKwh DESC
        LIMIT :limit
        """
    )
    suspend fun getTopAppliances(sinceTimestamp: Long, limit: Int = 5): List<ApplianceAggregationTuple>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: ConsumptionLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<ConsumptionLogEntity>)

    @Query("DELETE FROM consumption_logs")
    suspend fun deleteAll()
}

@Dao
interface MeterReadingDao {

    @Query("SELECT * FROM meter_readings ORDER BY date_timestamp DESC, id DESC")
    fun observeAll(): Flow<List<MeterReadingEntity>>

    @Query("SELECT * FROM meter_readings ORDER BY date_timestamp DESC, id DESC")
    suspend fun getAll(): List<MeterReadingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: MeterReadingEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<MeterReadingEntity>)

    @Query("DELETE FROM meter_readings")
    suspend fun deleteAll()
}
