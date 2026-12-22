package com.example.ui.apps

import android.annotation.SuppressLint
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BrowserApp(
  pendingUrl: String?,
  pendingLocalHtml: Pair<String, String>?,
  onConsumedUrl: () -> Unit,
  onConsumedHtml: () -> Unit,
) {
  var addressInput by remember { mutableStateOf("tinypc://beranda") }
  var progress by remember { mutableIntStateOf(100) }
  var webViewRef by remember { mutableStateOf<WebView?>(null) }

  fun loadHome(wv: WebView?) {
    addressInput = "tinypc://beranda"
    wv?.loadDataWithBaseURL("https://localhost/", HOME_PAGE_HTML, "text/html", "UTF-8", null)
  }

  fun navigate(raw: String) {
    val trimmed = raw.trim()
    if (trimmed.isEmpty() || trimmed == "tinypc://beranda") {
      loadHome(webViewRef)
      return
    }
    val url = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
      trimmed
    } else if (trimmed.contains('.') && !trimmed.contains(' ')) {
      "https://$trimmed"
    } else {
      "https://duckduckgo.com/?q=${java.net.URLEncoder.encode(trimmed, "UTF-8")}"
    }
    addressInput = url
    webViewRef?.loadUrl(url)
  }

  LaunchedEffect(pendingUrl, webViewRef) {
    if (pendingUrl != null && webViewRef != null) {
      navigate(pendingUrl)
      onConsumedUrl()
    }
  }

  LaunchedEffect(pendingLocalHtml, webViewRef) {
    if (pendingLocalHtml != null && webViewRef != null) {
      val (path, html) = pendingLocalHtml
      addressInput = "file://$path"
      webViewRef?.loadDataWithBaseURL("https://localhost/", html, "text/html", "UTF-8", null)
      onConsumedHtml()
    }
  }

  Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
    // Address & nav bar
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .background(MaterialTheme.colorScheme.surfaceContainerLow)
        .padding(horizontal = 2.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(onClick = { if (webViewRef?.canGoBack() == true) webViewRef?.goBack() }) {
        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali", modifier = Modifier.size(18.dp))
      }
      IconButton(onClick = { if (webViewRef?.canGoForward() == true) webViewRef?.goForward() }) {
        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Maju", modifier = Modifier.size(18.dp))
      }
      IconButton(onClick = { loadHome(webViewRef) }) {
        Icon(Icons.Rounded.Home, contentDescription = "Beranda", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
      }
      OutlinedTextField(
        value = addressInput,
        onValueChange = { addressInput = it },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
        keyboardActions = KeyboardActions(onGo = { navigate(addressInput) }),
        modifier = Modifier
          .weight(1f)
          .testTag("browser_url_input"),
      )
      IconButton(onClick = { webViewRef?.reload() }) {
        Icon(Icons.Rounded.Refresh, contentDescription = "Muat ulang", modifier = Modifier.size(18.dp))
      }
    }

    // Bookmarks bar
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .background(MaterialTheme.colorScheme.surfaceContainerLow)
        .horizontalScroll(rememberScrollState())
        .padding(horizontal = 10.dp, vertical = 4.dp),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      listOf(
        "Beranda" to "tinypc://beranda",
        "Wikipedia" to "https://id.wikipedia.org",
        "DuckDuckGo" to "https://duckduckgo.com",
        "GitHub" to "https://github.com",
      ).forEach { (label, url) ->
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = MaterialTheme.colorScheme.surfaceVariant,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .clickable { navigate(url) },
        ) {
          Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          )
        }
      }
    }

    if (progress in 1..99) {
      LinearProgressIndicator(
        progress = { progress / 100f },
        modifier = Modifier.fillMaxWidth().height(2.dp),
      )
    }

    AndroidView(
      modifier = Modifier.weight(1f).fillMaxWidth(),
      factory = { context ->
        WebView(context).apply {
          settings.javaScriptEnabled = true
          settings.domStorageEnabled = true
          settings.builtInZoomControls = true
          settings.displayZoomControls = false
          webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
              if (url != null && !url.startsWith("https://localhost/")) {
                addressInput = url
              }
            }
          }
          webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
              progress = newProgress
            }
          }
          webViewRef = this
          loadHome(this)
        }
      },
    )
  }
}

private const val HOME_PAGE_HTML = """
<!DOCTYPE html>
<html lang="id">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <style>
    body { margin: 0; font-family: -apple-system, sans-serif; background: linear-gradient(160deg, #0b1120, #162238); color: #f1f5f9; min-height: 100vh; display: flex; align-items: center; justify-content: center; padding: 20px; box-sizing: border-box; }
    .box { max-width: 420px; width: 100%; background: rgba(30, 41, 59, 0.85); border: 1px solid rgba(148, 163, 184, 0.25); border-radius: 22px; padding: 24px; text-align: center; }
    h1 { color: #38bdf8; margin: 0 0 8px 0; font-size: 24px; }
    p { color: #94a3b8; font-size: 13px; line-height: 1.5; margin: 0 0 18px 0; }
    .grid { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; }
    a { text-decoration: none; background: rgba(56, 189, 248, 0.14); border: 1px solid rgba(56, 189, 248, 0.35); color: #e0f2fe; padding: 12px 8px; border-radius: 12px; font-size: 13px; font-weight: 600; }
    .tip { margin-top: 16px; font-size: 11px; color: #34d399; }
  </style>
</head>
<body>
  <div class="box">
    <h1>PocketWeb</h1>
    <p>Peramban desktop ringan di TinyPC. Buka situs internet atau pratinjau berkas HTML lokal dari Editor Kode.</p>
    <div class="grid">
      <a href="https://id.wikipedia.org">Wikipedia ID</a>
      <a href="https://duckduckgo.com">DuckDuckGo</a>
      <a href="https://github.com">GitHub</a>
      <a href="https://developer.android.com">Android Dev</a>
    </div>
    <div class="tip">Tip: Ketik kata kunci di bilah alamat untuk mencari cepat.</div>
  </div>
</body>
</html>
"""
