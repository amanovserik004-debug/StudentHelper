package com.example.studenthelper3.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CredentialsDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(credentials: Credentials)

    @Update
    suspend fun update(credentials: Credentials)

    @Delete
    suspend fun delete(credentials: Credentials)

    // Получить все учетные записи, отсортированные по типу и имени
    @Query("SELECT * FROM credentials_table ORDER BY account_type ASC, name ASC")
    fun getAllCredentials(): Flow<List<Credentials>>

    // Получить одну запись по ID
    @Query("SELECT * FROM credentials_table WHERE id = :id")
    suspend fun getCredentials(id: Int): Credentials?

    // Получить учетные записи по типу (например, только "Wi-Fi")
    @Query("SELECT * FROM credentials_table WHERE account_type = :type ORDER BY name ASC")
    fun getCredentialsByType(type: String): Flow<List<Credentials>>
}