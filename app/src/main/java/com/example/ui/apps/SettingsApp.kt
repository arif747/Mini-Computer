package com.example.ui.apps

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Mouse
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DesktopSettings
import com.example.data.model.SystemTelemetry
import com.example.data.model.WallpaperOption
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.JetBrainsMonoFont

@Composable
fun SettingsApp(
  settings: DesktopSettings,
  telemetry: SystemTelemetry,
  onSelectWallpaper: (WallpaperOption) -> Unit,
  onWindowsVersionChange: (String) -> Unit,
  onWineArchChange: (String) -> Unit,
  onRendererChange: (String) -> Unit,
  onResolutionChange: (String) -> Unit,
  onVirtualCursorChange: (Boolean) -> Unit,
  onAutoMaximizeChange: (Boolean) -> Unit,
  onSaveIdentity: (String, String) -> Unit,
  onResetContainer: () -> Unit,
) {
  var usernameInput by remember(settings.username) { mutableStateOf(settings.username) }
  var hostnameInput by remember(settings.hostname) { mutableStateOf(settings.hostname) }
  var confirmReset by remember { mutableStateOf(false) }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(Color(0xFF0F172A)),
    contentPadding = PaddingValues(14.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Wallpapers
    item {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Wallpaper Desktop (16:9)", style = MaterialTheme.typography.titleSmall, color = CyanAccent)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          WallpaperOption.entries.forEach { option ->
            val selected = settings.wallpaper == option
            Surface(
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) CyanAccent else Color.White.copy(alpha = 0.16f)),
              modifier = Modifier
                .weight(1f)
                .height(82.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable { onSelectWallpaper(option) }
                .testTag("wallpaper_${option.id}"),
            ) {
              Box(modifier = Modifier.fillMaxSize()) {
                when (option) {
                  WallpaperOption.COSMIC -> Image(painterResource(R.drawable.img_win_cosmic), contentDescription = option.label, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                  WallpaperOption.BLOOM -> Image(painterResource(R.drawable.img_win_bloom), contentDescription = option.label, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                  WallpaperOption.HORIZON -> Image(painterResource(R.drawable.img_win_horizon), contentDescription = option.label, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                  WallpaperOption.CLASSIC -> Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF1E293B), Color(0xFF090E1A)))))
                }
                if (selected) {
                  Box(
                    modifier = Modifier.align(Alignment.TopEnd).padding(5.dp).size(18.dp).clip(RoundedCornerShape(9.dp)).background(CyanAccent),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.Black, modifier = Modifier.size(12.dp))
                  }
                }
                Text(
                  option.label,
                  style = MaterialTheme.typography.labelSmall,
                  color = Color.White,
                  modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().background(Color.Black.copy(alpha = 0.55f)).padding(horizontal = 6.dp, vertical = 2.dp),
                  maxLines = 1,
                )
              }
            }
          }
        }
      }
    }

    // Wine Config
    item {
      Surface(shape = RoundedCornerShape(10.dp), color = Color(0xFF151F33), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Konfigurasi Wine Prefix (C:\\)", style = MaterialTheme.typography.titleSmall, color = CyanAccent)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Versi:", style = MaterialTheme.typography.labelMedium, color = Color(0xFF94A3B8))
            listOf("Windows 10 (x64)", "Windows 11", "Windows 7").forEach { v ->
              FilterChip(selected = settings.windowsVersion == v, onClick = { onWindowsVersionChange(v) }, label = { Text(v.substringBefore(" (")) })
            }
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Arch:", style = MaterialTheme.typography.labelMedium, color = Color(0xFF94A3B8))
            listOf("win64", "win32").forEach { a ->
              FilterChip(selected = settings.wineArch == a, onClick = { onWineArchChange(a) }, label = { Text(a) })
            }
            Spacer(Modifier.width(8.dp))
            Text("Renderer:", style = MaterialTheme.typography.labelMedium, color = Color(0xFF94A3B8))
            listOf("DXVK (Vulkan)", "WineD3D", "VirGL").forEach { r ->
              FilterChip(selected = settings.renderer == r, onClick = { onRendererChange(r) }, label = { Text(r.substringBefore(" ")) })
            }
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Resolusi:", style = MaterialTheme.typography.labelMedium, color = Color(0xFF94A3B8))
            listOf("1280×720", "1600×900", "1920×1080").forEach { res ->
              FilterChip(selected = settings.virtualResolution == res, onClick = { onResolutionChange(res) }, label = { Text(res) })
            }
          }
        }
      }
    }

    // Desktop toggles
    item {
      Surface(shape = RoundedCornerShape(10.dp), color = Color(0xFF151F33), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Mouse, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text("Kursor Mouse Klasik Windows", style = MaterialTheme.typography.bodyMedium, color = Color.White)
              Text("Tampilkan panah putih & geser layar kosong untuk menggerakkan kursor", style = MaterialTheme.typography.bodySmall, color = Color(0xFF94A3B8))
            }
            Switch(checked = settings.virtualCursorEnabled, onCheckedChange = onVirtualCursorChange)
          }
          Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Fullscreen, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text("Maksimalkan Jendela Otomatis", style = MaterialTheme.typography.bodyMedium, color = Color.White)
              Text("Buka setiap aplikasi langsung memenuhi area desktop", style = MaterialTheme.typography.bodySmall, color = Color(0xFF94A3B8))
            }
            Switch(checked = settings.autoMaximize, onCheckedChange = onAutoMaximizeChange)
          }
        }
      }
    }

    // Identity + Reset
    item {
      Surface(shape = RoundedCornerShape(10.dp), color = Color(0xFF151F33), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.Computer, contentDescription = null, tint = CyanAccent)
            Text("Identitas PC (${telemetry.deviceModel} • Android ${telemetry.androidVersion})", style = MaterialTheme.typography.titleSmall, color = Color.White)
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = usernameInput, onValueChange = { usernameInput = it }, label = { Text("User") }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(value = hostnameInput, onValueChange = { hostnameInput = it }, label = { Text("Computer Name") }, singleLine = true, modifier = Modifier.weight(1f))
            Button(onClick = { onSaveIdentity(usernameInput, hostnameInput) }) { Text("Simpan") }
          }
          Text(
            "Host RAM: ${telemetry.ramUsedMb}/${telemetry.ramTotalMb} MB • Disk: ${"%.1f".format(telemetry.storageUsedGb)}/${"%.1f".format(telemetry.storageTotalGb)} GB • ABI: ${telemetry.abi}",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFont),
            color = Color(0xFF94A3B8),
          )
          Button(
            onClick = { confirmReset = true },
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7F1D1D), contentColor = Color.White),
          ) {
            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Atur Ulang Prefix C:\\ & Hapus Semua .EXE")
          }
        }
      }
    }
  }

  if (confirmReset) {
    AlertDialog(
      onDismissRequest = { confirmReset = false },
      title = { Text("Atur Ulang Prefix C:\\?") },
      text = { Text("Semua aplikasi .exe terpasang dan berkas di drive virtual akan dihapus.") },
      confirmButton = {
        TextButton(onClick = {
          confirmReset = false
          onResetContainer()
        }) { Text("Atur Ulang", color = MaterialTheme.colorScheme.error) }
      },
      dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Batal") } },
    )
  }
}
