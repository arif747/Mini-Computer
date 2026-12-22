package com.example.data.repository

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.local.DesktopSettingDao
import com.example.data.local.DesktopSettingEntity
import com.example.data.local.InstalledExeDao
import com.example.data.local.InstalledExeEntity
import com.example.data.local.TerminalHistoryDao
import com.example.data.local.TerminalHistoryEntity
import com.example.data.local.VirtualNodeDao
import com.example.data.local.VirtualNodeEntity
import com.example.data.model.DesktopSettings
import com.example.data.model.WallpaperOption
import com.example.domain.PeParseResult
import com.example.domain.PeParser
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

data class ImportedExeDraft(
  val fileName: String,
  val displayName: String,
  val tempFilePath: String,
  val peInfo: PeParseResult,
)

class TinyPcRepository(
  private val context: Context,
  private val nodeDao: VirtualNodeDao,
  private val exeDao: InstalledExeDao,
  private val historyDao: TerminalHistoryDao,
  private val settingDao: DesktopSettingDao,
) {
  val allNodes: Flow<List<VirtualNodeEntity>> = nodeDao.observeAll()
  val notesFiles: Flow<List<VirtualNodeEntity>> = nodeDao.observeFilesUnder("/C/Users/User/Documents/%")
  val installedExes: Flow<List<InstalledExeEntity>> = exeDao.observeAll()
  val terminalHistory: Flow<List<String>> = historyDao.observeRecent().map { list -> list.map { it.command } }

  val settings: Flow<DesktopSettings> = settingDao.observeAll().map { entries ->
    val map = entries.associate { it.key to it.value }
    DesktopSettings(
      wallpaper = WallpaperOption.fromId(map[KEY_WALLPAPER] ?: WallpaperOption.COSMIC.id),
      darkMode = map[KEY_DARK_MODE]?.toBooleanStrictOrNull() ?: true,
      username = map[KEY_USERNAME]?.takeIf { it.isNotBlank() } ?: "User",
      hostname = map[KEY_HOSTNAME]?.takeIf { it.isNotBlank() } ?: "TINYPC-WIN10",
      windowsVersion = map[KEY_WIN_VERSION] ?: "Windows 10 (x64)",
      wineArch = map[KEY_WINE_ARCH] ?: "win64",
      renderer = map[KEY_RENDERER] ?: "DXVK (Vulkan)",
      virtualResolution = map[KEY_RESOLUTION] ?: "1280×720",
      virtualCursorEnabled = map[KEY_VIRTUAL_CURSOR]?.toBooleanStrictOrNull() ?: true,
      directTouchMode = map[KEY_DIRECT_TOUCH]?.toBooleanStrictOrNull() ?: true,
      autoMaximize = map[KEY_AUTO_MAXIMIZE]?.toBooleanStrictOrNull() ?: false,
      volumePercent = map[KEY_VOLUME]?.toIntOrNull() ?: 75,
      soundMuted = map[KEY_MUTED]?.toBooleanStrictOrNull() ?: false,
      translatorEngine = map[KEY_TRANSLATOR] ?: "box64",
      dynarecPreset = map[KEY_DYNAREC_PRESET] ?: "compatibility",
      dxvkHud = map[KEY_DXVK_HUD]?.toBooleanStrictOrNull() ?: false,
    )
  }

  private val prefixRoot: File
    get() = File(context.filesDir, "wine_prefix/drive_c/Program Files").apply { mkdirs() }

  suspend fun ensureSeeded() {
    if (nodeDao.count() == 0) {
      nodeDao.upsertAll(defaultWindowsFileSystem())
    }
  }

  suspend fun resetContainer() {
    withContext(Dispatchers.IO) {
      File(context.filesDir, "wine_prefix").deleteRecursively()
    }
    nodeDao.clearAll()
    exeDao.clearAll()
    historyDao.clearAll()
    settingDao.clearAll()
    nodeDao.upsertAll(defaultWindowsFileSystem())
  }

  suspend fun importExeFromUri(uri: Uri): Result<ImportedExeDraft> = withContext(Dispatchers.IO) {
    try {
      var fileName = "installer.exe"
      context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (idx >= 0 && cursor.moveToFirst()) {
          fileName = cursor.getString(idx) ?: fileName
        }
      }
      val safeFileName = fileName.replace(Regex("[^A-Za-z0-9._ -]"), "_")
      val stagingDir = File(context.cacheDir, "exe_staging").apply { mkdirs() }
      val dest = File(stagingDir, "${System.currentTimeMillis()}_$safeFileName")

      var totalRead = 0L
      context.contentResolver.openInputStream(uri)?.use { input ->
        dest.outputStream().use { out ->
          totalRead = input.copyTo(out)
        }
      } ?: return@withContext Result.failure(IllegalStateException("Tidak dapat membuka berkas .exe"))

      // Read up to 4 MB into memory for PE header & DLL scan
      val scanCap = dest.length().coerceAtMost(4L * 1024L * 1024L).toInt()
      val headerBytes = ByteArray(scanCap)
      dest.inputStream().use { inp ->
        var offset = 0
        while (offset < scanCap) {
          val n = inp.read(headerBytes, offset, scanCap - offset)
          if (n <= 0) break
          offset += n
        }
      }
      val peInfo = PeParser.parse(headerBytes, totalRead.coerceAtLeast(dest.length()))
      val displayName = safeFileName
        .removeSuffix(".exe")
        .removeSuffix(".EXE")
        .removeSuffix(".msi")
        .removeSuffix(".MSI")
        .replace("_", " ")
        .replace("-", " ")
        .trim()
        .ifEmpty { "Windows App" }

      Result.success(
        ImportedExeDraft(
          fileName = safeFileName,
          displayName = displayName,
          tempFilePath = dest.absolutePath,
          peInfo = peInfo,
        )
      )
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun installExeDraft(
    draft: ImportedExeDraft,
    customDisplayName: String,
    installFolderName: String,
    createDesktopShortcut: Boolean,
    wineArch: String,
    windowsVersion: String,
    renderer: String,
    launchArgs: String,
  ): Result<InstalledExeEntity> = withContext(Dispatchers.IO) {
    try {
      val cleanFolder = installFolderName.trim().replace(Regex("[^A-Za-z0-9._ -]"), "_").ifEmpty { "App" }
      val appDir = File(prefixRoot, cleanFolder).apply { mkdirs() }
      val srcFile = File(draft.tempFilePath)
      val finalFile = File(appDir, draft.fileName)
      if (srcFile.exists()) {
        srcFile.copyTo(finalFile, overwrite = true)
        srcFile.delete()
      }

      val virtualDir = "/C/Program Files/$cleanFolder"
      val virtualExePath = "$virtualDir/${draft.fileName}"
      val sectionsStr = draft.peInfo.sections.joinToString("\n") { s ->
        "${s.name}|${s.virtualSize}|${s.rawSize}|${s.characteristicsHex}"
      }
      val dllsStr = draft.peInfo.detectedDlls.joinToString(",")
      val paletteHex = listOf("#38BDF8", "#34D399", "#C084FC", "#FBBF24", "#FB7185", "#60A5FA")
      val colorHex = paletteHex[(cleanFolder.hashCode() and 0x7FFFFFFF) % paletteHex.size]

      val entity = InstalledExeEntity(
        displayName = customDisplayName.trim().ifEmpty { draft.displayName },
        fileName = draft.fileName,
        installDir = virtualDir,
        fullVirtualPath = virtualExePath,
        realLocalPath = finalFile.absolutePath,
        architecture = draft.peInfo.architecture,
        peFormat = draft.peInfo.formatLabel,
        subsystem = draft.peInfo.subsystem,
        entryPointHex = draft.peInfo.entryPointHex,
        compileTimestamp = draft.peInfo.compileTimestamp,
        fileSizeBytes = draft.peInfo.fileSizeBytes,
        sha256Short = draft.peInfo.sha256Short,
        sectionCount = draft.peInfo.sectionCount,
        sectionsSummary = sectionsStr,
        detectedDlls = dllsStr,
        summaryNote = draft.peInfo.summaryNote,
        isValidPe = draft.peInfo.isValidPe,
        wineArch = wineArch,
        windowsVersion = windowsVersion,
        renderer = renderer,
        launchArgs = launchArgs,
        showOnDesktop = createDesktopShortcut,
        accentColorHex = colorHex,
      )
      val newId = exeDao.insert(entity)
      val saved = entity.copy(id = newId)

      // Mirror in virtual C:\Program Files
      nodeDao.upsert(
        VirtualNodeEntity(
          path = virtualDir,
          parentPath = "/C/Program Files",
          name = cleanFolder,
          isDirectory = true,
          mimeType = "inode/directory",
        )
      )
      nodeDao.upsert(
        VirtualNodeEntity(
          path = virtualExePath,
          parentPath = virtualDir,
          name = draft.fileName,
          isDirectory = false,
          content = "PE Binary: ${draft.peInfo.formatLabel} (${draft.peInfo.architecture})\nSHA-256: ${draft.peInfo.sha256Short}\nSize: ${PeParser.formatBytes(draft.peInfo.fileSizeBytes)}",
          mimeType = "application/x-msdownload",
          linkedExeId = newId,
        )
      )
      Result.success(saved)
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun updateExeConfig(exe: InstalledExeEntity) {
    exeDao.insert(exe)
  }

  suspend fun uninstallExe(exe: InstalledExeEntity) = withContext(Dispatchers.IO) {
    try {
      File(exe.realLocalPath).parentFile?.deleteRecursively()
    } catch (_: Exception) {
    }
    exeDao.deleteById(exe.id)
    nodeDao.deleteTree(exe.installDir, "${exe.installDir}/%")
  }

  suspend fun getExeById(id: Long): InstalledExeEntity? = exeDao.getById(id)

  suspend fun getNode(path: String): VirtualNodeEntity? = nodeDao.getByPath(normalizePath(path))

  suspend fun getChildren(parentPath: String): List<VirtualNodeEntity> =
    nodeDao.getChildren(normalizePath(parentPath))

  suspend fun createDirectory(fullPath: String): Result<VirtualNodeEntity> {
    val clean = normalizePath(fullPath)
    if (clean == "/") return Result.failure(IllegalArgumentException("Root sudah ada"))
    if (nodeDao.getByPath(clean) != null) return Result.failure(IllegalArgumentException("Folder sudah ada"))
    val parent = parentOf(clean)
    val node = VirtualNodeEntity(
      path = clean,
      parentPath = parent,
      name = clean.substringAfterLast('/'),
      isDirectory = true,
      mimeType = "inode/directory",
    )
    nodeDao.upsert(node)
    return Result.success(node)
  }

  suspend fun writeFile(fullPath: String, content: String, append: Boolean = false, isPinned: Boolean? = null): Result<VirtualNodeEntity> {
    val clean = normalizePath(fullPath)
    val parent = parentOf(clean)
    val existing = nodeDao.getByPath(clean)
    if (existing != null && existing.isDirectory) {
      return Result.failure(IllegalArgumentException("$clean adalah folder"))
    }
    val name = clean.substringAfterLast('/')
    val node = VirtualNodeEntity(
      path = clean,
      parentPath = parent,
      name = name,
      isDirectory = false,
      content = if (append && existing != null) existing.content + content else content,
      mimeType = guessMimeType(name),
      updatedAt = System.currentTimeMillis(),
      isPinned = isPinned ?: existing?.isPinned ?: false,
    )
    nodeDao.upsert(node)
    return Result.success(node)
  }

  suspend fun deleteNode(fullPath: String): Result<Unit> {
    val clean = normalizePath(fullPath)
    if (clean in setOf("/", "/C", "/C/Windows", "/C/Program Files", "/C/Users", "/C/Users/User")) {
      return Result.failure(IllegalArgumentException("Folder sistem Windows tidak boleh dihapus"))
    }
    val existing = nodeDao.getByPath(clean)
      ?: return Result.failure(IllegalArgumentException("Tidak ditemukan: $clean"))
    if (existing.linkedExeId != null) {
      exeDao.deleteById(existing.linkedExeId)
    }
    nodeDao.deleteTree(clean, if (existing.isDirectory) "$clean/%" else "")
    return Result.success(Unit)
  }

  suspend fun renameNode(oldPath: String, newName: String): Result<VirtualNodeEntity> {
    val cleanOld = normalizePath(oldPath)
    val safeName = newName.trim().replace("/", "").replace("\\", "")
    if (safeName.isEmpty()) return Result.failure(IllegalArgumentException("Nama tidak boleh kosong"))
    val node = nodeDao.getByPath(cleanOld)
      ?: return Result.failure(IllegalArgumentException("Berkas tidak ditemukan"))
    val newPath = normalizePath("${node.parentPath}/$safeName")
    val updated = node.copy(
      path = newPath,
      name = safeName,
      mimeType = if (node.isDirectory) "inode/directory" else guessMimeType(safeName),
      updatedAt = System.currentTimeMillis(),
    )
    nodeDao.upsert(updated)
    nodeDao.deleteTree(cleanOld, "")
    return Result.success(updated)
  }

  suspend fun toggleNotePin(path: String) {
    val node = nodeDao.getByPath(normalizePath(path)) ?: return
    nodeDao.upsert(node.copy(isPinned = !node.isPinned, updatedAt = System.currentTimeMillis()))
  }

  suspend fun recordTerminalCommand(command: String) {
    val trimmed = command.trim()
    if (trimmed.isNotEmpty()) historyDao.insert(TerminalHistoryEntity(command = trimmed))
  }

  suspend fun saveSetting(key: String, value: String) {
    settingDao.upsert(DesktopSettingEntity(key = key, value = value))
  }

  companion object {
    const val KEY_WALLPAPER = "wallpaper"
    const val KEY_DARK_MODE = "dark_mode"
    const val KEY_USERNAME = "username"
    const val KEY_HOSTNAME = "hostname"
    const val KEY_WIN_VERSION = "win_version"
    const val KEY_WINE_ARCH = "wine_arch"
    const val KEY_RENDERER = "renderer"
    const val KEY_RESOLUTION = "resolution"
    const val KEY_VIRTUAL_CURSOR = "virtual_cursor"
    const val KEY_DIRECT_TOUCH = "direct_touch"
    const val KEY_AUTO_MAXIMIZE = "auto_maximize"
    const val KEY_VOLUME = "volume"
    const val KEY_MUTED = "muted"
    const val KEY_TRANSLATOR = "translator_engine"
    const val KEY_DYNAREC_PRESET = "dynarec_preset"
    const val KEY_DXVK_HUD = "dxvk_hud"

    fun normalizePath(raw: String): String {
      val input = raw.trim().replace("\\", "/").ifEmpty { "/C" }
      val parts = input.split('/')
      val stack = ArrayDeque<String>()
      for (part in parts) {
        when {
          part.isEmpty() || part == "." -> continue
          part == ".." -> if (stack.isNotEmpty()) stack.removeLast()
          else -> stack.addLast(part)
        }
      }
      return if (stack.isEmpty()) "/" else "/" + stack.joinToString("/")
    }

    fun toWindowsPath(virtualPath: String): String {
      val clean = normalizePath(virtualPath)
      return when {
        clean == "/" -> "This PC"
        clean == "/C" -> "C:\\"
        clean.startsWith("/C/") -> "C:\\" + clean.removePrefix("/C/").replace("/", "\\")
        else -> clean.replace("/", "\\")
      }
    }

    fun parentOf(path: String): String {
      val clean = normalizePath(path)
      if (clean == "/") return "/"
      val idx = clean.lastIndexOf('/')
      return if (idx <= 0) "/" else clean.substring(0, idx)
    }

    fun resolvePath(cwd: String, target: String): String {
      val t = target.trim().replace("\\", "/")
      return when {
        t.equals("C:", ignoreCase = true) || t.equals("C:/", ignoreCase = true) -> "/C"
        t.startsWith("C:/", ignoreCase = true) -> normalizePath("/C/" + t.substring(3))
        t == "~" -> "/C/Users/User"
        t.startsWith("~/") -> normalizePath("/C/Users/User/" + t.removePrefix("~/"))
        t.startsWith("/") -> normalizePath(t)
        else -> normalizePath("$cwd/$t")
      }
    }

    fun guessMimeType(name: String): String = when (name.substringAfterLast('.', "").lowercase()) {
      "exe", "msi" -> "application/x-msdownload"
      "py" -> "text/x-python"
      "bat", "cmd", "sh" -> "application/x-sh"
      "html", "htm" -> "text/html"
      "md" -> "text/markdown"
      "pdf" -> "application/pdf"
      else -> "text/plain"
    }

    fun defaultWindowsFileSystem(): List<VirtualNodeEntity> {
      val now = System.currentTimeMillis()
      fun dir(path: String) = VirtualNodeEntity(
        path = path,
        parentPath = parentOf(path),
        name = if (path == "/") "This PC" else if (path == "/C") "Local Disk (C:)" else path.substringAfterLast('/'),
        isDirectory = true,
        mimeType = "inode/directory",
        updatedAt = now,
      )
      fun file(path: String, content: String, pinned: Boolean = false) = VirtualNodeEntity(
        path = path,
        parentPath = parentOf(path),
        name = path.substringAfterLast('/'),
        isDirectory = false,
        content = content,
        mimeType = guessMimeType(path.substringAfterLast('/')),
        updatedAt = now,
        isPinned = pinned,
      )

      return listOf(
        dir("/"),
        dir("/C"),
        dir("/C/Program Files"),
        dir("/C/Program Files (x86)"),
        dir("/C/Windows"),
        dir("/C/Windows/System32"),
        dir("/C/Users"),
        dir("/C/Users/User"),
        dir("/C/Users/User/Desktop"),
        dir("/C/Users/User/Documents"),
        dir("/C/Users/User/Downloads"),
        dir("/C/Users/User/Scripts"),
        file(
          "/C/Users/User/Desktop/Baca_Saya.txt",
          """
          Selamat datang di TinyPC Windows Emulator!
          ==========================================
          Cara memasang aplikasi Windows (.exe):
          1. Buka ikon "Pasang EXE" di desktop atau bilah tugas bawah.
          2. Pilih file .exe / .msi asli dari penyimpanan HP Anda.
          3. Setup Wizard akan membaca header biner PE32/PE32+ asli
             (arsitektur x86/x64, DLL, entry point, SHA-256) lalu
             memasangnya ke C:\Program Files\ & membuat pintasan desktop.

          Catatan jujur:
          • Aplikasi bawaan (Chromium, Code, PhotoCraft, PdfCraft, Notepad,
            Kalkulator, Task Manager, Terminal) berjalan native di Android.
          • Eksekusi instruksi mesin x86/x64 Windows asli memerlukan runtime
            Wine + Box64/FEX yang tidak dibundel di APK Kotlin murni ini,
            sehingga aplikasi .exe eksternal dijalankan melalui Inspector
            & Log Runtime Wine agar Anda tetap bisa memeriksa kompatibilitas.
          """.trimIndent(),
          pinned = true,
        ),
        file(
          "/C/Users/User/Documents/Panduan_Wine_Prefix.md",
          """
          # Panduan Prefix C:\ TinyPC

          ## Struktur Drive Virtual
          - `C:\Program Files\` — Lokasi aplikasi .exe yang Anda pasang
          - `C:\Windows\System32\` — Konfigurasi sistem & DLL referensi
          - `C:\Users\User\Documents\` — Catatan dan dokumen kerja
          - `C:\Users\User\Downloads\` — Unduhan installer
          - `C:\Users\User\Scripts\` — Skrip `.py` dan `.bat`

          ## Perintah Terminal CMD
          - `dir` — Daftar berkas di folder aktif
          - `cd C:\Program Files` — Pindah folder
          - `wine --version` — Lihat konfigurasi Wine prefix
          - `sysinfo` — Info perangkat Android & RAM nyata
          - `tasklist` — Lihat jendela Windows yang sedang berjalan
          - `calc 25 * 8` — Hitung cepat
          """.trimIndent(),
        ),
        file(
          "/C/Users/User/Scripts/halo.py",
          """
          # Skrip Python Demo TinyPC
          os_name = "TinyPC Windows 10 Prefix"
          print("Halo dari", os_name)
          a = 64
          b = 32
          print("Arsitektur target:", a, "bit /", b, "bit")
          print("Status: siap menjalankan utilitas lokal.")
          """.trimIndent(),
        ),
        file(
          "/C/Users/User/Scripts/cek_sistem.bat",
          """
          @echo off
          echo === Pemeriksaan Sistem TinyPC ===
          ver
          sysinfo
          tasklist
          echo Selesai.
          """.trimIndent(),
        ),
        file(
          "/C/Users/User/Downloads/index_demo.html",
          """
          <!DOCTYPE html>
          <html lang="id">
          <head><meta charset="UTF-8"><title>Demo HTML TinyPC</title>
          <style>body{font-family:Segoe UI,sans-serif;background:#0f172a;color:#f1f5f9;padding:24px;}
          .win{max-width:480px;margin:auto;background:#1e293b;border:1px solid #38bdf8;border-radius:10px;padding:18px;}
          h2{color:#38bdf8;margin-top:0;}button{background:#0284c7;color:#fff;border:none;padding:8px 14px;border-radius:6px;cursor:pointer;}</style>
          </head><body><div class="win"><h2>Halaman Lokal Chromium</h2>
          <p>File ini berasal dari <code>C:\Users\User\Downloads\index_demo.html</code>.</p>
          <button onclick="alert('JavaScript aktif di TinyPC Chromium!')">Uji Alert</button></div></body></html>
          """.trimIndent(),
        ),
        file(
          "/C/Windows/win.ini",
          """
          ; TinyPC Wine Prefix Configuration
          [Windows]
          ProductName=TinyPC Windows 10 Compatibility Layer
          Architecture=x86_64
          SystemRoot=C:\Windows
          """.trimIndent(),
        ),
        file(
          "/C/Windows/System32/README_DLL.txt",
          """
          Daftar DLL standar yang dipetakan oleh pemeriksa kompatibilitas:
          - kernel32.dll (Win32 Base API)
          - user32.dll   (Window Manager & UI)
          - gdi32.dll    (Graphics Device Interface)
          - d3d11.dll    (Direct3D 11 / DXVK)
          - msvcrt.dll   (C Runtime Library)
          """.trimIndent(),
        ),
      )
    }
  }
}
