package com.hc05.companion.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.hc05.companion.core.database.dao.ActivityLogDao
import com.hc05.companion.core.database.dao.AppointmentDao
import com.hc05.companion.core.database.dao.EmergencyReferralDao
import com.hc05.companion.core.database.dao.HouseholdDao
import com.hc05.companion.core.database.dao.ImportedProtocolDao
import com.hc05.companion.core.database.dao.PendingSmsDao
import com.hc05.companion.core.database.dao.ProtocolChunkDao
import com.hc05.companion.core.database.dao.VisitTaskDao
import com.hc05.companion.core.database.dao.WorkerProfileDao
import com.hc05.companion.core.database.entity.ActivityLogEntity
import com.hc05.companion.core.database.entity.AppointmentEntity
import com.hc05.companion.core.database.entity.EmergencyReferralEntity
import com.hc05.companion.core.database.entity.HouseholdEntity
import com.hc05.companion.core.database.entity.HouseholdMemberEntity
import com.hc05.companion.core.database.entity.ImportedProtocolEntity
import com.hc05.companion.core.database.entity.PendingSmsEntity
import com.hc05.companion.core.database.entity.ProtocolChunkEntity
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
        ImportedProtocolEntity::class,
        ProtocolChunkEntity::class
    ],
    version = 3,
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
    abstract fun protocolChunkDao(): ProtocolChunkDao

    companion object {
        private const val DATABASE_NAME = "hc05_field_companion.db"

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `protocol_chunks` (
                        `chunkId` TEXT NOT NULL,
                        `protocolId` TEXT NOT NULL,
                        `protocolCode` TEXT NOT NULL,
                        `documentTitle` TEXT NOT NULL,
                        `sectionId` TEXT NOT NULL,
                        `sectionTitle` TEXT NOT NULL,
                        `pageReference` TEXT,
                        `excerpt` TEXT NOT NULL,
                        `sourceLabel` TEXT NOT NULL,
                        `chunkOrder` INTEGER NOT NULL,
                        `normalizedTokensCsv` TEXT NOT NULL,
                        `int8Scale` REAL NOT NULL DEFAULT 0.0,
                        `int8Vector` BLOB,
                        `isVerifiedOfficial` INTEGER NOT NULL DEFAULT 0,
                        PRIMARY KEY(`chunkId`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_protocol_chunks_protocolId` ON `protocol_chunks` (`protocolId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_protocol_chunks_protocolCode` ON `protocol_chunks` (`protocolCode`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_protocol_chunks_sectionId` ON `protocol_chunks` (`sectionId`)")
            }
        }

        @Volatile
        private var instance: HcDatabase? = null

        fun getInstance(context: Context): HcDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    HcDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(MIGRATION_2_3)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
