package com.myride.vehicletracker

import android.Manifest
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.flow.MutableStateFlow
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.firebase.FirebaseApp
import com.myride.vehicletracker.data.local.CurrencyOption
import com.myride.vehicletracker.data.local.DistanceUnit
import com.myride.vehicletracker.data.local.MyRideDatabase
import com.myride.vehicletracker.data.local.RecordCategories
import com.myride.vehicletracker.data.local.ReminderEntity
import com.myride.vehicletracker.data.local.ThemeMode
import com.myride.vehicletracker.data.local.ThemePreferences
import com.myride.vehicletracker.data.local.VehicleEntity
import com.myride.vehicletracker.data.local.VehicleRecord
import com.myride.vehicletracker.data.repository.CsvExporter
import com.myride.vehicletracker.data.repository.DataImporter
import com.myride.vehicletracker.data.repository.ImportParseResult
import com.myride.vehicletracker.data.repository.PdfReportExporter
import com.myride.vehicletracker.data.repository.SyncRepository
import com.myride.vehicletracker.data.workers.MyRideWorkScheduler
import com.myride.vehicletracker.domain.TimeRangeFilter
import com.myride.vehicletracker.widget.MyRideWidgetProvider
import java.io.File
import com.myride.vehicletracker.ui.AppTab
import com.myride.vehicletracker.ui.MyRideUiState
import com.myride.vehicletracker.ui.MyRideViewModel
import com.myride.vehicletracker.ui.components.DrivvoSpeedDialFab
import com.myride.vehicletracker.ui.components.MyRideBottomBar
import com.myride.vehicletracker.ui.components.MyRideTopBar
import com.myride.vehicletracker.ui.components.RecordEditorSheet
import com.myride.vehicletracker.ui.components.ReminderEditorDialog
import com.myride.vehicletracker.ui.components.SettingsSheet
import com.myride.vehicletracker.ui.components.VehicleEditorDialog
import com.myride.vehicletracker.ui.screens.GarageScreen
import com.myride.vehicletracker.ui.screens.RemindersScreen
import com.myride.vehicletracker.ui.screens.ReportsScreen
import com.myride.vehicletracker.ui.screens.TimelineScreen
import com.myride.vehicletracker.ui.screens.WelcomeAddVehicleScreen
import com.myride.vehicletracker.ui.theme.MyRideTheme
import com.myride.vehicletracker.ui.theme.resolveDarkTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : FragmentActivity() {
    private val permissionCheckTick = MutableStateFlow(0)
    private val quickAddFuelTrigger = MutableStateFlow(0)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(MyRideWidgetProvider.EXTRA_QUICK_ADD_FUEL, false)) {
            intent.removeExtra(MyRideWidgetProvider.EXTRA_QUICK_ADD_FUEL)
            quickAddFuelTrigger.value += 1
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_CODE_NOTIFICATIONS) {
            permissionCheckTick.value += 1
        }
    }

    private fun requestNotificationPermissionSafely() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQUEST_CODE_NOTIFICATIONS)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (intent?.getBooleanExtra(MyRideWidgetProvider.EXTRA_QUICK_ADD_FUEL, false) == true) {
            intent.removeExtra(MyRideWidgetProvider.EXTRA_QUICK_ADD_FUEL)
            quickAddFuelTrigger.value += 1
        }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.BLACK),
            navigationBarStyle = SystemBarStyle.dark(Color.BLACK)
        )
        FirebaseApp.initializeApp(this)
        MyRideWorkScheduler.schedulePeriodicWork(this)
        val db = MyRideDatabase.get(this)
        val repository = SyncRepository(
            vehicleDao = db.vehicles(),
            recordDao = db.records(),
            reminderDao = db.reminders(),
            invoiceDir = File(filesDir, "invoices")
        )
        val themePreferences = ThemePreferences(this)
        val biometricAvailable = canAuthenticateDevice(this)

        setContent {
            val viewModel: MyRideViewModel = viewModel(
                factory = MyRideViewModel.Factory(
                    repository = repository,
                    themePreferences = themePreferences,
                    onScheduleSync = {
                        MyRideWorkScheduler.enqueueOneTimeSync(applicationContext)
                        MyRideWidgetProvider.requestRefresh(applicationContext)
                    }
                )
            )
            var isUnlocked by rememberSaveable {
                mutableStateOf(!(themePreferences.biometricLockEnabled.value && biometricAvailable))
            }
            var lastBackgroundedMs by rememberSaveable { mutableStateOf(0L) }
            val currentTheme by themePreferences.themeMode.collectAsStateWithLifecycle()
            val lockEnabled by themePreferences.biometricLockEnabled.collectAsStateWithLifecycle()
            val lifecycleOwner = LocalLifecycleOwner.current

            DisposableEffect(lifecycleOwner, lockEnabled, biometricAvailable) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_STOP -> {
                            lastBackgroundedMs = System.currentTimeMillis()
                        }
                        Lifecycle.Event.ON_START -> {
                            val elapsed = if (lastBackgroundedMs > 0L) {
                                System.currentTimeMillis() - lastBackgroundedMs
                            } else 0L
                            if (lockEnabled && biometricAvailable && isUnlocked && elapsed >= AUTO_LOCK_TIMEOUT_MS) {
                                isUnlocked = false
                                promptBiometricUnlock(
                                    activity = this@MainActivity,
                                    onSuccess = { isUnlocked = true }
                                )
                            }
                        }
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            LaunchedEffect(Unit) {
                if (!isUnlocked) {
                    promptBiometricUnlock(
                        activity = this@MainActivity,
                        onSuccess = { isUnlocked = true }
                    )
                }
            }

            if (!isUnlocked) {
                MyRideTheme(themeMode = currentTheme) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Fingerprint,
                                contentDescription = "Locked",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(64.dp)
                            )
                            Text(
                                text = "MyRide Locked",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Verify your identity to view vehicle expenses and invoices.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = {
                                    promptBiometricUnlock(
                                        activity = this@MainActivity,
                                        onSuccess = { isUnlocked = true }
                                    )
                                },
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Unlock")
                            }
                        }
                    }
                }
            } else {
                val permTick by permissionCheckTick.collectAsStateWithLifecycle()
                val quickFuelTick by quickAddFuelTrigger.collectAsStateWithLifecycle()
                MyRideApp(
                    viewModel = viewModel,
                    biometricAvailable = biometricAvailable,
                    permissionCheckTick = permTick,
                    quickAddFuelTick = quickFuelTick,
                    onRequestNotificationPermission = ::requestNotificationPermissionSafely,
                    onApplySystemBars = { isDark ->
                        enableEdgeToEdge(
                            statusBarStyle = if (isDark) {
                                SystemBarStyle.dark(Color.BLACK)
                            } else {
                                SystemBarStyle.light(Color.WHITE, Color.BLACK)
                            },
                            navigationBarStyle = if (isDark) {
                                SystemBarStyle.dark(Color.BLACK)
                            } else {
                                SystemBarStyle.light(Color.WHITE, Color.BLACK)
                            }
                        )
                    }
                )
            }
        }
    }
}

private fun canAuthenticateDevice(activity: FragmentActivity): Boolean {
    val manager = BiometricManager.from(activity)
    val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
        BiometricManager.Authenticators.DEVICE_CREDENTIAL
    return manager.canAuthenticate(authenticators) == BiometricManager.BIOMETRIC_SUCCESS
}

private fun promptBiometricUnlock(
    activity: FragmentActivity,
    onSuccess: () -> Unit
) {
    val executor = ContextCompat.getMainExecutor(activity)
    val prompt = BiometricPrompt(
        activity,
        executor,
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                onSuccess()
            }
        }
    )
    val info = BiometricPrompt.PromptInfo.Builder()
        .setTitle("Unlock MyRide")
        .setSubtitle("Authenticate to access your vehicle garage")
        .setAllowedAuthenticators(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        )
        .build()
    prompt.authenticate(info)
}

private const val REQUEST_CODE_NOTIFICATIONS = 1001
private const val AUTO_LOCK_TIMEOUT_MS = 60_000L

@Composable
fun MyRideApp(
    viewModel: MyRideViewModel,
    biometricAvailable: Boolean = false,
    permissionCheckTick: Int = 0,
    quickAddFuelTick: Int = 0,
    onRequestNotificationPermission: () -> Unit = {},
    onApplySystemBars: (Boolean) -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var lastShownStatus by remember { mutableStateOf(state.statusMessage) }
    var pendingCsvContent by remember { mutableStateOf<String?>(null) }
    var pendingImportPreview by remember { mutableStateOf<ImportParseResult?>(null) }

    val isDark = resolveDarkTheme(state.themeMode)
    LaunchedEffect(isDark) {
        onApplySystemBars(isDark)
    }

    val saveCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        val content = pendingCsvContent
        pendingCsvContent = null
        if (uri != null && content != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    CsvExporter.writeCsvToUri(context, uri, content)
                }
                snackbarHostState.showSnackbar(
                    if (ok) "CSV file saved successfully." else "Failed to save CSV file."
                )
            }
        }
    }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val vehicle = state.selectedVehicle
        if (uri != null && vehicle != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    PdfReportExporter.writeVehicleReportPdf(
                        context = context,
                        uri = uri,
                        vehicle = vehicle,
                        stats = state.dashboardStats,
                        timeRange = state.timeRange
                    )
                }
                snackbarHostState.showSnackbar(
                    if (ok) "PDF report saved successfully." else "Failed to save PDF report."
                )
            }
        }
    }

    val importFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    DataImporter.importFromUri(
                        context = context,
                        uri = uri,
                        existingVehicles = state.vehicles,
                        defaultVehicleId = state.selectedVehicle?.id,
                        existingRecords = state.allRecords
                    )
                }
                if (result.errorMessage != null) {
                    snackbarHostState.showSnackbar(result.errorMessage)
                } else {
                    pendingImportPreview = result
                }
            }
        }
    }

    pendingImportPreview?.let { preview ->
        AlertDialog(
            onDismissRequest = { pendingImportPreview = null },
            title = { Text("Preview Import") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val summaryLine = buildString {
                        append("Found ${preview.records.size} new record${if (preview.records.size == 1) "" else "s"}")
                        if (preview.newVehicles.isNotEmpty()) {
                            append(", ${preview.newVehicles.size} new vehicle${if (preview.newVehicles.size == 1) "" else "s"}")
                        }
                        if (preview.duplicateRows > 0) {
                            append(", ${preview.duplicateRows} duplicate${if (preview.duplicateRows == 1) "" else "s"} skipped")
                        }
                        if (preview.skippedRows > 0) {
                            append(", ${preview.skippedRows} invalid skipped")
                        }
                        append(".")
                    }
                    Text(
                        text = summaryLine,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (preview.newVehicles.isNotEmpty()) {
                        Text(
                            text = "New vehicles: ${preview.newVehicles.joinToString { it.name }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (preview.records.isNotEmpty()) {
                        Text(
                            text = "Sample rows:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        preview.records.take(3).forEach { r ->
                            Text(
                                text = "• ${r.date} · ${r.kind} · ${com.myride.vehicletracker.ui.theme.Formatters.inr(r.amount, 0)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.importParsedData(preview)
                        pendingImportPreview = null
                    },
                    enabled = preview.records.isNotEmpty() || preview.newVehicles.isNotEmpty()
                ) {
                    Text("Import")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingImportPreview = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    LaunchedEffect(state.statusMessage) {
        if (state.statusMessage != lastShownStatus) {
            lastShownStatus = state.statusMessage
            snackbarHostState.showSnackbar(state.statusMessage)
        }
    }

    LaunchedEffect(state.undoEvent?.nonce) {
        val event = state.undoEvent ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = event.message,
            actionLabel = "Undo",
            duration = SnackbarDuration.Long
        )
        if (result == SnackbarResult.ActionPerformed) {
            viewModel.undoDelete(event)
        } else {
            viewModel.clearUndoEvent()
        }
    }

    MyRideScaffold(
        state = state,
        snackbarHostState = snackbarHostState,
        biometricAvailable = biometricAvailable,
        permissionCheckTick = permissionCheckTick,
        quickAddFuelTick = quickAddFuelTick,
        onRequestNotificationPermission = onRequestNotificationPermission,
        onSelectTab = viewModel::selectTab,
        onSelectVehicle = viewModel::selectVehicle,
        onSelectThemeMode = viewModel::setThemeMode,
        onSelectCurrency = viewModel::setCurrency,
        onSelectDistanceUnit = viewModel::setDistanceUnit,
        onToggleBiometricLock = viewModel::setBiometricLockEnabled,
        onSyncNow = {
            if (state.userEmail == null) viewModel.selectTab(AppTab.GARAGE)
            else viewModel.syncNow()
        },
        onSearchChange = viewModel::updateSearchQuery,
        onCategoryChange = viewModel::selectCategoryFilter,
        onTimeRangeChange = viewModel::selectTimeRange,
        onSaveRecord = viewModel::saveRecord,
        onDeleteRecord = viewModel::deleteRecord,
        onSaveVehicle = viewModel::saveVehicle,
        onDeleteVehicle = viewModel::deleteVehicle,
        onSaveReminder = viewModel::saveReminder,
        onDeleteReminder = viewModel::deleteReminder,
        onCompleteReminder = viewModel::completeReminder,
        onSignIn = viewModel::signIn,
        onCreateAccount = viewModel::createAccount,
        onForgotPassword = viewModel::forgotPassword,
        onSignOut = viewModel::signOut,
        onDownloadReportCsv = {
            val vehicle = state.selectedVehicle
            if (vehicle != null) {
                pendingCsvContent = CsvExporter.buildVehicleReportCsv(
                    vehicle = vehicle,
                    vehicleRecords = state.vehicleRecords,
                    stats = state.dashboardStats,
                    timeRange = state.timeRange
                )
                saveCsvLauncher.launch(
                    CsvExporter.suggestedReportFileName(vehicle, state.timeRange)
                )
            }
        },
        onDownloadReportPdf = {
            val vehicle = state.selectedVehicle
            if (vehicle != null) {
                savePdfLauncher.launch(
                    PdfReportExporter.suggestedPdfFileName(vehicle, state.timeRange)
                )
            }
        },
        onExportCsv = {
            val ok = CsvExporter.shareCsv(context, state.vehicles, state.allRecords)
            if (!ok) {
                scope.launch { snackbarHostState.showSnackbar("Unable to export CSV right now.") }
            }
        },
        onDownloadTemplateCsv = {
            pendingCsvContent = CsvExporter.buildImportTemplateCsv(state.selectedVehicle?.name)
            saveCsvLauncher.launch("MyRide_Import_Template.csv")
        },
        onImportDataFile = {
            importFileLauncher.launch(
                arrayOf(
                    "text/csv",
                    "text/comma-separated-values",
                    "application/csv",
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                    "application/vnd.ms-excel",
                    "*/*"
                )
            )
        }
    )
}

@Composable
fun MyRideScaffold(
    state: MyRideUiState,
    snackbarHostState: SnackbarHostState,
    biometricAvailable: Boolean,
    permissionCheckTick: Int,
    quickAddFuelTick: Int,
    onRequestNotificationPermission: () -> Unit,
    onSelectTab: (AppTab) -> Unit,
    onSelectVehicle: (String) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectCurrency: (CurrencyOption) -> Unit,
    onSelectDistanceUnit: (DistanceUnit) -> Unit,
    onToggleBiometricLock: (Boolean) -> Unit,
    onSyncNow: () -> Unit,
    onSearchChange: (String) -> Unit,
    onCategoryChange: (String) -> Unit,
    onTimeRangeChange: (TimeRangeFilter) -> Unit,
    onSaveRecord: (VehicleRecord) -> Unit,
    onDeleteRecord: (String) -> Unit,
    onSaveVehicle: (VehicleEntity) -> Unit,
    onDeleteVehicle: (String) -> Unit,
    onSaveReminder: (ReminderEntity) -> Unit,
    onDeleteReminder: (String) -> Unit,
    onCompleteReminder: (ReminderEntity, Double, Boolean, Double) -> Unit,
    onSignIn: (String, String) -> Unit,
    onCreateAccount: (String, String) -> Unit,
    onForgotPassword: (String) -> Unit,
    onSignOut: () -> Unit,
    onDownloadReportCsv: () -> Unit,
    onDownloadReportPdf: () -> Unit,
    onExportCsv: () -> Unit,
    onDownloadTemplateCsv: () -> Unit,
    onImportDataFile: () -> Unit
) {
    var fabExpanded by remember { mutableStateOf(false) }
    var editingRecord by remember { mutableStateOf<VehicleRecord?>(null) }
    var addingRecordCategory by remember { mutableStateOf<String?>(null) }
    var showVehicleEditor by remember { mutableStateOf(false) }
    var editingVehicle by remember { mutableStateOf<VehicleEntity?>(null) }
    var showReminderEditor by remember { mutableStateOf(false) }
    var editingReminder by remember { mutableStateOf<ReminderEntity?>(null) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var hasAutoPromptedAddVehicle by rememberSaveable { mutableStateOf(false) }
    var handledQuickFuelTick by rememberSaveable { mutableStateOf(0) }

    val activeVehicle = state.selectedVehicle

    LaunchedEffect(quickAddFuelTick, activeVehicle?.id) {
        if (quickAddFuelTick > handledQuickFuelTick && activeVehicle != null) {
            handledQuickFuelTick = quickAddFuelTick
            editingRecord = null
            addingRecordCategory = activeVehicle.resolvedFuelType().primaryRecordKind
        }
    }

    LaunchedEffect(state.isLoading, state.vehicles.isEmpty()) {
        if (!state.isLoading && state.vehicles.isEmpty() && !hasAutoPromptedAddVehicle) {
            hasAutoPromptedAddVehicle = true
            editingVehicle = null
            showVehicleEditor = true
        }
    }

    MyRideTheme(themeMode = state.themeMode) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                MyRideTopBar(
                    vehicles = state.vehicles,
                    selectedVehicle = activeVehicle,
                    currentOdometerKm = state.homeStats.currentOdometerKm,
                    pendingSyncCount = state.pendingSyncCount,
                    isSyncing = state.isSyncing,
                    onSelectVehicle = {
                        fabExpanded = false
                        onSelectVehicle(it)
                    },
                    onSyncClick = onSyncNow,
                    onAddVehicleClick = {
                        editingVehicle = null
                        showVehicleEditor = true
                    },
                    onSettingsClick = {
                        fabExpanded = false
                        showSettingsSheet = true
                    },
                    isSignedIn = state.userEmail != null
                )
            },
            bottomBar = {
                MyRideBottomBar(
                    selectedTab = state.selectedTab,
                    dueReminderCount = state.dueReminderCount,
                    onSelectTab = {
                        fabExpanded = false
                        onSelectTab(it)
                    }
                )
            },
            floatingActionButton = {
                if (activeVehicle != null && state.selectedTab != AppTab.GARAGE) {
                    DrivvoSpeedDialFab(
                        isEv = activeVehicle.resolvedFuelType().isElectric,
                        expanded = fabExpanded,
                        onToggle = { fabExpanded = !fabExpanded },
                        onQuickAddRecord = { category ->
                            fabExpanded = false
                            editingRecord = null
                            addingRecordCategory = category
                        },
                        onQuickAddReminder = {
                            fabExpanded = false
                            editingReminder = null
                            showReminderEditor = true
                        }
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when {
                    state.isLoading -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }

                    state.vehicles.isEmpty() && state.selectedTab != AppTab.GARAGE -> {
                        WelcomeAddVehicleScreen(
                            onAddVehicle = {
                                editingVehicle = null
                                showVehicleEditor = true
                            },
                            onGoToCloudSync = {
                                onSelectTab(AppTab.GARAGE)
                            }
                        )
                    }

                    else -> when (state.selectedTab) {
                        AppTab.TIMELINE -> TimelineScreen(
                            vehicle = activeVehicle,
                            records = state.filteredRecords,
                            stats = state.homeStats,
                            reminders = state.reminderEvaluations,
                            searchQuery = state.searchQuery,
                            categoryFilter = state.categoryFilter,
                            onSearchChange = onSearchChange,
                            onCategoryChange = onCategoryChange,
                            onRecordClick = { record ->
                                fabExpanded = false
                                editingRecord = record
                                addingRecordCategory = record.kind
                            },
                            onReminderBannerClick = {
                                fabExpanded = false
                                onSelectTab(AppTab.REMINDERS)
                            }
                        )

                        AppTab.REPORTS -> ReportsScreen(
                            vehicle = activeVehicle,
                            stats = state.dashboardStats,
                            timeRange = state.timeRange,
                            onTimeRangeChange = onTimeRangeChange,
                            onDownloadReportCsv = onDownloadReportCsv,
                            onRecordClick = { record ->
                                fabExpanded = false
                                editingRecord = record
                                addingRecordCategory = record.kind
                            },
                            onDownloadReportPdf = onDownloadReportPdf
                        )

                        AppTab.REMINDERS -> RemindersScreen(
                            evaluations = state.reminderEvaluations,
                            currentOdometerKm = state.homeStats.currentOdometerKm,
                            onAddReminder = {
                                editingReminder = null
                                showReminderEditor = true
                            },
                            onEditReminder = { reminder ->
                                editingReminder = reminder
                                showReminderEditor = true
                            },
                            onDeleteReminder = onDeleteReminder,
                            onCompleteReminder = onCompleteReminder,
                            permissionCheckTick = permissionCheckTick,
                            onRequestNotificationPermission = onRequestNotificationPermission
                        )

                        AppTab.GARAGE -> GarageScreen(
                            vehicles = state.vehicles,
                            selectedVehicleId = activeVehicle?.id,
                            allRecords = state.allRecords,
                            themeMode = state.themeMode,
                            userEmail = state.userEmail,
                            isSyncing = state.isSyncing,
                            pendingSyncCount = state.pendingSyncCount,
                            statusMessage = state.statusMessage,
                            onSelectThemeMode = onSelectThemeMode,
                            onSelectVehicle = onSelectVehicle,
                            onAddVehicle = {
                                editingVehicle = null
                                showVehicleEditor = true
                            },
                            onEditVehicle = { vehicle ->
                                editingVehicle = vehicle
                                showVehicleEditor = true
                            },
                            onDeleteVehicle = onDeleteVehicle,
                            onSignIn = onSignIn,
                            onCreateAccount = onCreateAccount,
                            onSignOut = onSignOut,
                            onSyncNow = onSyncNow,
                            onExportCsv = onExportCsv,
                            onDownloadTemplateCsv = onDownloadTemplateCsv,
                            onImportDataFile = onImportDataFile,
                            onForgotPassword = onForgotPassword
                        )
                    }
                }
            }
        }

        if (addingRecordCategory != null && activeVehicle != null) {
            RecordEditorSheet(
                vehicle = activeVehicle,
                initialRecord = editingRecord,
                initialCategory = addingRecordCategory ?: RecordCategories.FUEL,
                lastKnownOdometerKm = state.homeStats.currentOdometerKm,
                onDismiss = {
                    addingRecordCategory = null
                    editingRecord = null
                },
                onSave = { record ->
                    onSaveRecord(record)
                    addingRecordCategory = null
                    editingRecord = null
                },
                onDelete = { id ->
                    onDeleteRecord(id)
                    addingRecordCategory = null
                    editingRecord = null
                },
                recentPlaces = state.recentPlaces,
                lastUnitPrice = state.lastUnitPrice
            )
        }

        if (showVehicleEditor) {
            VehicleEditorDialog(
                initialVehicle = editingVehicle,
                onDismiss = {
                    showVehicleEditor = false
                    editingVehicle = null
                },
                onSave = { vehicle ->
                    onSaveVehicle(vehicle)
                    showVehicleEditor = false
                    editingVehicle = null
                }
            )
        }

        if (showReminderEditor && activeVehicle != null) {
            ReminderEditorDialog(
                vehicle = activeVehicle,
                currentOdometerKm = state.homeStats.currentOdometerKm,
                initialReminder = editingReminder,
                onDismiss = {
                    showReminderEditor = false
                    editingReminder = null
                },
                onSave = { reminder ->
                    onSaveReminder(reminder)
                    showReminderEditor = false
                    editingReminder = null
                }
            )
        }

        if (showSettingsSheet) {
            SettingsSheet(
                themeMode = state.themeMode,
                currency = state.currency,
                distanceUnit = state.distanceUnit,
                biometricLockEnabled = state.biometricLockEnabled,
                biometricAvailable = biometricAvailable,
                onSelectThemeMode = onSelectThemeMode,
                onSelectCurrency = onSelectCurrency,
                onSelectDistanceUnit = onSelectDistanceUnit,
                onToggleBiometricLock = onToggleBiometricLock,
                onDismiss = { showSettingsSheet = false }
            )
        }
    }
}
