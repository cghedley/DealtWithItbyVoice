package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.model.IncidentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface IncidentDao {

    @Query("SELECT * FROM incidents WHERE orgId = :orgId ORDER BY createdAt DESC")
    fun getAllIncidents(orgId: String): Flow<List<IncidentEntity>>

    @Query("SELECT * FROM incidents WHERE orgId = :orgId AND reporterId = :reporterId ORDER BY createdAt DESC")
    fun getIncidentsByReporter(orgId: String, reporterId: String): Flow<List<IncidentEntity>>

    @Query("SELECT * FROM incidents WHERE orgId = :orgId AND teamId = :teamId ORDER BY createdAt DESC")
    fun getIncidentsByTeam(orgId: String, teamId: String): Flow<List<IncidentEntity>>

    @Query("SELECT * FROM incidents WHERE orgId = :orgId AND syncStatus = 'PENDING'")
    suspend fun getPendingSyncIncidents(orgId: String): List<IncidentEntity>

    @Query("SELECT COUNT(*) FROM incidents WHERE syncStatus = 'PENDING'")
    fun getPendingCountFlow(): Flow<Int>

    @Query("SELECT * FROM incidents WHERE id = :id LIMIT 1")
    suspend fun getIncidentById(id: Long): IncidentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIncident(incident: IncidentEntity): Long

    @Update
    suspend fun updateIncident(incident: IncidentEntity)

    @Query("DELETE FROM incidents WHERE id = :id")
    suspend fun deleteIncidentById(id: Long)

    @Query("DELETE FROM incidents WHERE orgId = :orgId")
    suspend fun clearAllForOrg(orgId: String)
}
