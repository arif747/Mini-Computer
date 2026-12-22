package com.example.ui.desktop

import android.view.WindowInsetsController
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.DesktopAppId
import com.example.data.model.WallpaperOption
import com.example.data.model.WindowMode
import com.example.domain.RuntimeComponent
import com.example.ui.apps.BrowserApp
import com.example.ui.apps.CalculatorApp
import com.example.ui.apps.CodeEditorApp
import com.example.ui.apps.ExeInstallerApp
import com.example.ui.apps.ExeRunnerApp
import com.example.ui.apps.FileManagerApp
import com.example.ui.apps.NotesApp
import com.example.ui.apps.PaintApp
import com.example.ui.apps.PdfCraftApp
import com.example.ui.apps.SettingsApp
import com.example.ui.apps.SystemMonitorApp
import com.example.ui.apps.TerminalApp
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.JetBrainsMonoFont
import com.example.ui.theme.TinyPcTheme
import com.example.ui.viewmodel.DesktopViewModel
import kotlin.math.roundToInt

private sealed class ShortcutItem {
  data class SystemApp(val app: DesktopAppId) : ShortcutItem()
  data class ExeApp(val id: Long, val label: String, val accent: Color) : ShortcutItem()
}

@Composable
fun TinyPcDesktopScreen(viewModel: DesktopViewModel) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val allNodes by viewModel.allNodes.collectAsStateWithLifecycle()
  val notesFiles by viewModel.notesFiles.collectAsStateWithLifecycle()
  val installedExes by viewModel.installedExes.collectAsStateWithLifecycle()
  val terminalHistory by viewModel.terminalHistory.collectAsStateWithLifecycle()

  // Zero-permission Android document picker for real .exe / .msi files
  val exePickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri ->
    if (uri != null) viewModel.onExeFilePicked(uri)
  }

  // Zero-permission picker for Wine / Box64 / FEX / DXVK runtime packages (.zip, .tar.gz, binaries)
  var pendingRuntimeComponent by remember { mutableStateOf(RuntimeComponent.BOX64) }
  val fallbackRuntimeOverview = remember { viewModel.runtimeManager.inspectOverview() }
  val runtimeArchiveLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri ->
    if (uri != null) viewModel.importRuntimeArchive(uri, pendingRuntimeComponent)
  }

  TinyPcTheme(darkTheme = true) {
    BackHandler(
      enabled = state.startMenuOpen || state.taskViewOpen || state.actionCenterOpen ||
        state.volumePopupOpen || state.activeWindowId != null,
    ) {
      viewModel.handleBackPress()
    }

    Box(modifier = Modifier.fillMaxSize()) {
      // Full-bleed widescreen Windows wallpaper
      Crossfade(targetState = settings.wallpaper, label = "win_wallpaper") { wp ->
        when (wp) {
          WallpaperOption.COSMIC -> Image(
            painter = painterResource(R.drawable.img_win_cosmic),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
          WallpaperOption.BLOOM -> Image(
            painter = painterResource(R.drawable.img_win_bloom),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
          WallpaperOption.HORIZON -> Image(
            painter = painterResource(R.drawable.img_win_horizon),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
          WallpaperOption.CLASSIC -> Box(
            modifier = Modifier
              .fillMaxSize()
              .background(Brush.verticalGradient(listOf(Color(0xFF14213D), Color(0xFF070C17)))),
          )
        }
      }

      Column(modifier = Modifier.fillMaxSize()) {
        // Desktop Surface Area (above taskbar)
        BoxWithConstraints(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null,
            ) {
              viewModel.closeAllPopups()
            }
            .pointerInput(settings.virtualCursorEnabled) {
              if (settings.virtualCursorEnabled) {
                detectDragGestures { change, drag ->
                  change.consume()
                  viewModel.moveCursor(drag.x / size.width.toFloat(), drag.y / size.height.toFloat())
                }
              }
            },
        ) {
          val maxW = maxWidth.value
          val maxH = maxHeight.value

          // Vertical columns of Windows desktop shortcuts (matching Tiny Computer screenshot!)
          val shortcuts = remember(installedExes) {
            buildList {
              DesktopAppId.desktopApps.forEach { add(ShortcutItem.SystemApp(it)) }
              installedExes.filter { it.showOnDesktop }.forEach { exe ->
                val accent = try { Color(android.graphics.Color.parseColor(exe.accentColorHex)) } catch (_: Exception) { EmeraldAccent }
                add(ShortcutItem.ExeApp(exe.id, exe.displayName, accent))
              }
            }
          }
          val rowsPerCol = ((maxH - 16f) / 76f).toInt().coerceIn(3, 6)
          val columns = remember(shortcuts, rowsPerCol) { shortcuts.chunked(rowsPerCol) }

          Row(
            modifier = Modifier
              .align(Alignment.TopStart)
              .padding(start = 10.dp, top = 8.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            columns.forEach { colItems ->
              Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                colItems.forEach { item ->
                  when (item) {
                    is ShortcutItem.SystemApp -> {
                      DesktopShortcutIcon(
                        label = item.app.shortTitle,
                        icon = item.app.icon,
                        accent = item.app.accentColor,
                        badge = null,
                        tag = "desktop_icon_${item.app.id}",
                        onClick = { viewModel.openApp(item.app) },
                      )
                    }
                    is ShortcutItem.ExeApp -> {
                      DesktopShortcutIcon(
                        label = item.label,
                        icon = Icons.Rounded.Widgets,
                        accent = item.accent,
                        badge = "EXE",
                        tag = "desktop_exe_${item.id}",
                        onClick = {
                          installedExes.find { it.id == item.id }?.let { viewModel.openExeApp(it) }
                        },
                      )
                    }
                  }
                }
              }
            }
          }

          // Floating / Maximized Windows
          val visibleWindows = state.windows
            .filter { it.workspace == state.currentWorkspace && it.mode != WindowMode.MINIMIZED }
            .sortedBy { it.zIndex }

          visibleWindows.forEach { win ->
            val isFocused = win.instanceId == state.activeWindowId
            Box(modifier = Modifier.fillMaxSize().zIndex(win.zIndex.toFloat())) {
              DesktopWindowFrame(
                window = win,
                isFocused = isFocused,
                onFocus = { viewModel.focusWindow(win.instanceId) },
                onMinimize = { viewModel.minimizeWindow(win.instanceId) },
                onToggleMaximize = { viewModel.toggleMaximizeWindow(win.instanceId) },
                onClose = { viewModel.closeWindow(win.instanceId) },
                onDrag = { dx, dy -> viewModel.dragWindow(win.instanceId, dx, dy) },
                maxAvailableWidthDp = maxW,
                maxAvailableHeightDp = maxH,
              ) {
                when (win.appId) {
                  DesktopAppId.FILE_SYSTEM, DesktopAppId.HOME -> FileManagerApp(
                    currentPath = state.fileManagerPath,
                    allNodes = allNodes,
                    onNavigate = viewModel::navigateFileManager,
                    onOpenFile = viewModel::openFileFromExplorer,
                    onRunScript = viewModel::runScriptInTerminal,
                    onPickExe = { exePickerLauncher.launch(arrayOf("*/*")) },
                    onCreateFolder = viewModel::createFolder,
                    onCreateFile = viewModel::createFile,
                    onDelete = viewModel::deleteFileNode,
                  )
                  DesktopAppId.CHROMIUM -> BrowserApp(
                    pendingUrl = state.browserPendingUrl,
                    pendingLocalHtml = state.browserPendingHtml,
                    onConsumedUrl = viewModel::clearPendingBrowserUrl,
                    onConsumedHtml = viewModel::clearPendingBrowserHtml,
                  )
                  DesktopAppId.CODE -> CodeEditorApp(
                    allNodes = allNodes,
                    activeFilePath = state.activeEditorFilePath,
                    onSelectFile = viewModel::setActiveEditorFile,
                    onSaveFile = viewModel::saveFile,
                    onRunScript = viewModel::runScriptInTerminal,
                    onPreviewHtml = viewModel::previewHtmlInBrowser,
                  )
                  DesktopAppId.PHOTO_CRAFT -> PaintApp()
                  DesktopAppId.PDF_CRAFT -> PdfCraftApp(
                    allNodes = allNodes,
                    initialFilePath = win.targetFilePath,
                  )
                  DesktopAppId.EXE_INSTALLER -> ExeInstallerApp(
                    settings = settings,
                    installedExes = installedExes,
                    pendingDraft = state.pendingExeDraft,
                    isImporting = state.isImportingExe,
                    selectedTab = state.installerTabIndex,
                    runtimeOverview = state.runtimeOverview ?: fallbackRuntimeOverview,
                    runtimeBusy = state.runtimeBusy,
                    runtimeStatusText = state.runtimeStatusText,
                    runtimeDownloadProgress = state.runtimeDownloadProgress,
                    releaseAssetsComponent = state.releaseAssetsComponent,
                    releaseAssetsLoading = state.releaseAssetsLoading,
                    releaseAssets = state.releaseAssets,
                    onSelectTab = viewModel::setInstallerTab,
                    onPickExe = { exePickerLauncher.launch(arrayOf("*/*")) },
                    onCancelDraft = viewModel::cancelExeDraft,
                    onCompleteInstall = viewModel::completeExeInstall,
                    onLaunchExe = viewModel::openExeApp,
                    onUninstallExe = viewModel::uninstallExe,
                    onRefreshRuntime = viewModel::refreshRuntimeOverview,
                    onImportRuntimeArchive = { comp ->
                      pendingRuntimeComponent = comp
                      runtimeArchiveLauncher.launch(arrayOf("*/*"))
                    },
                    onDownloadRuntimeUrl = viewModel::downloadRuntimeFromUrl,
                    onFetchReleaseAssets = viewModel::fetchRuntimeReleaseAssets,
                    onDismissReleaseAssets = viewModel::dismissReleaseAssets,
                    onRemoveRuntimeComponent = viewModel::removeRuntimeComponent,
                    onOpenReleasePage = { url -> viewModel.openApp(DesktopAppId.CHROMIUM, targetUrl = url) },
                    onTranslatorChange = viewModel::setTranslatorEngine,
                    onPresetChange = viewModel::setDynarecPreset,
                    onDxvkHudChange = viewModel::setDxvkHud,
                  )
                  DesktopAppId.EXE_RUNNER -> ExeRunnerApp(
                    exe = installedExes.find { it.id == win.targetExeId },
                    buildLaunchSpec = viewModel::buildExeLaunchSpec,
                    onLaunchNative = viewModel::launchExeWithRuntime,
                    onExportScript = viewModel::exportExeLaunchScript,
                    onOpenRuntimeManager = viewModel::openRuntimeManagerTab,
                    onSaveConfig = viewModel::updateExeSettings,
                    onUninstall = viewModel::uninstallExe,
                  )
                  DesktopAppId.TERMINAL -> TerminalApp(
                    lines = state.terminalLines,
                    cwd = state.terminalCwd,
                    history = terminalHistory,
                    onExecute = viewModel::executeTerminalCommand,
                    onClear = viewModel::clearTerminal,
                  )
                  DesktopAppId.NOTEPAD -> NotesApp(
                    notes = notesFiles,
                    onSaveNote = viewModel::saveFile,
                    onDeleteNote = viewModel::deleteFileNode,
                    onTogglePin = viewModel::toggleNotePin,
                  )
                  DesktopAppId.CALCULATOR -> CalculatorApp()
                  DesktopAppId.TASK_MANAGER -> SystemMonitorApp(
                    telemetry = state.telemetry,
                    openWindows = state.windows,
                    onCloseWindow = viewModel::closeWindow,
                  )
                  DesktopAppId.SETTINGS -> SettingsApp(
                    settings = settings,
                    telemetry = state.telemetry,
                    onSelectWallpaper = viewModel::setWallpaper,
                    onWindowsVersionChange = viewModel::setWindowsVersion,
                    onWineArchChange = viewModel::setWineArch,
                    onRendererChange = viewModel::setRenderer,
                    onResolutionChange = viewModel::setVirtualResolution,
                    onVirtualCursorChange = viewModel::setVirtualCursor,
                    onAutoMaximizeChange = viewModel::setAutoMaximize,
                    onSaveIdentity = viewModel::setIdentity,
                    onResetContainer = viewModel::resetContainer,
                  )
                }
              }
            }
          }

          // Start Menu Overlay (bottom-left Windows 10)
          androidx.compose.animation.AnimatedVisibility(
            visible = state.startMenuOpen,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier
              .align(Alignment.BottomStart)
              .zIndex(1200f),
          ) {
            WindowsStartMenu(
              settings = settings,
              installedExes = installedExes,
              query = state.startMenuQuery,
              onQueryChange = viewModel::updateStartMenuQuery,
              onOpenApp = { viewModel.openApp(it) },
              onOpenExe = { viewModel.openExeApp(it) },
              onReboot = viewModel::rebootDesktop,
              onDismiss = { viewModel.toggleStartMenu(false) },
            )
          }

          // Volume Popup
          androidx.compose.animation.AnimatedVisibility(
            visible = state.volumePopupOpen,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
              .align(Alignment.BottomEnd)
              .padding(end = 90.dp, bottom = 6.dp)
              .zIndex(1201f),
          ) {
            VolumePopup(
              volume = settings.volumePercent,
              muted = settings.soundMuted,
              onVolumeChange = viewModel::setVolume,
              onToggleMute = { viewModel.setMuted(!settings.soundMuted) },
            )
          }

          // Action Center Slide-over
          androidx.compose.animation.AnimatedVisibility(
            visible = state.actionCenterOpen,
            enter = slideInHorizontally { it },
            exit = slideOutHorizontally { it },
            modifier = Modifier
              .align(Alignment.CenterEnd)
              .fillMaxHeight()
              .zIndex(1202f),
          ) {
            ActionCenterPanel(
              settings = settings,
              telemetry = state.telemetry,
              notifications = state.notifications,
              onToggleCursor = { viewModel.setVirtualCursor(!settings.virtualCursorEnabled) },
              onOpenSettings = { viewModel.closeAllPopups(); viewModel.openApp(DesktopAppId.SETTINGS) },
              onOpenTaskMgr = { viewModel.closeAllPopups(); viewModel.openApp(DesktopAppId.TASK_MANAGER) },
              onClose = { viewModel.closeAllPopups() },
            )
          }

          // Task View Overlay
          androidx.compose.animation.AnimatedVisibility(
            visible = state.taskViewOpen,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
              .fillMaxSize()
              .zIndex(1250f),
          ) {
            TaskViewOverlay(
              currentWorkspace = state.currentWorkspace,
              windows = state.windows,
              onSwitchWorkspace = viewModel::switchWorkspace,
              onFocusWindow = {
                viewModel.switchWorkspace(it.workspace)
                viewModel.focusWindow(it.instanceId)
              },
              onCloseWindow = viewModel::closeWindow,
              onDismiss = { viewModel.closeAllPopups() },
              modifier = Modifier.fillMaxSize(),
            )
          }

          // Toast banner
          DesktopToastBanner(
            message = state.toastMessage,
            modifier = Modifier
              .align(Alignment.TopCenter)
              .padding(top = 10.dp)
              .zIndex(1300f),
          )

          // Authentic Classic White Windows Arrow Cursor
          if (settings.virtualCursorEnabled) {
            val cx = (constraints.maxWidth * state.cursorXFraction).roundToInt()
            val cy = (constraints.maxHeight * state.cursorYFraction).roundToInt()
            ClassicMouseCursor(
              modifier = Modifier
                .offset { IntOffset(cx, cy) }
                .zIndex(1500f),
            )
          }
        }

        // Authentic Windows 10 Bottom Taskbar
        WindowsTaskbar(
          settings = settings,
          telemetry = state.telemetry,
          windows = state.windows,
          activeWindowId = state.activeWindowId,
          startMenuOpen = state.startMenuOpen,
          currentTime = state.currentTime,
          currentDate = state.currentDate,
          onToggleStartMenu = { viewModel.toggleStartMenu() },
          onToggleSearch = viewModel::toggleSearch,
          onToggleTaskView = viewModel::toggleTaskView,
          onToggleCursor = { viewModel.setVirtualCursor(!settings.virtualCursorEnabled) },
          onToggleVolume = viewModel::toggleVolumePopup,
          onToggleActionCenter = viewModel::toggleActionCenter,
          onOpenApp = { viewModel.openApp(it) },
          onSelectWindow = { win ->
            if (win.workspace != state.currentWorkspace) viewModel.switchWorkspace(win.workspace)
            if (win.instanceId == state.activeWindowId && win.mode != WindowMode.MINIMIZED) {
              viewModel.minimizeWindow(win.instanceId)
            } else {
              viewModel.focusWindow(win.instanceId)
            }
          },
          onShowDesktop = viewModel::minimizeAllWindows,
        )
      }

      // Fast Windows-style Boot Overlay
      AnimatedVisibility(
        visible = state.isBooting,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.fillMaxSize().zIndex(2000f),
      ) {
        Box(
          modifier = Modifier.fillMaxSize().background(Color(0xFF060A13)),
          contentAlignment = Alignment.Center,
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.width(260.dp),
          ) {
            WindowsPaneIcon(tint = CyanAccent, modifier = Modifier.size(44.dp))
            Text(
              text = "TinyPC",
              style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMonoFont, fontWeight = FontWeight.Bold),
              color = Color.White,
            )
            LinearProgressIndicator(
              progress = { state.bootProgress },
              modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(99.dp)),
              color = CyanAccent,
              trackColor = Color.White.copy(alpha = 0.14f),
            )
            Text(
              text = state.bootMessage,
              style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFont),
              color = Color(0xFF94A3B8),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun DesktopShortcutIcon(
  label: String,
  icon: ImageVector,
  accent: Color,
  badge: String?,
  tag: String,
  onClick: () -> Unit,
) {
  Column(
    modifier = Modifier
      .width(74.dp)
      .clip(RoundedCornerShape(6.dp))
      .clickable { onClick() }
      .padding(vertical = 4.dp, horizontal = 2.dp)
      .testTag(tag),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box(contentAlignment = Alignment.Center) {
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFF0B1222).copy(alpha = 0.62f),
        border = BorderStroke(0.8.dp, accent.copy(alpha = 0.48f)),
        modifier = Modifier.size(40.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(23.dp))
        }
      }
      if (badge != null) {
        Box(
          modifier = Modifier
            .align(Alignment.BottomEnd)
            .offset(x = 4.dp, y = 3.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(EmeraldAccent)
            .padding(horizontal = 3.dp, vertical = 1.dp),
        ) {
          Text(badge, fontSize = 7.sp, fontWeight = FontWeight.Bold, color = Color.Black)
        }
      }
    }
    Spacer(Modifier.height(3.dp))
    Text(
      text = label,
      fontSize = 10.5.sp,
      lineHeight = 12.sp,
      fontWeight = FontWeight.Medium,
      color = Color.White,
      maxLines = 2,
      overflow = TextOverflow.Ellipsis,
      textAlign = TextAlign.Center,
      style = MaterialTheme.typography.labelSmall.copy(
        shadow = Shadow(color = Color.Black.copy(alpha = 0.9f), offset = Offset(0f, 1.2f), blurRadius = 3.5f),
      ),
    )
  }
}

@Suppress("UNUSED")
private val _unusedImport = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
