package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "virtual_nodes")
data class VirtualNodeEntity(
  @PrimaryKey val path: String,
  val parentPath: String,
  val name: String,
  val isDirectory: Boolean,
  val content: String = "",
  val mimeType: String = "text/plain",
  val updatedAt: Long = System.currentTimeMillis(),
  val isPinned: Boolean = false,
  val linkedExeId: Long? = null,
)

@Entity(tableName = "installed_exe_apps")
data class InstalledExeEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val displayName: String,
  val fileName: String,
  val installDir: String,
  val fullVirtualPath: String,
  val realLocalPath: String,
  val architecture: String,
  val peFormat: String,
  val subsystem: String,
  val entryPointHex: String,
  val compileTimestamp: String,
  val fileSizeBytes: Long,
  val sha256Short: String,
  val sectionCount: Int,
  val sectionsSummary: String,
  val detectedDlls: String,
  val summaryNote: String,
  val isValidPe: Boolean,
  val wineArch: String = "win64",
  val windowsVersion: String = "Windows 10",
  val renderer: String = "DXVK (Vulkan)",
  val translatorEngine: String = "box64",
  val dynarecPreset: String = "compatibility",
  val launchArgs: String = "",
  val showOnDesktop: Boolean = true,
  val accentColorHex: String = "#38BDF8",
  val installedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "terminal_history")
data class TerminalHistoryEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val command: String,
  val timestamp: Long = System.currentTimeMillis(),
)

@Entity(tableName = "desktop_settings")
data class DesktopSettingEntity(
  @PrimaryKey val key: String,
  val value: String,
)
