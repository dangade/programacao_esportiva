package br.com.esportesnatv.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        SportEventEntity::class,
        ScheduledAlertEntity::class,
        PinnedGroupEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun sportEventDao(): SportEventDao
    abstract fun scheduledAlertDao(): ScheduledAlertDao
    abstract fun pinnedGroupDao(): PinnedGroupDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE events ADD COLUMN homeScore TEXT")
                db.execSQL("ALTER TABLE events ADD COLUMN awayScore TEXT")
                db.execSQL("ALTER TABLE events ADD COLUMN matchStatusText TEXT")
                db.execSQL("ALTER TABLE events ADD COLUMN isFinishedConfirmed INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE events ADD COLUMN isLiveConfirmed INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE events ADD COLUMN homeLogoUrl TEXT")
                db.execSQL("ALTER TABLE events ADD COLUMN awayLogoUrl TEXT")
                db.execSQL("ALTER TABLE events ADD COLUMN isWomen INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS favorites")
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "esportes_na_tv.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
