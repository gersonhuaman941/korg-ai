package com.musicstyleai.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MusicDao {
    @Query("SELECT * FROM library_items ORDER BY addedAt DESC")
    fun observeLibrary(): Flow<List<LibraryItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLibraryItem(item: LibraryItemEntity)

    @Query("UPDATE library_items SET displayName = :newName WHERE id = :id")
    suspend fun renameLibraryItem(id: String, newName: String)

    @Query("DELETE FROM library_items WHERE id = :id")
    suspend fun deleteLibraryItem(id: String): Int

    @Query("SELECT * FROM music_projects ORDER BY updatedAt DESC")
    fun observeProjects(): Flow<List<MusicProjectEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProject(project: MusicProjectEntity)

    @Query("UPDATE music_projects SET name = :newName, updatedAt = :updatedAt WHERE id = :id")
    suspend fun renameProject(id: String, newName: String, updatedAt: Long)

    @Query("DELETE FROM music_projects WHERE id = :id")
    suspend fun deleteProject(id: String): Int
}
