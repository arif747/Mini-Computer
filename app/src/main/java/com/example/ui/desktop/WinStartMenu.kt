package com.example.ui.desktop

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.InstallDesktop
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.InstalledExeEntity
import com.example.data.model.DesktopAppId
import com.example.data.model.DesktopSettings
import com.example.ui.theme.CyanAccent

@Composable
fun WindowsStartMenu(
  settings: DesktopSettings,
  installedExes: List<InstalledExeEntity>,
  query: String,
  onQueryChange: (String) -> Unit,
  onOpenApp: (DesktopAppId) -> Unit,
  onOpenExe: (InstalledExeEntity) -> Unit,
  onReboot: () -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val filteredApps = DesktopAppId.desktopApps.filter {
    query.isBlank() || it.title.contains(query, true) || it.exeName.contains(query, true)
  }
  val filteredExes = installedExes.filter {
    query.isBlank() || it.displayName.contains(query, true) || it.fileName.contains(query, true)
  }

  Surface(
    modifier = modifier
      .width(560.dp)
      .height(336.dp)
      .testTag("win_start_menu"),
    shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp),
    color = Color(0xFF101725).copy(alpha = 0.96f),
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
    tonalElevation = 14.dp,
  ) {
    Row(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
      // Far-left vertical rail (Win10 style)
      Column(
        modifier = Modifier
          .width(48.dp)
          .fillMaxHeight()
          .background(Color(0xFF0A0F1A))
          .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom,
      ) {
        Box(
          modifier = Modifier.size(44.dp).clickable { },
          contentAlignment = Alignment.Center,
        ) {
          Icon(Icons.Rounded.Person, contentDescription = settings.username, tint = Color.White, modifier = Modifier.size(18.dp))
        }
        Box(
          modifier = Modifier.size(44.dp).clickable { onOpenApp(DesktopAppId.SETTINGS); onDismiss() },
          contentAlignment = Alignment.Center,
        ) {
          Icon(Icons.Rounded.Settings, contentDescription = "Pengaturan", tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(18.dp))
        }
        Box(
          modifier = Modifier.size(44.dp).clickable { onReboot() }.testTag("start_reboot_btn"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(Icons.Rounded.PowerSettingsNew, contentDescription = "Restart", tint = Color(0xFFFB7185), modifier = Modifier.size(18.dp))
        }
      }

      // Middle: App list + search
      Column(
        modifier = Modifier
          .width(232.dp)
          .fillMaxHeight()
          .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(
          value = query,
          onValueChange = onQueryChange,
          placeholder = { Text("Cari aplikasi / .exe...", fontSize = 12.sp) },
          leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
          singleLine = true,
          shape = RoundedCornerShape(6.dp),
          modifier = Modifier.fillMaxWidth().testTag("start_menu_search"),
        )

        LazyColumn(
          modifier = Modifier.weight(1f).fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          if (filteredExes.isNotEmpty()) {
            item {
              Text(
                "APLIKASI .EXE TERPASANG",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = Color(0xFF34D399),
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
              )
            }
            items(filteredExes, key = { "exe_${it.id}" }) { exe ->
              val accent = try { Color(android.graphics.Color.parseColor(exe.accentColorHex)) } catch (_: Exception) { CyanAccent }
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(6.dp))
                  .clickable { onOpenExe(exe); onDismiss() }
                  .padding(horizontal = 8.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Box(
                  modifier = Modifier.size(26.dp).clip(RoundedCornerShape(5.dp)).background(accent.copy(alpha = 0.2f)),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(Icons.Rounded.Widgets, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(exe.displayName, style = MaterialTheme.typography.bodySmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  Text(exe.architecture, fontSize = 9.sp, color = Color(0xFF94A3B8))
                }
              }
            }
          }

          item {
            Text(
              "SISTEM & UTILITAS",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              color = Color(0xFF94A3B8),
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            )
          }
          items(filteredApps, key = { it.id }) { app ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .clickable { onOpenApp(app); onDismiss() }
                .padding(horizontal = 8.dp, vertical = 7.dp)
                .testTag("start_list_${app.id}"),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(app.icon, contentDescription = null, tint = app.accentColor, modifier = Modifier.size(19.dp))
              Text(app.title, style = MaterialTheme.typography.bodySmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
          }
        }
      }

      // Right: Classic Windows 10 Live Tiles Grid
      Column(
        modifier = Modifier
          .weight(1f)
          .fillMaxHeight()
          .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = "Produktivitas & Emulator",
          style = MaterialTheme.typography.labelMedium,
          color = Color.White.copy(alpha = 0.85f),
        )
        val tiles = listOf(
          DesktopAppId.EXE_INSTALLER,
          DesktopAppId.FILE_SYSTEM,
          DesktopAppId.CHROMIUM,
          DesktopAppId.CODE,
          DesktopAppId.PHOTO_CRAFT,
          DesktopAppId.TERMINAL,
          DesktopAppId.TASK_MANAGER,
          DesktopAppId.SETTINGS,
        )
        LazyVerticalGrid(
          columns = GridCells.Fixed(2),
          verticalArrangement = Arrangement.spacedBy(8.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.weight(1f),
        ) {
          items(tiles, key = { it.id }) { app ->
            Surface(
              onClick = { onOpenApp(app); onDismiss() },
              shape = RoundedCornerShape(4.dp),
              color = app.accentColor.copy(alpha = 0.22f),
              border = BorderStroke(0.5.dp, app.accentColor.copy(alpha = 0.5f)),
              modifier = Modifier.height(60.dp),
            ) {
              Box(modifier = Modifier.padding(8.dp)) {
                Icon(app.icon, contentDescription = null, tint = app.accentColor, modifier = Modifier.size(22.dp).align(Alignment.Center))
                Text(
                  text = app.shortTitle,
                  fontSize = 10.sp,
                  color = Color.White,
                  maxLines = 1,
                  modifier = Modifier.align(Alignment.BottomStart),
                )
              }
            }
          }
        }
        Surface(
          onClick = { onOpenApp(DesktopAppId.EXE_INSTALLER); onDismiss() },
          shape = RoundedCornerShape(6.dp),
          color = Color(0xFF059669).copy(alpha = 0.25f),
          border = BorderStroke(1.dp, Color(0xFF34D399).copy(alpha = 0.55f)),
          modifier = Modifier.fillMaxWidth().height(38.dp),
        ) {
          Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Rounded.InstallDesktop, contentDescription = null, tint = Color(0xFF34D399), modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Impor & Pasang .EXE Baru", style = MaterialTheme.typography.labelMedium, color = Color.White)
          }
        }
      }
    }
  }
}
