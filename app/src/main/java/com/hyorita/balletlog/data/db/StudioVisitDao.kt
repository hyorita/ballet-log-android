package com.hyorita.balletlog.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.hyorita.balletlog.data.model.StudioVisit
import kotlinx.coroutines.flow.Flow

@Dao
interface StudioVisitDao {
    @Query("SELECT * FROM studio_visits ORDER BY date DESC")
    fun getAll(): Flow<List<StudioVisit>>

    @Query("SELECT * FROM studio_visits WHERE studioName = :name ORDER BY date DESC")
    suspend fun getForStudio(name: String): List<StudioVisit>

    @Insert
    suspend fun insert(visit: StudioVisit)

    @Query("DELETE FROM studio_visits WHERE studioName = :name")
    suspend fun deleteAllForStudio(name: String)
}
