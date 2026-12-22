package com.example.ui.apps

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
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
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.DesktopSettings
import com.example.domain.GitHubReleaseAsset
import com.example.domain.PeParser
import com.example.domain.RuntimeComponent
import com.example.domain.RuntimeOverview
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.JetBrainsMonoFont
import com.example.ui.theme.RoseAccent

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RuntimeManagerPanel(
  overview: RuntimeOverview,
  settings: DesktopSettings,
  isBusy: Boolean,
  statusText: String?,
  downloadProgress: Float,
  releaseAssetsComponent: RuntimeComponent?,
  releaseAssetsLoading: Boolean,
  releaseAssets: List<GitHubReleaseAsset>,
  onRefresh: () -> Unit,
  onImportArchive: (RuntimeComponent) -> Unit,
  onDownloadUrl: (RuntimeComponent, String) -> Unit,
  onFetchReleaseAssets: (RuntimeComponent) -> Unit,
  onDismissReleaseAssets: () -> Unit,
  onRemoveComponent: (RuntimeComponent) -> Unit,
  onOpenReleasePage: (String) -> Unit,
  onTranslatorChange: (String) -> Unit,
  onPresetChange: (String) -> Unit,
  onDxvkHudChange: (Boolean) -> Unit,
) {
  var selectedDownloadTarget by remember { mutableStateOf(RuntimeComponent.WINE) }
  var customUrl by remember { mutableStateOf("") }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(Color(0xFF0F172A)),
    contentPadding = PaddingValues(12.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    // Bundled Manifest Banner (if built with GitHub Actions bundle_wine_runtime=true)
    if (overview.bundledManifest != null) {
      item {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = EmeraldAccent.copy(alpha = 0.14f),
          border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.55f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldAccent, modifier = Modifier.size(18.dp))
              Text("Runtime Terbundel di Dalam APK", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = EmeraldAccent)
            }
            Text(
              overview.bundledManifest,
              style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFont),
              color = Color(0xFFD1FAE5),
            )
          }
        }
      }
    }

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
          if (caps.wxRestricted && overview.bundledManifest == null) {
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = AmberAccent.copy(alpha = 0.14f),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(modifier = Modifier.padding(8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Info, contentDescription = null, tint = AmberAccent, modifier = Modifier.size(15.dp))
                Text(
                  "Untuk membundel file asli Wine/Hangover + Box64 + FEX + DXVK langsung ke dalam APK, jalankan workflow 'Build TinyPC APK' di GitHub Actions dengan opsi bundle_wine_runtime = aktif (mengunduh & mengemas otomatis ke jniLibs/arm64-v8a/ dan assets/runtime/).",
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

    // GitHub Release Asset Picker Drawer (inline card)
    if (releaseAssetsComponent != null) {
      item {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = Color(0xFF111C33),
          border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.5f)),
          modifier = Modifier.fillMaxWidth().testTag("github_release_picker"),
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                "Rilis GitHub: ${releaseAssetsComponent.displayName}",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = EmeraldAccent,
              )
              IconButton(onClick = onDismissReleaseAssets) {
                Icon(Icons.Rounded.Close, contentDescription = "Tutup daftar rilis", tint = Color(0xFF94A3B8), modifier = Modifier.size(18.dp))
              }
            }
            if (releaseAssetsLoading) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = EmeraldAccent, strokeWidth = 2.dp)
                Text("Mengambil daftar file dari GitHub Releases API...", style = MaterialTheme.typography.bodySmall, color = Color(0xFFCBD5E1))
              }
            } else if (releaseAssets.isEmpty()) {
              Text(
                "Belum ada file arsip yang cocok (atau terkena batas rate GitHub). Buka halaman Rilis Resmi atau tempel URL manual.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFFDE68A),
              )
            } else {
              releaseAssets.forEach { asset ->
                Surface(
                  shape = RoundedCornerShape(8.dp),
                  color = Color(0xFF17233D),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        asset.name,
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFont),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      Text(
                        buildString {
                          append("${asset.repo} • ${asset.tagName}")
                          if (asset.sizeBytes > 0L) append(" • ${PeParser.formatBytes(asset.sizeBytes)}")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF94A3B8),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                    Button(
                      enabled = !isBusy,
                      onClick = { onDownloadUrl(releaseAssetsComponent, asset.downloadUrl) },
                      contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                      colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent, contentColor = Color(0xFF052016)),
                    ) {
                      Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(14.dp))
                      Spacer(Modifier.width(4.dp))
                      Text("Pasang", style = MaterialTheme.typography.labelSmall)
                    }
                  }
                }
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
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("box64" to "Box64", "fex" to "FEX-Emu").forEach { (id, label) ->
              FilterChip(
                selected = settings.translatorEngine == id,
                onClick = { onTranslatorChange(id) },
                label = { Text(label) },
              )
            }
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
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Button(
              onClick = { onFetchReleaseAssets(comp) },
              enabled = !isBusy,
              colors = ButtonDefaults.buttonColors(containerColor = CyanAccent, contentColor = Color(0xFF041A24)),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
              modifier = Modifier.testTag("runtime_fetch_${comp.id}"),
            ) {
              Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(15.dp))
              Spacer(Modifier.width(5.dp))
              Text("Cari Rilis GitHub", style = MaterialTheme.typography.labelSmall)
            }
            FilledTonalButton(
              onClick = { onImportArchive(comp) },
              enabled = !isBusy,
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
              modifier = Modifier.testTag("runtime_import_${comp.id}"),
            ) {
              Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(15.dp))
              Spacer(Modifier.width(5.dp))
              Text("Impor Lokal", style = MaterialTheme.typography.labelSmall)
            }
            OutlinedButton(
              onClick = { onOpenReleasePage(comp.officialReleasesUrl) },
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            ) {
              Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(15.dp))
              Spacer(Modifier.width(5.dp))
              Text("Web Rilis", style = MaterialTheme.typography.labelSmall)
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
          Text("Unduh Langsung dari URL (.zip / .tar.gz / .tar.xz / .wcp)", style = MaterialTheme.typography.titleSmall, color = Color.White)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
