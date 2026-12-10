package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.InitialLeaveSeedData
import com.example.data.LeaveCategory
import com.example.data.LeaveRecord
import com.example.data.SmartLeaveBridge
import com.example.data.TnHolidayItem
import com.example.domain.BurnDownSlotSuggestion
import com.example.domain.CsvImportRow
import com.example.domain.ExecutiveDigestShareService
import com.example.domain.LedgerEnrichmentStore
import com.example.domain.RecordAttachmentMeta
import com.example.domain.SrReconciliationState
import com.example.domain.SmartDuplicateLeaveGuardEngine
import com.example.domain.TnHolidays2027Catalog
import com.example.ui.theme.ActionButtonRole
import com.example.ui.theme.BadgeClGreen
import com.example.ui.theme.BadgeColCyan
import com.example.ui.theme.BadgeElNeutral
import com.example.ui.theme.BadgeGhLime
import com.example.ui.theme.BadgeMlOrange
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
import com.example.ui.theme.LocalFunctionalActionColors
import com.example.ui.theme.LocalNeumorphicColors
import com.example.ui.theme.SkyPrimary
import com.example.ui.theme.StatusAlertRed
import com.example.ui.theme.StatusPendingOrange
import com.example.ui.theme.StatusVerifiedGreen

@Composable
fun OverviewTabScreen(
  state: LeaveUiState.Success,
  onSelectYear: (Long) -> Unit,
  onNavigateToTab: (Int) -> Unit,
  onOpenAddDialog: () -> Unit,
  onApplyBridge: (SmartLeaveBridge) -> Unit,
  onOpenPdfExportModal: () -> Unit = {},
  onQuickLogLeave: (leaveType: String, dateIso: String, notes: String) -> Unit = { _, _, _ -> },
  onOpenHolidayDashboard: () -> Unit = { onNavigateToTab(4) },
  onCommitBurnDownSlots: (List<BurnDownSlotSuggestion>) -> Unit = {},
  onShowStatusBanner: (String) -> Unit = {},
  onLogDualDutyAndCol: (dutyDateIso: String, colDateIso: String, dutyNotes: String) -> Unit = { _, _, _ -> },
  expiryWatchdog: com.example.domain.ExpiryWatchdogSummary? = null,
  unclaimedGhCandidates: List<com.example.domain.GhColCaptureCandidate> = emptyList(),
  clearedLapsedColKeys: Set<String> = emptySet(),
  onOptimizeExpiringCol: (com.example.domain.ColExpiryItem) -> Unit = {},
  onOpenPaperworkAlert: (com.example.domain.PendingPaperworkAlert) -> Unit = {},
  onClaimGhColCandidate: (com.example.domain.GhColCaptureCandidate) -> Unit = {},
  onClearLapsedCol: (com.example.domain.ColExpiryItem) -> Unit = {},
  onClearAllLapsedCols: (List<com.example.domain.ColExpiryItem>) -> Unit = {},
  onRestoreArchivedLapsedCols: () -> Unit = {},
  isClearingLapsedCols: Boolean = false,
  dutyShifts: List<com.example.data.DutyShift> = emptyList(),
  scrollToTopTrigger: Int = 0
) {
  val context = LocalContext.current
  val summary = state.yearSummary
  var activeSubTab by remember { mutableStateOf(0) }
  var showCrossYearPongalDialog by remember { mutableStateOf(false) }
  var activeOfficialDocRequest by remember { mutableStateOf<com.example.domain.OfficialDocumentRequest?>(null) }
  val overviewListState = rememberLazyListState()

  androidx.compose.runtime.LaunchedEffect(scrollToTopTrigger) {
    if (scrollToTopTrigger > 0) {
      overviewListState.animateScrollToItem(0)
    }
  }

  val overviewSubTabs = remember(summary.year) {
    listOf(
      SubTabOption(
        index = 0,
        title = "Today",
        badge = "LIVE",
        accentColor = EmeraldOptimal
      ),
      SubTabOption(
        index = 1,
        title = "Quotas & Charts",
        badge = "${summary.year}",
        accentColor = BadgePlGold
      ),
      SubTabOption(
        index = 2,
        title = "Career Bank",
        badge = "EL / LTC",
        accentColor = BadgeColCyan
      )
    )
  }

  LazyColumn(
    state = overviewListState,
    modifier = Modifier
      .fillMaxSize()
      .testTag("overview_tab_list"),
    contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 104.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    // 1. Pinned Paper Critic / ui-neumorphism Governance Hero Card:
    //    Circular 3D Neumorphic Dial Gauge + 2x3 Recessed Cushion Score Pills + Stadium Year Selector
    item {
      val officerName = remember(state.selectedYear, state.allRecords.size) {
        HodProfileSettingsStore.getOfficerName(context)
      }
      val officerRoleAndDept = remember(state.selectedYear, state.allRecords.size) {
        "${HodProfileSettingsStore.getDesignation(context)} • ${HodProfileSettingsStore.getDepartment(context)}"
      }
      val officerCollege = remember(state.selectedYear, state.allRecords.size) {
        HodProfileSettingsStore.getCollege(context)
      }

      NeumorphicGovernanceScoreHeroCard(
        summary = summary,
        colGhAudit = state.colGhAuditYear,
        officerName = officerName,
        officerRoleAndCollege = "$officerRoleAndDept • $officerCollege",
        selectedYear = state.selectedYear,
        onSelectYear = onSelectYear,
        onClickPill = { activeSubTab = 1 }
      )
    }

    // 2. 3-Way Enterprise Sub-Tab Switcher Immediately Above the Fold
    item {
      EnterpriseSubTabSwitcher(
        tabs = overviewSubTabs,
        selectedIndex = activeSubTab,
        onSelectTab = { activeSubTab = it }
      )
    }

    when (activeSubTab) {
      0 -> {
        // SUB-TAB 0: TODAY (Action-First Daily Command Deck, Quick Actions & Urgent Watchdog Alerts)
        item {
          SmartTodayCommandDeckCard(
            state = state,
            dutyShifts = dutyShifts,
            expiryWatchdog = expiryWatchdog,
            onOpenCrossYearPlanner = { showCrossYearPongalDialog = true },
            onOpenOfficialDocStudio = { req -> activeOfficialDocRequest = req },
            onNavigateToOptimizer = { onNavigateToTab(3) }
          )
        }

        item {
          IosControlCenterBentoStrip(
            onLogLeave = onOpenAddDialog,
            onOpenColAudit = { onNavigateToTab(2) },
            onOpenOptimizer = { onNavigateToTab(3) },
            onExportPdf = onOpenPdfExportModal
          )
        }

        val hasActionableWatchdog = expiryWatchdog != null && (
          expiryWatchdog.totalUrgentAlerts > 0 ||
            unclaimedGhCandidates.isNotEmpty()
          )
        if (hasActionableWatchdog && expiryWatchdog != null) {
          item {
            ExpiryWatchdogAndActionCard(
              watchdog = expiryWatchdog,
              unclaimedGhCandidates = unclaimedGhCandidates,
              onOptimizeExpiringCol = onOptimizeExpiringCol,
              onOpenColAuditTab = { onNavigateToTab(2) },
              onOpenPaperworkAlert = onOpenPaperworkAlert,
              onClaimGhColCandidate = onClaimGhColCandidate,
              onClearLapsedCol = onClearLapsedCol,
              onClearAllLapsedCols = onClearAllLapsedCols,
              onRestoreArchivedLapsedCols = onRestoreArchivedLapsedCols,
              isClearingLapsedCols = isClearingLapsedCols
            )
          }
        }
      }

      1 -> {
        // SUB-TAB 1: QUOTAS & CHARTS (6-Axis Hexagonal Fingerprint + 2x3 Quota Matrix, Radial Gauge, Analytics Charts & HOD WhatsApp Digest)
        item {
          NeumorphicSixAxisFingerprintCard(
            summary = summary,
            colGhAudit = state.colGhAuditYear,
            initiallyShowAllBreakdownBars = true
          )
        }

        item {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .height(androidx.compose.foundation.layout.IntrinsicSize.Min),
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              SquircleCreditCard(
                title = "Casual Leave (CL)",
                code = "CL",
                mainStat = "${formatDoubleDays(summary.clTaken)} / 12",
                subStat = "${formatDoubleDays(summary.clRemaining)} days left in ${summary.year}",
                accent = BadgeClGreen,
                modifier = Modifier
                  .weight(1f)
                  .fillMaxHeight(),
                onClick = { onNavigateToTab(1) }
              )
              SquircleCreditCard(
                title = "Restricted Holiday",
                code = "RH",
                mainStat = "${summary.rhTaken} / 3",
                subStat = "${summary.rhRemaining} RL credits available",
                accent = BadgeRhSlate,
                modifier = Modifier
                  .weight(1f)
                  .fillMaxHeight(),
                onClick = { onNavigateToTab(4) }
              )
            }

            Row(
              modifier = Modifier
                .fillMaxWidth()
                .height(androidx.compose.foundation.layout.IntrinsicSize.Min),
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              SquircleCreditCard(
                title = "COL ↔ GH Audit",
                code = "COL ↔ GH",
                mainStat = "${state.colGhAuditYear.fullyAccountedColCount}/${state.colGhAuditYear.totalColTaken} Paired",
                subStat = if (state.colGhAuditYear.unaccountedColCount == 0) {
                  "100% paired • ${state.colGhAuditYear.availableUnusedGhCount} GH free"
                } else {
                  "${state.colGhAuditYear.unaccountedColCount} unpaired • ${state.colGhAuditYear.availableUnusedGhCount} GH free"
                },
                accent = BadgeColCyan,
                modifier = Modifier
                  .weight(1f)
                  .fillMaxHeight(),
                onClick = { onNavigateToTab(2) }
              )
              SquircleCreditCard(
                title = "Public Holiday & GH",
                code = "PL / GH",
                mainStat = "${summary.ghWorked} GH • ${summary.plTaken} PL",
                subStat = "Tap to audit COL ↔ GH",
                accent = BadgePlGold,
                modifier = Modifier
                  .weight(1f)
                  .fillMaxHeight(),
                onClick = { onNavigateToTab(2) }
              )
            }

            Row(
              modifier = Modifier
                .fillMaxWidth()
                .height(androidx.compose.foundation.layout.IntrinsicSize.Min),
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              SquircleCreditCard(
                title = "Earned & Medical",
                code = "EL / ML",
                mainStat = "${summary.elTaken} EL • ${summary.mlTaken} ML",
                subStat = "TN Leave Rules, 1933",
                accent = BadgeMlOrange,
                modifier = Modifier
                  .weight(1f)
                  .fillMaxHeight(),
                onClick = { onNavigateToTab(1) }
              )
              SquircleCreditCard(
                title = "On Duty & Week Off",
                code = "OD / WO",
                mainStat = "${summary.onDutyTaken} OD • ${summary.weekOffTaken} WO",
                subStat = "Univ Exam / DME / Call Off",
                accent = BadgeOnDutyBlue,
                modifier = Modifier
                  .weight(1f)
                  .fillMaxHeight(),
                onClick = { onNavigateToTab(1) }
              )
            }
          }
        }

        // Radial Circular Progress Indicator (No redundant outer double-header)
        item {
          EnterpriseLeaveBalanceCircularCard(
            summary = summary,
            colGhAudit = state.colGhAuditYear,
            onNavigateToLedger = { onNavigateToTab(1) },
            onNavigateToAudit = { onNavigateToTab(2) }
          )
        }

        // Psychiatry Leave Intelligence Live Canvas Charts
        item {
          PsychiatryLeaveAnalyticsSection(state = state)
        }

        // 1-Tap WhatsApp / Clipboard Executive Digest Bar
        item {
          ExecutiveDigestShareBar(
            titleLabel = "1-Tap HOD Executive Leave Digest (WhatsApp / Dean's Office)",
            digestContentProvider = {
              val elPassbook = com.example.domain.ElMasterPassbookEngine.computePassbook(
                allRecords = state.allRecords,
                openingBalanceJan2023 = LedgerEnrichmentStore.getOpeningElBalance2023(context),
                elSurrenderedDays = LedgerEnrichmentStore.getElSurrenderedDays(context)
              )
              ExecutiveDigestShareService.buildExecutiveQuotaDigest(
                summary = summary,
                audit = state.colGhAuditYear,
                elNetBalance = elPassbook.currentNetElBalance
              )
            },
            onShowStatusBanner = onShowStatusBanner
          )
        }
      }

      2 -> {
        // SUB-TAB 2: CAREER BANK (EL Master Passbook, TN LTC Block & Native Launcher Widget — Zero Double Headers)
        item {
          EarnedLeaveMasterPassbookCard(
            allRecords = state.allRecords,
            onShowStatusBanner = onShowStatusBanner
          )
        }

        item {
          TnGovtLtcBlockTrackerCard(
            onShowStatusBanner = onShowStatusBanner
          )
        }

        item {
          HomeScreenWidgetPreviewCard(
            summary2026 = state.summary2026,
            unusedGhCount = state.colGhAuditYear.availableUnusedGhCount,
            nextHolidayLabel = "★ Next Bridge: Nov 08 Deepavali • Dec 24–27 Christmas • Jan 14–17 Pongal '27",
            onShowStatusBanner = onShowStatusBanner
          )
        }
      }
    }
  }

  if (showCrossYearPongalDialog) {
    CrossYearPongalBridgeDialog(
      state = state,
      onDismiss = { showCrossYearPongalDialog = false },
      onApplyBridge = { bridge ->
        onApplyBridge(bridge)
        onShowStatusBanner("Applied Cross-Year Bridge '${bridge.title}' (${bridge.recommendedMix}) to Ledger!")
      },
      onOpenOfficialDocForScenario = { scenario ->
        activeOfficialDocRequest = com.example.domain.OfficialLeaveDocumentEngine.fromCrossYearScenario(
          context = context,
          scenario = scenario
        )
      }
    )
  }

  activeOfficialDocRequest?.let { req ->
    OfficialLeaveDocumentStudioDialog(
      initialRequest = req,
      onDismiss = { activeOfficialDocRequest = null },
      onShowFeedback = onShowStatusBanner
    )
  }
}

@Composable
private fun HeroStatPill(
  label: String,
  value: String,
  sub: String,
  accent: Color,
  modifier: Modifier = Modifier,
  progressFraction: Float = 0.75f
) {
  val neu = com.example.ui.theme.LocalNeumorphicColors.current
  Box(
    modifier = modifier
      .neumorphicInset(
        shape = IosSharpButtonShape,
        depth = 3.2.dp,
        blurRadius = 6.5.dp,
        accentTint = accent,
        accentTintAlpha = 0.065f,
        borderColor = accent.copy(alpha = 0.32f),
        neu = neu
      )
  ) {
    // Top-edge glowing category accent bar
    Box(
      modifier = Modifier
        .align(Alignment.TopCenter)
        .padding(horizontal = 10.dp)
        .fillMaxWidth()
        .height(2.dp)
        .clip(IosSharpMicroShape)
        .background(accent.copy(alpha = 0.85f))
    )

    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 10.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.SpaceBetween,
      horizontalAlignment = Alignment.Start
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = label,
            color = neu.textPrimary.copy(alpha = 0.86f),
            fontSize = 9.5.sp,
            lineHeight = 11.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
          )
          Spacer(modifier = Modifier.width(4.dp))
          Box(
            modifier = Modifier
              .size(25.dp)
              .neumorphicExtruded(
                shape = IosSharpMicroShape,
                elevation = 2.dp,
                blurRadius = 4.dp,
                accentTint = accent,
                accentTintAlpha = 0.10f,
                borderAlpha = 0.40f,
                neu = neu
              ),
            contentAlignment = Alignment.Center
          ) {
            MiniCircularQuotaRing(
              remainingFraction = progressFraction,
              accentColor = accent,
              trackColor = neu.darkShadow.copy(alpha = 0.35f),
              size = 18.dp,
              strokeWidth = 2.4.dp
            )
          }
        }
        Text(
          text = value,
          color = accent,
          fontWeight = FontWeight.ExtraBold,
          fontSize = 16.5.sp,
          lineHeight = 20.sp,
          letterSpacing = (-0.35).sp,
          fontFamily = JetBrainsMonoFontFamily,
          maxLines = 1,
          softWrap = false
        )
        Text(
          text = sub,
          color = neu.textSecondary,
          fontSize = 9.5.sp,
          lineHeight = 11.5.sp,
          fontWeight = FontWeight.Medium,
          maxLines = 1,
          softWrap = false,
          overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
        )
      }

      Spacer(modifier = Modifier.height(6.dp))

      NeumorphicLinearProgress(
        progress = progressFraction,
        accentColor = accent,
        height = 5.5.dp
      )
    }
  }
}

@Composable
private fun RuleItemBullet(text: String) {
  Row(
    modifier = Modifier.padding(vertical = 4.dp),
    verticalAlignment = Alignment.Top
  ) {
    Text(
      text = "•",
      color = EmeraldOptimal,
      fontWeight = FontWeight.Bold,
      modifier = Modifier.padding(end = 8.dp)
    )
    Text(
      text = text,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant
    )
  }
}

@Composable
fun LedgerTabScreen(
  state: LeaveUiState.Success,
  onSelectYear: (Long) -> Unit,
  onSelectCategory: (LeaveCategory?) -> Unit,
  onDeleteRecord: (String) -> Unit,
  onOpenAddDialog: () -> Unit,
  onImportCsvRows: (List<CsvImportRow>) -> Unit = {},
  onShowStatusBanner: (String) -> Unit = {},
  lastDeletedRecord: LeaveRecord? = null,
  onDeleteWithUndo: (LeaveRecord) -> Unit = { onDeleteRecord(it.id) },
  onUndoDelete: () -> Unit = {},
  onDismissUndo: () -> Unit = {},
  onUpdateRecord: (LeaveRecord) -> Unit = {},
  onQuickLogLeave: (leaveType: String, dateIso: String, notes: String) -> Unit = { _, _, _ -> },
  onScrubDuplicates: () -> Unit = {},
  workflowsByRecordId: Map<String, com.example.data.LeaveWorkflowMeta> = emptyMap(),
  pendingWorkflowRecordId: String? = null,
  onConsumePendingWorkflowRecord: () -> Unit = {},
  onSaveWorkflow: (com.example.data.LeaveWorkflowMeta, String?) -> Unit = { _, _ -> },
  onAttachSlipUri: (String, android.net.Uri) -> Unit = { _, _ -> },
  onRemoveSlip: (String) -> Unit = {},
  scrollToTopTrigger: Int = 0
) {
  val context = LocalContext.current
  val neu = LocalNeumorphicColors.current
  val ledgerListState = rememberLazyListState()
  androidx.compose.runtime.LaunchedEffect(scrollToTopTrigger) {
    if (scrollToTopTrigger > 0) {
      ledgerListState.animateScrollToItem(0)
    }
  }
  var metaVersion by remember { mutableStateOf(0) }
  var selectedSrFilter by remember { mutableStateOf<SrReconciliationState?>(null) }
  var activeVaultRecord by remember { mutableStateOf<Pair<LeaveRecord, RecordAttachmentMeta>?>(null) }
  var recordBeingEdited by remember { mutableStateOf<LeaveRecord?>(null) }
  var activePaperworkRecord by remember { mutableStateOf<LeaveRecord?>(null) }

  androidx.compose.runtime.LaunchedEffect(pendingWorkflowRecordId, state.allRecords) {
    if (!pendingWorkflowRecordId.isNullOrBlank()) {
      val target = state.allRecords.firstOrNull { it.id == pendingWorkflowRecordId }
      if (target != null) {
        activePaperworkRecord = target
      }
      onConsumePendingWorkflowRecord()
    }
  }

  // Wave-2 Upgrade #2: Instant Search, Sort Order & Multi-Year Cross-Filter state
  var searchQuery by remember { mutableStateOf("") }
  var searchAllYears by remember { mutableStateOf(false) }
  var onlyHalfDays by remember { mutableStateOf(false) }
  var onlyPairedOrRef by remember { mutableStateOf(false) }
  var sortNewestFirst by remember { mutableStateOf(true) }

  // Sub-Tab Switcher state
  var activeSubTab by remember { mutableStateOf(0) }

  val allMetaMap = remember(metaVersion, state.allRecords) {
    LedgerEnrichmentStore.readAllMeta(context)
  }

  val displayedRecords = remember(
    state.allRecords,
    state.selectedYear,
    state.selectedCategory,
    selectedSrFilter,
    allMetaMap,
    searchQuery,
    searchAllYears,
    onlyHalfDays,
    onlyPairedOrRef,
    sortNewestFirst
  ) {
    val basePool = if (searchAllYears) {
      state.allRecords.filter { rec ->
        state.selectedCategory == null || rec.category == state.selectedCategory
      }
    } else {
      state.filteredRecords
    }

    val q = searchQuery.trim().lowercase()
    val filtered = basePool.filter { rec ->
      val meta = LedgerEnrichmentStore.getMetaForRecord(rec, allMetaMap)
      val srMatch = selectedSrFilter == null || meta.srState == selectedSrFilter
      val halfMatch = !onlyHalfDays || rec.isHalfDay || rec.notes.contains("[FN]") || rec.notes.contains("[AN]")
      val pairedMatch = !onlyPairedOrRef || rec.pairedDateIso.isNotBlank() || meta.orderRefNo.isNotBlank()
      val queryMatch = if (q.isEmpty()) {
        true
      } else {
        rec.dateIso.lowercase().contains(q) ||
          rec.leaveType.lowercase().contains(q) ||
          rec.category.fullTitle.lowercase().contains(q) ||
          rec.notes.lowercase().contains(q) ||
          rec.pairedDateIso.lowercase().contains(q) ||
          meta.orderRefNo.lowercase().contains(q) ||
          meta.srState.shortBadge.lowercase().contains(q)
      }
      srMatch && halfMatch && pairedMatch && queryMatch
    }
    if (sortNewestFirst) {
      filtered.sortedByDescending { it.dateIso }
    } else {
      filtered.sortedBy { it.dateIso }
    }
  }

  val groupedLedgerMonths = remember(displayedRecords) {
    val grouped = linkedMapOf<String, MutableList<LeaveRecord>>()
    displayedRecords.forEach { rec ->
      val key = runCatching {
        val parsed = java.time.LocalDate.parse(rec.dateIso)
        "${parsed.month.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.ENGLISH).uppercase()} ${parsed.year}"
      }.getOrDefault(rec.dateIso.take(7).ifBlank { "OTHER" })
      grouped.getOrPut(key) { mutableListOf() }.add(rec)
    }
    grouped.entries.map { it.key to it.value.toList() }
  }

  val ledgerSubTabs = remember(displayedRecords.size, state.allRecords.size) {
    listOf(
      SubTabOption(
        index = 0,
        title = "Entries",
        badge = "${displayedRecords.size}",
        accentColor = SkyPrimary
      ),
      SubTabOption(
        index = 1,
        title = "SR Vault & OD",
        badge = "SR / OD",
        accentColor = BadgePlGold
      ),
      SubTabOption(
        index = 2,
        title = "CSV & .ICS",
        badge = "SYNC",
        accentColor = BadgeColCyan
      )
    )
  }

  val duplicateGroups = remember(state.allRecords) {
    SmartDuplicateLeaveGuardEngine.scanLedgerForExistingDuplicates(state.allRecords)
  }
  val totalRedundantEntries = duplicateGroups.size

  val filteredTotalDays = remember(displayedRecords) {
    displayedRecords.sumOf { if (it.isHalfDay) 0.5 else 1.0 }
  }

  LazyColumn(
    state = ledgerListState,
    modifier = Modifier
      .fillMaxSize()
      .testTag("ledger_tab_list"),
    contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 104.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    // 1. Year Selector (2023 .. 2027)
    item {
      IosSegmentedYearSelector(
        years = TnHolidays2027Catalog.supportedServiceYears,
        selectedYear = state.selectedYear,
        onSelectYear = onSelectYear
      )
    }

    // 2. Wave-2 Upgrade #1: 5-Second Undo Delete Banner when an entry was just deleted
    if (lastDeletedRecord != null) {
      item {
        UndoDeleteBannerCard(
          deletedRecord = lastDeletedRecord,
          onUndoDelete = onUndoDelete,
          onDismissUndo = onDismissUndo
        )
      }
    }

    // 3. Enterprise Sub-Tab Switcher
    item {
      EnterpriseSubTabSwitcher(
        tabs = ledgerSubTabs,
        selectedIndex = activeSubTab,
        onSelectTab = { activeSubTab = it }
      )
    }

    when (activeSubTab) {
      0 -> {
        // SUB-TAB 0: SEARCH & ENTRIES
        // Auto-Hide Duplicate Guard Banner: Only surfaces when actual duplicate/conflicting entries exist!
        if (totalRedundantEntries > 0) {
          item {
            val shieldAccent = StatusAlertRed
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .neumorphicInset(
                  shape = IosSharpWellShape,
                  depth = 2.5.dp,
                  blurRadius = 5.dp,
                  accentTint = shieldAccent,
                  accentTintAlpha = 0.08f,
                  borderColor = shieldAccent.copy(alpha = 0.35f),
                  neu = neu
                )
                .testTag("smart_duplicate_shield_banner")
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                  modifier = Modifier.weight(1f)
                ) {
                  Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = "Duplicate Guard Alert",
                    tint = shieldAccent,
                    modifier = Modifier.size(18.dp)
                  )
                  Column {
                    Text(
                      text = "$totalRedundantEntries DUPLICATE / CONFLICTING ENTRIES DETECTED",
                      fontSize = 11.sp,
                      fontWeight = FontWeight.ExtraBold,
                      color = shieldAccent,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                    Text(
                      text = "Tap 'Scrub' to auto-remove redundant clones while preserving canonical records.",
                      fontSize = 11.sp,
                      lineHeight = 14.sp,
                      color = neu.textSecondary
                    )
                  }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                  modifier = Modifier
                    .defaultMinSize(minHeight = 34.dp)
                    .neumorphicExtruded(
                      shape = IosSharpMicroShape,
                      elevation = 2.5.dp,
                      blurRadius = 5.dp,
                      surfaceColor = StatusAlertRed,
                      neu = neu
                    )
                    .clickable { onScrubDuplicates() }
                    .testTag("scrub_duplicates_button"),
                  contentAlignment = Alignment.Center
                ) {
                  Text(
                    text = "Scrub ($totalRedundantEntries)",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                  )
                }
              }
            }
          }
        }

        // Wave-2 Upgrade #2: Global Instant Search & Multi-Year Cross-Filter Bar
        item {
          GlobalLedgerSearchAndFilterCard(
            searchQuery = searchQuery,
            onSearchQueryChange = { searchQuery = it },
            searchAllYears = searchAllYears,
            onToggleSearchAllYears = { searchAllYears = !searchAllYears },
            onlyHalfDays = onlyHalfDays,
            onToggleOnlyHalfDays = { onlyHalfDays = !onlyHalfDays },
            onlyPairedOrRef = onlyPairedOrRef,
            onToggleOnlyPairedOrRef = { onlyPairedOrRef = !onlyPairedOrRef },
            resultCount = displayedRecords.size,
            sortNewestFirst = sortNewestFirst,
            onToggleSortOrder = { sortNewestFirst = !sortNewestFirst },
            totalDays = filteredTotalDays,
            onShareFilteredSummary = {
              val scopeLabel = if (searchAllYears) "2023–2027" else "${state.selectedYear}"
              val catLabel = state.selectedCategory?.shortLabel ?: "All Categories"
              val summaryText = buildString {
                appendLine("TN MedLeave Pro — Filtered Leave Ledger ($scopeLabel • $catLabel)")
                if (searchQuery.isNotBlank()) appendLine("Filter Query: \"$searchQuery\"")
                appendLine("Total: ${displayedRecords.size} entries (${formatDoubleDays(filteredTotalDays)} days)")
                appendLine("━━━━━━━━━━━━━━━━━━━━━━")
                displayedRecords.forEachIndexed { idx, rec ->
                  val dLabel = if (rec.isHalfDay) "0.5d" else "1.0d"
                  val noteText = rec.notes.ifBlank { rec.category.fullTitle }
                  val pairSuffix = if (rec.pairedDateIso.isNotBlank()) " [Paired: ${rec.pairedDateIso}]" else ""
                  appendLine("${idx + 1}. ${rec.dateIso} • ${rec.category.shortLabel} ($dLabel) — $noteText$pairSuffix")
                }
              }
              val shareIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(android.content.Intent.EXTRA_SUBJECT, "TN MedLeave Ledger Summary ($scopeLabel)")
                putExtra(android.content.Intent.EXTRA_TEXT, summaryText)
              }
              runCatching {
                context.startActivity(android.content.Intent.createChooser(shareIntent, "Share Filtered Ledger"))
              }
            }
          )
        }

        // Horizontal Stadium Category Filter Chips inside a Carved 3D Neumorphic Stadium Rail
        item {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .neumorphicInset(
                shape = RoundedCornerShape(50),
                depth = 4.dp,
                blurRadius = 8.dp,
                neu = neu
              )
              .padding(horizontal = 5.dp, vertical = 5.dp)
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(4.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              val allSelected = state.selectedCategory == null
              val scopeCount = if (searchAllYears) {
                state.allRecords.size
              } else {
                state.allRecords.count { it.year == state.selectedYear }
              }
              Box(
                modifier = Modifier
                  .defaultMinSize(minHeight = 36.dp)
                  .then(
                    if (allSelected) {
                      Modifier.neumorphicExtruded(
                        shape = RoundedCornerShape(50),
                        elevation = 3.5.dp,
                        blurRadius = 7.dp,
                        surfaceColor = neu.surfaceRaised,
                        neu = neu
                      )
                    } else {
                      Modifier.clip(RoundedCornerShape(50))
                    }
                  )
                  .clickable { onSelectCategory(null) }
                  .testTag("filter_chip_all"),
                contentAlignment = Alignment.Center
              ) {
                Text(
                  text = "All ($scopeCount)",
                  color = if (allSelected) neu.primaryAccent else neu.textSecondary,
                  fontFamily = JetBrainsMonoFontFamily,
                  fontWeight = if (allSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                  fontSize = 12.sp,
                  maxLines = 1,
                  softWrap = false,
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
              }

              val specialOnlyWhenUsed = setOf(
                LeaveCategory.MATERNITY,
                LeaveCategory.PATERNITY,
                LeaveCategory.ADOPTION,
                LeaveCategory.SCL,
                LeaveCategory.UEL_PA
              )
              LeaveCategory.entries.forEach { cat ->
                val count = if (searchAllYears) {
                  state.allRecords.count { it.category == cat }
                } else {
                  state.allRecords.count { it.year == state.selectedYear && it.category == cat }
                }
                val isSelected = state.selectedCategory == cat
                if (cat in specialOnlyWhenUsed && count == 0 && !isSelected) return@forEach
                val accent = cat.accentColor()
                Box(
                  modifier = Modifier
                    .defaultMinSize(minHeight = 36.dp)
                    .then(
                      if (isSelected) {
                        Modifier.neumorphicExtruded(
                          shape = RoundedCornerShape(50),
                          elevation = 3.5.dp,
                          blurRadius = 7.dp,
                          surfaceColor = neu.surfaceRaised,
                          neu = neu
                        )
                      } else {
                        Modifier.clip(RoundedCornerShape(50))
                      }
                    )
                    .clickable { onSelectCategory(cat) }
                    .testTag("filter_chip_${cat.code}"),
                  contentAlignment = Alignment.Center
                ) {
                  Text(
                    text = "${cat.shortLabel} ($count)",
                    color = if (isSelected) accent else neu.textSecondary,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                    fontSize = 12.sp,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                  )
                }
              }
            }
          }
        }

        // Category Rule Context Banner when a specific column is selected
        state.selectedCategory?.let { cat ->
          item {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .neumorphicInset(
                  shape = IosSharpWellShape,
                  depth = 2.5.dp,
                  blurRadius = 5.dp,
                  accentTint = cat.accentColor(),
                  accentTintAlpha = 0.08f,
                  borderColor = cat.accentColor().copy(alpha = 0.32f),
                  neu = neu
                )
            ) {
              Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Icon(
                  imageVector = Icons.Default.Info,
                  contentDescription = null,
                  tint = cat.accentColor(),
                  modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                  Text(
                    text = "${cat.fullTitle} (${if (searchAllYears) "2023–2027" else state.selectedYear.toString()})",
                    style = MaterialTheme.typography.titleMedium,
                    color = cat.accentColor(),
                    fontWeight = FontWeight.Bold
                  )
                  Text(
                    text = cat.tnRuleSummary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = neu.textSecondary
                  )
                }
              }
            }
          }
        }

        if (displayedRecords.isEmpty()) {
          item {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .neumorphicExtruded(
                  shape = IosSharpCardShape,
                  elevation = 4.dp,
                  blurRadius = 8.dp,
                  borderAlpha = 0.28f,
                  neu = neu
                )
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
              ) {
                Icon(
                  imageVector = Icons.Default.EventAvailable,
                  contentDescription = null,
                  tint = neu.primaryAccent,
                  modifier = Modifier.size(44.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                  text = "No entries matching current filter",
                  style = MaterialTheme.typography.titleMedium,
                  color = neu.textPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                NeumorphicFunctionalButton(
                  text = "Log Leave / Duty",
                  role = ActionButtonRole.CREATE_PRIMARY,
                  icon = Icons.Default.Add,
                  onClick = onOpenAddDialog
                )
              }
            }
          }
        } else {
          groupedLedgerMonths.forEach { (monthTitle, monthRecords) ->
            item(key = "month_header_$monthTitle") {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(top = 6.dp, bottom = 2.dp, start = 2.dp, end = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Box(
                  modifier = Modifier
                    .size(6.dp)
                    .clip(androidx.compose.foundation.shape.CircleShape)
                    .background(neu.primaryAccent)
                )
                Text(
                  text = monthTitle,
                  fontFamily = JetBrainsMonoFontFamily,
                  fontSize = 11.sp,
                  fontWeight = FontWeight.ExtraBold,
                  letterSpacing = 0.6.sp,
                  color = neu.textPrimary,
                  maxLines = 1,
                  softWrap = false
                )
                Box(
                  modifier = Modifier
                    .weight(1f)
                    .height(1.dp)
                    .background(neu.hairlineDivider.copy(alpha = 0.55f))
                )
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(neu.primaryAccent.copy(alpha = if (neu.isDark) 0.16f else 0.10f))
                    .border(0.75.dp, neu.primaryAccent.copy(alpha = 0.24f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                  Text(
                    text = if (monthRecords.size == 1) "1 ENTRY" else "${monthRecords.size} ENTRIES",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = neu.primaryAccent,
                    maxLines = 1,
                    softWrap = false
                  )
                }
              }
            }

            items(monthRecords, key = { it.id }) { record ->
              val recordMeta = LedgerEnrichmentStore.getMetaForRecord(record, allMetaMap)
              LeaveRecordSquircleRow(
                record = record,
                onDelete = { _ -> onDeleteWithUndo(record) },
                meta = recordMeta,
                onToggleSrState = { updatedMeta ->
                  LedgerEnrichmentStore.saveMetaForRecord(context, updatedMeta)
                  metaVersion++
                  onShowStatusBanner("Updated ${ClinicalDateFormatter.formatFriendlyDate(record.dateIso)} (${record.leaveType}) → ${updatedMeta.srState.shortBadge}")
                },
                onOpenCertificateVault = { rec, meta ->
                  activeVaultRecord = rec to meta
                },
                onEditRecord = { rec ->
                  recordBeingEdited = rec
                },
                workflow = workflowsByRecordId[record.id],
                onOpenPaperworkSheet = { rec ->
                  activePaperworkRecord = rec
                }
              )
            }
          }
        }
      }

      1 -> {
        // SUB-TAB 1: SR RECONCILIATION & ACADEMIC OD SUB-QUOTAS
        item {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState())
              .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            val allSrSelected = selectedSrFilter == null
            Box(
              modifier = Modifier
                .defaultMinSize(minHeight = 34.dp)
                .then(
                  if (allSrSelected) {
                    Modifier.neumorphicExtruded(
                      shape = IosSharpBadgeShape,
                      elevation = 2.5.dp,
                      blurRadius = 5.dp,
                      surfaceColor = neu.primaryAccent,
                      neu = neu
                    )
                  } else {
                    Modifier.neumorphicExtruded(
                      shape = IosSharpBadgeShape,
                      elevation = 1.5.dp,
                      blurRadius = 3.dp,
                      borderAlpha = 0.20f,
                      neu = neu
                    )
                  }
                )
                .clickable { selectedSrFilter = null }
                .testTag("sr_filter_all"),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = "All SR Status",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = if (allSrSelected) Color.White else neu.textSecondary,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
              )
            }

            SrReconciliationState.entries.forEach { srState ->
              val isSel = selectedSrFilter == srState
              val srColor = when (srState) {
                SrReconciliationState.SR_VERIFIED -> StatusVerifiedGreen
                SrReconciliationState.SUBMITTED_OFFICE -> BadgeColCyan
                SrReconciliationState.PENDING_SUBMISSION -> StatusPendingOrange
              }
              val count = state.filteredRecords.count {
                LedgerEnrichmentStore.getMetaForRecord(it, allMetaMap).srState == srState
              }
              Box(
                modifier = Modifier
                  .defaultMinSize(minHeight = 34.dp)
                  .then(
                    if (isSel) {
                      Modifier.neumorphicExtruded(
                        shape = IosSharpBadgeShape,
                        elevation = 2.5.dp,
                        blurRadius = 5.dp,
                        surfaceColor = srColor,
                        neu = neu
                      )
                    } else {
                      Modifier.neumorphicInset(
                        shape = IosSharpBadgeShape,
                        depth = 1.5.dp,
                        blurRadius = 3.dp,
                        accentTint = srColor,
                        accentTintAlpha = 0.08f,
                        borderColor = srColor.copy(alpha = 0.25f),
                        neu = neu
                      )
                    }
                  )
                  .clickable {
                    selectedSrFilter = if (isSel) null else srState
                  }
                  .testTag("sr_filter_${srState.code}"),
                contentAlignment = Alignment.Center
              ) {
                Text(
                  text = "${srState.shortBadge} ($count)",
                  fontFamily = JetBrainsMonoFontFamily,
                  fontSize = 10.sp,
                  fontWeight = FontWeight.Bold,
                  color = if (isSel) Color.White else srColor,
                  maxLines = 1,
                  softWrap = false,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                )
              }
            }
          }
        }

        items(displayedRecords, key = { "sr_${it.id}" }) { record ->
          val recordMeta = LedgerEnrichmentStore.getMetaForRecord(record, allMetaMap)
          LeaveRecordSquircleRow(
            record = record,
            onDelete = { _ -> onDeleteWithUndo(record) },
            meta = recordMeta,
            onToggleSrState = { updatedMeta ->
              LedgerEnrichmentStore.saveMetaForRecord(context, updatedMeta)
              metaVersion++
              onShowStatusBanner("Updated ${ClinicalDateFormatter.formatFriendlyDate(record.dateIso)} (${record.leaveType}) → ${updatedMeta.srState.shortBadge}")
            },
            onOpenCertificateVault = { rec, meta ->
              activeVaultRecord = rec to meta
            },
            onEditRecord = { rec ->
              recordBeingEdited = rec
            },
            workflow = workflowsByRecordId[record.id],
            onOpenPaperworkSheet = { rec ->
              activePaperworkRecord = rec
            }
          )
        }
        // Single-owner Academic On-Duty (OD) Sub-Quota Tracker inside SR Vault & OD
        item {
          AcademicOdSubQuotaCard(
            allRecords = state.allRecords,
            selectedYear = state.selectedYear,
            onQuickLogSubOd = { _, dateIso, taggedNotes ->
              onQuickLogLeave("ON_DUTY", dateIso, taggedNotes)
            }
          )
        }
      }

      2 -> {
        // SUB-TAB 2: EXCEL CSV & .ICS CALENDAR SYNC (Single-Owner)
        item {
          CsvSpreadsheetHubCard(
            allRecords = state.allRecords,
            metaMap = allMetaMap,
            onImportCsvRows = onImportCsvRows,
            onShowStatusBanner = onShowStatusBanner
          )
        }

        item {
          PhoneCalendarIcsExportCard(
            allRecords = state.allRecords,
            onShowStatusBanner = onShowStatusBanner
          )
        }
      }
    }
  }

  activeVaultRecord?.let { (rec, meta) ->
    CertificateVaultAndSrDialog(
      record = rec,
      initialMeta = meta,
      onDismiss = { activeVaultRecord = null },
      onSaveMeta = { saved ->
        LedgerEnrichmentStore.saveMetaForRecord(context, saved)
        metaVersion++
        activeVaultRecord = null
        onShowStatusBanner("Saved Certificate Vault & IFHRMS SR Status for ${ClinicalDateFormatter.formatFriendlyDate(rec.dateIso)}!")
      }
    )
  }

  recordBeingEdited?.let { recToEdit ->
    EditLeaveRecordDialog(
      record = recToEdit,
      onDismiss = { recordBeingEdited = null },
      onSaveEditedRecord = { updated ->
        onUpdateRecord(updated)
        recordBeingEdited = null
      }
    )
  }

  activePaperworkRecord?.let { rec ->
    LeavePaperworkDialog(
      record = rec,
      existingWorkflow = workflowsByRecordId[rec.id],
      onDismiss = { activePaperworkRecord = null },
      onSaveWorkflow = { updatedMeta, feedback ->
        onSaveWorkflow(updatedMeta, feedback)
        activePaperworkRecord = null
      },
      onAttachSlipUri = onAttachSlipUri,
      onRemoveSlip = onRemoveSlip,
      onShowFeedback = onShowStatusBanner
    )
  }
}

@Composable
fun OptimizerTabScreen(
  state: LeaveUiState.Success,
  aiRecommendationState: com.example.domain.AiRecommendationUiState,
  onGenerateAiRecommendations: (String) -> Unit,
  onRunCustomRange: (String, String) -> Unit,
  onApplyBridge: (SmartLeaveBridge) -> Unit,
  onOpenNotificationCenter: () -> Unit = {},
  onShowStatusBanner: (String) -> Unit = {},
  onCommitDraftLeaves: (Map<String, LeaveCategory>) -> Unit = {},
  holidaySyncStatus: com.example.domain.HolidaySyncStatus? = null,
  onTriggerHolidaySync: (String) -> Unit = {},
  onAddLocalHolidayToRoom: (TnHolidayItem) -> Unit = {},
  onQuickLogLeave: (leaveType: String, dateIso: String, notes: String) -> Unit = { _, _, _ -> },
  onCommitBurnDownSlots: (List<BurnDownSlotSuggestion>) -> Unit = {},
  onCommitSimulatedWorkingDays: (category: LeaveCategory, workingDateIsos: List<String>, notes: String) -> Unit = { _, _, _ -> },
  optimizerConstraints: com.example.domain.OptimizerConstraints = com.example.domain.OptimizerConstraints(),
  onUpdateOptimizerConstraints: (com.example.domain.OptimizerConstraints) -> Unit = {},
  tentativeHolds: Map<String, com.example.domain.TentativeHoldRecord> = emptyMap(),
  deepLinkGoalHint: String? = null,
  onConsumeDeepLink: () -> Unit = {},
  onApplyPortfolio: (List<com.example.domain.AiLeaveRecommendation>) -> Unit = {},
  onToggleTentativeHold: (com.example.domain.AiLeaveRecommendation) -> Unit = {},
  onSimulateInBuilder: (com.example.domain.AiLeaveRecommendation) -> Unit = {},
  pendingBuilderPreload: com.example.domain.BuilderPreloadRequest? = null,
  onBuilderPreloadConsumed: () -> Unit = {},
  dutyShifts: List<com.example.data.DutyShift> = emptyList(),
  protectLoggedDutyShifts: Boolean = true,
  onToggleProtectLoggedDutyShifts: (Boolean) -> Unit = {},
  onToggleBlockedDate: (String) -> Unit = {},
  onSetPinnedDate: (String, String?) -> Unit = { _, _ -> },
  onTogglePlannedWorkHoliday: (String) -> Unit = {},
  onClearSteeringOverrides: () -> Unit = {},
  onRecalibrateStrategy: (isGeminiActive: Boolean, focusGoal: String) -> Unit = { _, _ -> },
  scrollToTopTrigger: Int = 0
) {
  val context = LocalContext.current
  val neu = LocalNeumorphicColors.current
  val optimizerListState = rememberLazyListState()
  var startInput by remember { mutableStateOf("2026-12-24") }
  var endInput by remember { mutableStateOf("2027-01-01") }
  var activeSubTab by remember { mutableStateOf(0) }
  var optimizerOfficialDocReq by remember { mutableStateOf<com.example.domain.OfficialDocumentRequest?>(null) }

  androidx.compose.runtime.LaunchedEffect(scrollToTopTrigger) {
    if (scrollToTopTrigger > 0) {
      optimizerListState.animateScrollToItem(0)
    }
  }

  androidx.compose.runtime.LaunchedEffect(deepLinkGoalHint) {
    if (!deepLinkGoalHint.isNullOrBlank()) {
      activeSubTab = 0
    }
  }

  val optimizerSubTabs = remember(state.smartBridges.size) {
    listOf(
      SubTabOption(
        index = 0,
        title = "AI Planner",
        badge = "GEMINI",
        accentColor = SkyPrimary
      ),
      SubTabOption(
        index = 1,
        title = "Pongal & Bridges",
        badge = "${state.smartBridges.size}",
        accentColor = BadgePlGold
      ),
      SubTabOption(
        index = 2,
        title = "Range Picker",
        badge = "M3 + SIM",
        accentColor = BadgeColCyan
      ),
      SubTabOption(
        index = 3,
        title = "Leave Builder",
        badge = "TAP/DRAG",
        accentColor = BadgeOnDutyBlue
      )
    )
  }

  LazyColumn(
    state = optimizerListState,
    modifier = Modifier
      .fillMaxSize()
      .testTag("optimizer_tab_list"),
    contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 104.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    // 4-Way Enterprise Sub-Tab Switcher right at the top
    item {
      EnterpriseSubTabSwitcher(
        tabs = optimizerSubTabs,
        selectedIndex = activeSubTab,
        onSelectTab = { activeSubTab = it }
      )
    }

    when (activeSubTab) {
      0 -> {
        // SUB-TAB 0: AI LEAVE PLANNER (Dedicated, clutter-free above-the-fold Gemini & Steering Studio)
        item {
          AiLeaveRecommendationSection(
            state = state,
            aiState = aiRecommendationState,
            constraints = optimizerConstraints,
            onUpdateConstraints = onUpdateOptimizerConstraints,
            tentativeHolds = tentativeHolds,
            deepLinkGoalHint = deepLinkGoalHint,
            onConsumeDeepLink = onConsumeDeepLink,
            onGenerateRecommendations = onGenerateAiRecommendations,
            onApplyBridge = onApplyBridge,
            onApplyPortfolio = onApplyPortfolio,
            onToggleTentativeHold = onToggleTentativeHold,
            onSimulateInBuilder = { rec ->
              onSimulateInBuilder(rec)
              activeSubTab = 3
            },
            loggedDutyCount = dutyShifts.size,
            protectLoggedDutyShifts = protectLoggedDutyShifts,
            onToggleProtectLoggedDutyShifts = onToggleProtectLoggedDutyShifts,
            onToggleBlockedDate = onToggleBlockedDate,
            onSetPinnedDate = onSetPinnedDate,
            onTogglePlannedWorkHoliday = onTogglePlannedWorkHoliday,
            onClearSteeringOverrides = onClearSteeringOverrides,
            onRecalibrateStrategy = onRecalibrateStrategy
          )
        }
      }

      1 -> {
        // SUB-TAB 1: PONGAL CROSS-YEAR PLANNER, CURATED 2026-27 BRIDGES & SINGLE-OWNER DEC 31 BURN-DOWN
        item {
          CrossYearPongalBridgeStudioSection(
            state = state,
            weekendPolicy = optimizerConstraints.effectiveWeekendPolicy(),
            onApplyBridge = { bridge ->
              onApplyBridge(bridge)
              onShowStatusBanner("Applied Cross-Year Bridge '${bridge.title}' (${bridge.recommendedMix}) to Ledger!")
            },
            onOpenOfficialDocForScenario = { scenario ->
              optimizerOfficialDocReq = com.example.domain.OfficialLeaveDocumentEngine.fromCrossYearScenario(
                context = context,
                scenario = scenario
              )
            }
          )
        }

        item {
          DecemberLapseBurnDownCard(
            summary2026 = state.summary2026,
            records2026 = state.allRecords.filter { it.year == 2026L },
            onQuickLogSlot = onQuickLogLeave,
            onCommitAllBurnDownSlots = onCommitBurnDownSlots
          )
        }

        item {
          Text(
            text = "High-Multiplier TN Holiday + RH Bridges (2026 & 2027)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = neu.textPrimary
          )
        }

        items(state.smartBridges, key = { it.id }) { bridge ->
          SmartBridgeCard(
            bridge = bridge,
            onApply = { onApplyBridge(bridge) }
          )
        }
      }

      2 -> {
        // SUB-TAB 2: VISUAL MATERIAL 3 HOLIDAY RANGE PICKER + WHAT-IF SIMULATOR
        item {
          OptimizerMaterial3CalendarSection(
            state = state,
            onRunCustomRange = onRunCustomRange,
            onApplyBridge = onApplyBridge,
            onCommitWorkingDaysBatch = onCommitSimulatedWorkingDays,
            onShowStatusBanner = onShowStatusBanner
          )
        }

        item {
          WhatIfLeaveSimulatorCard(
            summary2026 = state.summary2026,
            unusedGhCredits = state.colGhAuditYear.availableUnusedGhCount,
            onCommitSimulatedWorkingDays = onCommitSimulatedWorkingDays
          )
        }
      }

      3 -> {
        // SUB-TAB 3: SINGLE-OWNER INTERACTIVE TAP/DRAG LEAVE BUILDER
        item {
          InteractiveLeaveBuilderSection(
            state = state,
            onCommitDraftLeaves = onCommitDraftLeaves,
            pendingPreload = pendingBuilderPreload,
            onPreloadConsumed = onBuilderPreloadConsumed,
            dutyShifts = dutyShifts
          )
        }
      }
    }

    item {
      Spacer(modifier = Modifier.height(84.dp))
    }
  }

  optimizerOfficialDocReq?.let { req ->
    OfficialLeaveDocumentStudioDialog(
      initialRequest = req,
      onDismiss = { optimizerOfficialDocReq = null },
      onShowFeedback = onShowStatusBanner
    )
  }
}

/**
 * Single authoritative Tamil Nadu Leave Rules 1933, Fundamental Rules & 2025-2026 Amendments
 * Engine Card (hosted exclusively inside Advisor -> TN Rules 2026).
 */
@Composable
fun TnLeaveRules2026StatutoryEngineCard(
  allRecords: List<LeaveRecord>
) {
  val neu = LocalNeumorphicColors.current
  val serviceAccount = remember(allRecords) {
    com.example.domain.TamilNaduLeaveRulesService.computeServiceLeaveAccount(allRecords)
  }
  val ruleSpecs = remember {
    com.example.domain.TamilNaduLeaveRulesService.getAllRuleSpecs()
  }
  val specialLeaveSpecs = remember {
    com.example.domain.TamilNaduLeaveRulesService.getAllSpecialLeaveRules()
  }

  ExecutiveCollapsibleAccordionCard(
    icon = Icons.Default.Verified,
    accent = SkyPrimary,
    title = "TN Leave Rules 1933 & 2026 Amendments",
    subtitle = "EL Surrender 15d (G.O.35), Maternity 365d, Paternity 15d, COL 20d/yr, SCL & UEL-PA",
    badgeText = "2026 FR",
    initiallyExpanded = true
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .height(androidx.compose.foundation.layout.IntrinsicSize.Min),
      horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      val elLabelColor = if (neu.isDark) Color(0xFF94A3B8) else BadgeElNeutral
      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxHeight()
          .neumorphicInset(
            shape = IosSharpButtonShape,
            depth = 2.dp,
            blurRadius = 4.dp,
            accentTint = BadgeElNeutral,
            accentTintAlpha = 0.08f,
            borderColor = BadgeElNeutral.copy(alpha = 0.25f),
            neu = neu
          )
      ) {
        Column(
          modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          Text(
            text = "EL Rule 8 + G.O. 35",
            style = MaterialTheme.typography.labelLarge,
            lineHeight = 15.sp,
            color = elLabelColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
          )
          Text(
            text = "+15d/Half-Yr • 15d Cash",
            style = MaterialTheme.typography.titleMedium,
            lineHeight = 19.sp,
            fontWeight = FontWeight.Bold,
            color = neu.textPrimary,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
          )
          Text(
            text = "${serviceAccount.elTotalTaken2023To2026}d used • Surrender Oct '25+",
            fontSize = 11.sp,
            lineHeight = 14.sp,
            color = neu.textSecondary,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
          )
        }
      }

      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxHeight()
          .neumorphicInset(
            shape = IosSharpButtonShape,
            depth = 2.dp,
            blurRadius = 4.dp,
            accentTint = BadgeMlOrange,
            accentTintAlpha = 0.08f,
            borderColor = BadgeMlOrange.copy(alpha = 0.28f),
            neu = neu
          )
      ) {
        Column(
          modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          Text(
            text = "Medical Leave (UEL-MC)",
            style = MaterialTheme.typography.labelLarge,
            lineHeight = 15.sp,
            color = BadgeMlOrange,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
          )
          Text(
            text = "${serviceAccount.mlRemainingCareerQuota} / 540d Left",
            style = MaterialTheme.typography.titleMedium,
            lineHeight = 19.sp,
            fontWeight = FontWeight.Bold,
            color = neu.textPrimary,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
          )
          Text(
            text = "${serviceAccount.mlTotalTaken2023To2026}d used • FR 71 Fitness",
            fontSize = 11.sp,
            lineHeight = 14.sp,
            color = neu.textSecondary,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(8.dp))

    // 2026 Statutory Summary Trio: Maternity (365d), Paternity (15d), COL Annual Cap (20d/yr)
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .height(androidx.compose.foundation.layout.IntrinsicSize.Min),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      listOf(
        Triple("Maternity", "${serviceAccount.maternityMaxDays}d (1–3rd)", LeaveCategory.MATERNITY.accentColor()),
        Triple("Paternity", "${serviceAccount.paternityMaxDays}d (<3 Ch)", LeaveCategory.PATERNITY.accentColor()),
        Triple("COL Annual", "${serviceAccount.colAnnualMaxDays}d/Yr Cap", LeaveCategory.COL.accentColor())
      ).forEach { (label, valText, pillAccent) ->
        Box(
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .neumorphicInset(
              shape = IosSharpBadgeShape,
              depth = 2.dp,
              blurRadius = 4.dp,
              accentTint = pillAccent,
              accentTintAlpha = 0.08f,
              borderColor = pillAccent.copy(alpha = 0.28f),
              neu = neu
            )
            .padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = label,
              fontSize = 10.sp,
              fontWeight = FontWeight.Bold,
              color = pillAccent,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              text = valText,
              fontSize = 12.sp,
              fontWeight = FontWeight.ExtraBold,
              color = neu.textPrimary,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(10.dp))

    Text(
      text = "CORE LEAVE & ATTENDANCE ACCOUNTS",
      style = MaterialTheme.typography.labelMedium,
      fontWeight = FontWeight.ExtraBold,
      color = neu.primaryAccent
    )

    ruleSpecs.filter {
      it.category in listOf(
        LeaveCategory.EL,
        LeaveCategory.ML,
        LeaveCategory.CL,
        LeaveCategory.COL,
        LeaveCategory.RH,
        LeaveCategory.UEL_PA
      )
    }.forEach { spec ->
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(vertical = 4.dp)
          .neumorphicInset(
            shape = IosSharpButtonShape,
            depth = 2.dp,
            blurRadius = 4.dp,
            neu = neu
          )
          .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "${spec.category.shortLabel} — ${spec.category.fullTitle}",
            style = MaterialTheme.typography.labelLarge,
            color = spec.category.accentColor(),
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
              .weight(1f)
              .padding(end = 8.dp)
          )
          Text(
            text = "Max Spell: ${spec.maxContinuousStretchDays}d",
            style = MaterialTheme.typography.labelMedium,
            fontSize = 11.sp,
            color = neu.textPrimary,
            maxLines = 1,
            softWrap = false
          )
        }
        Text(
          text = spec.statutoryCitation,
          fontSize = 10.sp,
          color = neu.primaryAccent,
          fontWeight = FontWeight.SemiBold
        )
        Text(
          text = spec.medicalOfficerSpecialClause,
          style = MaterialTheme.typography.bodyMedium,
          fontSize = 11.sp,
          color = neu.textSecondary
        )
      }
    }

    Spacer(modifier = Modifier.height(12.dp))

    Text(
      text = "SPECIAL LEAVES & LATEST 2025–2026 TN G.O. AMENDMENTS",
      style = MaterialTheme.typography.labelMedium,
      fontWeight = FontWeight.ExtraBold,
      color = neu.primaryAccent
    )

    specialLeaveSpecs.forEach { sp ->
      val spAccent = sp.linkedCategory?.accentColor() ?: neu.primaryAccent
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(vertical = 4.dp)
          .neumorphicInset(
            shape = IosSharpButtonShape,
            depth = 2.dp,
            blurRadius = 4.dp,
            accentTint = spAccent,
            accentTintAlpha = 0.05f,
            borderColor = spAccent.copy(alpha = 0.24f),
            neu = neu
          )
          .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = sp.title,
            style = MaterialTheme.typography.labelLarge,
            color = spAccent,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
              .weight(1f)
              .padding(end = 8.dp)
          )
          Box(
            modifier = Modifier
              .neumorphicExtruded(
                shape = IosSharpMicroShape,
                elevation = 1.5.dp,
                blurRadius = 3.dp,
                accentTint = spAccent,
                accentTintAlpha = 0.14f,
                borderAlpha = 0.35f,
                neu = neu
              )
              .padding(horizontal = 7.dp, vertical = 3.dp)
          ) {
            Text(
              text = sp.entitlementBadge,
              fontSize = 10.sp,
              fontWeight = FontWeight.ExtraBold,
              color = spAccent,
              maxLines = 1,
              softWrap = false
            )
          }
        }
        Text(
          text = "${sp.statutorySection} • ${sp.goReference}",
          fontSize = 10.sp,
          color = neu.primaryAccent,
          fontWeight = FontWeight.SemiBold
        )
        Text(
          text = sp.eligibilityCriteria,
          style = MaterialTheme.typography.bodyMedium,
          fontSize = 11.sp,
          color = neu.textPrimary
        )
        Text(
          text = "${sp.payAndEncashmentRule} ${sp.combinationAndHolidayRule}",
          style = MaterialTheme.typography.bodyMedium,
          fontSize = 10.5.sp,
          color = neu.textSecondary
        )
      }
    }
  }
}

@Composable
private fun SmartBridgeCard(
  bridge: SmartLeaveBridge,
  onApply: () -> Unit
) {
  val neu = LocalNeumorphicColors.current
  val actions = LocalFunctionalActionColors.current
  var showBridgeTableDialog by remember { mutableStateOf(false) }
  val shareTable = remember(bridge) {
    com.example.domain.OptimizerTableShareEngine.fromSmartLeaveBridge(bridge)
  }

  if (showBridgeTableDialog) {
    OptimizerCardTableShareDialog(
      table = shareTable,
      onDismiss = { showBridgeTableDialog = false }
    )
  }

  val cardShape = RoundedCornerShape(22.dp)
  val freeDaysBonus = (bridge.totalDaysOff - bridge.leaveCreditsRequired).coerceAtLeast(0)

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .neumorphicExtruded(
        shape = cardShape,
        elevation = 6.dp,
        blurRadius = 12.dp,
        accentTint = actions.aiOptimize,
        accentTintAlpha = 0.03f,
        borderAlpha = 0.34f,
        neu = neu
      )
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      // Row 1: Flush-Left Soft-Tinted ROI Pill | Compact Credit Chip Flush-Right
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Box(
          modifier = Modifier
            .weight(1f, fill = false)
            .padding(end = 8.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(actions.aiOptimize.copy(alpha = if (neu.isDark) 0.18f else 0.12f))
            .border(0.75.dp, actions.aiOptimize.copy(alpha = 0.30f), RoundedCornerShape(9.dp))
        ) {
          Text(
            text = "${bridge.efficiencyRatio}x ROI • ${bridge.totalDaysOff} DAYS OFF",
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            color = actions.aiOptimize,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.5.dp)
          )
        }
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .background(neu.primaryAccent.copy(alpha = if (neu.isDark) 0.16f else 0.10f))
            .border(0.75.dp, neu.primaryAccent.copy(alpha = 0.25f), RoundedCornerShape(9.dp))
        ) {
          Text(
            text = "Uses ${bridge.leaveCreditsRequired} Cr",
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            color = neu.primaryAccent,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.5.dp)
          )
        }
      }

      // Row 2: Flush-Left Title & Recommended Mix Subtitle
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(3.dp)
      ) {
        Text(
          text = bridge.title,
          style = MaterialTheme.typography.titleMedium,
          fontSize = 17.sp,
          lineHeight = 22.sp,
          fontWeight = FontWeight.ExtraBold,
          color = neu.textPrimary
        )
        Text(
          text = bridge.recommendedMix,
          style = MaterialTheme.typography.bodyMedium,
          fontSize = 12.sp,
          fontWeight = FontWeight.SemiBold,
          color = neu.primaryAccent
        )
      }

      // Row 3: 3-Well Carved Neumorphic Metric Strip (Matches Optimizer Bridge Cards)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        listOf(
          Triple("TOTAL BREAK", "${bridge.totalDaysOff} Days", actions.aiOptimize),
          Triple("CREDITS USED", "${bridge.leaveCreditsRequired} Cr", neu.primaryAccent),
          Triple("FREE BONUS", "+${freeDaysBonus}d", BadgeClGreen)
        ).forEach { (metricLabel, metricVal, metricAccent) ->
          Column(
            modifier = Modifier
              .weight(1f)
              .neumorphicInset(
                shape = RoundedCornerShape(13.dp),
                depth = 2.dp,
                blurRadius = 4.dp,
                accentTint = metricAccent,
                accentTintAlpha = 0.05f,
                neu = neu
              )
              .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
          ) {
            Text(
              text = metricLabel,
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 8.sp,
              fontWeight = FontWeight.ExtraBold,
              color = neu.textSecondary,
              maxLines = 1,
              softWrap = false
            )
            Text(
              text = metricVal,
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 13.5.sp,
              fontWeight = FontWeight.ExtraBold,
              color = metricAccent,
              maxLines = 1,
              softWrap = false
            )
          }
        }
      }

      // Row 4: Aligned 3-Column Itinerary Timetable Well ([Badge] [Date/Day] [Description])
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .neumorphicInset(
            shape = RoundedCornerShape(16.dp),
            depth = 2.2.dp,
            blurRadius = 4.5.dp,
            neu = neu
          )
          .padding(horizontal = 12.dp, vertical = 10.dp)
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
          bridge.dayByDayBreakdown.forEachIndexed { idx, step ->
            val badgeColor = when (step.badgeType) {
              "GH" -> BadgeGhLime
              "RH" -> BadgeRhSlate
              "WEEKEND" -> BadgeColCyan
              else -> BadgeClGreen
            }
            val shortBadge = when (step.badgeType) {
              "WEEKEND" -> "WKND"
              else -> step.badgeType.replace("_", " ").take(5)
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Box(
                modifier = Modifier
                  .width(48.dp)
                  .clip(RoundedCornerShape(7.dp))
                  .background(badgeColor.copy(alpha = if (neu.isDark) 0.22f else 0.14f))
                  .border(0.75.dp, badgeColor.copy(alpha = 0.35f), RoundedCornerShape(7.dp))
                  .padding(vertical = 3.dp),
                contentAlignment = Alignment.Center
              ) {
                Text(
                  text = shortBadge,
                  fontFamily = JetBrainsMonoFontFamily,
                  fontSize = 8.5.sp,
                  fontWeight = FontWeight.ExtraBold,
                  color = badgeColor,
                  maxLines = 1,
                  softWrap = false
                )
              }
              Text(
                text = step.dayLabel,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = neu.textPrimary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.width(86.dp)
              )
              Text(
                text = step.description,
                style = MaterialTheme.typography.bodySmall,
                fontSize = 11.sp,
                color = neu.textSecondary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
              )
            }
            if (idx < bridge.dayByDayBreakdown.lastIndex) {
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(0.75.dp)
                  .background(neu.hairlineDivider.copy(alpha = 0.35f))
              )
            }
          }
        }
      }

      Text(
        text = bridge.tnRuleComplianceNote,
        style = MaterialTheme.typography.bodyMedium,
        color = neu.textSecondary,
        fontSize = 11.sp,
        lineHeight = 15.sp
      )

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        NeumorphicFunctionalButton(
          text = "Auto-Log Recommended Credits to Ledger",
          role = ActionButtonRole.CREATE_PRIMARY,
          icon = Icons.Default.CheckCircle,
          onClick = onApply,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("apply_bridge_${bridge.id}")
        )
        OptimizerQuickTableShareBar(
          table = shareTable,
          tagPrefix = "smart_bridge_${bridge.id}",
          onOpenTablePreview = { showBridgeTableDialog = true }
        )
      }
    }
  }
}

@Composable
fun HolidaysCatalogTabScreen(
  state: LeaveUiState.Success,
  onQuickLogHoliday: (leaveType: String, dateIso: String, notes: String) -> Unit,
  holidaySyncStatus: com.example.domain.HolidaySyncStatus? = null,
  onTriggerHolidaySync: (String) -> Unit = {},
  onAddLocalHolidayToRoom: (TnHolidayItem) -> Unit = {},
  onApplyBridge: (SmartLeaveBridge) -> Unit = {}
) {
  EnterpriseHolidayDashboardScreen(
    state = state,
    onQuickLogHoliday = onQuickLogHoliday,
    onApplyBridge = onApplyBridge,
    holidaySyncStatus = holidaySyncStatus,
    onTriggerHolidaySync = onTriggerHolidaySync,
    onAddLocalHolidayToRoom = onAddLocalHolidayToRoom
  )
}

fun formatDoubleDays(value: Double): String {
  return if (value % 1.0 == 0.0) {
    value.toInt().toString()
  } else {
    String.format("%.1f", value)
  }
}
