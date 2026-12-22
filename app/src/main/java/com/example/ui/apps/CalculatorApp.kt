package com.example.ui.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.ExpressionEvaluator
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.JetBrainsMonoFont
import com.example.ui.theme.TealAccent

@Composable
fun CalculatorApp() {
  var expression by remember { mutableStateOf("") }
  var resultPreview by remember { mutableStateOf("0") }
  var memory by remember { mutableDoubleStateOf(0.0) }
  val history = remember { mutableStateListOf<String>() }

  fun updatePreview(expr: String) {
    if (expr.isBlank()) {
      resultPreview = "0"
      return
    }
    ExpressionEvaluator.evaluate(expr).onSuccess {
      resultPreview = ExpressionEvaluator.formatResult(it)
    }
  }

  fun onKey(key: String) {
    when (key) {
      "C" -> {
        expression = ""
        resultPreview = "0"
      }
      "⌫" -> {
        expression = expression.dropLast(1)
        updatePreview(expression)
      }
      "=" -> {
        if (expression.isBlank()) return
        val eval = ExpressionEvaluator.evaluate(expression)
        if (eval.isSuccess) {
          val formatted = ExpressionEvaluator.formatResult(eval.getOrThrow())
          history.add(0, "$expression = $formatted")
          if (history.size > 6) history.removeAt(history.lastIndex)
          expression = formatted
          resultPreview = formatted
        } else {
          resultPreview = "Error"
        }
      }
      "M+" -> ExpressionEvaluator.evaluate(resultPreview).onSuccess { memory += it }
      "MR" -> {
        expression += ExpressionEvaluator.formatResult(memory)
        updatePreview(expression)
      }
      "MC" -> memory = 0.0
      else -> {
        expression += key
        updatePreview(expression)
      }
    }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.surface)
      .padding(10.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    // Display & history card
    Surface(
      shape = RoundedCornerShape(16.dp),
      color = MaterialTheme.colorScheme.surfaceContainerLow,
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f),
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.End,
      ) {
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
          if (memory != 0.0) {
            Text(
              text = "MEM: ${ExpressionEvaluator.formatResult(memory)}",
              style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFont),
              color = TealAccent,
            )
          }
          history.take(3).forEach { entry ->
            Text(
              text = entry,
              style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFont),
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        Column(horizontalAlignment = Alignment.End, modifier = Modifier.fillMaxWidth()) {
          Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
            Text(
              text = expression.ifEmpty { "0" },
              style = MaterialTheme.typography.headlineMedium.copy(
                fontFamily = JetBrainsMonoFont,
                fontSize = 26.sp,
              ),
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
            )
          }
          Text(
            text = "= $resultPreview",
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFont),
            color = if (resultPreview == "Error") MaterialTheme.colorScheme.error else TealAccent,
            textAlign = TextAlign.End,
          )
        }
      }
    }

    // Scientific / Memory row
    val sciRow = listOf("MC", "MR", "M+", "sqrt(", "sin(", "(", ")")
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      sciRow.forEach { key ->
        Surface(
          onClick = { onKey(key) },
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.surfaceVariant,
          modifier = Modifier
            .weight(1f)
            .height(44.dp),
        ) {
          Column(verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = key.removeSuffix("("),
              style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFont, fontWeight = FontWeight.SemiBold),
              color = CyanAccent,
              maxLines = 1,
            )
          }
        }
      }
    }

    // Main keypad
    val rows = listOf(
      listOf("C", "⌫", "%", "÷"),
      listOf("7", "8", "9", "×"),
      listOf("4", "5", "6", "−"),
      listOf("1", "2", "3", "+"),
      listOf("0", ".", "^", "="),
    )
    rows.forEach { row ->
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        row.forEach { key ->
          val isOp = key in listOf("÷", "×", "−", "+", "^", "%")
          val isEq = key == "="
          val isClear = key == "C"
          val bg = when {
            isEq -> TealAccent
            isClear -> MaterialTheme.colorScheme.errorContainer
            isOp -> MaterialTheme.colorScheme.primaryContainer
            else -> MaterialTheme.colorScheme.surfaceContainerHigh
          }
          val fg = when {
            isEq -> Color(0xFF062019)
            isClear -> MaterialTheme.colorScheme.onErrorContainer
            isOp -> MaterialTheme.colorScheme.onPrimaryContainer
            else -> MaterialTheme.colorScheme.onSurface
          }
          Surface(
            onClick = { onKey(key) },
            shape = RoundedCornerShape(14.dp),
            color = bg,
            modifier = Modifier
              .weight(1f)
              .height(50.dp)
              .testTag("calc_key_$key"),
          ) {
            Column(verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
              Text(
                text = key,
                style = MaterialTheme.typography.titleMedium.copy(
                  fontFamily = JetBrainsMonoFont,
                  fontWeight = FontWeight.Bold,
                ),
                color = fg,
              )
            }
          }
        }
      }
    }
    Spacer(Modifier.height(2.dp))
  }
}
