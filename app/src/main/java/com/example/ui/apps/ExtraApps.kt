package com.example.ui.apps

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.JetBrainsMonoFont
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random
import kotlinx.coroutines.delay

// ==========================================
// 1. Paint App (Kanvas Gambar)
// ==========================================
private data class StrokeLine(
  val points: List<Offset>,
  val color: Color,
  val width: Float,
)

@Composable
fun PaintApp() {
  val strokes = remember { mutableStateListOf<StrokeLine>() }
  var activePoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
  val palette = listOf(Color(0xFF0F172A), Color(0xFF38BDF8), Color(0xFF34D399), Color(0xFFFBBF24), Color(0xFFFB7185), Color(0xFFA78BFA))
  var selectedColor by remember { mutableStateOf(palette[1]) }
  var brushWidth by remember { mutableFloatStateOf(10f) }
  var isEraser by remember { mutableStateOf(false) }
  val canvasBg = Color(0xFFF8FAFC)

  Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
    // Tools bar
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .background(MaterialTheme.colorScheme.surfaceContainerLow)
        .padding(horizontal = 8.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        palette.forEach { c ->
          val active = !isEraser && selectedColor == c
          Box(
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .size(28.dp)
              .clip(CircleShape)
              .background(c)
              .clickable {
                selectedColor = c
                isEraser = false
              },
            contentAlignment = Alignment.Center,
          ) {
            if (active) {
              Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(Color.White))
            }
          }
        }
      }
      Row {
        IconButton(onClick = { isEraser = !isEraser }) {
          Icon(Icons.Rounded.AutoFixHigh, contentDescription = "Penghapus", tint = if (isEraser) CyanAccent else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        }
        IconButton(onClick = { if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex) }) {
          Icon(Icons.Rounded.Undo, contentDescription = "Urungkan", modifier = Modifier.size(20.dp))
        }
        IconButton(onClick = { strokes.clear() }) {
          Icon(Icons.Rounded.Clear, contentDescription = "Hapus semua", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
        }
      }
    }

    // Canvas
    Canvas(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth()
        .padding(10.dp)
        .clip(RoundedCornerShape(16.dp))
        .background(canvasBg)
        .pointerInput(selectedColor, brushWidth, isEraser) {
          detectDragGestures(
            onDragStart = { start -> activePoints = listOf(start) },
            onDrag = { change, _ ->
              change.consume()
              activePoints = activePoints + change.position
            },
            onDragEnd = {
              if (activePoints.size > 1) {
                strokes.add(StrokeLine(activePoints, if (isEraser) canvasBg else selectedColor, if (isEraser) brushWidth * 2.5f else brushWidth))
              }
              activePoints = emptyList()
            },
          )
        },
    ) {
      val drawStroke = { line: StrokeLine ->
        val path = Path()
        line.points.forEachIndexed { idx, pt ->
          if (idx == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
        }
        drawPath(
          path = path,
          color = line.color,
          style = Stroke(width = line.width, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
      }
      strokes.forEach(drawStroke)
      if (activePoints.size > 1) {
        drawStroke(StrokeLine(activePoints, if (isEraser) canvasBg else selectedColor, if (isEraser) brushWidth * 2.5f else brushWidth))
      }
    }

    // Brush size pills
    Row(
      modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
      horizontalArrangement = Arrangement.Center,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text("Ukuran Kuas:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Spacer(Modifier.width(8.dp))
      listOf(5f to "S", 10f to "M", 18f to "L", 28f to "XL").forEach { (w, label) ->
        Surface(
          onClick = { brushWidth = w },
          shape = RoundedCornerShape(10.dp),
          color = if (brushWidth == w) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
          modifier = Modifier.padding(horizontal = 4.dp),
        ) {
          Text(label, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
        }
      }
    }
  }
}

// ==========================================
// 2. Clock & Stopwatch App
// ==========================================
@Composable
fun ClockApp() {
  var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
  var swRunning by remember { mutableStateOf(false) }
  var swElapsedMs by remember { mutableLongStateOf(0L) }
  val laps = remember { mutableStateListOf<String>() }

  LaunchedEffect(Unit) {
    while (true) {
      nowMillis = System.currentTimeMillis()
      delay(500)
    }
  }

  LaunchedEffect(swRunning) {
    while (swRunning) {
      delay(100)
      swElapsedMs += 100
    }
  }

  val timeStr = remember(nowMillis) { SimpleDateFormat("HH:mm:ss", Locale("id", "ID")).format(Date(nowMillis)) }
  val dateStr = remember(nowMillis) { SimpleDateFormat("EEEE, dd MMMM yyyy", Locale("id", "ID")).format(Date(nowMillis)) }

  val mins = (swElapsedMs / 60000L)
  val secs = (swElapsedMs % 60000L) / 1000L
  val tenths = (swElapsedMs % 1000L) / 100L
  val swDisplay = String.format(Locale.US, "%02d:%02d.%d", mins, secs, tenths)

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.surface)
      .padding(16.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Surface(
      shape = RoundedCornerShape(22.dp),
      color = MaterialTheme.colorScheme.surfaceContainerLow,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Text(
          text = timeStr,
          style = MaterialTheme.typography.displaySmall.copy(fontFamily = JetBrainsMonoFont, fontSize = 42.sp),
          color = MaterialTheme.colorScheme.primary,
        )
        Text(dateStr, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    }

    Surface(
      shape = RoundedCornerShape(22.dp),
      color = MaterialTheme.colorScheme.surfaceContainerLow,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text("STOPWATCH", style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFont), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
          text = swDisplay,
          style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMonoFont, fontSize = 34.sp),
          color = EmeraldAccent,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          Button(onClick = { swRunning = !swRunning }) {
            Icon(if (swRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(4.dp))
            Text(if (swRunning) "Jeda" else "Mulai")
          }
          Button(
            onClick = {
              if (swElapsedMs > 0L) laps.add(0, "Putaran ${laps.size + 1} — $swDisplay")
            },
          ) { Text("Putaran") }
          IconButton(onClick = {
            swRunning = false
            swElapsedMs = 0L
            laps.clear()
          }) {
            Icon(Icons.Rounded.Refresh, contentDescription = "Reset")
          }
        }
        laps.take(4).forEach { lap ->
          Text(lap, style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFont), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
      }
    }
  }
}

// ==========================================
// 3. Retro Snake Game
// ==========================================
@Composable
fun SnakeGameApp(
  highScore: Int,
  onNewHighScore: (Int) -> Unit,
) {
  val gridSize = 14
  var snake by remember { mutableStateOf(listOf(Pair(7, 7), Pair(6, 7), Pair(5, 7))) }
  var food by remember { mutableStateOf(Pair(10, 7)) }
  var dir by remember { mutableStateOf(Pair(1, 0)) }
  var running by remember { mutableStateOf(false) }
  var gameOver by remember { mutableStateOf(false) }
  var score by remember { mutableIntStateOf(0) }

  fun restart() {
    snake = listOf(Pair(7, 7), Pair(6, 7), Pair(5, 7))
    food = Pair(Random.nextInt(gridSize), Random.nextInt(gridSize))
    dir = Pair(1, 0)
    score = 0
    gameOver = false
    running = true
  }

  LaunchedEffect(running) {
    while (running) {
      delay(175)
      val head = snake.first()
      val next = Pair((head.first + dir.first + gridSize) % gridSize, (head.second + dir.second + gridSize) % gridSize)
      if (next in snake) {
        running = false
        gameOver = true
        onNewHighScore(score)
      } else {
        val grew = next == food
        snake = if (grew) listOf(next) + snake else listOf(next) + snake.dropLast(1)
        if (grew) {
          score += 10
          if (score > highScore) onNewHighScore(score)
          var candidate = Pair(Random.nextInt(gridSize), Random.nextInt(gridSize))
          while (candidate in snake) candidate = Pair(Random.nextInt(gridSize), Random.nextInt(gridSize))
          food = candidate
        }
      }
    }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(Color(0xFF0A1220))
      .padding(12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
      Text("Skor: $score", style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFont), color = EmeraldAccent)
      Text("Terbaik: $highScore", style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFont), color = CyanAccent)
    }

    Surface(
      shape = RoundedCornerShape(14.dp),
      border = BorderStroke(1.5.dp, EmeraldAccent.copy(alpha = 0.45f)),
      color = Color(0xFF050A14),
      modifier = Modifier
        .fillMaxWidth(0.86f)
        .aspectRatio(1f),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
          val cellW = size.width / gridSize
          val cellH = size.height / gridSize
          // Food
          drawRoundRect(
            color = Color(0xFFFB7185),
            topLeft = Offset(food.first * cellW + 2f, food.second * cellH + 2f),
            size = Size(cellW - 4f, cellH - 4f),
            cornerRadius = CornerRadius(6f, 6f),
          )
          // Snake
          snake.forEachIndexed { idx, seg ->
            drawRoundRect(
              color = if (idx == 0) Color(0xFF4ADE80) else Color(0xFF22C55E).copy(alpha = (1f - idx * 0.04f).coerceAtLeast(0.45f)),
              topLeft = Offset(seg.first * cellW + 1.5f, seg.second * cellH + 1.5f),
              size = Size(cellW - 3f, cellH - 3f),
              cornerRadius = CornerRadius(5f, 5f),
            )
          }
        }
        if (!running) {
          Column(
            modifier = Modifier
              .clip(RoundedCornerShape(14.dp))
              .background(Color.Black.copy(alpha = 0.72f))
              .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = if (gameOver) "Permainan Selesai!" else "Retro Snake",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = Color.White,
            )
            Button(onClick = { restart() }) {
              Text(if (gameOver) "Main Lagi" else "Mulai Main")
            }
          }
        }
      }
    }

    // D-pad controls
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Surface(
        onClick = { if (dir.second != 1) dir = Pair(0, -1) },
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF1E293B),
        modifier = Modifier.size(48.dp),
      ) {
        Box(contentAlignment = Alignment.Center) { Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Atas", tint = Color.White) }
      }
      Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
          onClick = { if (dir.first != 1) dir = Pair(-1, 0) },
          shape = RoundedCornerShape(12.dp),
          color = Color(0xFF1E293B),
          modifier = Modifier.size(48.dp),
        ) {
          Box(contentAlignment = Alignment.Center) { Icon(Icons.Rounded.KeyboardArrowLeft, contentDescription = "Kiri", tint = Color.White) }
        }
        Surface(
          onClick = { if (dir.second != -1) dir = Pair(0, 1) },
          shape = RoundedCornerShape(12.dp),
          color = Color(0xFF1E293B),
          modifier = Modifier.size(48.dp),
        ) {
          Box(contentAlignment = Alignment.Center) { Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Bawah", tint = Color.White) }
        }
        Surface(
          onClick = { if (dir.first != -1) dir = Pair(1, 0) },
          shape = RoundedCornerShape(12.dp),
          color = Color(0xFF1E293B),
          modifier = Modifier.size(48.dp),
        ) {
          Box(contentAlignment = Alignment.Center) { Icon(Icons.Rounded.KeyboardArrowRight, contentDescription = "Kanan", tint = Color.White) }
        }
      }
    }
  }
}
