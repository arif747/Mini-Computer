package com.example.ui.apps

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.VirtualNodeEntity
import com.example.ui.theme.AmberAccent

@Composable
fun NotesApp(
  notes: List<VirtualNodeEntity>,
  onSaveNote: (String, String) -> Unit,
  onDeleteNote: (String) -> Unit,
  onTogglePin: (String) -> Unit,
) {
  var editingPath by remember { mutableStateOf<String?>(null) }
  var titleInput by remember { mutableStateOf("") }
  var bodyInput by remember { mutableStateOf("") }

  if (editingPath != null) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.surface),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .background(MaterialTheme.colorScheme.surfaceContainerLow)
          .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(onClick = { editingPath = null }) {
          Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
        }
        Text(
          text = if (editingPath == "__new__") "Catatan Baru" else "Edit Catatan",
          style = MaterialTheme.typography.titleSmall,
          modifier = Modifier.weight(1f),
        )
        IconButton(
          onClick = {
            val safeTitle = titleInput.trim().ifEmpty { "Catatan_${System.currentTimeMillis() % 10000}" }
              .replace("/", "_")
            val fileName = if (safeTitle.endsWith(".txt")) safeTitle else "$safeTitle.txt"
            val path = if (editingPath == "__new__") "/C/Users/User/Documents/$fileName" else editingPath!!
            onSaveNote(path, bodyInput)
            editingPath = null
          },
          modifier = Modifier.testTag("notes_save_btn"),
        ) {
          Icon(Icons.Rounded.Save, contentDescription = "Simpan", tint = MaterialTheme.colorScheme.primary)
        }
      }
      Column(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = titleInput,
          onValueChange = { titleInput = it },
          label = { Text("Judul catatan") },
          singleLine = true,
          enabled = editingPath == "__new__",
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = bodyInput,
          onValueChange = { bodyInput = it },
          label = { Text("Isi catatan...") },
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .testTag("notes_body_input"),
        )
      }
    }
    return
  }

  Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
    if (notes.isEmpty()) {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Rounded.Description, contentDescription = null, tint = AmberAccent, modifier = Modifier.size(38.dp))
          Text("Belum ada catatan. Ketuk + untuk membuat.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
      }
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(notes, key = { it.path }) { note ->
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(16.dp))
              .clickable {
                titleInput = note.name.removeSuffix(".txt")
                bodyInput = note.content
                editingPath = note.path
              }
              .testTag("note_card_${note.name}"),
          ) {
            Column(modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                  text = note.name.removeSuffix(".txt").replace("_", " "),
                  style = MaterialTheme.typography.titleSmall,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { onTogglePin(note.path) }) {
                  Icon(
                    Icons.Rounded.PushPin,
                    contentDescription = "Sematkan",
                    tint = if (note.isPinned) AmberAccent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.size(18.dp),
                  )
                }
                IconButton(onClick = { onDeleteNote(note.path) }) {
                  Icon(
                    Icons.Rounded.Delete,
                    contentDescription = "Hapus",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
              Spacer(Modifier.height(2.dp))
              Text(
                text = note.content.ifBlank { "(Catatan kosong)" },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 10.dp),
              )
            }
          }
        }
      }
    }

    FloatingActionButton(
      onClick = {
        titleInput = ""
        bodyInput = ""
        editingPath = "__new__"
      },
      containerColor = AmberAccent,
      contentColor = MaterialTheme.colorScheme.onPrimary,
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(16.dp)
        .testTag("notes_add_fab"),
    ) {
      Icon(Icons.Rounded.Add, contentDescription = "Catatan baru")
    }
  }
}
