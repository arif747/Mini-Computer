package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.InstalledExeEntity
import com.example.data.local.TinyPcDatabase
import com.example.data.local.VirtualNodeEntity
import com.example.data.model.DesktopAppId
import com.example.data.model.DesktopSettings
import com.example.data.model.DesktopWindow
import com.example.data.model.SystemTelemetry
import com.example.data.model.TerminalLine
import com.example.data.model.TerminalLineType
import com.example.data.model.WallpaperOption
import com.example.data.model.WindowMode
import com.example.data.repository.ImportedExeDraft
import com.example.data.repository.TinyPcRepository
import com.example.domain.GitHubReleaseAsset
import com.example.domain.LaunchSpec
import com.example.domain.RuntimeComponent
import com.example.domain.RuntimeManager
import com.example.domain.RuntimeOverview
import com.example.domain.ShellInterpreter
import com.example.domain.SystemTelemetryProvider
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DesktopUiState(
  val isBooting: Boolean = true,
  val bootProgress: Float = 0.2f,
  val bootMessage: String = "Memulai TinyPC Windows Environment...",
  val currentWorkspace: Int = 0,
  val windows: List<DesktopWindow> = emptyList(),
  val startMenuOpen: Boolean = false,
  val startMenuQuery: String = "",
  val searchOpen: Boolean = false,
  val taskViewOpen: Boolean = false,
  val volumePopupOpen: Boolean = false,
  val actionCenterOpen: Boolean = false,
  val toastMessage: String? = null,
  val currentTime: String = "",
  val currentDate: String = "",
  val cursorXFraction: Float = 0.50f,
  val cursorYFraction: Float = 0.50f,
  val terminalLines: List<TerminalLine> = emptyList(),
  val terminalCwd: String = "/C/Users/User",
  val fileManagerPath: String = "/C",
  val activeEditorFilePath: String? = null,
  val browserPendingUrl: String? = null,
  val browserPendingHtml: Pair<String, String>? = null,
  val pendingExeDraft: ImportedExeDraft? = null,
  val isImportingExe: Boolean = false,
  val runtimeOverview: RuntimeOverview? = null,
  val runtimeBusy: Boolean = false,
  val runtimeStatusText: String? = null,
  val runtimeDownloadProgress: Float = 0f,
  val releaseAssetsComponent: RuntimeComponent? = null,
  val releaseAssetsLoading: Boolean = false,
  val releaseAssets: List<GitHubReleaseAsset> = emptyList(),
  val installerTabIndex: Int = 0,
  val notifications: List<String> = listOf(
    "Prefix C:\\ siap digunakan. Gunakan 'Pasang EXE' untuk mengimpor file .exe asli.",
  ),
  val telemetry: SystemTelemetry = SystemTelemetry(),
) {
  val activeWindowId: String?
    get() = windows
      .filter { it.workspace == currentWorkspace && it.mode != WindowMode.MINIMIZED }
      .maxByOrNull { it.zIndex }
      ?.instanceId
}

class DesktopViewModel(application: Application) : AndroidViewModel(application) {
  private val db = TinyPcDatabase.getInstance(application)
  val repository = TinyPcRepository(
    context = application,
    nodeDao = db.virtualNodeDao(),
    exeDao = db.installedExeDao(),
    historyDao = db.terminalHistoryDao(),
    settingDao = db.desktopSettingDao(),
  )
  private val telemetryProvider = SystemTelemetryProvider(application)
  val runtimeManager = RuntimeManager(application)
  private val shell = ShellInterpreter(repository)
  private val lineIdGen = AtomicLong(1L)
  private var nextZIndex = 10
  private var windowCounter = 0

  val allNodes: StateFlow<List<VirtualNodeEntity>> = repository.allNodes
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val notesFiles: StateFlow<List<VirtualNodeEntity>> = repository.notesFiles
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val installedExes: StateFlow<List<InstalledExeEntity>> = repository.installedExes
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val settings: StateFlow<DesktopSettings> = repository.settings
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DesktopSettings())

  val terminalHistory: StateFlow<List<String>> = repository.terminalHistory
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  private val _uiState = MutableStateFlow(DesktopUiState())
  val uiState: StateFlow<DesktopUiState> = _uiState.asStateFlow()

  init {
    runBootSequence()
    refreshRuntimeOverview()
    extractBundledRuntimeOnStartup()
    startTelemetryLoop()
    appendWelcomeTerminalLines()
  }

  private fun extractBundledRuntimeOnStartup() {
    viewModelScope.launch {
      val res = runtimeManager.extractBundledAssetsIfPresent { msg ->
        _uiState.update { it.copy(runtimeBusy = true, runtimeStatusText = msg) }
      }
      val count = res.getOrDefault(0)
      if (count > 0) {
        refreshRuntimeOverview()
        _uiState.update {
          it.copy(
            runtimeBusy = false,
            runtimeStatusText = "$count paket runtime bawaan APK siap digunakan!",
          )
        }
        showToast("$count paket Wine/runtime bawaan APK diekstrak")
      } else {
        _uiState.update { if (it.runtimeBusy) it.copy(runtimeBusy = false) else it }
      }
    }
  }

  private fun runBootSequence() {
    viewModelScope.launch {
      _uiState.update { it.copy(isBooting = true, bootProgress = 0.25f, bootMessage = "Menyiapkan drive virtual C:\\ ...") }
      repository.ensureSeeded()
      updateClock()
      val snap = telemetryProvider.readTelemetry()
      _uiState.update { it.copy(bootProgress = 0.65f, bootMessage = "Memuat explorer.exe & layanan Wine...", telemetry = snap) }
      delay(280)
      _uiState.update { it.copy(bootProgress = 1f, bootMessage = "Selamat datang") }
      delay(220)
      _uiState.update { it.copy(isBooting = false) }
    }
  }

  fun rebootDesktop() {
    _uiState.update {
      it.copy(
        windows = emptyList(),
        startMenuOpen = false,
        taskViewOpen = false,
        actionCenterOpen = false,
        volumePopupOpen = false,
      )
    }
    runBootSequence()
  }

  private fun startTelemetryLoop() {
    viewModelScope.launch {
      while (true) {
        updateClock()
        val snap = telemetryProvider.readTelemetry()
        _uiState.update { it.copy(telemetry = snap) }
        delay(2000)
      }
    }
  }

  private fun updateClock() {
    val now = Date()
    val timeFmt = SimpleDateFormat("h:mm a", Locale.US)
    val dateFmt = SimpleDateFormat("dd/MM/yyyy", Locale.US)
    _uiState.update { it.copy(currentTime = timeFmt.format(now), currentDate = dateFmt.format(now)) }
  }

  private fun appendWelcomeTerminalLines() {
    _uiState.update { state ->
      state.copy(
        terminalLines = listOf(
          TerminalLine(lineIdGen.getAndIncrement(), "TinyPC Windows Emulator [Version 10.0.22631 • Wine Prefix]", TerminalLineType.INFO),
          TerminalLine(lineIdGen.getAndIncrement(), "Ketik 'help' untuk daftar perintah, atau 'wine list' untuk aplikasi .exe.", TerminalLineType.OUTPUT),
          TerminalLine(lineIdGen.getAndIncrement(), "", TerminalLineType.OUTPUT),
        )
      )
    }
  }

  fun showToast(message: String) {
    _uiState.update {
      it.copy(
        toastMessage = message,
        notifications = (listOf(message) + it.notifications).distinct().take(8),
      )
    }
    viewModelScope.launch {
      delay(2600)
      _uiState.update { if (it.toastMessage == message) it.copy(toastMessage = null) else it }
    }
  }

  fun closeAllPopups() {
    _uiState.update {
      it.copy(
        startMenuOpen = false,
        searchOpen = false,
        taskViewOpen = false,
        volumePopupOpen = false,
        actionCenterOpen = false,
      )
    }
  }

  fun toggleStartMenu(open: Boolean? = null) {
    _uiState.update {
      val next = open ?: !it.startMenuOpen
      it.copy(
        startMenuOpen = next,
        searchOpen = false,
        taskViewOpen = false,
        volumePopupOpen = false,
        actionCenterOpen = false,
        startMenuQuery = if (!next) "" else it.startMenuQuery,
      )
    }
  }

  fun toggleSearch() {
    _uiState.update {
      val next = !it.startMenuOpen || !it.searchOpen
      it.copy(
        startMenuOpen = next,
        searchOpen = next,
        taskViewOpen = false,
        volumePopupOpen = false,
        actionCenterOpen = false,
      )
    }
  }

  fun toggleTaskView() {
    _uiState.update {
      it.copy(
        taskViewOpen = !it.taskViewOpen,
        startMenuOpen = false,
        volumePopupOpen = false,
        actionCenterOpen = false,
      )
    }
  }

  fun toggleVolumePopup() {
    _uiState.update {
      it.copy(
        volumePopupOpen = !it.volumePopupOpen,
        startMenuOpen = false,
        taskViewOpen = false,
        actionCenterOpen = false,
      )
    }
  }

  fun toggleActionCenter() {
    _uiState.update {
      it.copy(
        actionCenterOpen = !it.actionCenterOpen,
        startMenuOpen = false,
        taskViewOpen = false,
        volumePopupOpen = false,
      )
    }
  }

  fun updateStartMenuQuery(query: String) {
    _uiState.update { it.copy(startMenuQuery = query) }
  }

  fun switchWorkspace(workspace: Int) {
    _uiState.update {
      it.copy(currentWorkspace = workspace.coerceIn(0, 1), taskViewOpen = false, startMenuOpen = false)
    }
  }

  fun openApp(
    appId: DesktopAppId,
    targetFilePath: String? = null,
    targetUrl: String? = null,
    targetExeId: Long? = null,
    customTitle: String? = null,
    customAccent: Color? = null,
    runCommand: String? = null,
  ) {
    val cfg = settings.value
    if (appId == DesktopAppId.HOME) {
      _uiState.update { it.copy(fileManagerPath = "/C/Users/User") }
      openApp(DesktopAppId.FILE_SYSTEM, customTitle = "Home (C:\\Users\\User)")
      return
    }
    if (appId == DesktopAppId.FILE_SYSTEM && customTitle == null) {
      _uiState.update { it.copy(fileManagerPath = "/C") }
    }

    val existing = if (appId == DesktopAppId.EXE_RUNNER && targetExeId != null) {
      _uiState.value.windows.find { it.appId == DesktopAppId.EXE_RUNNER && it.targetExeId == targetExeId }
    } else {
      _uiState.value.windows.find { it.appId == appId }
    }

    if (existing != null) {
      nextZIndex += 1
      _uiState.update { state ->
        state.copy(
          startMenuOpen = false,
          taskViewOpen = false,
          activeEditorFilePath = if (appId == DesktopAppId.CODE && targetFilePath != null) targetFilePath else state.activeEditorFilePath,
          browserPendingUrl = if (appId == DesktopAppId.CHROMIUM && targetUrl != null) targetUrl else state.browserPendingUrl,
          windows = state.windows.map { w ->
            if (w.instanceId == existing.instanceId) {
              w.copy(
                title = customTitle ?: w.title,
                mode = if (w.mode == WindowMode.MINIMIZED) {
                  if (cfg.autoMaximize) WindowMode.MAXIMIZED else WindowMode.NORMAL
                } else w.mode,
                zIndex = nextZIndex,
                workspace = state.currentWorkspace,
              )
            } else w
          },
        )
      }
      if (runCommand != null && appId == DesktopAppId.TERMINAL) executeTerminalCommand(runCommand)
      return
    }

    windowCounter += 1
    nextZIndex += 1
    val stagger = ((windowCounter - 1) % 5) * 18f
    val win = DesktopWindow(
      instanceId = "${appId.id}_$windowCounter",
      appId = appId,
      title = customTitle ?: appId.title,
      mode = if (cfg.autoMaximize) WindowMode.MAXIMIZED else WindowMode.NORMAL,
      workspace = _uiState.value.currentWorkspace,
      zIndex = nextZIndex,
      offsetX = 108f + stagger,
      offsetY = 12f + stagger * 0.7f,
      targetFilePath = targetFilePath,
      targetUrl = targetUrl,
      targetExeId = targetExeId,
      customAccent = customAccent,
    )
    _uiState.update { state ->
      state.copy(
        startMenuOpen = false,
        taskViewOpen = false,
        activeEditorFilePath = if (appId == DesktopAppId.CODE && targetFilePath != null) targetFilePath else state.activeEditorFilePath,
        browserPendingUrl = if (appId == DesktopAppId.CHROMIUM && targetUrl != null) targetUrl else state.browserPendingUrl,
        windows = state.windows + win,
      )
    }
    if (runCommand != null && appId == DesktopAppId.TERMINAL) executeTerminalCommand(runCommand)
  }

  fun openExeApp(exe: InstalledExeEntity) {
    val parsedColor = try {
      Color(android.graphics.Color.parseColor(exe.accentColorHex))
    } catch (_: Exception) {
      Color(0xFF34D399)
    }
    openApp(
      appId = DesktopAppId.EXE_RUNNER,
      targetExeId = exe.id,
      customTitle = "${exe.displayName} (${exe.fileName})",
      customAccent = parsedColor,
    )
  }

  fun openFileFromExplorer(node: VirtualNodeEntity) {
    if (node.isDirectory) {
      _uiState.update { it.copy(fileManagerPath = node.path) }
      return
    }
    if (node.linkedExeId != null) {
      val exe = installedExes.value.find { it.id == node.linkedExeId }
      if (exe != null) {
        openExeApp(exe)
        return
      }
    }
    when {
      node.name.endsWith(".html", true) || node.name.endsWith(".htm", true) -> {
        _uiState.update { it.copy(browserPendingHtml = node.path to node.content, browserPendingUrl = null) }
        openApp(DesktopAppId.CHROMIUM)
      }
      node.name.endsWith(".pdf", true) || node.name.endsWith(".md", true) -> {
        openApp(DesktopAppId.PDF_CRAFT, targetFilePath = node.path)
      }
      else -> {
        _uiState.update { it.copy(activeEditorFilePath = node.path) }
        openApp(DesktopAppId.CODE, targetFilePath = node.path)
      }
    }
  }

  fun runScriptInTerminal(path: String) {
    val cmd = if (path.endsWith(".py", true)) "python \"$path\"" else "bat \"$path\""
    openApp(DesktopAppId.TERMINAL, runCommand = cmd)
  }

  fun previewHtmlInBrowser(path: String, html: String) {
    _uiState.update { it.copy(browserPendingHtml = path to html, browserPendingUrl = null) }
    openApp(DesktopAppId.CHROMIUM)
  }

  fun clearPendingBrowserHtml() = _uiState.update { it.copy(browserPendingHtml = null) }
  fun clearPendingBrowserUrl() = _uiState.update { it.copy(browserPendingUrl = null) }

  // --- EXE Import & Setup Wizard ---
  fun onExeFilePicked(uri: Uri) {
    viewModelScope.launch {
      _uiState.update { it.copy(isImportingExe = true) }
      val res = repository.importExeFromUri(uri)
      _uiState.update { it.copy(isImportingExe = false) }
      if (res.isSuccess) {
        _uiState.update { it.copy(pendingExeDraft = res.getOrThrow()) }
        openApp(DesktopAppId.EXE_INSTALLER)
        showToast("PE header terbaca: ${res.getOrThrow().fileName}")
      } else {
        showToast("Gagal membaca berkas: ${res.exceptionOrNull()?.message}")
      }
    }
  }

  fun cancelExeDraft() {
    _uiState.update { it.copy(pendingExeDraft = null) }
  }

  fun completeExeInstall(
    draft: ImportedExeDraft,
    displayName: String,
    folderName: String,
    createDesktopShortcut: Boolean,
    wineArch: String,
    windowsVersion: String,
    renderer: String,
    launchArgs: String,
  ) {
    viewModelScope.launch {
      val res = repository.installExeDraft(
        draft = draft,
        customDisplayName = displayName,
        installFolderName = folderName,
        createDesktopShortcut = createDesktopShortcut,
        wineArch = wineArch,
        windowsVersion = windowsVersion,
        renderer = renderer,
        launchArgs = launchArgs,
      )
      _uiState.update { it.copy(pendingExeDraft = null) }
      if (res.isSuccess) {
        val saved = res.getOrThrow()
        showToast("${saved.displayName} terpasang di C:\\Program Files\\")
        openExeApp(saved)
      } else {
        showToast("Gagal memasang: ${res.exceptionOrNull()?.message}")
      }
    }
  }

  fun updateExeSettings(exe: InstalledExeEntity) {
    viewModelScope.launch {
      repository.updateExeConfig(exe)
      showToast("Konfigurasi Wine untuk ${exe.displayName} disimpan")
    }
  }

  fun uninstallExe(exe: InstalledExeEntity) {
    viewModelScope.launch {
      _uiState.value.windows
        .filter { it.appId == DesktopAppId.EXE_RUNNER && it.targetExeId == exe.id }
        .forEach { closeWindow(it.instanceId) }
      repository.uninstallExe(exe)
      showToast("${exe.displayName} dihapus dari C:\\Program Files")
    }
  }

  // --- Window Management ---
  fun focusWindow(instanceId: String) {
    nextZIndex += 1
    _uiState.update { state ->
      state.copy(
        startMenuOpen = false,
        taskViewOpen = false,
        windows = state.windows.map { w ->
          if (w.instanceId == instanceId) {
            w.copy(mode = if (w.mode == WindowMode.MINIMIZED) WindowMode.NORMAL else w.mode, zIndex = nextZIndex)
          } else w
        },
      )
    }
  }

  fun minimizeWindow(instanceId: String) {
    _uiState.update { state ->
      state.copy(windows = state.windows.map { w -> if (w.instanceId == instanceId) w.copy(mode = WindowMode.MINIMIZED) else w })
    }
  }

  fun toggleMaximizeWindow(instanceId: String) {
    nextZIndex += 1
    _uiState.update { state ->
      state.copy(
        windows = state.windows.map { w ->
          if (w.instanceId == instanceId) {
            w.copy(mode = if (w.mode == WindowMode.MAXIMIZED) WindowMode.NORMAL else WindowMode.MAXIMIZED, zIndex = nextZIndex)
          } else w
        }
      )
    }
  }

  fun closeWindow(instanceId: String) {
    _uiState.update { state -> state.copy(windows = state.windows.filterNot { it.instanceId == instanceId }) }
  }

  fun minimizeAllWindows() {
    _uiState.update { state ->
      state.copy(
        startMenuOpen = false,
        taskViewOpen = false,
        windows = state.windows.map { w -> if (w.workspace == state.currentWorkspace) w.copy(mode = WindowMode.MINIMIZED) else w },
      )
    }
  }

  fun dragWindow(instanceId: String, dx: Float, dy: Float) {
    _uiState.update { state ->
      state.copy(
        windows = state.windows.map { w ->
          if (w.instanceId == instanceId && w.mode == WindowMode.NORMAL) {
            w.copy(
              offsetX = (w.offsetX + dx * 0.45f).coerceIn(-80f, 700f),
              offsetY = (w.offsetY + dy * 0.45f).coerceIn(0f, 340f),
            )
          } else w
        }
      )
    }
  }

  fun moveCursor(dxFrac: Float, dyFrac: Float) {
    _uiState.update {
      it.copy(
        cursorXFraction = (it.cursorXFraction + dxFrac).coerceIn(0.01f, 0.98f),
        cursorYFraction = (it.cursorYFraction + dyFrac).coerceIn(0.01f, 0.94f),
      )
    }
  }

  fun handleBackPress(): Boolean {
    val s = _uiState.value
    if (s.startMenuOpen || s.taskViewOpen || s.volumePopupOpen || s.actionCenterOpen) {
      closeAllPopups()
      return true
    }
    val top = s.windows.filter { it.workspace == s.currentWorkspace && it.mode != WindowMode.MINIMIZED }
      .maxByOrNull { it.zIndex }
    if (top != null) {
      minimizeWindow(top.instanceId)
      return true
    }
    return false
  }

  // --- Terminal ---
  fun executeTerminalCommand(rawCommand: String) {
    val cmd = rawCommand.trim()
    val prompt = "${TinyPcRepository.toWindowsPath(_uiState.value.terminalCwd)}> $cmd"
    _uiState.update {
      it.copy(terminalLines = it.terminalLines + TerminalLine(lineIdGen.getAndIncrement(), prompt, TerminalLineType.COMMAND))
    }
    if (cmd.isEmpty()) return

    viewModelScope.launch {
      repository.recordTerminalCommand(cmd)
      val res = shell.execute(
        rawInput = cmd,
        cwd = _uiState.value.terminalCwd,
        settings = settings.value,
        telemetry = _uiState.value.telemetry,
        installedExes = installedExes.value,
        openWindowTitles = _uiState.value.windows.map { it.title },
      )
      _uiState.update { s ->
        val base = if (res.clearScreen) emptyList() else s.terminalLines
        val added = res.lines.map { (text, type) -> TerminalLine(lineIdGen.getAndIncrement(), text, type) }
        s.copy(
          terminalLines = (base + added).takeLast(250),
          terminalCwd = res.newCwd ?: s.terminalCwd,
        )
      }
      if (res.openExeId != null) {
        installedExes.value.find { it.id == res.openExeId }?.let { openExeApp(it) }
      } else if (res.openApp != null) {
        openApp(res.openApp, targetFilePath = res.openFilePath)
      }
      if (res.requestExit) {
        _uiState.value.windows.find { it.appId == DesktopAppId.TERMINAL }?.let { closeWindow(it.instanceId) }
      }
    }
  }

  fun clearTerminal() = _uiState.update { it.copy(terminalLines = emptyList()) }

  // --- File Manager ---
  fun navigateFileManager(path: String) = _uiState.update { it.copy(fileManagerPath = TinyPcRepository.normalizePath(path)) }
  fun createFolder(parent: String, name: String) {
    viewModelScope.launch {
      val clean = name.trim().replace("/", "").replace("\\", "")
      if (clean.isEmpty()) return@launch
      val res = repository.createDirectory("$parent/$clean")
      showToast(if (res.isSuccess) "Folder '$clean' dibuat" else res.exceptionOrNull()?.message ?: "Gagal")
    }
  }
  fun createFile(parent: String, name: String) {
    viewModelScope.launch {
      val clean = name.trim().replace("/", "").replace("\\", "")
      if (clean.isEmpty()) return@launch
      val res = repository.writeFile("$parent/$clean", "")
      showToast(if (res.isSuccess) "Berkas '$clean' dibuat" else res.exceptionOrNull()?.message ?: "Gagal")
    }
  }
  fun saveFile(path: String, content: String) {
    viewModelScope.launch {
      val res = repository.writeFile(path, content)
      showToast(if (res.isSuccess) "Tersimpan: ${path.substringAfterLast('/')}" else "Gagal menyimpan")
    }
  }
  fun deleteFileNode(path: String) {
    viewModelScope.launch {
      val res = repository.deleteNode(path)
      showToast(if (res.isSuccess) "Dihapus" else res.exceptionOrNull()?.message ?: "Gagal")
    }
  }
  fun renameFileNode(path: String, newName: String) {
    viewModelScope.launch {
      val res = repository.renameNode(path, newName)
      showToast(if (res.isSuccess) "Nama diubah" else res.exceptionOrNull()?.message ?: "Gagal")
    }
  }
  fun toggleNotePin(path: String) {
    viewModelScope.launch { repository.toggleNotePin(path) }
  }
  fun setActiveEditorFile(path: String?) = _uiState.update { it.copy(activeEditorFilePath = path) }

  // --- Settings ---
  fun setWallpaper(option: WallpaperOption) = viewModelScope.launch { repository.saveSetting(TinyPcRepository.KEY_WALLPAPER, option.id) }
  fun setWindowsVersion(ver: String) = viewModelScope.launch { repository.saveSetting(TinyPcRepository.KEY_WIN_VERSION, ver) }
  fun setWineArch(arch: String) = viewModelScope.launch { repository.saveSetting(TinyPcRepository.KEY_WINE_ARCH, arch) }
  fun setRenderer(renderer: String) = viewModelScope.launch { repository.saveSetting(TinyPcRepository.KEY_RENDERER, renderer) }
  fun setVirtualResolution(res: String) = viewModelScope.launch { repository.saveSetting(TinyPcRepository.KEY_RESOLUTION, res) }
  fun setVirtualCursor(enabled: Boolean) = viewModelScope.launch { repository.saveSetting(TinyPcRepository.KEY_VIRTUAL_CURSOR, enabled.toString()) }
  fun setAutoMaximize(enabled: Boolean) = viewModelScope.launch { repository.saveSetting(TinyPcRepository.KEY_AUTO_MAXIMIZE, enabled.toString()) }
  fun setVolume(vol: Int) = viewModelScope.launch { repository.saveSetting(TinyPcRepository.KEY_VOLUME, vol.coerceIn(0, 100).toString()) }
  fun setMuted(muted: Boolean) = viewModelScope.launch { repository.saveSetting(TinyPcRepository.KEY_MUTED, muted.toString()) }
  fun setTranslatorEngine(engine: String) = viewModelScope.launch { repository.saveSetting(TinyPcRepository.KEY_TRANSLATOR, engine) }
  fun setDynarecPreset(preset: String) = viewModelScope.launch { repository.saveSetting(TinyPcRepository.KEY_DYNAREC_PRESET, preset) }
  fun setDxvkHud(enabled: Boolean) = viewModelScope.launch { repository.saveSetting(TinyPcRepository.KEY_DXVK_HUD, enabled.toString()) }

  // --- Native Wine + Box64/FEX Runtime Manager ---
  fun setInstallerTab(index: Int) = _uiState.update { it.copy(installerTabIndex = index) }

  fun openRuntimeManagerTab() {
    refreshRuntimeOverview()
    _uiState.update { it.copy(installerTabIndex = 1) }
    openApp(DesktopAppId.EXE_INSTALLER)
  }

  fun refreshRuntimeOverview() {
    val overview = runtimeManager.inspectOverview()
    _uiState.update { it.copy(runtimeOverview = overview) }
  }

  fun importRuntimeArchive(uri: Uri, component: RuntimeComponent) {
    viewModelScope.launch {
      _uiState.update { it.copy(runtimeBusy = true, runtimeDownloadProgress = 0f, runtimeStatusText = "Mempersiapkan ${component.displayName}...") }
      val res = runtimeManager.importRuntimeArchive(uri, component) { msg ->
        _uiState.update { it.copy(runtimeStatusText = msg) }
      }
      refreshRuntimeOverview()
      val message = res.getOrElse { "Gagal impor: ${it.message}" }
      _uiState.update { it.copy(runtimeBusy = false, runtimeDownloadProgress = 0f, runtimeStatusText = message) }
      showToast(message)
    }
  }

  fun downloadRuntimeFromUrl(component: RuntimeComponent, url: String) {
    viewModelScope.launch {
      _uiState.update { it.copy(runtimeBusy = true, runtimeDownloadProgress = 0f, runtimeStatusText = "Menghubungkan...") }
      val res = runtimeManager.downloadRuntimeFromUrl(url, component) { msg, frac ->
        _uiState.update { it.copy(runtimeStatusText = msg, runtimeDownloadProgress = frac) }
      }
      refreshRuntimeOverview()
      val message = res.getOrElse { "Gagal unduh: ${it.message}" }
      _uiState.update { it.copy(runtimeBusy = false, runtimeDownloadProgress = 0f, runtimeStatusText = message) }
      showToast(message)
    }
  }

  fun fetchRuntimeReleaseAssets(component: RuntimeComponent) {
    viewModelScope.launch {
      _uiState.update {
        it.copy(
          releaseAssetsComponent = component,
          releaseAssetsLoading = true,
          releaseAssets = emptyList(),
          runtimeStatusText = "Memuat daftar rilis ${component.displayName} dari GitHub...",
        )
      }
      val res = runtimeManager.fetchReleaseAssets(component)
      if (res.isSuccess) {
        val list = res.getOrThrow()
        _uiState.update {
          it.copy(
            releaseAssetsLoading = false,
            releaseAssets = list,
            runtimeStatusText = if (list.isEmpty()) "Tidak ada aset arsip yang cocok ditemukan." else "${list.size} file rilis ${component.displayName} ditemukan.",
          )
        }
      } else {
        val msg = "Gagal memuat rilis GitHub: ${res.exceptionOrNull()?.message}"
        _uiState.update {
          it.copy(
            releaseAssetsLoading = false,
            releaseAssets = emptyList(),
            runtimeStatusText = msg,
          )
        }
        showToast(msg)
      }
    }
  }

  fun dismissReleaseAssets() {
    _uiState.update {
      it.copy(releaseAssetsComponent = null, releaseAssetsLoading = false, releaseAssets = emptyList())
    }
  }

  fun removeRuntimeComponent(component: RuntimeComponent) {
    viewModelScope.launch {
      runtimeManager.removeComponent(component)
      refreshRuntimeOverview()
      showToast("${component.displayName} dihapus dari runtime/")
    }
  }

  fun buildExeLaunchSpec(exe: InstalledExeEntity): LaunchSpec =
    runtimeManager.buildLaunchSpec(exe, settings.value)

  fun launchExeWithRuntime(spec: LaunchSpec, onLog: (String) -> Unit, onFinished: (Result<Int>) -> Unit) {
    val mainHandler = Handler(Looper.getMainLooper())
    viewModelScope.launch {
      val res = runtimeManager.launchExeNative(spec) { line ->
        mainHandler.post { onLog(line) }
      }
      onFinished(res)
    }
  }

  fun exportExeLaunchScript(exe: InstalledExeEntity, spec: LaunchSpec) {
    val safeName = exe.displayName.lowercase(Locale.US).replace(Regex("[^a-z0-9_]"), "_")
    val path = "/C/Users/User/Scripts/run_${safeName}.sh"
    saveFile(path, spec.shellScript)
  }
  fun setIdentity(username: String, hostname: String) {
    viewModelScope.launch {
      if (username.isNotBlank()) repository.saveSetting(TinyPcRepository.KEY_USERNAME, username.trim())
      if (hostname.isNotBlank()) repository.saveSetting(TinyPcRepository.KEY_HOSTNAME, hostname.trim().uppercase())
      showToast("Nama PC & pengguna diperbarui")
    }
  }
  fun resetContainer() {
    viewModelScope.launch {
      _uiState.update { it.copy(windows = emptyList(), pendingExeDraft = null, terminalCwd = "/C/Users/User", fileManagerPath = "/C") }
      repository.resetContainer()
      appendWelcomeTerminalLines()
      showToast("Prefix C:\\ diatur ulang ke bawaan")
    }
  }
}
