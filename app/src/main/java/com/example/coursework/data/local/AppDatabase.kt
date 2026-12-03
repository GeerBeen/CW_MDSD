package com.example.coursework.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.coursework.data.local.dao.ApplianceDao
import com.example.coursework.data.local.dao.ConsumptionLogDao
import com.example.coursework.data.local.dao.MeterReadingDao
import com.example.coursework.data.local.entity.ApplianceEntity
import com.example.coursework.data.local.entity.ConsumptionLogEntity
import com.example.coursework.data.local.entity.MeterReadingEntity

@Database(
    entities = [
        ApplianceEntity::class,
        ConsumptionLogEntity::class,
        MeterReadingEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun applianceDao(): ApplianceDao
    abstract fun consumptionLogDao(): ConsumptionLogDao
    abstract fun meterReadingDao(): MeterReadingDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "energy_monitor.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
