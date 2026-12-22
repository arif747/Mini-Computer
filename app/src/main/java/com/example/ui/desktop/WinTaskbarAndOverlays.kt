package com.example.ui.desktop

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Mouse
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.ViewQuilt
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.DesktopAppId
import com.example.data.model.DesktopSettings
import com.example.data.model.DesktopWindow
import com.example.data.model.SystemTelemetry
import com.example.data.model.WindowMode
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.JetBrainsMonoFont

@Composable
fun WindowsTaskbar(
  settings: DesktopSettings,
  telemetry: SystemTelemetry,
  windows: List<DesktopWindow>,
  activeWindowId: String?,
  startMenuOpen: Boolean,
  currentTime: String,
  currentDate: String,
  onToggleStartMenu: () -> Unit,
  onToggleSearch: () -> Unit,
  onToggleTaskView: () -> Unit,
  onToggleCursor: () -> Unit,
  onToggleVolume: () -> Unit,
  onToggleActionCenter: () -> Unit,
  onOpenApp: (DesktopAppId) -> Unit,
  onSelectWindow: (DesktopWindow) -> Unit,
  onShowDesktop: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val pinnedApps = DesktopAppId.entries.filter { it.pinnedOnTaskbar }

  Box(
    modifier = modifier
      .fillMaxWidth()
      .background(Color(0xFF0B101B).copy(alpha = 0.90f))
      .navigationBarsPadding(),
  ) {
    // Top 1px subtle Windows taskbar highlight line
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(0.8.dp)
        .background(Color.White.copy(alpha = 0.14f))
        .align(Alignment.TopCenter),
    )

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .height(46.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      // Start Button (Classic 4-pane Windows logo)
      Box(
        modifier = Modifier
          .width(48.dp)
          .fillMaxHeight()
          .background(if (startMenuOpen) Color.White.copy(alpha = 0.14f) else Color.Transparent)
          .clickable { onToggleStartMenu() }
          .testTag("win_start_button"),
        contentAlignment = Alignment.Center,
      ) {
        WindowsPaneIcon(
          tint = if (startMenuOpen) CyanAccent else Color.White,
          modifier = Modifier.size(18.dp),
        )
      }

      // Search icon
      Box(
        modifier = Modifier
          .width(42.dp)
          .fillMaxHeight()
          .clickable { onToggleSearch() }
          .testTag("win_search_button"),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.Search,
          contentDescription = stringResource(R.string.cd_search),
          tint = Color.White.copy(alpha = 0.88f),
          modifier = Modifier.size(18.dp),
        )
      }

      // Task View icon
      Box(
        modifier = Modifier
          .width(42.dp)
          .fillMaxHeight()
          .clickable { onToggleTaskView() }
          .testTag("win_task_view_button"),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.ViewQuilt,
          contentDescription = stringResource(R.string.cd_task_view),
          tint = Color.White.copy(alpha = 0.82f),
          modifier = Modifier.size(18.dp),
        )
      }

      // Center/Left Pinned + Running Taskbar Items
      Row(
        modifier = Modifier
          .weight(1f)
          .fillMaxHeight()
          .horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        pinnedApps.forEach { app ->
          val openForApp = windows.filter { it.appId == app }
          val isOpen = openForApp.isNotEmpty()
          val isFocused = openForApp.any { it.instanceId == activeWindowId && it.mode != WindowMode.MINIMIZED }

          Box(
            modifier = Modifier
              .width(44.dp)
              .fillMaxHeight()
              .background(
                when {
                  isFocused -> Color.White.copy(alpha = 0.14f)
                  isOpen -> Color.White.copy(alpha = 0.06f)
                  else -> Color.Transparent
                }
              )
              .clickable {
                if (openForApp.isNotEmpty()) onSelectWindow(openForApp.first())
                else onOpenApp(app)
              }
              .testTag("taskbar_pin_${app.id}"),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = app.icon,
              contentDescription = app.title,
              tint = app.accentColor,
              modifier = Modifier.size(20.dp),
            )
            if (isOpen) {
              Box(
                modifier = Modifier
                  .align(Alignment.BottomCenter)
                  .padding(bottom = 1.dp)
                  .width(if (isFocused) 26.dp else 12.dp)
                  .height(2.5.dp)
                  .background(if (isFocused) CyanAccent else Color.White.copy(alpha = 0.65f)),
              )
            }
          }
        }

        // Non-pinned running windows (including installed .exe windows!)
        val unpinnedRunning = windows.filter { !it.appId.pinnedOnTaskbar }
        unpinnedRunning.forEach { win ->
          val isFocused = win.instanceId == activeWindowId && win.mode != WindowMode.MINIMIZED
          val accent = win.customAccent ?: win.appId.accentColor
          Box(
            modifier = Modifier
              .width(44.dp)
              .fillMaxHeight()
              .background(if (isFocused) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.06f))
              .clickable { onSelectWindow(win) }
              .testTag("taskbar_win_${win.appId.id}"),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = win.appId.icon,
              contentDescription = win.title,
              tint = accent,
              modifier = Modifier.size(20.dp),
            )
            Box(
              modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 1.dp)
                .width(if (isFocused) 26.dp else 12.dp)
                .height(2.5.dp)
                .background(if (isFocused) accent else Color.White.copy(alpha = 0.65f)),
            )
          }
        }
      }

      // System Tray (Right Side)
      Row(
        modifier = Modifier.fillMaxHeight(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        // Virtual Cursor toggle
        Box(
          modifier = Modifier
            .width(34.dp)
            .fillMaxHeight()
            .background(if (settings.virtualCursorEnabled) Color.White.copy(alpha = 0.12f) else Color.Transparent)
            .clickable { onToggleCursor() }
            .testTag("tray_cursor_toggle"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.Mouse,
            contentDescription = stringResource(R.string.cd_cursor_toggle),
            tint = if (settings.virtualCursorEnabled) CyanAccent else Color.White.copy(alpha = 0.72f),
            modifier = Modifier.size(16.dp),
          )
        }
        // Caret ^
        Box(
          modifier = Modifier
            .width(26.dp)
            .fillMaxHeight()
            .clickable { onOpenApp(DesktopAppId.TASK_MANAGER) },
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.KeyboardArrowUp,
            contentDescription = "Task Manager",
            tint = Color.White.copy(alpha = 0.85f),
            modifier = Modifier.size(17.dp),
          )
        }
        // Volume
        Box(
          modifier = Modifier
            .width(32.dp)
            .fillMaxHeight()
            .clickable { onToggleVolume() }
            .testTag("tray_volume_btn"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = if (settings.soundMuted || settings.volumePercent == 0) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
            contentDescription = "Volume",
            tint = Color.White.copy(alpha = 0.9f),
            modifier = Modifier.size(16.dp),
          )
        }
        // Battery quick indicator
        Box(
          modifier = Modifier
            .width(26.dp)
            .fillMaxHeight()
            .clickable { onToggleActionCenter() },
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = if (telemetry.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
            contentDescription = "Baterai ${telemetry.batteryPercent}%",
            tint = if (telemetry.batteryPercent > 20 || telemetry.isCharging) EmeraldAccent else Color(0xFFFB7185),
            modifier = Modifier.size(15.dp),
          )
        }
        // Stacked Clock + Date (authentic Win10 tray)
        Column(
          modifier = Modifier
            .fillMaxHeight()
            .clickable { onToggleActionCenter() }
            .padding(horizontal = 8.dp),
          verticalArrangement = Arrangement.Center,
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = currentTime,
            fontSize = 10.5.sp,
            lineHeight = 12.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White,
            textAlign = TextAlign.Center,
          )
          Text(
            text = currentDate,
            fontSize = 10.sp,
            lineHeight = 12.sp,
            color = Color.White.copy(alpha = 0.85f),
            textAlign = TextAlign.Center,
          )
        }
        // Notifications Action Center icon
        Box(
          modifier = Modifier
            .width(34.dp)
            .fillMaxHeight()
            .clickable { onToggleActionCenter() }
            .testTag("tray_action_center_btn"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.ChatBubbleOutline,
            contentDescription = "Pusat notifikasi",
            tint = Color.White.copy(alpha = 0.88f),
            modifier = Modifier.size(16.dp),
          )
        }
        // Show Desktop sliver
        Box(
          modifier = Modifier
            .width(8.dp)
            .fillMaxHeight()
            .background(Color.White.copy(alpha = 0.08f))
            .clickable { onShowDesktop() }
            .testTag("win_show_desktop"),
        )
      }
    }
  }
}

@Composable
fun WindowsPaneIcon(tint: Color, modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val gap = size.width * 0.11f
    val halfW = (size.width - gap) / 2f
    val halfH = (size.height - gap) / 2f
    drawRect(color = tint, topLeft = Offset(0f, 0f), size = androidx.compose.ui.geometry.Size(halfW, halfH))
    drawRect(color = tint, topLeft = Offset(halfW + gap, 0f), size = androidx.compose.ui.geometry.Size(halfW, halfH))
    drawRect(color = tint, topLeft = Offset(0f, halfH + gap), size = androidx.compose.ui.geometry.Size(halfW, halfH))
    drawRect(color = tint, topLeft = Offset(halfW + gap, halfH + gap), size = androidx.compose.ui.geometry.Size(halfW, halfH))
  }
}

@Composable
fun ClassicMouseCursor(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier.size(22.dp)) {
    val w = size.width
    val h = size.height
    val arrow = Path().apply {
      moveTo(w * 0.08f, h * 0.04f)
      lineTo(w * 0.08f, h * 0.82f)
      lineTo(w * 0.30f, h * 0.62f)
      lineTo(w * 0.48f, h * 0.94f)
      lineTo(w * 0.61f, h * 0.87f)
      lineTo(w * 0.44f, h * 0.56f)
      lineTo(w * 0.72f, h * 0.56f)
      close()
    }
    drawPath(arrow, color = Color.White)
    drawPath(arrow, color = Color.Black, style = Stroke(width = 1.6f, join = StrokeJoin.Round))
  }
}

@Composable
fun VolumePopup(
  volume: Int,
  muted: Boolean,
  onVolumeChange: (Int) -> Unit,
  onToggleMute: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.width(240.dp),
    shape = RoundedCornerShape(10.dp),
    color = Color(0xFF141C2E).copy(alpha = 0.96f),
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
    tonalElevation = 10.dp,
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text("Speaker (TinyPC Audio)", style = MaterialTheme.typography.labelLarge, color = Color.White)
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable { onToggleMute() },
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = if (muted || volume == 0) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
            contentDescription = "Mute",
            tint = CyanAccent,
            modifier = Modifier.size(20.dp),
          )
        }
        Slider(
          value = if (muted) 0f else volume.toFloat(),
          onValueChange = { onVolumeChange(it.toInt()) },
          valueRange = 0f..100f,
          modifier = Modifier.weight(1f),
        )
        Text(
          text = if (muted) "0" else "$volume",
          style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFont),
          color = Color.White,
        )
      }
    }
  }
}

@Composable
fun ActionCenterPanel(
  settings: DesktopSettings,
  telemetry: SystemTelemetry,
  notifications: List<String>,
  onToggleCursor: () -> Unit,
  onOpenSettings: () -> Unit,
  onOpenTaskMgr: () -> Unit,
  onClose: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier
      .width(276.dp)
      .fillMaxHeight(),
    color = Color(0xFF111827).copy(alpha = 0.95f),
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("Pusat Tindakan", style = MaterialTheme.typography.titleSmall, color = Color.White)
        Box(
          modifier = Modifier.minimumInteractiveComponentSize().clickable { onClose() },
          contentAlignment = Alignment.Center,
        ) {
          Icon(Icons.Rounded.Close, contentDescription = "Tutup", tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
        }
      }

      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        notifications.forEach { msg ->
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = Color.White.copy(alpha = 0.08f),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = msg,
              style = MaterialTheme.typography.bodySmall,
              color = Color(0xFFE2E8F0),
              modifier = Modifier.padding(10.dp),
            )
          }
        }
      }

      Text(
        "RAM ${telemetry.ramPercent}% • Baterai ${telemetry.batteryPercent}% • ${settings.wineArch}",
        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFont),
        color = CyanAccent,
      )

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        QuickTile("Kursor", Icons.Rounded.Mouse, settings.virtualCursorEnabled, onToggleCursor, Modifier.weight(1f))
        QuickTile("Monitor", Icons.Rounded.Speed, false, onOpenTaskMgr, Modifier.weight(1f))
        QuickTile("Setelan", Icons.Rounded.Settings, false, onOpenSettings, Modifier.weight(1f))
      }
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        QuickTile("Wi-Fi", Icons.Rounded.Wifi, true, {}, Modifier.weight(1f))
        QuickTile(settings.renderer.substringBefore(" "), Icons.Rounded.ViewQuilt, true, onOpenSettings, Modifier.weight(1f))
      }
    }
  }
}

@Composable
private fun QuickTile(
  label: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  active: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(6.dp),
    color = if (active) Color(0xFF0284C7) else Color.White.copy(alpha = 0.1f),
    modifier = modifier.height(52.dp),
  ) {
    Column(
      modifier = Modifier.padding(6.dp),
      verticalArrangement = Arrangement.SpaceBetween,
      horizontalAlignment = Alignment.Start,
    ) {
      Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
      Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
  }
}

@Composable
fun TaskViewOverlay(
  currentWorkspace: Int,
  windows: List<DesktopWindow>,
  onSwitchWorkspace: (Int) -> Unit,
  onFocusWindow: (DesktopWindow) -> Unit,
  onCloseWindow: (String) -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .background(Color.Black.copy(alpha = 0.72f))
      .clickable { onDismiss() }
      .padding(24.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
      verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
      Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        listOf(0, 1).forEach { ws ->
          val active = ws == currentWorkspace
          Surface(
            onClick = { onSwitchWorkspace(ws) },
            shape = RoundedCornerShape(8.dp),
            color = if (active) Color(0xFF0284C7) else Color(0xFF1E293B),
            border = BorderStroke(1.dp, if (active) CyanAccent else Color.White.copy(alpha = 0.2f)),
          ) {
            Text(
              text = "Desktop ${ws + 1}",
              style = MaterialTheme.typography.labelLarge,
              color = Color.White,
              modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            )
          }
        }
        Spacer(Modifier.weight(1f))
        Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White.copy(alpha = 0.6f))
      }

      if (windows.isEmpty()) {
        Text(
          "Belum ada jendela aplikasi terbuka.",
          style = MaterialTheme.typography.bodyLarge,
          color = Color.White.copy(alpha = 0.8f),
        )
      } else {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          windows.forEach { win ->
            val accent = win.customAccent ?: win.appId.accentColor
            Surface(
              onClick = { onFocusWindow(win) },
              shape = RoundedCornerShape(10.dp),
              color = Color(0xFF111827),
              border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
              modifier = Modifier.width(190.dp).height(126.dp),
            ) {
              Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                    Icon(win.appId.icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                    Text(win.title, style = MaterialTheme.typography.labelMedium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  }
                  Box(
                    modifier = Modifier.minimumInteractiveComponentSize().clickable { onCloseWindow(win.instanceId) },
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Tutup", tint = Color(0xFFFB7185), modifier = Modifier.size(16.dp))
                  }
                }
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(accent.copy(alpha = 0.14f)),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(win.appId.icon, contentDescription = null, tint = accent, modifier = Modifier.size(28.dp))
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun DesktopToastBanner(
  message: String?,
  modifier: Modifier = Modifier,
) {
  AnimatedVisibility(visible = message != null, enter = fadeIn(), exit = fadeOut(), modifier = modifier) {
    Surface(
      shape = RoundedCornerShape(8.dp),
      color = Color(0xFF0F172A).copy(alpha = 0.94f),
      border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.5f)),
    ) {
      Text(
        text = message.orEmpty(),
        style = MaterialTheme.typography.labelMedium,
        color = Color.White,
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
      )
    }
  }
}
