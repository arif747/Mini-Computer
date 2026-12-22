package com.example.ui.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.TextDecrease
import androidx.compose.material.icons.rounded.TextIncrease
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.VirtualNodeEntity
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.JetBrainsMonoFont
import com.example.ui.theme.TerminalBg

@Composable
fun CodeEditorApp(
  allNodes: List<VirtualNodeEntity>,
  activeFilePath: String?,
  onSelectFile: (String) -> Unit,
  onSaveFile: (String, String) -> Unit,
  onRunScript: (String) -> Unit,
  onPreviewHtml: (String, String) -> Unit,
) {
  val editableFiles = remember(allNodes) { allNodes.filter { !it.isDirectory }.sortedBy { it.path } }
  val selectedNode = remember(editableFiles, activeFilePath) {
    editableFiles.find { it.path == activeFilePath }
      ?: editableFiles.find { it.name == "halo.py" }
      ?: editableFiles.firstOrNull()
  }

  var text by remember { mutableStateOf("") }
  var isDirty by remember { mutableStateOf(false) }
  var fontSize by remember { mutableFloatStateOf(13f) }
  var filePickerExpanded by remember { mutableStateOf(false) }

  LaunchedEffect(selectedNode?.path) {
    if (selectedNode != null) {
      text = selectedNode.content
      isDirty = false
    }
  }

  val lineCount = remember(text) { text.lines().size.coerceAtLeast(1) }
  val isRunnable = selectedNode != null && (
    selectedNode.name.endsWith(".py", true) ||
      selectedNode.name.endsWith(".sh", true) ||
      selectedNode.name.endsWith(".html", true)
    )

  Column(modifier = Modifier.fillMaxSize().background(TerminalBg)) {
    // Top editor bar
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .background(Color(0xFF111A2E))
        .padding(start = 6.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box {
        IconButton(
          onClick = { filePickerExpanded = true },
          modifier = Modifier.testTag("editor_file_picker"),
        ) {
          Icon(Icons.Rounded.FolderOpen, contentDescription = "Pilih berkas", tint = AmberAccent, modifier = Modifier.size(20.dp))
        }
        DropdownMenu(
          expanded = filePickerExpanded,
          onDismissRequest = { filePickerExpanded = false },
        ) {
          editableFiles.forEach { file ->
            DropdownMenuItem(
              text = {
                Column {
                  Text(file.name, style = MaterialTheme.typography.titleSmall)
                  Text(file.parentPath, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
              },
              onClick = {
                onSelectFile(file.path)
                filePickerExpanded = false
              },
            )
          }
        }
      }

      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = selectedNode?.name ?: "Belum ada berkas",
          style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFont),
          color = Color(0xFFE2E8F0),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (isDirty) {
          Box(
            modifier = Modifier
              .size(7.dp)
              .clip(CircleShape)
              .background(AmberAccent),
          )
        }
      }

      IconButton(onClick = { fontSize = (fontSize - 1f).coerceAtLeast(10f) }) {
        Icon(Icons.Rounded.TextDecrease, contentDescription = "Perkecil huruf", tint = Color(0xFF94A3B8), modifier = Modifier.size(18.dp))
      }
      IconButton(onClick = { fontSize = (fontSize + 1f).coerceAtMost(20f) }) {
        Icon(Icons.Rounded.TextIncrease, contentDescription = "Perbesar huruf", tint = Color(0xFF94A3B8), modifier = Modifier.size(18.dp))
      }
      IconButton(
        onClick = {
          selectedNode?.let {
            onSaveFile(it.path, text)
            isDirty = false
          }
        },
        modifier = Modifier.testTag("editor_save_btn"),
      ) {
        Icon(Icons.Rounded.Save, contentDescription = "Simpan", tint = CyanAccent, modifier = Modifier.size(20.dp))
      }
      if (isRunnable && selectedNode != null) {
        IconButton(
          onClick = {
            onSaveFile(selectedNode.path, text)
            isDirty = false
            if (selectedNode.name.endsWith(".html", true)) {
              onPreviewHtml(selectedNode.path, text)
            } else {
              onRunScript(selectedNode.path)
            }
          },
          modifier = Modifier.testTag("editor_run_btn"),
        ) {
          Icon(Icons.Rounded.PlayArrow, contentDescription = "Jalankan", tint = EmeraldAccent, modifier = Modifier.size(22.dp))
        }
      }
    }

    // Editor body with line numbers
    val verticalScroll = rememberScrollState()
    val horizontalScroll = rememberScrollState()
    Row(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth()
        .verticalScroll(verticalScroll)
        .padding(vertical = 8.dp),
    ) {
      // Line numbers gutter
      Column(
        modifier = Modifier
          .background(Color(0xFF0B1120))
          .padding(horizontal = 10.dp),
        horizontalAlignment = Alignment.End,
      ) {
        for (i in 1..lineCount) {
          Text(
            text = "$i",
            style = TextStyle(
              fontFamily = JetBrainsMonoFont,
              fontSize = fontSize.sp,
              lineHeight = (fontSize * 1.55f).sp,
              color = Color(0xFF475569),
            ),
          )
        }
      }
      Spacer(Modifier.width(8.dp))
      Box(
        modifier = Modifier
          .weight(1f)
          .horizontalScroll(horizontalScroll)
          .padding(end = 16.dp),
      ) {
        BasicTextField(
          value = text,
          onValueChange = {
            text = it
            isDirty = true
          },
          textStyle = TextStyle(
            fontFamily = JetBrainsMonoFont,
            fontSize = fontSize.sp,
            lineHeight = (fontSize * 1.55f).sp,
            color = Color(0xFFE2E8F0),
          ),
          cursorBrush = SolidColor(CyanAccent),
          modifier = Modifier
            .fillMaxSize()
            .testTag("editor_code_input"),
        )
      }
    }

    // Footer status bar
    Surface(color = Color(0xFF111A2E), modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = selectedNode?.path ?: "—",
          style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFont),
          color = Color(0xFF94A3B8),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        Text(
          text = "$lineCount baris • ${text.length} kar",
          style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFont),
          color = CyanAccent,
        )
      }
    }
  }
}
