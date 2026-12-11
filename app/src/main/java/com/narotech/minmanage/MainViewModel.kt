package com.narotech.minmanage

import android.app.Application
import android.os.Environment
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.narotech.minmanage.archive.ArchiveEngine
import com.narotech.minmanage.archive.ArchiveEntryItem
import com.narotech.minmanage.archive.ArchiveFormat
import com.narotech.minmanage.archive.ArchiveProgress
import com.narotech.minmanage.archive.ArchiveResult
import com.narotech.minmanage.archive.ArchiveTaskController
import com.narotech.minmanage.archive.CompressionLevel
import com.narotech.minmanage.data.db.FavoriteEntity
import com.narotech.minmanage.data.db.MinManageDatabase
import com.narotech.minmanage.data.db.RecentFileEntity
import com.narotech.minmanage.data.db.RecycleBinEntity
import com.narotech.minmanage.data.settings.AppSettings
import com.narotech.minmanage.data.settings.ConflictPolicy
import com.narotech.minmanage.data.settings.SettingsRepository
import com.narotech.minmanage.data.settings.SortField
import com.narotech.minmanage.data.settings.SortOrder
import com.narotech.minmanage.filesystem.CategorySummary
import com.narotech.minmanage.filesystem.FileEntry
import com.narotech.minmanage.filesystem.FileOperations
import com.narotech.minmanage.filesystem.StorageHelper
import com.narotech.minmanage.filesystem.StorageVolumeInfo
import com.narotech.minmanage.permissions.PermissionManager
import com.narotech.minmanage.permissions.PermissionSnapshot
import com.narotech.minmanage.tools.ApkFileInfo
import com.narotech.minmanage.tools.DuplicateGroup
import com.narotech.minmanage.tools.ToolsEngine
import com.narotech.minmanage.ui.components.FileCategory
import com.narotech.minmanage.ui.theme.AccentPreset
import com.narotech.minmanage.ui.theme.ThemeMode
import com.narotech.minmanage.updater.ApkVerifyResult
import com.narotech.minmanage.updater.ReleaseInfo
import com.narotech.minmanage.updater.UpdateCheckResult
import com.narotech.minmanage.updater.UpdateCheckWorker
import com.narotech.minmanage.updater.UpdateManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class ClipboardMode { COPY, CUT }

data class ClipboardState(
    val files: List<File>,
    val mode: ClipboardMode
)

data class ArchiveBrowserState(
    val archiveFile: File,
    val currentInnerDir: String = "",
    val allEntries: List<ArchiveEntryItem> = emptyList(),
    val visibleEntries: List<ArchiveEntryItem> = emptyList(),
    val selectedPaths: Set<String> = emptySet(),
    val password: String? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
    val needsPassword: Boolean = false
)

data class CategoryBrowserState(
    val isOpen: Boolean = false,
    val category: FileCategory? = null,
    val items: List<FileEntry> = emptyList(),
    val isLoading: Boolean = false
)

data class UpdateUiState(
    val availableRelease: ReleaseInfo? = null,
    val isChecking: Boolean = false,
    val statusMessage: String? = null,
    val isDownloading: Boolean = false,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val verifiedApk: File? = null,
    val error: String? = null,
    val showDialog: Boolean = false
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val context = application.applicationContext
    val settingsRepo = SettingsRepository(context)
    private val db = MinManageDatabase.getInstance(context)

    val settings: StateFlow<AppSettings> = settingsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val favorites: StateFlow<List<FavoriteEntity>> = db.favoriteDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentFiles: StateFlow<List<RecentFileEntity>> = db.recentFileDao().observeRecent()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recycleBin: StateFlow<List<RecycleBinEntity>> = db.recycleBinDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _permissions = MutableStateFlow(PermissionManager.getSnapshot(context))
    val permissions: StateFlow<PermissionSnapshot> = _permissions.asStateFlow()

    private val _volumes = MutableStateFlow<List<StorageVolumeInfo>>(emptyList())
    val volumes: StateFlow<List<StorageVolumeInfo>> = _volumes.asStateFlow()

    private val _categories = MutableStateFlow(CategorySummary())
    val categories: StateFlow<CategorySummary> = _categories.asStateFlow()

    private val _currentDir = MutableStateFlow(Environment.getExternalStorageDirectory())
    val currentDir: StateFlow<File> = _currentDir.asStateFlow()

    private val _entries = MutableStateFlow<List<FileEntry>>(emptyList())
    val entries: StateFlow<List<FileEntry>> = _entries.asStateFlow()

    private val _selectedPaths = MutableStateFlow<Set<String>>(emptySet())
    val selectedPaths: StateFlow<Set<String>> = _selectedPaths.asStateFlow()

    private val _activeFilter = MutableStateFlow<FileCategory?>(null)
    val activeFilter: StateFlow<FileCategory?> = _activeFilter.asStateFlow()

    private val _clipboard = MutableStateFlow<ClipboardState?>(null)
    val clipboard: StateFlow<ClipboardState?> = _clipboard.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchResults = MutableStateFlow<List<FileEntry>>(emptyList())
    val searchResults: StateFlow<List<FileEntry>> = _searchResults.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    private val _archiveBrowser = MutableStateFlow<ArchiveBrowserState?>(null)
    val archiveBrowser: StateFlow<ArchiveBrowserState?> = _archiveBrowser.asStateFlow()

    private val _archiveProgress = MutableStateFlow<ArchiveProgress?>(null)
    val archiveProgress: StateFlow<ArchiveProgress?> = _archiveProgress.asStateFlow()
    private var activeArchiveController: ArchiveTaskController? = null

    private val _previewFile = MutableStateFlow<File?>(null)
    val previewFile: StateFlow<File?> = _previewFile.asStateFlow()

    private val _previewPlaylist = MutableStateFlow<List<File>>(emptyList())
    val previewPlaylist: StateFlow<List<File>> = _previewPlaylist.asStateFlow()

    private val _categoryBrowser = MutableStateFlow(CategoryBrowserState())
    val categoryBrowser: StateFlow<CategoryBrowserState> = _categoryBrowser.asStateFlow()

    private val _apks = MutableStateFlow<List<ApkFileInfo>>(emptyList())
    val apks: StateFlow<List<ApkFileInfo>> = _apks.asStateFlow()

    private val _largeFiles = MutableStateFlow<List<File>>(emptyList())
    val largeFiles: StateFlow<List<File>> = _largeFiles.asStateFlow()

    private val _duplicates = MutableStateFlow<List<DuplicateGroup>>(emptyList())
    val duplicates: StateFlow<List<DuplicateGroup>> = _duplicates.asStateFlow()

    private val _duplicateScanStatus = MutableStateFlow<String?>(null)
    val duplicateScanStatus: StateFlow<String?> = _duplicateScanStatus.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _updateState = MutableStateFlow(UpdateUiState())
    val updateState: StateFlow<UpdateUiState> = _updateState.asStateFlow()

    init {
        refreshAll()
        checkForUpdatesOnStart()
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun refreshPermissions() {
        _permissions.value = PermissionManager.getSnapshot(context)
    }

    fun refreshAll() {
        refreshPermissions()
        viewModelScope.launch {
            _volumes.value = withContext(Dispatchers.IO) { StorageHelper.getStorageVolumes(context) }
            _categories.value = StorageHelper.queryMediaCategories(context)
            loadDirectory(_currentDir.value)
        }
    }

    fun navigateTo(dir: File) {
        _selectedPaths.value = emptySet()
        _currentDir.value = dir
        loadDirectory(dir)
    }

    fun navigateUp(): Boolean {
        val current = _currentDir.value
        val volumeRoots = _volumes.value.map { it.path }.toSet()
        if (current.absolutePath in volumeRoots) return false
        val parent = current.parentFile ?: return false
        if (!parent.canRead()) return false
        navigateTo(parent)
        return true
    }

    fun loadDirectory(dir: File = _currentDir.value) {
        viewModelScope.launch(Dispatchers.IO) {
            val s = settings.value
            val list = FileOperations.listDirectory(
                dir = dir,
                showHidden = s.showHiddenFiles,
                sortField = s.sortField,
                sortOrder = s.sortOrder,
                filterCategory = _activeFilter.value
            )
            _entries.value = list
        }
    }

    fun setFilter(category: FileCategory?) {
        _activeFilter.value = category
        loadDirectory()
    }

    fun toggleSelection(path: String) {
        val curr = _selectedPaths.value.toMutableSet()
        if (!curr.add(path)) curr.remove(path)
        _selectedPaths.value = curr
    }

    fun selectAll() {
        _selectedPaths.value = _entries.value.map { it.path }.toSet()
    }

    fun clearSelection() {
        _selectedPaths.value = emptySet()
    }

    fun createFolder(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val target = File(_currentDir.value, clean)
            val ok = target.mkdirs()
            showToast(if (ok) "Folder created" else "Could not create folder")
            loadDirectory()
        }
    }

    fun createFile(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val target = File(_currentDir.value, clean)
            val ok = try { target.createNewFile() } catch (_: Exception) { false }
            showToast(if (ok) "File created" else "Could not create file")
            loadDirectory()
        }
    }

    fun renameFile(file: File, newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val target = File(file.parentFile, clean)
            val ok = !target.exists() && file.renameTo(target)
            showToast(if (ok) "Renamed to $clean" else "Rename failed")
            loadDirectory()
        }
    }

    fun copyToClipboard(files: List<File>, mode: ClipboardMode) {
        _clipboard.value = ClipboardState(files, mode)
        clearSelection()
        showToast("${files.size} item(s) ready to ${if (mode == ClipboardMode.COPY) "copy" else "move"}")
    }

    fun pasteClipboard() {
        val clip = _clipboard.value ?: return
        val dest = _currentDir.value
        val policy = settings.value.conflictPolicy
        viewModelScope.launch {
            var okCount = 0
            for (f in clip.files) {
                val ok = if (clip.mode == ClipboardMode.COPY) {
                    FileOperations.copyRecursively(f, dest, policy)
                } else {
                    FileOperations.moveRecursively(f, dest, policy)
                }
                if (ok) okCount++
            }
            _clipboard.value = null
            showToast("Pasted $okCount of ${clip.files.size} item(s)")
            refreshAll()
        }
    }

    fun clearClipboard() {
        _clipboard.value = null
    }

    fun deleteFiles(files: List<File>, moveToTrash: Boolean = true) {
        viewModelScope.launch {
            var okCount = 0
            for (f in files) {
                val ok = if (moveToTrash) {
                    FileOperations.moveToRecycleBin(context, f)
                } else {
                    withContext(Dispatchers.IO) { f.deleteRecursively() }
                }
                if (ok) okCount++
            }
            clearSelection()
            showToast(if (moveToTrash) "Moved $okCount item(s) to Recycle Bin" else "Deleted $okCount item(s)")
            refreshAll()
        }
    }

    fun restoreFromTrash(item: RecycleBinEntity) {
        viewModelScope.launch {
            val ok = FileOperations.restoreFromRecycleBin(context, item)
            showToast(if (ok) "Restored ${item.name}" else "Could not restore ${item.name}")
            refreshAll()
        }
    }

    fun deletePermanentlyFromTrash(item: RecycleBinEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            File(item.trashedPath).deleteRecursively()
            db.recycleBinDao().deleteById(item.id)
            showToast("Permanently deleted ${item.name}")
        }
    }

    fun emptyRecycleBin() {
        viewModelScope.launch(Dispatchers.IO) {
            val items = db.recycleBinDao().getAll()
            items.forEach { File(it.trashedPath).deleteRecursively() }
            db.recycleBinDao().clearAll()
            showToast("Recycle Bin emptied")
        }
    }

    fun toggleFavorite(file: File) {
        viewModelScope.launch(Dispatchers.IO) {
            val dao = db.favoriteDao()
            if (dao.isFavorite(file.absolutePath)) {
                dao.deleteByPath(file.absolutePath)
                showToast("Removed from Favorites")
            } else {
                dao.insert(
                    FavoriteEntity(
                        path = file.absolutePath,
                        name = file.name,
                        isDirectory = file.isDirectory
                    )
                )
                showToast("Added to Favorites")
            }
        }
    }

    fun recordRecent(file: File) {
        if (file.isDirectory) return
        viewModelScope.launch(Dispatchers.IO) {
            db.recentFileDao().upsert(
                RecentFileEntity(
                    path = file.absolutePath,
                    name = file.name,
                    sizeBytes = file.length(),
                    mimeType = FileOperations.getMimeType(file)
                )
            )
        }
    }

    fun openFile(file: File, playlist: List<File> = emptyList()) {
        if (file.isDirectory) {
            navigateTo(file)
            return
        }
        recordRecent(file)
        if (ArchiveEngine.isSupportedArchive(file)) {
            openArchive(file)
            return
        }
        val cat = com.narotech.minmanage.ui.components.classifyFile(file.name, false)
        when (cat) {
            FileCategory.IMAGE, FileCategory.VIDEO, FileCategory.AUDIO, FileCategory.PDF -> {
                _previewPlaylist.value = if (playlist.isNotEmpty()) playlist else _entries.value.map { it.file }
                _previewFile.value = file
            }
            FileCategory.DOCUMENT -> {
                val ext = file.extension.lowercase()
                if (ext in listOf("txt", "md", "log", "json", "xml", "csv", "kt", "java", "py", "js", "html", "css", "lua", "ini", "yaml", "yml")) {
                    _previewPlaylist.value = emptyList()
                    _previewFile.value = file
                } else if (!FileOperations.openWithSystem(context, file)) {
                    showToast("No app found to open ${file.name}")
                }
            }
            FileCategory.APK -> {
                ToolsEngine.installApk(context, file)
            }
            else -> {
                if (!FileOperations.openWithSystem(context, file)) {
                    showToast("No app found to open ${file.name}")
                }
            }
        }
    }

    fun closePreview() {
        _previewFile.value = null
        _previewPlaylist.value = emptyList()
    }

    fun openCategoryBrowser(category: FileCategory?) {
        _categoryBrowser.value = CategoryBrowserState(isOpen = true, category = category, isLoading = true)
        viewModelScope.launch {
            val items = StorageHelper.queryCategoryFiles(context, category)
            _categoryBrowser.value = CategoryBrowserState(
                isOpen = true,
                category = category,
                items = items,
                isLoading = false
            )
        }
    }

    fun closeCategoryBrowser() {
        _categoryBrowser.value = CategoryBrowserState(isOpen = false)
    }

    fun duplicateFile(file: File) {
        viewModelScope.launch(Dispatchers.IO) {
            val parent = file.parentFile ?: return@launch
            val base = file.nameWithoutExtension
            val ext = if (file.extension.isEmpty()) "" else ".${file.extension}"
            var idx = 1
            var target = File(parent, "$base (copy)$ext")
            while (target.exists()) {
                idx++
                target = File(parent, "$base (copy $idx)$ext")
            }
            val ok = try {
                if (file.isDirectory) FileOperations.copyRecursively(file, parent)
                else {
                    file.copyTo(target, overwrite = false)
                    true
                }
            } catch (_: Exception) {
                false
            }
            showToast(if (ok) "Duplicated ${file.name}" else "Duplicate failed")
            loadDirectory()
        }
    }

    fun testArchiveIntegrity(archiveFile: File, password: String? = null) {
        viewModelScope.launch {
            val res = ArchiveEngine.testArchive(archiveFile, password)
            res.fold(
                onSuccess = { count -> showToast("Archive OK: verified $count entries") },
                onFailure = { err -> showToast("Archive check failed: ${err.message}") }
            )
        }
    }

    fun runSearch(query: String, category: FileCategory? = null) {
        _searchQuery.value = query
        if (query.isBlank() && category == null) {
            _searchResults.value = emptyList()
            return
        }
        viewModelScope.launch {
            _isSearching.value = true
            val root = Environment.getExternalStorageDirectory()
            _searchResults.value = FileOperations.searchFiles(
                rootDir = root,
                query = query,
                filterCategory = category,
                showHidden = settings.value.showHiddenFiles
            )
            _isSearching.value = false
        }
    }

    // --- Archive Operations ---

    fun openArchive(archiveFile: File, password: String? = null) {
        viewModelScope.launch {
            _archiveBrowser.value = ArchiveBrowserState(
                archiveFile = archiveFile,
                isLoading = true,
                password = password
            )
            val result = ArchiveEngine.listEntries(archiveFile, password)
            result.fold(
                onSuccess = { entries ->
                    val state = ArchiveBrowserState(
                        archiveFile = archiveFile,
                        currentInnerDir = "",
                        allEntries = entries,
                        password = password,
                        isLoading = false
                    )
                    _archiveBrowser.value = state.copy(
                        visibleEntries = computeVisibleArchiveEntries(entries, "")
                    )
                },
                onFailure = { err ->
                    val needsPwd = err.message?.contains("password", true) == true ||
                        err.message?.contains("encrypted", true) == true
                    _archiveBrowser.value = ArchiveBrowserState(
                        archiveFile = archiveFile,
                        isLoading = false,
                        error = err.message ?: "Unable to read archive",
                        needsPassword = needsPwd
                    )
                }
            )
        }
    }

    fun navigateArchiveInner(dirPath: String) {
        val current = _archiveBrowser.value ?: return
        _archiveBrowser.value = current.copy(
            currentInnerDir = dirPath,
            selectedPaths = emptySet(),
            visibleEntries = computeVisibleArchiveEntries(current.allEntries, dirPath)
        )
    }

    fun navigateArchiveUp(): Boolean {
        val current = _archiveBrowser.value ?: return false
        if (current.currentInnerDir.isEmpty()) return false
        val parent = current.currentInnerDir.substringBeforeLast('/', "")
        val newDir = if (parent == current.currentInnerDir) "" else parent
        navigateArchiveInner(newDir)
        return true
    }

    fun toggleArchiveEntrySelection(entryPath: String) {
        val current = _archiveBrowser.value ?: return
        val next = current.selectedPaths.toMutableSet()
        if (!next.add(entryPath)) next.remove(entryPath)
        _archiveBrowser.value = current.copy(selectedPaths = next)
    }

    fun closeArchiveBrowser() {
        _archiveBrowser.value = null
    }

    fun previewArchiveEntry(entry: ArchiveEntryItem) {
        val state = _archiveBrowser.value ?: return
        if (entry.isDirectory) {
            navigateArchiveInner(entry.entryPath)
            return
        }
        viewModelScope.launch {
            val extracted = ArchiveEngine.extractSingleEntryToCache(
                archiveFile = state.archiveFile,
                entryPath = entry.entryPath,
                cacheDir = context.cacheDir,
                password = state.password
            )
            if (extracted != null) {
                openFile(extracted)
            } else {
                showToast("Could not preview ${entry.name}")
            }
        }
    }

    fun extractArchive(
        archiveFile: File,
        destDir: File,
        selectedPaths: Set<String>? = null,
        password: String? = null
    ) {
        val controller = ArchiveTaskController()
        activeArchiveController = controller
        viewModelScope.launch {
            _archiveProgress.value = ArchiveProgress(title = "Extracting ${archiveFile.name}")
            val result = ArchiveEngine.extract(
                archiveFile = archiveFile,
                destinationDir = destDir,
                selectedEntryPaths = selectedPaths,
                password = password,
                conflictPolicy = settings.value.conflictPolicy,
                controller = controller
            ) { prog ->
                _archiveProgress.value = prog
            }
            _archiveProgress.value = null
            activeArchiveController = null
            when (result) {
                is ArchiveResult.Success -> {
                    showToast("Extracted ${result.fileCount} item(s) to ${destDir.name}")
                    refreshAll()
                }
                is ArchiveResult.Cancelled -> showToast("Extraction cancelled")
                is ArchiveResult.PasswordRequired -> {
                    _archiveBrowser.value = _archiveBrowser.value?.copy(needsPassword = true, error = result.message)
                    showToast("Password required for ${archiveFile.name}")
                }
                is ArchiveResult.Error -> showToast("Error: ${result.message}")
            }
        }
    }

    fun createArchive(
        sources: List<File>,
        outputFile: File,
        format: ArchiveFormat,
        level: CompressionLevel,
        password: String?
    ) {
        val controller = ArchiveTaskController()
        activeArchiveController = controller
        viewModelScope.launch {
            _archiveProgress.value = ArchiveProgress(title = "Creating ${outputFile.name}")
            val result = ArchiveEngine.createArchive(
                sources = sources,
                outputFile = outputFile,
                format = format,
                level = level,
                password = password,
                controller = controller
            ) { prog ->
                _archiveProgress.value = prog
            }
            _archiveProgress.value = null
            activeArchiveController = null
            when (result) {
                is ArchiveResult.Success -> {
                    showToast("Created ${outputFile.name}")
                    clearSelection()
                    refreshAll()
                }
                is ArchiveResult.Cancelled -> showToast("Compression cancelled")
                is ArchiveResult.Error -> showToast("Error: ${result.message}")
                is ArchiveResult.PasswordRequired -> Unit
            }
        }
    }

    fun pauseOrResumeArchiveTask() {
        activeArchiveController?.togglePause()
    }

    fun cancelArchiveTask() {
        activeArchiveController?.cancel()
    }

    private fun computeVisibleArchiveEntries(
        all: List<ArchiveEntryItem>,
        dir: String
    ): List<ArchiveEntryItem> {
        val prefix = if (dir.isEmpty()) "" else "$dir/"
        val seenDirs = mutableSetOf<String>()
        val result = mutableListOf<ArchiveEntryItem>()

        for (item in all) {
            if (!item.entryPath.startsWith(prefix)) continue
            val rest = item.entryPath.removePrefix(prefix)
            if (rest.isEmpty()) continue
            val slashIdx = rest.indexOf('/')
            if (slashIdx >= 0) {
                val subDirName = rest.substring(0, slashIdx)
                val subDirPath = "$prefix$subDirName"
                if (seenDirs.add(subDirPath)) {
                    result.add(
                        ArchiveEntryItem(
                            entryPath = subDirPath,
                            name = subDirName,
                            isDirectory = true,
                            sizeBytes = 0L,
                            compressedSizeBytes = 0L,
                            lastModified = item.lastModified
                        )
                    )
                }
            } else {
                if (item.isDirectory) {
                    if (seenDirs.add(item.entryPath)) result.add(item)
                } else {
                    result.add(item)
                }
            }
        }
        return result.sortedWith(compareBy<ArchiveEntryItem> { !it.isDirectory }.thenBy { it.name.lowercase() })
    }

    // --- Tools ---

    fun scanApks() {
        viewModelScope.launch {
            _apks.value = ToolsEngine.scanApks(context, Environment.getExternalStorageDirectory())
        }
    }

    fun scanLargeFiles() {
        viewModelScope.launch {
            _largeFiles.value = StorageHelper.findLargeFiles(Environment.getExternalStorageDirectory())
        }
    }

    fun scanDuplicates() {
        viewModelScope.launch {
            _duplicateScanStatus.value = "Starting scan..."
            _duplicates.value = ToolsEngine.findDuplicates(Environment.getExternalStorageDirectory()) { status ->
                _duplicateScanStatus.value = status
            }
            _duplicateScanStatus.value = null
        }
    }

    fun encryptToAesZip(sources: List<File>, outputFile: File, password: String) {
        viewModelScope.launch {
            _archiveProgress.value = ArchiveProgress(title = "Encrypting ${outputFile.name}")
            val res = ToolsEngine.encryptFilesToAesZip(sources, outputFile, password) { prog ->
                _archiveProgress.value = prog
            }
            _archiveProgress.value = null
            when (res) {
                is ArchiveResult.Success -> {
                    showToast("Encrypted to ${outputFile.name}")
                    refreshAll()
                }
                is ArchiveResult.Error -> showToast("Encryption failed: ${res.message}")
                else -> Unit
            }
        }
    }

    // --- Settings ---

    fun completeOnboarding() {
        viewModelScope.launch { settingsRepo.setOnboardingCompleted(true) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepo.setThemeMode(mode) }
    }

    fun setAccentPreset(preset: AccentPreset) {
        viewModelScope.launch { settingsRepo.setAccentPreset(preset) }
    }

    fun setCustomAccentHex(hex: Long) {
        viewModelScope.launch { settingsRepo.setCustomAccentHex(hex) }
    }

    fun setGridLayout(isGrid: Boolean) {
        viewModelScope.launch { settingsRepo.setGridLayout(isGrid) }
    }

    fun setShowHiddenFiles(show: Boolean) {
        viewModelScope.launch {
            settingsRepo.setShowHiddenFiles(show)
            loadDirectory()
        }
    }

    fun setConfirmBeforeDelete(confirm: Boolean) {
        viewModelScope.launch { settingsRepo.setConfirmBeforeDelete(confirm) }
    }

    fun setSort(field: SortField, order: SortOrder) {
        viewModelScope.launch {
            settingsRepo.setSort(field, order)
            loadDirectory()
        }
    }

    fun setConflictPolicy(policy: ConflictPolicy) {
        viewModelScope.launch { settingsRepo.setConflictPolicy(policy) }
    }

    fun setBetaUpdatesEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setBetaUpdatesEnabled(enabled) }
    }

    // --- Dynamic GitHub Update System ---

    fun checkForUpdatesOnStart() {
        viewModelScope.launch {
            val s = settingsRepo.settingsFlow.first()
            val cooldownMs = 6L * 60 * 60 * 1000 // 6 hours cooldown on auto-check
            if (System.currentTimeMillis() - s.lastUpdateCheckMs < cooldownMs) return@launch
            checkForUpdates(manual = false)
        }
    }

    fun checkForUpdates(manual: Boolean = true) {
        viewModelScope.launch {
            _updateState.value = _updateState.value.copy(
                isChecking = true,
                error = null,
                statusMessage = if (manual) "Checking GitHub Releases..." else null
            )
            val includeBeta = settings.value.betaUpdatesEnabled
            val result = UpdateManager.checkForUpdates(includeBeta)
            settingsRepo.setLastUpdateCheckMs(System.currentTimeMillis())
            when (result) {
                is UpdateCheckResult.UpdateAvailable -> {
                    val dismissed = settings.value.dismissedReleaseTag == result.release.tagName
                    _updateState.value = _updateState.value.copy(
                        isChecking = false,
                        availableRelease = result.release,
                        statusMessage = "Version ${result.release.versionName} available",
                        showDialog = manual || !dismissed
                    )
                    if (!manual && !dismissed) {
                        UpdateCheckWorker.showUpdateNotification(context, result.release)
                    }
                }
                is UpdateCheckResult.UpToDate -> {
                    _updateState.value = _updateState.value.copy(
                        isChecking = false,
                        availableRelease = null,
                        statusMessage = if (manual) "You are on the latest version (${result.currentVersion})" else null
                    )
                }
                is UpdateCheckResult.Error -> {
                    _updateState.value = _updateState.value.copy(
                        isChecking = false,
                        error = if (manual) result.message else null,
                        statusMessage = null
                    )
                }
            }
        }
    }

    fun openUpdateDialog() {
        _updateState.value = _updateState.value.copy(showDialog = true)
    }

    fun dismissUpdateDialog(rememberDismissal: Boolean = false) {
        val tag = _updateState.value.availableRelease?.tagName.orEmpty()
        _updateState.value = _updateState.value.copy(showDialog = false)
        if (rememberDismissal && tag.isNotEmpty()) {
            viewModelScope.launch { settingsRepo.setDismissedReleaseTag(tag) }
        }
    }

    fun downloadAndVerifyUpdate() {
        val release = _updateState.value.availableRelease ?: return
        viewModelScope.launch {
            _updateState.value = _updateState.value.copy(
                isDownloading = true,
                downloadedBytes = 0L,
                totalBytes = release.apkSizeBytes,
                error = null,
                verifiedApk = null
            )
            val dlResult = UpdateManager.downloadUpdateApk(context, release) { dl, total ->
                _updateState.value = _updateState.value.copy(downloadedBytes = dl, totalBytes = total)
            }
            dlResult.fold(
                onSuccess = { apkFile ->
                    val verify = UpdateManager.verifyDownloadedApk(context, apkFile, release.expectedSha256)
                    when (verify) {
                        is ApkVerifyResult.Valid -> {
                            _updateState.value = _updateState.value.copy(
                                isDownloading = false,
                                verifiedApk = verify.apkFile,
                                statusMessage = "Verified! Ready to install."
                            )
                            UpdateManager.launchInstaller(context, verify.apkFile)
                        }
                        is ApkVerifyResult.Invalid -> {
                            apkFile.delete()
                            _updateState.value = _updateState.value.copy(
                                isDownloading = false,
                                error = verify.reason
                            )
                        }
                    }
                },
                onFailure = { err ->
                    _updateState.value = _updateState.value.copy(
                        isDownloading = false,
                        error = err.message ?: "Download failed"
                    )
                }
            )
        }
    }
}
