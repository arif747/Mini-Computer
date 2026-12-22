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
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.InstallDesktop
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import com.example.data.local.InstalledExeEntity
import com.example.data.model.DesktopSettings
import com.example.data.repository.ImportedExeDraft
import com.example.domain.GitHubReleaseAsset
import com.example.domain.PeParser
import com.example.domain.RuntimeComponent
import com.example.domain.RuntimeOverview
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.JetBrainsMonoFont

@Composable
fun ExeInstallerApp(
  settings: DesktopSettings,
  installedExes: List<InstalledExeEntity>,
  pendingDraft: ImportedExeDraft?,
  isImporting: Boolean,
  selectedTab: Int,
  runtimeOverview: RuntimeOverview,
  runtimeBusy: Boolean,
  runtimeStatusText: String?,
  runtimeDownloadProgress: Float,
  releaseAssetsComponent: RuntimeComponent?,
  releaseAssetsLoading: Boolean,
  releaseAssets: List<GitHubReleaseAsset>,
  onSelectTab: (Int) -> Unit,
  onPickExe: () -> Unit,
  onCancelDraft: () -> Unit,
  onCompleteInstall: (
    draft: ImportedExeDraft,
    displayName: String,
    folderName: String,
    createShortcut: Boolean,
    wineArch: String,
    windowsVersion: String,
    renderer: String,
    launchArgs: String,
  ) -> Unit,
  onLaunchExe: (InstalledExeEntity) -> Unit,
  onUninstallExe: (InstalledExeEntity) -> Unit,
  onRefreshRuntime: () -> Unit,
  onImportRuntimeArchive: (RuntimeComponent) -> Unit,
  onDownloadRuntimeUrl: (RuntimeComponent, String) -> Unit,
  onFetchReleaseAssets: (RuntimeComponent) -> Unit,
  onDismissReleaseAssets: () -> Unit,
  onRemoveRuntimeComponent: (RuntimeComponent) -> Unit,
  onOpenReleasePage: (String) -> Unit,
  onTranslatorChange: (String) -> Unit,
  onPresetChange: (String) -> Unit,
  onDxvkHudChange: (Boolean) -> Unit,
) {
  if (pendingDraft != null) {
    ExeSetupWizard(
      draft = pendingDraft,
      defaultSettings = settings,
      onCancel = onCancelDraft,
      onInstall = onCompleteInstall,
    )
    return
  }

  Column(modifier = Modifier.fillMaxSize().background(Color(0xFF0F172A))) {
    TabRow(selectedTabIndex = selectedTab, containerColor = Color(0xFF131C30), contentColor = EmeraldAccent) {
      Tab(selected = selectedTab == 0, onClick = { onSelectTab(0) }, text = { Text("Pasang .EXE (${installedExes.size})") })
      Tab(
        selected = selectedTab == 1,
        onClick = { onSelectTab(1) },
        text = { Text(if (runtimeOverview.anyNativeReady) "Runtime Native ✓" else "Wine + Box64 / FEX") },
      )
    }
    if (selectedTab == 1) {
      RuntimeManagerPanel(
        overview = runtimeOverview,
        settings = settings,
        isBusy = runtimeBusy,
        statusText = runtimeStatusText,
        downloadProgress = runtimeDownloadProgress,
        releaseAssetsComponent = releaseAssetsComponent,
        releaseAssetsLoading = releaseAssetsLoading,
        releaseAssets = releaseAssets,
        onRefresh = onRefreshRuntime,
        onImportArchive = onImportRuntimeArchive,
        onDownloadUrl = onDownloadRuntimeUrl,
        onFetchReleaseAssets = onFetchReleaseAssets,
        onDismissReleaseAssets = onDismissReleaseAssets,
        onRemoveComponent = onRemoveRuntimeComponent,
        onOpenReleasePage = onOpenReleasePage,
        onTranslatorChange = onTranslatorChange,
        onPresetChange = onPresetChange,
        onDxvkHudChange = onDxvkHudChange,
      )
      return@Column
    }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(Color(0xFF0F172A)),
    contentPadding = PaddingValues(14.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Hero Import Card
    item {
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFF17223B),
        border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Box(
            modifier = Modifier
              .size(48.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(EmeraldAccent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(Icons.Rounded.InstallDesktop, contentDescription = null, tint = EmeraldAccent, modifier = Modifier.size(28.dp))
          }
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
              "Penginstal Aplikasi Windows (.EXE / .MSI)",
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
              color = Color.White,
            )
            Text(
              "Pilih berkas .exe dari HP Anda. TinyPC membaca header PE32/PE32+, DLL, dan memasangnya ke C:\\Program Files\\.",
              style = MaterialTheme.typography.bodySmall,
              color = Color(0xFFCBD5E1),
            )
          }
          Button(
            onClick = onPickExe,
            enabled = !isImporting,
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent, contentColor = Color(0xFF052016)),
            modifier = Modifier.testTag("pick_exe_button"),
          ) {
            if (isImporting) {
              CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color(0xFF052016))
            } else {
              Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.width(6.dp))
            Text("Pilih .EXE")
          }
        }
      }
    }

    // Honest compatibility note
    item {
      Surface(
        shape = RoundedCornerShape(8.dp),
        color = AmberAccent.copy(alpha = 0.12f),
        border = BorderStroke(0.8.dp, AmberAccent.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(10.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.Top,
        ) {
          Icon(Icons.Rounded.Info, contentDescription = null, tint = AmberAccent, modifier = Modifier.size(16.dp))
          Text(
            text = "Catatan Jujur: Aplikasi .exe yang Anda impor benar-benar disalin ke prefix lokal & dipindai header binernya (PE32/PE32+, SHA-256, DLL, seksi). Eksekusi langsung instruksi mesin x86/x64 Windows memerlukan runtime Wine + Box64/FEX yang tidak dibundel di APK ini.",
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFFFDE68A),
          )
        }
      }
    }

    // Installed list header
    item {
      Text(
        "APLIKASI .EXE TERPASANG DI C:\\PROGRAM FILES (${installedExes.size})",
        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFont, fontWeight = FontWeight.Bold),
        color = CyanAccent,
      )
    }

    if (installedExes.isEmpty()) {
      item {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = Color(0xFF131C30),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(Icons.Rounded.Widgets, contentDescription = null, tint = Color(0xFF64748B), modifier = Modifier.size(34.dp))
            Text("Belum ada file .exe yang dipasang.", style = MaterialTheme.typography.bodyMedium, color = Color(0xFFCBD5E1))
            Text("Ketuk tombol 'Pilih .EXE' di atas untuk memulai Setup Wizard.", style = MaterialTheme.typography.bodySmall, color = Color(0xFF64748B))
          }
        }
      }
    } else {
      items(installedExes, key = { it.id }) { exe ->
        val accent = try { Color(android.graphics.Color.parseColor(exe.accentColorHex)) } catch (_: Exception) { CyanAccent }
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = Color(0xFF151F33),
          border = BorderStroke(0.8.dp, accent.copy(alpha = 0.35f)),
          modifier = Modifier.fillMaxWidth().testTag("installed_exe_${exe.id}"),
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Box(
              modifier = Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)).background(accent.copy(alpha = 0.16f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(Icons.Rounded.Widgets, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(exe.displayName, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
              Text(
                "${exe.fileName} • ${exe.architecture} • ${PeParser.formatBytes(exe.fileSizeBytes)}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFont),
                color = Color(0xFF94A3B8),
              )
            }
            FilledTonalButton(
              onClick = { onLaunchExe(exe) },
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            ) {
              Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Buka", style = MaterialTheme.typography.labelMedium)
            }
            IconButton(onClick = { onUninstallExe(exe) }) {
              Icon(Icons.Rounded.Delete, contentDescription = "Hapus", tint = Color(0xFFFB7185), modifier = Modifier.size(18.dp))
            }
          }
        }
      }
    }
  }
}
}

@Composable
private fun ExeSetupWizard(
  draft: ImportedExeDraft,
  defaultSettings: DesktopSettings,
  onCancel: () -> Unit,
  onInstall: (ImportedExeDraft, String, String, Boolean, String, String, String, String) -> Unit,
) {
  var displayName by remember(draft.tempFilePath) { mutableStateOf(draft.displayName) }
  var folderName by remember(draft.tempFilePath) { mutableStateOf(draft.displayName.replace(" ", "")) }
  var createShortcut by remember { mutableStateOf(true) }
  var wineArch by remember {
    mutableStateOf(if (draft.peInfo.architecture.contains("32-bit")) "win32" else "win64")
  }
  var winVer by remember { mutableStateOf(defaultSettings.windowsVersion) }
  var renderer by remember { mutableStateOf(defaultSettings.renderer) }
  var launchArgs by remember { mutableStateOf("") }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(Color(0xFF0E1525)),
    contentPadding = PaddingValues(14.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    // Wizard Header
    item {
      Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color(0xFF1A2540),
        border = BorderStroke(1.dp, if (draft.peInfo.isValidPe) EmeraldAccent.copy(alpha = 0.5f) else AmberAccent.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = if (draft.peInfo.isValidPe) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
            contentDescription = null,
            tint = if (draft.peInfo.isValidPe) EmeraldAccent else AmberAccent,
            modifier = Modifier.size(28.dp),
          )
          Column(modifier = Modifier.weight(1f)) {
            Text("Setup Wizard — ${draft.fileName}", style = MaterialTheme.typography.titleSmall, color = Color.White)
            Text(
              "${draft.peInfo.formatLabel} • ${draft.peInfo.architecture} • ${PeParser.formatBytes(draft.peInfo.fileSizeBytes)} • SHA256: ${draft.peInfo.sha256Short}",
              style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFont),
              color = Color(0xFF94A3B8),
            )
          }
        }
      }
    }

    // Install options
    item {
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
          value = displayName,
          onValueChange = { displayName = it },
          label = { Text("Nama Aplikasi") },
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
          value = folderName,
          onValueChange = { folderName = it },
          label = { Text("Folder C:\\Program Files\\") },
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
      }
    }

    item {
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("Arsitektur Prefix:", style = MaterialTheme.typography.labelMedium, color = Color(0xFFCBD5E1))
        listOf("win64", "win32").forEach { a ->
          FilterChip(selected = wineArch == a, onClick = { wineArch = a }, label = { Text(a) })
        }
        Spacer(Modifier.width(10.dp))
        Text("Renderer:", style = MaterialTheme.typography.labelMedium, color = Color(0xFFCBD5E1))
        listOf("DXVK (Vulkan)", "WineD3D").forEach { r ->
          FilterChip(selected = renderer == r, onClick = { renderer = r }, label = { Text(r.substringBefore(" ")) })
        }
      }
    }

    item {
      Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Checkbox(checked = createShortcut, onCheckedChange = { createShortcut = it })
        Text("Buat pintasan di Desktop Windows", style = MaterialTheme.typography.bodySmall, color = Color.White)
        Spacer(Modifier.width(16.dp))
        OutlinedTextField(
          value = launchArgs,
          onValueChange = { launchArgs = it },
          label = { Text("Argumen (opsional)") },
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
      }
    }

    // Detected DLLs summary
    if (draft.peInfo.detectedDlls.isNotEmpty()) {
      item {
        Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFF131C30), modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("DLL Terdeteksi (${draft.peInfo.detectedDlls.size}):", style = MaterialTheme.typography.labelSmall, color = CyanAccent)
            Text(
              draft.peInfo.detectedDlls.take(14).joinToString(", "),
              style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFont),
              color = Color(0xFFCBD5E1),
            )
          }
        }
      }
    }

    // Actions
    item {
      Spacer(Modifier.height(4.dp))
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        OutlinedButton(onClick = onCancel) { Text("Batal") }
        Spacer(Modifier.width(10.dp))
        Button(
          onClick = {
            onInstall(draft, displayName, folderName, createShortcut, wineArch, winVer, renderer, launchArgs)
          },
          colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent, contentColor = Color(0xFF052016)),
          modifier = Modifier.testTag("wizard_install_btn"),
        ) {
          Text("Pasang Sekarang")
        }
      }
    }
  }
}
