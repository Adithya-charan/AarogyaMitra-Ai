package com.hc05.companion.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.hc05.companion.core.database.dao.ActivityLogDao
import com.hc05.companion.core.database.dao.AppointmentDao
import com.hc05.companion.core.database.dao.EmergencyReferralDao
import com.hc05.companion.core.database.dao.HouseholdDao
import com.hc05.companion.core.database.dao.ImportedProtocolDao
import com.hc05.companion.core.database.dao.PendingSmsDao
import com.hc05.companion.core.database.dao.VisitTaskDao
import com.hc05.companion.core.database.dao.WorkerProfileDao
import com.hc05.companion.core.database.entity.ActivityLogEntity
import com.hc05.companion.core.database.entity.AppointmentEntity
import com.hc05.companion.core.database.entity.EmergencyReferralEntity
import com.hc05.companion.core.database.entity.HouseholdEntity
import com.hc05.companion.core.database.entity.HouseholdMemberEntity
import com.hc05.companion.core.database.entity.ImportedProtocolEntity
import com.hc05.companion.core.database.entity.PendingSmsEntity
import com.hc05.companion.core.database.entity.VisitTaskEntity
import com.hc05.companion.core.database.entity.WorkerProfileEntity

@Database(
    entities = [
        WorkerProfileEntity::class,
        HouseholdEntity::class,
        HouseholdMemberEntity::class,
        VisitTaskEntity::class,
        AppointmentEntity::class,
        ActivityLogEntity::class,
        EmergencyReferralEntity::class,
        PendingSmsEntity::class,
        ImportedProtocolEntity::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(HcTypeConverters::class)
abstract class HcDatabase : RoomDatabase() {
    abstract fun workerProfileDao(): WorkerProfileDao
    abstract fun householdDao(): HouseholdDao
    abstract fun visitTaskDao(): VisitTaskDao
    abstract fun appointmentDao(): AppointmentDao
    abstract fun activityLogDao(): ActivityLogDao
    abstract fun emergencyReferralDao(): EmergencyReferralDao
    abstract fun pendingSmsDao(): PendingSmsDao
    abstract fun importedProtocolDao(): ImportedProtocolDao

    companion object {
        private const val DATABASE_NAME = "hc05_field_companion.db"

        @Volatile
        private var instance: HcDatabase? = null

        fun getInstance(context: Context): HcDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    HcDatabase::class.java,
                    DATABASE_NAME
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
