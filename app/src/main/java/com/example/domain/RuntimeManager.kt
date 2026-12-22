package com.example.domain

import android.app.ActivityManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.OpenableColumns
import com.example.data.local.InstalledExeEntity
import com.example.data.model.DesktopSettings
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.zip.GZIPInputStream
import java.util.zip.ZipInputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray

enum class RuntimeComponent(
  val id: String,
  val displayName: String,
  val subtitle: String,
  val binaryHints: List<String>,
  val officialReleasesUrl: String,
  val githubRepos: List<String>,
  val description: String,
) {
  WINE(
    id = "wine",
    displayName = "Wine / Hangover",
    subtitle = "Lapisan kompatibilitas Win32 API & DLL",
    binaryHints = listOf("wine", "wine64", "libwine.so", "libwine64.so", "wineserver", "libwineserver.so"),
    officialReleasesUrl = "https://github.com/GameNative/proton-wine/releases",
    githubRepos = listOf("alexvorxx/hangover-termux", "GameNative/proton-wine", "AndreRH/hangover", "Kron4ek/Wine-Builds"),
    description = "Menerjemahkan panggilan Windows API ke Linux/Android. Mendukung Hangover (Bionic/ARM64), Proton-Wine ARM64EC, dan Kron4ek Wine.",
  ),
  BOX64(
    id = "box64",
    displayName = "Box64",
    subtitle = "Emulator x86_64 → ARM64 (Dynarec)",
    binaryHints = listOf("box64", "libbox64.so"),
    officialReleasesUrl = "https://github.com/The412Banner/Nightlies/releases",
    githubRepos = listOf("The412Banner/Nightlies", "Xnick417x/winlator-nightly-wcp", "ptitSeb/box64"),
    description = "Penerjemah instruksi x86_64 berkecepatan tinggi dengan dynarec untuk perangkat ARM64.",
  ),
  FEX(
    id = "fex",
    displayName = "FEX-Emu / FEXCore",
    subtitle = "Emulator x86/x86_64 → ARM64EC Modern",
    binaryHints = listOf("FEXLoader", "fex", "libFEXLoader.so", "libarm64ecfex.so", "libwow64fex.so", "libFEXCore.so", "libwow64fex.dll", "libarm64ecfex.dll"),
    officialReleasesUrl = "https://github.com/The412Banner/Nightlies/releases",
    githubRepos = listOf("The412Banner/Nightlies", "Xnick417x/winlator-nightly-wcp"),
    description = "Backend emulasi FEXCore modern (ARM64EC/WoW64) yang dipakai bersama Wine/Proton di Android.",
  ),
  DXVK(
    id = "dxvk",
    displayName = "DXVK (Vulkan)",
    subtitle = "Translasi Direct3D 8/9/10/11 → Vulkan",
    binaryHints = listOf("d3d11.dll", "d3d9.dll", "dxgi.dll", "libdxvk.so"),
    officialReleasesUrl = "https://github.com/doitsujin/dxvk/releases",
    githubRepos = listOf("doitsujin/dxvk"),
    description = "Mengonversi panggilan grafis Direct3D game/aplikasi Windows menjadi Vulkan berkinerja tinggi.",
  ),
}

data class GitHubReleaseAsset(
  val repo: String,
  val tagName: String,
  val name: String,
  val downloadUrl: String,
  val sizeBytes: Long,
)

data class RuntimeComponentStatus(
  val component: RuntimeComponent,
  val isInstalled: Boolean,
  val isExecutable: Boolean,
  val fileCount: Int,
  val totalBytes: Long,
  val detectedBinaryPath: String?,
  val sourceNote: String,
)

data class DeviceRuntimeCapabilities(
  val primaryAbi: String,
  val isArm64: Boolean,
  val androidSdk: Int,
  val androidRelease: String,
  val glesVersion: String,
  val hasVulkan: Boolean,
  val freeStorageGb: Float,
  val nativeLibDir: String,
  val wxRestricted: Boolean,
)

data class RuntimeOverview(
  val components: List<RuntimeComponentStatus>,
  val capabilities: DeviceRuntimeCapabilities,
  val bundledManifest: String? = null,
) {
  fun statusOf(component: RuntimeComponent): RuntimeComponentStatus =
    components.first { it.component == component }

  val canExecuteWineBox64: Boolean
    get() = statusOf(RuntimeComponent.WINE).isExecutable && statusOf(RuntimeComponent.BOX64).isExecutable

  val canExecuteWineFex: Boolean
    get() = statusOf(RuntimeComponent.WINE).isExecutable && statusOf(RuntimeComponent.FEX).isExecutable

  val anyNativeReady: Boolean
    get() = canExecuteWineBox64 || canExecuteWineFex
}

data class LaunchSpec(
  val command: List<String>,
  val env: Map<String, String>,
  val workingDir: File,
  val missingComponents: List<String>,
  val canExecuteDirectly: Boolean,
  val shellScript: String,
)

class RuntimeManager(private val context: Context) {

  private val runtimeRoot: File
    get() = File(context.filesDir, "runtime").apply { mkdirs() }

  private val winePrefixDir: File
    get() = File(context.filesDir, "wine_prefix").apply { mkdirs() }

  private fun componentDir(component: RuntimeComponent): File =
    File(runtimeRoot, component.id).apply { mkdirs() }

  fun inspectOverview(): RuntimeOverview {
    val nativeDir = File(context.applicationInfo.nativeLibraryDir)
    val statuses = RuntimeComponent.entries.map { component ->
      inspectComponent(component, nativeDir)
    }
    return RuntimeOverview(
      components = statuses,
      capabilities = readCapabilities(nativeDir),
      bundledManifest = readBundledManifest(),
    )
  }

  private fun readBundledManifest(): String? = try {
    val entries = context.assets.list("runtime").orEmpty()
    if ("bundled-manifest.txt" in entries) {
      context.assets.open("runtime/bundled-manifest.txt").bufferedReader().use { it.readText() }.trim().takeIf { it.isNotEmpty() }
    } else null
  } catch (_: Exception) {
    null
  }

  suspend fun extractBundledAssetsIfPresent(onProgress: (String) -> Unit): Result<Int> = withContext(Dispatchers.IO) {
    try {
      val entries = context.assets.list("runtime").orEmpty()
      var extracted = 0
      for (name in entries) {
        val lower = name.lowercase(Locale.US)
        if (lower == "bundled-manifest.txt") continue
        val comp = RuntimeComponent.entries.firstOrNull { lower.startsWith(it.id) } ?: continue
        val marker = File(componentDir(comp), ".extracted_$name")
        if (marker.exists()) continue
        onProgress("Mengekstrak bundel ${comp.displayName} ($name)...")
        context.assets.open("runtime/$name").use { raw ->
          val res = extractStreamByName(name, BufferedInputStream(raw), componentDir(comp), onProgress)
          if (res.isSuccess) {
            marker.writeText(System.currentTimeMillis().toString())
            extracted += 1
          }
        }
      }
      Result.success(extracted)
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun fetchReleaseAssets(component: RuntimeComponent): Result<List<GitHubReleaseAsset>> = withContext(Dispatchers.IO) {
    val collected = mutableListOf<GitHubReleaseAsset>()
    var lastError: Exception? = null

    fun matchesComponent(lowerName: String): Boolean = when (component) {
      RuntimeComponent.WINE ->
        lowerName.contains("hangover") || lowerName.contains("wine") || lowerName.contains("proton")
      RuntimeComponent.BOX64 ->
        lowerName.contains("box64")
      RuntimeComponent.FEX ->
        lowerName.contains("fex") || lowerName.contains("arm64ecfex") || lowerName.contains("wow64fex")
      RuntimeComponent.DXVK ->
        lowerName.contains("dxvk")
    }

    fun matchesSupportedExt(lowerName: String): Boolean =
      lowerName.endsWith(".tar.gz") || lowerName.endsWith(".tgz") ||
        lowerName.endsWith(".zip") || lowerName.endsWith(".tar.xz") ||
        lowerName.endsWith(".tar.zst") || lowerName.endsWith(".tar") ||
        lowerName.endsWith(".wcp") || lowerName.endsWith(".wcp.xz") ||
        lowerName.endsWith(".wcp.zst") || lowerName.endsWith(".deb")

    for (repo in component.githubRepos) {
      var conn: HttpURLConnection? = null
      try {
        val apiUrl = "https://api.github.com/repos/$repo/releases?per_page=20"
        conn = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
          connectTimeout = 10000
          readTimeout = 15000
          setRequestProperty("Accept", "application/vnd.github+json")
          setRequestProperty("User-Agent", "TinyPC-Android/2.5")
        }
        if (conn.responseCode !in 200..299) continue
        val body = conn.inputStream.bufferedReader().use { it.readText() }
        val releases = JSONArray(body)
        for (i in 0 until releases.length()) {
          val rel = releases.optJSONObject(i) ?: continue
          val tag = rel.optString("tag_name", "latest")
          val assets = rel.optJSONArray("assets") ?: continue
          for (j in 0 until assets.length()) {
            val a = assets.optJSONObject(j) ?: continue
            val name = a.optString("name", "")
            val url = a.optString("browser_download_url", "")
            val size = a.optLong("size", 0L)
            val lower = name.lowercase(Locale.US)
            if (matchesComponent(lower) && matchesSupportedExt(lower) && url.startsWith("https://")) {
              collected.add(GitHubReleaseAsset(repo = repo, tagName = tag, name = name, downloadUrl = url, sizeBytes = size))
            }
          }
        }
      } catch (e: Exception) {
        lastError = e
      } finally {
        conn?.disconnect()
      }
      if (collected.size >= 16) break
    }

    // Supplement with Winlator nightly contents.json (covers Box64, WOWBox64, FEXCore even on API rate limit)
    if (component == RuntimeComponent.BOX64 || component == RuntimeComponent.FEX || component == RuntimeComponent.DXVK) {
      var idxConn: HttpURLConnection? = null
      try {
        val idxUrl = "https://raw.githubusercontent.com/Xnick417x/winlator-nightly-wcp/refs/heads/main/contents.json"
        idxConn = (URL(idxUrl).openConnection() as HttpURLConnection).apply {
          connectTimeout = 8000
          readTimeout = 12000
          setRequestProperty("User-Agent", "TinyPC-Android/2.5")
        }
        if (idxConn.responseCode in 200..299) {
          val items = JSONArray(idxConn.inputStream.bufferedReader().use { it.readText() })
          for (i in 0 until items.length()) {
            val obj = items.optJSONObject(i) ?: continue
            val type = obj.optString("type", "").lowercase(Locale.US)
            val verName = obj.optString("verName", obj.optString("ver", obj.optString("name", "nightly")))
            val remoteUrl = obj.optString("remoteUrl", "").ifBlank { obj.optString("url", "") }
            val fileName = remoteUrl.substringAfterLast('/').substringBefore('?').ifBlank { "$type-$verName.wcp" }
            val lower = "${type}_$fileName".lowercase(Locale.US)
            if (matchesComponent(lower) && remoteUrl.startsWith("https://")) {
              collected.add(
                GitHubReleaseAsset(
                  repo = "winlator-nightly-wcp",
                  tagName = verName,
                  name = fileName,
                  downloadUrl = remoteUrl,
                  sizeBytes = 0L,
                )
              )
            }
          }
        }
      } catch (e: Exception) {
        if (lastError == null) lastError = e
      } finally {
        idxConn?.disconnect()
      }
    }
    if (collected.isEmpty() && lastError != null) {
      Result.failure(lastError)
    } else {
      Result.success(collected.distinctBy { it.downloadUrl }.take(14))
    }
  }

  private fun readCapabilities(nativeDir: File): DeviceRuntimeCapabilities {
    val primaryAbi = Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown"
    val isArm64 = Build.SUPPORTED_ABIS.any { it.contains("arm64", ignoreCase = true) }
    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    val gles = am?.deviceConfigurationInfo?.glEsVersion ?: "2.0"
    val hasVulkan = context.packageManager.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_VERSION)
    val freeGb = try {
      val s = StatFs(Environment.getDataDirectory().path)
      s.availableBytes.toFloat() / (1024f * 1024f * 1024f)
    } catch (_: Exception) {
      0f
    }
    return DeviceRuntimeCapabilities(
      primaryAbi = primaryAbi,
      isArm64 = isArm64,
      androidSdk = Build.VERSION.SDK_INT,
      androidRelease = Build.VERSION.RELEASE ?: "?",
      glesVersion = gles,
      hasVulkan = hasVulkan,
      freeStorageGb = freeGb,
      nativeLibDir = nativeDir.absolutePath,
      wxRestricted = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q,
    )
  }

  private fun inspectComponent(component: RuntimeComponent, nativeDir: File): RuntimeComponentStatus {
    // 1. Check APK nativeLibraryDir first (preferred exec-capable path on Android 10+)
    val nativeMatches = nativeDir.listFiles()?.filter { f ->
      component.binaryHints.any { hint -> f.name.equals(hint, ignoreCase = true) }
    }.orEmpty()
    if (nativeMatches.isNotEmpty()) {
      val first = nativeMatches.first()
      return RuntimeComponentStatus(
        component = component,
        isInstalled = true,
        isExecutable = first.canExecute() || component == RuntimeComponent.DXVK,
        fileCount = nativeMatches.size,
        totalBytes = nativeMatches.sumOf { it.length() },
        detectedBinaryPath = first.absolutePath,
        sourceNote = "Bundel nativeLibraryDir (exec-ready)",
      )
    }

    // 2. Check user-imported/downloaded directory in filesDir/runtime/<id>
    val dir = componentDir(component)
    val allFiles = dir.walkTopDown().filter { it.isFile }.toList()
    if (allFiles.isEmpty()) {
      return RuntimeComponentStatus(
        component = component,
        isInstalled = false,
        isExecutable = false,
        fileCount = 0,
        totalBytes = 0L,
        detectedBinaryPath = null,
        sourceNote = "Belum terpasang",
      )
    }
    val matchedBin = allFiles.firstOrNull { f ->
      component.binaryHints.any { hint -> f.name.equals(hint, ignoreCase = true) }
    }
    val executable = if (component == RuntimeComponent.DXVK) {
      matchedBin != null
    } else {
      matchedBin != null && matchedBin.canExecute()
    }
    val note = when {
      matchedBin != null && executable -> "Terpasang & siap (${matchedBin.name})"
      matchedBin != null -> "Terdeteksi di filesDir (dibatasi W^X noexec pada Android 10+)"
      else -> "${allFiles.size} berkas diekstrak (binary utama belum ditemukan)"
    }
    return RuntimeComponentStatus(
      component = component,
      isInstalled = true,
      isExecutable = executable,
      fileCount = allFiles.size,
      totalBytes = allFiles.sumOf { it.length() },
      detectedBinaryPath = matchedBin?.absolutePath ?: allFiles.first().absolutePath,
      sourceNote = note,
    )
  }

  suspend fun removeComponent(component: RuntimeComponent) = withContext(Dispatchers.IO) {
    componentDir(component).deleteRecursively()
    componentDir(component)
  }

  suspend fun importRuntimeArchive(
    uri: Uri,
    component: RuntimeComponent,
    onProgress: (String) -> Unit,
  ): Result<String> = withContext(Dispatchers.IO) {
    try {
      var fileName = "${component.id}.zip"
      context.contentResolver.query(uri, null, null, null, null)?.use { c ->
        val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (idx >= 0 && c.moveToFirst()) fileName = c.getString(idx) ?: fileName
      }
      val targetDir = componentDir(component)
      onProgress("Membaca $fileName...")
      context.contentResolver.openInputStream(uri)?.use { stream ->
        extractStreamByName(fileName, BufferedInputStream(stream), targetDir, onProgress)
      } ?: return@withContext Result.failure(IllegalStateException("Tidak dapat membuka arsip runtime"))
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun downloadRuntimeFromUrl(
    rawUrl: String,
    component: RuntimeComponent,
    onProgress: (String, Float) -> Unit,
  ): Result<String> = withContext(Dispatchers.IO) {
    val cleanUrl = rawUrl.trim()
    if (!cleanUrl.startsWith("https://") && !cleanUrl.startsWith("http://")) {
      return@withContext Result.failure(IllegalArgumentException("URL harus diawali https://"))
    }
    val tempFile = File(context.cacheDir, "rt_${component.id}_${System.currentTimeMillis()}.bin")
    var conn: HttpURLConnection? = null
    try {
      onProgress("Menghubungkan ke server...", 0f)
      conn = (URL(cleanUrl).openConnection() as HttpURLConnection).apply {
        instanceFollowRedirects = true
        connectTimeout = 15000
        readTimeout = 30000
        setRequestProperty("User-Agent", "TinyPC-Android/2.5")
      }
      val code = conn.responseCode
      if (code !in 200..299) {
        return@withContext Result.failure(IllegalStateException("HTTP Error $code"))
      }
      val total = conn.contentLengthLong.coerceAtLeast(0L)
      var downloaded = 0L
      val fileName = cleanUrl.substringAfterLast('/').substringBefore('?').ifBlank { "${component.id}.zip" }

      conn.inputStream.use { inp ->
        FileOutputStream(tempFile).use { out ->
          val buf = ByteArray(16 * 1024)
          while (true) {
            val n = inp.read(buf)
            if (n <= 0) break
            out.write(buf, 0, n)
            downloaded += n
            val frac = if (total > 0L) (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
            onProgress("Mengunduh ${PeParser.formatBytes(downloaded)}${if (total > 0) " / ${PeParser.formatBytes(total)}" else ""}...", frac)
          }
        }
      }
      val res = tempFile.inputStream().use { stream ->
        extractStreamByName(fileName, BufferedInputStream(stream), componentDir(component)) { msg ->
          onProgress(msg, 1f)
        }
      }
      tempFile.delete()
      res
    } catch (e: Exception) {
      tempFile.delete()
      Result.failure(e)
    } finally {
      conn?.disconnect()
    }
  }

  private fun extractStreamByName(
    fileName: String,
    input: InputStream,
    targetDir: File,
    onProgress: (String) -> Unit,
  ): Result<String> {
    val buffered = if (input is BufferedInputStream) input else BufferedInputStream(input)
    buffered.mark(512)
    val magic = ByteArray(6)
    val readMagic = buffered.read(magic)
    buffered.reset()

    val isZipMagic = readMagic >= 4 && magic[0] == 0x50.toByte() && magic[1] == 0x4B.toByte()
    val isGzipMagic = readMagic >= 2 && magic[0] == 0x1F.toByte() && magic[1] == 0x8B.toByte()
    val isXzMagic = readMagic >= 6 && magic[0] == 0xFD.toByte() && magic[1] == 0x37.toByte() &&
      magic[2] == 0x7A.toByte() && magic[3] == 0x58.toByte() && magic[4] == 0x5A.toByte()
    val isZstMagic = readMagic >= 4 && magic[0] == 0x28.toByte() && magic[1] == 0xB5.toByte() &&
      magic[2] == 0x2F.toByte() && magic[3] == 0xFD.toByte()

    val lower = fileName.lowercase(Locale.US)
    val canonicalTarget = targetDir.canonicalPath

    return when {
      isZipMagic || lower.endsWith(".zip") -> {
        var count = 0
        ZipInputStream(buffered).use { zis ->
          while (true) {
            val entry = zis.nextEntry ?: break
            val outFile = File(targetDir, entry.name)
            // Zip-Slip guard
            if (!outFile.canonicalPath.startsWith(canonicalTarget + File.separator) &&
              outFile.canonicalPath != canonicalTarget
            ) {
              continue
            }
            if (entry.isDirectory) {
              outFile.mkdirs()
            } else {
              outFile.parentFile?.mkdirs()
              FileOutputStream(outFile).use { out -> zis.copyTo(out) }
              maybeMarkExecutable(outFile)
              count += 1
              if (count % 25 == 0) onProgress("Mengekstrak $count berkas...")
            }
            zis.closeEntry()
          }
        }
        Result.success("Berhasil mengekstrak $count berkas dari $fileName")
      }
      isGzipMagic || lower.endsWith(".tar.gz") || lower.endsWith(".tgz") -> {
        val count = extractTar(GZIPInputStream(buffered), targetDir, canonicalTarget, onProgress)
        Result.success("Berhasil mengekstrak $count berkas dari $fileName")
      }
      lower.endsWith(".tar") -> {
        val count = extractTar(buffered, targetDir, canonicalTarget, onProgress)
        Result.success("Berhasil mengekstrak $count berkas dari $fileName")
      }
      isXzMagic || isZstMagic || lower.endsWith(".xz") || lower.endsWith(".txz") || lower.endsWith(".zst") -> {
        // Save archive honestly; pure Kotlin does not bundle native xz/zstd decompressor
        val saved = File(targetDir, fileName.replace(Regex("[^A-Za-z0-9._-]"), "_"))
        FileOutputStream(saved).use { out -> buffered.copyTo(out) }
        Result.success(
          "Arsip $fileName disimpan (${PeParser.formatBytes(saved.length())}). Ekstrak otomatis di HP mendukung .zip/.tar.gz; untuk .tar.xz/.zst/.wcp gunakan bundler GitHub Actions atau konversi ke .tar.gz."
        )
      }
      else -> {
        // Single binary file drop (e.g. box64, wine64, FEXLoader, d3d11.dll)
        val safeName = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val outFile = File(targetDir, safeName)
        FileOutputStream(outFile).use { out -> buffered.copyTo(out) }
        maybeMarkExecutable(outFile)
        Result.success("Berkas $safeName disimpan (${PeParser.formatBytes(outFile.length())})")
      }
    }
  }

  private fun extractTar(
    rawStream: InputStream,
    targetDir: File,
    canonicalTarget: String,
    onProgress: (String) -> Unit,
  ): Int {
    val header = ByteArray(512)
    var count = 0
    while (true) {
      val read = readFully(rawStream, header)
      if (read < 512 || header.all { it == 0.toByte() }) break
      val name = header.copyOfRange(0, 100).takeWhile { it != 0.toByte() }.toByteArray().toString(Charsets.UTF_8).trim()
      val sizeStr = header.copyOfRange(124, 136).takeWhile { it != 0.toByte() && it != ' '.code.toByte() }
        .toByteArray().toString(Charsets.US_ASCII).trim()
      val size = sizeStr.toLongOrNull(8) ?: 0L
      val typeFlag = header[156].toInt().toChar()
      if (name.isEmpty()) break

      val outFile = File(targetDir, name)
      val safe = outFile.canonicalPath.startsWith(canonicalTarget + File.separator) || outFile.canonicalPath == canonicalTarget

      if (typeFlag == '5' && safe) {
        outFile.mkdirs()
      } else if ((typeFlag == '0' || typeFlag == '\u0000') && safe) {
        outFile.parentFile?.mkdirs()
        var remaining = size
        val buf = ByteArray(8192)
        FileOutputStream(outFile).use { out ->
          while (remaining > 0L) {
            val toRead = remaining.coerceAtMost(buf.size.toLong()).toInt()
            val n = rawStream.read(buf, 0, toRead)
            if (n <= 0) break
            out.write(buf, 0, n)
            remaining -= n
          }
        }
        maybeMarkExecutable(outFile)
        count += 1
        if (count % 25 == 0) onProgress("Mengekstrak $count berkas...")
      } else {
        skipFully(rawStream, size)
      }
      val padding = (512L - (size % 512L)) % 512L
      if (padding > 0L) skipFully(rawStream, padding)
    }
    return count
  }

  private fun readFully(stream: InputStream, buf: ByteArray): Int {
    var total = 0
    while (total < buf.size) {
      val n = stream.read(buf, total, buf.size - total)
      if (n <= 0) break
      total += n
    }
    return total
  }

  private fun skipFully(stream: InputStream, bytes: Long) {
    var rem = bytes
    val scratch = ByteArray(4096)
    while (rem > 0L) {
      val n = stream.read(scratch, 0, rem.coerceAtMost(scratch.size.toLong()).toInt())
      if (n <= 0) break
      rem -= n
    }
  }

  private fun maybeMarkExecutable(file: File) {
    try {
      val isBinPath = file.absolutePath.contains("/bin/") ||
        file.name in setOf("wine", "wine64", "wineserver", "box64", "FEXLoader", "fex")
      val isElf = file.length() >= 4L && file.inputStream().use { s ->
        val m = ByteArray(4)
        s.read(m) == 4 && m[0] == 0x7F.toByte() && m[1] == 'E'.code.toByte() && m[2] == 'L'.code.toByte() && m[3] == 'F'.code.toByte()
      }
      if (isBinPath || isElf) {
        file.setExecutable(true, false)
      }
    } catch (_: Exception) {
    }
  }

  fun buildLaunchSpec(
    exe: InstalledExeEntity,
    settings: DesktopSettings,
    translator: String = exe.translatorEngine,
    dynarecPreset: String = exe.dynarecPreset,
    dxvkHud: Boolean = settings.dxvkHud,
  ): LaunchSpec {
    val overview = inspectOverview()
    val wineStatus = overview.statusOf(RuntimeComponent.WINE)
    val boxStatus = overview.statusOf(RuntimeComponent.BOX64)
    val fexStatus = overview.statusOf(RuntimeComponent.FEX)

    val useFex = translator.equals("fex", ignoreCase = true)
    val chosenStatus = if (useFex) fexStatus else boxStatus
    val chosenLabel = if (useFex) "FEXLoader (FEX-Emu)" else "box64"

    val missing = mutableListOf<String>()
    if (!wineStatus.isExecutable) missing.add("Wine/Hangover (${wineStatus.sourceNote})")
    if (!chosenStatus.isExecutable) missing.add("$chosenLabel (${chosenStatus.sourceNote})")

    val wineBin = wineStatus.detectedBinaryPath ?: "wine64"
    val transBin = chosenStatus.detectedBinaryPath ?: if (useFex) "FEXLoader" else "box64"

    val env = linkedMapOf(
      "WINEPREFIX" to winePrefixDir.absolutePath,
      "WINEARCH" to exe.wineArch,
      "WINEDEBUG" to "-all",
      "DISPLAY" to ":0",
      "WINEESYNC" to "0",
      "WINEFSYNC" to "0",
    )

    if (useFex) {
      env["FEX_MULTIBLOCK"] = if (dynarecPreset == "safe") "0" else "1"
      env["FEX_TSOENABLED"] = if (dynarecPreset == "performance") "0" else "1"
      env["FEX_ROOTFS"] = componentDir(RuntimeComponent.FEX).absolutePath
    } else {
      when (dynarecPreset.lowercase(Locale.US)) {
        "performance" -> {
          env["BOX64_DYNAREC"] = "1"
          env["BOX64_DYNAREC_BIGBLOCK"] = "3"
          env["BOX64_DYNAREC_SAFEFLAGS"] = "0"
          env["BOX64_DYNAREC_FASTNAN"] = "1"
          env["BOX64_DYNAREC_FASTROUND"] = "1"
          env["BOX64_DYNAREC_STRONGMEM"] = "0"
        }
        "safe" -> {
          env["BOX64_DYNAREC"] = "0"
          env["BOX64_DYNAREC_STRONGMEM"] = "2"
        }
        else -> {
          env["BOX64_DYNAREC"] = "1"
          env["BOX64_DYNAREC_BIGBLOCK"] = "1"
          env["BOX64_DYNAREC_SAFEFLAGS"] = "1"
          env["BOX64_DYNAREC_FASTNAN"] = "0"
          env["BOX64_DYNAREC_STRONGMEM"] = "1"
        }
      }
    }

    if (exe.renderer.contains("DXVK", ignoreCase = true)) {
      env["WINEDLLOVERRIDES"] = "d3d11,d3d10core,d3d9,dxgi=n,b"
      env["DXVK_ASYNC"] = "1"
      if (dxvkHud) env["DXVK_HUD"] = "fps,memory,devinfo"
    }

    val cmdList = buildList {
      add(transBin)
      add(wineBin)
      add(exe.realLocalPath)
      if (exe.launchArgs.isNotBlank()) {
        addAll(exe.launchArgs.trim().split(Regex("\\s+")))
      }
    }

    val script = buildString {
      appendLine("#!/bin/sh")
      appendLine("# Skrip peluncuran Wine + ${if (useFex) "FEX-Emu" else "Box64"} (dibuat oleh TinyPC)")
      env.forEach { (k, v) -> appendLine("export $k=\"$v\"") }
      appendLine("cd \"${File(exe.realLocalPath).parent ?: winePrefixDir.absolutePath}\"")
      appendLine("exec ${cmdList.joinToString(" ") { "\"$it\"" }}")
    }

    val workDir = File(exe.realLocalPath).parentFile?.takeIf { it.exists() } ?: winePrefixDir
    return LaunchSpec(
      command = cmdList,
      env = env,
      workingDir = workDir,
      missingComponents = missing,
      canExecuteDirectly = missing.isEmpty(),
      shellScript = script,
    )
  }

  suspend fun launchExeNative(
    spec: LaunchSpec,
    onLog: (String) -> Unit,
  ): Result<Int> = withContext(Dispatchers.IO) {
    if (!spec.canExecuteDirectly) {
      return@withContext Result.failure(
        IllegalStateException("Runtime native belum siap: ${spec.missingComponents.joinToString("; ")}")
      )
    }
    try {
      onLog("[exec] ${spec.command.joinToString(" ")}")
      val pb = ProcessBuilder(spec.command)
        .directory(spec.workingDir)
        .redirectErrorStream(true)
      pb.environment().putAll(spec.env)
      val process = pb.start()
      process.inputStream.bufferedReader().useLines { lines ->
        lines.forEach { line -> onLog("[stdout] $line") }
      }
      val exitCode = process.waitFor()
      onLog("[exit] Kode keluar: $exitCode")
      Result.success(exitCode)
    } catch (e: Exception) {
      Result.failure(e)
    }
  }
}
