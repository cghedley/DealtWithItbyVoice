package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.model.UserPermission
import kotlinx.coroutines.flow.Flow

@Dao
interface UserPermissionDao {

    @Query("SELECT * FROM user_permissions WHERE orgId = :orgId ORDER BY userName ASC")
    fun getAllUsers(orgId: String): Flow<List<UserPermission>>

    @Query("SELECT * FROM user_permissions WHERE orgId = :orgId ORDER BY userName ASC")
    suspend fun getAllUsersOnce(orgId: String): List<UserPermission>

    @Query("SELECT * FROM user_permissions WHERE userId = :userId LIMIT 1")
    fun getUserById(userId: String): Flow<UserPermission?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: UserPermission)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUsers(users: List<UserPermission>)

    @Update
    suspend fun updateUser(user: UserPermission)

    @Query("DELETE FROM user_permissions WHERE userId = :userId")
    suspend fun deleteUser(userId: String)
}
