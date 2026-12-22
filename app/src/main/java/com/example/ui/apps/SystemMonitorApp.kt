package com.example.ui.apps

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.DesktopWindow
import com.example.data.model.SystemTelemetry
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.JetBrainsMonoFont
import com.example.ui.theme.RoseAccent

@Composable
fun SystemMonitorApp(
  telemetry: SystemTelemetry,
  openWindows: List<DesktopWindow>,
  onCloseWindow: (String) -> Unit,
) {
  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.surface),
    contentPadding = PaddingValues(12.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    // Hardware summary header
    item {
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(32.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(telemetry.deviceModel, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(
              "Android ${telemetry.androidVersion} • ${telemetry.cpuCores} Core • ${telemetry.abi}",
              style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFont),
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }

    // Sparkline charts
    item {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SparklineCard(
          title = "CPU",
          valueText = "${telemetry.cpuLoadPercent}%",
          color = RoseAccent,
          points = telemetry.cpuHistory,
          icon = Icons.Rounded.Speed,
          modifier = Modifier.weight(1f),
        )
        SparklineCard(
          title = "RAM",
          valueText = "${telemetry.ramPercent}%",
          color = CyanAccent,
          points = telemetry.ramHistory,
          icon = Icons.Rounded.Memory,
          modifier = Modifier.weight(1f),
        )
      }
    }

    // Detailed gauges
    item {
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          MetricGaugeRow(
            icon = Icons.Rounded.Memory,
            label = "Memori Sistem (RAM)",
            detail = "${telemetry.ramUsedMb} MB / ${telemetry.ramTotalMb} MB",
            progress = telemetry.ramPercent / 100f,
            color = CyanAccent,
          )
          MetricGaugeRow(
            icon = Icons.Rounded.Storage,
            label = "Penyimpanan Internal",
            detail = "${"%.1f".format(telemetry.storageUsedGb)} GB / ${"%.1f".format(telemetry.storageTotalGb)} GB",
            progress = telemetry.storagePercent / 100f,
            color = EmeraldAccent,
          )
          MetricGaugeRow(
            icon = Icons.Rounded.BatteryChargingFull,
            label = "Baterai (${"%.1f".format(telemetry.batteryTempC)}°C)",
            detail = "${telemetry.batteryPercent}% ${if (telemetry.isCharging) "• Mengisi" else ""}",
            progress = telemetry.batteryPercent / 100f,
            color = AmberAccent,
          )
        }
      }
    }

    // Processes / open windows
    item {
      Text(
        text = "PROSES & JENDELA AKTIF (${openWindows.size})",
        style = MaterialTheme.typography.labelMedium.copy(
          fontFamily = JetBrainsMonoFont,
          fontWeight = FontWeight.Bold,
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 4.dp, start = 4.dp),
      )
    }

    items(openWindows, key = { it.instanceId }) { win ->
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(start = 12.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(win.appId.icon, contentDescription = null, tint = win.appId.accentColor, modifier = Modifier.size(20.dp))
          Spacer(Modifier.width(10.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(win.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(
              "Workspace ${win.workspace + 1} • ${win.mode.name}",
              style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFont),
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          IconButton(onClick = { onCloseWindow(win.instanceId) }) {
            Icon(Icons.Rounded.Close, contentDescription = "Tutup proses", tint = RoseAccent, modifier = Modifier.size(18.dp))
          }
        }
      }
    }
  }
}

@Composable
private fun SparklineCard(
  title: String,
  valueText: String,
  color: Color,
  points: List<Int>,
  icon: ImageVector,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    modifier = modifier,
  ) {
    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(15.dp))
          Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(
          valueText,
          style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFont, fontWeight = FontWeight.Bold),
          color = color,
        )
      }
      Canvas(
        modifier = Modifier
          .fillMaxWidth()
          .height(54.dp),
      ) {
        if (points.size < 2) return@Canvas
        val stepX = size.width / (points.size - 1)
        val linePath = Path()
        val fillPath = Path()
        points.forEachIndexed { idx, value ->
          val x = idx * stepX
          val y = size.height * (1f - (value.coerceIn(0, 100) / 100f))
          if (idx == 0) {
            linePath.moveTo(x, y)
            fillPath.moveTo(x, size.height)
            fillPath.lineTo(x, y)
          } else {
            linePath.lineTo(x, y)
            fillPath.lineTo(x, y)
          }
        }
        fillPath.lineTo(size.width, size.height)
        fillPath.close()
        drawPath(
          path = fillPath,
          brush = Brush.verticalGradient(listOf(color.copy(alpha = 0.35f), Color.Transparent)),
        )
        drawPath(path = linePath, color = color, style = Stroke(width = 3f))
        val lastY = size.height * (1f - (points.last().coerceIn(0, 100) / 100f))
        drawCircle(color = color, radius = 4f, center = Offset(size.width, lastY))
      }
    }
  }
}

@Composable
private fun MetricGaugeRow(
  icon: ImageVector,
  label: String,
  detail: String,
  progress: Float,
  color: Color,
) {
  Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
      }
      Text(
        detail,
        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFont),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    LinearProgressIndicator(
      progress = { progress.coerceIn(0f, 1f) },
      modifier = Modifier
        .fillMaxWidth()
        .height(7.dp)
        .clip(RoundedCornerShape(99.dp)),
      color = color,
      trackColor = MaterialTheme.colorScheme.surfaceVariant,
    )
  }
}
