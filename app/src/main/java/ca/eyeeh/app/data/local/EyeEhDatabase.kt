package ca.eyeeh.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [CachedPayloadEntity::class, LocalProbeRecordEntity::class],
    version = 1,
    exportSchema = false
)
abstract class EyeEhDatabase : RoomDatabase() {
    abstract fun cachedPayloadDao(): CachedPayloadDao
    abstract fun localProbeDao(): LocalProbeDao

    companion object {
        @Volatile
        private var instance: EyeEhDatabase? = null

        fun getInstance(context: Context): EyeEhDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    EyeEhDatabase::class.java,
                    "eyeeh_local.db"
                ).fallbackToDestructiveMigration(dropAllTables = true).build().also {
                    instance = it
                }
            }
        }
    }
}
