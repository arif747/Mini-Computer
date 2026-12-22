package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [
    VirtualNodeEntity::class,
    InstalledExeEntity::class,
    TerminalHistoryEntity::class,
    DesktopSettingEntity::class,
  ],
  version = 3,
  exportSchema = false,
)
abstract class TinyPcDatabase : RoomDatabase() {
  abstract fun virtualNodeDao(): VirtualNodeDao
  abstract fun installedExeDao(): InstalledExeDao
  abstract fun terminalHistoryDao(): TerminalHistoryDao
  abstract fun desktopSettingDao(): DesktopSettingDao

  companion object {
    @Volatile
    private var instance: TinyPcDatabase? = null

    fun getInstance(context: Context): TinyPcDatabase {
      return instance ?: synchronized(this) {
        instance ?: Room.databaseBuilder(
          context.applicationContext,
          TinyPcDatabase::class.java,
          "tinypc_win_emulator.db",
        ).fallbackToDestructiveMigration(dropAllTables = true).build().also { instance = it }
      }
    }
  }
}
