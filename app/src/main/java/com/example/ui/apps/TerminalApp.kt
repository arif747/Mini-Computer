package com.example.ui.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.TerminalLine
import com.example.data.model.TerminalLineType
import com.example.data.repository.TinyPcRepository
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.JetBrainsMonoFont
import com.example.ui.theme.TerminalBg
import com.example.ui.theme.TerminalError
import com.example.ui.theme.TerminalInfo
import com.example.ui.theme.TerminalMuted
import com.example.ui.theme.TerminalPath
import com.example.ui.theme.TerminalPrompt
import com.example.ui.theme.TerminalText

@Composable
fun TerminalApp(
  lines: List<TerminalLine>,
  cwd: String,
  history: List<String>,
  onExecute: (String) -> Unit,
  onClear: () -> Unit,
) {
  var input by remember { mutableStateOf("") }
  var historyIdx by remember { mutableIntStateOf(-1) }
  val listState = rememberLazyListState()
  val winPrompt = remember(cwd) { "${TinyPcRepository.toWindowsPath(cwd)}>" }

  LaunchedEffect(lines.size) {
    if (lines.isNotEmpty()) listState.animateScrollToItem(lines.lastIndex)
  }

  Column(modifier = Modifier.fillMaxSize().background(TerminalBg)) {
    LazyColumn(
      state = listState,
      modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 10.dp),
      contentPadding = PaddingValues(vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      items(lines, key = { it.id }) { line ->
        val color = when (line.type) {
          TerminalLineType.COMMAND -> CyanAccent
          TerminalLineType.ERROR -> TerminalError
          TerminalLineType.SUCCESS -> TerminalPrompt
          TerminalLineType.INFO -> TerminalPath
          TerminalLineType.ASCII -> TerminalInfo
          TerminalLineType.OUTPUT -> TerminalText
        }
        Text(
          text = line.text,
          style = TextStyle(fontFamily = JetBrainsMonoFont, fontSize = 12.sp, lineHeight = 16.sp, color = color),
        )
      }
    }

    val chips = listOf(
      "↑" to {
        if (history.isNotEmpty()) {
          val next = (historyIdx + 1).coerceAtMost(history.lastIndex)
          historyIdx = next
          input = history[next]
        }
      },
      "dir" to { onExecute("dir") },
      "sysinfo" to { onExecute("sysinfo") },
      "wine list" to { onExecute("wine list") },
      "tasklist" to { onExecute("tasklist") },
      "ver" to { onExecute("ver") },
      "help" to { onExecute("help") },
      "cls" to { onClear() },
    )
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .background(Color(0xFF101829))
        .horizontalScroll(rememberScrollState())
        .padding(horizontal = 6.dp, vertical = 4.dp),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      chips.forEach { (label, action) ->
        Surface(
          shape = RoundedCornerShape(6.dp),
          color = Color(0xFF1E293B),
          modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable { action() },
        ) {
          Text(
            text = label,
            style = TextStyle(fontFamily = JetBrainsMonoFont, fontSize = 11.sp, color = CyanAccent),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          )
        }
      }
    }

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .background(Color(0xFF0C1322))
        .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "$winPrompt ",
        style = TextStyle(fontFamily = JetBrainsMonoFont, fontSize = 12.sp, color = TerminalText),
        maxLines = 1,
      )
      Box(modifier = Modifier.weight(1f)) {
        if (input.isEmpty()) {
          Text("ketik perintah CMD...", style = TextStyle(fontFamily = JetBrainsMonoFont, fontSize = 12.sp, color = TerminalMuted))
        }
        BasicTextField(
          value = input,
          onValueChange = { input = it },
          singleLine = true,
          textStyle = TextStyle(fontFamily = JetBrainsMonoFont, fontSize = 12.sp, color = TerminalText),
          cursorBrush = SolidColor(CyanAccent),
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
          keyboardActions = KeyboardActions(onSend = {
            val cmd = input
            input = ""
            historyIdx = -1
            onExecute(cmd)
          }),
          modifier = Modifier.fillMaxWidth().testTag("terminal_input"),
        )
      }
      IconButton(onClick = onClear) {
        Icon(Icons.Rounded.DeleteSweep, contentDescription = "Bersihkan", tint = TerminalMuted, modifier = Modifier.size(18.dp))
      }
      IconButton(onClick = {
        val cmd = input
        input = ""
        historyIdx = -1
        onExecute(cmd)
      }) {
        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Jalankan", tint = CyanAccent, modifier = Modifier.size(18.dp))
      }
    }
  }
}
