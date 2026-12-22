package com.example.ui.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.InstallDesktop
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.VirtualNodeEntity
import com.example.data.repository.TinyPcRepository
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.JetBrainsMonoFont

@Composable
fun FileManagerApp(
  currentPath: String,
  allNodes: List<VirtualNodeEntity>,
  onNavigate: (String) -> Unit,
  onOpenFile: (VirtualNodeEntity) -> Unit,
  onRunScript: (String) -> Unit,
  onPickExe: () -> Unit,
  onCreateFolder: (String, String) -> Unit,
  onCreateFile: (String, String) -> Unit,
  onDelete: (String) -> Unit,
) {
  var showNewFolder by remember { mutableStateOf(false) }
  var showNewFile by remember { mutableStateOf(false) }
  var dialogInput by remember { mutableStateOf("") }

  val itemsHere = remember(allNodes, currentPath) {
    allNodes.filter { it.parentPath == currentPath && it.path != "/" }
  }

  Column(modifier = Modifier.fillMaxSize().background(Color(0xFF0F172A))) {
    // Explorer Toolbar
    Row(
      modifier = Modifier.fillMaxWidth().background(Color(0xFF131D33)).padding(horizontal = 4.dp, vertical = 2.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(onClick = { onNavigate(TinyPcRepository.parentOf(currentPath)) }, enabled = currentPath != "/") {
        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Naik", tint = Color.White)
      }
      Surface(
        shape = RoundedCornerShape(6.dp),
        color = Color(0xFF0B1120),
        modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
      ) {
        Text(
          text = TinyPcRepository.toWindowsPath(currentPath),
          style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFont),
          color = Color(0xFFE2E8F0),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
        )
      }
      IconButton(onClick = onPickExe) {
        Icon(Icons.Rounded.InstallDesktop, contentDescription = "Impor .EXE", tint = EmeraldAccent, modifier = Modifier.size(20.dp))
      }
      IconButton(onClick = { dialogInput = ""; showNewFolder = true }) {
        Icon(Icons.Rounded.CreateNewFolder, contentDescription = "Folder Baru", tint = AmberAccent, modifier = Modifier.size(20.dp))
      }
      IconButton(onClick = { dialogInput = ""; showNewFile = true }) {
        Icon(Icons.Rounded.NoteAdd, contentDescription = "Berkas Baru", tint = CyanAccent, modifier = Modifier.size(20.dp))
      }
    }

    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
      // Quick Access Sidebar (Windows Explorer style)
      Column(
        modifier = Modifier
          .width(156.dp)
          .fillMaxHeight()
          .background(Color(0xFF111827))
          .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        listOf(
          Triple("Drive (C:)", "/C", Icons.Rounded.Storage),
          Triple("Program Files", "/C/Program Files", Icons.Rounded.Widgets),
          Triple("Home (User)", "/C/Users/User", Icons.Rounded.Home),
          Triple("Desktop", "/C/Users/User/Desktop", Icons.Rounded.Folder),
          Triple("Documents", "/C/Users/User/Documents", Icons.Rounded.Folder),
          Triple("Downloads", "/C/Users/User/Downloads", Icons.Rounded.Folder),
          Triple("Scripts", "/C/Users/User/Scripts", Icons.Rounded.Code),
        ).forEach { (label, path, icon) ->
          val active = currentPath == path
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(6.dp))
              .background(if (active) CyanAccent.copy(alpha = 0.2f) else Color.Transparent)
              .clickable { onNavigate(path) }
              .padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(icon, contentDescription = null, tint = if (active) CyanAccent else Color(0xFF94A3B8), modifier = Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = if (active) Color.White else Color(0xFFCBD5E1), maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
        }
      }

      // Main Folder View
      LazyColumn(
        modifier = Modifier.weight(1f).fillMaxHeight(),
        contentPadding = PaddingValues(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        if (itemsHere.isEmpty()) {
          item {
            Text("Folder ini kosong.", style = MaterialTheme.typography.bodySmall, color = Color(0xFF64748B), modifier = Modifier.padding(16.dp))
          }
        } else {
          items(itemsHere, key = { it.path }) { node ->
            val isExe = node.name.endsWith(".exe", true) || node.linkedExeId != null
            val isRunnable = node.name.endsWith(".py", true) || node.name.endsWith(".bat", true)
            val icon = when {
              node.isDirectory -> Icons.Rounded.Folder
              isExe -> Icons.Rounded.Widgets
              node.name.endsWith(".html", true) -> Icons.Rounded.Language
              node.name.endsWith(".py", true) || node.name.endsWith(".bat", true) -> Icons.Rounded.Code
              else -> Icons.Rounded.Description
            }
            val tint = when {
              node.isDirectory -> AmberAccent
              isExe -> EmeraldAccent
              node.name.endsWith(".html", true) -> CyanAccent
              else -> Color(0xFFCBD5E1)
            }
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = Color(0xFF151F33),
              modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { onOpenFile(node) },
            ) {
              Row(
                modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(node.name, style = MaterialTheme.typography.bodySmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  Text(
                    if (node.isDirectory) "Folder" else if (isExe) "Aplikasi Windows (.exe)" else "${node.content.length} B",
                    fontSize = 10.sp,
                    color = Color(0xFF94A3B8),
                  )
                }
                if (isRunnable) {
                  IconButton(onClick = { onRunScript(node.path) }) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Jalankan", tint = EmeraldAccent, modifier = Modifier.size(18.dp))
                  }
                }
                if (node.path !in setOf("/C", "/C/Windows", "/C/Program Files", "/C/Users", "/C/Users/User")) {
                  IconButton(onClick = { onDelete(node.path) }) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Hapus", tint = Color(0xFFFB7185), modifier = Modifier.size(17.dp))
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  if (showNewFolder) {
    AlertDialog(
      onDismissRequest = { showNewFolder = false },
      title = { Text("Folder Baru") },
      text = { OutlinedTextField(value = dialogInput, onValueChange = { dialogInput = it }, label = { Text("Nama folder") }, singleLine = true) },
      confirmButton = { TextButton(onClick = { onCreateFolder(currentPath, dialogInput); showNewFolder = false }) { Text("Buat") } },
      dismissButton = { TextButton(onClick = { showNewFolder = false }) { Text("Batal") } },
    )
  }
  if (showNewFile) {
    AlertDialog(
      onDismissRequest = { showNewFile = false },
      title = { Text("Berkas Baru") },
      text = { OutlinedTextField(value = dialogInput, onValueChange = { dialogInput = it }, label = { Text("Nama berkas") }, singleLine = true) },
      confirmButton = { TextButton(onClick = { onCreateFile(currentPath, dialogInput); showNewFile = false }) { Text("Buat") } },
      dismissButton = { TextButton(onClick = { showNewFile = false }) { Text("Batal") } },
    )
  }
}
