package com.example.ui.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.VirtualNodeEntity
import com.example.ui.theme.JetBrainsMonoFont
import com.example.ui.theme.RoseAccent

@Composable
fun PdfCraftApp(
  allNodes: List<VirtualNodeEntity>,
  initialFilePath: String? = null,
) {
  val docs = remember(allNodes) {
    allNodes.filter {
      !it.isDirectory && (
        it.name.endsWith(".md", true) ||
          it.name.endsWith(".txt", true) ||
          it.name.endsWith(".pdf", true)
        )
    }.sortedBy { it.name }
  }
  var selectedPath by remember(initialFilePath, docs) {
    mutableStateOf(
      initialFilePath
        ?: docs.find { it.name.contains("Panduan", true) }?.path
        ?: docs.firstOrNull()?.path
    )
  }
  val activeDoc = docs.find { it.path == selectedPath } ?: docs.firstOrNull()

  Row(modifier = Modifier.fillMaxSize().background(Color(0xFF0F172A))) {
    // Document Sidebar
    LazyColumn(
      modifier = Modifier
        .width(180.dp)
        .fillMaxHeight()
        .background(Color(0xFF11192B)),
      contentPadding = PaddingValues(8.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      item {
        Text(
          "DOKUMEN",
          style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFont),
          color = RoseAccent,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
      }
      items(docs, key = { it.path }) { doc ->
        val selected = doc.path == activeDoc?.path
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(if (selected) RoseAccent.copy(alpha = 0.2f) else Color.Transparent)
            .clickable { selectedPath = doc.path }
            .padding(horizontal = 8.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            if (doc.name.endsWith(".pdf", true)) Icons.Rounded.PictureAsPdf else Icons.Rounded.Description,
            contentDescription = null,
            tint = if (selected) RoseAccent else Color(0xFF94A3B8),
            modifier = Modifier.size(16.dp),
          )
          Text(
            doc.name,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) Color.White else Color(0xFFCBD5E1),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }

    // Viewer pane
    Column(
      modifier = Modifier
        .weight(1f)
        .fillMaxHeight()
        .padding(14.dp),
    ) {
      if (activeDoc == null) {
        Text("Tidak ada dokumen untuk ditampilkan.", color = Color(0xFF94A3B8))
      } else {
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = Color(0xFFF8FAFC),
          modifier = Modifier.fillMaxSize(),
        ) {
          Column(
            modifier = Modifier
              .fillMaxSize()
              .verticalScroll(rememberScrollState())
              .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              activeDoc.name,
              style = MaterialTheme.typography.titleMedium,
              color = Color(0xFF0F172A),
            )
            Text(
              activeDoc.content.ifBlank { "(Dokumen kosong)" },
              style = MaterialTheme.typography.bodyMedium,
              color = Color(0xFF1E293B),
            )
          }
        }
      }
    }
  }
}
