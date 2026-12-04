package com.hyorita.balletlog.data.db

import androidx.room.*
import com.hyorita.balletlog.data.model.PhotoLog
import com.hyorita.balletlog.data.model.PhotoLogTag
import kotlinx.coroutines.flow.Flow

@Dao
interface PhotoLogDao {
    @Query("SELECT * FROM photo_logs ORDER BY date DESC")
    fun getAll(): Flow<List<PhotoLog>>

    @Query("SELECT COUNT(*) FROM photo_logs")
    suspend fun count(): Int

    @Query("SELECT * FROM photo_logs WHERE id = :id")
    suspend fun getById(id: String): PhotoLog?

    @Query("SELECT * FROM photo_logs WHERE externalWorkoutId = :externalId LIMIT 1")
    suspend fun findByExternalWorkoutId(externalId: String): PhotoLog?

    /** All workout identities already imported as PhotoLogs — the dedupe set
     *  shared by the auto-import, History, and backfill paths (1.9). */
    @Query("SELECT externalWorkoutId FROM photo_logs WHERE externalWorkoutId IS NOT NULL")
    suspend fun getAllExternalWorkoutIds(): List<String>

    @Query("SELECT * FROM photo_logs WHERE isFavorite = 1 ORDER BY date DESC")
    fun getFavorites(): Flow<List<PhotoLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: PhotoLog)

    @Update
    suspend fun update(log: PhotoLog)

    @Delete
    suspend fun delete(log: PhotoLog)

    // --- Tag autocomplete pool ---

    @Query("SELECT * FROM photo_log_tags WHERE tagType = :type ORDER BY usageCount DESC, value ASC")
    fun getTagsByType(type: String): Flow<List<PhotoLogTag>>

    @Query("SELECT * FROM photo_log_tags WHERE tagType = :type AND value = :value LIMIT 1")
    suspend fun findTag(type: String, value: String): PhotoLogTag?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTag(tag: PhotoLogTag)

    @Query("UPDATE photo_log_tags SET usageCount = usageCount + 1 WHERE tagType = :type AND value = :value")
    suspend fun bumpTag(type: String, value: String)

    @Delete
    suspend fun deleteTag(tag: PhotoLogTag)

    @Transaction
    suspend fun upsertTag(type: String, value: String) {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) return
        val existing = findTag(type, trimmed)
        if (existing == null) {
            insertTag(PhotoLogTag(tagType = type, value = trimmed))
        } else {
            bumpTag(type, trimmed)
        }
    }

    // --- Studio map (coordinate carried on the "studio" tag) ---

    @Query("SELECT * FROM photo_log_tags WHERE tagType = 'studio' ORDER BY value ASC")
    fun getStudioTags(): Flow<List<PhotoLogTag>>

    @Query("UPDATE photo_log_tags SET latitude = :lat, longitude = :lon WHERE tagType = 'studio' AND value = :value")
    suspend fun updateStudioCoordinate(value: String, lat: Double, lon: Double)

    /**
     * Upserts `value` into the "studio" tag pool — shared by the map pin's
     * detail sheet and the manual-entry fallback so both register the exact
     * same way a typed studio name in the Class/Log editors would. `lat`/`lon`,
     * when known (map pin only — manual entry has none), are stored so Check
     * In can later verify proximity; a tag that already has a coordinate keeps
     * it even if a later call passes null. Returns false only for a blank name.
     */
    @Transaction
    suspend fun upsertStudioTag(value: String, lat: Double? = null, lon: Double? = null): Boolean {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) return false
        val existing = findTag("studio", trimmed)
        if (existing == null) {
            insertTag(PhotoLogTag(tagType = "studio", value = trimmed, latitude = lat, longitude = lon))
        } else {
            bumpTag("studio", trimmed)
            if (lat != null && lon != null) {
                updateStudioCoordinate(trimmed, lat, lon)
            }
        }
        return true
    }

    @Query("DELETE FROM photo_log_tags WHERE tagType = 'studio' AND value = :value")
    suspend fun removeStudioTag(value: String)
}
