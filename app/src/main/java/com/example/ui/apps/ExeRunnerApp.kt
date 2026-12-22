package com.example.ui.apps

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.InstalledExeEntity
import com.example.domain.PeParser
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.JetBrainsMonoFont
import com.example.ui.theme.TerminalBg

@Composable
fun ExeRunnerApp(
  exe: InstalledExeEntity?,
  onSaveConfig: (InstalledExeEntity) -> Unit,
  onUninstall: (InstalledExeEntity) -> Unit,
) {
  if (exe == null) {
    Column(
      modifier = Modifier.fillMaxSize().background(Color(0xFF0F172A)),
      verticalArrangement = Arrangement.Center,
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text("Aplikasi .exe tidak ditemukan.", color = Color.White)
    }
    return
  }

  var tabIndex by remember { mutableIntStateOf(0) }
  var wineArch by remember(exe.id) { mutableStateOf(exe.wineArch) }
  var winVer by remember(exe.id) { mutableStateOf(exe.windowsVersion) }
  var renderer by remember(exe.id) { mutableStateOf(exe.renderer) }
  var launchArgs by remember(exe.id) { mutableStateOf(exe.launchArgs) }
  val logs = remember(exe.id) {
    mutableStateListOf(
      "[prefix] C:\\Program Files -> ${exe.fullVirtualPath}",
      "[pe] Format: ${exe.peFormat} | Arsitektur: ${exe.architecture}",
      "[pe] Subsystem: ${exe.subsystem} | Entry: ${exe.entryPointHex}",
      "[pe] SHA-256 (prefix): ${exe.sha256Short}",
      "[wine] Menyiapkan environment $wineArch ($winVer, $renderer)...",
      "[info] Runtime eksekusi native x86/x64 (Wine + Box64/FEX) belum dibundel di APK ini.",
      "[info] Gunakan tab 'DLL & Seksi PE' untuk memeriksa dependensi biner asli.",
    )
  }

  val dllList = remember(exe.detectedDlls) {
    exe.detectedDlls.split(',').map { it.trim() }.filter { it.isNotEmpty() }
  }
  val sections = remember(exe.sectionsSummary) {
    exe.sectionsSummary.lines().filter { it.isNotBlank() }.map { line ->
      val p = line.split('|')
      Triple(p.getOrNull(0) ?: "?", p.getOrNull(1)?.toLongOrNull() ?: 0L, p.getOrNull(3) ?: "0x0")
    }
  }

  Column(modifier = Modifier.fillMaxSize().background(Color(0xFF0F172A))) {
    TabRow(selectedTabIndex = tabIndex, containerColor = Color(0xFF131C30), contentColor = CyanAccent) {
      Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("Runtime & Log") })
      Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("DLL & Seksi PE") })
      Tab(selected = tabIndex == 2, onClick = { tabIndex = 2 }, text = { Text("Setelan Wine") })
    }

    when (tabIndex) {
      0 -> LazyColumn(
        modifier = Modifier.weight(1f).fillMaxWidth(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        item {
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = AmberAccent.copy(alpha = 0.13f),
            border = BorderStroke(0.8.dp, AmberAccent.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Icon(Icons.Rounded.Warning, contentDescription = null, tint = AmberAccent, modifier = Modifier.size(18.dp))
              Text(
                "Berkas .exe tersimpan di prefix C:\\ lokal dan sudah dianalisis secara nyata. Untuk mengeksekusi instruksi mesin x86/x64 secara penuh diperlukan paket native Wine + Box64/FEX terpisah.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFFDE68A),
              )
            }
          }
        }
        item {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(
              onClick = {
                logs.add("[check] Memverifikasi biner: ${exe.fileName} (${PeParser.formatBytes(exe.fileSizeBytes)})")
                logs.add("[check] ${exe.summaryNote}")
                logs.add("[check] Dependensi DLL terbaca: ${dllList.size} pustaka.")
              },
              colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent, contentColor = Color(0xFF052016)),
            ) {
              Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Uji Kompatibilitas")
            }
            OutlinedButton(onClick = { onUninstall(exe) }) {
              Icon(Icons.Rounded.Delete, contentDescription = null, tint = Color(0xFFFB7185), modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Hapus EXE", color = Color(0xFFFB7185))
            }
          }
        }
        item {
          Surface(shape = RoundedCornerShape(8.dp), color = TerminalBg, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
              logs.forEach { line ->
                Text(
                  text = line,
                  style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFont),
                  color = when {
                    line.startsWith("[pe]") -> CyanAccent
                    line.startsWith("[check]") -> EmeraldAccent
                    line.startsWith("[info]") -> AmberAccent
                    else -> Color(0xFFE2E8F0)
                  },
                )
              }
            }
          }
        }
      }

      1 -> LazyColumn(
        modifier = Modifier.weight(1f).fillMaxWidth(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        item {
          Text("METADATA HEADER PE", style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFont, fontWeight = FontWeight.Bold), color = CyanAccent)
        }
        item {
          Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFF151F33), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text("Format: ${exe.peFormat}", style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFont), color = Color.White)
              Text("Arsitektur: ${exe.architecture} | Subsystem: ${exe.subsystem}", style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFont), color = Color(0xFFCBD5E1))
              Text("Entry Point: ${exe.entryPointHex} | Compile: ${exe.compileTimestamp}", style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFont), color = Color(0xFFCBD5E1))
              Text("Lokasi: ${exe.fullVirtualPath}", style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFont), color = EmeraldAccent)
            }
          }
        }
        if (sections.isNotEmpty()) {
          item {
            Text("SEKSI BINER (${sections.size})", style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFont, fontWeight = FontWeight.Bold), color = CyanAccent)
          }
          items(sections) { (name, vsize, flags) ->
            Surface(shape = RoundedCornerShape(6.dp), color = Color(0xFF131C30), modifier = Modifier.fillMaxWidth()) {
              Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(name, style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFont), color = EmeraldAccent)
                Text("vSize: ${PeParser.formatBytes(vsize)}  $flags", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFont), color = Color(0xFF94A3B8))
              }
            }
          }
        }
        item {
          Text("DLL TERDETEKSI (${dllList.size})", style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFont, fontWeight = FontWeight.Bold), color = CyanAccent)
        }
        item {
          Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFF131C30), modifier = Modifier.fillMaxWidth()) {
            Text(
              text = if (dllList.isEmpty()) "Tidak ada referensi DLL ASCII terdeteksi di header." else dllList.joinToString("\n"),
              style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFont),
              color = Color(0xFFE2E8F0),
              modifier = Modifier.padding(12.dp),
            )
          }
        }
      }

      2 -> LazyColumn(
        modifier = Modifier.weight(1f).fillMaxWidth(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        item {
          Text("Konfigurasi Prefix untuk ${exe.displayName}", style = MaterialTheme.typography.titleSmall, color = Color.White)
        }
        item {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Arch:", style = MaterialTheme.typography.labelMedium, color = Color(0xFF94A3B8))
            listOf("win64", "win32").forEach { a ->
              FilterChip(selected = wineArch == a, onClick = { wineArch = a }, label = { Text(a) })
            }
            Spacer(Modifier.width(8.dp))
            Text("Renderer:", style = MaterialTheme.typography.labelMedium, color = Color(0xFF94A3B8))
            listOf("DXVK (Vulkan)", "WineD3D", "VirGL").forEach { r ->
              FilterChip(selected = renderer == r, onClick = { renderer = r }, label = { Text(r.substringBefore(" ")) })
            }
          }
        }
        item {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Windows:", style = MaterialTheme.typography.labelMedium, color = Color(0xFF94A3B8))
            listOf("Windows 10 (x64)", "Windows 11", "Windows 7").forEach { v ->
              FilterChip(selected = winVer == v, onClick = { winVer = v }, label = { Text(v.substringBefore(" (")) })
            }
          }
        }
        item {
          OutlinedTextField(
            value = launchArgs,
            onValueChange = { launchArgs = it },
            label = { Text("Argumen Baris Perintah (cth: -windowed)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }
        item {
          Button(
            onClick = {
              onSaveConfig(
                exe.copy(
                  wineArch = wineArch,
                  windowsVersion = winVer,
                  renderer = renderer,
                  launchArgs = launchArgs,
                )
              )
            },
          ) {
            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Simpan Pengaturan Wine")
          }
        }
      }
    }
  }
}
