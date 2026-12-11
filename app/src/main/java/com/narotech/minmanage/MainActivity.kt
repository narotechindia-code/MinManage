package com.narotech.minmanage

import android.os.Bundle
import android.os.Environment
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.narotech.minmanage.permissions.PermissionManager
import com.narotech.minmanage.ui.components.FileCategory
import com.narotech.minmanage.ui.components.FloatingCircleBottomNavBar
import com.narotech.minmanage.ui.components.NavTabSpec
import com.narotech.minmanage.ui.onboarding.OnboardingScreen
import com.narotech.minmanage.ui.screens.ArchiveBrowserDialog
import com.narotech.minmanage.ui.screens.ArchiveProgressDialog
import com.narotech.minmanage.ui.screens.CategoryBrowserDialog
import com.narotech.minmanage.ui.screens.CleanUpScreen
import com.narotech.minmanage.ui.screens.CreateArchiveDialog
import com.narotech.minmanage.ui.screens.FavoritesDialog
import com.narotech.minmanage.ui.screens.FilesScreen
import com.narotech.minmanage.ui.screens.HomeScreen
import com.narotech.minmanage.ui.screens.MediaViewerDialog
import com.narotech.minmanage.ui.screens.RecentFilesDialog
import com.narotech.minmanage.ui.screens.RecycleBinDialog
import com.narotech.minmanage.ui.screens.SearchDialog
import com.narotech.minmanage.ui.screens.SettingsDialog
import com.narotech.minmanage.ui.screens.StorageScreen
import com.narotech.minmanage.ui.screens.UpdateReleaseDialog
import com.narotech.minmanage.ui.theme.MinManageTheme
import kotlinx.coroutines.launch
import java.io.File

private enum class MainTab(
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("Home", Icons.Rounded.Home, Icons.Outlined.Home),
    FILES("Files", Icons.Rounded.Folder, Icons.Outlined.Folder),
    CLEANUP("CleanUp", Icons.Rounded.CleaningServices, Icons.Outlined.CleaningServices),
    STORAGE("Storage", Icons.Rounded.PieChart, Icons.Outlined.PieChart)
}

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (intent?.getBooleanExtra("open_update_dialog", false) == true) {
            viewModel.openUpdateDialog()
        }

        setContent {
            val settings by viewModel.settings.collectAsState()
            val permissions by viewModel.permissions.collectAsState()
            val hasRequiredPermissions = permissions.allFilesAccess && permissions.mediaAccess
            MinManageTheme(
                themeMode = settings.themeMode,
                accentPreset = settings.accentPreset,
                customAccentHex = settings.customAccentHex
            ) {
                if (!settings.onboardingCompleted || !hasRequiredPermissions) {
                    OnboardingScreen(
                        onFinished = {
                            viewModel.completeOnboarding()
                            viewModel.refreshAll()
                        }
                    )
                } else {
                    MainAppShell(viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
private fun MainAppShell(viewModel: MainViewModel) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val settings by viewModel.settings.collectAsState()
    val permissions by viewModel.permissions.collectAsState()
    val volumes by viewModel.volumes.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val currentDir by viewModel.currentDir.collectAsState()
    val entries by viewModel.entries.collectAsState()
    val selectedPaths by viewModel.selectedPaths.collectAsState()
    val activeFilter by viewModel.activeFilter.collectAsState()
    val clipboard by viewModel.clipboard.collectAsState()
    val favorites by viewModel.favorites.collectAsState()
    val recentFiles by viewModel.recentFiles.collectAsState()
    val recycleBin by viewModel.recycleBin.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val searchResults by viewModel.searchResults.collectAsState()
    val isSearching by viewModel.isSearching.collectAsState()
    val archiveBrowser by viewModel.archiveBrowser.collectAsState()
    val archiveProgress by viewModel.archiveProgress.collectAsState()
    val previewFile by viewModel.previewFile.collectAsState()
    val previewPlaylist by viewModel.previewPlaylist.collectAsState()
    val categoryBrowser by viewModel.categoryBrowser.collectAsState()
    val apks by viewModel.apks.collectAsState()
    val largeFiles by viewModel.largeFiles.collectAsState()
    val duplicates by viewModel.duplicates.collectAsState()
    val duplicateStatus by viewModel.duplicateScanStatus.collectAsState()
    val toastMessage by viewModel.toastMessage.collectAsState()
    val updateState by viewModel.updateState.collectAsState()

    var showSearch by remember { mutableStateOf(false) }
    var searchInitialCat by remember { mutableStateOf<FileCategory?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    var showFavorites by remember { mutableStateOf(false) }
    var showRecent by remember { mutableStateOf(false) }
    var showRecycleBin by remember { mutableStateOf(false) }
    var createArchiveSources by remember { mutableStateOf<List<File>?>(null) }

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { MainTab.entries.size })

    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions()
                viewModel.checkForUpdatesOnStart()
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    LaunchedEffect(toastMessage) {
        toastMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    BackHandler(
        enabled = previewFile != null || archiveBrowser != null ||
            categoryBrowser.isOpen || showSettings || showSearch ||
            showFavorites || showRecent || showRecycleBin ||
            pagerState.currentPage != 0 || selectedPaths.isNotEmpty()
    ) {
        when {
            previewFile != null -> viewModel.closePreview()
            archiveBrowser != null -> {
                if (!viewModel.navigateArchiveUp()) viewModel.closeArchiveBrowser()
            }
            categoryBrowser.isOpen -> viewModel.closeCategoryBrowser()
            showSettings -> showSettings = false
            showSearch -> showSearch = false
            showFavorites -> showFavorites = false
            showRecent -> showRecent = false
            showRecycleBin -> showRecycleBin = false
            selectedPaths.isNotEmpty() -> viewModel.clearSelection()
            pagerState.currentPage == MainTab.FILES.ordinal -> {
                if (!viewModel.navigateUp()) {
                    scope.launch { pagerState.animateScrollToPage(MainTab.HOME.ordinal) }
                }
            }
            else -> scope.launch { pagerState.animateScrollToPage(MainTab.HOME.ordinal) }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            FloatingCircleBottomNavBar(
                tabs = MainTab.entries.map {
                    NavTabSpec(it.title, it.selectedIcon, it.unselectedIcon)
                },
                selectedIndex = pagerState.currentPage,
                onSelect = { idx -> scope.launch { pagerState.animateScrollToPage(idx) } }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 3,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                when (MainTab.entries[page]) {
                    MainTab.HOME -> HomeScreen(
                        volumes = volumes,
                        categories = categories,
                        favoritesCount = favorites.size,
                        recentCount = recentFiles.size,
                        recycleBinCount = recycleBin.size,
                        updateState = updateState,
                        onOpenSearch = {
                            searchInitialCat = null
                            showSearch = true
                        },
                        onOpenSettings = { showSettings = true },
                        onCheckUpdates = { viewModel.checkForUpdates(manual = true) },
                        onUpdateClick = { viewModel.openUpdateDialog() },
                        onDismissUpdateCard = { viewModel.dismissUpdateDialog(rememberDismissal = true) },
                        onOpenStorageTab = { scope.launch { pagerState.animateScrollToPage(MainTab.STORAGE.ordinal) } },
                        onOpenVolume = { vol ->
                            viewModel.navigateTo(File(vol.path))
                            scope.launch { pagerState.animateScrollToPage(MainTab.FILES.ordinal) }
                        },
                        onOpenCategory = { cat ->
                            viewModel.openCategoryBrowser(cat)
                        },
                        onOpenFavorites = { showFavorites = true },
                        onOpenDownloads = {
                            val dl = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                            viewModel.navigateTo(dl)
                            scope.launch { pagerState.animateScrollToPage(MainTab.FILES.ordinal) }
                        },
                        onOpenRecent = { showRecent = true },
                        onOpenRecycleBin = { showRecycleBin = true }
                    )

                    MainTab.FILES -> FilesScreen(
                        currentDir = currentDir,
                        entries = entries,
                        volumes = volumes,
                        settings = settings,
                        selectedPaths = selectedPaths,
                        activeFilter = activeFilter,
                        clipboard = clipboard,
                        onNavigateDir = { viewModel.navigateTo(it) },
                        onNavigateUp = { viewModel.navigateUp() },
                        onOpenFile = { viewModel.openFile(it) },
                        onToggleSelect = { viewModel.toggleSelection(it) },
                        onSelectAll = { viewModel.selectAll() },
                        onClearSelection = { viewModel.clearSelection() },
                        onToggleGrid = { viewModel.setGridLayout(!settings.isGridLayout) },
                        onChangeSort = { field, order -> viewModel.setSort(field, order) },
                        onChangeFilter = { viewModel.setFilter(it) },
                        onToggleHidden = { viewModel.setShowHiddenFiles(!settings.showHiddenFiles) },
                        onCreateFolder = { viewModel.createFolder(it) },
                        onCreateFile = { viewModel.createFile(it) },
                        onRename = { f, name -> viewModel.renameFile(f, name) },
                        onCopy = { files, mode -> viewModel.copyToClipboard(files, mode) },
                        onPaste = { viewModel.pasteClipboard() },
                        onClearClipboard = { viewModel.clearClipboard() },
                        onDelete = { files -> viewModel.deleteFiles(files, moveToTrash = true) },
                        onFavorite = { viewModel.toggleFavorite(it) },
                        onExtractHere = { archive ->
                            viewModel.extractArchive(archive, archive.parentFile ?: currentDir)
                        },
                        onExtractToFolder = { archive ->
                            val folder = File(archive.parentFile ?: currentDir, archive.nameWithoutExtension)
                            viewModel.extractArchive(archive, folder)
                        },
                        onRequestCreateArchive = { files -> createArchiveSources = files },
                        onOpenSearch = {
                            searchInitialCat = null
                            showSearch = true
                        }
                    )

                    MainTab.CLEANUP -> CleanUpScreen(
                        currentEntries = entries,
                        apks = apks,
                        duplicates = duplicates,
                        duplicateStatus = duplicateStatus,
                        recycleBinBytes = recycleBin.sumOf { it.sizeBytes },
                        onOpenStorageTab = {
                            scope.launch { pagerState.animateScrollToPage(MainTab.STORAGE.ordinal) }
                        },
                        onOpenFilesTab = {
                            scope.launch { pagerState.animateScrollToPage(MainTab.FILES.ordinal) }
                        },
                        onOpenRecycleBin = { showRecycleBin = true },
                        onScanApks = { viewModel.scanApks() },
                        onScanDuplicates = { viewModel.scanDuplicates() },
                        onDeleteFiles = { files -> viewModel.deleteFiles(files, moveToTrash = true) },
                        onRefreshDir = { viewModel.loadDirectory() },
                        onShowToast = { viewModel.showToast(it) }
                    )

                    MainTab.STORAGE -> StorageScreen(
                        volumes = volumes,
                        categories = categories,
                        largeFiles = largeFiles,
                        recycleBinBytes = recycleBin.sumOf { it.sizeBytes },
                        onScanLargeFiles = { viewModel.scanLargeFiles() },
                        onOpenFile = { viewModel.openFile(it) },
                        onOpenRecycleBin = { showRecycleBin = true }
                    )
                }
            }

            // Global Persistent Copy/Move Popup until pasted or dismissed
            AnimatedVisibility(
                visible = clipboard != null,
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it }),
                modifier = Modifier.align(androidx.compose.ui.Alignment.BottomCenter)
            ) {
                clipboard?.let { clip ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp)),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 10.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Icon(Icons.Outlined.ContentPaste, null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "${clip.files.size} item(s) to ${if (clip.mode == ClipboardMode.COPY) "copy" else "move"}",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    if (pagerState.currentPage != MainTab.FILES.ordinal) {
                                        scope.launch { pagerState.animateScrollToPage(MainTab.FILES.ordinal) }
                                    } else {
                                        viewModel.pasteClipboard()
                                    }
                                },
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(if (pagerState.currentPage == MainTab.FILES.ordinal) "Paste Here" else "Go & Paste")
                            }
                            IconButton(onClick = { viewModel.clearClipboard() }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Cancel")
                            }
                        }
                    }
                }
            }
        }
    }

    // --- Modals & Dialogs ---

    if (showSearch) {
        SearchDialog(
            query = searchQuery,
            results = searchResults,
            isSearching = isSearching,
            initialCategory = searchInitialCat,
            onSearch = { q, cat -> viewModel.runSearch(q, cat) },
            onOpenFile = { viewModel.openFile(it) },
            onClose = { showSearch = false }
        )
    }

    if (showSettings) {
        SettingsDialog(
            settings = settings,
            permissions = permissions,
            updateState = updateState,
            onClose = { showSettings = false },
            onThemeModeChange = { viewModel.setThemeMode(it) },
            onAccentPresetChange = { viewModel.setAccentPreset(it) },
            onCustomAccentHexChange = { viewModel.setCustomAccentHex(it) },
            onGridLayoutChange = { viewModel.setGridLayout(it) },
            onShowHiddenChange = { viewModel.setShowHiddenFiles(it) },
            onConfirmDeleteChange = { viewModel.setConfirmBeforeDelete(it) },
            onConflictPolicyChange = { viewModel.setConflictPolicy(it) },
            onBetaUpdatesChange = { viewModel.setBetaUpdatesEnabled(it) },
            onCheckUpdates = { viewModel.checkForUpdates(manual = true) },
            onOpenUpdateDialog = { viewModel.openUpdateDialog() }
        )
    }

    if (showFavorites) {
        FavoritesDialog(
            items = favorites,
            onOpen = { f ->
                if (f.isDirectory) {
                    viewModel.navigateTo(f)
                    scope.launch { pagerState.animateScrollToPage(MainTab.FILES.ordinal) }
                } else {
                    viewModel.openFile(f)
                }
            },
            onRemove = { viewModel.toggleFavorite(it) },
            onClose = { showFavorites = false }
        )
    }

    if (showRecent) {
        RecentFilesDialog(
            items = recentFiles,
            onOpen = { viewModel.openFile(it) },
            onClose = { showRecent = false }
        )
    }

    if (showRecycleBin) {
        RecycleBinDialog(
            items = recycleBin,
            onRestore = { viewModel.restoreFromTrash(it) },
            onDeleteForever = { viewModel.deletePermanentlyFromTrash(it) },
            onEmptyBin = { viewModel.emptyRecycleBin() },
            onClose = { showRecycleBin = false }
        )
    }

    createArchiveSources?.let { sources ->
        CreateArchiveDialog(
            sources = sources,
            defaultDir = currentDir,
            defaultFormatId = settings.defaultCompressionFormat,
            onCreate = { out, fmt, lvl, pwd ->
                createArchiveSources = null
                viewModel.createArchive(sources, out, fmt, lvl, pwd)
            },
            onDismiss = { createArchiveSources = null }
        )
    }

    archiveBrowser?.let { state ->
        ArchiveBrowserDialog(
            state = state,
            onClose = { viewModel.closeArchiveBrowser() },
            onNavigateUp = { viewModel.navigateArchiveUp() },
            onEntryClick = { viewModel.previewArchiveEntry(it) },
            onToggleSelect = { viewModel.toggleArchiveEntrySelection(it) },
            onExtractAllHere = {
                viewModel.extractArchive(
                    archiveFile = state.archiveFile,
                    destDir = state.archiveFile.parentFile ?: currentDir,
                    password = state.password
                )
            },
            onExtractToFolder = {
                val dest = File(state.archiveFile.parentFile ?: currentDir, state.archiveFile.nameWithoutExtension)
                viewModel.extractArchive(
                    archiveFile = state.archiveFile,
                    destDir = dest,
                    password = state.password
                )
            },
            onExtractSelected = {
                val dest = File(state.archiveFile.parentFile ?: currentDir, state.archiveFile.nameWithoutExtension)
                viewModel.extractArchive(
                    archiveFile = state.archiveFile,
                    destDir = dest,
                    selectedPaths = state.selectedPaths,
                    password = state.password
                )
            },
            onExtractSingleEntry = { entry ->
                val dest = File(state.archiveFile.parentFile ?: currentDir, state.archiveFile.nameWithoutExtension)
                viewModel.extractArchive(
                    archiveFile = state.archiveFile,
                    destDir = dest,
                    selectedPaths = setOf(entry.entryPath),
                    password = state.password
                )
            },
            onTestArchive = {
                viewModel.testArchiveIntegrity(state.archiveFile, state.password)
            },
            onSubmitPassword = { pwd -> viewModel.openArchive(state.archiveFile, pwd) }
        )
    }

    archiveProgress?.let { prog ->
        ArchiveProgressDialog(
            progress = prog,
            onTogglePause = { viewModel.pauseOrResumeArchiveTask() },
            onCancel = { viewModel.cancelArchiveTask() }
        )
    }

    if (categoryBrowser.isOpen) {
        CategoryBrowserDialog(
            category = categoryBrowser.category,
            items = categoryBrowser.items,
            isLoading = categoryBrowser.isLoading,
            isGrid = settings.isGridLayout,
            onSelectCategory = { cat -> viewModel.openCategoryBrowser(cat) },
            onToggleGrid = { viewModel.setGridLayout(!settings.isGridLayout) },
            onOpenFile = { file, playlist -> viewModel.openFile(file, playlist) },
            onCopy = { files, mode -> viewModel.copyToClipboard(files, mode) },
            onCompress = { files -> createArchiveSources = files },
            onRename = { f, name -> viewModel.renameFile(f, name) },
            onDuplicate = { f -> viewModel.duplicateFile(f) },
            onFavorite = { f -> viewModel.toggleFavorite(f) },
            onExtractHere = { archive -> viewModel.extractArchive(archive, archive.parentFile ?: currentDir) },
            onExtractToFolder = { archive ->
                val folder = File(archive.parentFile ?: currentDir, archive.nameWithoutExtension)
                viewModel.extractArchive(archive, folder)
            },
            onDelete = { files -> viewModel.deleteFiles(files, moveToTrash = true) },
            onClose = { viewModel.closeCategoryBrowser() }
        )
    }

    previewFile?.let { file ->
        MediaViewerDialog(
            initialFile = file,
            playlist = previewPlaylist,
            onDismiss = { viewModel.closePreview() },
            onCopyOrMove = { files, mode -> viewModel.copyToClipboard(files, mode) },
            onCompress = { files -> createArchiveSources = files },
            onRename = { f, name -> viewModel.renameFile(f, name) },
            onDelete = { files -> viewModel.deleteFiles(files, moveToTrash = true) },
            onShowToast = { viewModel.showToast(it) }
        )
    }

    if (updateState.showDialog && updateState.availableRelease != null) {
        UpdateReleaseDialog(
            state = updateState,
            onDownloadAndInstall = { viewModel.downloadAndVerifyUpdate() },
            onLater = { viewModel.dismissUpdateDialog(rememberDismissal = true) }
        )
    }
}
