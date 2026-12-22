package com.example.data.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.InstallDesktop
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

enum class DesktopAppId(
  val id: String,
  val title: String,
  val shortTitle: String,
  val exeName: String,
  val description: String,
  val category: String,
  val icon: ImageVector,
  val accentColor: Color,
  val pinnedOnTaskbar: Boolean = false,
) {
  FILE_SYSTEM(
    id = "filesystem",
    title = "File System (C:\\)",
    shortTitle = "File System",
    exeName = "explorer.exe",
    description = "Jelajahi drive C:\\, Program Files, Users, dan file .exe lokal.",
    category = "Sistem",
    icon = Icons.Rounded.Storage,
    accentColor = Color(0xFFE2E8F0),
    pinnedOnTaskbar = true,
  ),
  HOME(
    id = "home",
    title = "Home",
    shortTitle = "Home",
    exeName = "home.exe",
    description = "Folder pribadi C:\\Users\\User untuk dokumen & unduhan.",
    category = "Sistem",
    icon = Icons.Rounded.Folder,
    accentColor = Color(0xFFFBBF24),
  ),
  CHROMIUM(
    id = "chromium",
    title = "Chromium",
    shortTitle = "Chromium",
    exeName = "chromium.exe",
    description = "Browser web desktop & pratinjau halaman HTML lokal.",
    category = "Internet",
    icon = Icons.Rounded.Language,
    accentColor = Color(0xFF38BDF8),
    pinnedOnTaskbar = true,
  ),
  PHOTO_CRAFT(
    id = "photocraft",
    title = "PhotoCraft",
    shortTitle = "PhotoCraft",
    exeName = "photocraft.exe",
    description = "Studio gambar dan sketsa dengan kuas, warna, dan penghapus.",
    category = "Kreativitas",
    icon = Icons.Rounded.Palette,
    accentColor = Color(0xFFC084FC),
  ),
  CODE(
    id = "code",
    title = "Code Studio",
    shortTitle = "Code",
    exeName = "code.exe",
    description = "Editor kode dengan nomor baris & eksekusi skrip langsung.",
    category = "Pengembangan",
    icon = Icons.Rounded.Code,
    accentColor = Color(0xFF60A5FA),
    pinnedOnTaskbar = true,
  ),
  PDF_CRAFT(
    id = "pdfcraft",
    title = "PdfCraft",
    shortTitle = "PdfCraft",
    exeName = "pdfcraft.exe",
    description = "Pembaca dokumen teks, Markdown, dan info file PDF.",
    category = "Produktivitas",
    icon = Icons.Rounded.PictureAsPdf,
    accentColor = Color(0xFFFB7185),
  ),
  EXE_INSTALLER(
    id = "exe_installer",
    title = "Pasang EXE / Wine",
    shortTitle = "Pasang EXE",
    exeName = "winecfg.exe",
    description = "Impor file .exe asli, analisis PE header, & pasang ke C:\\Program Files.",
    category = "Emulator",
    icon = Icons.Rounded.InstallDesktop,
    accentColor = Color(0xFF34D399),
    pinnedOnTaskbar = true,
  ),
  TERMINAL(
    id = "terminal",
    title = "Command Prompt",
    shortTitle = "Terminal",
    exeName = "cmd.exe",
    description = "Terminal Windows/Wine (dir, cd, wine, sysinfo, tasklist, calc).",
    category = "Sistem",
    icon = Icons.Rounded.Terminal,
    accentColor = Color(0xFF94A3B8),
    pinnedOnTaskbar = true,
  ),
  NOTEPAD(
    id = "notepad",
    title = "Notepad",
    shortTitle = "Notepad",
    exeName = "notepad.exe",
    description = "Editor catatan cepat tersimpan di C:\\Users\\User\\Documents.",
    category = "Produktivitas",
    icon = Icons.Rounded.Description,
    accentColor = Color(0xFF2DD4BF),
  ),
  CALCULATOR(
    id = "calculator",
    title = "Kalkulator",
    shortTitle = "Kalkulator",
    exeName = "calc.exe",
    description = "Kalkulator Windows ilmiah dengan memori dan riwayat.",
    category = "Utilitas",
    icon = Icons.Rounded.Calculate,
    accentColor = Color(0xFF38BDF8),
  ),
  TASK_MANAGER(
    id = "taskmgr",
    title = "Task Manager",
    shortTitle = "TaskMgr",
    exeName = "taskmgr.exe",
    description = "Pantau CPU, RAM, disk, baterai nyata, dan akhiri proses aktif.",
    category = "Sistem",
    icon = Icons.Rounded.Speed,
    accentColor = Color(0xFFF59E0B),
  ),
  SETTINGS(
    id = "settings",
    title = "Control Panel",
    shortTitle = "Pengaturan",
    exeName = "control.exe",
    description = "Atur wallpaper, versi Windows (Wine), DXVK, resolusi, & mouse.",
    category = "Sistem",
    icon = Icons.Rounded.Settings,
    accentColor = Color(0xFFCBD5E1),
  ),
  EXE_RUNNER(
    id = "exe_runner",
    title = "Wine Runtime",
    shortTitle = "Wine",
    exeName = "wine.exe",
    description = "Pemeriksa biner PE32/PE32+ & log runtime untuk aplikasi .exe.",
    category = "Emulator",
    icon = Icons.Rounded.Widgets,
    accentColor = Color(0xFF34D399),
  ),
  ;

  companion object {
    fun fromId(id: String): DesktopAppId? = entries.find { it.id == id }
    val desktopApps: List<DesktopAppId>
      get() = entries.filter { it != EXE_RUNNER }
  }
}

enum class WindowMode {
  NORMAL,
  MAXIMIZED,
  MINIMIZED,
}

data class DesktopWindow(
  val instanceId: String,
  val appId: DesktopAppId,
  val title: String,
  val mode: WindowMode = WindowMode.NORMAL,
  val workspace: Int = 0,
  val zIndex: Int = 1,
  val offsetX: Float = 96f,
  val offsetY: Float = 24f,
  val widthDp: Float = 560f,
  val heightDp: Float = 340f,
  val targetFilePath: String? = null,
  val targetUrl: String? = null,
  val targetExeId: Long? = null,
  val customAccent: Color? = null,
)

data class SystemTelemetry(
  val ramUsedMb: Long = 0,
  val ramTotalMb: Long = 1,
  val storageUsedGb: Float = 0f,
  val storageTotalGb: Float = 1f,
  val batteryPercent: Int = 100,
  val isCharging: Boolean = false,
  val batteryTempC: Float = 30f,
  val cpuCores: Int = 4,
  val abi: String = "arm64-v8a",
  val deviceModel: String = "Android",
  val androidVersion: String = "14",
  val appRamMb: Float = 42f,
  val cpuLoadPercent: Int = 18,
  val uptimeSeconds: Long = 0,
  val cpuHistory: List<Int> = List(20) { 12 },
  val ramHistory: List<Int> = List(20) { 45 },
) {
  val ramPercent: Int
    get() = if (ramTotalMb > 0) ((ramUsedMb * 100f) / ramTotalMb).toInt().coerceIn(0, 100) else 0

  val storagePercent: Int
    get() = if (storageTotalGb > 0f) ((storageUsedGb / storageTotalGb) * 100f).toInt().coerceIn(0, 100) else 0
}

enum class TerminalLineType {
  COMMAND,
  OUTPUT,
  ERROR,
  SUCCESS,
  INFO,
  ASCII,
}

data class TerminalLine(
  val id: Long,
  val text: String,
  val type: TerminalLineType = TerminalLineType.OUTPUT,
)

enum class WallpaperOption(
  val id: String,
  val label: String,
  val subtitle: String,
) {
  COSMIC("cosmic", "Cosmic Dusk", "Planet & sunset magenta ala TinyPC"),
  BLOOM("bloom", "Windows Bloom", "Gelombang biru gelap modern"),
  HORIZON("horizon", "Aurora Horizon", "Pegunungan aurora emerald"),
  CLASSIC("classic", "Dark Slate", "Gradien gelap hemat daya");

  companion object {
    fun fromId(id: String): WallpaperOption = entries.find { it.id == id } ?: COSMIC
  }
}

data class DesktopSettings(
  val wallpaper: WallpaperOption = WallpaperOption.COSMIC,
  val darkMode: Boolean = true,
  val username: String = "User",
  val hostname: String = "TINYPC-WIN10",
  val windowsVersion: String = "Windows 10 (x64)",
  val wineArch: String = "win64",
  val renderer: String = "DXVK (Vulkan)",
  val virtualResolution: String = "1280×720",
  val virtualCursorEnabled: Boolean = true,
  val directTouchMode: Boolean = true,
  val autoMaximize: Boolean = false,
  val showTopStats: Boolean = false,
  val volumePercent: Int = 75,
  val soundMuted: Boolean = false,
  val translatorEngine: String = "box64",
  val dynarecPreset: String = "compatibility",
  val dxvkHud: Boolean = false,
)

// Helper for unused import avoidance
@Suppress("UNUSED")
private val _unused = Icons.Rounded.FolderOpen
