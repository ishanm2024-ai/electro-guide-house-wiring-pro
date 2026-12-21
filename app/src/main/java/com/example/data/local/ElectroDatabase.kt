package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ProjectEntity::class,
        RoomEntity::class,
        OpeningEntity::class,
        WallSegmentEntity::class,
        CircuitEntity::class,
        ElectricalPointEntity::class,
        WireRouteEntity::class,
        MaterialEntity::class,
        CustomerEntity::class,
        QuotationEntity::class,
        LearningTopicEntity::class,
        AnnouncementEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class ElectroDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
    abstract fun planDao(): PlanDao
    abstract fun materialDao(): MaterialDao
    abstract fun customerDao(): CustomerDao
    abstract fun quotationDao(): QuotationDao
    abstract fun contentDao(): ContentDao

    companion object {
        @Volatile
        private var INSTANCE: ElectroDatabase? = null

        /**
         * Explicit forward-safe migration registry. Never use fallbackToDestructiveMigration()
         * so existing user house projects are never silently deleted on schema updates.
         */
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE projects ADD COLUMN backupRevision INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        fun getDatabase(context: Context): ElectroDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ElectroDatabase::class.java,
                    "electro_guide_house_wiring.db",
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
