package com.example.ui

import android.Manifest
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.data.InitialLeaveSeedData
import com.example.data.TnHolidayItem
import com.example.data.local.LocalHolidayRepository
import com.example.data.local.TnHolidayDatabase
import com.example.domain.BiometricLockManager
import com.example.domain.CalendarIcsSyncService
import com.example.domain.ElMasterPassbookEngine
import com.example.domain.ExecutiveDigestShareService
import com.example.domain.GitHubAppUpdaterService
import com.example.domain.GitHubUpdateCheckResult
import com.example.domain.HolidaySyncStatus
import com.example.domain.LeaveNotificationHelper
import com.example.domain.LedgerEnrichmentStore
import com.example.domain.RemoteConfigHolidaySnapshot
import com.example.domain.TnHolidayBackgroundSyncService
import com.example.domain.TnHolidayRemoteConfigService
import com.example.domain.TnHolidays2027Catalog
import com.example.ui.theme.ActionButtonRole
import com.example.ui.theme.AppThemeController
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.BadgeClGreen
import com.example.ui.theme.BadgeColCyan
import com.example.ui.theme.BadgeOnDutyBlue
import com.example.ui.theme.BadgePlGold
import com.example.ui.theme.BadgeRhSlate
import com.example.ui.theme.EmeraldOptimal
import com.example.ui.theme.IosSharpBadgeShape
import com.example.ui.theme.IosSharpButtonShape
import com.example.ui.theme.IosSharpCardShape
import com.example.ui.theme.IosSharpMicroShape
import com.example.ui.theme.IosSharpWellShape
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalAppThemeMode
import com.example.ui.theme.LocalFunctionalActionColors
import com.example.ui.theme.LocalNeumorphicColors
import com.example.ui.theme.StatusAlertRed
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.launch

object HodProfileSettingsStore {
  private const val PREFS_NAME = "hod_profile_settings_prefs"
  private const val KEY_OFFICER_NAME = "officer_name"
  private const val KEY_DESIGNATION = "designation"
  private const val KEY_DEPARTMENT = "department"
  private const val KEY_COLLEGE = "college"
  private const val KEY_IFHRMS_ID = "ifhrms_id"
  private const val KEY_DEFAULT_START_YEAR = "default_start_year"
  private const val KEY_EXTERNAL_CALENDAR_FEED_URL = "external_calendar_feed_url"
  private const val KEY_AUTO_SYNC_ON_LAUNCH = "auto_sync_on_launch"
  private const val KEY_CLOUD_FIRESTORE_SYNC = "cloud_firestore_sync"
  private const val KEY_ENFORCE_10_DAY_CAP = "enforce_10_day_cap"
  private const val KEY_ENFORCE_FIFO_COL = "enforce_fifo_col"
  private const val KEY_INCLUDE_SATURDAY_BRIDGE = "include_saturday_bridge"
  private const val KEY_PROTECTED_OPD_DAYS = "protected_opd_days"
  private const val KEY_SAFETY_CL_RESERVE = "safety_cl_reserve_default"

  fun getOfficerName(context: Context): String {
    val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getString(KEY_OFFICER_NAME, "Dr. P. Kasikrishnaraja") ?: "Dr. P. Kasikrishnaraja"
    return if (raw == "Dr. Kasi, MD (Psychiatry)" || raw == "Dr. Kasi, M.D. (Psychiatry)") {
      "Dr. P. Kasikrishnaraja"
    } else raw
  }

  fun getDesignation(context: Context): String {
    val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getString(KEY_DESIGNATION, "Associate Professor") ?: "Associate Professor"
    return if (raw == "Professor & HOD") "Associate Professor" else raw
  }

  fun getDepartment(context: Context): String =
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getString(KEY_DEPARTMENT, "Department of Psychiatry") ?: "Department of Psychiatry"

  fun getCollege(context: Context): String {
    val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getString(KEY_COLLEGE, "Government Erode Medical College and Hospital")
      ?: "Government Erode Medical College and Hospital"
    return if (raw == "Govt. Erode Medical College & Hospital, Perundurai") {
      "Government Erode Medical College and Hospital"
    } else raw
  }

  fun getIfhrmsId(context: Context): String =
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getString(KEY_IFHRMS_ID, "TN-MES-PSYCH-HOD-01") ?: "TN-MES-PSYCH-HOD-01"

  fun getDefaultYearOnLaunch(context: Context): Long =
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getLong(KEY_DEFAULT_START_YEAR, 2026L)

  fun getExternalCalendarFeedUrl(context: Context): String =
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getString(
        KEY_EXTERNAL_CALENDAR_FEED_URL,
        "https://date.nager.at/api/v3/PublicHolidays/2027/IN"
      ) ?: "https://date.nager.at/api/v3/PublicHolidays/2027/IN"

  fun setExternalCalendarFeedUrl(context: Context, url: String) {
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putString(KEY_EXTERNAL_CALENDAR_FEED_URL, url.trim())
      .apply()
  }

  fun isAutoSyncOnLaunchEnabled(context: Context): Boolean =
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getBoolean(KEY_AUTO_SYNC_ON_LAUNCH, true)

  fun setAutoSyncOnLaunchEnabled(context: Context, enabled: Boolean) {
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putBoolean(KEY_AUTO_SYNC_ON_LAUNCH, enabled)
      .apply()
  }

  fun isCloudFirestoreSyncEnabled(context: Context): Boolean =
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getBoolean(KEY_CLOUD_FIRESTORE_SYNC, true)

  fun setCloudFirestoreSyncEnabled(context: Context, enabled: Boolean) {
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putBoolean(KEY_CLOUD_FIRESTORE_SYNC, enabled)
      .apply()
  }

  fun isEnforce10DayCapEnabled(context: Context): Boolean =
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getBoolean(KEY_ENFORCE_10_DAY_CAP, true)

  fun setEnforce10DayCapEnabled(context: Context, enabled: Boolean) {
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putBoolean(KEY_ENFORCE_10_DAY_CAP, enabled)
      .apply()
  }

  fun isEnforceFifoColEnabled(context: Context): Boolean =
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getBoolean(KEY_ENFORCE_FIFO_COL, true)

  fun setEnforceFifoColEnabled(context: Context, enabled: Boolean) {
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putBoolean(KEY_ENFORCE_FIFO_COL, enabled)
      .apply()
  }

  fun isIncludeSaturdayBridgeEnabled(context: Context): Boolean =
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getBoolean(KEY_INCLUDE_SATURDAY_BRIDGE, true)

  fun setIncludeSaturdayBridgeEnabled(context: Context, enabled: Boolean) {
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putBoolean(KEY_INCLUDE_SATURDAY_BRIDGE, enabled)
      .apply()
  }

  fun getProtectedOpdDays(context: Context): Set<DayOfWeek> {
    val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getString(KEY_PROTECTED_OPD_DAYS, "")
      .orEmpty()
    if (raw.isBlank()) return emptySet()
    return raw.split(",")
      .mapNotNull { token -> runCatching { DayOfWeek.valueOf(token.trim()) }.getOrNull() }
      .toSet()
  }

  fun setProtectedOpdDays(context: Context, days: Set<DayOfWeek>) {
    val serialized = days.sortedBy { it.value }.joinToString(",") { it.name }
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putString(KEY_PROTECTED_OPD_DAYS, serialized)
      .apply()
  }

  fun getSafetyClReserveDefault(context: Context): Double {
    val stored = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getFloat(KEY_SAFETY_CL_RESERVE, 0f)
    return stored.toDouble().coerceIn(0.0, 6.0)
  }

  fun setSafetyClReserveDefault(context: Context, reserve: Double) {
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putFloat(KEY_SAFETY_CL_RESERVE, reserve.coerceIn(0.0, 6.0).toFloat())
      .apply()
  }

  fun getThemeMode(context: Context): AppThemeMode =
    AppThemeController.getThemeMode(context)

  fun setThemeMode(context: Context, mode: AppThemeMode) {
    AppThemeController.setThemeMode(context, mode)
  }

  fun saveProfile(
    context: Context,
    officerName: String,
    designation: String,
    department: String,
    college: String,
    ifhrmsId: String,
    defaultYear: Long
  ) {
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putString(KEY_OFFICER_NAME, officerName.trim())
      .putString(KEY_DESIGNATION, designation.trim())
      .putString(KEY_DEPARTMENT, department.trim())
      .putString(KEY_COLLEGE, college.trim())
      .putString(KEY_IFHRMS_ID, ifhrmsId.trim())
      .putLong(KEY_DEFAULT_START_YEAR, defaultYear)
      .apply()
  }
}

@Composable
fun EnterpriseSettingsDialog(
  state: LeaveUiState.Success,
  userEmail: String,
  holidaySyncStatus: HolidaySyncStatus,
  onTriggerHolidaySync: (String) -> Unit,
  onAddLocalHolidayToRoom: (TnHolidayItem) -> Unit,
  onSelectYear: (Long) -> Unit,
  onOpenPdfExport: () -> Unit,
  onOpenNotificationCenter: () -> Unit = {},
  onLockVaultNow: () -> Unit,
  onSignOut: () -> Unit,
  onShowStatusBanner: (String) -> Unit,
  onProfileUpdated: () -> Unit = {},
  onDismiss: () -> Unit
) {
  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 10.dp, vertical = 18.dp)
        .neumorphicExtruded(
          shape = IosSharpCardShape,
          elevation = 8.dp,
          blurRadius = 16.dp,
          borderAlpha = 0.35f
        )
        .testTag("enterprise_settings_dialog")
    ) {
      IosAmbientGlassBackdrop(modifier = Modifier.fillMaxSize()) {
        EnterpriseSettingsPageContent(
          state = state,
          userEmail = userEmail,
          holidaySyncStatus = holidaySyncStatus,
          onTriggerHolidaySync = onTriggerHolidaySync,
          onAddLocalHolidayToRoom = onAddLocalHolidayToRoom,
          onSelectYear = onSelectYear,
          onOpenPdfExport = onOpenPdfExport,
          onOpenNotificationCenter = onOpenNotificationCenter,
          onLockVaultNow = onLockVaultNow,
          onSignOut = onSignOut,
          onShowStatusBanner = onShowStatusBanner,
          onProfileUpdated = onProfileUpdated,
          onClose = onDismiss
        )
      }
    }
  }
}

@Composable
fun EnterpriseSettingsPageContent(
  state: LeaveUiState.Success,
  userEmail: String,
  holidaySyncStatus: HolidaySyncStatus,
  onTriggerHolidaySync: (String) -> Unit,
  onAddLocalHolidayToRoom: (TnHolidayItem) -> Unit,
  onSelectYear: (Long) -> Unit,
  onOpenPdfExport: () -> Unit,
  onOpenNotificationCenter: () -> Unit = {},
  onLockVaultNow: () -> Unit,
  onSignOut: () -> Unit,
  onShowStatusBanner: (String) -> Unit,
  onProfileUpdated: () -> Unit = {},
  onClose: (() -> Unit)? = null
) {
  val context = LocalContext.current
  val headerScope = rememberCoroutineScope()
  var activeSubTab by rememberSaveable { mutableIntStateOf(0) }
  var pendingReleasePreview by remember { mutableStateOf<GitHubUpdateCheckResult?>(null) }
  var isCheckingHeaderUpdate by remember { mutableStateOf(false) }

  pendingReleasePreview?.let { preview ->
    GitHubReleaseNotesUpdateDialog(
      update = preview,
      onDownloadNow = {
        val targetUrl = preview.directApkDownloadUrl.ifBlank { preview.releasePageUrl }
        if (targetUrl.isNotBlank()) {
          val downloadedApk = GitHubAppUpdaterService.markUpdateDownloadedAndOpenUrl(
            context = context,
            apkOrReleaseUrl = targetUrl,
            syncedVersionId = preview.latestCommitShaShort,
            versionLabel = preview.remoteVersionLabel
          )
          if (downloadedApk) {
            onShowStatusBanner("Downloading verified APK (${preview.remoteVersionLabel}) from GitHub Releases...")
          } else {
            val slug = if (preview.resolvedRepo.isNotBlank()) {
              "${preview.resolvedOwner}/${preview.resolvedRepo}"
            } else {
              preview.resolvedOwner
            }
            onShowStatusBanner("Opened verified GitHub page for $slug (${preview.remoteVersionLabel})")
          }
        }
        pendingReleasePreview = null
      },
      onDismissLater = {
        pendingReleasePreview = null
      }
    )
  }

  val gh2026 = InitialLeaveSeedData.tnGovtPublicHolidays2026.size
  val rh2026 = InitialLeaveSeedData.tnRestrictedHolidays2026.size
  val gh2027 = TnHolidays2027Catalog.tnGovtPublicHolidays2027.size
  val rh2027 = TnHolidays2027Catalog.tnRestrictedHolidays2027.size

  val settingsSubTabs = remember(gh2026, rh2026, gh2027, rh2027) {
    listOf(
      SubTabOption(
        index = 0,
        title = "Profile & Theme",
        badge = "HOD",
        accentColor = BadgeColCyan
      ),
      SubTabOption(
        index = 1,
        title = "Alerts",
        badge = "ALERTS",
        accentColor = BadgePlGold
      ),
      SubTabOption(
        index = 2,
        title = "Sync & Updates",
        badge = "${gh2026 + gh2027} GH",
        accentColor = EmeraldOptimal
      ),
      SubTabOption(
        index = 3,
        title = "Security & Account",
        badge = "VAULT",
        accentColor = BadgeOnDutyBlue
      )
    )
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .testTag("dedicated_settings_screen")
  ) {
    // Dedicated Settings Banner Header
    val headerNeu = LocalNeumorphicColors.current
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 8.dp)
        .neumorphicExtruded(
          shape = IosSharpCardShape,
          elevation = 4.dp,
          blurRadius = 8.dp,
          borderAlpha = 0.28f,
          neu = headerNeu
        )
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier
            .weight(1f)
            .padding(end = 8.dp)
        ) {
          if (onClose != null) {
            Box(
              modifier = Modifier
                .size(36.dp)
                .neumorphicExtruded(
                  shape = IosSharpButtonShape,
                  elevation = 2.5.dp,
                  blurRadius = 5.dp,
                  neu = headerNeu
                )
                .clickable { onClose() }
                .testTag("back_from_settings_btn"),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back to Dashboard",
                tint = headerNeu.textPrimary,
                modifier = Modifier.size(17.dp)
              )
            }
          } else {
            Box(
              modifier = Modifier
                .size(38.dp)
                .neumorphicInset(
                  shape = IosSharpButtonShape,
                  depth = 2.5.dp,
                  blurRadius = 5.dp,
                  accentTint = headerNeu.primaryAccent,
                  accentTintAlpha = 0.16f,
                  neu = headerNeu
                ),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = "Settings",
                tint = headerNeu.primaryAccent,
                modifier = Modifier.size(20.dp)
              )
            }
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "SETTINGS & GOVERNANCE",
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 9.5.sp,
              lineHeight = 12.sp,
              letterSpacing = 0.3.sp,
              color = headerNeu.primaryAccent,
              fontWeight = FontWeight.ExtraBold,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              text = "Profile, Alerts & GitHub Sync",
              style = MaterialTheme.typography.titleMedium,
              fontSize = 14.sp,
              lineHeight = 18.sp,
              letterSpacing = (-0.3).sp,
              color = headerNeu.textPrimary,
              fontWeight = FontWeight.ExtraBold,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis
            )
          }
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
          val neu = com.example.ui.theme.LocalNeumorphicColors.current
          Box(
            modifier = Modifier
              .height(34.dp)
              .neumorphicExtruded(
                shape = IosSharpButtonShape,
                elevation = 2.5.dp,
                blurRadius = 5.dp,
                accentTint = neu.primaryAccent,
                accentTintAlpha = 0.08f,
                borderAlpha = 0.38f,
                neu = neu
              )
              .clickable(enabled = !isCheckingHeaderUpdate) {
                activeSubTab = 2
                isCheckingHeaderUpdate = true
                onShowStatusBanner("Checking GitHub Releases & changelog...")
                headerScope.launch {
                  val owner = GitHubAppUpdaterService.getOwner(context)
                  val repo = GitHubAppUpdaterService.getRepo(context)
                  val branch = GitHubAppUpdaterService.getBranch(context)
                  val result = GitHubAppUpdaterService.checkForUpdatesFromGitHub(
                    context = context,
                    ownerInput = owner,
                    repoInput = repo,
                    branchInput = branch
                  )
                  isCheckingHeaderUpdate = false
                  if (result.isSuccess && (result.directApkDownloadUrl.isNotBlank() || result.releasePageUrl.isNotBlank())) {
                    pendingReleasePreview = result
                  } else {
                    onShowStatusBanner(result.statusMessage)
                  }
                }
              }
              .testTag("header_update_app_btn"),
            contentAlignment = Alignment.Center
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
              Icon(
                imageVector = Icons.Default.CloudSync,
                contentDescription = "Update App from GitHub",
                tint = neu.primaryAccent,
                modifier = Modifier.size(14.dp)
              )
              Text(
                text = "Update App",
                style = MaterialTheme.typography.labelSmall,
                fontSize = 11.sp,
                color = neu.primaryAccent,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                softWrap = false
              )
            }
          }

          if (onClose != null) {
            Box(
              modifier = Modifier
                .size(34.dp)
                .neumorphicExtruded(
                  shape = CircleShape,
                  elevation = 2.5.dp,
                  blurRadius = 5.dp,
                  neu = neu
                )
                .clickable { onClose() }
                .testTag("close_settings_btn"),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Close Settings",
                tint = neu.textPrimary,
                modifier = Modifier.size(17.dp)
              )
            }
          }
        }
      }
    }

    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .testTag("settings_lazy_list"),
      contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 104.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      // Sub-Tab Switcher immediately at the top of Settings (no tall pinned cards pushing it down)
      item {
        EnterpriseSubTabSwitcher(
          tabs = settingsSubTabs,
          selectedIndex = activeSubTab,
          onSelectTab = { activeSubTab = it }
        )
      }

      when (activeSubTab) {
        0 -> {
          // SUB-TAB 0: USER PROFILE PREFERENCES & APPEARANCE THEME STUDIO
          item {
            AppearanceThemeSelectorCard(
              onShowStatusBanner = onShowStatusBanner
            )
          }
          item {
            OfficerAndCollegeProfileSubTab(
              userEmail = userEmail,
              onSelectYear = onSelectYear,
              onProfileUpdated = onProfileUpdated,
              onShowStatusBanner = onShowStatusBanner
            )
          }
        }

        1 -> {
          // SUB-TAB 1: NOTIFICATION TOGGLES & ALERT CADENCE
          item {
            NotificationTogglesSubTab(
              onOpenNotificationCenter = onOpenNotificationCenter,
              onShowStatusBanner = onShowStatusBanner
            )
          }
        }

        2 -> {
          // SUB-TAB 2: DATA SYNCHRONIZATION, HOLIDAY DB & GITHUB OTA APP UPDATES
          item {
            GitHubOtaAppUpdateCard(
              onTriggerHolidaySync = onTriggerHolidaySync,
              onShowStatusBanner = onShowStatusBanner
            )
          }
          item {
            DataAndCalendarSyncSubTab(
              state = state,
              holidaySyncStatus = holidaySyncStatus,
              gh2026 = gh2026,
              rh2026 = rh2026,
              gh2027 = gh2027,
              rh2027 = rh2027,
              selectedYear = state.selectedYear,
              onSelectYear = onSelectYear,
              onTriggerHolidaySync = onTriggerHolidaySync,
              onAddLocalHolidayToRoom = onAddLocalHolidayToRoom,
              onShowStatusBanner = onShowStatusBanner
            )
          }
        }

        3 -> {
          // SUB-TAB 3: SECURITY, BIOMETRIC VAULT, EXPORT & SIGN OUT
          item {
            AppConfigSecurityAndExportSubTab(
              state = state,
              userEmail = userEmail,
              onLockVaultNow = onLockVaultNow,
              onOpenPdfExport = onOpenPdfExport,
              onSignOut = onSignOut,
              onShowStatusBanner = onShowStatusBanner
            )
          }
        }
      }
    }
  }
}

@Composable
private fun OfficerAndCollegeProfileSubTab(
  userEmail: String,
  onSelectYear: (Long) -> Unit,
  onProfileUpdated: () -> Unit,
  onShowStatusBanner: (String) -> Unit
) {
  val context = LocalContext.current
  var officerName by remember { mutableStateOf(HodProfileSettingsStore.getOfficerName(context)) }
  var designation by remember { mutableStateOf(HodProfileSettingsStore.getDesignation(context)) }
  var department by remember { mutableStateOf(HodProfileSettingsStore.getDepartment(context)) }
  var college by remember { mutableStateOf(HodProfileSettingsStore.getCollege(context)) }
  var ifhrmsId by remember { mutableStateOf(HodProfileSettingsStore.getIfhrmsId(context)) }
  var defaultYear by remember {
    mutableLongStateOf(HodProfileSettingsStore.getDefaultYearOnLaunch(context))
  }
  var openingEl2023 by remember {
    mutableStateOf(LedgerEnrichmentStore.getOpeningElBalance2023(context).toString())
  }
  var surrenderedEl by remember {
    mutableStateOf(LedgerEnrichmentStore.getElSurrenderedDays(context).toString())
  }

  val neu = LocalNeumorphicColors.current
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .neumorphicExtruded(
        shape = IosSharpCardShape,
        elevation = 5.dp,
        blurRadius = 10.dp,
        accentTint = BadgeColCyan,
        accentTintAlpha = 0.03f,
        borderAlpha = 0.28f,
        neu = neu
      )
      .testTag("settings_profile_section")
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Icon(
          imageVector = Icons.Default.Person,
          contentDescription = null,
          tint = BadgeColCyan,
          modifier = Modifier.size(20.dp)
        )
        Column {
          Text(
            text = "USER PROFILE PREFERENCES & HOD CREDENTIALS",
            style = MaterialTheme.typography.labelMedium,
            color = BadgeColCyan,
            fontWeight = FontWeight.ExtraBold
          )
          Text(
            text = "Printed on Official A4 PDF Leave Audit Reports & Dean's Digests ($userEmail)",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .neumorphicInset(shape = IosSharpWellShape, depth = 3.2.dp, blurRadius = 6.5.dp, neu = neu)
      ) {
        OutlinedTextField(
          value = officerName,
          onValueChange = { officerName = it },
          label = { Text("Officer Name & Qualification") },
          singleLine = true,
          shape = IosSharpWellShape,
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = neu.primaryAccent.copy(alpha = 0.55f),
            unfocusedBorderColor = Color.Transparent,
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("profile_officer_name_input")
        )
      }

      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
          modifier = Modifier
            .weight(1f)
            .neumorphicInset(shape = IosSharpWellShape, depth = 3.2.dp, blurRadius = 6.5.dp, neu = neu)
        ) {
          OutlinedTextField(
            value = designation,
            onValueChange = { designation = it },
            label = { Text("Designation") },
            singleLine = true,
            shape = IosSharpWellShape,
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = neu.primaryAccent.copy(alpha = 0.55f),
              unfocusedBorderColor = Color.Transparent,
              focusedContainerColor = Color.Transparent,
              unfocusedContainerColor = Color.Transparent
            ),
            modifier = Modifier.fillMaxWidth()
          )
        }
        Box(
          modifier = Modifier
            .weight(1f)
            .neumorphicInset(shape = IosSharpWellShape, depth = 3.2.dp, blurRadius = 6.5.dp, neu = neu)
        ) {
          OutlinedTextField(
            value = ifhrmsId,
            onValueChange = { ifhrmsId = it },
            label = { Text("IFHRMS / GPF ID") },
            singleLine = true,
            shape = IosSharpWellShape,
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = neu.primaryAccent.copy(alpha = 0.55f),
              unfocusedBorderColor = Color.Transparent,
              focusedContainerColor = Color.Transparent,
              unfocusedContainerColor = Color.Transparent
            ),
            modifier = Modifier.fillMaxWidth()
          )
        }
      }

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .neumorphicInset(shape = IosSharpWellShape, depth = 3.2.dp, blurRadius = 6.5.dp, neu = neu)
      ) {
        OutlinedTextField(
          value = department,
          onValueChange = { department = it },
          label = { Text("Department") },
          singleLine = true,
          shape = IosSharpWellShape,
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = neu.primaryAccent.copy(alpha = 0.55f),
            unfocusedBorderColor = Color.Transparent,
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent
          ),
          modifier = Modifier.fillMaxWidth()
        )
      }

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .neumorphicInset(shape = IosSharpWellShape, depth = 3.2.dp, blurRadius = 6.5.dp, neu = neu)
      ) {
        OutlinedTextField(
          value = college,
          onValueChange = { college = it },
          label = { Text("Medical College & Hospital") },
          singleLine = true,
          shape = IosSharpWellShape,
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = neu.primaryAccent.copy(alpha = 0.55f),
            unfocusedBorderColor = Color.Transparent,
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent
          ),
          modifier = Modifier.fillMaxWidth()
        )
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

      // Default Service Year Preference
      Text(
        text = "Default Active Service Year Preference",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold
      )

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .neumorphicInset(
            shape = IosSharpWellShape,
            depth = 2.5.dp,
            blurRadius = 5.dp,
            neu = neu
          )
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(4.dp),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          listOf(2026L to "2026 Active Year", 2027L to "2027 Rollover Year").forEach { (yr, label) ->
            val isSelected = defaultYear == yr
            Box(
              modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .then(
                  if (isSelected) {
                    Modifier.neumorphicExtruded(
                      shape = IosSharpButtonShape,
                      elevation = 2.5.dp,
                      blurRadius = 5.dp,
                      surfaceColor = neu.primaryAccent,
                      neu = neu
                    )
                  } else {
                    Modifier.clip(IosSharpButtonShape)
                  }
                )
                .clickable {
                  defaultYear = yr
                  onSelectYear(yr)
                }
                .padding(vertical = 10.dp, horizontal = 8.dp)
                .testTag("profile_default_year_$yr"),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (isSelected) Color.White else neu.textPrimary,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                softWrap = false
              )
            }
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

      Text(
        text = "Earned Leave (EL) Career Passbook Calibration",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold
      )

      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
          modifier = Modifier
            .weight(1f)
            .neumorphicInset(shape = IosSharpWellShape, depth = 3.2.dp, blurRadius = 6.5.dp, neu = neu)
        ) {
          OutlinedTextField(
            value = openingEl2023,
            onValueChange = { openingEl2023 = it.filter { ch -> ch.isDigit() } },
            label = { Text("Opening EL (Jan 2023)") },
            singleLine = true,
            shape = IosSharpWellShape,
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = neu.primaryAccent.copy(alpha = 0.55f),
              unfocusedBorderColor = Color.Transparent,
              focusedContainerColor = Color.Transparent,
              unfocusedContainerColor = Color.Transparent
            ),
            modifier = Modifier.fillMaxWidth()
          )
        }
        Box(
          modifier = Modifier
            .weight(1f)
            .neumorphicInset(shape = IosSharpWellShape, depth = 3.2.dp, blurRadius = 6.5.dp, neu = neu)
        ) {
          OutlinedTextField(
            value = surrenderedEl,
            onValueChange = { surrenderedEl = it.filter { ch -> ch.isDigit() } },
            label = { Text("Surrendered EL Days") },
            singleLine = true,
            shape = IosSharpWellShape,
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = neu.primaryAccent.copy(alpha = 0.55f),
              unfocusedBorderColor = Color.Transparent,
              focusedContainerColor = Color.Transparent,
              unfocusedContainerColor = Color.Transparent
            ),
            modifier = Modifier.fillMaxWidth()
          )
        }
      }

      val actions = LocalFunctionalActionColors.current
      Button(
        onClick = {
          HodProfileSettingsStore.saveProfile(
            context = context,
            officerName = officerName,
            designation = designation,
            department = department,
            college = college,
            ifhrmsId = ifhrmsId,
            defaultYear = defaultYear
          )
          val opEl = openingEl2023.toIntOrNull()?.coerceIn(0, 240) ?: 142
          val surEl = surrenderedEl.toIntOrNull()?.coerceIn(0, 240) ?: 15
          LedgerEnrichmentStore.setOpeningElBalance2023(context, opEl)
          LedgerEnrichmentStore.setElSurrenderedDays(context, surEl)
          onProfileUpdated()
          onShowStatusBanner("Saved User Profile ($officerName) & EL Passbook preferences!")
          Toast.makeText(
            context,
            "Saved User Profile & EL Passbook preferences",
            Toast.LENGTH_SHORT
          ).show()
        },
        shape = IosSharpButtonShape,
        colors = ButtonDefaults.buttonColors(
          containerColor = actions.createPrimary,
          contentColor = Color.White
        ),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("save_hod_profile_btn")
      ) {
        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text("Save User Profile & Preferences", fontWeight = FontWeight.Bold)
      }
    }
  }
}

@Composable
private fun NotificationTogglesSubTab(
  onOpenNotificationCenter: () -> Unit,
  onShowStatusBanner: (String) -> Unit
) {
  val context = LocalContext.current
  var hasOsPermission by remember {
    mutableStateOf(LeaveNotificationHelper.hasNotificationPermission(context))
  }
  var masterEnabled by remember {
    mutableStateOf(LeaveNotificationHelper.isMasterNotificationsEnabled(context))
  }
  var aiBridgeAlerts by remember {
    mutableStateOf(LeaveNotificationHelper.isAutoNotifyAiEnabled(context))
  }
  var colExpiryAlerts by remember {
    mutableStateOf(LeaveNotificationHelper.isColExpiryAlertEnabled(context))
  }
  var upcomingHolidayAlerts by remember {
    mutableStateOf(LeaveNotificationHelper.isUpcomingHolidayAlertEnabled(context))
  }
  var yearEndBurnAlerts by remember {
    mutableStateOf(LeaveNotificationHelper.isYearEndBurnDownAlertEnabled(context))
  }
  var calendarSyncAlerts by remember {
    mutableStateOf(LeaveNotificationHelper.isCalendarSyncAlertEnabled(context))
  }
  var leadDays by remember {
    mutableIntStateOf(LeaveNotificationHelper.getLeadDaysPreference(context))
  }

  val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { granted ->
    hasOsPermission = granted
    onShowStatusBanner(
      if (granted) "System Push Notification permission granted!"
      else "Notification permission denied by device settings"
    )
  }

  val neu = LocalNeumorphicColors.current
  Column(
    verticalArrangement = Arrangement.spacedBy(14.dp),
    modifier = Modifier.testTag("settings_notifications_section")
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .neumorphicExtruded(
          shape = IosSharpCardShape,
          elevation = 5.dp,
          blurRadius = 10.dp,
          accentTint = BadgePlGold,
          accentTintAlpha = 0.03f,
          borderAlpha = 0.28f,
          neu = neu
        )
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
          ) {
            Icon(
              imageVector = Icons.Default.NotificationsActive,
              contentDescription = null,
              tint = BadgePlGold,
              modifier = Modifier.size(22.dp)
            )
            Column {
              Text(
                text = "NOTIFICATION TOGGLES & ALERT CADENCE",
                style = MaterialTheme.typography.labelMedium,
                color = BadgePlGold,
                fontWeight = FontWeight.ExtraBold
              )
              Text(
                text = if (hasOsPermission) "Android Push Channels Active" else "Runtime Permission Required",
                style = MaterialTheme.typography.labelSmall,
                color = if (hasOsPermission) EmeraldOptimal else StatusAlertRed
              )
            }
          }

          if (!hasOsPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            NeumorphicFunctionalButton(
              text = "Grant Permission",
              role = ActionButtonRole.VERIFY_APPROVE,
              compact = true,
              onClick = {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
              }
            )
          }
        }

        // Master Switch
        SettingToggleRow(
          title = "Master Smart Push Notifications",
          subtitle = "Enable all TN MedLeave Pro push alerts and scheduled reminders",
          checked = masterEnabled,
          testTag = "toggle_master_notifications",
          onCheckedChange = {
            masterEnabled = it
            LeaveNotificationHelper.setMasterNotificationsEnabled(context, it)
            onShowStatusBanner(
              if (it) "Enabled Master Smart Push Notifications"
              else "Paused Master Smart Push Notifications"
            )
          }
        )

        NeumorphicGroovedDivider()

        // Granular Category Toggles
        SettingToggleRow(
          title = "AI Leave Bridge & Long-Weekend Alerts",
          subtitle = "High-priority alerts for 3x–4.5x ROI CL & RH/RL bridge windows",
          checked = aiBridgeAlerts && masterEnabled,
          testTag = "toggle_ai_bridge_alerts",
          onCheckedChange = {
            aiBridgeAlerts = it
            LeaveNotificationHelper.setAutoNotifyAiEnabled(context, it)
          }
        )

        SettingToggleRow(
          title = "6-Month (180-Day) COL ↔ GH Worked Expiry Alerts",
          subtitle = "Warnings before unpaired Sunday / GH hospital duty credits expire",
          checked = colExpiryAlerts && masterEnabled,
          testTag = "toggle_col_expiry_alerts",
          onCheckedChange = {
            colExpiryAlerts = it
            LeaveNotificationHelper.setColExpiryAlertEnabled(context, it)
          }
        )

        SettingToggleRow(
          title = "Upcoming TN Government (GH) & Restricted (RH/RL) Alerts",
          subtitle = "Advance notice for gazetted public and religious festival holidays",
          checked = upcomingHolidayAlerts && masterEnabled,
          testTag = "toggle_upcoming_holiday_alerts",
          onCheckedChange = {
            upcomingHolidayAlerts = it
            LeaveNotificationHelper.setUpcomingHolidayAlertEnabled(context, it)
          }
        )

        SettingToggleRow(
          title = "Year-End December CL & RH/RL Burn-Down Reminders",
          subtitle = "Alerts in Nov–Dec if any of your 12 CL or 3 RH annual credits are unavailed",
          checked = yearEndBurnAlerts && masterEnabled,
          testTag = "toggle_year_end_burn_alerts",
          onCheckedChange = {
            yearEndBurnAlerts = it
            LeaveNotificationHelper.setYearEndBurnDownAlertEnabled(context, it)
          }
        )

        SettingToggleRow(
          title = "External Calendar & 2027 G.O. Sync Notifications",
          subtitle = "Notify when new 2026/2027 TN Govt holidays are synced into Room DB",
          checked = calendarSyncAlerts && masterEnabled,
          testTag = "toggle_calendar_sync_alerts",
          onCheckedChange = {
            calendarSyncAlerts = it
            LeaveNotificationHelper.setCalendarSyncAlertEnabled(context, it)
          }
        )

        NeumorphicGroovedDivider()

        // Advance Lead Time Selector
        Text(
          text = "Advance Alert Lead Window (Days Before Holiday / Bridge)",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold
        )

        Box(
          modifier = Modifier
            .fillMaxWidth()
            .neumorphicInset(
              shape = IosSharpWellShape,
              depth = 2.5.dp,
              blurRadius = 5.dp,
              neu = neu
            )
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .height(IntrinsicSize.Min)
              .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            listOf(1, 3, 7, 14).forEach { days ->
              val selected = leadDays == days
              Box(
                modifier = Modifier
                  .weight(1f)
                  .fillMaxHeight()
                  .then(
                    if (selected) {
                      Modifier.neumorphicExtruded(
                        shape = IosSharpButtonShape,
                        elevation = 2.5.dp,
                        blurRadius = 5.dp,
                        surfaceColor = neu.primaryAccent,
                        neu = neu
                      )
                    } else {
                      Modifier.clip(IosSharpButtonShape)
                    }
                  )
                  .clickable {
                    leadDays = days
                    LeaveNotificationHelper.setLeadDaysPreference(context, days)
                    onShowStatusBanner("Updated notification lead time to $days days before holiday")
                  }
                  .padding(vertical = 9.dp, horizontal = 4.dp)
                  .testTag("lead_days_option_$days"),
                contentAlignment = Alignment.Center
              ) {
                Text(
                  text = "$days Days",
                  style = MaterialTheme.typography.labelMedium,
                  color = if (selected) Color.White else neu.textPrimary,
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                  maxLines = 1,
                  softWrap = false
                )
              }
            }
          }
        }

        // Action Row: Send Test Notification & Open Alert Center
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          NeumorphicFunctionalButton(
            text = "Send Test Alert",
            role = ActionButtonRole.SHARE_HANDOVER,
            icon = Icons.Default.NotificationsActive,
            onClick = {
              val sent = LeaveNotificationHelper.sendTestVerificationNotification(context)
              if (sent) {
                onShowStatusBanner("Dispatched live test notification to Android status bar!")
              } else {
                onShowStatusBanner("Enable Master Notifications & OS Permission to dispatch push alerts")
              }
            },
            modifier = Modifier
              .weight(1f)
              .testTag("send_test_notification_btn")
          )

          NeumorphicFunctionalButton(
            text = "Open Alert Center",
            role = ActionButtonRole.AI_OPTIMIZE,
            icon = Icons.Default.AutoAwesome,
            onClick = onOpenNotificationCenter,
            modifier = Modifier
              .weight(1f)
              .testTag("open_alert_center_from_settings_btn")
          )
        }
      }
    }
  }
}

@Composable
private fun DataAndCalendarSyncSubTab(
  state: LeaveUiState.Success,
  holidaySyncStatus: HolidaySyncStatus,
  gh2026: Int,
  rh2026: Int,
  gh2027: Int,
  rh2027: Int,
  selectedYear: Long,
  onSelectYear: (Long) -> Unit,
  onTriggerHolidaySync: (String) -> Unit,
  onAddLocalHolidayToRoom: (TnHolidayItem) -> Unit,
  onShowStatusBanner: (String) -> Unit
) {
  val context = LocalContext.current
  var autoRolloverEnabled by remember {
    mutableStateOf(TnHolidayBackgroundSyncService.isAutoYearRolloverSyncEnabled(context))
  }
  var autoSyncOnLaunch by remember {
    mutableStateOf(HodProfileSettingsStore.isAutoSyncOnLaunchEnabled(context))
  }
  var cloudFirestoreSync by remember {
    mutableStateOf(HodProfileSettingsStore.isCloudFirestoreSyncEnabled(context))
  }
  var externalFeedUrl by remember {
    mutableStateOf(HodProfileSettingsStore.getExternalCalendarFeedUrl(context))
  }
  var newHolDateIso by remember { mutableStateOf("2027-03-29") }
  var newHolNameEn by remember { mutableStateOf("") }
  var newHolNameTa by remember { mutableStateOf("") }
  var newHolIsRh by remember { mutableStateOf(true) }

  val feedPresets = listOf(
    "Nager.Date 2027 API" to "https://date.nager.at/api/v3/PublicHolidays/2027/IN",
    "TN Govt Portal (G.O.)" to "https://www.tn.gov.in/holiday",
    "2026–2027 AI G.O. Sync" to "Fetch and verify 2026 and 2027 Tamil Nadu Government Public Holidays (GH) and Restricted Holidays (RH/RL)"
  )

  Column(
    verticalArrangement = Arrangement.spacedBy(14.dp),
    modifier = Modifier.testTag("settings_data_sync_section")
  ) {
    // 0. Firebase Remote Config Dynamic Holiday Calendar DB Card (Zero-Store-Update Over-The-Air Sync)
    FirebaseRemoteConfigHolidayCard(
      holidaySyncStatus = holidaySyncStatus,
      onTriggerHolidaySync = onTriggerHolidaySync,
      onShowStatusBanner = onShowStatusBanner
    )

    val neu = LocalNeumorphicColors.current
    // 1. External Calendar Fetching & Synchronization Options Card
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .neumorphicExtruded(
          shape = IosSharpCardShape,
          elevation = 5.dp,
          blurRadius = 10.dp,
          accentTint = neu.primaryAccent,
          accentTintAlpha = 0.03f,
          borderAlpha = 0.28f,
          neu = neu
        )
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Icon(
              imageVector = Icons.Default.CloudSync,
              contentDescription = null,
              tint = neu.primaryAccent,
              modifier = Modifier.size(20.dp)
            )
            Text(
              text = "EXTERNAL CALENDAR FETCHING & DATA SYNC",
              style = MaterialTheme.typography.labelMedium,
              color = neu.primaryAccent,
              fontWeight = FontWeight.ExtraBold
            )
          }
          Text(
            text = holidaySyncStatus.lastSyncedFormatted,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }

        // 4 Uniform Pills showing 2026 GH, 2026 RL, 2027 GH, 2027 RL
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          SettingsMetricPill(
            label = "2026 GH",
            value = "$gh2026 dates",
            accent = BadgePlGold,
            modifier = Modifier
              .weight(1f)
              .fillMaxHeight()
          )
          SettingsMetricPill(
            label = "2026 RH/RL",
            value = "$rh2026 dates",
            accent = BadgeRhSlate,
            modifier = Modifier
              .weight(1f)
              .fillMaxHeight()
          )
          SettingsMetricPill(
            label = "2027 GH",
            value = "$gh2027 dates",
            accent = neu.primaryAccent,
            modifier = Modifier
              .weight(1f)
              .fillMaxHeight()
          )
          SettingsMetricPill(
            label = "2027 RH/RL",
            value = "$rh2027 dates",
            accent = BadgeColCyan,
            modifier = Modifier
              .weight(1f)
              .fillMaxHeight()
          )
        }

        Text(
          text = holidaySyncStatus.statusSummary,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Feed Source Preset Selector
        Text(
          text = "External Calendar Source Presets",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.Bold
        )

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          feedPresets.forEachIndexed { idx, (label, presetUrl) ->
            val isSelected = externalFeedUrl == presetUrl
            Box(
              modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .then(
                  if (isSelected) {
                    Modifier.neumorphicExtruded(
                      shape = IosSharpButtonShape,
                      elevation = 2.5.dp,
                      blurRadius = 5.dp,
                      accentTint = neu.primaryAccent,
                      accentTintAlpha = 0.14f,
                      borderAlpha = 0.45f,
                      neu = neu
                    )
                  } else {
                    Modifier.neumorphicInset(
                      shape = IosSharpButtonShape,
                      depth = 2.dp,
                      blurRadius = 4.dp,
                      neu = neu
                    )
                  }
                )
                .clickable {
                  externalFeedUrl = presetUrl
                  HodProfileSettingsStore.setExternalCalendarFeedUrl(context, presetUrl)
                }
                .testTag("calendar_feed_preset_$idx"),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (isSelected) neu.primaryAccent else neu.textPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
              )
            }
          }
        }

        Box(
          modifier = Modifier
            .fillMaxWidth()
            .neumorphicInset(
              shape = IosSharpWellShape,
              depth = 3.dp,
              blurRadius = 6.dp,
              neu = neu
            )
        ) {
          OutlinedTextField(
            value = externalFeedUrl,
            onValueChange = {
              externalFeedUrl = it
              HodProfileSettingsStore.setExternalCalendarFeedUrl(context, it)
            },
            label = { Text("External Calendar Endpoint URL or TN G.O. Query") },
            singleLine = true,
            shape = IosSharpWellShape,
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = neu.primaryAccent.copy(alpha = 0.55f),
              unfocusedBorderColor = Color.Transparent,
              focusedContainerColor = Color.Transparent,
              unfocusedContainerColor = Color.Transparent
            ),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("external_calendar_url_input")
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          NeumorphicFunctionalButton(
            text = if (holidaySyncStatus.isSyncing) "Syncing..." else "Fetch & Sync Now",
            role = ActionButtonRole.EDIT_UTILITY,
            icon = Icons.Default.Refresh,
            enabled = !holidaySyncStatus.isSyncing,
            onClick = {
              HodProfileSettingsStore.setExternalCalendarFeedUrl(context, externalFeedUrl)
              onTriggerHolidaySync(
                externalFeedUrl.ifBlank {
                  "Fetch and verify both 2026 and 2027 Tamil Nadu Government Public Holidays (GH) and Restricted Holidays (RH/RL)"
                }
              )
            },
            modifier = Modifier
              .weight(1f)
              .testTag("settings_sync_2026_2027_btn")
          )

          NeumorphicFunctionalButton(
            text = if (selectedYear == 2027L) "Active: 2027 (→26)" else "Preview 2027 Year",
            role = ActionButtonRole.CREATE_PRIMARY,
            icon = Icons.Default.CalendarMonth,
            onClick = {
              val nextYr = if (selectedYear == 2027L) 2026L else 2027L
              onSelectYear(nextYr)
              onShowStatusBanner("Switched active service year to $nextYr")
            },
            modifier = Modifier.testTag("settings_toggle_2027_year_btn")
          )
        }

        NeumorphicGroovedDivider()

        // Synchronization Toggles
        SettingToggleRow(
          title = "Auto-Fetch GH & RH/RL on Year Rollover (2027+)",
          subtitle = "Automatically fetches new calendar year's TN Govt G.O. holidays into Room DB",
          checked = autoRolloverEnabled,
          testTag = "toggle_auto_rollover_sync",
          onCheckedChange = { enabled ->
            autoRolloverEnabled = enabled
            TnHolidayBackgroundSyncService.setAutoYearRolloverSyncEnabled(context, enabled)
            onShowStatusBanner(
              if (enabled) "Enabled automatic 2027+ year-rollover holiday sync"
              else "Paused automatic year-rollover holiday sync"
            )
          }
        )

        SettingToggleRow(
          title = "Background External Calendar Sync on Launch",
          subtitle = "Checks external holiday feed on app startup if cache is older than 7 days",
          checked = autoSyncOnLaunch,
          testTag = "toggle_auto_sync_launch",
          onCheckedChange = { enabled ->
            autoSyncOnLaunch = enabled
            HodProfileSettingsStore.setAutoSyncOnLaunchEnabled(context, enabled)
          }
        )

        SettingToggleRow(
          title = "Real-Time Cloud Firestore Ledger Sync",
          subtitle = "Continuously synchronizes your 2023–2027 leave entries across authenticated devices",
          checked = cloudFirestoreSync,
          testTag = "toggle_cloud_firestore_sync",
          onCheckedChange = { enabled ->
            cloudFirestoreSync = enabled
            HodProfileSettingsStore.setCloudFirestoreSyncEnabled(context, enabled)
          }
        )
      }
    }

    // 2. Add Custom 2026 or 2027 Collectorate / DME Local Holiday into Room DB
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .neumorphicExtruded(
          shape = IosSharpCardShape,
          elevation = 5.dp,
          blurRadius = 10.dp,
          borderAlpha = 0.28f,
          neu = neu
        )
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "Add Local Collectorate / DME Holiday to Room DB",
            style = MaterialTheme.typography.titleSmall,
            color = neu.textPrimary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
          )
          Spacer(modifier = Modifier.width(8.dp))
          val holAccent = if (newHolIsRh) BadgeRhSlate else neu.primaryAccent
          Box(
            modifier = Modifier
              .neumorphicInset(
                shape = IosSharpBadgeShape,
                depth = 2.dp,
                blurRadius = 4.dp,
                accentTint = holAccent,
                accentTintAlpha = 0.12f,
                borderColor = holAccent.copy(alpha = 0.40f),
                neu = neu
              )
              .clickable { newHolIsRh = !newHolIsRh }
          ) {
            Text(
              text = if (newHolIsRh) "Type: RH / RL (Tap for GH)" else "Type: Public GH (Tap for RL)",
              style = MaterialTheme.typography.labelSmall,
              color = holAccent,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            )
          }
        }
        DatePickerOutlinedField(
          value = newHolDateIso,
          onValueChange = { newHolDateIso = it.trim() },
          label = "Holiday Date (YYYY-MM-DD)",
          modifier = Modifier.fillMaxWidth()
        )
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .neumorphicInset(
              shape = IosSharpWellShape,
              depth = 3.dp,
              blurRadius = 6.dp,
              neu = neu
            )
        ) {
          OutlinedTextField(
            value = newHolNameEn,
            onValueChange = { newHolNameEn = it },
            label = { Text("Holiday Name (English)") },
            singleLine = true,
            shape = IosSharpWellShape,
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = neu.primaryAccent.copy(alpha = 0.55f),
              unfocusedBorderColor = Color.Transparent,
              focusedContainerColor = Color.Transparent,
              unfocusedContainerColor = Color.Transparent
            ),
            modifier = Modifier.fillMaxWidth()
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Box(
            modifier = Modifier
              .weight(1f)
              .neumorphicInset(
                shape = IosSharpWellShape,
                depth = 3.dp,
                blurRadius = 6.dp,
                neu = neu
              )
          ) {
            OutlinedTextField(
              value = newHolNameTa,
              onValueChange = { newHolNameTa = it },
              label = { Text("Tamil Name (Optional)") },
              singleLine = true,
              shape = IosSharpWellShape,
              colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = neu.primaryAccent.copy(alpha = 0.55f),
                unfocusedBorderColor = Color.Transparent,
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent
              ),
              modifier = Modifier.fillMaxWidth()
            )
          }
          Spacer(modifier = Modifier.width(10.dp))
          NeumorphicFunctionalButton(
            text = if (newHolIsRh) "+ Add RL/RH" else "+ Add GH",
            role = ActionButtonRole.CREATE_PRIMARY,
            onClick = {
              val parsed = runCatching { LocalDate.parse(newHolDateIso) }.getOrNull()
              if (parsed != null && newHolNameEn.isNotBlank()) {
                val item = TnHolidayItem(
                  dateIso = newHolDateIso,
                  dayOfWeek = parsed.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ENGLISH),
                  nameEnglish = newHolNameEn.trim(),
                  nameTamil = newHolNameTa.ifBlank { newHolNameEn.trim() },
                  isRestrictedHoliday = newHolIsRh,
                  monthNameTamil = parsed.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
                )
                onAddLocalHolidayToRoom(item)
                newHolNameEn = ""
                newHolNameTa = ""
              } else {
                Toast.makeText(
                  context,
                  "Enter a valid YYYY-MM-DD date and holiday name",
                  Toast.LENGTH_SHORT
                ).show()
              }
            }
          )
        }
      }
    }

    // 3. Export External Device Calendar (.ICS)
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .neumorphicExtruded(
          shape = IosSharpCardShape,
          elevation = 5.dp,
          blurRadius = 10.dp,
          borderAlpha = 0.28f,
          neu = neu
        )
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Text(
          text = "External Google / Apple Calendar (.ICS) Synchronization",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold
        )
        NeumorphicFunctionalButton(
          text = "Export 2026–2027 .ICS to Google / iOS Calendar",
          role = ActionButtonRole.EXPORT_DOCS,
          icon = Icons.Default.CalendarMonth,
          onClick = {
            CalendarIcsSyncService.exportAndShareIcsFile(context, state.allRecords)
            onShowStatusBanner("Exported 2026–2027 Leave & TN Holiday .ICS file")
          },
          modifier = Modifier.fillMaxWidth()
        )
      }
    }
  }
}

@Composable
private fun AppConfigSecurityAndExportSubTab(
  state: LeaveUiState.Success,
  userEmail: String,
  onLockVaultNow: () -> Unit,
  onOpenPdfExport: () -> Unit,
  onSignOut: () -> Unit,
  onShowStatusBanner: (String) -> Unit
) {
  val context = LocalContext.current
  var biometricEnabled by remember {
    mutableStateOf(BiometricLockManager.isBiometricLockEnabled(context))
  }
  var autoLockOnBg by remember {
    mutableStateOf(BiometricLockManager.isAutoLockOnBackgroundEnabled(context))
  }
  var enforce10DayCap by remember {
    mutableStateOf(HodProfileSettingsStore.isEnforce10DayCapEnabled(context))
  }
  var enforceFifoCol by remember {
    mutableStateOf(HodProfileSettingsStore.isEnforceFifoColEnabled(context))
  }
  var includeSaturdayBridge by remember {
    mutableStateOf(HodProfileSettingsStore.isIncludeSaturdayBridgeEnabled(context))
  }
  var protectedOpdDays by remember {
    mutableStateOf(HodProfileSettingsStore.getProtectedOpdDays(context))
  }
  var defaultClReserve by remember {
    mutableStateOf(HodProfileSettingsStore.getSafetyClReserveDefault(context))
  }

  val neu = LocalNeumorphicColors.current
  Column(
    verticalArrangement = Arrangement.spacedBy(14.dp),
    modifier = Modifier.testTag("settings_app_config_section")
  ) {
    // 0. Multi-Provider AI Engine & Custom API Fallback Configuration Card
    MultiProviderAiSettingsCard(
      onShowStatusBanner = onShowStatusBanner
    )

    // 1. Application Calculation & Rule Configurations Card
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .neumorphicExtruded(
          shape = IosSharpCardShape,
          elevation = 5.dp,
          blurRadius = 10.dp,
          accentTint = BadgeOnDutyBlue,
          accentTintAlpha = 0.03f,
          borderAlpha = 0.28f,
          neu = neu
        )
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Icon(
            imageVector = Icons.Default.Tune,
            contentDescription = null,
            tint = BadgeOnDutyBlue,
            modifier = Modifier.size(20.dp)
          )
          Text(
            text = "APPLICATION CONFIGURATIONS & RULE ENGINE",
            style = MaterialTheme.typography.labelMedium,
            color = BadgeOnDutyBlue,
            fontWeight = FontWeight.ExtraBold
          )
        }

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          SettingsMetricPill(
            "Annual CL",
            "12 Days",
            BadgeClGreen,
            Modifier
              .weight(1f)
              .fillMaxHeight()
          )
          SettingsMetricPill(
            "Annual RH/RL",
            "3 Days",
            BadgeRhSlate,
            Modifier
              .weight(1f)
              .fillMaxHeight()
          )
          SettingsMetricPill(
            "Max Stretch",
            "10 Days",
            EmeraldOptimal,
            Modifier
              .weight(1f)
              .fillMaxHeight()
          )
          SettingsMetricPill(
            "COL Expiry",
            "6 Months",
            BadgeColCyan,
            Modifier
              .weight(1f)
              .fillMaxHeight()
          )
        }

        SettingToggleRow(
          title = "Enforce TN 10-Day Continuous Absence Guardrail",
          subtitle = "Warns when combined CL + RH + intervening weekends/GH exceed 10 days at a stretch",
          checked = enforce10DayCap,
          testTag = "toggle_enforce_10_day_cap",
          onCheckedChange = {
            enforce10DayCap = it
            HodProfileSettingsStore.setEnforce10DayCapEnabled(context, it)
          }
        )

        SettingToggleRow(
          title = "Strict 180-Day FIFO COL ↔ GH Worked Reconciliation",
          subtitle = "Pairs earliest unavailed Sunday / GH hospital duty credit first within 6 months",
          checked = enforceFifoCol,
          testTag = "toggle_enforce_fifo_col",
          onCheckedChange = {
            enforceFifoCol = it
            HodProfileSettingsStore.setEnforceFifoColEnabled(context, it)
          }
        )

        SettingToggleRow(
          title = "Include Saturdays in Long-Weekend Bridge Splicing",
          subtitle = "Treats Saturdays + Sundays as non-debit weekend anchors in the Optimizer",
          checked = includeSaturdayBridge,
          testTag = "toggle_include_saturday_bridge",
          onCheckedChange = {
            includeSaturdayBridge = it
            HodProfileSettingsStore.setIncludeSaturdayBridgeEnabled(context, it)
          }
        )

        HorizontalDivider(color = neu.hairlineDivider)

        // Clinical OPD / Ward Round Duty Day Protection
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = "PROTECTED OPD / CLINICAL DUTY DAYS (AI OPTIMIZER)",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            color = neu.primaryAccent
          )
          Text(
            text = "Tap weekdays with Psychiatry OPD, ECT, or Clinics so the AI Optimizer prioritizes bridges avoiding them.",
            style = MaterialTheme.typography.labelSmall,
            color = neu.textSecondary
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            listOf(
              DayOfWeek.MONDAY to "MON",
              DayOfWeek.TUESDAY to "TUE",
              DayOfWeek.WEDNESDAY to "WED",
              DayOfWeek.THURSDAY to "THU",
              DayOfWeek.FRIDAY to "FRI",
              DayOfWeek.SATURDAY to "SAT"
            ).forEach { (dow, shortLabel) ->
              val isOpd = dow in protectedOpdDays
              Box(
                modifier = Modifier
                  .weight(1f)
                  .then(
                    if (isOpd) {
                      Modifier.neumorphicExtruded(
                        shape = IosSharpMicroShape,
                        elevation = 2.5.dp,
                        blurRadius = 5.dp,
                        surfaceColor = BadgePlGold,
                        neu = neu
                      )
                    } else {
                      Modifier.neumorphicInset(
                        shape = IosSharpMicroShape,
                        depth = 1.5.dp,
                        blurRadius = 3.dp,
                        neu = neu
                      )
                    }
                  )
                  .clickable {
                    val next = if (isOpd) protectedOpdDays - dow else protectedOpdDays + dow
                    protectedOpdDays = next
                    HodProfileSettingsStore.setProtectedOpdDays(context, next)
                  }
                  .padding(vertical = 8.dp)
                  .testTag("opd_day_chip_${shortLabel.lowercase()}"),
                contentAlignment = Alignment.Center
              ) {
                Text(
                  text = shortLabel,
                  fontFamily = JetBrainsMonoFontFamily,
                  fontSize = 10.sp,
                  fontWeight = FontWeight.ExtraBold,
                  color = if (isOpd) Color.White else neu.textSecondary,
                  maxLines = 1,
                  softWrap = false
                )
              }
            }
          }
        }

        // Default Emergency CL Reserve Floor
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = "DEFAULT EMERGENCY CL SAFETY RESERVE",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            color = neu.primaryAccent
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            listOf(0.0, 1.0, 2.0, 3.0, 4.0).forEach { reserve ->
              val selected = defaultClReserve == reserve
              Box(
                modifier = Modifier
                  .weight(1f)
                  .then(
                    if (selected) {
                      Modifier.neumorphicExtruded(
                        shape = IosSharpMicroShape,
                        elevation = 2.5.dp,
                        blurRadius = 5.dp,
                        surfaceColor = neu.primaryAccent,
                        neu = neu
                      )
                    } else {
                      Modifier.neumorphicInset(
                        shape = IosSharpMicroShape,
                        depth = 1.5.dp,
                        blurRadius = 3.dp,
                        neu = neu
                      )
                    }
                  )
                  .clickable {
                    defaultClReserve = reserve
                    HodProfileSettingsStore.setSafetyClReserveDefault(context, reserve)
                  }
                  .padding(vertical = 7.dp),
                contentAlignment = Alignment.Center
              ) {
                Text(
                  text = if (reserve == 0.0) "0 CL" else "${reserve.toInt()} CL",
                  fontFamily = JetBrainsMonoFontFamily,
                  fontSize = 10.sp,
                  fontWeight = FontWeight.ExtraBold,
                  color = if (selected) Color.White else neu.textSecondary,
                  maxLines = 1,
                  softWrap = false
                )
              }
            }
          }
        }
      }
    }

    val secActions = LocalFunctionalActionColors.current

    // 2. Biometric Security Card
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .neumorphicExtruded(
          shape = IosSharpCardShape,
          elevation = 5.dp,
          blurRadius = 10.dp,
          accentTint = neu.primaryAccent,
          accentTintAlpha = 0.03f,
          borderAlpha = 0.28f,
          neu = neu
        )
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Icon(
            imageVector = Icons.Default.Fingerprint,
            contentDescription = null,
            tint = neu.primaryAccent,
            modifier = Modifier.size(22.dp)
          )
          Text(
            text = "BIOMETRIC VAULT & SESSION SECURITY",
            style = MaterialTheme.typography.labelMedium,
            color = neu.primaryAccent,
            fontWeight = FontWeight.ExtraBold
          )
        }

        SettingToggleRow(
          title = "Require Biometric Unlock on Launch",
          subtitle = "Protects HOD Leave Ledger & SR Vault with Fingerprint / Face Unlock",
          checked = biometricEnabled,
          testTag = "toggle_biometric_unlock",
          onCheckedChange = {
            biometricEnabled = it
            BiometricLockManager.setBiometricLockEnabled(context, it)
            onShowStatusBanner(
              if (it) "Biometric Vault Lock enabled" else "Biometric Vault Lock disabled"
            )
          }
        )

        SettingToggleRow(
          title = "Auto-Lock When App Minimized",
          subtitle = "Immediately locks the ledger when switching apps",
          checked = autoLockOnBg,
          testTag = "toggle_biometric_autolock",
          onCheckedChange = {
            autoLockOnBg = it
            BiometricLockManager.setAutoLockOnBackgroundEnabled(context, it)
          }
        )

        Button(
          onClick = onLockVaultNow,
          shape = IosSharpButtonShape,
          colors = ButtonDefaults.buttonColors(
            containerColor = secActions.editUtility,
            contentColor = Color.White
          ),
          modifier = Modifier.fillMaxWidth()
        ) {
          Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text("Lock Biometric Vault Now", fontWeight = FontWeight.Bold)
        }
      }
    }

    // 3. Official PDF, Digest & Account Card
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .neumorphicExtruded(
          shape = IosSharpCardShape,
          elevation = 5.dp,
          blurRadius = 10.dp,
          borderAlpha = 0.28f,
          neu = neu
        )
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Text(
          text = "OFFICIAL EXPORT & ACCOUNT ($userEmail)",
          style = MaterialTheme.typography.labelMedium,
          color = neu.primaryAccent,
          fontWeight = FontWeight.ExtraBold
        )

        Button(
          onClick = onOpenPdfExport,
          shape = IosSharpButtonShape,
          colors = ButtonDefaults.buttonColors(
            containerColor = secActions.exportDocs,
            contentColor = Color.White
          ),
          modifier = Modifier.fillMaxWidth()
        ) {
          Icon(
            Icons.Default.PictureAsPdf,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text("Generate Official A4 PDF Leave & COL Audit Report", fontWeight = FontWeight.Bold)
        }

        Button(
          onClick = {
            val elPassbook = ElMasterPassbookEngine.computePassbook(
              allRecords = state.allRecords,
              openingBalanceJan2023 = LedgerEnrichmentStore.getOpeningElBalance2023(context),
              elSurrenderedDays = LedgerEnrichmentStore.getElSurrenderedDays(context)
            )
            val digest = ExecutiveDigestShareService.buildExecutiveQuotaDigest(
              summary = state.yearSummary,
              audit = state.colGhAuditYear,
              elNetBalance = elPassbook.currentNetElBalance
            )
            ExecutiveDigestShareService.copyDigestToClipboard(context, "HOD Leave Digest", digest)
            onShowStatusBanner("Copied HOD Executive Leave Digest to Clipboard!")
          },
          shape = IosSharpButtonShape,
          colors = ButtonDefaults.buttonColors(
            containerColor = secActions.shareHandover,
            contentColor = Color.White
          ),
          modifier = Modifier.fillMaxWidth()
        ) {
          Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text("Copy HOD Executive Digest for Dean's Office", fontWeight = FontWeight.Bold)
        }

        Button(
          onClick = onSignOut,
          shape = IosSharpButtonShape,
          colors = ButtonDefaults.buttonColors(
            containerColor = secActions.destructiveAlert,
            contentColor = Color.White
          ),
          modifier = Modifier.fillMaxWidth()
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.Logout,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(18.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text("Sign Out of Session", color = Color.White, fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}

@Composable
private fun SettingToggleRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  testTag: String,
  onCheckedChange: (Boolean) -> Unit
) {
  val neu = LocalNeumorphicColors.current
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = neu.textPrimary,
        fontWeight = FontWeight.Bold
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = neu.textSecondary
      )
    }
    Spacer(modifier = Modifier.width(10.dp))
    NeumorphicSwitch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      accentColor = neu.primaryAccent,
      modifier = Modifier.testTag(testTag)
    )
  }
}

@Composable
private fun SettingsMetricPill(
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier
) {
  val neu = LocalNeumorphicColors.current
  Box(
    modifier = modifier
      .neumorphicInset(
        shape = IosSharpButtonShape,
        depth = 2.dp,
        blurRadius = 4.dp,
        accentTint = accent,
        accentTintAlpha = 0.08f,
        borderColor = accent.copy(alpha = 0.28f),
        neu = neu
      )
  ) {
    Column(
      modifier = Modifier
        .fillMaxHeight()
        .padding(horizontal = 8.dp, vertical = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 12.sp),
        color = neu.textSecondary,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = value,
        style = MaterialTheme.typography.labelMedium.copy(
          fontFamily = JetBrainsMonoFontFamily,
          fontSize = 11.sp,
          lineHeight = 14.sp
        ),
        fontWeight = FontWeight.ExtraBold,
        color = accent,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

@Composable
fun AppearanceThemeSelectorCard(
  onShowStatusBanner: (String) -> Unit
) {
  val context = LocalContext.current
  val currentTheme = LocalAppThemeMode.current
  val neu = com.example.ui.theme.LocalNeumorphicColors.current

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("appearance_theme_selector_card")
      .neumorphicExtruded(
        shape = IosSharpCardShape,
        elevation = 5.dp,
        blurRadius = 10.dp,
        accentTint = neu.primaryAccent,
        accentTintAlpha = 0.035f,
        borderAlpha = 0.30f,
        neu = neu
      )
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.weight(1f)
        ) {
          Box(
            modifier = Modifier
              .size(36.dp)
              .neumorphicInset(
                shape = IosSharpButtonShape,
                depth = 2.5.dp,
                blurRadius = 5.dp,
                accentTint = neu.primaryAccent,
                accentTintAlpha = 0.14f,
                neu = neu
              ),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Default.AutoAwesome,
              contentDescription = "Appearance & Theme Mode",
              tint = neu.primaryAccent,
              modifier = Modifier.size(19.dp)
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "UI-NEUMORPHISM 3D SOFT-UI ENGINE",
              style = MaterialTheme.typography.labelSmall,
              color = neu.primaryAccent,
              fontWeight = FontWeight.ExtraBold,
              letterSpacing = 0.3.sp,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              text = "3D Sky Soft-UI, 3D Pearl Ice or 3D Dark Velvet",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.ExtraBold,
              letterSpacing = (-0.2).sp,
              color = neu.textPrimary,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis
            )
          }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Box(
          modifier = Modifier
            .neumorphicInset(
              shape = IosSharpBadgeShape,
              depth = 2.dp,
              blurRadius = 4.dp,
              accentTint = neu.primaryAccent,
              accentTintAlpha = 0.10f,
              neu = neu
            )
        ) {
          Text(
            text = currentTheme.shortBadge,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.ExtraBold,
            color = neu.primaryAccent,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
          )
        }
      }

      // Inset Neumorphic Segmented Track with Extruded Active Pill
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .neumorphicInset(
            shape = IosSharpWellShape,
            depth = 2.5.dp,
            blurRadius = 5.dp,
            neu = neu
          )
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(4.dp),
          horizontalArrangement = Arrangement.spacedBy(5.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          AppThemeMode.entries.forEach { mode ->
            val isSelected = currentTheme == mode
            Box(
              modifier = Modifier
                .weight(1f)
                .height(34.dp)
                .then(
                  if (isSelected) {
                    Modifier.neumorphicExtruded(
                      shape = IosSharpButtonShape,
                      elevation = 2.5.dp,
                      blurRadius = 5.dp,
                      surfaceColor = neu.primaryAccent,
                      neu = neu
                    )
                  } else {
                    Modifier.clip(IosSharpButtonShape)
                  }
                )
                .clickable {
                  HodProfileSettingsStore.setThemeMode(context, mode)
                  onShowStatusBanner("Appearance switched to ${mode.displayName} (${mode.subtitle})!")
                },
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = mode.displayName,
                style = MaterialTheme.typography.labelMedium,
                fontSize = 10.5.sp,
                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                letterSpacing = (-0.15).sp,
                color = if (isSelected) Color.White else neu.textSecondary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
        }
      }

      // 3-Column Interactive Neumorphic Swatch Preview Cards
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(9.dp)
      ) {
        AppThemeMode.entries.forEach { mode ->
          val isSelected = currentTheme == mode
          val previewCanvasBg = when (mode) {
            AppThemeMode.SKY_WHITE -> com.example.ui.theme.NeuSkyBase
            AppThemeMode.WHITE_CLINICAL -> com.example.ui.theme.NeuLightBase
            AppThemeMode.DARK_OBSIDIAN -> com.example.ui.theme.NeuDarkBase
          }
          val previewCardBg = when (mode) {
            AppThemeMode.SKY_WHITE -> com.example.ui.theme.NeuSkyRaised
            AppThemeMode.WHITE_CLINICAL -> com.example.ui.theme.NeuLightRaised
            AppThemeMode.DARK_OBSIDIAN -> com.example.ui.theme.NeuDarkRaised
          }
          val previewDarkShadow = when (mode) {
            AppThemeMode.SKY_WHITE -> com.example.ui.theme.NeuSkyShadowDark
            AppThemeMode.WHITE_CLINICAL -> com.example.ui.theme.NeuLightShadowDark
            AppThemeMode.DARK_OBSIDIAN -> com.example.ui.theme.NeuDarkShadowDark
          }
          val previewLightShadow = when (mode) {
            AppThemeMode.SKY_WHITE -> com.example.ui.theme.NeuSkyShadowLight
            AppThemeMode.WHITE_CLINICAL -> com.example.ui.theme.NeuLightShadowLight
            AppThemeMode.DARK_OBSIDIAN -> com.example.ui.theme.NeuDarkShadowLight
          }
          val previewAccent = when (mode) {
            AppThemeMode.SKY_WHITE -> Color(0xFF0284C7)
            AppThemeMode.WHITE_CLINICAL -> Color(0xFF0284C7)
            AppThemeMode.DARK_OBSIDIAN -> Color(0xFF38BDF8)
          }
          val previewText = when (mode) {
            AppThemeMode.SKY_WHITE -> Color(0xFF0F2942)
            AppThemeMode.WHITE_CLINICAL -> Color(0xFF0F2942)
            AppThemeMode.DARK_OBSIDIAN -> Color(0xFFF1F5F9)
          }

          Box(
            modifier = Modifier
              .weight(1f)
              .fillMaxHeight()
              .then(
                if (isSelected) {
                  Modifier.neumorphicInset(
                    shape = IosSharpWellShape,
                    depth = 2.5.dp,
                    blurRadius = 5.dp,
                    accentTint = neu.primaryAccent,
                    accentTintAlpha = 0.08f,
                    borderColor = neu.primaryAccent.copy(alpha = 0.45f),
                    neu = neu
                  )
                } else {
                  Modifier.neumorphicExtruded(
                    shape = IosSharpWellShape,
                    elevation = 2.5.dp,
                    blurRadius = 5.dp,
                    borderAlpha = 0.22f,
                    neu = neu
                  )
                }
              )
              .clickable {
                HodProfileSettingsStore.setThemeMode(context, mode)
                onShowStatusBanner("Appearance switched to ${mode.displayName} (${mode.subtitle})!")
              }
              .testTag("theme_option_${mode.id}")
          ) {
            Column(
              modifier = Modifier
                .fillMaxHeight()
                .padding(9.dp),
              verticalArrangement = Arrangement.SpaceBetween
            ) {
              // Mini Neumorphic Preview Window showing crisp white card on airy sky canvas
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(48.dp)
                  .clip(IosSharpButtonShape)
                  .background(previewCanvasBg)
                  .border(1.dp, previewDarkShadow.copy(alpha = 0.55f), IosSharpButtonShape)
                  .padding(6.dp)
              ) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                      Box(
                        modifier = Modifier
                          .size(6.dp)
                          .clip(IosSharpMicroShape)
                          .background(previewAccent)
                      )
                      Box(
                        modifier = Modifier
                          .size(6.dp)
                          .clip(IosSharpMicroShape)
                          .background(previewText.copy(alpha = 0.35f))
                      )
                    }
                    if (isSelected) {
                      Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Selected Theme",
                        tint = previewAccent,
                        modifier = Modifier.size(13.dp)
                      )
                    }
                  }
                  Box(
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(16.dp)
                      .clip(IosSharpMicroShape)
                      .background(previewCardBg)
                      .border(
                        width = 0.9.dp,
                        brush = Brush.linearGradient(listOf(previewLightShadow, previewDarkShadow)),
                        shape = IosSharpMicroShape
                      )
                      .padding(horizontal = 5.dp),
                    contentAlignment = Alignment.CenterStart
                  ) {
                    Box(
                      modifier = Modifier
                        .width(26.dp)
                        .height(4.dp)
                        .clip(IosSharpMicroShape)
                        .background(previewAccent.copy(alpha = 0.82f))
                    )
                  }
                }
              }

              Spacer(modifier = Modifier.height(7.dp))

              Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  text = mode.displayName,
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.ExtraBold,
                  fontSize = 11.5.sp,
                  lineHeight = 14.sp,
                  letterSpacing = (-0.15).sp,
                  color = if (isSelected) neu.primaryAccent else neu.textPrimary,
                  maxLines = 1,
                  softWrap = false,
                  overflow = TextOverflow.Ellipsis
                )
                Text(
                  text = mode.subtitle,
                  style = MaterialTheme.typography.bodySmall,
                  fontSize = 9.sp,
                  lineHeight = 11.5.sp,
                  color = neu.textSecondary,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis
                )
              }

              Spacer(modifier = Modifier.height(6.dp))

              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(IosSharpMicroShape)
                  .background(if (isSelected) neu.primaryAccent else neu.surfaceInset)
                  .padding(vertical = 4.dp),
                contentAlignment = Alignment.Center
              ) {
                Text(
                  text = if (isSelected) "ACTIVE" else "SELECT",
                  fontFamily = JetBrainsMonoFontFamily,
                  fontSize = 9.sp,
                  fontWeight = FontWeight.ExtraBold,
                  color = if (isSelected) Color.White else neu.textSecondary,
                  maxLines = 1,
                  softWrap = false
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun GitHubOtaAppUpdateCard(
  onTriggerHolidaySync: (String) -> Unit,
  onShowStatusBanner: (String) -> Unit
) {
  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()
  val neu = LocalNeumorphicColors.current

  var ghOwner by rememberSaveable {
    mutableStateOf(GitHubAppUpdaterService.getOwner(context))
  }
  var ghRepo by rememberSaveable {
    mutableStateOf(GitHubAppUpdaterService.getRepo(context))
  }
  var ghBranch by rememberSaveable {
    mutableStateOf(GitHubAppUpdaterService.getBranch(context))
  }
  var autoCheckRelease by remember {
    mutableStateOf(GitHubAppUpdaterService.isAutoCheckOnLaunchEnabled(context))
  }
  var showRepoConfigFields by rememberSaveable {
    mutableStateOf(false)
  }
  var isCheckingGitHub by remember {
    mutableStateOf(false)
  }
  var latestCheckResult by remember {
    mutableStateOf<GitHubUpdateCheckResult?>(null)
  }
  var lastSyncedSummary by remember {
    mutableStateOf(GitHubAppUpdaterService.getLastCheckSummary(context))
  }
  var lastSyncedSha by remember {
    mutableStateOf(GitHubAppUpdaterService.getLastSyncedSha(context))
  }

  // Automatically query GitHub when the updater card opens so live repo & release links are ready
  androidx.compose.runtime.LaunchedEffect(Unit) {
    if (latestCheckResult == null && !isCheckingGitHub) {
      isCheckingGitHub = true
      val result = GitHubAppUpdaterService.checkForUpdatesFromGitHub(
        context = context,
        ownerInput = ghOwner,
        repoInput = ghRepo,
        branchInput = ghBranch
      )
      isCheckingGitHub = false
      latestCheckResult = result
      if (result.resolvedRepo.isNotBlank() && ghRepo.isBlank()) {
        ghRepo = result.resolvedRepo
      }
      lastSyncedSummary = GitHubAppUpdaterService.getLastCheckSummary(context)
      lastSyncedSha = GitHubAppUpdaterService.getLastSyncedSha(context)
    }
  }

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .neumorphicExtruded(
        shape = IosSharpCardShape,
        elevation = 5.dp,
        blurRadius = 10.dp,
        accentTint = neu.secondaryAccent,
        accentTintAlpha = 0.035f,
        borderAlpha = 0.30f,
        neu = neu
      )
      .testTag("github_ota_app_update_card")
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      // Header Row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.weight(1f)
        ) {
          Box(
            modifier = Modifier
              .size(38.dp)
              .neumorphicInset(
                shape = IosSharpButtonShape,
                depth = 2.5.dp,
                blurRadius = 5.dp,
                accentTint = neu.secondaryAccent,
                accentTintAlpha = 0.14f,
                neu = neu
              ),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Default.CloudSync,
              contentDescription = "GitHub APK Updater",
              tint = neu.secondaryAccent,
              modifier = Modifier.size(20.dp)
            )
          }
          Column {
            Text(
              text = "GITHUB RELEASE & APK AUTO-UPDATER",
              style = MaterialTheme.typography.labelSmall,
              color = neu.secondaryAccent,
              fontWeight = FontWeight.ExtraBold
            )
            Text(
              text = "Sync & Update App from GitHub",
              style = MaterialTheme.typography.titleSmall,
              color = neu.textPrimary,
              fontWeight = FontWeight.ExtraBold
            )
          }
        }

        val badgeResult = latestCheckResult
        val statusText = when {
          isCheckingGitHub -> "SYNCING..."
          badgeResult != null && badgeResult.hasDirectApkAsset && badgeResult.updateAvailable -> "APK READY"
          badgeResult != null && badgeResult.hasDirectApkAsset -> "APK VERIFIED"
          badgeResult != null && badgeResult.isSuccess -> "REPO LINKED"
          else -> "v${BuildConfig.VERSION_NAME} (#${BuildConfig.VERSION_CODE})"
        }
        val statusColor = when {
          isCheckingGitHub -> BadgePlGold
          badgeResult != null && badgeResult.hasDirectApkAsset -> EmeraldOptimal
          badgeResult != null && badgeResult.isSuccess -> neu.primaryAccent
          else -> neu.secondaryAccent
        }

        Box(
          modifier = Modifier
            .neumorphicInset(
              shape = IosSharpBadgeShape,
              depth = 2.dp,
              blurRadius = 4.dp,
              accentTint = statusColor,
              accentTintAlpha = 0.12f,
              borderColor = statusColor.copy(alpha = 0.45f),
              neu = neu
            )
        ) {
          Text(
            text = statusText,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
            color = statusColor,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
          )
        }
      }

      // Version & Repository Telemetry Bar
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .neumorphicInset(
            shape = IosSharpWellShape,
            depth = 2.5.dp,
            blurRadius = 5.dp,
            accentTint = neu.secondaryAccent,
            accentTintAlpha = 0.04f,
            borderColor = neu.hairlineDivider,
            neu = neu
          )
      ) {
        Column(
          modifier = Modifier.padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "Installed Build: v${BuildConfig.VERSION_NAME} (Code ${BuildConfig.VERSION_CODE})",
              style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
              color = neu.secondaryAccent,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = if (ghRepo.isNotBlank()) "$ghOwner/$ghRepo ($ghBranch)" else "$ghOwner (Auto-Detect Repo)",
              style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
              color = neu.primaryAccent,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis
            )
          }

          val check = latestCheckResult
          if (check != null) {
            Text(
              text = check.statusMessage,
              style = MaterialTheme.typography.bodySmall,
              color = if (check.isSuccess) neu.textPrimary else StatusAlertRed,
              fontWeight = FontWeight.SemiBold
            )
            if (check.isSuccess) {
              Text(
                text = "Latest Release: ${check.remoteVersionLabel} • Commit #${check.latestCommitShaShort} (${check.publishedAtFormatted})",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = neu.secondaryAccent
              )
              if (check.latestCommitMessage.isNotBlank()) {
                Text(
                  text = "Changelog: ${check.latestCommitMessage}",
                  style = MaterialTheme.typography.labelSmall,
                  color = neu.textSecondary,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis
                )
              }
            }
          } else {
            Text(
              text = lastSyncedSummary +
                if (lastSyncedSha.isNotBlank()) " • Commit #$lastSyncedSha" else "",
              style = MaterialTheme.typography.bodySmall,
              color = neu.textSecondary
            )
          }
        }
      }

      // Primary Action Row: 1-Tap Check & Sync + Direct APK Download / Verified Release Page
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        // Button 1: Check & Sync with GitHub (Tactile Extruded Soft-UI Pill)
        Box(
          modifier = Modifier
            .weight(1f)
            .height(42.dp)
            .neumorphicExtruded(
              shape = IosSharpButtonShape,
              elevation = 3.dp,
              blurRadius = 6.dp,
              accentTint = neu.secondaryAccent,
              accentTintAlpha = 0.14f,
              borderAlpha = 0.45f,
              neu = neu
            )
            .clickable {
              if (!isCheckingGitHub) {
                isCheckingGitHub = true
                GitHubAppUpdaterService.saveGitHubCoordinates(context, ghOwner, ghRepo, ghBranch)
                coroutineScope.launch {
                  val result = GitHubAppUpdaterService.checkForUpdatesFromGitHub(
                    context = context,
                    ownerInput = ghOwner,
                    repoInput = ghRepo,
                    branchInput = ghBranch
                  )
                  isCheckingGitHub = false
                  latestCheckResult = result
                  val savedRepo = GitHubAppUpdaterService.getRepo(context)
                  if (savedRepo.isNotBlank() && ghRepo.isBlank()) {
                    ghRepo = savedRepo
                  }
                  lastSyncedSummary = GitHubAppUpdaterService.getLastCheckSummary(context)
                  lastSyncedSha = GitHubAppUpdaterService.getLastSyncedSha(context)
                  onTriggerHolidaySync("Fetch and verify 2026 and 2027 Tamil Nadu Government Public Holidays (GH) and Restricted Holidays (RH/RL)")
                  onShowStatusBanner(result.statusMessage)
                }
              }
            }
            .testTag("check_github_apk_update_btn"),
          contentAlignment = Alignment.Center
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 10.dp)
          ) {
            if (isCheckingGitHub) {
              CircularProgressIndicator(
                modifier = Modifier.size(15.dp),
                strokeWidth = 2.dp,
                color = neu.secondaryAccent
              )
            } else {
              Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = null,
                tint = neu.secondaryAccent,
                modifier = Modifier.size(16.dp)
              )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = if (isCheckingGitHub) "Checking..." else "Sync GitHub",
              fontSize = 12.sp,
              fontWeight = FontWeight.ExtraBold,
              color = neu.secondaryAccent,
              maxLines = 1,
              softWrap = false
            )
          }
        }

        // Button 2: Download & Update APK Now / Open Verified GitHub Release (Zero 404!)
        Box(
          modifier = Modifier
            .weight(1.15f)
            .height(42.dp)
            .neumorphicExtruded(
              shape = IosSharpButtonShape,
              elevation = 3.dp,
              blurRadius = 6.dp,
              surfaceColor = neu.primaryAccent,
              neu = neu
            )
            .clickable {
              GitHubAppUpdaterService.saveGitHubCoordinates(context, ghOwner, ghRepo, ghBranch)
              val currentCheck = latestCheckResult
              if (currentCheck != null && currentCheck.isSuccess && currentCheck.directApkDownloadUrl.isNotBlank()) {
                val downloadedApk = GitHubAppUpdaterService.markUpdateDownloadedAndOpenUrl(
                  context = context,
                  apkOrReleaseUrl = currentCheck.directApkDownloadUrl,
                  syncedVersionId = currentCheck.latestCommitShaShort,
                  versionLabel = currentCheck.remoteVersionLabel
                )
                lastSyncedSummary = GitHubAppUpdaterService.getLastCheckSummary(context)
                lastSyncedSha = GitHubAppUpdaterService.getLastSyncedSha(context)
                if (downloadedApk) {
                  onShowStatusBanner("Downloading verified APK (${currentCheck.remoteVersionLabel}) from GitHub Releases...")
                } else {
                  onShowStatusBanner("Opened verified GitHub Release page (${currentCheck.remoteVersionLabel}) for ${currentCheck.resolvedOwner}/${currentCheck.resolvedRepo}")
                }
              } else {
                isCheckingGitHub = true
                coroutineScope.launch {
                  val result = GitHubAppUpdaterService.checkForUpdatesFromGitHub(
                    context = context,
                    ownerInput = ghOwner,
                    repoInput = ghRepo,
                    branchInput = ghBranch
                  )
                  isCheckingGitHub = false
                  latestCheckResult = result
                  val savedRepo = GitHubAppUpdaterService.getRepo(context)
                  if (savedRepo.isNotBlank() && ghRepo.isBlank()) {
                    ghRepo = savedRepo
                  }
                  if (result.directApkDownloadUrl.isNotBlank()) {
                    val downloadedApk = GitHubAppUpdaterService.markUpdateDownloadedAndOpenUrl(
                      context = context,
                      apkOrReleaseUrl = result.directApkDownloadUrl,
                      syncedVersionId = result.latestCommitShaShort,
                      versionLabel = result.remoteVersionLabel
                    )
                    lastSyncedSummary = GitHubAppUpdaterService.getLastCheckSummary(context)
                    lastSyncedSha = GitHubAppUpdaterService.getLastSyncedSha(context)
                    if (downloadedApk) {
                      onShowStatusBanner("Downloading verified APK (${result.remoteVersionLabel}) from GitHub Releases...")
                    } else {
                      onShowStatusBanner("Opened verified GitHub Release page (${result.remoteVersionLabel}) for ${result.resolvedOwner}/${result.resolvedRepo}")
                    }
                  } else {
                    onShowStatusBanner(result.statusMessage)
                  }
                }
              }
            }
            .testTag("download_github_apk_update_btn"),
          contentAlignment = Alignment.Center
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 10.dp)
          ) {
            Icon(
              imageVector = Icons.Default.CloudSync,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = if (latestCheckResult?.hasDirectApkAsset == false && latestCheckResult?.isSuccess == true) {
                "Open Release ↗"
              } else {
                "Update APK Now"
              },
              fontSize = 12.sp,
              fontWeight = FontWeight.ExtraBold,
              color = Color.White,
              maxLines = 1,
              softWrap = false
            )
          }
        }
      }

      // Direct GitHub Page Quick-Link Dock (Repo Page | Releases | Actions APK Build)
      val activeOwner = latestCheckResult?.resolvedOwner?.ifBlank { ghOwner } ?: ghOwner.ifBlank { "Kasi72" }
      val activeRepo = latestCheckResult?.resolvedRepo?.ifBlank { ghRepo } ?: ghRepo
      val resolvedRepoUrl = if (activeRepo.isNotBlank()) {
        "https://github.com/$activeOwner/$activeRepo"
      } else {
        "https://github.com/$activeOwner?tab=repositories"
      }
      val resolvedReleasesUrl = latestCheckResult?.releasePageUrl?.ifBlank {
        if (activeRepo.isNotBlank()) "https://github.com/$activeOwner/$activeRepo/releases" else resolvedRepoUrl
      } ?: if (activeRepo.isNotBlank()) "https://github.com/$activeOwner/$activeRepo/releases" else resolvedRepoUrl
      val resolvedActionsUrl = latestCheckResult?.actionsPageUrl?.ifBlank {
        if (activeRepo.isNotBlank()) "https://github.com/$activeOwner/$activeRepo/actions" else resolvedRepoUrl
      } ?: if (activeRepo.isNotBlank()) "https://github.com/$activeOwner/$activeRepo/actions" else resolvedRepoUrl

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .neumorphicInset(
            shape = IosSharpWellShape,
            depth = 2.dp,
            blurRadius = 4.dp,
            neu = neu
          )
          .padding(4.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Box(
            modifier = Modifier
              .weight(1f)
              .height(32.dp)
              .neumorphicExtruded(
                shape = IosSharpButtonShape,
                elevation = 2.dp,
                blurRadius = 4.dp,
                accentTint = neu.primaryAccent,
                accentTintAlpha = 0.06f,
                borderAlpha = 0.34f,
                neu = neu
              )
              .clickable {
                GitHubAppUpdaterService.markUpdateDownloadedAndOpenUrl(
                  context = context,
                  apkOrReleaseUrl = resolvedRepoUrl
                )
              }
              .testTag("open_github_repo_web_btn"),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = "GitHub Page ↗",
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 10.sp,
              fontWeight = FontWeight.ExtraBold,
              color = neu.primaryAccent,
              maxLines = 1,
              softWrap = false
            )
          }

          Box(
            modifier = Modifier
              .weight(1f)
              .height(32.dp)
              .neumorphicExtruded(
                shape = IosSharpButtonShape,
                elevation = 2.dp,
                blurRadius = 4.dp,
                accentTint = EmeraldOptimal,
                accentTintAlpha = 0.07f,
                borderAlpha = 0.36f,
                neu = neu
              )
              .clickable {
                GitHubAppUpdaterService.markUpdateDownloadedAndOpenUrl(
                  context = context,
                  apkOrReleaseUrl = resolvedReleasesUrl
                )
              }
              .testTag("open_github_releases_web_btn"),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = "Releases ↗",
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 10.sp,
              fontWeight = FontWeight.ExtraBold,
              color = EmeraldOptimal,
              maxLines = 1,
              softWrap = false
            )
          }

          Box(
            modifier = Modifier
              .weight(1f)
              .height(32.dp)
              .neumorphicExtruded(
                shape = IosSharpButtonShape,
                elevation = 2.dp,
                blurRadius = 4.dp,
                accentTint = neu.secondaryAccent,
                accentTintAlpha = 0.07f,
                borderAlpha = 0.36f,
                neu = neu
              )
              .clickable {
                GitHubAppUpdaterService.markUpdateDownloadedAndOpenUrl(
                  context = context,
                  apkOrReleaseUrl = resolvedActionsUrl
                )
              }
              .testTag("open_github_actions_web_btn"),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = "APK Actions ↗",
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 10.sp,
              fontWeight = FontWeight.ExtraBold,
              color = neu.secondaryAccent,
              maxLines = 1,
              softWrap = false
            )
          }
        }
      }

      // Secondary Bar: Configure GitHub Repo Coordinates
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Box(
          modifier = Modifier
            .neumorphicInset(
              shape = IosSharpBadgeShape,
              depth = 2.dp,
              blurRadius = 4.dp,
              borderColor = neu.secondaryAccent.copy(alpha = 0.35f),
              neu = neu
            )
            .clickable { showRepoConfigFields = !showRepoConfigFields }
            .testTag("toggle_github_repo_config_btn")
        ) {
          Text(
            text = if (showRepoConfigFields) {
              "Hide GitHub Repo Settings"
            } else {
              "Configure GitHub Repo (${if (activeRepo.isNotBlank()) "$activeOwner/$activeRepo" else activeOwner})"
            },
            style = MaterialTheme.typography.labelSmall,
            color = neu.secondaryAccent,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
          )
        }
      }

      if (showRepoConfigFields) {
        Column(
          verticalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
              modifier = Modifier
                .weight(1f)
                .neumorphicInset(shape = IosSharpWellShape, depth = 3.dp, blurRadius = 6.dp, neu = neu)
            ) {
              OutlinedTextField(
                value = ghOwner,
                onValueChange = { newVal ->
                  ghOwner = newVal.trim()
                  GitHubAppUpdaterService.saveGitHubCoordinates(context, ghOwner, ghRepo, ghBranch)
                },
                label = { Text("GitHub Owner / Username") },
                singleLine = true,
                shape = IosSharpWellShape,
                colors = OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = neu.primaryAccent.copy(alpha = 0.55f),
                  unfocusedBorderColor = Color.Transparent,
                  focusedContainerColor = Color.Transparent,
                  unfocusedContainerColor = Color.Transparent
                ),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("github_owner_input")
              )
            }
            Box(
              modifier = Modifier
                .weight(0.7f)
                .neumorphicInset(shape = IosSharpWellShape, depth = 3.dp, blurRadius = 6.dp, neu = neu)
            ) {
              OutlinedTextField(
                value = ghBranch,
                onValueChange = { newVal ->
                  ghBranch = newVal.trim()
                  GitHubAppUpdaterService.saveGitHubCoordinates(context, ghOwner, ghRepo, ghBranch)
                },
                label = { Text("Branch") },
                singleLine = true,
                shape = IosSharpWellShape,
                colors = OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = neu.primaryAccent.copy(alpha = 0.55f),
                  unfocusedBorderColor = Color.Transparent,
                  focusedContainerColor = Color.Transparent,
                  unfocusedContainerColor = Color.Transparent
                ),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("github_branch_input")
              )
            }
          }
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .neumorphicInset(shape = IosSharpWellShape, depth = 3.dp, blurRadius = 6.dp, neu = neu)
          ) {
            OutlinedTextField(
              value = ghRepo,
              onValueChange = { newVal ->
                ghRepo = newVal.trim()
                GitHubAppUpdaterService.saveGitHubCoordinates(context, ghOwner, ghRepo, ghBranch)
              },
              label = { Text("Repository Name (leave blank to auto-detect latest repo)") },
              singleLine = true,
              shape = IosSharpWellShape,
              colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = neu.primaryAccent.copy(alpha = 0.55f),
                unfocusedBorderColor = Color.Transparent,
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent
              ),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("github_repo_input")
            )
          }

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Auto-Check GitHub for New APK Releases on Launch",
                style = MaterialTheme.typography.bodySmall,
                color = neu.textPrimary,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = "Automatically checks github.com/$ghOwner for fresh APK builds when the app starts",
                style = MaterialTheme.typography.labelSmall,
                color = neu.textSecondary
              )
            }
            Spacer(modifier = Modifier.width(10.dp))
            NeumorphicSwitch(
              checked = autoCheckRelease,
              onCheckedChange = { enabled ->
                autoCheckRelease = enabled
                GitHubAppUpdaterService.setAutoCheckOnLaunchEnabled(context, enabled)
                onShowStatusBanner(
                  if (enabled) "Enabled automatic GitHub APK release check on startup"
                  else "Disabled automatic GitHub APK release check"
                )
              },
              accentColor = neu.primaryAccent,
              modifier = Modifier.testTag("toggle_auto_check_github_apk")
            )
          }
        }
      }
    }
  }
}

@Composable
private fun FirebaseRemoteConfigHolidayCard(
  holidaySyncStatus: HolidaySyncStatus,
  onTriggerHolidaySync: (String) -> Unit,
  onShowStatusBanner: (String) -> Unit
) {
  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()
  val neu = LocalNeumorphicColors.current
  val localRepo = remember(context) {
    LocalHolidayRepository(TnHolidayDatabase.getInstance(context).holidayDao())
  }

  var rcSnapshot by remember {
    mutableStateOf(TnHolidayRemoteConfigService.getPersistedSnapshot(context))
  }
  var isFetchingRc by remember {
    mutableStateOf(false)
  }
  var realtimeListenerEnabled by remember {
    mutableStateOf(TnHolidayRemoteConfigService.isRealtimeConfigListenerEnabled(context))
  }
  var showJsonInspector by rememberSaveable {
    mutableStateOf(false)
  }
  var customJsonText by rememberSaveable {
    mutableStateOf(rcSnapshot.rawHolidayJsonPreview)
  }
  var customVersionTag by rememberSaveable {
    mutableStateOf("2026.11-GO-Ms-842-LivePatch")
  }

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .neumorphicExtruded(
        shape = IosSharpCardShape,
        elevation = 5.dp,
        blurRadius = 10.dp,
        accentTint = neu.primaryAccent,
        accentTintAlpha = 0.035f,
        borderAlpha = 0.30f,
        neu = neu
      )
      .testTag("firebase_remote_config_holiday_card")
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      // Header Row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.weight(1f)
        ) {
          Box(
            modifier = Modifier
              .size(38.dp)
              .neumorphicInset(
                shape = IosSharpButtonShape,
                depth = 2.5.dp,
                blurRadius = 5.dp,
                accentTint = neu.primaryAccent,
                accentTintAlpha = 0.14f,
                neu = neu
              ),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Default.CloudSync,
              contentDescription = "Firebase Remote Config",
              tint = neu.primaryAccent,
              modifier = Modifier.size(20.dp)
            )
          }
          Column {
            Text(
              text = "FIREBASE REMOTE CONFIG • DYNAMIC HOLIDAY DB",
              style = MaterialTheme.typography.labelSmall,
              color = neu.primaryAccent,
              fontWeight = FontWeight.ExtraBold
            )
            Text(
              text = "Zero-Store-Update TN Holiday Calendar Sync",
              style = MaterialTheme.typography.titleSmall,
              color = neu.textPrimary,
              fontWeight = FontWeight.ExtraBold
            )
          }
        }

        val rcBadgeAccent = if (isFetchingRc) BadgePlGold else neu.primaryAccent
        Box(
          modifier = Modifier
            .neumorphicInset(
              shape = IosSharpBadgeShape,
              depth = 2.dp,
              blurRadius = 4.dp,
              accentTint = rcBadgeAccent,
              accentTintAlpha = 0.12f,
              borderColor = rcBadgeAccent.copy(alpha = 0.45f),
              neu = neu
            )
        ) {
          Text(
            text = if (isFetchingRc) "FETCHING RC..." else "LIVE RC ACTIVE",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
            color = rcBadgeAccent,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
          )
        }
      }

      // 3-Column Telemetry Strip
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        SettingsMetricPill(
          label = "RC Catalog Version",
          value = rcSnapshot.catalogVersion.take(18),
          accent = neu.secondaryAccent,
          modifier = Modifier
            .weight(1.25f)
            .fillMaxHeight()
        )
        SettingsMetricPill(
          label = "RC Dynamic Items",
          value = "${rcSnapshot.upsertedHolidayCount} Holidays",
          accent = neu.primaryAccent,
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
        )
        SettingsMetricPill(
          label = "Config Stream",
          value = if (realtimeListenerEnabled) "REAL-TIME" else "MANUAL",
          accent = EmeraldOptimal,
          modifier = Modifier
            .weight(0.9f)
            .fillMaxHeight()
        )
      }

      // Active Remote Config Parameter Summary Box
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .neumorphicInset(
            shape = IosSharpWellShape,
            depth = 2.5.dp,
            blurRadius = 5.dp,
            accentTint = neu.primaryAccent,
            accentTintAlpha = 0.04f,
            borderColor = neu.hairlineDivider,
            neu = neu
          )
      ) {
        Column(
          modifier = Modifier.padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
          Text(
            text = rcSnapshot.announcementBanner.ifBlank { holidaySyncStatus.remoteConfigBanner },
            style = MaterialTheme.typography.bodySmall,
            color = neu.textPrimary,
            fontWeight = FontWeight.SemiBold
          )
          Text(
            text = "Source: ${rcSnapshot.fetchSourceLabel} • Last Fetched: ${rcSnapshot.lastFetchedFormatted}",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
            color = neu.secondaryAccent
          )
          Text(
            text = "Parameter Key: ${TnHolidayRemoteConfigService.KEY_HOLIDAYS_REMOTE_JSON} → Room DB (tn_holidays)",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
            color = neu.textSecondary
          )
        }
      }

      // Primary Action Row: Fetch & Activate Now + Inspect / Test JSON Override
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Box(
          modifier = Modifier
            .weight(1.2f)
            .height(42.dp)
            .neumorphicExtruded(
              shape = IosSharpButtonShape,
              elevation = 3.dp,
              blurRadius = 6.dp,
              surfaceColor = neu.primaryAccent,
              neu = neu
            )
            .clickable {
              if (!isFetchingRc) {
                isFetchingRc = true
                coroutineScope.launch {
                  val updated = TnHolidayRemoteConfigService.fetchAndApplyRemoteHolidays(
                    context = context,
                    localRepo = localRepo,
                    forceZeroCacheInterval = true
                  )
                  rcSnapshot = updated
                  customJsonText = updated.rawHolidayJsonPreview
                  isFetchingRc = false
                  onTriggerHolidaySync("RemoteConfig Force Sync (${updated.catalogVersion})")
                  onShowStatusBanner(
                    "Fetched & Activated Firebase Remote Config (${updated.catalogVersion} • ${updated.upsertedHolidayCount} holidays synced to Room DB)!"
                  )
                }
              }
            }
            .testTag("fetch_remote_config_holidays_btn"),
          contentAlignment = Alignment.Center
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 10.dp)
          ) {
            if (isFetchingRc) {
              CircularProgressIndicator(
                modifier = Modifier.size(15.dp),
                strokeWidth = 2.dp,
                color = Color.White
              )
            } else {
              Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp)
              )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = if (isFetchingRc) "Fetching RC..." else "Fetch & Activate RC",
              fontSize = 12.sp,
              fontWeight = FontWeight.ExtraBold,
              color = Color.White,
              maxLines = 1,
              softWrap = false
            )
          }
        }

        Box(
          modifier = Modifier
            .weight(1f)
            .height(42.dp)
            .neumorphicExtruded(
              shape = IosSharpButtonShape,
              elevation = 3.dp,
              blurRadius = 6.dp,
              accentTint = neu.secondaryAccent,
              accentTintAlpha = 0.14f,
              borderAlpha = 0.45f,
              neu = neu
            )
            .clickable { showJsonInspector = !showJsonInspector }
            .testTag("toggle_remote_config_json_inspector_btn"),
          contentAlignment = Alignment.Center
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 10.dp)
          ) {
            Icon(
              imageVector = Icons.Default.Tune,
              contentDescription = null,
              tint = neu.secondaryAccent,
              modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = if (showJsonInspector) "Hide RC JSON" else "Inspect RC JSON",
              fontSize = 12.sp,
              fontWeight = FontWeight.ExtraBold,
              color = neu.secondaryAccent,
              maxLines = 1,
              softWrap = false
            )
          }
        }
      }

      // Real-Time ConfigUpdateListener Toggle Row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Real-Time Firebase ConfigUpdateListener",
            style = MaterialTheme.typography.bodySmall,
            color = neu.textPrimary,
            fontWeight = FontWeight.Bold
          )
          Text(
            text = "Automatically pushes new Tamil Nadu G.O. & Erode Collectorate holidays into Room DB the moment they are published in Firebase Console",
            style = MaterialTheme.typography.labelSmall,
            color = neu.textSecondary
          )
        }
        Spacer(modifier = Modifier.width(10.dp))
        NeumorphicSwitch(
          checked = realtimeListenerEnabled,
          onCheckedChange = { enabled ->
            realtimeListenerEnabled = enabled
            TnHolidayRemoteConfigService.setRealtimeConfigListenerEnabled(context, enabled)
            onShowStatusBanner(
              if (enabled) "Enabled real-time Firebase Remote Config listener for TN Holidays"
              else "Paused real-time Firebase Remote Config listener"
            )
          },
          accentColor = neu.primaryAccent,
          modifier = Modifier.testTag("toggle_realtime_remote_config_listener")
        )
      }

      // Expandable JSON Inspector & Live Dynamic Payload Tester
      if (showJsonInspector) {
        Column(
          verticalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          OutlinedTextField(
            value = customVersionTag,
            onValueChange = { customVersionTag = it },
            label = { Text("Remote Config Version Tag (tn_holiday_catalog_version)") },
            singleLine = true,
            shape = IosSharpButtonShape,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("rc_version_tag_input")
          )
          OutlinedTextField(
            value = customJsonText,
            onValueChange = { customJsonText = it },
            label = { Text("tn_holidays_remote_json Payload (Dynamic GH / RL Array)") },
            minLines = 4,
            maxLines = 8,
            shape = IosSharpButtonShape,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("rc_holidays_json_input")
          )
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(42.dp)
              .neumorphicExtruded(
                shape = IosSharpButtonShape,
                elevation = 3.dp,
                blurRadius = 6.dp,
                accentTint = neu.secondaryAccent,
                accentTintAlpha = 0.16f,
                borderAlpha = 0.45f,
                neu = neu
              )
              .clickable {
                coroutineScope.launch {
                  val applied = TnHolidayRemoteConfigService.applyCustomRemoteConfigJsonPayload(
                    context = context,
                    localRepo = localRepo,
                    customJsonArrayStr = customJsonText,
                    customVersionTag = customVersionTag
                  )
                  rcSnapshot = applied
                  onTriggerHolidaySync("RemoteConfig Custom JSON Override (${applied.catalogVersion})")
                  onShowStatusBanner(
                    "Applied ${applied.upsertedHolidayCount} dynamic holiday(s) from Remote Config JSON into Room DB!"
                  )
                }
              }
              .testTag("apply_rc_custom_json_btn"),
            contentAlignment = Alignment.Center
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
              modifier = Modifier.padding(horizontal = 12.dp)
            ) {
              Icon(
                imageVector = Icons.Default.Save,
                contentDescription = null,
                tint = neu.secondaryAccent,
                modifier = Modifier.size(16.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "Apply Dynamic Remote Config JSON to Holiday DB Now",
                fontWeight = FontWeight.ExtraBold,
                color = neu.secondaryAccent,
                fontSize = 12.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun GitHubReleaseNotesUpdateDialog(
  update: GitHubUpdateCheckResult,
  onDownloadNow: () -> Unit,
  onDismissLater: () -> Unit
) {
  val neu = LocalNeumorphicColors.current
  val accent = if (update.hasDirectApkAsset) EmeraldOptimal else neu.primaryAccent
  val releaseNotesDisplay = remember(update.releaseBody, update.latestCommitMessage) {
    val cleanBody = update.releaseBody
      .replace(Regex("(?m)^#+\\s*"), "• ")
      .replace("**", "")
      .trim()
    when {
      cleanBody.isNotBlank() -> cleanBody.take(650)
      update.latestCommitMessage.isNotBlank() -> "• ${update.latestCommitMessage}"
      else -> "Latest verified build on GitHub (${update.resolvedOwner}/${update.resolvedRepo})."
    }
  }

  Dialog(
    onDismissRequest = onDismissLater,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 18.dp)
        .neumorphicExtruded(
          shape = RoundedCornerShape(22.dp),
          elevation = 7.dp,
          blurRadius = 14.dp,
          accentTint = accent,
          accentTintAlpha = 0.04f,
          borderAlpha = 0.36f,
          neu = neu
        )
        .padding(18.dp)
        .testTag("github_release_notes_dialog")
    ) {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        // Header Row
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
          ) {
            Box(
              modifier = Modifier
                .size(38.dp)
                .neumorphicInset(
                  shape = RoundedCornerShape(11.dp),
                  depth = 2.4.dp,
                  blurRadius = 5.dp,
                  accentTint = accent,
                  accentTintAlpha = 0.14f,
                  neu = neu
                ),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Default.CloudSync,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp)
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = if (update.updateAvailable) "NEW APP UPDATE AVAILABLE" else "GITHUB RELEASE STATUS",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 9.5.sp,
                letterSpacing = 0.4.sp,
                fontWeight = FontWeight.ExtraBold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              Text(
                text = "${update.resolvedOwner}/${update.resolvedRepo.ifBlank { "Releases" }}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = neu.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
          Box(
            modifier = Modifier
              .size(32.dp)
              .neumorphicExtruded(
                shape = CircleShape,
                elevation = 2.dp,
                blurRadius = 4.dp,
                neu = neu
              )
              .clickable { onDismissLater() },
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Default.Close,
              contentDescription = "Close",
              tint = neu.textSecondary,
              modifier = Modifier.size(16.dp)
            )
          }
        }

        // 2-Column Recessed Version Comparison Strip (Installed -> Latest)
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Box(
            modifier = Modifier
              .weight(1f)
              .fillMaxHeight()
              .neumorphicInset(
                shape = RoundedCornerShape(13.dp),
                depth = 2.6.dp,
                blurRadius = 5.5.dp,
                neu = neu
              )
              .padding(horizontal = 10.dp, vertical = 9.dp)
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(
                text = "INSTALLED",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Bold,
                color = neu.textSecondary
              )
              Text(
                text = update.currentInstalledVersion,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                color = neu.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }

          Box(
            modifier = Modifier
              .weight(1f)
              .fillMaxHeight()
              .neumorphicInset(
                shape = RoundedCornerShape(13.dp),
                depth = 2.6.dp,
                blurRadius = 5.5.dp,
                accentTint = accent,
                accentTintAlpha = 0.08f,
                borderColor = accent.copy(alpha = 0.32f),
                neu = neu
              )
              .padding(horizontal = 10.dp, vertical = 9.dp)
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(
                text = "LATEST ON GITHUB",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Bold,
                color = accent
              )
              Text(
                text = update.remoteVersionLabel,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
        }

        // Release Notes / Changelog Carved Well
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .neumorphicInset(
              shape = RoundedCornerShape(14.dp),
              depth = 2.6.dp,
              blurRadius = 5.5.dp,
              neu = neu
            )
            .padding(12.dp)
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "WHAT'S NEW / RELEASE NOTES",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold,
                color = neu.primaryAccent
              )
              if (update.publishedAtFormatted.isNotBlank()) {
                Text(
                  text = update.publishedAtFormatted,
                  fontFamily = JetBrainsMonoFontFamily,
                  fontSize = 8.5.sp,
                  color = neu.textSecondary
                )
              }
            }
            Text(
              text = releaseNotesDisplay,
              style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 11.5.sp,
                lineHeight = 16.sp
              ),
              color = neu.textPrimary,
              maxLines = 8,
              overflow = TextOverflow.Ellipsis
            )
          }
        }

        // Action Row (Later | Download APK / Open Release)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Box(
            modifier = Modifier
              .weight(0.8f)
              .height(44.dp)
              .neumorphicExtruded(
                shape = RoundedCornerShape(12.dp),
                elevation = 2.2.dp,
                blurRadius = 4.5.dp,
                neu = neu
              )
              .clickable { onDismissLater() }
              .testTag("github_update_later_btn"),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = "Later",
              fontSize = 12.5.sp,
              fontWeight = FontWeight.Bold,
              color = neu.textSecondary
            )
          }

          Box(
            modifier = Modifier
              .weight(1.4f)
              .height(44.dp)
              .neumorphicExtruded(
                shape = RoundedCornerShape(12.dp),
                elevation = 3.dp,
                blurRadius = 6.dp,
                surfaceColor = accent,
                neu = neu
              )
              .clickable { onDownloadNow() }
              .testTag("github_update_download_btn"),
            contentAlignment = Alignment.Center
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              Icon(
                imageVector = Icons.Default.CloudSync,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp)
              )
              Text(
                text = if (update.hasDirectApkAsset) "Download APK" else "Open Release",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                maxLines = 1,
                softWrap = false
              )
            }
          }
        }
      }
    }
  }
}



