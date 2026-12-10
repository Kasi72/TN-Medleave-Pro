package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.LeaveRepository
import com.example.domain.BiometricLockManager
import androidx.compose.material.icons.filled.Psychology
import com.example.ui.AiAdvisorChatTabScreen
import com.example.ui.AiChatViewModel
import com.example.ui.AddLeaveRecordDialog
import com.example.ui.AuthScreen
import com.example.ui.BreathingTelemetryDot
import com.example.ui.ColGhAuditTabScreen
import com.example.ui.IosAmbientGlassBackdrop
import com.example.ui.IosCalendarTabScreen
import com.example.ui.LeaveUiState
import com.example.ui.LeaveViewModel
import com.example.ui.LedgerTabScreen
import com.example.ui.OptimizerTabScreen
import com.example.ui.OverviewTabScreen
import com.example.ui.neumorphicExtruded
import com.example.ui.neumorphicInset
import com.example.ui.neumorphicPressScale
import com.example.ui.signOutUser
import com.example.ui.theme.AppThemeController
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.EmeraldOptimal
import com.example.ui.theme.IosSharpBadgeShape
import com.example.ui.theme.IosSharpButtonShape
import com.example.ui.theme.IosSharpMicroShape
import com.example.ui.theme.IosSharpSquircleShape
import com.example.ui.theme.IosSharpTabShape
import com.example.ui.theme.IosSharpWellShape
import com.example.ui.theme.LocalAppThemeMode
import com.example.ui.theme.LocalFunctionalActionColors
import com.example.ui.theme.LocalNeumorphicColors
import com.example.ui.theme.MyApplicationTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    configureAppCheck(this, intent)
    enableEdgeToEdge()
    setContent {
      MyApplicationTheme {
        AppRootNavigation()
      }
    }
  }
}

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
  val listener = FirebaseAuth.AuthStateListener { auth ->
    trySend(auth.currentUser)
  }
  addAuthStateListener(listener)
  awaitClose { removeAuthStateListener(listener) }
}

@Composable
fun AppRootNavigation(auth: FirebaseAuth = Firebase.auth) {
  val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
  val user = currentUser
  var isBiometricFrontPageAuthenticated by rememberSaveable { mutableStateOf(false) }

  if (user == null && !isBiometricFrontPageAuthenticated) {
    AuthScreen(
      onAuthSuccess = { /* AuthStateListener updates automatically */ },
      onBiometricSignInSuccess = {
        isBiometricFrontPageAuthenticated = true
      }
    )
  } else {
    val resolvedUserId = user?.uid ?: LeaveRepository.BIOMETRIC_HOD_USER_ID
    val resolvedEmail = user?.email ?: "drkasi@gmail.com"
    MainFeatureHost(
      currentUserId = resolvedUserId,
      userEmail = resolvedEmail,
      unlockedViaFrontPageBiometrics = isBiometricFrontPageAuthenticated,
      onBiometricSessionSignOut = {
        isBiometricFrontPageAuthenticated = false
      }
    )
  }
}

@Composable
fun MainFeatureHost(
  currentUserId: String,
  userEmail: String,
  unlockedViaFrontPageBiometrics: Boolean = false,
  onBiometricSessionSignOut: () -> Unit = {}
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember { CredentialManager.create(context) }

  LaunchedEffect(Unit) {
    com.example.domain.MultiProviderAiConfigStore.ensureHydrated(context)
  }

  val viewModel: LeaveViewModel = viewModel(
    key = currentUserId,
    factory = viewModelFactory {
      initializer {
        val app = checkNotNull(this[APPLICATION_KEY]) {
          "APPLICATION_KEY missing from CreationExtras"
        }
        val databaseId = app.getString(R.string.firestore_database_id)
        val db = FirebaseFirestore.getInstance(databaseId)
        LeaveViewModel(LeaveRepository(db), currentUserId, app)
      }
    }
  )

  val aiChatViewModel: AiChatViewModel = viewModel(key = "ai_chat_$currentUserId")

  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val aiRecommendationState by viewModel.aiRecommendationState.collectAsStateWithLifecycle()
  val holidaySyncStatus by viewModel.holidaySyncStatus.collectAsStateWithLifecycle()
  val lastDeletedRecord by viewModel.lastDeletedRecord.collectAsStateWithLifecycle()
  val optimizerConstraints by viewModel.optimizerConstraints.collectAsStateWithLifecycle()
  val tentativeHolds by viewModel.tentativeHolds.collectAsStateWithLifecycle()
  val builderPreloadRequest by viewModel.builderPreloadRequest.collectAsStateWithLifecycle()
  val optimizerDeepLinkGoal by viewModel.optimizerDeepLinkGoal.collectAsStateWithLifecycle()
  val leaveWorkflowsByRecordId by viewModel.leaveWorkflowsByRecordId.collectAsStateWithLifecycle()
  val dutyShifts by viewModel.dutyShifts.collectAsStateWithLifecycle()
  val expiryWatchdogSummary by viewModel.expiryWatchdogSummary.collectAsStateWithLifecycle()
  val unclaimedGhColCandidates by viewModel.unclaimedGhColCandidates.collectAsStateWithLifecycle()
  val clearedLapsedColKeys by viewModel.clearedLapsedColKeys.collectAsStateWithLifecycle()
  val isClearingExpiredGh by viewModel.isClearingExpiredGh.collectAsStateWithLifecycle()
  val expiredGhUndoBackup by viewModel.expiredGhUndoBackup.collectAsStateWithLifecycle()
  val appliedBridgeUndoBackup by viewModel.appliedBridgeUndoBackup.collectAsStateWithLifecycle()
  val pendingWorkflowRecordId by viewModel.pendingWorkflowRecordId.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }

  var availableGitHubUpdate by remember {
    mutableStateOf<com.example.domain.GitHubUpdateCheckResult?>(null)
  }
  var showGitHubUpdateDialog by remember { mutableStateOf(false) }

  // Silent once-per-day background GitHub Release check (shows subtle badge on Settings gear when newer APK exists)
  LaunchedEffect(Unit) {
    val found = com.example.domain.GitHubAppUpdaterService.checkForUpdateSilently(context)
    if (found != null) {
      availableGitHubUpdate = found
    }
  }

  LaunchedEffect(expiredGhUndoBackup?.eventId) {
    val backup = expiredGhUndoBackup ?: return@LaunchedEffect
    snackbarHostState.currentSnackbarData?.dismiss()
    val result = snackbarHostState.showSnackbar(
      message = backup.snackbarMessage,
      actionLabel = "Undo",
      withDismissAction = true,
      duration = SnackbarDuration.Long
    )
    when (result) {
      SnackbarResult.ActionPerformed -> viewModel.undoClearExpiredGhRecords()
      SnackbarResult.Dismissed -> viewModel.dismissExpiredGhUndoBackup(backup.eventId)
    }
  }

  LaunchedEffect(appliedBridgeUndoBackup?.eventId) {
    val backup = appliedBridgeUndoBackup ?: return@LaunchedEffect
    snackbarHostState.currentSnackbarData?.dismiss()
    val result = snackbarHostState.showSnackbar(
      message = backup.snackbarMessage,
      actionLabel = "Undo",
      withDismissAction = true,
      duration = SnackbarDuration.Long
    )
    when (result) {
      SnackbarResult.ActionPerformed -> viewModel.undoAppliedBridge()
      SnackbarResult.Dismissed -> viewModel.dismissAppliedBridgeUndo(backup.eventId)
    }
  }

  // Always-visible floating Undo Snackbar when a Ledger record is deleted (reachable even when scrolled deep down)
  LaunchedEffect(lastDeletedRecord?.id) {
    val deleted = lastDeletedRecord ?: return@LaunchedEffect
    snackbarHostState.currentSnackbarData?.dismiss()
    val friendlyDate = com.example.ui.ClinicalDateFormatter.formatFriendlyDate(deleted.dateIso)
    val result = snackbarHostState.showSnackbar(
      message = "Deleted ${deleted.leaveType} ($friendlyDate)",
      actionLabel = "Undo",
      withDismissAction = true,
      duration = SnackbarDuration.Long
    )
    when (result) {
      SnackbarResult.ActionPerformed -> viewModel.undoLastDeletedLeave()
      SnackbarResult.Dismissed -> viewModel.dismissUndoDelete()
    }
  }

  val haptics = LocalHapticFeedback.current
  val protectLoggedDutyShifts by viewModel.protectLoggedDutyShifts.collectAsStateWithLifecycle()
  var currentTab by rememberSaveable { mutableIntStateOf(0) }
  var scrollToTopCounter by remember { mutableIntStateOf(0) }
  var scrollToTopTargetTab by remember { mutableIntStateOf(-1) }
  var calendarInitialSubMode by rememberSaveable { mutableIntStateOf(0) }
  var showAddDialog by rememberSaveable { mutableStateOf(false) }
  var addDialogPrefilledDateIso by rememberSaveable { mutableStateOf<String?>(null) }
  var showPdfExportDialog by rememberSaveable { mutableStateOf(false) }
  var showNotificationCenterDialog by rememberSaveable { mutableStateOf(false) }
  var showBiometricSettingsDialog by rememberSaveable { mutableStateOf(false) }
  var showEnterpriseSettingsDialog by rememberSaveable { mutableStateOf(false) }
  var profileRefreshTick by rememberSaveable { mutableIntStateOf(0) }

  // Scroll-aware FAB expansion: collapses to compact '+' while scrolling down so Ledger action buttons are never covered
  var isFabExtended by remember { mutableStateOf(true) }
  LaunchedEffect(currentTab, showEnterpriseSettingsDialog) {
    isFabExtended = true
  }
  val fabNestedScrollConnection = remember {
    object : NestedScrollConnection {
      override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (available.y < -10f) {
          isFabExtended = false
        } else if (available.y > 10f) {
          isFabExtended = true
        }
        return Offset.Zero
      }
    }
  }

  var isVaultLocked by rememberSaveable {
    mutableStateOf(
      if (unlockedViaFrontPageBiometrics) {
        false
      } else {
        BiometricLockManager.isBiometricLockEnabled(context)
      }
    )
  }

  val lifecycleOwner = LocalLifecycleOwner.current
  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_STOP) {
        if (BiometricLockManager.isBiometricLockEnabled(context) &&
          BiometricLockManager.isAutoLockOnBackgroundEnabled(context)
        ) {
          isVaultLocked = true
        }
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
    }
  }

  if (isVaultLocked) {
    com.example.ui.BiometricVaultLockScreen(
      userEmail = userEmail,
      onUnlocked = { isVaultLocked = false }
    )
    return
  }

  if (showEnterpriseSettingsDialog) {
    BackHandler {
      showEnterpriseSettingsDialog = false
    }
  } else if (currentTab != 0) {
    BackHandler {
      currentTab = 0
    }
  }

  Scaffold(
    contentWindowInsets = WindowInsets.safeDrawing,
    snackbarHost = {
      SnackbarHost(
        hostState = snackbarHostState,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
      ) { data ->
        Snackbar(
          shape = IosSharpButtonShape,
          containerColor = MaterialTheme.colorScheme.inverseSurface,
          contentColor = MaterialTheme.colorScheme.inverseOnSurface,
          action = data.visuals.actionLabel?.let { actionLabel ->
            {
              TextButton(
                onClick = { data.performAction() },
                modifier = Modifier.testTag("undo_expired_gh_snackbar_button")
              ) {
                Icon(
                  imageVector = Icons.Default.Restore,
                  contentDescription = actionLabel,
                  tint = MaterialTheme.colorScheme.inversePrimary,
                  modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = actionLabel,
                  color = MaterialTheme.colorScheme.inversePrimary,
                  fontWeight = FontWeight.ExtraBold
                )
              }
            }
          },
          dismissAction = if (data.visuals.withDismissAction) {
            {
              IconButton(
                onClick = { data.dismiss() },
                modifier = Modifier.testTag("dismiss_expired_gh_snackbar_button")
              ) {
                Icon(
                  imageVector = Icons.Default.Close,
                  contentDescription = "Dismiss",
                  tint = MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.8f),
                  modifier = Modifier.size(18.dp)
                )
              }
            }
          } else {
            null
          }
        ) {
          Text(
            text = data.visuals.message,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.inverseOnSurface
          )
        }
      }
    },
    topBar = {
      IosExecutiveTopBar(
        currentTab = currentTab,
        isSettingsOpen = showEnterpriseSettingsDialog,
        profileRefreshTick = profileRefreshTick,
        hasAvailableAppUpdate = availableGitHubUpdate != null,
        userEmail = userEmail,
        onOpenBiometricLock = { showBiometricSettingsDialog = true },
        onOpenNotifications = { showNotificationCenterDialog = true },
        onOpenPdfExport = { showPdfExportDialog = true },
        onOpenSettings = {
          if (availableGitHubUpdate != null && !showEnterpriseSettingsDialog) {
            showGitHubUpdateDialog = true
          } else {
            showEnterpriseSettingsDialog = !showEnterpriseSettingsDialog
          }
        },
        onOpenSettingsDirect = { showEnterpriseSettingsDialog = !showEnterpriseSettingsDialog },
        onSignOut = {
          onBiometricSessionSignOut()
          signOutUser(
            context = context,
            credentialManager = credentialManager,
            onSignOutComplete = {},
            scope = scope
          )
        }
      )
    },
    bottomBar = {
      val successState = uiState as? LeaveUiState.Success
      val selectedYearLedgerCount = successState?.allRecords?.count { it.year == successState.selectedYear } ?: 0
      val colAlertCount = successState?.colGhAuditYear?.let { it.unaccountedColCount + it.doubleClaimedCount } ?: 0
      val unusedGhCount = successState?.colGhAuditYear?.availableUnusedGhCount ?: 0
      val urgentHomeAlerts = expiryWatchdogSummary?.totalUrgentAlerts ?: 0
      IosSquircleBottomTabBar(
        selectedTab = if (showEnterpriseSettingsDialog) -1 else currentTab,
        ledgerCount = selectedYearLedgerCount,
        colAlertCount = colAlertCount,
        unusedGhCount = unusedGhCount,
        urgentAlertCount = urgentHomeAlerts,
        onSelectTab = { tappedTab ->
          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          if (!showEnterpriseSettingsDialog && tappedTab == currentTab) {
            scrollToTopTargetTab = tappedTab
            scrollToTopCounter++
            isFabExtended = true
          } else {
            showEnterpriseSettingsDialog = false
            currentTab = tappedTab
          }
        }
      )
    },
    floatingActionButton = {
      if (currentTab !in listOf(3, 5) && !showEnterpriseSettingsDialog) {
        val neu = LocalNeumorphicColors.current
        val actions = LocalFunctionalActionColors.current
        val fabInteraction = remember { MutableInteractionSource() }
        val fabPressed by fabInteraction.collectIsPressedAsState()
        val fabElevation by animateDpAsState(
          targetValue = if (fabPressed) 1.6.dp else 5.5.dp,
          animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
          label = "fab_elev"
        )
        val fabBlur by animateDpAsState(
          targetValue = if (fabPressed) 3.8.dp else 11.dp,
          animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
          label = "fab_blur"
        )
        Box(
          modifier = Modifier
            .neumorphicPressScale(fabInteraction, pressedScale = 0.962f)
            .neumorphicExtruded(
              shape = if (isFabExtended) IosSharpButtonShape else CircleShape,
              elevation = fabElevation,
              blurRadius = fabBlur,
              accentTint = actions.createPrimary,
              accentTintAlpha = 0.08f,
              showBorder = true,
              borderAlpha = if (fabPressed) 0.30f else 0.48f,
              neu = neu
            )
            .clickable(
              interactionSource = fabInteraction,
              indication = null
            ) {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              addDialogPrefilledDateIso = null
              showAddDialog = true
            }
            .padding(4.dp)
            .testTag("fab_add_leave")
        ) {
          Row(
            modifier = Modifier
              .neumorphicExtruded(
                shape = if (isFabExtended) IosSharpBadgeShape else CircleShape,
                elevation = 2.5.dp,
                blurRadius = 5.dp,
                surfaceColor = actions.createPrimary,
                showBorder = true,
                borderAlpha = 0.55f,
                neu = neu
              )
              .padding(
                horizontal = if (isFabExtended) 13.dp else 10.dp,
                vertical = if (isFabExtended) 9.dp else 10.dp
              ),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Box(
              modifier = Modifier
                .size(22.dp)
                .clip(if (isFabExtended) IosSharpMicroShape else CircleShape)
                .background(Color.White.copy(alpha = 0.22f)),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Log Leave",
                tint = Color.White,
                modifier = Modifier.size(15.dp)
              )
            }
            AnimatedVisibility(
              visible = isFabExtended,
              enter = fadeIn() + expandHorizontally(),
              exit = fadeOut() + shrinkHorizontally()
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(modifier = Modifier.width(7.dp))
                Text(
                  text = "Log Leave",
                  color = Color.White,
                  fontWeight = FontWeight.ExtraBold,
                  letterSpacing = (-0.2).sp,
                  fontSize = 12.5.sp,
                  lineHeight = 15.sp,
                  maxLines = 1,
                  softWrap = false
                )
              }
            }
          }
        }
      }
    }
  ) { innerPadding ->
    IosAmbientGlassBackdrop(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .nestedScroll(fabNestedScrollConnection)
    ) {
      Column(
        modifier = Modifier.fillMaxSize()
      ) {
        when (val state = uiState) {
        is LeaveUiState.Loading -> {
          Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
          ) {
            CircularProgressIndicator()
          }
        }
        is LeaveUiState.Error -> {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .padding(24.dp),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = state.message,
              color = MaterialTheme.colorScheme.error,
              style = MaterialTheme.typography.bodyLarge
            )
          }
        }
        is LeaveUiState.Success -> {
          AnimatedVisibility(visible = state.statusBannerMessage != null) {
            state.statusBannerMessage?.let { msg ->
              val neu = LocalNeumorphicColors.current
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 16.dp, vertical = 8.dp)
                  .neumorphicInset(
                    shape = IosSharpWellShape,
                    depth = 3.dp,
                    blurRadius = 6.dp,
                    accentTint = neu.primaryAccent,
                    accentTintAlpha = 0.08f,
                    borderColor = neu.primaryAccent.copy(alpha = 0.30f),
                    neu = neu
                  )
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Text(
                    text = msg,
                    style = MaterialTheme.typography.labelLarge,
                    color = neu.primaryAccent,
                    modifier = Modifier.weight(1f)
                  )
                  IconButton(
                    onClick = { viewModel.clearBanner() },
                    modifier = Modifier.size(28.dp)
                  ) {
                    Icon(
                      imageVector = Icons.Default.Close,
                      contentDescription = "Dismiss notification",
                      tint = neu.primaryAccent,
                      modifier = Modifier.size(16.dp)
                    )
                  }
                }
              }
            }
          }

          if (showEnterpriseSettingsDialog) {
            com.example.ui.EnterpriseSettingsPageContent(
              state = state,
              userEmail = userEmail,
              holidaySyncStatus = holidaySyncStatus,
              onTriggerHolidaySync = { customUrl -> viewModel.triggerHolidaySync(customUrl) },
              onAddLocalHolidayToRoom = { item -> viewModel.addLocalHolidayToRoom(item) },
              onSelectYear = { yr -> viewModel.selectYear(yr) },
              onOpenPdfExport = { showPdfExportDialog = true },
              onOpenNotificationCenter = { showNotificationCenterDialog = true },
              onLockVaultNow = {
                showEnterpriseSettingsDialog = false
                isVaultLocked = true
              },
              onSignOut = {
                showEnterpriseSettingsDialog = false
                onBiometricSessionSignOut()
                signOutUser(
                  context = context,
                  credentialManager = credentialManager,
                  onSignOutComplete = {},
                  scope = scope
                )
              },
              onShowStatusBanner = { msg -> viewModel.showBannerMessage(msg) },
              onProfileUpdated = {
                profileRefreshTick++
                viewModel.syncOptimizerSettingsFromStore()
              },
              onClose = {
                viewModel.syncOptimizerSettingsFromStore()
                showEnterpriseSettingsDialog = false
              }
            )
          } else Crossfade(
            targetState = currentTab,
            animationSpec = tween(durationMillis = 160),
            label = "main_tab_crossfade"
          ) { activeTab ->
            when (activeTab) {
            0 -> OverviewTabScreen(
              state = state,
              onSelectYear = { viewModel.selectYear(it) },
              onNavigateToTab = { currentTab = it },
              onOpenAddDialog = {
                addDialogPrefilledDateIso = null
                showAddDialog = true
              },
              onApplyBridge = { viewModel.applySmartBridgeToLedger(it) },
              onOpenPdfExportModal = { showPdfExportDialog = true },
              onQuickLogLeave = { type, date, notes ->
                viewModel.addLeave(
                  leaveType = type,
                  dateIso = date,
                  pairedDateIso = "",
                  notes = notes
                )
              },
              onOpenHolidayDashboard = {
                calendarInitialSubMode = 2
                currentTab = 4
              },
              onCommitBurnDownSlots = { slots ->
                viewModel.commitBurnDownSuggestions(slots)
              },
              onShowStatusBanner = { msg -> viewModel.showBannerMessage(msg) },
              onLogDualDutyAndCol = { dutyDate, colDate, dutyNotes ->
                viewModel.logDualHolidayDutyAndCol(dutyDate, colDate, dutyNotes)
              },
              expiryWatchdog = expiryWatchdogSummary,
              unclaimedGhCandidates = unclaimedGhColCandidates,
              clearedLapsedColKeys = clearedLapsedColKeys,
              onOptimizeExpiringCol = { item ->
                viewModel.triggerOptimizerDeepLink(
                  "Consume expiring GH Worked ${item.ghDateIso} FIFO COL before ${item.expiryDateIso}"
                )
                currentTab = 3
              },
              onOpenPaperworkAlert = { alert ->
                viewModel.openWorkflowForRecord(alert.recordId)
                currentTab = 1
              },
              onClaimGhColCandidate = { candidate ->
                viewModel.claimGhColFromDutyShift(candidate)
              },
              onClearLapsedCol = { item ->
                viewModel.clearLapsedColItem(item)
              },
              onClearAllLapsedCols = { items ->
                viewModel.clearAllLapsedColItems(items)
              },
              onRestoreArchivedLapsedCols = {
                viewModel.restoreArchivedLapsedCols()
              },
              isClearingLapsedCols = isClearingExpiredGh,
              dutyShifts = dutyShifts,
              scrollToTopTrigger = if (scrollToTopTargetTab == 0) scrollToTopCounter else 0
            )
            1 -> LedgerTabScreen(
              state = state,
              onSelectYear = { viewModel.selectYear(it) },
              onSelectCategory = { viewModel.selectCategory(it) },
              onDeleteRecord = { viewModel.deleteLeave(it) },
              onOpenAddDialog = {
                addDialogPrefilledDateIso = null
                showAddDialog = true
              },
              onImportCsvRows = { rows ->
                viewModel.importCsvRowsToLedger(rows, state.allRecords)
              },
              onShowStatusBanner = { msg -> viewModel.showBannerMessage(msg) },
              lastDeletedRecord = null,
              onDeleteWithUndo = { rec ->
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                viewModel.deleteLeaveWithUndo(rec)
              },
              onUndoDelete = { viewModel.undoLastDeletedLeave() },
              onDismissUndo = { viewModel.dismissUndoDelete() },
              onUpdateRecord = { updated -> viewModel.updateExistingLeaveRecord(updated) },
              onQuickLogLeave = { type, date, notes ->
                viewModel.addLeave(
                  leaveType = type,
                  dateIso = date,
                  pairedDateIso = "",
                  notes = notes
                )
              },
              onScrubDuplicates = {
                viewModel.scrubExistingDuplicatesFromLedger(state.allRecords)
              },
              workflowsByRecordId = leaveWorkflowsByRecordId,
              pendingWorkflowRecordId = pendingWorkflowRecordId,
              onConsumePendingWorkflowRecord = { viewModel.consumePendingWorkflowRecord() },
              onSaveWorkflow = { meta, feedback -> viewModel.saveLeaveWorkflow(meta, feedback) },
              onAttachSlipUri = { recId, uri -> viewModel.attachSanctionSlipPhoto(recId, uri) },
              onRemoveSlip = { recId -> viewModel.removeSanctionSlipPhoto(recId) },
              scrollToTopTrigger = if (scrollToTopTargetTab == 1) scrollToTopCounter else 0
            )
            2 -> ColGhAuditTabScreen(
              state = state,
              onSelectYear = { viewModel.selectYear(it) },
              onPairColWithGh = { colId, ghDate ->
                viewModel.pairColWithGhWorked(colId, ghDate, state.allRecords)
              },
              onAutoReconcileYear = { targetYr ->
                viewModel.autoReconcileAllColWithGhWorked(state.allRecords, targetYr)
              },
              onAvailUnusedGhAsCol = { newColDate, ghRec, notes ->
                viewModel.logNewColAgainstUnusedGh(newColDate, ghRec, notes)
              },
              onOpenPdfExportModal = { showPdfExportDialog = true },
              onLogDualDutyAndCol = { dutyDate, colDate, dutyNotes ->
                viewModel.logDualHolidayDutyAndCol(dutyDate, colDate, dutyNotes)
              },
              onShowStatusBanner = { msg -> viewModel.showBannerMessage(msg) },
              expiryWatchdog = expiryWatchdogSummary,
              unclaimedGhCandidates = unclaimedGhColCandidates,
              clearedLapsedColKeys = clearedLapsedColKeys,
              onOptimizeExpiringCol = { item ->
                viewModel.triggerOptimizerDeepLink(
                  "Consume expiring GH Worked ${item.ghDateIso} FIFO COL before ${item.expiryDateIso}"
                )
                currentTab = 3
              },
              onClaimGhColCandidate = { candidate ->
                viewModel.claimGhColFromDutyShift(candidate)
              },
              onClearLapsedCol = { item ->
                viewModel.clearLapsedColItem(item)
              },
              onClearAllLapsedCols = { items ->
                viewModel.clearAllLapsedColItems(items)
              },
              onRestoreArchivedLapsedCols = {
                viewModel.restoreArchivedLapsedCols()
              },
              isClearingLapsedCols = isClearingExpiredGh,
              scrollToTopTrigger = if (scrollToTopTargetTab == 2) scrollToTopCounter else 0
            )
            3 -> OptimizerTabScreen(
              state = state,
              aiRecommendationState = aiRecommendationState,
              onGenerateAiRecommendations = { focusGoal ->
                viewModel.generateAiLeaveRecommendations(focusGoal, state)
              },
              onRunCustomRange = { start, end ->
                viewModel.runCustomRangeAnalysis(start, end, state.summary2026)
              },
              onApplyBridge = { viewModel.applySmartBridgeToLedger(it) },
              onOpenNotificationCenter = { showNotificationCenterDialog = true },
              onShowStatusBanner = { msg -> viewModel.showBannerMessage(msg) },
              onCommitDraftLeaves = { draft -> viewModel.commitBuilderDraftToLedger(draft) },
              holidaySyncStatus = holidaySyncStatus,
              onTriggerHolidaySync = { customUrl -> viewModel.triggerHolidaySync(customUrl) },
              onAddLocalHolidayToRoom = { item -> viewModel.addLocalHolidayToRoom(item) },
              onQuickLogLeave = { type, date, notes ->
                viewModel.addLeave(
                  leaveType = type,
                  dateIso = date,
                  pairedDateIso = "",
                  notes = notes
                )
              },
              onCommitBurnDownSlots = { slots ->
                viewModel.commitBurnDownSuggestions(slots)
              },
              onCommitSimulatedWorkingDays = { cat, workingDates, notes ->
                viewModel.addWorkingDaysOnlyLeaveBatch(
                  leaveType = cat.code,
                  workingDateIsos = workingDates,
                  pairedDateIso = "",
                  notes = notes,
                  isHalfDay = false
                )
              },
              optimizerConstraints = optimizerConstraints,
              onUpdateOptimizerConstraints = { updated -> viewModel.updateOptimizerConstraints(updated) },
              tentativeHolds = tentativeHolds,
              deepLinkGoalHint = optimizerDeepLinkGoal,
              onConsumeDeepLink = { viewModel.consumeOptimizerDeepLink() },
              onApplyPortfolio = { recs -> viewModel.applyPortfolioToLedger(recs) },
              onToggleTentativeHold = { rec -> viewModel.toggleTentativeHoldForBridge(rec) },
              onSimulateInBuilder = { rec -> viewModel.simulateRecInBuilder(rec) },
              pendingBuilderPreload = builderPreloadRequest,
              onBuilderPreloadConsumed = { viewModel.consumeBuilderPreload() },
              dutyShifts = dutyShifts,
              protectLoggedDutyShifts = protectLoggedDutyShifts,
              onToggleProtectLoggedDutyShifts = { enabled -> viewModel.toggleProtectLoggedDutyShifts(enabled) },
              onToggleBlockedDate = { dateIso -> viewModel.toggleBlockedDate(dateIso) },
              onSetPinnedDate = { dateIso, pinType -> viewModel.setPinnedDate(dateIso, pinType) },
              onTogglePlannedWorkHoliday = { dateIso -> viewModel.togglePlannedWorkHoliday(dateIso) },
              onClearSteeringOverrides = { viewModel.clearAllSteeringOverrides() },
              onRecalibrateStrategy = { isGeminiActive, focusGoal ->
                viewModel.recalibrateOptimizerStrategy(
                  runGemini = isGeminiActive,
                  state = state,
                  focusGoal = focusGoal
                )
              },
              scrollToTopTrigger = if (scrollToTopTargetTab == 3) scrollToTopCounter else 0
            )
            4 -> IosCalendarTabScreen(
              state = state,
              onSelectYear = { viewModel.selectYear(it) },
              onQuickLogLeave = { type, date, notes ->
                viewModel.addLeave(
                  leaveType = type,
                  dateIso = date,
                  pairedDateIso = "",
                  notes = notes
                )
              },
              onOpenFullAddDialog = { prefilledIso ->
                addDialogPrefilledDateIso = prefilledIso
                showAddDialog = true
              },
              onCommitDraftLeaves = { draft -> viewModel.commitBuilderDraftToLedger(draft) },
              holidaySyncStatus = holidaySyncStatus,
              onTriggerHolidaySync = { customUrl -> viewModel.triggerHolidaySync(customUrl) },
              onAddLocalHolidayToRoom = { item -> viewModel.addLocalHolidayToRoom(item) },
              initialSubMode = calendarInitialSubMode,
              onApplyBridge = { viewModel.applySmartBridgeToLedger(it) },
              tentativeHolds = tentativeHolds,
              onPromoteTentativeHold = { hold -> viewModel.promoteTentativeHoldToLedger(hold) },
              onClearTentativeHold = { dateIso -> viewModel.clearTentativeHold(dateIso) },
              pendingBuilderPreload = builderPreloadRequest,
              onBuilderPreloadConsumed = { viewModel.consumeBuilderPreload() },
              dutyShifts = dutyShifts,
              onAddDutyShift = { dateIso, shiftType, note ->
                viewModel.addDutyShift(dateIso, shiftType, note)
              },
              onAddRecurringWeeklyShift = { year, month, dow, shiftType, note ->
                viewModel.addRecurringMonthlyDutyShifts(year, month, dow, shiftType, note)
              },
              onDeleteDutyShift = { shiftId -> viewModel.deleteDutyShift(shiftId) },
              onClaimGhCol = { candidate -> viewModel.claimGhColFromDutyShift(candidate) },
              scrollToTopTrigger = if (scrollToTopTargetTab == 4) scrollToTopCounter else 0
            )
            5 -> AiAdvisorChatTabScreen(
              leaveState = state,
              chatViewModel = aiChatViewModel
            )
            }
          }

          if (showAddDialog) {
            AddLeaveRecordDialog(
              initialYear = state.selectedYear,
              initialDateIso = addDialogPrefilledDateIso,
              unusedGhRecords = state.colGhAuditYear.unusedGhRecords,
              existingRecords = state.allRecords,
              onDismiss = {
                showAddDialog = false
                addDialogPrefilledDateIso = null
              },
              onConfirm = { type, startDate, endDate, paired, notes, status, isHalf ->
                viewModel.addLeaveEntrySpell(
                  leaveType = type,
                  startDate = startDate,
                  endDate = endDate,
                  status = status,
                  pairedDutyDate = paired,
                  reason = notes,
                  isHalfDay = isHalf
                )
                showAddDialog = false
                addDialogPrefilledDateIso = null
              },
              onConfirmWorkingDaysOnly = { type, workingDates, paired, notes, isHalf ->
                viewModel.addWorkingDaysOnlyLeaveBatch(
                  leaveType = type,
                  workingDateIsos = workingDates,
                  pairedDateIso = paired,
                  notes = notes,
                  isHalfDay = isHalf
                )
                showAddDialog = false
                addDialogPrefilledDateIso = null
              }
            )
          }
          if (showPdfExportDialog) {
            com.example.ui.OfficialPdfExportDialog(
              state = state,
              onDismiss = { showPdfExportDialog = false },
              onExportSuccessMessage = { msg ->
                viewModel.showBannerMessage(msg)
              }
            )
          }
          if (showNotificationCenterDialog) {
            com.example.ui.SmartNotificationCenterDialog(
              state = state,
              aiState = aiRecommendationState,
              onDismiss = { showNotificationCenterDialog = false },
              onApplyBridge = { viewModel.applySmartBridgeToLedger(it) },
              onShowStatusBanner = { msg -> viewModel.showBannerMessage(msg) },
              onOptimizeInAi = { goalHint ->
                showEnterpriseSettingsDialog = false
                currentTab = 3
                viewModel.triggerOptimizerDeepLink(goalHint)
              }
            )
          }
          if (showBiometricSettingsDialog) {
            com.example.ui.BiometricSecuritySettingsDialog(
              onDismiss = { showBiometricSettingsDialog = false },
              onLockAppNow = { isVaultLocked = true },
              onShowStatusBanner = { msg -> viewModel.showBannerMessage(msg) }
            )
          }
          if (showGitHubUpdateDialog) {
            availableGitHubUpdate?.let { updateInfo ->
              com.example.ui.GitHubReleaseNotesUpdateDialog(
                update = updateInfo,
                onDownloadNow = {
                  val targetUrl = updateInfo.directApkDownloadUrl.ifBlank { updateInfo.releasePageUrl }
                  if (targetUrl.isNotBlank()) {
                    val downloadedApk = com.example.domain.GitHubAppUpdaterService.markUpdateDownloadedAndOpenUrl(
                      context = context,
                      apkOrReleaseUrl = targetUrl,
                      syncedVersionId = updateInfo.latestCommitShaShort,
                      versionLabel = updateInfo.remoteVersionLabel
                    )
                    viewModel.showBannerMessage(
                      if (downloadedApk) {
                        "Downloading APK (${updateInfo.remoteVersionLabel}) from GitHub Releases..."
                      } else {
                        "Opened GitHub Release (${updateInfo.remoteVersionLabel})"
                      }
                    )
                  }
                  showGitHubUpdateDialog = false
                  availableGitHubUpdate = null
                },
                onDismissLater = {
                  com.example.domain.GitHubAppUpdaterService.dismissSilentUpdateNotice(
                    context = context,
                    remoteVersionLabel = updateInfo.remoteVersionLabel
                  )
                  showGitHubUpdateDialog = false
                  availableGitHubUpdate = null
                  showEnterpriseSettingsDialog = true
                }
              )
            }
          }
        }
      }
      }

      // Soft Clay Scroll-Horizon Vignettes (14.dp top & bottom dissolves so scrolling cards never hard-clip)
      val horizonClay = LocalNeumorphicColors.current.baseBg
      Box(
        modifier = Modifier
          .align(Alignment.TopCenter)
          .fillMaxWidth()
          .height(14.dp)
          .background(
            Brush.verticalGradient(
              colors = listOf(
                horizonClay.copy(alpha = 0.94f),
                horizonClay.copy(alpha = 0.36f),
                Color.Transparent
              )
            )
          )
      )
      Box(
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .fillMaxWidth()
          .height(14.dp)
          .background(
            Brush.verticalGradient(
              colors = listOf(
                Color.Transparent,
                horizonClay.copy(alpha = 0.36f),
                horizonClay.copy(alpha = 0.94f)
              )
            )
          )
      )
    }
  }
}

@Composable
private fun IosExecutiveTopBar(
  currentTab: Int,
  isSettingsOpen: Boolean = false,
  profileRefreshTick: Int = 0,
  hasAvailableAppUpdate: Boolean = false,
  userEmail: String,
  onOpenBiometricLock: () -> Unit,
  onOpenNotifications: () -> Unit,
  onOpenPdfExport: () -> Unit,
  onOpenSettings: () -> Unit,
  onOpenSettingsDirect: () -> Unit = onOpenSettings,
  onSignOut: () -> Unit
) {
  val context = LocalContext.current
  val activeThemeMode = LocalAppThemeMode.current
  val officerHeaderSubtitle = remember(profileRefreshTick) {
    val collegeRaw = com.example.ui.HodProfileSettingsStore.getCollege(context)
      .substringBefore(",")
      .trim()
    when {
      collegeRaw.contains("Erode Medical", ignoreCase = true) -> "GEMC&H • SYNCED"
      collegeRaw.length > 16 -> "${collegeRaw.take(15).uppercase()}… • SYNCED"
      else -> "${collegeRaw.uppercase()} • SYNCED"
    }
  }
  val title = if (isSettingsOpen) {
    "Settings & Sync"
  } else when (currentTab) {
    0 -> "Executive Desk"
    1 -> "Leave Ledger"
    2 -> "COL ↔ GH Audit"
    3 -> "Bridge Planner"
    4 -> "Leave Calendar"
    else -> "Gemini Advisor"
  }

  val neu = LocalNeumorphicColors.current
  val haptics = LocalHapticFeedback.current

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .background(neu.baseBg)
      .statusBarsPadding()
  ) {
    // Spacious, zero-truncation ui-neumorphism Executive Header Row
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      // Left: Compact 3D Extruded Emblem Orb + Full Unclipped Title & Living Breathing LED Sync Subtitle
      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        val emblemInteraction = remember { MutableInteractionSource() }
        val emblemPressed by emblemInteraction.collectIsPressedAsState()
        val emblemElev by animateDpAsState(
          targetValue = if (emblemPressed) 1.3.dp else 4.dp,
          animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
          label = "top_emblem_elev"
        )
        Box(
          modifier = Modifier
            .size(40.dp)
            .neumorphicPressScale(emblemInteraction, pressedScale = 0.94f)
            .neumorphicExtruded(
              shape = CircleShape,
              elevation = emblemElev,
              blurRadius = if (emblemPressed) 3.dp else 8.dp,
              neu = neu
            )
            .clickable(
              interactionSource = emblemInteraction,
              indication = null
            ) {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onOpenBiometricLock()
            },
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Default.LocalHospital,
            contentDescription = "TN MedLeave Pro Emblem",
            tint = neu.primaryAccent,
            modifier = Modifier.size(19.dp)
          )
        }

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            fontSize = 17.5.sp,
            lineHeight = 21.sp,
            letterSpacing = (-0.4).sp,
            fontWeight = FontWeight.ExtraBold,
            color = neu.textPrimary,
            maxLines = 1,
            softWrap = false,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
          )
          Spacer(modifier = Modifier.height(1.dp))
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
          ) {
            BreathingTelemetryDot(
              color = EmeraldOptimal,
              dotSize = 6.dp
            )
            Text(
              text = "IFHRMS • $officerHeaderSubtitle",
              fontFamily = com.example.ui.theme.JetBrainsMonoFontFamily,
              color = neu.textSecondary,
              fontSize = 9.sp,
              lineHeight = 11.sp,
              letterSpacing = 0.35.sp,
              fontWeight = FontWeight.ExtraBold,
              maxLines = 1,
              softWrap = false,
              overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
          }
        }
      }

      Spacer(modifier = Modifier.width(8.dp))

      // Right: 4 Uniform 36dp Circular 3D Orbs with physical press-depression physics
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        // 1. PDF Export Orb
        TopBarTactileOrb(
          icon = Icons.Default.PictureAsPdf,
          contentDescription = "Export Official PDF Report",
          tint = neu.primaryAccent,
          onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onOpenPdfExport()
          },
          modifier = Modifier.testTag("top_bar_pdf_export_button")
        )

        // 2. Cloud Sync & Push Alerts Orb
        TopBarTactileOrb(
          icon = Icons.Default.CloudDone,
          contentDescription = "Cloud Sync & Push Alerts",
          tint = EmeraldOptimal,
          onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onOpenNotifications()
          },
          modifier = Modifier.testTag("top_bar_notifications_button")
        )

        // 3. Theme Cycle Orb
        TopBarTactileOrb(
          icon = if (neu.isDark) Icons.Default.AutoAwesome else Icons.Default.DarkMode,
          contentDescription = "Cycle Theme (${activeThemeMode.shortBadge})",
          tint = neu.primaryAccent,
          onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            val nextMode = when (activeThemeMode) {
              AppThemeMode.SKY_WHITE -> AppThemeMode.WHITE_CLINICAL
              AppThemeMode.WHITE_CLINICAL -> AppThemeMode.DARK_OBSIDIAN
              AppThemeMode.DARK_OBSIDIAN -> AppThemeMode.SKY_WHITE
            }
            AppThemeController.setThemeMode(context, nextMode)
          },
          modifier = Modifier.testTag("top_bar_quick_theme_pill")
        )

        // 4. Settings Gear Orb (with calm breathing GitHub update indicator when a newer release exists)
        val settingsInteraction = remember { MutableInteractionSource() }
        val settingsPressed by settingsInteraction.collectIsPressedAsState()
        val settingsElev by animateDpAsState(
          targetValue = if (settingsPressed) 1.2.dp else 3.5.dp,
          animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
          label = "top_settings_elev"
        )
        Box(modifier = Modifier.size(36.dp)) {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .neumorphicPressScale(settingsInteraction, pressedScale = 0.93f)
              .then(
                if (isSettingsOpen) {
                  Modifier.neumorphicInset(
                    shape = CircleShape,
                    depth = 3.5.dp,
                    blurRadius = 7.dp,
                    neu = neu
                  )
                } else {
                  Modifier.neumorphicExtruded(
                    shape = CircleShape,
                    elevation = settingsElev,
                    blurRadius = if (settingsPressed) 2.8.dp else 7.dp,
                    neu = neu
                  )
                }
              )
              .clickable(
                interactionSource = settingsInteraction,
                indication = null
              ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                if (hasAvailableAppUpdate && !isSettingsOpen) {
                  onOpenSettings()
                } else {
                  onOpenSettingsDirect()
                }
              }
              .testTag("top_bar_settings_button"),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Default.Settings,
              contentDescription = if (hasAvailableAppUpdate) {
                "Settings — App Update Available"
              } else {
                "Enterprise Settings, Security & Sign Out"
              },
              tint = if (hasAvailableAppUpdate) EmeraldOptimal else neu.primaryAccent,
              modifier = Modifier.size(16.dp)
            )
          }

          if (hasAvailableAppUpdate && !isSettingsOpen) {
            BreathingTelemetryDot(
              color = EmeraldOptimal,
              dotSize = 7.5.dp,
              borderColor = neu.baseBg,
              modifier = Modifier
                .align(Alignment.TopEnd)
                .testTag("settings_update_badge_dot")
            )
          }
        }
      }
    }
  }
}

@Composable
private fun TopBarTactileOrb(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  contentDescription: String,
  tint: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val neu = LocalNeumorphicColors.current
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val dynamicElev by animateDpAsState(
    targetValue = if (isPressed) 1.1.dp else 3.5.dp,
    animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
    label = "orb_elev"
  )
  val dynamicBlur by animateDpAsState(
    targetValue = if (isPressed) 2.6.dp else 7.dp,
    animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
    label = "orb_blur"
  )
  Box(
    modifier = modifier
      .size(36.dp)
      .neumorphicPressScale(interactionSource, pressedScale = 0.93f)
      .neumorphicExtruded(
        shape = CircleShape,
        elevation = dynamicElev,
        blurRadius = dynamicBlur,
        neu = neu
      )
      .clickable(
        interactionSource = interactionSource,
        indication = null,
        onClick = onClick
      ),
    contentAlignment = Alignment.Center
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      tint = tint,
      modifier = Modifier.size(16.dp)
    )
  }
}

@Composable
private fun IosSquircleBottomTabBar(
  selectedTab: Int,
  ledgerCount: Int = 0,
  colAlertCount: Int = 0,
  unusedGhCount: Int = 0,
  urgentAlertCount: Int = 0,
  onSelectTab: (Int) -> Unit
) {
  val neu = LocalNeumorphicColors.current
  val tileShape = RoundedCornerShape(16.dp)

  val tabs = listOf(
    Triple(0, "Home", Icons.Default.Dashboard),
    Triple(1, "Ledger", Icons.Default.EventNote),
    Triple(2, "COL & GH", Icons.Default.FactCheck),
    Triple(3, "Optimizer", Icons.Default.AutoAwesome),
    Triple(4, "Calendar", Icons.Default.CalendarMonth),
    Triple(5, "Advisor", Icons.Default.Psychology)
  )

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .background(neu.baseBg)
      .navigationBarsPadding()
      .padding(start = 10.dp, end = 10.dp, top = 6.dp, bottom = 8.dp),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    // Sculpted 3D Neumorphic Bottom Dock with Machined Press Physics, Active Micro-Lift & Accent Lip
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(7.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      tabs.forEach { (index, label, icon) ->
        val isSelected = selectedTab == index
        val interactionSource = remember { MutableInteractionSource() }
        val isPressed by interactionSource.collectIsPressedAsState()

        val iconColor by animateColorAsState(
          targetValue = if (isSelected) neu.primaryAccent else neu.textSecondary,
          animationSpec = spring(),
          label = "dock_icon_color_$index"
        )
        val labelColor by animateColorAsState(
          targetValue = if (isSelected) neu.primaryAccent else neu.textPrimary.copy(alpha = 0.85f),
          animationSpec = spring(),
          label = "dock_label_color_$index"
        )
        val iconScale by animateFloatAsState(
          targetValue = if (isSelected) 1.09f else 1.0f,
          animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
          label = "dock_icon_scale_$index"
        )
        val indicatorWidth by animateDpAsState(
          targetValue = if (isSelected) 18.dp else 0.dp,
          animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f),
          label = "dock_lip_w_$index"
        )
        val indicatorAlpha by animateFloatAsState(
          targetValue = if (isSelected) 1f else 0f,
          animationSpec = tween(durationMillis = 180),
          label = "dock_lip_alpha_$index"
        )
        val tileElev by animateDpAsState(
          targetValue = if (isPressed) 1.3.dp else 4.2.dp,
          animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
          label = "dock_elev_$index"
        )

        val badgeInfo: Pair<String, Color>? = when (index) {
          1 -> if (ledgerCount > 0) "${ledgerCount.coerceAtMost(99)}" to neu.primaryAccent else null
          2 -> when {
            colAlertCount > 0 -> "${colAlertCount.coerceAtMost(99)}" to Color(0xFFDC2626)
            unusedGhCount > 0 -> "+${unusedGhCount.coerceAtMost(9)}" to EmeraldOptimal
            else -> null
          }
          else -> null
        }

        Box(
          modifier = Modifier
            .weight(1f)
            .height(58.dp)
            .neumorphicPressScale(interactionSource, pressedScale = 0.955f)
            .then(
              if (isSelected) {
                Modifier.neumorphicInset(
                  shape = tileShape,
                  depth = 4.5.dp,
                  blurRadius = 9.dp,
                  borderColor = neu.primaryAccent.copy(alpha = 0.35f),
                  neu = neu
                )
              } else {
                Modifier.neumorphicExtruded(
                  shape = tileShape,
                  elevation = tileElev,
                  blurRadius = if (isPressed) 3.2.dp else 8.5.dp,
                  neu = neu
                )
              }
            )
            .clickable(
              interactionSource = interactionSource,
              indication = null
            ) { onSelectTab(index) }
            .testTag("bottom_tab_$index"),
          contentAlignment = Alignment.Center
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.padding(horizontal = 2.dp, vertical = 4.dp)
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
              Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconColor,
                modifier = Modifier
                  .size(18.dp)
                  .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                  }
              )
              if (badgeInfo != null) {
                val (badgeText, badgeColor) = badgeInfo
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(5.dp))
                    .background(badgeColor)
                    .padding(horizontal = 3.5.dp, vertical = 1.dp)
                    .testTag("bottom_tab_badge_$index"),
                  contentAlignment = Alignment.Center
                ) {
                  Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = JetBrainsMonoFontFamily,
                    color = Color.White,
                    fontSize = 8.sp,
                    lineHeight = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    softWrap = false
                  )
                }
              }
            }
            Text(
              text = label,
              style = MaterialTheme.typography.labelLarge,
              color = labelColor,
              fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
              fontSize = 9.5.sp,
              lineHeight = 11.sp,
              letterSpacing = (-0.15).sp,
              maxLines = 1,
              softWrap = false,
              overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
          }

          // Sleek glowing accent indicator lip nestled along the bottom rim of the active slot
          if (indicatorAlpha > 0.02f) {
            Box(
              modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 3.5.dp)
                .width(indicatorWidth)
                .height(2.4.dp)
                .graphicsLayer { alpha = indicatorAlpha }
                .clip(CircleShape)
                .background(neu.primaryAccent)
            )
          }

          // Urgent Expiry Watchdog breathing indicator dot on Home tab
          if (index == 0 && urgentAlertCount > 0) {
            BreathingTelemetryDot(
              color = Color(0xFFDC2626),
              dotSize = 6.5.dp,
              borderColor = neu.baseBg,
              modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 3.dp, end = 4.dp)
                .testTag("home_tab_alert_dot")
            )
          }
        }
      }
    }
  }
}
