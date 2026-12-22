package com.example.ui.desktop

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.FilterNone
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DesktopWindow
import com.example.data.model.WindowMode

@Composable
fun DesktopWindowFrame(
  window: DesktopWindow,
  isFocused: Boolean,
  onFocus: () -> Unit,
  onMinimize: () -> Unit,
  onToggleMaximize: () -> Unit,
  onClose: () -> Unit,
  onDrag: (Float, Float) -> Unit,
  maxAvailableWidthDp: Float,
  maxAvailableHeightDp: Float,
  content: @Composable () -> Unit,
) {
  val isMaximized = window.mode == WindowMode.MAXIMIZED
  val accent = window.customAccent ?: window.appId.accentColor
  val shape = RoundedCornerShape(if (isMaximized) 0.dp else 8.dp)
  val borderColor = if (isFocused) accent.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.16f)

  val frameModifier = if (isMaximized) {
    Modifier.fillMaxSize()
  } else {
    val w = (maxAvailableWidthDp * 0.76f).coerceIn(380f, 700f)
    val h = (maxAvailableHeightDp * 0.86f).coerceIn(240f, 440f)
    Modifier
      .offset(
        x = window.offsetX.coerceIn(0f, (maxAvailableWidthDp - w * 0.5f).coerceAtLeast(0f)).dp,
        y = window.offsetY.coerceIn(0f, (maxAvailableHeightDp - 48f).coerceAtLeast(0f)).dp,
      )
      .width(w.dp)
      .height(h.dp)
  }

  Surface(
    modifier = frameModifier
      .shadow(elevation = if (isFocused) 20.dp else 6.dp, shape = shape)
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = onFocus,
      )
      .testTag("window_${window.appId.id}"),
    shape = shape,
    color = Color(0xFF111827),
    border = BorderStroke(if (isMaximized) 0.dp else 1.dp, borderColor),
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      // Classic Windows 10 dark title bar
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .height(34.dp)
          .background(if (isFocused) Color(0xFF172033) else Color(0xFF101624))
          .pointerInput(window.instanceId, isMaximized) {
            if (!isMaximized) {
              detectDragGestures(
                onDragStart = { onFocus() },
                onDrag = { change, dragAmount ->
                  change.consume()
                  onDrag(dragAmount.x, dragAmount.y)
                },
              )
            }
          }
          .padding(start = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(window.appId.icon, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(7.dp))
        Text(
          text = window.title,
          style = MaterialTheme.typography.labelLarge,
          color = Color.White.copy(alpha = if (isFocused) 0.96f else 0.65f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        // Window control buttons (Windows style — wide 44x34 hit targets wrapped cleanly)
        Box(
          modifier = Modifier
            .width(42.dp)
            .height(34.dp)
            .clickable { onMinimize() }
            .testTag("win_min_${window.appId.id}"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(Icons.Rounded.Remove, contentDescription = stringResource(R.string.cd_window_minimize), tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(15.dp))
        }
        Box(
          modifier = Modifier
            .width(42.dp)
            .height(34.dp)
            .clickable { onToggleMaximize() }
            .testTag("win_max_${window.appId.id}"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            if (isMaximized) Icons.Rounded.FilterNone else Icons.Rounded.CropSquare,
            contentDescription = stringResource(R.string.cd_window_maximize),
            tint = Color.White.copy(alpha = 0.85f),
            modifier = Modifier.size(13.dp),
          )
        }
        Box(
          modifier = Modifier
            .width(44.dp)
            .height(34.dp)
            .background(Color(0xFFE81123).copy(alpha = if (isFocused) 0.28f else 0.14f))
            .clickable { onClose() }
            .testTag("win_close_${window.appId.id}"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_window_close), tint = Color.White, modifier = Modifier.size(15.dp))
        }
      }

      Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.08f)))

      Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
        content()
      }
    }
  }
}
