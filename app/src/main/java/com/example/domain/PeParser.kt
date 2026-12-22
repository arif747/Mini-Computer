package com.example.domain

import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class PeSectionInfo(
  val name: String,
  val virtualSize: Long,
  val rawSize: Long,
  val characteristicsHex: String,
)

data class PeParseResult(
  val isValidPe: Boolean,
  val formatLabel: String,
  val architecture: String,
  val subsystem: String,
  val entryPointHex: String,
  val compileTimestamp: String,
  val sectionCount: Int,
  val sections: List<PeSectionInfo>,
  val detectedDlls: List<String>,
  val fileSizeBytes: Long,
  val sha256Short: String,
  val summaryNote: String,
)

/**
 * Pure Kotlin Portable Executable (PE32 / PE32+) header & string scanner.
 * Reads real bytes from imported Windows .exe/.msi files to extract genuine binary metadata.
 */
object PeParser {

  private fun readU16LE(bytes: ByteArray, offset: Int): Int {
    if (offset < 0 || offset + 1 >= bytes.size) return 0
    return (bytes[offset].toInt() and 0xFF) or ((bytes[offset + 1].toInt() and 0xFF) shl 8)
  }

  private fun readU32LE(bytes: ByteArray, offset: Int): Long {
    if (offset < 0 || offset + 3 >= bytes.size) return 0L
    return ((bytes[offset].toLong() and 0xFF) or
      ((bytes[offset + 1].toLong() and 0xFF) shl 8) or
      ((bytes[offset + 2].toLong() and 0xFF) shl 16) or
      ((bytes[offset + 3].toLong() and 0xFF) shl 24))
  }

  fun parse(bytes: ByteArray, totalSize: Long = bytes.size.toLong()): PeParseResult {
    val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
    val shaShort = digest.take(8).joinToString("") { "%02x".format(it) }.uppercase(Locale.US)

    val dlls = scanDllStrings(bytes)

    // Check MZ magic
    if (bytes.size < 0x40 || readU16LE(bytes, 0) != 0x5A4D) {
      val isMsi = bytes.size >= 8 &&
        (bytes[0].toInt() and 0xFF) == 0xD0 &&
        (bytes[1].toInt() and 0xFF) == 0xCF &&
        (bytes[2].toInt() and 0xFF) == 0x11 &&
        (bytes[3].toInt() and 0xFF) == 0xE0
      return PeParseResult(
        isValidPe = false,
        formatLabel = if (isMsi) "Windows Installer (MSI/OLE)" else "Berkas Biner Non-PE",
        architecture = "Tidak terdeteksi",
        subsystem = if (isMsi) "MSI Package" else "Unknown",
        entryPointHex = "—",
        compileTimestamp = "—",
        sectionCount = 0,
        sections = emptyList(),
        detectedDlls = dlls,
        fileSizeBytes = totalSize,
        sha256Short = shaShort,
        summaryNote = if (isMsi) {
          "Paket installer MSI terdeteksi. Membutuhkan lapisan msiexec (Wine) untuk diekstrak & dijalankan."
        } else {
          "Header MZ/PE tidak ditemukan. Berkas ini mungkin bukan executable Windows standar atau rusak."
        },
      )
    }

    val peOffset = readU32LE(bytes, 0x3C).toInt()
    if (peOffset <= 0 || peOffset + 24 >= bytes.size ||
      readU32LE(bytes, peOffset) != 0x00004550L
    ) {
      return PeParseResult(
        isValidPe = false,
        formatLabel = "DOS Executable (MZ)",
        architecture = "16-bit x86 (DOS)",
        subsystem = "MS-DOS",
        entryPointHex = "—",
        compileTimestamp = "—",
        sectionCount = 0,
        sections = emptyList(),
        detectedDlls = dlls,
        fileSizeBytes = totalSize,
        sha256Short = shaShort,
        summaryNote = "Executable DOS klasik tanpa header PE32/PE32+.",
      )
    }

    val coff = peOffset + 4
    val machine = readU16LE(bytes, coff)
    val sectionCount = readU16LE(bytes, coff + 2)
    val timeDateStamp = readU32LE(bytes, coff + 4)
    val optionalHeaderSize = readU16LE(bytes, coff + 16)

    val archLabel = when (machine) {
      0x014C -> "x86 (32-bit)"
      0x8664 -> "x86_64 (64-bit)"
      0xAA64 -> "ARM64 (64-bit)"
      0x01C0, 0x01C4 -> "ARM (32-bit)"
      else -> "0x${machine.toString(16).uppercase(Locale.US)}"
    }

    val dateStr = if (timeDateStamp > 0L) {
      try {
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(timeDateStamp * 1000L))
      } catch (_: Exception) {
        "Tidak diketahui"
      }
    } else "Tidak diketahui"

    val opt = coff + 20
    val magic = readU16LE(bytes, opt)
    val formatLabel = when (magic) {
      0x010B -> "PE32 (Windows 32-bit)"
      0x020B -> "PE32+ (Windows 64-bit)"
      else -> "PE Executable"
    }

    val entryPointRva = readU32LE(bytes, opt + 16)
    val subsystemCode = readU16LE(bytes, opt + 68)
    val subsystemLabel = when (subsystemCode) {
      1 -> "Native"
      2 -> "Windows GUI"
      3 -> "Windows Console (CUI)"
      9 -> "Windows CE"
      else -> "Subsystem #$subsystemCode"
    }

    val sectionsOffset = opt + optionalHeaderSize
    val sections = mutableListOf<PeSectionInfo>()
    for (i in 0 until sectionCount.coerceAtMost(12)) {
      val sOff = sectionsOffset + i * 40
      if (sOff + 40 > bytes.size) break
      val nameBytes = bytes.copyOfRange(sOff, sOff + 8)
      val name = nameBytes.takeWhile { it != 0.toByte() }.toByteArray().toString(Charsets.US_ASCII)
        .ifBlank { "sec_$i" }
      val virtSize = readU32LE(bytes, sOff + 8)
      val rawSize = readU32LE(bytes, sOff + 16)
      val chars = readU32LE(bytes, sOff + 36)
      sections.add(
        PeSectionInfo(
          name = name,
          virtualSize = virtSize,
          rawSize = rawSize,
          characteristicsHex = "0x${chars.toString(16).uppercase(Locale.US)}",
        )
      )
    }

    val wineHint = when {
      machine == 0x8664 -> "Siap dianalisis untuk prefix win64 (memerlukan runtime Wine + Box64)."
      machine == 0x014C -> "Siap dianalisis untuk prefix win32 (memerlukan runtime Wine + Box86/WoW64)."
      machine == 0xAA64 -> "Binary Windows ARM64 (memerlukan runtime Wine ARM64)."
      else -> "Arsitektur khusus terdeteksi."
    }

    return PeParseResult(
      isValidPe = true,
      formatLabel = formatLabel,
      architecture = archLabel,
      subsystem = subsystemLabel,
      entryPointHex = "0x${entryPointRva.toString(16).uppercase(Locale.US).padStart(8, '0')}",
      compileTimestamp = dateStr,
      sectionCount = sectionCount,
      sections = sections,
      detectedDlls = dlls,
      fileSizeBytes = totalSize,
      sha256Short = shaShort,
      summaryNote = wineHint,
    )
  }

  private fun scanDllStrings(bytes: ByteArray): List<String> {
    // Limit scan to first 2 MB for snappy performance on mobile
    val scanLen = bytes.size.coerceAtMost(2 * 1024 * 1024)
    val ascii = StringBuilder(scanLen / 4)
    val found = linkedSetOf<String>()
    var run = StringBuilder()
    for (i in 0 until scanLen) {
      val b = bytes[i].toInt() and 0xFF
      if (b in 32..126) {
        run.append(b.toChar())
      } else {
        if (run.length in 5..40) {
          val token = run.toString()
          if (token.lowercase(Locale.US).endsWith(".dll") &&
            token.matches(Regex("[A-Za-z0-9._-]+\\.dll", RegexOption.IGNORE_CASE))
          ) {
            found.add(token.lowercase(Locale.US))
            if (found.size >= 24) break
          }
        }
        run = StringBuilder()
      }
    }
    @Suppress("UNUSED_VARIABLE")
    val ignored = ascii
    return found.toList().sorted()
  }

  fun formatBytes(bytes: Long): String = when {
    bytes >= 1024L * 1024L -> String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
    bytes >= 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
    else -> "$bytes B"
  }
}
