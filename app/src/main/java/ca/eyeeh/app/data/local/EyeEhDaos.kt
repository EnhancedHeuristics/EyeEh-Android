package ca.eyeeh.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CachedPayloadDao {
    @Query("SELECT * FROM cached_payloads WHERE endpointKey = :key LIMIT 1")
    suspend fun getByKey(key: String): CachedPayloadEntity?

    @Query("SELECT * FROM cached_payloads")
    fun observeAll(): Flow<List<CachedPayloadEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CachedPayloadEntity)

    @Query("DELETE FROM cached_payloads")
    suspend fun clearAll()
}

@Dao
interface LocalProbeDao {
    @Query("SELECT * FROM local_probe_records ORDER BY timestampMs DESC LIMIT 200")
    fun observeRecent(): Flow<List<LocalProbeRecordEntity>>

    @Query("SELECT * FROM local_probe_records WHERE serviceId = :serviceId ORDER BY timestampMs DESC LIMIT 25")
    fun observeForService(serviceId: String): Flow<List<LocalProbeRecordEntity>>

    @Query("SELECT * FROM local_probe_records ORDER BY timestampMs DESC LIMIT 1")
    suspend fun getLatest(): LocalProbeRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: LocalProbeRecordEntity): Long

    @Query("DELETE FROM local_probe_records WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM local_probe_records")
    suspend fun clearAll()
}
