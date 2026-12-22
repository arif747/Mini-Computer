package com.example.domain

import com.example.data.local.InstalledExeEntity
import com.example.data.model.DesktopAppId
import com.example.data.model.DesktopSettings
import com.example.data.model.SystemTelemetry
import com.example.data.model.TerminalLineType
import com.example.data.repository.TinyPcRepository
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ShellResult(
  val lines: List<Pair<String, TerminalLineType>>,
  val newCwd: String? = null,
  val clearScreen: Boolean = false,
  val openApp: DesktopAppId? = null,
  val openFilePath: String? = null,
  val openExeId: Long? = null,
  val requestExit: Boolean = false,
)

class ShellInterpreter(
  private val repository: TinyPcRepository,
) {
  suspend fun execute(
    rawInput: String,
    cwd: String,
    settings: DesktopSettings,
    telemetry: SystemTelemetry,
    installedExes: List<InstalledExeEntity>,
    openWindowTitles: List<String>,
  ): ShellResult {
    val input = rawInput.trim()
    if (input.isEmpty() || input.equals("@echo off", true)) return ShellResult(emptyList())

    if (input.startsWith("echo ", true) && (input.contains(" >> ") || input.contains(" > "))) {
      val isAppend = input.contains(" >> ")
      val sep = if (isAppend) " >> " else " > "
      val left = input.substring(5).substringBefore(sep).trim().removeSurrounding("\"").removeSurrounding("'")
      val target = input.substringAfter(sep).trim()
      val fullPath = TinyPcRepository.resolvePath(cwd, target)
      val res = repository.writeFile(fullPath, if (isAppend) "\n$left" else left, append = isAppend)
      return if (res.isSuccess) {
        ShellResult(listOf("Berhasil ditulis ke ${TinyPcRepository.toWindowsPath(fullPath)}" to TerminalLineType.SUCCESS))
      } else {
        ShellResult(listOf("Akses ditolak: ${res.exceptionOrNull()?.message}" to TerminalLineType.ERROR))
      }
    }

    val tokens = tokenize(input)
    val cmd = tokens.firstOrNull()?.lowercase(Locale.US) ?: return ShellResult(emptyList())
    val args = tokens.drop(1)

    return when (cmd) {
      "help", "/?", "?" -> ShellResult(
        listOf(
          "Perintah TinyPC Command Prompt:" to TerminalLineType.INFO,
          "  DIR / LS [path]       Tampilkan isi direktori" to TerminalLineType.OUTPUT,
          "  CD <path>             Pindah direktori (cth: cd C:\\Program Files)" to TerminalLineType.OUTPUT,
          "  TYPE / CAT <file>     Tampilkan isi berkas teks" to TerminalLineType.OUTPUT,
          "  MKDIR <nama>          Buat folder baru" to TerminalLineType.OUTPUT,
          "  DEL / RM <file>       Hapus berkas atau folder" to TerminalLineType.OUTPUT,
          "  ECHO teks > file      Tulis teks ke berkas" to TerminalLineType.OUTPUT,
          "  WINE --version        Tampilkan info lapisan Wine & DXVK" to TerminalLineType.OUTPUT,
          "  WINE list             Daftar aplikasi .exe terpasang" to TerminalLineType.OUTPUT,
          "  WINE <nama.exe>       Buka inspector & log runtime .exe" to TerminalLineType.OUTPUT,
          "  SYSINFO / NEOFETCH    Spesifikasi perangkat & prefix" to TerminalLineType.OUTPUT,
          "  TASKLIST / PS         Daftar jendela aplikasi aktif" to TerminalLineType.OUTPUT,
          "  PYTHON <file.py>      Jalankan skrip Python sederhana" to TerminalLineType.OUTPUT,
          "  CALC <ekspresi>       Hitung matematika cepat" to TerminalLineType.OUTPUT,
          "  VER / DATE / TIME     Versi Windows & jam sistem" to TerminalLineType.OUTPUT,
          "  CLS / CLEAR / EXIT    Bersihkan layar atau tutup CMD" to TerminalLineType.OUTPUT,
        )
      )
      "cls", "clear" -> ShellResult(emptyList(), clearScreen = true)
      "ver" -> ShellResult(listOf("TinyPC ${settings.windowsVersion} [Prefix ${settings.wineArch} • ${settings.renderer}]" to TerminalLineType.INFO))
      "pwd" -> ShellResult(listOf(TinyPcRepository.toWindowsPath(cwd) to TerminalLineType.OUTPUT))
      "whoami" -> ShellResult(listOf("${settings.hostname}\\${settings.username}" to TerminalLineType.OUTPUT))
      "hostname" -> ShellResult(listOf(settings.hostname to TerminalLineType.OUTPUT))
      "date", "time" -> {
        val fmt = SimpleDateFormat("EEEE, dd/MM/yyyy HH:mm:ss", Locale("id", "ID"))
        ShellResult(listOf(fmt.format(Date()) to TerminalLineType.OUTPUT))
      }
      "echo" -> ShellResult(listOf(args.joinToString(" ") to TerminalLineType.OUTPUT))
      "dir", "ls" -> handleDir(cwd, args)
      "cd" -> handleCd(cwd, args)
      "mkdir", "md" -> handleMkdir(cwd, args)
      "type", "cat" -> handleType(cwd, args)
      "del", "rm", "erase" -> handleDel(cwd, args)
      "tasklist", "ps" -> {
        val out = mutableListOf(
          "Image Name                PID    Session" to TerminalLineType.INFO,
          "explorer.exe                4    Desktop" to TerminalLineType.OUTPUT,
        )
        openWindowTitles.forEachIndexed { i, title ->
          out.add("${title.take(24).padEnd(25)} ${100 + i}    GUI" to TerminalLineType.OUTPUT)
        }
        ShellResult(out)
      }
      "sysinfo", "systeminfo", "neofetch" -> ShellResult(
        listOf(
          "  ▄▄▄ ▄▄▄    ${settings.hostname}\\${settings.username}" to TerminalLineType.ASCII,
          "  █▄█ █▄█    ─────────────────────────────" to TerminalLineType.ASCII,
          "  ▀▄▀ ▀▄▀    OS: ${settings.windowsVersion} (TinyPC)" to TerminalLineType.INFO,
          "  ▀▀▀ ▀▀▀    Wine: ${settings.wineArch} • ${settings.renderer}" to TerminalLineType.OUTPUT,
          "             Host: ${telemetry.deviceModel} (Android ${telemetry.androidVersion})" to TerminalLineType.OUTPUT,
          "             CPU: ${telemetry.cpuCores} Core (${telemetry.abi})" to TerminalLineType.OUTPUT,
          "             RAM: ${telemetry.ramUsedMb} / ${telemetry.ramTotalMb} MB (${telemetry.ramPercent}%)" to TerminalLineType.OUTPUT,
          "             Disk C:\\: ${"%.1f".format(telemetry.storageUsedGb)} / ${"%.1f".format(telemetry.storageTotalGb)} GB" to TerminalLineType.OUTPUT,
          "             Baterai: ${telemetry.batteryPercent}% ${if (telemetry.isCharging) "(Mengisi)" else ""}" to TerminalLineType.SUCCESS,
          "             Aplikasi EXE: ${installedExes.size} terpasang" to TerminalLineType.OUTPUT,
        )
      )
      "wine" -> handleWine(args, settings, installedExes)
      "calc", "expr" -> {
        val expr = args.joinToString(" ")
        val res = ExpressionEvaluator.evaluate(expr)
        if (res.isSuccess) ShellResult(listOf("= ${ExpressionEvaluator.formatResult(res.getOrThrow())}" to TerminalLineType.SUCCESS))
        else ShellResult(listOf("calc: ${res.exceptionOrNull()?.message}" to TerminalLineType.ERROR))
      }
      "python", "python3", "py" -> handlePython(cwd, args)
      "bat", "sh", "cmd", "run" -> handleBatch(cwd, args, settings, telemetry, installedExes, openWindowTitles)
      "exit", "quit" -> ShellResult(listOf("Menutup Command Prompt..." to TerminalLineType.INFO), requestExit = true)
      else -> {
        // Check if command matches an installed .exe
        val exeMatch = installedExes.find {
          it.fileName.equals(cmd, true) || it.displayName.equals(cmd, true)
        }
        if (exeMatch != null) {
          ShellResult(
            listOf("Membuka Wine Runtime untuk ${exeMatch.fileName}..." to TerminalLineType.INFO),
            openApp = DesktopAppId.EXE_RUNNER,
            openExeId = exeMatch.id,
          )
        } else if (cmd.endsWith(".py")) {
          handlePython(cwd, listOf(tokens.first()))
        } else if (cmd.endsWith(".bat") || cmd.endsWith(".sh")) {
          handleBatch(cwd, listOf(tokens.first()), settings, telemetry, installedExes, openWindowTitles)
        } else {
          ShellResult(
            listOf(
              "'$cmd' tidak dikenali sebagai perintah internal atau eksternal." to TerminalLineType.ERROR,
              "Ketik 'help' untuk melihat daftar perintah, atau gunakan 'Pasang EXE' untuk file .exe." to TerminalLineType.INFO,
            )
          )
        }
      }
    }
  }

  private suspend fun handleDir(cwd: String, args: List<String>): ShellResult {
    val targetArg = args.firstOrNull { !it.startsWith("-") && !it.startsWith("/") }
    val dirPath = if (targetArg != null) TinyPcRepository.resolvePath(cwd, targetArg) else cwd
    val node = repository.getNode(dirPath)
      ?: return ShellResult(listOf("Sistem tidak dapat menemukan jalur yang ditentukan." to TerminalLineType.ERROR))
    if (!node.isDirectory) return ShellResult(listOf(node.name to TerminalLineType.OUTPUT))
    val kids = repository.getChildren(dirPath)
    val lines = mutableListOf(
      " Volume di drive C adalah TinyPC" to TerminalLineType.INFO,
      " Direktori dari ${TinyPcRepository.toWindowsPath(dirPath)}" to TerminalLineType.INFO,
      "" to TerminalLineType.OUTPUT,
    )
    if (kids.isEmpty()) {
      lines.add(" (Folder kosong)" to TerminalLineType.OUTPUT)
    } else {
      kids.forEach { item ->
        val kind = if (item.isDirectory) "<DIR>     " else item.content.length.toString().padStart(9) + " "
        lines.add("  $kind  ${item.name}" to if (item.isDirectory) TerminalLineType.INFO else TerminalLineType.OUTPUT)
      }
    }
    return ShellResult(lines)
  }

  private suspend fun handleCd(cwd: String, args: List<String>): ShellResult {
    if (args.isEmpty()) return ShellResult(listOf(TinyPcRepository.toWindowsPath(cwd) to TerminalLineType.OUTPUT))
    val target = args.joinToString(" ")
    val resolved = TinyPcRepository.resolvePath(cwd, target)
    val node = repository.getNode(resolved)
      ?: return ShellResult(listOf("Sistem tidak dapat menemukan jalur: $target" to TerminalLineType.ERROR))
    if (!node.isDirectory) return ShellResult(listOf("Nama direktori tidak valid." to TerminalLineType.ERROR))
    return ShellResult(emptyList(), newCwd = resolved)
  }

  private suspend fun handleMkdir(cwd: String, args: List<String>): ShellResult {
    val name = args.joinToString(" ").trim()
    if (name.isEmpty()) return ShellResult(listOf("Sintaks perintah salah. Gunakan: mkdir <nama>" to TerminalLineType.ERROR))
    val res = repository.createDirectory(TinyPcRepository.resolvePath(cwd, name))
    return if (res.isSuccess) ShellResult(listOf("Folder dibuat." to TerminalLineType.SUCCESS))
    else ShellResult(listOf("${res.exceptionOrNull()?.message}" to TerminalLineType.ERROR))
  }

  private suspend fun handleType(cwd: String, args: List<String>): ShellResult {
    val target = args.joinToString(" ").trim()
    if (target.isEmpty()) return ShellResult(listOf("Sintaks salah. Gunakan: type <berkas>" to TerminalLineType.ERROR))
    val node = repository.getNode(TinyPcRepository.resolvePath(cwd, target))
      ?: return ShellResult(listOf("Berkas tidak ditemukan: $target" to TerminalLineType.ERROR))
    if (node.isDirectory) return ShellResult(listOf("Akses ditolak: ini adalah folder." to TerminalLineType.ERROR))
    return ShellResult(node.content.lines().map { it to TerminalLineType.OUTPUT })
  }

  private suspend fun handleDel(cwd: String, args: List<String>): ShellResult {
    val target = args.joinToString(" ").trim()
    if (target.isEmpty()) return ShellResult(listOf("Sintaks salah. Gunakan: del <berkas>" to TerminalLineType.ERROR))
    val res = repository.deleteNode(TinyPcRepository.resolvePath(cwd, target))
    return if (res.isSuccess) ShellResult(listOf("Dihapus." to TerminalLineType.SUCCESS))
    else ShellResult(listOf("${res.exceptionOrNull()?.message}" to TerminalLineType.ERROR))
  }

  private fun handleWine(args: List<String>, settings: DesktopSettings, exes: List<InstalledExeEntity>): ShellResult {
    val sub = args.firstOrNull()?.lowercase(Locale.US)
    return when (sub) {
      null, "--version", "-v" -> ShellResult(
        listOf(
          "TinyPC Wine Prefix Configurator" to TerminalLineType.INFO,
          "Arsitektur : ${settings.wineArch} (${settings.windowsVersion})" to TerminalLineType.OUTPUT,
          "Renderer   : ${settings.renderer}" to TerminalLineType.OUTPUT,
          "Status     : Mesin eksekusi x86/x64 (Box64/Wine) belum dibundel." to TerminalLineType.INFO,
          "Gunakan 'wine list' untuk melihat file .exe terpasang di C:\\Program Files." to TerminalLineType.OUTPUT,
        )
      )
      "list" -> {
        if (exes.isEmpty()) {
          ShellResult(listOf("Belum ada aplikasi .exe terpasang. Buka 'Pasang EXE' untuk mengimpor." to TerminalLineType.INFO))
        } else {
          ShellResult(
            listOf("Aplikasi .exe di C:\\Program Files:" to TerminalLineType.INFO) +
              exes.map { "  [${it.architecture}] ${it.displayName} (${it.fileName})" to TerminalLineType.SUCCESS }
          )
        }
      }
      "cfg", "winecfg" -> ShellResult(listOf("Membuka Pengaturan Wine..." to TerminalLineType.INFO), openApp = DesktopAppId.SETTINGS)
      else -> {
        val target = args.joinToString(" ")
        val found = exes.find { it.fileName.equals(target, true) || it.displayName.contains(target, true) }
        if (found != null) {
          ShellResult(
            listOf("Membuka Wine Runtime Inspector untuk ${found.fileName}..." to TerminalLineType.INFO),
            openApp = DesktopAppId.EXE_RUNNER,
            openExeId = found.id,
          )
        } else {
          ShellResult(
            listOf(
              "wine: cannot find '$target' di prefix C:\\." to TerminalLineType.ERROR,
              "Pasang berkas .exe terlebih dahulu melalui ikon 'Pasang EXE'." to TerminalLineType.INFO,
            )
          )
        }
      }
    }
  }

  private suspend fun handlePython(cwd: String, args: List<String>): ShellResult {
    if (args.isEmpty()) return ShellResult(listOf("Penggunaan: python <file.py>" to TerminalLineType.INFO))
    val node = repository.getNode(TinyPcRepository.resolvePath(cwd, args.joinToString(" ")))
      ?: return ShellResult(listOf("python: berkas tidak ditemukan." to TerminalLineType.ERROR))
    val vars = mutableMapOf<String, String>()
    val outputs = mutableListOf<Pair<String, TerminalLineType>>()
    for (raw in node.content.lines()) {
      val line = raw.trim()
      if (line.isEmpty() || line.startsWith("#")) continue
      if (line.startsWith("print(") && line.endsWith(")")) {
        val inner = line.removePrefix("print(").removeSuffix(")")
        val rendered = splitArgs(inner).joinToString(" ") { evalPyVal(it.trim(), vars) }
        outputs.add(rendered to TerminalLineType.OUTPUT)
      } else if (line.contains("=") && !line.contains("==")) {
        vars[line.substringBefore("=").trim()] = evalPyVal(line.substringAfter("=").trim(), vars)
      }
    }
    return ShellResult(outputs.ifEmpty { listOf("(selesai tanpa output)" to TerminalLineType.INFO) })
  }

  private fun evalPyVal(expr: String, vars: Map<String, String>): String {
    if ((expr.startsWith("\"") && expr.endsWith("\"")) || (expr.startsWith("'") && expr.endsWith("'"))) {
      return expr.substring(1, expr.length - 1)
    }
    if (vars.containsKey(expr)) return vars[expr].orEmpty()
    var sub = expr
    vars.forEach { (k, v) -> if (v.toDoubleOrNull() != null) sub = sub.replace(Regex("\\b$k\\b"), v) }
    val c = ExpressionEvaluator.evaluate(sub)
    return if (c.isSuccess) ExpressionEvaluator.formatResult(c.getOrThrow()) else expr
  }

  private suspend fun handleBatch(
    cwd: String,
    args: List<String>,
    settings: DesktopSettings,
    telemetry: SystemTelemetry,
    exes: List<InstalledExeEntity>,
    windows: List<String>,
  ): ShellResult {
    val target = args.firstOrNull() ?: return ShellResult(listOf("Penggunaan: run <berkas.bat>" to TerminalLineType.ERROR))
    val node = repository.getNode(TinyPcRepository.resolvePath(cwd, target))
      ?: return ShellResult(listOf("Berkas tidak ditemukan: $target" to TerminalLineType.ERROR))
    val out = mutableListOf<Pair<String, TerminalLineType>>()
    var curCwd = cwd
    for (line in node.content.lines()) {
      val trimmed = line.trim()
      if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith("::") || trimmed.equals("@echo off", true)) continue
      val res = execute(trimmed, curCwd, settings, telemetry, exes, windows)
      out.addAll(res.lines)
      if (res.newCwd != null) curCwd = res.newCwd
    }
    return ShellResult(out, newCwd = curCwd)
  }

  private fun tokenize(input: String): List<String> {
    val tokens = mutableListOf<String>()
    val sb = StringBuilder()
    var inQuotes = false
    var q = '"'
    for (c in input) {
      when {
        (c == '"' || c == '\'') && !inQuotes -> { inQuotes = true; q = c }
        c == q && inQuotes -> inQuotes = false
        c.isWhitespace() && !inQuotes -> if (sb.isNotEmpty()) { tokens.add(sb.toString()); sb.clear() }
        else -> sb.append(c)
      }
    }
    if (sb.isNotEmpty()) tokens.add(sb.toString())
    return tokens
  }

  private fun splitArgs(input: String): List<String> {
    val out = mutableListOf<String>()
    val sb = StringBuilder()
    var inQ = false
    var q = '"'
    for (c in input) {
      when {
        (c == '"' || c == '\'') && !inQ -> { inQ = true; q = c; sb.append(c) }
        c == q && inQ -> { inQ = false; sb.append(c) }
        c == ',' && !inQ -> { out.add(sb.toString()); sb.clear() }
        else -> sb.append(c)
      }
    }
    if (sb.isNotEmpty()) out.add(sb.toString())
    return out
  }
}
