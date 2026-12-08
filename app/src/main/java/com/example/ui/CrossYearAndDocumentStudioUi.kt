package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.DutyShift
import com.example.data.LeaveRecord
import com.example.data.LeaveWorkflowMeta
import com.example.data.SmartLeaveBridge
import com.example.domain.CalendarAndHandoverBridge
import com.example.domain.CrossYearBridgeScenario
import com.example.domain.CrossYearDayStep
import com.example.domain.CrossYearPongalBridgeEngine
import com.example.domain.ExpiryWatchdogSummary
import com.example.domain.LeaveOptimizerEngine
import com.example.domain.OfficialDocumentMode
import com.example.domain.OfficialDocumentRequest
import com.example.domain.OfficialLeaveDocumentEngine
import com.example.domain.OptimizerShareableCardTable
import com.example.domain.OptimizerTableRow
import com.example.domain.OptimizerTableShareEngine
import com.example.domain.TodayCommandDeckEngine
import com.example.domain.WeekendPolicy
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
import com.example.ui.theme.LocalFunctionalActionColors
import com.example.ui.theme.LocalNeumorphicColors
import com.example.ui.theme.SkyPrimary
import com.example.ui.theme.StatusAlertRed
import com.example.ui.theme.StatusPendingOrange
import java.util.Locale

/**
 * Smart 1-Card "Today & Next Action" 3D Neumorphic Command Deck for the Overview Dashboard.
 * Elevates daily situational awareness (today's duty/leave status, next bridge countdown,
 * expiring 2026 CL/RH or 180-day COL credits) and 1-tap shortcuts to the Cross-Year Dec->Jan
 * Pongal Bridge Planner and Dual-Format Official Document Studio while auto-hiding empty alerts.
 */
@Composable
fun SmartTodayCommandDeckCard(
  state: LeaveUiState.Success,
  dutyShifts: List<DutyShift> = emptyList(),
  expiryWatchdog: ExpiryWatchdogSummary? = null,
  onOpenCrossYearPlanner: () -> Unit,
  onOpenOfficialDocStudio: (OfficialDocumentRequest) -> Unit,
  onNavigateToOptimizer: () -> Unit,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val neu = LocalNeumorphicColors.current
  val actions = LocalFunctionalActionColors.current

  val deck = remember(state, dutyShifts, expiryWatchdog) {
    TodayCommandDeckEngine.evaluate(
      state = state,
      dutyShifts = dutyShifts,
      watchdog = expiryWatchdog
    )
  }

  val statusAccent = when {
    deck.isOnLeaveToday -> EmeraldOptimal
    deck.isOnDutyToday -> BadgeOnDutyBlue
    else -> neu.primaryAccent
  }

  val activeAlertCount = listOfNotNull(
    deck.expiring2026QuotaText,
    deck.expiringColAlertText,
    deck.pendingPaperworkText
  ).size

  var showAllAlerts by remember { mutableStateOf(true) }

  Box(
    modifier = modifier
      .fillMaxWidth()
      .neumorphicExtruded(
        shape = IosSharpCardShape,
        elevation = 6.dp,
        blurRadius = 12.dp,
        accentTint = statusAccent,
        accentTintAlpha = 0.05f,
        borderAlpha = 0.38f,
        neu = neu
      )
      .testTag("smart_today_command_deck_card")
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      // 1. Top Row: Live Date + Status Pill + Auto-Hide Alert Counter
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
          Box(
            modifier = Modifier
              .size(34.dp)
              .neumorphicInset(
                shape = IosSharpButtonShape,
                depth = 2.2.dp,
                blurRadius = 4.5.dp,
                accentTint = statusAccent,
                accentTintAlpha = 0.14f,
                borderColor = statusAccent.copy(alpha = 0.35f),
                neu = neu
              ),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = when {
                deck.isOnLeaveToday -> Icons.Default.EventAvailable
                deck.isOnDutyToday -> Icons.Default.LocalHospital
                else -> Icons.Default.AutoAwesome
              },
              contentDescription = null,
              tint = statusAccent,
              modifier = Modifier.size(18.dp)
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "TODAY & NEXT ACTION COMMAND DECK • ${deck.todayFormatted.uppercase()}",
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 9.5.sp,
              fontWeight = FontWeight.ExtraBold,
              color = statusAccent,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              text = deck.statusHeadline,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.ExtraBold,
              color = neu.textPrimary,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis
            )
          }
        }

        Spacer(modifier = Modifier.width(8.dp))

        // Live Status Pill
        Box(
          modifier = Modifier
            .neumorphicInset(
              shape = IosSharpBadgeShape,
              depth = 1.8.dp,
              blurRadius = 3.5.dp,
              accentTint = statusAccent,
              accentTintAlpha = 0.14f,
              borderColor = statusAccent.copy(alpha = 0.42f),
              neu = neu
            )
            .clickable {
              if (activeAlertCount > 0) showAllAlerts = !showAllAlerts else onNavigateToOptimizer()
            }
            .padding(horizontal = 9.dp, vertical = 5.dp)
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
          ) {
            Box(
              modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(statusAccent)
            )
            Text(
              text = deck.statusPillText,
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 9.5.sp,
              fontWeight = FontWeight.ExtraBold,
              color = statusAccent,
              maxLines = 1,
              softWrap = false
            )
          }
        }
      }

      // 2. Sculpted Inset Executive Briefing Well
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .neumorphicInset(
            shape = IosSharpWellShape,
            depth = 2.dp,
            blurRadius = 4.dp,
            accentTint = statusAccent,
            accentTintAlpha = 0.04f,
            borderColor = statusAccent.copy(alpha = 0.22f),
            neu = neu
          )
          .padding(horizontal = 11.dp, vertical = 9.dp)
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
          Box(
            modifier = Modifier
              .width(3.dp)
              .height(26.dp)
              .clip(IosSharpMicroShape)
              .background(statusAccent)
          )
          Text(
            text = deck.statusSubtext,
            style = MaterialTheme.typography.bodySmall,
            color = neu.textPrimary.copy(alpha = 0.90f),
            fontWeight = FontWeight.Medium,
            lineHeight = 16.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
          )
        }
      }

      // 3. Auto-Hiding Smart Alert Wells (Only rendered when actionable alerts exist!)
      if (activeAlertCount > 0) {
        AnimatedVisibility(
          visible = showAllAlerts,
          enter = expandVertically() + fadeIn(),
          exit = shrinkVertically() + fadeOut()
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            deck.expiring2026QuotaText?.let { quotaAlert ->
              CommandDeckTickerRow(
                icon = Icons.Default.Schedule,
                accent = StatusPendingOrange,
                label = "YEAR-END QUOTA",
                message = quotaAlert,
                actionChip = "Burn Now →",
                onClick = onOpenCrossYearPlanner
              )
            }
            deck.expiringColAlertText?.let { colAlert ->
              CommandDeckTickerRow(
                icon = Icons.Default.Verified,
                accent = BadgeColCyan,
                label = "180D COL POOL",
                message = colAlert,
                actionChip = "Carryover →",
                onClick = onOpenCrossYearPlanner
              )
            }
            deck.pendingPaperworkText?.let { docAlert ->
              CommandDeckTickerRow(
                icon = Icons.Default.Description,
                accent = EmeraldOptimal,
                label = "HOD MEMO / PDF",
                message = docAlert,
                actionChip = "Draft →",
                onClick = {
                  val req = deck.latestLeaveRecordForDoc?.let { rec ->
                    OfficialLeaveDocumentEngine.fromLeaveRecord(context, rec, null)
                  } ?: OfficialLeaveDocumentEngine.fromCrossYearScenario(
                    context = context,
                    scenario = deck.featuredCrossYearScenario
                  )
                  onOpenOfficialDocStudio(req)
                }
              )
            }
          }
        }
      }

      // 4. Primary 1-Tap Tactile 3D Command Pill Buttons
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        // Button 1: Cross-Year Dec->Jan Pongal Bridge Planner
        Box(
          modifier = Modifier
            .weight(1.1f)
            .fillMaxHeight()
            .neumorphicExtruded(
              shape = IosSharpButtonShape,
              elevation = 3.5.dp,
              blurRadius = 7.dp,
              surfaceColor = actions.aiOptimize,
              neu = neu
            )
            .clickable { onOpenCrossYearPlanner() }
            .padding(horizontal = 10.dp, vertical = 10.dp)
            .testTag("open_cross_year_pongal_planner_btn"),
          contentAlignment = Alignment.Center
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
          ) {
            Box(
              modifier = Modifier
                .size(22.dp)
                .clip(IosSharpMicroShape)
                .background(Color.White.copy(alpha = 0.20f)),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(13.dp)
              )
            }
            Text(
              text = "Dec→Jan Pongal Planner",
              fontSize = 11.5.sp,
              fontWeight = FontWeight.ExtraBold,
              color = Color.White,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis
            )
          }
        }

        // Button 2: 1-Tap Leave Letter, Handover & Joining PDF Studio
        Box(
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .neumorphicExtruded(
              shape = IosSharpButtonShape,
              elevation = 3.5.dp,
              blurRadius = 7.dp,
              surfaceColor = actions.exportDocs,
              neu = neu
            )
            .clickable {
              val req = deck.latestLeaveRecordForDoc?.let { rec ->
                OfficialLeaveDocumentEngine.fromLeaveRecord(context, rec, null)
              } ?: OfficialLeaveDocumentEngine.fromCrossYearScenario(
                context = context,
                scenario = deck.featuredCrossYearScenario
              )
              onOpenOfficialDocStudio(req)
            }
            .padding(horizontal = 10.dp, vertical = 10.dp)
            .testTag("open_one_tap_doc_studio_btn"),
          contentAlignment = Alignment.Center
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
          ) {
            Box(
              modifier = Modifier
                .size(22.dp)
                .clip(IosSharpMicroShape)
                .background(Color.White.copy(alpha = 0.20f)),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Default.Description,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(13.dp)
              )
            }
            Text(
              text = "1-Tap Letter & PDF",
              fontSize = 11.5.sp,
              fontWeight = FontWeight.ExtraBold,
              color = Color.White,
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

@Composable
private fun CommandDeckTickerRow(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  accent: Color,
  label: String,
  message: String,
  actionChip: String,
  onClick: () -> Unit
) {
  val neu = LocalNeumorphicColors.current
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .neumorphicInset(
        shape = IosSharpWellShape,
        depth = 2.dp,
        blurRadius = 4.dp,
        accentTint = accent,
        accentTintAlpha = 0.08f,
        borderColor = accent.copy(alpha = 0.30f),
        neu = neu
      )
      .clickable { onClick() }
      .padding(horizontal = 10.dp, vertical = 8.dp)
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.weight(1f)
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = accent,
          modifier = Modifier.size(15.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = label,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.ExtraBold,
            color = accent,
            maxLines = 1,
            softWrap = false
          )
          Text(
            text = message,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = neu.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
      }
      Spacer(modifier = Modifier.width(8.dp))
      Box(
        modifier = Modifier.neumorphicExtruded(
          shape = IosSharpBadgeShape,
          elevation = 1.5.dp,
          blurRadius = 3.dp,
          accentTint = accent,
          accentTintAlpha = 0.10f,
          borderAlpha = 0.30f,
          neu = neu
        )
      ) {
        Text(
          text = actionChip,
          fontFamily = JetBrainsMonoFontFamily,
          fontSize = 9.5.sp,
          fontWeight = FontWeight.ExtraBold,
          color = accent,
          maxLines = 1,
          softWrap = false,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
      }
    }
  }
}

/**
 * Interactive 3D Neumorphic Cross-Year Dec 2026 -> Jan 2027 Pongal Bridge Studio Card & Dialog.
 * Visualizes Split-Quota Year-Boundary Accounting (2026 Expiring CL/RH Burn vs. 180-Day COL Carryover
 * vs. 2027 Fresh Quota Debit) and enforces the 10-Day Continuous Absence Guard.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CrossYearPongalBridgeStudioSection(
  state: LeaveUiState.Success,
  weekendPolicy: WeekendPolicy = WeekendPolicy.SECOND_SATURDAY_AND_SUNDAY,
  onApplyBridge: (SmartLeaveBridge) -> Unit,
  onOpenOfficialDocForScenario: (CrossYearBridgeScenario) -> Unit,
  modifier: Modifier = Modifier
) {
  val neu = LocalNeumorphicColors.current
  val actions = LocalFunctionalActionColors.current

  val summary2027 = remember(state.allRecords) {
    LeaveOptimizerEngine.computeYearSummary(state.allRecords, 2027L)
  }
  val quotaSnapshot = remember(state.summary2026, summary2027, state.allRecords) {
    CrossYearPongalBridgeEngine.computeQuotaSnapshot(
      summary2026 = state.summary2026,
      summary2027 = summary2027,
      allRecords = state.allRecords
    )
  }
  val scenarios = remember(state.summary2026, summary2027, state.allRecords, weekendPolicy) {
    CrossYearPongalBridgeEngine.buildCrossYearScenarios(
      summary2026 = state.summary2026,
      summary2027 = summary2027,
      allRecords = state.allRecords,
      weekendPolicy = weekendPolicy
    )
  }

  var selectedScenarioIndex by remember { mutableStateOf(0) }
  val activeScenario = scenarios.getOrElse(selectedScenarioIndex) { scenarios.first() }
  var showTableShareDialog by remember { mutableStateOf(false) }
  val activeShareTable = remember(activeScenario) {
    OptimizerTableShareEngine.fromCrossYearScenario(activeScenario)
  }

  if (showTableShareDialog) {
    OptimizerCardTableShareDialog(
      table = activeShareTable,
      onDismiss = { showTableShareDialog = false }
    )
  }

  Box(
    modifier = modifier
      .fillMaxWidth()
      .neumorphicExtruded(
        shape = IosSharpCardShape,
        elevation = 6.dp,
        blurRadius = 12.dp,
        accentTint = EmeraldOptimal,
        accentTintAlpha = 0.05f,
        borderAlpha = 0.38f,
        neu = neu
      )
      .testTag("cross_year_pongal_bridge_studio_card")
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      // 1. Header Banner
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
                accentTint = EmeraldOptimal,
                accentTintAlpha = 0.14f,
                borderColor = EmeraldOptimal.copy(alpha = 0.35f),
                neu = neu
              ),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Default.CalendarMonth,
              contentDescription = null,
              tint = EmeraldOptimal,
              modifier = Modifier.size(20.dp)
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "CROSS-YEAR DEC 2026 → JAN 2027 PONGAL PLANNER",
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 9.5.sp,
              fontWeight = FontWeight.ExtraBold,
              color = EmeraldOptimal,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              text = "Split-Quota Boundary Solver & 10-Day Ceiling Guard",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.ExtraBold,
              color = neu.textPrimary,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis
            )
          }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Box(
          modifier = Modifier.neumorphicInset(
            shape = IosSharpBadgeShape,
            depth = 1.8.dp,
            blurRadius = 3.5.dp,
            accentTint = EmeraldOptimal,
            accentTintAlpha = 0.14f,
            borderColor = EmeraldOptimal.copy(alpha = 0.42f),
            neu = neu
          )
        ) {
          Text(
            text = "2026→2027 SYNC",
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.ExtraBold,
            color = EmeraldOptimal,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
          )
        }
      }

      // 2. Split-Quota Year-Boundary Pool Strip (3 Carved Wells)
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        val cl26Fmt = if (quotaSnapshot.dec2026ClRemaining % 1.0 == 0.0) {
          quotaSnapshot.dec2026ClRemaining.toInt().toString()
        } else {
          String.format(Locale.US, "%.1f", quotaSnapshot.dec2026ClRemaining)
        }
        CrossYearQuotaWell(
          label = "2026 Expiring Pool",
          value = "${cl26Fmt} CL • ${quotaSnapshot.dec2026RhRemaining} RH",
          sub = "Lapses Dec 31",
          accent = StatusPendingOrange,
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
        )
        CrossYearQuotaWell(
          label = "180d COL Carryover",
          value = "${quotaSnapshot.validCarryoverColCount} GH Credits",
          sub = "Valid into Jan '27",
          accent = BadgeColCyan,
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
        )
        val cl27Fmt = if (quotaSnapshot.jan2027ClAvailable % 1.0 == 0.0) {
          quotaSnapshot.jan2027ClAvailable.toInt().toString()
        } else {
          String.format(Locale.US, "%.1f", quotaSnapshot.jan2027ClAvailable)
        }
        CrossYearQuotaWell(
          label = "2027 Fresh Quota",
          value = "${cl27Fmt} CL • ${quotaSnapshot.jan2027RhAvailable} RH",
          sub = "Unlocks Jan 1",
          accent = EmeraldOptimal,
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
        )
      }

      // 3. Scenario Selector Tabs (4 Cross-Year Strategies)
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        scenarios.forEachIndexed { idx, scen ->
          val isSelected = idx == selectedScenarioIndex
          val tabLabels = listOf(
            "1. Xmas→New Year Burn",
            "2. Grand Pongal (9d)",
            "3. Pongal Express (5d)",
            "4. 12d Anchor Combo"
          )
          val shortTab = tabLabels.getOrElse(idx) { scen.title.take(18) }
          Box(
            modifier = Modifier
              .then(
                if (isSelected) {
                  Modifier.neumorphicExtruded(
                    shape = IosSharpBadgeShape,
                    elevation = 2.5.dp,
                    blurRadius = 5.dp,
                    surfaceColor = neu.primaryAccent,
                    neu = neu
                  )
                } else {
                  Modifier.neumorphicInset(
                    shape = IosSharpBadgeShape,
                    depth = 1.8.dp,
                    blurRadius = 3.5.dp,
                    neu = neu
                  )
                }
              )
              .clickable { selectedScenarioIndex = idx }
              .padding(horizontal = 12.dp, vertical = 8.dp)
              .testTag("cross_year_scenario_tab_$idx")
          ) {
            Text(
              text = shortTab,
              fontSize = 11.sp,
              fontWeight = FontWeight.ExtraBold,
              color = if (isSelected) Color.White else neu.textSecondary,
              maxLines = 1,
              softWrap = false
            )
          }
        }
      }

      // 4. Active Scenario Detail Card
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .neumorphicInset(
            shape = IosSharpWellShape,
            depth = 2.5.dp,
            blurRadius = 5.dp,
            accentTint = EmeraldOptimal,
            accentTintAlpha = 0.06f,
            borderColor = EmeraldOptimal.copy(alpha = 0.32f),
            neu = neu
          )
          .padding(14.dp)
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = activeScenario.badgeTag,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = EmeraldOptimal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              Text(
                text = activeScenario.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = neu.textPrimary
              )
              Text(
                text = "${activeScenario.startDateIso} → ${activeScenario.endDateIso} • ${activeScenario.roiMultiplier} ROI",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = neu.primaryAccent
              )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              Box(
                modifier = Modifier
                  .neumorphicExtruded(
                    shape = IosSharpBadgeShape,
                    elevation = 2.dp,
                    blurRadius = 4.dp,
                    surfaceColor = actions.shareHandover,
                    neu = neu
                  )
                  .clickable { showTableShareDialog = true }
                  .padding(horizontal = 8.dp, vertical = 6.dp)
                  .testTag("cross_year_header_share_table_btn")
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                  Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = "Share Card as Table",
                    tint = Color.White,
                    modifier = Modifier.size(13.dp)
                  )
                  Text(
                    text = "SHARE",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    maxLines = 1,
                    softWrap = false
                  )
                }
              }

              Box(
                modifier = Modifier.neumorphicExtruded(
                  shape = IosSharpBadgeShape,
                  elevation = 2.dp,
                  blurRadius = 4.dp,
                  surfaceColor = EmeraldOptimal,
                  neu = neu
                )
              ) {
                Text(
                  text = "${activeScenario.totalDaysOff} DAYS OFF",
                  fontFamily = JetBrainsMonoFontFamily,
                  fontSize = 10.5.sp,
                  fontWeight = FontWeight.ExtraBold,
                  color = Color.White,
                  maxLines = 1,
                  softWrap = false,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
              }
            }
          }

          // Split-Quota Debit Badges + 10-Day Ceiling Compliance Badge
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            if (activeScenario.dec2026ClBurn > 0 || activeScenario.dec2026RhBurn > 0) {
              val clStr = if (activeScenario.dec2026ClBurn % 1.0 == 0.0) {
                activeScenario.dec2026ClBurn.toInt().toString()
              } else {
                String.format(Locale.US, "%.1f", activeScenario.dec2026ClBurn)
              }
              SplitQuotaChip(
                text = "2026 Burn: ${clStr} CL / ${activeScenario.dec2026RhBurn} RH",
                accent = StatusPendingOrange
              )
            }
            if (activeScenario.carryoverColUsed > 0) {
              SplitQuotaChip(
                text = "180d COL Carryover: ${activeScenario.carryoverColUsed}d",
                accent = BadgeColCyan
              )
            }
            if (activeScenario.jan2027ClDebit > 0 || activeScenario.jan2027RhDebit > 0) {
              val cl27Str = if (activeScenario.jan2027ClDebit % 1.0 == 0.0) {
                activeScenario.jan2027ClDebit.toInt().toString()
              } else {
                String.format(Locale.US, "%.1f", activeScenario.jan2027ClDebit)
              }
              SplitQuotaChip(
                text = "2027 Debit: ${cl27Str} CL / ${activeScenario.jan2027RhDebit} RH",
                accent = BadgeClGreen
              )
            }
            SplitQuotaChip(
              text = "✓ ${activeScenario.ruleComplianceBadge}",
              accent = EmeraldOptimal
            )
          }

          // Visual Cross-Year Day-by-Day Timeline Ribbon
          CrossYearVisualRibbon(steps = activeScenario.dailySteps)

          Text(
            text = activeScenario.whyCommonsenseSummary,
            style = MaterialTheme.typography.bodySmall,
            color = neu.textSecondary
          )

          // Dual 1-Tap Action Row: Apply to Ledger + Draft Official Letter / WhatsApp Memo
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Button(
              onClick = { onApplyBridge(activeScenario.toSmartLeaveBridge()) },
              shape = IosSharpButtonShape,
              colors = ButtonDefaults.buttonColors(
                containerColor = actions.createPrimary,
                contentColor = Color.White
              ),
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
              modifier = Modifier
                .weight(1.15f)
                .testTag("apply_cross_year_scenario_btn")
            ) {
              Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "Apply Split Plan",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                softWrap = false
              )
            }

            Button(
              onClick = { onOpenOfficialDocForScenario(activeScenario) },
              shape = IosSharpButtonShape,
              colors = ButtonDefaults.buttonColors(
                containerColor = actions.exportDocs,
                contentColor = Color.White
              ),
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
              modifier = Modifier
                .weight(1f)
                .testTag("draft_cross_year_letter_btn")
            ) {
              Icon(
                imageVector = Icons.Default.Description,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "Letter & Memo",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                softWrap = false
              )
            }
          }

          // Share Card as Formatted Table Row (WhatsApp Table | PDF Table | Preview Table)
          OptimizerQuickTableShareBar(
            table = activeShareTable,
            tagPrefix = "cross_year_card",
            onOpenTablePreview = { showTableShareDialog = true }
          )
        }
      }
    }
  }
}

@Composable
private fun CrossYearQuotaWell(
  label: String,
  value: String,
  sub: String,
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
      .padding(horizontal = 8.dp, vertical = 8.dp)
  ) {
    Column(
      verticalArrangement = Arrangement.spacedBy(2.dp),
      horizontalAlignment = Alignment.Start
    ) {
      Text(
        text = label,
        fontSize = 9.sp,
        lineHeight = 11.sp,
        fontWeight = FontWeight.Bold,
        color = neu.textSecondary,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis
      )
      Text(
        text = value,
        fontFamily = JetBrainsMonoFontFamily,
        fontSize = 11.sp,
        lineHeight = 13.5.sp,
        fontWeight = FontWeight.ExtraBold,
        color = accent,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis
      )
      Text(
        text = sub,
        fontSize = 8.5.sp,
        lineHeight = 10.5.sp,
        color = neu.textSecondary,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

@Composable
private fun SplitQuotaChip(
  text: String,
  accent: Color
) {
  val neu = LocalNeumorphicColors.current
  Box(
    modifier = Modifier.neumorphicExtruded(
      shape = IosSharpBadgeShape,
      elevation = 1.5.dp,
      blurRadius = 3.dp,
      accentTint = accent,
      accentTintAlpha = 0.08f,
      borderAlpha = 0.35f,
      neu = neu
    )
  ) {
    Text(
      text = text,
      fontFamily = JetBrainsMonoFontFamily,
      fontSize = 9.5.sp,
      fontWeight = FontWeight.ExtraBold,
      color = accent,
      maxLines = 1,
      softWrap = false,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
    )
  }
}

@Composable
private fun CrossYearVisualRibbon(
  steps: List<CrossYearDayStep>
) {
  val neu = LocalNeumorphicColors.current
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .horizontalScroll(rememberScrollState())
      .padding(vertical = 2.dp),
    horizontalArrangement = Arrangement.spacedBy(5.dp)
  ) {
    steps.forEach { step ->
      val (accent, shortTag) = when (step.badgeType) {
        "GH" -> BadgePlGold to "GH"
        "WEEKEND" -> Color(0xFF64748B) to "WK"
        "RH" -> Color(0xFF0D9488) to "RH"
        "COL" -> BadgeColCyan to "COL"
        "DUTY_ANCHOR" -> StatusAlertRed to "DUTY"
        else -> BadgeClGreen to step.badgeType.take(3)
      }
      val dayShort = step.dayLabel.substringBefore(",").trim().take(3)
      val dayNum = step.dateIso.takeLast(2)
      val yearShort = "'${step.yearBucket.toString().takeLast(2)}"

      Box(
        modifier = Modifier
          .width(52.dp)
          .then(
            if (step.isLeaveDebit || step.badgeType == "DUTY_ANCHOR") {
              Modifier.neumorphicInset(
                shape = IosSharpMicroShape,
                depth = 1.8.dp,
                blurRadius = 3.5.dp,
                accentTint = accent,
                accentTintAlpha = 0.14f,
                borderColor = accent.copy(alpha = 0.48f),
                neu = neu
              )
            } else {
              Modifier.neumorphicExtruded(
                shape = IosSharpMicroShape,
                elevation = 1.5.dp,
                blurRadius = 3.dp,
                accentTint = accent,
                accentTintAlpha = 0.06f,
                borderAlpha = 0.25f,
                neu = neu
              )
            }
          )
          .padding(horizontal = 3.dp, vertical = 5.dp)
      ) {
        Column(
          modifier = Modifier.fillMaxWidth(),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
          Text(
            text = "$dayShort $yearShort",
            fontSize = 8.sp,
            lineHeight = 9.5.sp,
            fontWeight = FontWeight.Bold,
            color = neu.textSecondary,
            maxLines = 1,
            softWrap = false
          )
          Text(
            text = dayNum,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 11.5.sp,
            lineHeight = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            color = neu.textPrimary,
            maxLines = 1,
            softWrap = false
          )
          Box(
            modifier = Modifier
              .clip(IosSharpMicroShape)
              .background(if (step.isLeaveDebit || step.badgeType == "DUTY_ANCHOR") accent else accent.copy(alpha = 0.18f))
              .padding(horizontal = 4.dp, vertical = 1.dp)
          ) {
            Text(
              text = shortTag,
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 7.5.sp,
              lineHeight = 9.5.sp,
              fontWeight = FontWeight.ExtraBold,
              color = if (step.isLeaveDebit || step.badgeType == "DUTY_ANCHOR") Color.White else accent,
              maxLines = 1,
              softWrap = false
            )
          }
        }
      }
    }
  }
}

/**
 * Full-Featured 3D Neumorphic Cross-Year Dec->Jan Pongal Planner Dialog (accessible in 1 tap
 * from the Overview Today Command Deck).
 */
@Composable
fun CrossYearPongalBridgeDialog(
  state: LeaveUiState.Success,
  weekendPolicy: WeekendPolicy = WeekendPolicy.SECOND_SATURDAY_AND_SUNDAY,
  onDismiss: () -> Unit,
  onApplyBridge: (SmartLeaveBridge) -> Unit,
  onOpenOfficialDocForScenario: (CrossYearBridgeScenario) -> Unit
) {
  val neu = LocalNeumorphicColors.current
  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 20.dp)
        .neumorphicExtruded(
          shape = IosSharpCardShape,
          elevation = 8.dp,
          blurRadius = 16.dp,
          neu = neu
        )
        .padding(14.dp)
        .testTag("cross_year_pongal_bridge_dialog")
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "Cross-Year Dec→Jan Pongal Bridge Studio",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = neu.textPrimary,
            modifier = Modifier.weight(1f)
          )
          IconButton(onClick = onDismiss) {
            Icon(
              imageVector = Icons.Default.Close,
              contentDescription = "Close Cross-Year Planner",
              tint = neu.textSecondary
            )
          }
        }

        CrossYearPongalBridgeStudioSection(
          state = state,
          weekendPolicy = weekendPolicy,
          onApplyBridge = { bridge ->
            onApplyBridge(bridge)
            onDismiss()
          },
          onOpenOfficialDocForScenario = { scen ->
            onDismiss()
            onOpenOfficialDocForScenario(scen)
          }
        )
      }
    }
  }
}

/**
 * 1-Tap Dual-Format Official Leave Application, Charge-Handover & Joining Report Studio Dialog.
 * Supports:
 *  - 3D Segmented Mode Selector: Leave Letter | Handover Memo | Joining Report
 *  - Live Editable Relieving Officer Name, Ward/Clinical Coverage Note, & Return FN/AN Session
 *  - Dual 1-Tap Outputs:
 *      1. Send WhatsApp / Copy Memo
 *      2. Export Official A4 PDF Letterhead
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OfficialLeaveDocumentStudioDialog(
  initialRequest: OfficialDocumentRequest,
  onDismiss: () -> Unit,
  onShowFeedback: (String) -> Unit = {}
) {
  val context = LocalContext.current
  val neu = LocalNeumorphicColors.current
  val actions = LocalFunctionalActionColors.current

  var activeMode by remember(initialRequest) { mutableStateOf(initialRequest.mode) }
  var relievingOfficer by remember(initialRequest) { mutableStateOf(initialRequest.relievingOfficerName) }
  var clinicalNote by remember(initialRequest) { mutableStateOf(initialRequest.clinicalWardNote) }
  var joiningDateIso by remember(initialRequest) { mutableStateOf(initialRequest.joiningDateIso) }
  var joiningSession by remember(initialRequest) { mutableStateOf(initialRequest.joiningSession) }
  var leaveReason by remember(initialRequest) { mutableStateOf(initialRequest.leaveReasonText.ifBlank { "personal reasons" }) }
  var editableAssignedItems by remember(initialRequest) {
    mutableStateOf(
      initialRequest.assignedLeaveItems.ifEmpty {
        val cat = when {
          initialRequest.leaveCategoryLabel.contains("Restricted", ignoreCase = true) -> "RH"
          initialRequest.leaveCategoryLabel.contains("Compensatory", ignoreCase = true) -> "COL"
          initialRequest.leaveCategoryLabel.contains("Earned", ignoreCase = true) -> "EL"
          else -> "CL"
        }
        listOf(
          com.example.domain.AssignedLeaveDayItem(
            dateIso = initialRequest.startDateIso,
            categoryCode = cat,
            isHalfDay = initialRequest.totalDaysCount.contains("0.5"),
            pairedGhDateIso = initialRequest.pairedGhDateIso
          )
        )
      }
    )
  }
  var previewWhatsAppFormat by remember { mutableStateOf(false) }

  val currentRequest = remember(
    initialRequest,
    activeMode,
    relievingOfficer,
    clinicalNote,
    joiningDateIso,
    joiningSession,
    leaveReason,
    editableAssignedItems
  ) {
    initialRequest.copy(
      mode = activeMode,
      relievingOfficerName = relievingOfficer.ifBlank { "Senior Duty Assistant Professor (On Rotation)" },
      clinicalWardNote = clinicalNote.ifBlank { "OPD, Inpatient Ward Rounds & Emergency Duty arranged." },
      joiningDateIso = joiningDateIso,
      joiningSession = joiningSession,
      leaveReasonText = leaveReason.ifBlank { "personal reasons" },
      assignedLeaveItems = editableAssignedItems
    )
  }

  val previewText = remember(currentRequest, previewWhatsAppFormat) {
    if (previewWhatsAppFormat) {
      OfficialLeaveDocumentEngine.generateWhatsAppMemoText(currentRequest)
    } else {
      OfficialLeaveDocumentEngine.generateFormalLetterBodyText(currentRequest)
    }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 20.dp)
        .neumorphicExtruded(
          shape = IosSharpCardShape,
          elevation = 8.dp,
          blurRadius = 16.dp,
          accentTint = neu.primaryAccent,
          accentTintAlpha = 0.04f,
          borderAlpha = 0.36f,
          neu = neu
        )
        .padding(16.dp)
        .testTag("official_document_studio_dialog")
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        // 1. Header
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
                  depth = 2.2.dp,
                  blurRadius = 4.5.dp,
                  accentTint = neu.primaryAccent,
                  accentTintAlpha = 0.14f,
                  neu = neu
                ),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Default.Description,
                contentDescription = null,
                tint = neu.primaryAccent,
                modifier = Modifier.size(18.dp)
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "1-TAP OFFICIAL LETTER, HANDOVER & JOINING STUDIO",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold,
                color = neu.primaryAccent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              Text(
                text = currentRequest.leaveTitle,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = neu.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
          IconButton(onClick = onDismiss) {
            Icon(
              imageVector = Icons.Default.Close,
              contentDescription = "Close Document Studio",
              tint = neu.textSecondary
            )
          }
        }

        // 2. 3D Segmented Document Mode Selector (Leave Letter | Handover Memo | Joining Report)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          OfficialDocumentMode.entries.forEach { mode ->
            val selected = activeMode == mode
            val modeColor = when (mode) {
              OfficialDocumentMode.FORMAL_LEAVE_APPLICATION -> neu.primaryAccent
              OfficialDocumentMode.CHARGE_HANDOVER_MEMO -> BadgeColCyan
              OfficialDocumentMode.DUTY_JOINING_REPORT -> EmeraldOptimal
            }
            Box(
              modifier = Modifier
                .weight(1f)
                .then(
                  if (selected) {
                    Modifier.neumorphicExtruded(
                      shape = IosSharpBadgeShape,
                      elevation = 2.5.dp,
                      blurRadius = 5.dp,
                      surfaceColor = modeColor,
                      neu = neu
                    )
                  } else {
                    Modifier.neumorphicInset(
                      shape = IosSharpBadgeShape,
                      depth = 1.8.dp,
                      blurRadius = 3.5.dp,
                      neu = neu
                    )
                  }
                )
                .clickable { activeMode = mode }
                .padding(vertical = 9.dp, horizontal = 4.dp)
                .testTag("doc_studio_mode_${mode.name}"),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = mode.shortTab,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (selected) Color.White else neu.textSecondary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
        }

        // 2b. Assigned Leaves in This Letter (Tap any date chip to cycle CL -> RH -> COL -> EL -> 0.5 CL)
        if (editableAssignedItems.isNotEmpty()) {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = "ASSIGNED LEAVES IN LETTER (TAP CHIP TO SWITCH CL / RH / COL / EL):",
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 9.sp,
              fontWeight = FontWeight.ExtraBold,
              color = EmeraldOptimal
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              val cycleOrder = listOf("CL", "RH", "COL", "EL", "HALF_CL")
              editableAssignedItems.forEachIndexed { idx, item ->
                val catUpper = if (item.isHalfDay) "HALF_CL" else item.categoryCode.uppercase(Locale.US)
                val chipAccent = when {
                  catUpper.startsWith("RH") -> Color(0xFF0D9488)
                  catUpper.startsWith("COL") -> BadgeColCyan
                  catUpper.startsWith("EL") -> BadgePlGold
                  else -> BadgeClGreen
                }
                val catDisplay = if (catUpper == "HALF_CL") "0.5 CL" else catUpper
                Box(
                  modifier = Modifier
                    .neumorphicExtruded(
                      shape = IosSharpBadgeShape,
                      elevation = 2.dp,
                      blurRadius = 4.dp,
                      accentTint = chipAccent,
                      accentTintAlpha = 0.12f,
                      borderAlpha = 0.42f,
                      neu = neu
                    )
                    .clickable {
                      val currentPos = cycleOrder.indexOfFirst { catUpper.startsWith(it) }.takeIf { it >= 0 } ?: 0
                      val nextCat = cycleOrder[(currentPos + 1) % cycleOrder.size]
                      editableAssignedItems = editableAssignedItems.toMutableList().also { list ->
                        list[idx] = item.copy(
                          categoryCode = if (nextCat == "HALF_CL") "CL" else nextCat,
                          isHalfDay = nextCat == "HALF_CL"
                        )
                      }
                    }
                    .padding(horizontal = 10.dp, vertical = 5.dp)
                    .testTag("assigned_leave_letter_chip_$idx")
                ) {
                  Text(
                    text = "${OfficialLeaveDocumentEngine.formatDotDate(item.dateIso)} • $catDisplay",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = chipAccent
                  )
                }
              }
            }
          }
        }

        // 3. Quick Editable Reason (for Leave Letter) OR Relieving Officer & Session (for Handover / Joining)
        if (activeMode == OfficialDocumentMode.FORMAL_LEAVE_APPLICATION) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .neumorphicInset(
                shape = IosSharpWellShape,
                depth = 2.dp,
                blurRadius = 4.dp,
                neu = neu
              )
          ) {
            OutlinedTextField(
              value = leaveReason,
              onValueChange = { leaveReason = it.take(80) },
              label = { Text("Leave Reason (e.g. personal reasons)", fontSize = 10.5.sp) },
              singleLine = true,
              shape = IosSharpWellShape,
              colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = neu.primaryAccent.copy(alpha = 0.5f),
                unfocusedBorderColor = Color.Transparent,
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent
              ),
              modifier = Modifier.fillMaxWidth()
            )
          }
        } else {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Box(
              modifier = Modifier
                .weight(1.6f)
                .neumorphicInset(
                  shape = IosSharpWellShape,
                  depth = 2.dp,
                  blurRadius = 4.dp,
                  neu = neu
                )
            ) {
              OutlinedTextField(
                value = relievingOfficer,
                onValueChange = { relievingOfficer = it.take(90) },
                label = { Text("Relieving Medical Officer In-Charge", fontSize = 10.5.sp) },
                singleLine = true,
                shape = IosSharpWellShape,
                colors = OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = neu.primaryAccent.copy(alpha = 0.5f),
                  unfocusedBorderColor = Color.Transparent,
                  focusedContainerColor = Color.Transparent,
                  unfocusedContainerColor = Color.Transparent
                ),
                modifier = Modifier.fillMaxWidth()
              )
            }

            // FN / AN Session Pill Toggle
            Row(
              modifier = Modifier.weight(0.75f),
              horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
              listOf("FN", "AN").forEach { sess ->
                val isChosen = joiningSession == sess
                Box(
                  modifier = Modifier
                    .weight(1f)
                    .then(
                      if (isChosen) {
                        Modifier.neumorphicExtruded(
                          shape = IosSharpBadgeShape,
                          elevation = 2.dp,
                          blurRadius = 4.dp,
                          surfaceColor = EmeraldOptimal,
                          neu = neu
                        )
                      } else {
                        Modifier.neumorphicInset(
                          shape = IosSharpBadgeShape,
                          depth = 1.5.dp,
                          blurRadius = 3.dp,
                          neu = neu
                        )
                      }
                    )
                    .clickable { joiningSession = sess }
                    .padding(vertical = 12.dp),
                  contentAlignment = Alignment.Center
                ) {
                  Text(
                    text = sess,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isChosen) Color.White else neu.textSecondary
                  )
                }
              }
            }
          }
        }

        // Format Preview Switcher (Official A4 Letterhead Preview vs. WhatsApp Memo Preview)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = if (previewWhatsAppFormat) "LIVE WHATSAPP MEMO PREVIEW" else "LIVE OFFICIAL A4 LETTERHEAD PREVIEW",
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.ExtraBold,
            color = neu.textSecondary
          )
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(false to "A4 Letterhead", true to "WhatsApp Memo").forEach { (isWa, label) ->
              val active = previewWhatsAppFormat == isWa
              Box(
                modifier = Modifier
                  .then(
                    if (active) {
                      Modifier.neumorphicInset(
                        shape = IosSharpBadgeShape,
                        depth = 1.6.dp,
                        blurRadius = 3.dp,
                        accentTint = neu.primaryAccent,
                        accentTintAlpha = 0.14f,
                        borderColor = neu.primaryAccent.copy(alpha = 0.42f),
                        neu = neu
                      )
                    } else {
                      Modifier.neumorphicExtruded(
                        shape = IosSharpBadgeShape,
                        elevation = 1.5.dp,
                        blurRadius = 3.dp,
                        neu = neu
                      )
                    }
                  )
                  .clickable { previewWhatsAppFormat = isWa }
                  .padding(horizontal = 8.dp, vertical = 4.dp)
              ) {
                Text(
                  text = label,
                  fontSize = 9.5.sp,
                  fontWeight = FontWeight.Bold,
                  color = if (active) neu.primaryAccent else neu.textSecondary
                )
              }
            }
          }
        }

        // 4. Document Preview Well (Authentic White A4 Serif Sheet for Leave Letter A4 view; Carved Monospace Well for WhatsApp/Memo)
        if (activeMode == OfficialDocumentMode.FORMAL_LEAVE_APPLICATION && !previewWhatsAppFormat) {
          val todayDotStr = remember {
            java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy"))
          }
          val leaveYear = remember(currentRequest.startDateIso) {
            currentRequest.startDateIso.trim().take(4).takeIf { it.length == 4 && it.all(Char::isDigit) }
              ?: java.time.LocalDate.now().year.toString()
          }
          val refLine = currentRequest.sanctionOrderRef.takeIf { it.isNotBlank() } ?: "...../Psy/GECH/$leaveYear"
          val deptFull = remember(currentRequest.department) {
            OfficialLeaveDocumentEngine.formatDepartmentWithPrefix(currentRequest.department)
          }
          val cleanInst = remember(currentRequest.institution) {
            OfficialLeaveDocumentEngine.formatCleanInstitutionName(currentRequest.institution)
          }
          val (subjectLine, bodyLeaveClause) = remember(currentRequest) {
            OfficialLeaveDocumentEngine.buildTemplateSubjectAndBodyClause(currentRequest)
          }

          Box(
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 240.dp, max = 340.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(Color.White)
              .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(10.dp))
              .verticalScroll(rememberScrollState())
              .padding(horizontal = 18.dp, vertical = 16.dp)
              .testTag("exact_a4_leave_letter_sheet_preview")
          ) {
            val serifFamily = androidx.compose.ui.text.font.FontFamily.Serif
            val inkColor = Color(0xFF0F172A)
            Column(
              modifier = Modifier.fillMaxWidth(),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              // Top Row: Ref on Left, Date & Place on Right
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
              ) {
                Text(
                  text = "Ref: $refLine",
                  fontFamily = serifFamily,
                  fontSize = 11.sp,
                  color = inkColor
                )
                Column(horizontalAlignment = Alignment.End) {
                  Text(
                    text = "Date: $todayDotStr",
                    fontFamily = serifFamily,
                    fontSize = 11.sp,
                    color = inkColor
                  )
                  Text(
                    text = "Place: ${currentRequest.placeLine}",
                    fontFamily = serifFamily,
                    fontSize = 11.sp,
                    color = inkColor
                  )
                }
              }

              // Horizontal Rule directly below header
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(1.dp)
                  .background(Color(0xFF1E293B))
              )

              Spacer(modifier = Modifier.height(2.dp))

              // From Block (Bold label + indented block with Bold Officer Name)
              Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  text = "From",
                  fontFamily = serifFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = 11.5.sp,
                  color = inkColor
                )
                Column(
                  modifier = Modifier.padding(start = 18.dp),
                  verticalArrangement = Arrangement.spacedBy(1.5.dp)
                ) {
                  Text(
                    text = currentRequest.officerName,
                    fontFamily = serifFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp,
                    color = inkColor
                  )
                  Text(
                    text = "${currentRequest.designation}, $deptFull",
                    fontFamily = serifFamily,
                    fontSize = 11.sp,
                    color = inkColor
                  )
                  Text(
                    text = cleanInst,
                    fontFamily = serifFamily,
                    fontSize = 11.sp,
                    color = inkColor
                  )
                  Text(
                    text = currentRequest.districtLine,
                    fontFamily = serifFamily,
                    fontSize = 11.sp,
                    color = inkColor
                  )
                }
              }

              Spacer(modifier = Modifier.height(2.dp))

              // To Block (Bold label + indented block with Bold "The Dean")
              Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  text = "To",
                  fontFamily = serifFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = 11.5.sp,
                  color = inkColor
                )
                Column(
                  modifier = Modifier.padding(start = 18.dp),
                  verticalArrangement = Arrangement.spacedBy(1.5.dp)
                ) {
                  Text(
                    text = "The Dean",
                    fontFamily = serifFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp,
                    color = inkColor
                  )
                  Text(
                    text = cleanInst,
                    fontFamily = serifFamily,
                    fontSize = 11.sp,
                    color = inkColor
                  )
                  Text(
                    text = currentRequest.districtLine,
                    fontFamily = serifFamily,
                    fontSize = 11.sp,
                    color = inkColor
                  )
                }
              }

              Spacer(modifier = Modifier.height(4.dp))

              // Bold Subject Line
              Text(
                text = subjectLine,
                fontFamily = serifFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
                color = inkColor
              )

              // Salutation
              Text(
                text = "Respected Sir/Madam,",
                fontFamily = serifFamily,
                fontSize = 11.sp,
                color = inkColor
              )

              // Indented Body Paragraph
              Text(
                text = "      I request you to kindly grant me $bodyLeaveClause due to ${currentRequest.leaveReasonText.ifBlank { "personal reasons" }}. I will make the necessary arrangements to ensure that my duties are covered during my absence.",
                fontFamily = serifFamily,
                fontSize = 11.sp,
                lineHeight = 17.sp,
                color = inkColor
              )

              Spacer(modifier = Modifier.height(10.dp))

              // Right-Column Left-Aligned Signature Block
              Row(modifier = Modifier.fillMaxWidth()) {
                Spacer(modifier = Modifier.weight(0.46f))
                Column(
                  modifier = Modifier.weight(0.54f),
                  horizontalAlignment = Alignment.Start,
                  verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                  Text(
                    text = "Yours faithfully,",
                    fontFamily = serifFamily,
                    fontSize = 11.sp,
                    color = inkColor
                  )
                  Spacer(modifier = Modifier.height(14.dp))
                  Text(
                    text = "[Signature]",
                    fontFamily = serifFamily,
                    fontSize = 10.5.sp,
                    color = Color(0xFF475569)
                  )
                  Text(
                    text = currentRequest.officerName,
                    fontFamily = serifFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp,
                    color = inkColor
                  )
                  Text(
                    text = "${currentRequest.designation}, $deptFull",
                    fontFamily = serifFamily,
                    fontSize = 10.5.sp,
                    color = inkColor
                  )
                }
              }
            }
          }
        } else {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 180.dp, max = 280.dp)
              .neumorphicInset(
                shape = IosSharpWellShape,
                depth = 2.5.dp,
                blurRadius = 5.dp,
                neu = neu
              )
              .verticalScroll(rememberScrollState())
              .padding(12.dp)
          ) {
            Text(
              text = previewText,
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 10.5.sp,
              lineHeight = 15.5.sp,
              color = neu.textPrimary
            )
          }
        }

        // 5. Dual-Channel 1-Tap Output Buttons: WhatsApp Memo + Official A4 PDF Letterhead
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          // 1-Tap WhatsApp Memo Button
          Button(
            onClick = {
              val waText = OfficialLeaveDocumentEngine.generateWhatsAppMemoText(currentRequest)
              CalendarAndHandoverBridge.shareClinicalHandover(
                context = context,
                message = waText,
                preferWhatsApp = true
              ).onFailure {
                onShowFeedback("Could not open share sheet.")
              }
            },
            shape = IosSharpButtonShape,
            colors = ButtonDefaults.buttonColors(
              containerColor = actions.shareHandover,
              contentColor = Color.White
            ),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 11.dp),
            modifier = Modifier
              .weight(1.1f)
              .testTag("doc_studio_whatsapp_memo_btn")
          ) {
            Icon(
              imageVector = Icons.Default.Share,
              contentDescription = null,
              modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "1-Tap WhatsApp Memo",
              fontSize = 11.sp,
              fontWeight = FontWeight.ExtraBold,
              maxLines = 1,
              softWrap = false
            )
          }

          // 1-Tap Official A4 PDF Button
          Button(
            onClick = {
              OfficialLeaveDocumentEngine.exportAndShareOfficialA4Pdf(
                context = context,
                req = currentRequest
              ).onSuccess {
                onShowFeedback("Generated Official A4 PDF (${currentRequest.mode.shortTab})!")
              }.onFailure { err ->
                onShowFeedback("PDF generation failed: ${err.localizedMessage}")
              }
            },
            shape = IosSharpButtonShape,
            colors = ButtonDefaults.buttonColors(
              containerColor = actions.exportDocs,
              contentColor = Color.White
            ),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 11.dp),
            modifier = Modifier
              .weight(1.1f)
              .testTag("doc_studio_export_a4_pdf_btn")
          ) {
            Icon(
              imageVector = Icons.Default.PictureAsPdf,
              contentDescription = null,
              modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Official A4 PDF",
              fontSize = 11.sp,
              fontWeight = FontWeight.ExtraBold,
              maxLines = 1,
              softWrap = false
            )
          }

          // Copy to Clipboard Icon Pill
          Box(
            modifier = Modifier
              .size(42.dp)
              .neumorphicExtruded(
                shape = IosSharpButtonShape,
                elevation = 2.5.dp,
                blurRadius = 5.dp,
                neu = neu
              ),
            contentAlignment = Alignment.Center
          ) {
            IconButton(
              onClick = {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText(currentRequest.mode.title, previewText))
                Toast.makeText(
                  context,
                  "Copied ${currentRequest.mode.shortTab} to clipboard!",
                  Toast.LENGTH_SHORT
                ).show()
                onShowFeedback("Copied ${currentRequest.mode.shortTab} to clipboard!")
              },
              modifier = Modifier.testTag("doc_studio_copy_btn")
            ) {
              Icon(
                imageVector = Icons.Default.ContentCopy,
                contentDescription = "Copy document text",
                tint = neu.primaryAccent,
                modifier = Modifier.size(18.dp)
              )
            }
          }
        }
      }
    }
  }
}

/**
 * Reusable 3D Neumorphic Share Bar embedded inside Optimizer cards:
 * provides 1-tap "WhatsApp Table", "PDF Table", and "Table Preview" actions.
 */
@Composable
fun OptimizerQuickTableShareBar(
  table: OptimizerShareableCardTable,
  tagPrefix: String,
  onOpenTablePreview: () -> Unit,
  onShowFeedback: (String) -> Unit = {},
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val neu = LocalNeumorphicColors.current
  val actions = LocalFunctionalActionColors.current

  Row(
    modifier = modifier
      .fillMaxWidth()
      .height(IntrinsicSize.Min),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    // 1. 1-Tap Share Formatted Table to WhatsApp
    Box(
      modifier = Modifier
        .weight(1.1f)
        .fillMaxHeight()
        .neumorphicExtruded(
          shape = IosSharpButtonShape,
          elevation = 2.5.dp,
          blurRadius = 5.dp,
          accentTint = actions.shareHandover,
          accentTintAlpha = 0.12f,
          borderAlpha = 0.38f,
          neu = neu
        )
        .clickable {
          val waTable = OptimizerTableShareEngine.formatWhatsAppVisualTable(table)
          CalendarAndHandoverBridge.shareClinicalHandover(
            context = context,
            message = waTable,
            preferWhatsApp = true
          ).onFailure {
            onShowFeedback("Could not open share chooser.")
          }
        }
        .padding(horizontal = 10.dp, vertical = 9.dp)
        .testTag("${tagPrefix}_share_whatsapp_table_btn"),
      contentAlignment = Alignment.Center
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        Icon(
          imageVector = Icons.Default.Share,
          contentDescription = "Share Table to WhatsApp",
          tint = actions.shareHandover,
          modifier = Modifier.size(15.dp)
        )
        Text(
          text = "WhatsApp Table",
          fontSize = 11.sp,
          fontWeight = FontWeight.ExtraBold,
          color = actions.shareHandover,
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Ellipsis
        )
      }
    }

    // 2. 1-Tap Export & Share as A4 Table PDF
    Box(
      modifier = Modifier
        .weight(1.05f)
        .fillMaxHeight()
        .neumorphicExtruded(
          shape = IosSharpButtonShape,
          elevation = 2.5.dp,
          blurRadius = 5.dp,
          accentTint = actions.exportDocs,
          accentTintAlpha = 0.12f,
          borderAlpha = 0.38f,
          neu = neu
        )
        .clickable {
          OptimizerTableShareEngine.exportAndShareTablePdf(
            context = context,
            table = table
          ).onSuccess {
            onShowFeedback("Generated A4 Schedule Table PDF!")
          }.onFailure { err ->
            onShowFeedback("PDF export failed: ${err.localizedMessage}")
          }
        }
        .padding(horizontal = 10.dp, vertical = 9.dp)
        .testTag("${tagPrefix}_share_pdf_table_btn"),
      contentAlignment = Alignment.Center
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        Icon(
          imageVector = Icons.Default.PictureAsPdf,
          contentDescription = "Share as A4 PDF Table",
          tint = actions.exportDocs,
          modifier = Modifier.size(15.dp)
        )
        Text(
          text = "Share PDF Table",
          fontSize = 11.sp,
          fontWeight = FontWeight.ExtraBold,
          color = actions.exportDocs,
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Ellipsis
        )
      }
    }

    // 3. Visual Table Preview Modal Trigger
    Box(
      modifier = Modifier
        .fillMaxHeight()
        .neumorphicInset(
          shape = IosSharpButtonShape,
          depth = 2.dp,
          blurRadius = 4.dp,
          accentTint = neu.primaryAccent,
          accentTintAlpha = 0.10f,
          borderColor = neu.primaryAccent.copy(alpha = 0.35f),
          neu = neu
        )
        .clickable(onClick = onOpenTablePreview)
        .padding(horizontal = 10.dp, vertical = 9.dp)
        .testTag("${tagPrefix}_open_table_preview_btn"),
      contentAlignment = Alignment.Center
    ) {
      Text(
        text = "Table",
        fontFamily = JetBrainsMonoFontFamily,
        fontSize = 10.5.sp,
        fontWeight = FontWeight.ExtraBold,
        color = neu.primaryAccent,
        maxLines = 1,
        softWrap = false
      )
    }
  }
}

/**
 * 3D Neumorphic Modal showing the Optimizer Card as a neatly formatted visual table
 * (with both a Graphical Columnar Grid and the exact WhatsApp Monospace Table preview),
 * plus 1-Tap "Share to WhatsApp", "Share as PDF Table", and "Copy Table" buttons.
 */
@Composable
fun OptimizerCardTableShareDialog(
  table: OptimizerShareableCardTable,
  onDismiss: () -> Unit,
  onShowFeedback: (String) -> Unit = {}
) {
  val context = LocalContext.current
  val neu = LocalNeumorphicColors.current
  val actions = LocalFunctionalActionColors.current
  var showMonospacePreview by remember { mutableStateOf(false) }

  val whatsAppTableText = remember(table) {
    OptimizerTableShareEngine.formatWhatsAppVisualTable(table)
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 18.dp)
        .neumorphicExtruded(
          shape = IosSharpCardShape,
          elevation = 8.dp,
          blurRadius = 16.dp,
          accentTint = EmeraldOptimal,
          accentTintAlpha = 0.05f,
          borderAlpha = 0.38f,
          neu = neu
        )
        .padding(16.dp)
        .testTag("optimizer_card_table_share_dialog")
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        // 1. Header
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
                  depth = 2.2.dp,
                  blurRadius = 4.5.dp,
                  accentTint = actions.shareHandover,
                  accentTintAlpha = 0.14f,
                  neu = neu
                ),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Default.Share,
                contentDescription = null,
                tint = actions.shareHandover,
                modifier = Modifier.size(18.dp)
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "SHARE OPTIMIZER SCHEDULE TABLE (WHATSAPP / PDF)",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold,
                color = EmeraldOptimal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              Text(
                text = table.cardTitle,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = neu.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
          IconButton(onClick = onDismiss) {
            Icon(
              imageVector = Icons.Default.Close,
              contentDescription = "Close Table Share Dialog",
              tint = neu.textSecondary
            )
          }
        }

        // 2. 4-Column Summary KPI Table Strip
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          TableKpiCell(
            label = "Total Off",
            value = table.totalDaysOffText,
            accent = EmeraldOptimal,
            modifier = Modifier.weight(1f).fillMaxHeight()
          )
          TableKpiCell(
            label = "Free GH/Wknd",
            value = table.freeDaysText,
            accent = BadgePlGold,
            modifier = Modifier.weight(1f).fillMaxHeight()
          )
          TableKpiCell(
            label = "Credits Used",
            value = table.creditsUsedText,
            accent = BadgeColCyan,
            modifier = Modifier.weight(1f).fillMaxHeight()
          )
          TableKpiCell(
            label = "Efficiency",
            value = table.efficiencyRoiText,
            accent = BadgeClGreen,
            modifier = Modifier.weight(1f).fillMaxHeight()
          )
        }

        // 3. View Mode Toggle: Visual Grid Table vs. WhatsApp Monospace Table
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "Window: ${table.windowRangeText}",
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = neu.primaryAccent
          )
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(false to "Visual Table", true to "WhatsApp Text").forEach { (isMono, label) ->
              val active = showMonospacePreview == isMono
              Box(
                modifier = Modifier
                  .then(
                    if (active) {
                      Modifier.neumorphicInset(
                        shape = IosSharpBadgeShape,
                        depth = 1.6.dp,
                        blurRadius = 3.dp,
                        accentTint = neu.primaryAccent,
                        accentTintAlpha = 0.14f,
                        borderColor = neu.primaryAccent.copy(alpha = 0.42f),
                        neu = neu
                      )
                    } else {
                      Modifier.neumorphicExtruded(
                        shape = IosSharpBadgeShape,
                        elevation = 1.5.dp,
                        blurRadius = 3.dp,
                        neu = neu
                      )
                    }
                  )
                  .clickable { showMonospacePreview = isMono }
                  .padding(horizontal = 8.dp, vertical = 4.dp)
              ) {
                Text(
                  text = label,
                  fontSize = 9.5.sp,
                  fontWeight = FontWeight.Bold,
                  color = if (active) neu.primaryAccent else neu.textSecondary
                )
              }
            }
          }
        }

        // 4. Structured Table Well
        if (!showMonospacePreview) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .neumorphicInset(
                shape = IosSharpWellShape,
                depth = 2.5.dp,
                blurRadius = 5.dp,
                neu = neu
              )
              .padding(10.dp)
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              // Table Header Row
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(IosSharpMicroShape)
                  .background(neu.primaryAccent.copy(alpha = 0.14f))
                  .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = "#",
                  fontFamily = JetBrainsMonoFontFamily,
                  fontSize = 9.5.sp,
                  fontWeight = FontWeight.ExtraBold,
                  color = neu.primaryAccent,
                  modifier = Modifier.width(22.dp)
                )
                Text(
                  text = "DATE (DAY)",
                  fontFamily = JetBrainsMonoFontFamily,
                  fontSize = 9.5.sp,
                  fontWeight = FontWeight.ExtraBold,
                  color = neu.primaryAccent,
                  modifier = Modifier.width(92.dp)
                )
                Text(
                  text = "TAG / DEBIT",
                  fontFamily = JetBrainsMonoFontFamily,
                  fontSize = 9.5.sp,
                  fontWeight = FontWeight.ExtraBold,
                  color = neu.primaryAccent,
                  modifier = Modifier.width(86.dp)
                )
                Text(
                  text = "PARTICULARS",
                  fontFamily = JetBrainsMonoFontFamily,
                  fontSize = 9.5.sp,
                  fontWeight = FontWeight.ExtraBold,
                  color = neu.primaryAccent,
                  modifier = Modifier.weight(1f)
                )
              }

              // Table Data Rows
              table.rows.forEach { row ->
                val rowAccent = when {
                  row.statusTag.contains("GH") -> BadgePlGold
                  row.statusTag.contains("WEEKEND") -> EmeraldOptimal
                  row.statusTag.contains("COL") -> BadgeColCyan
                  row.statusTag.contains("RH") -> Color(0xFF0D9488)
                  else -> BadgeClGreen
                }
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(IosSharpMicroShape)
                    .background(rowAccent.copy(alpha = 0.06f))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Text(
                    text = String.format(Locale.US, "%02d", row.index),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = neu.textSecondary,
                    modifier = Modifier.width(22.dp)
                  )
                  Text(
                    text = "${row.dateShort} (${row.dayShort})",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = neu.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.width(92.dp)
                  )
                  Box(
                    modifier = Modifier
                      .width(86.dp)
                      .padding(end = 6.dp)
                      .clip(IosSharpMicroShape)
                      .background(rowAccent.copy(alpha = 0.16f))
                      .padding(horizontal = 5.dp, vertical = 2.dp)
                  ) {
                    Text(
                      text = "${row.statusTag} • ${row.creditCost}",
                      fontFamily = JetBrainsMonoFontFamily,
                      fontSize = 8.5.sp,
                      fontWeight = FontWeight.ExtraBold,
                      color = rowAccent,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                  }
                  Text(
                    text = row.particulars,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = neu.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                  )
                }
              }
            }
          }
        } else {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 160.dp, max = 280.dp)
              .neumorphicInset(
                shape = IosSharpWellShape,
                depth = 2.5.dp,
                blurRadius = 5.dp,
                neu = neu
              )
              .horizontalScroll(rememberScrollState())
              .padding(12.dp)
          ) {
            Text(
              text = whatsAppTableText,
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 10.sp,
              lineHeight = 14.5.sp,
              color = neu.textPrimary
            )
          }
        }

        // 5. Dual 1-Tap Action Row: Share Table to WhatsApp + Export & Share as PDF Table + Copy
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Button(
            onClick = {
              CalendarAndHandoverBridge.shareClinicalHandover(
                context = context,
                message = whatsAppTableText,
                preferWhatsApp = true
              ).onFailure {
                onShowFeedback("Could not open share sheet.")
              }
            },
            shape = IosSharpButtonShape,
            colors = ButtonDefaults.buttonColors(
              containerColor = actions.shareHandover,
              contentColor = Color.White
            ),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 11.dp),
            modifier = Modifier
              .weight(1.1f)
              .testTag("dialog_share_table_whatsapp_btn")
          ) {
            Icon(
              imageVector = Icons.Default.Share,
              contentDescription = null,
              modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Share to WhatsApp",
              fontSize = 11.sp,
              fontWeight = FontWeight.ExtraBold,
              maxLines = 1,
              softWrap = false
            )
          }

          Button(
            onClick = {
              OptimizerTableShareEngine.exportAndShareTablePdf(
                context = context,
                table = table
              ).onSuccess {
                onShowFeedback("Generated A4 Schedule Table PDF!")
              }.onFailure { err ->
                onShowFeedback("PDF export failed: ${err.localizedMessage}")
              }
            },
            shape = IosSharpButtonShape,
            colors = ButtonDefaults.buttonColors(
              containerColor = actions.exportDocs,
              contentColor = Color.White
            ),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 11.dp),
            modifier = Modifier
              .weight(1.1f)
              .testTag("dialog_share_table_pdf_btn")
          ) {
            Icon(
              imageVector = Icons.Default.PictureAsPdf,
              contentDescription = null,
              modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Share as PDF Table",
              fontSize = 11.sp,
              fontWeight = FontWeight.ExtraBold,
              maxLines = 1,
              softWrap = false
            )
          }

          Box(
            modifier = Modifier
              .size(42.dp)
              .neumorphicExtruded(
                shape = IosSharpButtonShape,
                elevation = 2.5.dp,
                blurRadius = 5.dp,
                neu = neu
              ),
            contentAlignment = Alignment.Center
          ) {
            IconButton(
              onClick = {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText(table.cardTitle, whatsAppTableText))
                Toast.makeText(
                  context,
                  "Copied formatted schedule table to clipboard!",
                  Toast.LENGTH_SHORT
                ).show()
                onShowFeedback("Copied formatted schedule table!")
              },
              modifier = Modifier.testTag("dialog_copy_table_btn")
            ) {
              Icon(
                imageVector = Icons.Default.ContentCopy,
                contentDescription = "Copy Table",
                tint = neu.primaryAccent,
                modifier = Modifier.size(18.dp)
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun TableKpiCell(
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
      .padding(horizontal = 6.dp, vertical = 7.dp),
    contentAlignment = Alignment.Center
  ) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Text(
        text = label,
        fontSize = 9.sp,
        fontWeight = FontWeight.Bold,
        color = neu.textSecondary,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis
      )
      Text(
        text = value,
        fontFamily = JetBrainsMonoFontFamily,
        fontSize = 11.sp,
        fontWeight = FontWeight.ExtraBold,
        color = accent,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

