package com.example.ui.apps

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.DesktopSettings
import com.example.domain.PeParser
import com.example.domain.RuntimeComponent
import com.example.domain.RuntimeOverview
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.JetBrainsMonoFont
import com.example.ui.theme.RoseAccent

@Composable
fun RuntimeManagerPanel(
  overview: RuntimeOverview,
  settings: DesktopSettings,
  isBusy: Boolean,
  statusText: String?,
  downloadProgress: Float,
  onRefresh: () -> Unit,
  onImportArchive: (RuntimeComponent) -> Unit,
  onDownloadUrl: (RuntimeComponent, String) -> Unit,
  onRemoveComponent: (RuntimeComponent) -> Unit,
  onOpenReleasePage: (String) -> Unit,
  onTranslatorChange: (String) -> Unit,
  onPresetChange: (String) -> Unit,
  onDxvkHudChange: (Boolean) -> Unit,
) {
  var selectedDownloadTarget by remember { mutableStateOf(RuntimeComponent.BOX64) }
  var customUrl by remember { mutableStateOf("") }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(Color(0xFF0F172A)),
    contentPadding = PaddingValues(12.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    // Device Capabilities Banner
    item {
      val caps = overview.capabilities
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFF152036),
        border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Icon(Icons.Rounded.Memory, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(20.dp))
              Text(
                "Status Mesin Native (Wine + Box64 / FEX)",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
              )
            }
            IconButton(onClick = onRefresh, modifier = Modifier.testTag("runtime_refresh_btn")) {
              Icon(Icons.Rounded.Refresh, contentDescription = "Pindai ulang", tint = CyanAccent, modifier = Modifier.size(18.dp))
            }
          }
          Text(
            "ABI: ${caps.primaryAbi} • Android ${caps.androidRelease} (API ${caps.androidSdk}) • OpenGL ES ${caps.glesVersion} • Vulkan: ${if (caps.hasVulkan) "Didukung" else "Tidak"} • Bebas: ${"%.1f".format(caps.freeStorageGb)} GB",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFont),
            color = Color(0xFFCBD5E1),
          )
          if (caps.wxRestricted) {
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = AmberAccent.copy(alpha = 0.14f),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(modifier = Modifier.padding(8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Info, contentDescription = null, tint = AmberAccent, modifier = Modifier.size(15.dp))
                Text(
                  "Android 10+ membatasi eksekusi biner langsung dari filesDir (W^X). Untuk eksekusi native penuh tanpa root/proot, letakkan binary ARM64 (libwine.so, libbox64.so, libFEXLoader.so) di app/src/main/jniLibs/arm64-v8a/ saat build APK di GitHub Actions.",
                  style = MaterialTheme.typography.labelSmall,
                  color = Color(0xFFFDE68A),
                )
              }
            }
          }
        }
      }
    }

    // Active progress bar
    if (isBusy || statusText != null) {
      item {
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = Color(0xFF17223B),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              statusText ?: "Memproses paket runtime...",
              style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFont),
              color = EmeraldAccent,
            )
            if (isBusy) {
              if (downloadProgress > 0f) {
                LinearProgressIndicator(
                  progress = { downloadProgress },
                  modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(99.dp)),
                  color = EmeraldAccent,
                )
              } else {
                LinearProgressIndicator(
                  modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(99.dp)),
                  color = EmeraldAccent,
                )
              }
            }
          }
        }
      }
    }

    // Translator Engine & Dynarec Preset
    item {
      Surface(shape = RoundedCornerShape(10.dp), color = Color(0xFF151F33), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text("Mesin Translasi Default & Dynarec", style = MaterialTheme.typography.labelLarge, color = CyanAccent)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf("box64" to "Box64", "fex" to "FEX-Emu").forEach { (id, label) ->
              FilterChip(
                selected = settings.translatorEngine == id,
                onClick = { onTranslatorChange(id) },
                label = { Text(label) },
              )
            }
            Spacer(Modifier.width(10.dp))
            listOf("performance" to "Cepat", "compatibility" to "Seimbang", "safe" to "Aman").forEach { (id, label) ->
              FilterChip(
                selected = settings.dynarecPreset == id,
                onClick = { onPresetChange(id) },
                label = { Text(label) },
              )
            }
          }
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("Tampilkan DXVK HUD (FPS / Memori)", style = MaterialTheme.typography.bodySmall, color = Color(0xFFCBD5E1), modifier = Modifier.weight(1f))
            Switch(checked = settings.dxvkHud, onCheckedChange = onDxvkHudChange)
          }
        }
      }
    }

    // Component Cards
    items(overview.components, key = { it.component.id }) { status ->
      val comp = status.component
      val statusColor = when {
        status.isExecutable -> EmeraldAccent
        status.isInstalled -> AmberAccent
        else -> RoseAccent
      }
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFF151F33),
        border = BorderStroke(0.8.dp, statusColor.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth().testTag("runtime_card_${comp.id}"),
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(
              imageVector = if (status.isExecutable) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
              contentDescription = null,
              tint = statusColor,
              modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
              Text("${comp.displayName} — ${comp.subtitle}", style = MaterialTheme.typography.titleSmall, color = Color.White)
              Text(
                "${status.sourceNote}${if (status.totalBytes > 0L) " • ${PeParser.formatBytes(status.totalBytes)}" else ""}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFont),
                color = statusColor,
              )
            }
          }
          Text(comp.description, style = MaterialTheme.typography.bodySmall, color = Color(0xFF94A3B8))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            FilledTonalButton(
              onClick = { onImportArchive(comp) },
              enabled = !isBusy,
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
              modifier = Modifier.testTag("runtime_import_${comp.id}"),
            ) {
              Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(15.dp))
              Spacer(Modifier.width(5.dp))
              Text("Impor .zip/.tar.gz", style = MaterialTheme.typography.labelSmall)
            }
            OutlinedButton(
              onClick = { onOpenReleasePage(comp.officialReleasesUrl) },
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            ) {
              Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(15.dp))
              Spacer(Modifier.width(5.dp))
              Text("Rilis Resmi", style = MaterialTheme.typography.labelSmall)
            }
            if (status.isInstalled && status.detectedBinaryPath?.startsWith(overview.capabilities.nativeLibDir) != true) {
              IconButton(onClick = { onRemoveComponent(comp) }, enabled = !isBusy) {
                Icon(Icons.Rounded.Delete, contentDescription = "Hapus paket", tint = RoseAccent, modifier = Modifier.size(18.dp))
              }
            }
          }
        }
      }
    }

    // Direct URL Downloader
    item {
      Surface(shape = RoundedCornerShape(10.dp), color = Color(0xFF151F33), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Unduh Langsung dari URL (.zip / .tar.gz)", style = MaterialTheme.typography.titleSmall, color = Color.White)
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            RuntimeComponent.entries.forEach { comp ->
              FilterChip(
                selected = selectedDownloadTarget == comp,
                onClick = { selectedDownloadTarget = comp },
                label = { Text(comp.displayName.substringBefore(" ")) },
              )
            }
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
              value = customUrl,
              onValueChange = { customUrl = it },
              placeholder = { Text("https://github.com/.../archive.tar.gz") },
              singleLine = true,
              modifier = Modifier.weight(1f).testTag("runtime_url_input"),
            )
            Button(
              onClick = { onDownloadUrl(selectedDownloadTarget, customUrl) },
              enabled = !isBusy && customUrl.isNotBlank(),
              colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent, contentColor = Color(0xFF052016)),
              modifier = Modifier.testTag("runtime_download_btn"),
            ) {
              Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Unduh")
            }
          }
        }
      }
    }
  }
}
