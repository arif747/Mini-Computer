package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface VirtualNodeDao {
  @Query("SELECT * FROM virtual_nodes ORDER BY isDirectory DESC, name COLLATE NOCASE ASC")
  fun observeAll(): Flow<List<VirtualNodeEntity>>

  @Query("SELECT * FROM virtual_nodes WHERE path = :path LIMIT 1")
  suspend fun getByPath(path: String): VirtualNodeEntity?

  @Query("SELECT * FROM virtual_nodes WHERE parentPath = :parentPath ORDER BY isDirectory DESC, name COLLATE NOCASE ASC")
  suspend fun getChildren(parentPath: String): List<VirtualNodeEntity>

  @Query("SELECT * FROM virtual_nodes WHERE isDirectory = 0 AND path LIKE :pathPrefix ORDER BY isPinned DESC, updatedAt DESC")
  fun observeFilesUnder(pathPrefix: String): Flow<List<VirtualNodeEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(node: VirtualNodeEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAll(nodes: List<VirtualNodeEntity>)

  @Query("DELETE FROM virtual_nodes WHERE path = :path OR path LIKE :childPrefix")
  suspend fun deleteTree(path: String, childPrefix: String)

  @Query("DELETE FROM virtual_nodes")
  suspend fun clearAll()

  @Query("SELECT COUNT(*) FROM virtual_nodes")
  suspend fun count(): Int
}

@Dao
interface InstalledExeDao {
  @Query("SELECT * FROM installed_exe_apps ORDER BY installedAt DESC")
  fun observeAll(): Flow<List<InstalledExeEntity>>

  @Query("SELECT * FROM installed_exe_apps WHERE id = :id LIMIT 1")
  suspend fun getById(id: Long): InstalledExeEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(exe: InstalledExeEntity): Long

  @Query("DELETE FROM installed_exe_apps WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Query("DELETE FROM installed_exe_apps")
  suspend fun clearAll()
}

@Dao
interface TerminalHistoryDao {
  @Query("SELECT * FROM terminal_history ORDER BY id DESC LIMIT 100")
  fun observeRecent(): Flow<List<TerminalHistoryEntity>>

  @Insert
  suspend fun insert(entry: TerminalHistoryEntity)

  @Query("DELETE FROM terminal_history")
  suspend fun clearAll()
}

@Dao
interface DesktopSettingDao {
  @Query("SELECT * FROM desktop_settings")
  fun observeAll(): Flow<List<DesktopSettingEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(setting: DesktopSettingEntity)

  @Query("DELETE FROM desktop_settings")
  suspend fun clearAll()
}
