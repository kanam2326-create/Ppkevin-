package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.PpkevinGeminiService
import com.example.auth.authStateFlow
import com.example.auth.signOut
import com.example.data.TaskSheetRepository
import com.example.data.TaskSheetRow
import com.example.security.configureAppCheck
import com.example.ui.AuthScreen
import com.example.ui.DataUiState
import com.example.ui.PpkevinSystemBadge
import com.example.ui.PpkevinSetupBottomSheet
import com.example.ui.PpkevinTaskViewModel
import com.example.ui.SystemConsoleScreen
import com.example.ui.TaskEditorBottomSheet
import com.example.ui.TaskSheetScreen
import com.example.ui.theme.PpkevinTasksTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

enum class PpkevinTab {
    SHEET,
    SYSTEM
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI, ViewModels, or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            PpkevinTasksTheme {
                AppNavigation()
            }
        }
    }
}

@Composable
fun AppNavigation(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = auth.currentUser)

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            PpkevinWorkspaceScreen(
                currentUserId = user.uid,
                userEmail = user.email,
                userDisplayName = user.displayName
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PpkevinWorkspaceScreen(
    currentUserId: String,
    userEmail: String?,
    userDisplayName: String?
) {
    val viewModel: PpkevinTaskViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                PpkevinTaskViewModel(
                    repository = TaskSheetRepository(db),
                    geminiService = PpkevinGeminiService(),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val tasksState by viewModel.tasksState.collectAsStateWithLifecycle()
    val logsState by viewModel.runLogsState.collectAsStateWithLifecycle()
    val controls by viewModel.controls.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(PpkevinTab.SHEET) }
    var showEditorSheet by remember { mutableStateOf(false) }
    var showSetupSheet by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<TaskSheetRow?>(null) }

    BackHandler(enabled = showEditorSheet || showSetupSheet || currentTab == PpkevinTab.SYSTEM) {
        if (showSetupSheet) {
            showSetupSheet = false
        } else if (showEditorSheet) {
            showEditorSheet = false
            editingTask = null
        } else if (currentTab == PpkevinTab.SYSTEM) {
            currentTab = PpkevinTab.SHEET
        }
    }

    val copyToClipboard: (String, String) -> Unit = { label, text ->
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
        scope.launch {
            snackbarHostState.showSnackbar("$label disalin ke clipboard.")
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = if (currentTab == PpkevinTab.SHEET) {
                                stringResource(R.string.topbar_sheet_title)
                            } else {
                                stringResource(R.string.topbar_system_title)
                            },
                            style = MaterialTheme.typography.titleLarge
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = { showSetupSheet = true },
                            enabled = !controls.isBatchRunning,
                            modifier = Modifier.testTag("topbar_setup_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoFixHigh,
                                contentDescription = stringResource(R.string.action_create_setup),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    actions = {
                        PpkevinSystemBadge(
                            label = "ppkevin",
                            modifier = Modifier.padding(end = 12.dp)
                        )
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        NavigationBarItem(
                            selected = currentTab == PpkevinTab.SHEET,
                            onClick = { currentTab = PpkevinTab.SHEET },
                            icon = {
                                Icon(
                                    imageVector = if (currentTab == PpkevinTab.SHEET) {
                                        Icons.Filled.TableChart
                                    } else {
                                        Icons.Outlined.TableChart
                                    },
                                    contentDescription = stringResource(R.string.nav_sheet)
                                )
                            },
                            label = { Text(stringResource(R.string.nav_sheet)) },
                            modifier = Modifier.testTag("nav_sheet_tab")
                        )
                        NavigationBarItem(
                            selected = currentTab == PpkevinTab.SYSTEM,
                            onClick = { currentTab = PpkevinTab.SYSTEM },
                            icon = {
                                Icon(
                                    imageVector = if (currentTab == PpkevinTab.SYSTEM) {
                                        Icons.Filled.Settings
                                    } else {
                                        Icons.Outlined.Settings
                                    },
                                    contentDescription = stringResource(R.string.nav_system)
                                )
                            },
                            label = { Text(stringResource(R.string.nav_system)) },
                            modifier = Modifier.testTag("nav_system_tab")
                        )
                    }
                }
            },
            floatingActionButton = {
                if (currentTab == PpkevinTab.SHEET) {
                    ExtendedFloatingActionButton(
                        onClick = {
                            editingTask = null
                            showEditorSheet = true
                        },
                        icon = {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = stringResource(R.string.cd_add_task)
                            )
                        },
                        text = { Text(stringResource(R.string.action_new_task)) },
                        modifier = Modifier.testTag("fab_add_task")
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail {
                        NavigationRailItem(
                            selected = currentTab == PpkevinTab.SHEET,
                            onClick = { currentTab = PpkevinTab.SHEET },
                            icon = {
                                Icon(
                                    imageVector = if (currentTab == PpkevinTab.SHEET) {
                                        Icons.Filled.TableChart
                                    } else {
                                        Icons.Outlined.TableChart
                                    },
                                    contentDescription = stringResource(R.string.nav_sheet)
                                )
                            },
                            label = { Text(stringResource(R.string.nav_sheet)) },
                            modifier = Modifier.testTag("rail_sheet_tab")
                        )
                        NavigationRailItem(
                            selected = currentTab == PpkevinTab.SYSTEM,
                            onClick = { currentTab = PpkevinTab.SYSTEM },
                            icon = {
                                Icon(
                                    imageVector = if (currentTab == PpkevinTab.SYSTEM) {
                                        Icons.Filled.Settings
                                    } else {
                                        Icons.Outlined.Settings
                                    },
                                    contentDescription = stringResource(R.string.nav_system)
                                )
                            },
                            label = { Text(stringResource(R.string.nav_system)) },
                            modifier = Modifier.testTag("rail_system_tab")
                        )
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 840.dp)
                    ) {
                        when (currentTab) {
                            PpkevinTab.SHEET -> {
                                TaskSheetScreen(
                                    tasksState = tasksState,
                                    controls = controls,
                                    onRunBatchAuto = { viewModel.jalankanTugasOtomatis(false) },
                                    onStopBatch = { viewModel.stopBatchRunner() },
                                    onRunSingle = { row -> viewModel.runSingleTask(row) },
                                    onAddClick = {
                                        editingTask = null
                                        showEditorSheet = true
                                    },
                                    onOpenSetup = {
                                        showSetupSheet = true
                                    },
                                    onEditTask = { row ->
                                        editingTask = row
                                        showEditorSheet = true
                                    },
                                    onDeleteTask = { row -> viewModel.deleteTask(row.id) },
                                    onCopyResult = { text ->
                                        copyToClipboard("Hasil ppkevin AI", text)
                                    },
                                    onSelectStatusFilter = { viewModel.setStatusFilter(it) },
                                    onSelectSheetGroup = { viewModel.setSheetGroupFilter(it) },
                                    onDismissBanner = { viewModel.dismissBanner() }
                                )
                            }

                            PpkevinTab.SYSTEM -> {
                                val taskList = (tasksState as? DataUiState.Success)?.data.orEmpty()
                                SystemConsoleScreen(
                                    userEmail = userEmail,
                                    userDisplayName = userDisplayName,
                                    controls = controls,
                                    tasks = taskList,
                                    logsState = logsState,
                                    onUpdateDirective = { viewModel.updateDirective(it) },
                                    onUpdateDelay = { viewModel.updateRateLimitDelay(it) },
                                    onToggleSkipCompleted = { viewModel.toggleSkipCompleted(it) },
                                    onRetryNeedsCheck = {
                                        currentTab = PpkevinTab.SHEET
                                        viewModel.jalankanTugasOtomatis(retryNeedsCheckOnly = true)
                                    },
                                    onExportTsv = {
                                        val header = "System\tSheet\tTugas\tHasil\tStatus"
                                        val rows = taskList.joinToString("\n") { row ->
                                            val cleanTugas = row.tugas.replace("\t", " ").replace("\n", " ")
                                            val cleanHasil = row.hasil.replace("\t", " ").replace("\n", " ")
                                            "${row.systemLabel}\t${row.sheetGroup}\t$cleanTugas\t$cleanHasil\t${row.status}"
                                        }
                                        copyToClipboard("Laporan TSV ppkevin", "$header\n$rows")
                                    },
                                    onDeleteLog = { logId -> viewModel.deleteRunLog(logId) },
                                    onOpenSetup = { showSetupSheet = true },
                                    onSignOut = {
                                        viewModel.stopBatchRunner()
                                        signOut(credentialManager = credentialManager, scope = scope)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSetupSheet) {
        PpkevinSetupBottomSheet(
            currentControls = controls,
            onDismiss = { showSetupSheet = false },
            onApplySetup = { sheetGroup, directive, delayMs, skipCompleted, starterTasks, autoRun ->
                viewModel.applySetup(
                    sheetGroup = sheetGroup,
                    directive = directive,
                    rateLimitDelayMs = delayMs,
                    skipCompletedOnAuto = skipCompleted,
                    starterTasks = starterTasks,
                    autoRunAfterSetup = autoRun
                )
                showSetupSheet = false
                currentTab = PpkevinTab.SHEET
            }
        )
    }

    if (showEditorSheet) {
        TaskEditorBottomSheet(
            editingTask = editingTask,
            onDismiss = {
                showEditorSheet = false
                editingTask = null
            },
            onSave = { tugas, sheetGroup, resetForRerun ->
                val target = editingTask
                if (target == null) {
                    viewModel.addTask(tugas = tugas, sheetGroup = sheetGroup)
                } else {
                    viewModel.updateTask(
                        taskId = target.id,
                        tugas = tugas,
                        sheetGroup = sheetGroup,
                        resetForRerun = resetForRerun
                    )
                }
                showEditorSheet = false
                editingTask = null
            }
        )
    }
}
