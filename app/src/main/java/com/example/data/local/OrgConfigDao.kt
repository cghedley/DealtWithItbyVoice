package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.model.OrgConfig
import kotlinx.coroutines.flow.Flow

@Dao
interface OrgConfigDao {

    @Query("SELECT * FROM org_configs WHERE isActive = 1 LIMIT 1")
    fun getActiveOrgConfig(): Flow<OrgConfig?>

    @Query("SELECT * FROM org_configs WHERE orgId = :orgId LIMIT 1")
    suspend fun getOrgConfigById(orgId: String): OrgConfig?

    @Query("SELECT * FROM org_configs ORDER BY orgName ASC")
    fun getAllOrgConfigs(): Flow<List<OrgConfig>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrgConfig(config: OrgConfig)

    @Update
    suspend fun updateOrgConfig(config: OrgConfig)

    @Query("UPDATE org_configs SET isActive = 0")
    suspend fun deactivateAll()

    @Query("UPDATE org_configs SET isActive = 1 WHERE orgId = :orgId")
    suspend fun setActiveOrg(orgId: String)
}
