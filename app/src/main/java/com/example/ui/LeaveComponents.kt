package com.example.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.HighlightStatus
import com.example.data.LeaveCategory
import com.example.data.LeaveRecord
import com.example.domain.ColExpiryRadarEngine
import com.example.domain.HalfDaySession
import com.example.domain.LedgerEnrichmentStore
import com.example.domain.RecordAttachmentMeta
import com.example.domain.SmartRangeSplicerEngine
import com.example.domain.SrReconciliationState
import com.example.ui.theme.ActionButtonRole
import com.example.ui.theme.BadgeAdoptionPurple
import com.example.ui.theme.BadgeClGreen
import com.example.ui.theme.BadgeColCyan
import com.example.ui.theme.BadgeElNeutral
import com.example.ui.theme.BadgeGhLime
import com.example.ui.theme.BadgeInLieuLavender
import com.example.ui.theme.BadgeMaternityRose
import com.example.ui.theme.BadgeMlOrange
import com.example.ui.theme.BadgeOnDutyBlue
import com.example.ui.theme.BadgePaternityIndigo
import com.example.ui.theme.BadgePlGold
import com.example.ui.theme.BadgeRhSlate
import com.example.ui.theme.BadgeSclTeal
import com.example.ui.theme.BadgeUelPaBronze
import com.example.ui.theme.BadgeWeekOffTeal
import com.example.ui.theme.EmeraldOptimal
import com.example.ui.theme.IosSharpBadgeShape
import com.example.ui.theme.IosSharpButtonShape
import com.example.ui.theme.IosSharpCardShape
import com.example.ui.theme.IosSharpMicroShape
import com.example.ui.theme.IosSharpWellShape
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalFunctionalActionColors
import com.example.ui.theme.StatusAlertRed
import com.example.ui.theme.StatusPendingOrange
import com.example.ui.theme.StatusVerifiedGreen

fun LeaveCategory.accentColor(): Color = when (this) {
  LeaveCategory.CL -> BadgeClGreen
  LeaveCategory.COL -> BadgeColCyan
  LeaveCategory.IN_LIEU -> BadgeInLieuLavender
  LeaveCategory.PL -> BadgePlGold
  LeaveCategory.GH_WORKED -> BadgeGhLime
  LeaveCategory.ML -> BadgeMlOrange
  LeaveCategory.RH -> BadgeRhSlate
  LeaveCategory.EL -> BadgeElNeutral
  LeaveCategory.ON_DUTY -> BadgeOnDutyBlue
  LeaveCategory.WEEK_OFF -> BadgeWeekOffTeal
  LeaveCategory.MATERNITY -> BadgeMaternityRose
  LeaveCategory.PATERNITY -> BadgePaternityIndigo
  LeaveCategory.ADOPTION -> BadgeAdoptionPurple
  LeaveCategory.SCL -> BadgeSclTeal
  LeaveCategory.UEL_PA -> BadgeUelPaBronze
}

/**
 * Zero-permission native Android Calendar export helper.
 * Opens Google Calendar / default Calendar app pre-filled with an all-day event.
 */
fun launchNativePhoneCalendarEvent(
  context: Context,
  title: String,
  dateIso: String,
  description: String
) {
  val parsed = runCatching { java.time.LocalDate.parse(dateIso) }.getOrNull() ?: java.time.LocalDate.now()
  val zone = java.time.ZoneId.systemDefault()
  val beginMillis = parsed.atStartOfDay(zone).toInstant().toEpochMilli()
  val endMillis = parsed.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
  val intent = Intent(Intent.ACTION_INSERT).apply {
    data = CalendarContract.Events.CONTENT_URI
    putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, true)
    putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, beginMillis)
    putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMillis)
    putExtra(CalendarContract.Events.TITLE, title)
    putExtra(CalendarContract.Events.DESCRIPTION, description)
  }
  runCatching { context.startActivity(intent) }
}

@Composable
fun IosSegmentedYearSelector(
  years: List<Long>,
  selectedYear: Long,
  onSelectYear: (Long) -> Unit,
  modifier: Modifier = Modifier
) {
  if (years.isEmpty()) return
  val neu = com.example.ui.theme.LocalNeumorphicColors.current
  val haptics = LocalHapticFeedback.current
  val stadiumShape = RoundedCornerShape(50)
  val selectedIdx = years.indexOf(selectedYear).coerceAtLeast(0)
  val trackPad = 5.dp
  val slotGap = 5.dp

  Box(
    modifier = modifier
      .fillMaxWidth()
      .neumorphicInset(
        shape = stadiumShape,
        depth = 4.dp,
        blurRadius = 8.dp,
        neu = neu
      )
      .padding(trackPad)
  ) {
    BoxWithConstraints(
      modifier = Modifier
        .fillMaxWidth()
        .height(36.dp)
    ) {
      val count = years.size
      val totalGap = slotGap * (count - 1).coerceAtLeast(0)
      val slotWidth = ((maxWidth - totalGap) / count).coerceAtLeast(0.dp)
      val targetThumbOffset = (slotWidth + slotGap) * selectedIdx
      val animatedThumbOffset by animateDpAsState(
        targetValue = targetThumbOffset,
        animationSpec = spring(
          dampingRatio = 0.78f,
          stiffness = 380f
        ),
        label = "year_slider_thumb_offset"
      )

      // Physical 3D extruded stadium thumb gliding seamlessly inside the carved trough
      Box(
        modifier = Modifier
          .offset(x = animatedThumbOffset)
          .width(slotWidth)
          .height(36.dp)
          .neumorphicExtruded(
            shape = stadiumShape,
            elevation = 3.6.dp,
            blurRadius = 7.dp,
            surfaceColor = neu.surfaceRaised,
            accentTint = neu.primaryAccent,
            accentTintAlpha = 0.06f,
            borderAlpha = 0.52f,
            neu = neu
          )
      )

      // Interactive year slots layered cleanly over the gliding 3D thumb
      Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(slotGap),
        verticalAlignment = Alignment.CenterVertically
      ) {
        years.forEach { year ->
          val isSelected = year == selectedYear
          val interactionSource = remember { MutableInteractionSource() }
          val textColor by animateColorAsState(
            targetValue = if (isSelected) neu.primaryAccent else neu.textSecondary,
            animationSpec = spring(),
            label = "year_label_color_$year"
          )
          Box(
            modifier = Modifier
              .weight(1f)
              .height(36.dp)
              .clip(stadiumShape)
              .clickable(
                interactionSource = interactionSource,
                indication = null
              ) {
                if (!isSelected) {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onSelectYear(year)
                }
              }
              .testTag("year_segment_$year"),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = year.toString(),
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 13.sp,
              lineHeight = 16.sp,
              letterSpacing = (-0.2).sp,
              fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
              color = textColor,
              style = MaterialTheme.typography.labelMedium,
              maxLines = 1,
              softWrap = false
            )
          }
        }
      }
    }
  }
}

@Composable
fun SquircleCreditCard(
  title: String,
  code: String,
  mainStat: String,
  subStat: String,
  accent: Color,
  modifier: Modifier = Modifier,
  progressFraction: Float? = null,
  onClick: (() -> Unit)? = null
) {
  val neu = com.example.ui.theme.LocalNeumorphicColors.current
  val computedProgress: Float? = progressFraction ?: remember(mainStat) {
    val parts = if (mainStat.contains("/")) mainStat.split("/") else emptyList()
    if (parts.size == 2) {
      val num = parts[0].trim().filter { it.isDigit() || it == '.' }.toFloatOrNull()
      val den = parts[1].trim().takeWhile { it.isDigit() || it == '.' }.toFloatOrNull()
      if (num != null && den != null && den > 0f) (num / den).coerceIn(0f, 1f) else null
    } else {
      null
    }
  }

  Box(
    modifier = modifier
      .neumorphicExtruded(
        shape = IosSharpCardShape,
        elevation = 5.dp,
        blurRadius = 10.dp,
        accentTint = accent,
        accentTintAlpha = 0.045f,
        borderAlpha = 0.34f,
        neu = neu
      )
      .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(14.dp),
      verticalArrangement = Arrangement.SpaceBetween
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                accentTint = accent,
                accentTintAlpha = 0.14f,
                borderColor = accent.copy(alpha = 0.28f),
                neu = neu
              )
          ) {
            Text(
              text = code,
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 10.sp,
              fontWeight = FontWeight.ExtraBold,
              color = accent,
              lineHeight = 12.sp,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
            )
          }
          if (computedProgress != null) {
            MiniCircularQuotaRing(
              remainingFraction = (1f - computedProgress).coerceIn(0f, 1f),
              accentColor = accent,
              trackColor = neu.darkShadow.copy(alpha = 0.35f),
              size = 26.dp,
              strokeWidth = 3.dp
            )
          } else {
            Box(
              modifier = Modifier
                .size(22.dp)
                .neumorphicInset(
                  shape = IosSharpMicroShape,
                  depth = 1.5.dp,
                  blurRadius = 3.dp,
                  accentTint = accent,
                  accentTintAlpha = 0.12f,
                  neu = neu
                ),
              contentAlignment = Alignment.Center
            ) {
              Box(
                modifier = Modifier
                  .size(7.dp)
                  .clip(IosSharpMicroShape)
                  .background(accent)
              )
            }
          }
        }

        Text(
          text = mainStat,
          fontFamily = JetBrainsMonoFontFamily,
          fontWeight = FontWeight.ExtraBold,
          fontSize = 20.sp,
          lineHeight = 24.sp,
          letterSpacing = (-0.4).sp,
          color = neu.textPrimary,
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Ellipsis
        )

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.ExtraBold,
            lineHeight = 15.sp,
            color = neu.textPrimary,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
          )
          Text(
            text = subStat,
            style = MaterialTheme.typography.bodyMedium,
            color = neu.textSecondary,
            fontSize = 10.5.sp,
            lineHeight = 13.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
          )
        }
      }

      if (computedProgress != null) {
        Column(modifier = Modifier.padding(top = 8.dp)) {
          NeumorphicLinearProgress(
            progress = computedProgress,
            accentColor = accent,
            height = 7.dp
          )
        }
      }
    }
  }
}

@Composable
fun LeaveRecordSquircleRow(
  record: LeaveRecord,
  onDelete: (String) -> Unit,
  meta: RecordAttachmentMeta? = null,
  onToggleSrState: ((RecordAttachmentMeta) -> Unit)? = null,
  onOpenCertificateVault: ((LeaveRecord, RecordAttachmentMeta) -> Unit)? = null,
  onEditRecord: ((LeaveRecord) -> Unit)? = null,
  workflow: com.example.data.LeaveWorkflowMeta? = null,
  onOpenPaperworkSheet: ((LeaveRecord) -> Unit)? = null
) {
  val context = LocalContext.current
  val neu = com.example.ui.theme.LocalNeumorphicColors.current
  val cat = record.category
  val accent = cat.accentColor()
  val status = record.statusEnum
  val session = remember(record.notes, record.isHalfDay) {
    HalfDaySession.fromNotesOrFlag(record.notes, record.isHalfDay)
  }
  val resolvedMeta = meta ?: remember(record) {
    LedgerEnrichmentStore.getMetaForRecord(record, LedgerEnrichmentStore.readAllMeta(context))
  }
  val srAccent = when (resolvedMeta.srState) {
    SrReconciliationState.SR_VERIFIED -> StatusVerifiedGreen
    SrReconciliationState.SUBMITTED_OFFICE -> BadgeColCyan
    SrReconciliationState.PENDING_SUBMISSION -> StatusPendingOrange
  }

  val rowGlassAccent = when (status) {
    HighlightStatus.ALERT_RED -> StatusAlertRed
    HighlightStatus.VERIFIED_GREEN -> StatusVerifiedGreen
    HighlightStatus.PENDING_ORANGE -> StatusPendingOrange
    HighlightStatus.NORMAL -> accent
  }

  val friendlyDate = remember(record.dateIso) {
    ClinicalDateFormatter.formatFriendlyDate(record.dateIso)
  }
  val dowTag = remember(record.dateIso) {
    ClinicalDateFormatter.dayOfWeekShort(record.dateIso)
  }

  val ledgerCardShape = RoundedCornerShape(20.dp)
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .neumorphicExtruded(
        shape = ledgerCardShape,
        elevation = 5.dp,
        blurRadius = 10.dp,
        accentTint = rowGlassAccent,
        accentTintAlpha = if (status != HighlightStatus.NORMAL) 0.045f else 0.025f,
        borderAlpha = if (status != HighlightStatus.NORMAL) 0.42f else 0.30f,
        neu = neu
      )
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      // =========================================================================
      // TIER 1: Flush-Left Category + Date Header & Full-Width Clinical Details
      // =========================================================================
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        // Row 1: Compact Category Pill + Date/Day (Left) | Soft-Tinted Status Pill (Flush-Right)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(
            modifier = Modifier
              .weight(1f)
              .padding(end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(accent)
                .padding(horizontal = 8.dp, vertical = 4.dp),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = cat.shortLabel,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 10.sp,
                lineHeight = 12.sp,
                color = Color.White,
                maxLines = 1,
                softWrap = false
              )
            }

            Text(
              text = if (dowTag != null) "$friendlyDate • $dowTag" else friendlyDate,
              fontFamily = JetBrainsMonoFontFamily,
              fontWeight = FontWeight.ExtraBold,
              fontSize = 14.sp,
              lineHeight = 17.sp,
              letterSpacing = (-0.3).sp,
              color = neu.textPrimary,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis
            )

            if (record.isHalfDay || session != HalfDaySession.FULL_DAY) {
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(6.dp))
                  .background(accent.copy(alpha = 0.14f))
                  .border(0.75.dp, accent.copy(alpha = 0.30f), RoundedCornerShape(6.dp))
              ) {
                Text(
                  text = session.badgeLabel,
                  fontFamily = JetBrainsMonoFontFamily,
                  fontSize = 8.5.sp,
                  lineHeight = 10.sp,
                  fontWeight = FontWeight.ExtraBold,
                  color = accent,
                  maxLines = 1,
                  softWrap = false,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.5.dp)
                )
              }
            }
          }

          // Flush-Right Soft-Tinted Status / Credit Pill (Consistent with Optimizer & Audit cards)
          val (badgeColor, badgeIcon, badgeLabel) = when (status) {
            HighlightStatus.ALERT_RED -> Triple(StatusAlertRed, Icons.Default.ErrorOutline, status.label)
            HighlightStatus.VERIFIED_GREEN -> Triple(StatusVerifiedGreen, Icons.Default.CheckCircle, status.label)
            HighlightStatus.PENDING_ORANGE -> Triple(StatusPendingOrange, Icons.Default.Schedule, status.label)
            HighlightStatus.NORMAL -> Triple(
              accent,
              Icons.Default.CheckCircle,
              if (record.isHalfDay) "0.5d Logged" else "1.0d Logged"
            )
          }
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(9.dp))
              .background(badgeColor.copy(alpha = if (neu.isDark) 0.18f else 0.12f))
              .border(0.75.dp, badgeColor.copy(alpha = 0.28f), RoundedCornerShape(9.dp))
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
              Icon(
                imageVector = badgeIcon,
                contentDescription = null,
                tint = badgeColor,
                modifier = Modifier.size(11.dp)
              )
              Text(
                text = badgeLabel,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 9.5.sp,
                lineHeight = 11.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = badgeColor,
                maxLines = 1,
                softWrap = false
              )
            }
          }
        }

        // Row 2: Full-Width Clinical Note / Category Description (Zero Dead Left Gutter)
        Text(
          text = if (record.notes.isNotBlank()) record.notes else cat.fullTitle,
          style = MaterialTheme.typography.bodyMedium,
          fontSize = 12.5.sp,
          lineHeight = 17.sp,
          fontWeight = FontWeight.Medium,
          color = neu.textSecondary,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.fillMaxWidth()
        )

        // Row 3: Full-Width Sculpted Paired Duty / Leave Bar (Zero truncation)
        if (record.pairedDateIso.isNotBlank()) {
          val friendlyPaired = remember(record.pairedDateIso) {
            ClinicalDateFormatter.formatFriendlyWithDay(record.pairedDateIso)
          }
          val pairedAccent = if (neu.isDark) Color(0xFF22D3EE) else BadgeColCyan
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .neumorphicInset(
                shape = RoundedCornerShape(10.dp),
                depth = 1.5.dp,
                blurRadius = 3.dp,
                accentTint = pairedAccent,
                accentTintAlpha = 0.07f,
                borderColor = pairedAccent.copy(alpha = 0.26f),
                neu = neu
              )
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 5.5.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
              ) {
                Icon(
                  imageVector = Icons.Default.Link,
                  contentDescription = null,
                  tint = pairedAccent,
                  modifier = Modifier.size(13.dp)
                )
                Text(
                  text = "Paired: $friendlyPaired",
                  fontFamily = JetBrainsMonoFontFamily,
                  color = pairedAccent,
                  fontSize = 10.5.sp,
                  lineHeight = 13.sp,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  softWrap = false,
                  overflow = TextOverflow.Ellipsis
                )
              }
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = record.pairedDateIso,
                fontFamily = JetBrainsMonoFontFamily,
                color = neu.textSecondary,
                fontSize = 9.5.sp,
                lineHeight = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false
              )
            }
          }
        }
      }

      // =========================================================================
      // TIER 2: Symmetrical 50/50 Governance & Paperwork Stage Strip (Uniform 34.dp Height)
      // =========================================================================
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Box(
          modifier = Modifier
            .weight(1f)
            .height(34.dp)
            .neumorphicInset(
              shape = IosSharpBadgeShape,
              depth = 1.8.dp,
              blurRadius = 3.5.dp,
              accentTint = srAccent,
              accentTintAlpha = 0.08f,
              borderColor = srAccent.copy(alpha = 0.34f),
              neu = neu
            )
            .clickable {
              if (onToggleSrState != null) {
                onToggleSrState(resolvedMeta.copy(srState = resolvedMeta.srState.nextToggleState()))
              } else if (onOpenCertificateVault != null) {
                onOpenCertificateVault(record, resolvedMeta)
              }
            }
            .padding(horizontal = 10.dp)
            .testTag("sr_toggle_${record.id}"),
          contentAlignment = Alignment.Center
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
          ) {
            Icon(
              imageVector = Icons.Default.Verified,
              contentDescription = null,
              tint = srAccent,
              modifier = Modifier.size(12.dp)
            )
            Text(
              text = resolvedMeta.srState.shortBadge,
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 9.5.sp,
              lineHeight = 12.sp,
              fontWeight = FontWeight.ExtraBold,
              color = srAccent,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis
            )
          }
        }

        if (onOpenPaperworkSheet != null) {
          LeaveStageChip(
            workflow = workflow,
            onClick = { onOpenPaperworkSheet(record) },
            modifier = Modifier.weight(1f)
          )
        }
      }

      // Optional Order Reference / Certificate Attachment Bar (Full-Width when present)
      if (resolvedMeta.orderRefNo.isNotBlank() || resolvedMeta.certificatePhotoUri.isNotBlank()) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(30.dp)
            .neumorphicInset(
              shape = IosSharpBadgeShape,
              depth = 1.5.dp,
              blurRadius = 3.dp,
              accentTint = BadgeOnDutyBlue,
              accentTintAlpha = 0.08f,
              borderColor = BadgeOnDutyBlue.copy(alpha = 0.32f),
              neu = neu
            )
            .clickable {
              onOpenCertificateVault?.invoke(record, resolvedMeta)
            }
            .padding(horizontal = 10.dp),
          contentAlignment = Alignment.CenterStart
        ) {
          Text(
            text = buildString {
              if (resolvedMeta.orderRefNo.isNotBlank()) append("ORDER REF: ${resolvedMeta.orderRefNo}")
              if (resolvedMeta.certificatePhotoUri.isNotBlank()) {
                if (isNotEmpty()) append("  •  ")
                append("CERTIFICATE PHOTO ATTACHED")
              }
            },
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 9.5.sp,
            lineHeight = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            color = BadgeOnDutyBlue,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
          )
        }
      }

      // =========================================================================
      // TIER 3: Full-Width Recessed Neumorphic Action Dock (Edit | SR Vault | Delete)
      // =========================================================================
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
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          if (onEditRecord != null) {
            val editAccent = if (neu.isDark) Color(0xFF22D3EE) else BadgeColCyan
            Box(
              modifier = Modifier
                .weight(1f)
                .height(32.dp)
                .neumorphicExtruded(
                  shape = IosSharpButtonShape,
                  elevation = 2.dp,
                  blurRadius = 4.dp,
                  accentTint = editAccent,
                  accentTintAlpha = 0.06f,
                  borderAlpha = 0.36f,
                  neu = neu
                )
                .clickable { onEditRecord(record) }
                .testTag("edit_leave_${record.id}"),
              contentAlignment = Alignment.Center
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
              ) {
                Icon(
                  imageVector = Icons.Default.Edit,
                  contentDescription = "Edit Leave Entry In-Place",
                  tint = editAccent,
                  modifier = Modifier.size(13.dp)
                )
                Text(
                  text = "Edit Entry",
                  fontSize = 11.sp,
                  lineHeight = 13.sp,
                  fontWeight = FontWeight.ExtraBold,
                  color = editAccent,
                  maxLines = 1,
                  softWrap = false
                )
              }
            }
          }

          if (onOpenCertificateVault != null) {
            val hasVaultData = resolvedMeta.certificatePhotoUri.isNotBlank() || resolvedMeta.orderRefNo.isNotBlank()
            val vaultTint = if (hasVaultData) EmeraldOptimal else neu.textPrimary
            Box(
              modifier = Modifier
                .weight(1f)
                .height(32.dp)
                .neumorphicExtruded(
                  shape = IosSharpButtonShape,
                  elevation = 2.dp,
                  blurRadius = 4.dp,
                  accentTint = vaultTint,
                  accentTintAlpha = if (hasVaultData) 0.08f else 0.03f,
                  borderAlpha = 0.34f,
                  neu = neu
                )
                .clickable { onOpenCertificateVault(record, resolvedMeta) }
                .testTag("vault_btn_${record.id}"),
              contentAlignment = Alignment.Center
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
              ) {
                Icon(
                  imageVector = Icons.Default.Description,
                  contentDescription = "Certificate Vault & SR Status",
                  tint = if (hasVaultData) EmeraldOptimal else neu.primaryAccent,
                  modifier = Modifier.size(13.dp)
                )
                Text(
                  text = "SR Vault",
                  fontSize = 11.sp,
                  lineHeight = 13.sp,
                  fontWeight = FontWeight.ExtraBold,
                  color = vaultTint,
                  maxLines = 1,
                  softWrap = false
                )
              }
            }
          }

          Box(
            modifier = Modifier
              .width(38.dp)
              .height(32.dp)
              .neumorphicExtruded(
                shape = IosSharpButtonShape,
                elevation = 2.dp,
                blurRadius = 4.dp,
                accentTint = neu.primaryAccent,
                accentTintAlpha = 0.06f,
                borderAlpha = 0.32f,
                neu = neu
              )
              .clickable {
                launchNativePhoneCalendarEvent(
                  context = context,
                  title = "${cat.shortLabel} — ${if (record.notes.isNotBlank()) record.notes else cat.fullTitle}",
                  dateIso = record.dateIso,
                  description = buildString {
                    appendLine("TN MedLeave Pro • ${cat.fullTitle}")
                    if (record.isHalfDay) appendLine("Session: ${session.badgeLabel} (0.5 Day)")
                    if (record.pairedDateIso.isNotBlank()) appendLine("Paired Duty / Leave: ${record.pairedDateIso}")
                    if (record.notes.isNotBlank()) appendLine("Notes: ${record.notes}")
                  }.trim()
                )
              }
              .testTag("cal_export_${record.id}"),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Default.CalendarMonth,
              contentDescription = "Add to Phone Calendar",
              tint = neu.primaryAccent,
              modifier = Modifier.size(14.dp)
            )
          }

          Box(
            modifier = Modifier
              .width(38.dp)
              .height(32.dp)
              .neumorphicExtruded(
                shape = IosSharpButtonShape,
                elevation = 2.dp,
                blurRadius = 4.dp,
                accentTint = StatusAlertRed,
                accentTintAlpha = 0.07f,
                borderAlpha = 0.34f,
                neu = neu
              )
              .clickable { onDelete(record.id) }
              .testTag("delete_leave_${record.id}"),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Default.DeleteOutline,
              contentDescription = "Delete Leave Record",
              tint = StatusAlertRed,
              modifier = Modifier.size(15.dp)
            )
          }
        }
      }
    }
  }
}

@Composable
private fun LedgerCategoryInsetBadge(
  cat: LeaveCategory,
  accent: Color,
  dateIso: String = ""
) {
  val neu = com.example.ui.theme.LocalNeumorphicColors.current
  val badgeCode = when (cat) {
    LeaveCategory.GH_WORKED -> "GH DUTY"
    LeaveCategory.ON_DUTY -> "ON DUTY"
    LeaveCategory.IN_LIEU -> "IN-LIEU"
    LeaveCategory.WEEK_OFF -> "WK OFF"
    LeaveCategory.MATERNITY -> "MAT"
    LeaveCategory.PATERNITY -> "PAT"
    LeaveCategory.ADOPTION -> "ADOPT"
    LeaveCategory.SCL -> "SPL CL"
    LeaveCategory.UEL_PA -> "UEL-PA"
    else -> cat.shortLabel
  }

  val parsedCalendarTile: Triple<String, String, String>? = remember(dateIso) {
    val clean = dateIso.trim()
    if (clean.length == 10) {
      runCatching {
        val ld = java.time.LocalDate.parse(clean)
        val dayStr = String.format("%02d", ld.dayOfMonth)
        val monthStr = ld.month.getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.ENGLISH).uppercase()
        val yearShort = "'${(ld.year % 100).toString().padStart(2, '0')}"
        Triple(dayStr, monthStr, yearShort)
      }.getOrNull()
    } else {
      null
    }
  }

  Box(
    modifier = Modifier
      .width(64.dp)
      .defaultMinSize(minHeight = 64.dp)
      .neumorphicInset(
        shape = IosSharpButtonShape,
        depth = 2.5.dp,
        blurRadius = 5.dp,
        accentTint = accent,
        accentTintAlpha = 0.08f,
        borderColor = accent.copy(alpha = 0.34f),
        neu = neu
      ),
    contentAlignment = Alignment.TopCenter
  ) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      // Top Tier: Solid Jewel Category Header Cap
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .background(accent)
          .padding(horizontal = 4.dp, vertical = 3.5.dp),
        contentAlignment = Alignment.Center
      ) {
        Text(
          text = badgeCode,
          fontFamily = JetBrainsMonoFontFamily,
          fontWeight = FontWeight.ExtraBold,
          color = Color.White,
          fontSize = if (badgeCode.length >= 6) 8.5.sp else 9.5.sp,
          lineHeight = 11.sp,
          letterSpacing = 0.3.sp,
          textAlign = TextAlign.Center,
          maxLines = 1,
          softWrap = false
        )
      }

      // Bottom Tier: Precision Calendar Day Numeral & Month-Year Readout
      if (parsedCalendarTile != null) {
        val (dayNum, monthShort, yearShort) = parsedCalendarTile
        Column(
          modifier = Modifier.padding(top = 5.dp, bottom = 5.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
          Text(
            text = dayNum,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.ExtraBold,
            color = neu.textPrimary,
            fontSize = 18.sp,
            lineHeight = 20.sp,
            letterSpacing = (-0.5).sp,
            maxLines = 1,
            softWrap = false
          )
          Text(
            text = "$monthShort $yearShort",
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.ExtraBold,
            color = accent,
            fontSize = 8.5.sp,
            lineHeight = 10.sp,
            letterSpacing = 0.3.sp,
            maxLines = 1,
            softWrap = false
          )
        }
      } else {
        Box(
          modifier = Modifier.padding(vertical = 12.dp),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = cat.code,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.ExtraBold,
            color = accent,
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false
          )
        }
      }
    }
  }
}

@Composable
fun AddLeaveRecordDialog(
  initialYear: Long,
  initialDateIso: String? = null,
  unusedGhRecords: List<LeaveRecord> = emptyList(),
  existingRecords: List<LeaveRecord> = emptyList(),
  onDismiss: () -> Unit,
  onConfirm: (leaveType: String, startDate: String, endDate: String, pairedDateIso: String, notes: String, status: String, isHalfDay: Boolean) -> Unit,
  onConfirmWorkingDaysOnly: ((leaveType: String, workingDateIsos: List<String>, pairedDateIso: String, notes: String, isHalfDay: Boolean) -> Unit)? = null
) {
  val context = LocalContext.current
  val haptics = LocalHapticFeedback.current
  val resolvedInitialDateIso = remember(initialYear, initialDateIso) {
    if (!initialDateIso.isNullOrBlank() && Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$").matches(initialDateIso)) {
      initialDateIso
    } else {
      val today = java.time.LocalDate.now()
      if (today.year.toLong() == initialYear) {
        today.toString()
      } else {
        val targetYm = java.time.YearMonth.of(initialYear.toInt(), today.monthValue)
        java.time.LocalDate.of(
          targetYm.year,
          targetYm.monthValue,
          today.dayOfMonth.coerceAtMost(targetYm.lengthOfMonth())
        ).toString()
      }
    }
  }
  var selectedCat by remember { mutableStateOf(LeaveCategory.CL) }
  var isRangeMode by remember { mutableStateOf(false) }
  var startDate by remember(resolvedInitialDateIso) { mutableStateOf(resolvedInitialDateIso) }
  var endDate by remember(resolvedInitialDateIso) { mutableStateOf(resolvedInitialDateIso) }
  var pairedDateIso by remember { mutableStateOf("") }
  var notes by remember { mutableStateOf("") }
  var selectedStatus by remember { mutableStateOf(com.example.data.LeaveStatus.APPROVED) }
  var selectedSession by remember { mutableStateOf(HalfDaySession.FULL_DAY) }
  var orderRefNo by remember { mutableStateOf("") }
  var certificatePhotoUri by remember { mutableStateOf("") }
  var autoSkipWeekendsAndGh by remember { mutableStateOf(true) }
  // TN Govt Medical Colleges follow a 6-day clinical week (Saturdays are working OPD days)
  var skipSaturdays by remember { mutableStateOf(false) }

  val effectiveEndDate = if (isRangeMode) endDate else startDate
  val isHalfDay = selectedSession != HalfDaySession.FULL_DAY
  val isMultiDayRange = isRangeMode && startDate != effectiveEndDate
  val rangeSplicePreview = remember(startDate, effectiveEndDate, isRangeMode, skipSaturdays) {
    if (isRangeMode && startDate != effectiveEndDate) {
      SmartRangeSplicerEngine.analyzeRangeForAutoSkip(
        startDateIso = startDate,
        endDateIso = effectiveEndDate,
        skipSaturdays = skipSaturdays
      )
    } else {
      null
    }
  }

  val fifoUnusedGhList = remember(unusedGhRecords) {
    ColExpiryRadarEngine.analyzeUnusedGhCredits(unusedGhRecords)
  }

  // Hyper-Intelligent Live Duplicate & Collision Radar (in scope for both Dialog Body & Confirm Button)
  val duplicateGuardEval = remember(
    selectedCat,
    startDate,
    effectiveEndDate,
    isRangeMode,
    pairedDateIso,
    notes,
    selectedSession,
    autoSkipWeekendsAndGh,
    skipSaturdays,
    existingRecords
  ) {
    val candidateDates = if (autoSkipWeekendsAndGh && isMultiDayRange && rangeSplicePreview != null) {
      rangeSplicePreview.workingDaysToDebit.map { it.dateIso }
    } else {
      runCatching {
        val s = java.time.LocalDate.parse(startDate)
        val e = java.time.LocalDate.parse(effectiveEndDate)
        buildList {
          var curr = s
          var safety = 0
          while (!curr.isAfter(e) && safety < 31) {
            add(curr.toString())
            curr = curr.plusDays(1)
            safety++
          }
        }
      }.getOrElse { listOf(startDate) }
    }
    val sessionTagPrefix = when (selectedSession) {
      HalfDaySession.FORENOON_FN -> "[FN] "
      HalfDaySession.AFTERNOON_AN -> "[AN] "
      HalfDaySession.FULL_DAY -> ""
    }
    com.example.domain.SmartDuplicateLeaveGuardEngine.evaluateProposedEntry(
      proposedCategory = selectedCat,
      candidateDatesIso = candidateDates,
      pairedDutyDateIso = pairedDateIso,
      proposedNotes = "$sessionTagPrefix$notes",
      isHalfDay = isHalfDay,
      existingRecords = existingRecords
    )
  }

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri: Uri? ->
    if (uri != null) {
      certificatePhotoUri = uri.toString()
    }
  }

  val neu = com.example.ui.theme.LocalNeumorphicColors.current
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = neu.baseBg,
    shape = IosSharpCardShape,
    title = {
      ExecutiveDialogHeader(
        icon = Icons.Default.Add,
        accent = selectedCat.accentColor(),
        title = "Log Leave / Hospital Duty",
        subtitle = "SINGLE OR RANGE • FN / AN • 7-LAYER GUARD"
      )
    },
    text = {
      Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.verticalScroll(rememberScrollState())
      ) {
        Text(
          text = "Select TN Leave / Duty Category:",
          style = MaterialTheme.typography.labelLarge,
          color = neu.textPrimary
        )
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(vertical = 4.dp),
          horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
          LeaveCategory.entries.forEach { cat ->
            val selected = cat == selectedCat
            val accent = cat.accentColor()
            Box(
              modifier = Modifier
                .then(
                  if (selected) {
                    Modifier.neumorphicExtruded(
                      shape = IosSharpButtonShape,
                      elevation = 3.dp,
                      blurRadius = 6.dp,
                      surfaceColor = accent,
                      neu = neu
                    )
                  } else {
                    Modifier.neumorphicInset(
                      shape = IosSharpButtonShape,
                      depth = 2.dp,
                      blurRadius = 4.dp,
                      accentTint = accent,
                      accentTintAlpha = 0.08f,
                      neu = neu
                    )
                  }
                )
                .clickable {
                  selectedCat = cat
                  if (cat != LeaveCategory.CL) {
                    selectedSession = HalfDaySession.FULL_DAY
                  }
                }
            ) {
              Text(
                text = cat.shortLabel,
                color = if (selected) Color.White else accent,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
              )
            }
          }
        }

        Text(
          text = selectedCat.tnRuleSummary,
          style = MaterialTheme.typography.bodyMedium,
          color = neu.textSecondary,
          fontSize = 11.sp
        )

        // Explicit Single Day vs Multi-Day Range Segmented Toggle
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .neumorphicInset(
              shape = RoundedCornerShape(14.dp),
              depth = 2.dp,
              blurRadius = 4.dp,
              neu = neu
            )
            .padding(4.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            listOf(false to "Single Day", true to "Multi-Day Range").forEach { (rangeOpt, label) ->
              val active = isRangeMode == rangeOpt
              Box(
                modifier = Modifier
                  .weight(1f)
                  .height(34.dp)
                  .then(
                    if (active) {
                      Modifier.neumorphicExtruded(
                        shape = RoundedCornerShape(10.dp),
                        elevation = 2.5.dp,
                        blurRadius = 5.dp,
                        surfaceColor = selectedCat.accentColor(),
                        neu = neu
                      )
                    } else {
                      Modifier.clip(RoundedCornerShape(10.dp))
                    }
                  )
                  .clickable {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    isRangeMode = rangeOpt
                    if (!rangeOpt) {
                      endDate = startDate
                    } else if (endDate <= startDate) {
                      endDate = runCatching {
                        java.time.LocalDate.parse(startDate).plusDays(2).toString()
                      }.getOrDefault(startDate)
                    }
                  }
                  .testTag(if (rangeOpt) "logger_mode_range" else "logger_mode_single"),
                contentAlignment = Alignment.Center
              ) {
                Text(
                  text = label,
                  fontFamily = JetBrainsMonoFontFamily,
                  fontSize = 10.5.sp,
                  fontWeight = FontWeight.ExtraBold,
                  color = if (active) Color.White else neu.textSecondary,
                  maxLines = 1,
                  softWrap = false
                )
              }
            }
          }
        }

        if (!isRangeMode) {
          DatePickerOutlinedField(
            value = startDate,
            onValueChange = {
              val trimmed = it.trim()
              startDate = trimmed
              endDate = trimmed
            },
            label = "Leave / Duty Date",
            modifier = Modifier
              .fillMaxWidth()
              .testTag("add_leave_date_input")
          )
        } else {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DatePickerOutlinedField(
              value = startDate,
              onValueChange = {
                startDate = it.trim()
                if (endDate < startDate) endDate = startDate
              },
              label = "Start Date",
              modifier = Modifier
                .weight(1f)
                .testTag("add_leave_date_input")
            )
            DatePickerOutlinedField(
              value = endDate,
              onValueChange = { endDate = it.trim() },
              label = "End Date",
              modifier = Modifier
                .weight(1f)
                .testTag("add_leave_end_date_input")
            )
          }

          // Quick Duration Preset Chips (+2d, +3d, +4d, +5d, +7d)
          val activeSpanDays = remember(startDate, endDate) {
            runCatching {
              java.time.temporal.ChronoUnit.DAYS.between(
                java.time.LocalDate.parse(startDate),
                java.time.LocalDate.parse(endDate)
              ).toInt() + 1
            }.getOrDefault(1)
          }
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "SPAN:",
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 9.5.sp,
              fontWeight = FontWeight.ExtraBold,
              color = neu.textSecondary
            )
            listOf(2, 3, 4, 5, 7).forEach { span ->
              val isActiveSpan = activeSpanDays == span
              val accent = selectedCat.accentColor()
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(8.dp))
                  .background(
                    if (isActiveSpan) accent.copy(alpha = 0.16f)
                    else neu.baseBg.copy(alpha = 0.72f)
                  )
                  .border(
                    width = 0.75.dp,
                    color = if (isActiveSpan) accent.copy(alpha = 0.55f) else neu.hairlineDivider,
                    shape = RoundedCornerShape(8.dp)
                  )
                  .clickable {
                    endDate = runCatching {
                      java.time.LocalDate.parse(startDate).plusDays((span - 1).toLong()).toString()
                    }.getOrDefault(startDate)
                  }
                  .padding(horizontal = 9.dp, vertical = 4.dp)
                  .testTag("range_preset_${span}d")
              ) {
                Text(
                  text = "${span}d",
                  fontFamily = JetBrainsMonoFontFamily,
                  fontSize = 10.sp,
                  fontWeight = FontWeight.ExtraBold,
                  color = if (isActiveSpan) accent else neu.textSecondary,
                  maxLines = 1,
                  softWrap = false
                )
              }
            }
          }
        }

        // Upgraded Smart Range Splicer with 6-Day Clinical Option & Live Visual Date-Slice Pill Strip
        if (isMultiDayRange && rangeSplicePreview != null) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .neumorphicInset(
                shape = RoundedCornerShape(14.dp),
                depth = 2.5.dp,
                blurRadius = 5.dp,
                accentTint = EmeraldOptimal,
                accentTintAlpha = 0.08f,
                borderColor = EmeraldOptimal.copy(alpha = 0.35f),
                neu = neu
              )
          ) {
            Column(
              modifier = Modifier.padding(11.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable { autoSkipWeekendsAndGh = !autoSkipWeekendsAndGh }
              ) {
                NeumorphicCheckbox(
                  checked = autoSkipWeekendsAndGh,
                  onCheckedChange = { autoSkipWeekendsAndGh = it },
                  accentColor = EmeraldOptimal
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = if (skipSaturdays) {
                      "Auto-Skip Sat, Sun & TN Public Holidays"
                    } else {
                      "Auto-Skip Sundays & TN Public Holidays"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = EmeraldOptimal
                  )
                  Text(
                    text = if (autoSkipWeekendsAndGh) {
                      "Debits ${rangeSplicePreview.workingDaysToDebit.size}d • Skips ${rangeSplicePreview.skippedWeekendOrGhDays.size} non-working day(s)"
                    } else {
                      "Logging all ${rangeSplicePreview.totalCalendarDays} calendar days (no auto-skip)"
                    },
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 9.5.sp,
                    color = neu.textSecondary
                  )
                }

                // Compact 6-Day vs 5-Day Saturday Toggle Chip
                if (autoSkipWeekendsAndGh) {
                  Box(
                    modifier = Modifier
                      .clip(RoundedCornerShape(8.dp))
                      .background(
                        if (skipSaturdays) BadgeColCyan.copy(alpha = 0.16f)
                        else neu.baseBg.copy(alpha = 0.7f)
                      )
                      .border(
                        0.75.dp,
                        if (skipSaturdays) BadgeColCyan.copy(alpha = 0.45f) else neu.hairlineDivider,
                        RoundedCornerShape(8.dp)
                      )
                      .clickable { skipSaturdays = !skipSaturdays }
                      .padding(horizontal = 7.dp, vertical = 4.dp)
                      .testTag("toggle_skip_saturdays")
                  ) {
                    Text(
                      text = if (skipSaturdays) "Skip Sat ✓" else "6-Day Wk",
                      fontFamily = JetBrainsMonoFontFamily,
                      fontSize = 8.5.sp,
                      fontWeight = FontWeight.ExtraBold,
                      color = if (skipSaturdays) BadgeColCyan else neu.textSecondary,
                      maxLines = 1,
                      softWrap = false
                    )
                  }
                }
              }

              // Live Horizontal Visual Pill Strip Showing Debited vs Skipped Days
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                val catAccent = selectedCat.accentColor()
                rangeSplicePreview.allSlices.forEach { slice ->
                  val willSkip = autoSkipWeekendsAndGh && !slice.willDebitLeaveCredit
                  val shortDayDate = runCatching {
                    val d = java.time.LocalDate.parse(slice.dateIso)
                    "${d.dayOfMonth} ${d.month.name.take(3)}"
                  }.getOrDefault(slice.dateIso.takeLast(5))
                  val pillTag = when {
                    willSkip && slice.isPublicHoliday -> "GH"
                    willSkip -> slice.dayShort.take(3)
                    else -> selectedCat.shortLabel
                  }
                  val pillAccent = when {
                    willSkip && slice.isPublicHoliday -> BadgeGhLime
                    willSkip -> neu.textSecondary
                    else -> catAccent
                  }
                  Column(
                    modifier = Modifier
                      .clip(RoundedCornerShape(9.dp))
                      .background(
                        if (willSkip) neu.baseBg.copy(alpha = 0.72f)
                        else catAccent.copy(alpha = 0.14f)
                      )
                      .border(
                        0.75.dp,
                        if (willSkip) neu.hairlineDivider else catAccent.copy(alpha = 0.40f),
                        RoundedCornerShape(9.dp)
                      )
                      .padding(horizontal = 8.dp, vertical = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                  ) {
                    Text(
                      text = shortDayDate,
                      fontFamily = JetBrainsMonoFontFamily,
                      fontSize = 9.sp,
                      fontWeight = FontWeight.Bold,
                      color = if (willSkip) neu.textSecondary else neu.textPrimary,
                      maxLines = 1,
                      softWrap = false
                    )
                    Text(
                      text = if (willSkip) "SKIP $pillTag" else pillTag,
                      fontFamily = JetBrainsMonoFontFamily,
                      fontSize = 8.sp,
                      fontWeight = FontWeight.ExtraBold,
                      color = pillAccent,
                      maxLines = 1,
                      softWrap = false
                    )
                  }
                }
              }
            }
          }
        }

        // Upgrade #4: Explicit Full-Day (1.0) | Forenoon FN (0.5) | Afternoon AN (0.5) Session Selector
        if (selectedCat == LeaveCategory.CL) {
          Text(
            text = "Casual Leave Session (Full Day vs Forenoon FN / Afternoon AN):",
            style = MaterialTheme.typography.labelMedium,
            color = neu.textPrimary,
            fontWeight = FontWeight.Bold
          )
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            HalfDaySession.entries.forEach { sess ->
              val isSel = selectedSession == sess
              Box(
                modifier = Modifier
                  .weight(1f)
                  .then(
                    if (isSel) {
                      Modifier.neumorphicExtruded(
                        shape = IosSharpBadgeShape,
                        elevation = 2.5.dp,
                        blurRadius = 5.dp,
                        accentTint = BadgeClGreen,
                        accentTintAlpha = 0.16f,
                        borderAlpha = 0.50f,
                        neu = neu
                      )
                    } else {
                      Modifier.neumorphicInset(
                        shape = IosSharpBadgeShape,
                        depth = 2.dp,
                        blurRadius = 4.dp,
                        neu = neu
                      )
                    }
                  )
                  .clickable { selectedSession = sess }
                  .testTag("session_chip_${sess.code}")
              ) {
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 36.dp)
                    .padding(horizontal = 5.dp, vertical = 8.dp),
                  contentAlignment = Alignment.Center
                ) {
                  Text(
                    text = sess.badgeLabel,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 9.5.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isSel) BadgeClGreen else neu.textSecondary,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                  )
                }
              }
            }
          }
        }

        // Upgrade #2: FIFO Auto-Select Oldest Unused GH Credit when logging COL
        if (selectedCat in listOf(LeaveCategory.COL, LeaveCategory.IN_LIEU, LeaveCategory.PL, LeaveCategory.GH_WORKED)) {
          val cyanAccent = if (neu.isDark) Color(0xFF22D3EE) else BadgeColCyan
          if (selectedCat == LeaveCategory.COL && fifoUnusedGhList.isNotEmpty()) {
            val oldest = fifoUnusedGhList.first()
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .neumorphicExtruded(
                  shape = IosSharpWellShape,
                  elevation = 2.5.dp,
                  blurRadius = 5.dp,
                  accentTint = cyanAccent,
                  accentTintAlpha = 0.10f,
                  borderAlpha = 0.42f,
                  neu = neu
                )
                .clickable {
                  pairedDateIso = oldest.dutyDateIso
                  if (notes.isBlank()) {
                    notes = "FIFO Auto-Paired with GH Worked on ${oldest.dutyDateIso} (${oldest.holidayName})"
                  }
                }
                .testTag("fifo_autofill_gh_chip")
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "★ FIFO #1 OLDEST UNUSED GH CREDIT: ${ClinicalDateFormatter.formatFriendlyDate(oldest.dutyDateIso)}",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = cyanAccent
                  )
                  Text(
                    text = "Tap to auto-fill (${oldest.holidayName} • Exp ${ClinicalDateFormatter.formatFriendlyDate(oldest.expiryDateIso)})",
                    fontSize = 10.sp,
                    color = neu.textSecondary
                  )
                }
                Icon(
                  imageVector = Icons.Default.AutoFixHigh,
                  contentDescription = null,
                  tint = cyanAccent,
                  modifier = Modifier.size(16.dp)
                )
              }
            }
          }

          DatePickerOutlinedField(
            value = pairedDateIso,
            onValueChange = { pairedDateIso = it.trim() },
            label = "Paired GH Worked / Duty Date (YYYY-MM-DD)",
            modifier = Modifier.fillMaxWidth()
          )
        }

        // Upgrade #5: Inline Order Ref & Certificate Scan Picker for On-Duty / GH Worked / ML / Special Leaves
        if (selectedCat in listOf(
            LeaveCategory.ON_DUTY,
            LeaveCategory.GH_WORKED,
            LeaveCategory.ML,
            LeaveCategory.MATERNITY,
            LeaveCategory.PATERNITY,
            LeaveCategory.ADOPTION,
            LeaveCategory.SCL,
            LeaveCategory.UEL_PA
          )
        ) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .neumorphicInset(shape = IosSharpWellShape, depth = 3.dp, blurRadius = 6.dp, neu = neu)
          ) {
            OutlinedTextField(
              value = orderRefNo,
              onValueChange = { orderRefNo = it },
              label = { Text("University / DME / Medical Board Order Ref. No.") },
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
              .height(40.dp)
              .neumorphicExtruded(
                shape = IosSharpButtonShape,
                elevation = 2.5.dp,
                blurRadius = 5.dp,
                accentTint = neu.primaryAccent,
                accentTintAlpha = 0.08f,
                borderAlpha = 0.35f,
                neu = neu
              )
              .clickable {
                photoPickerLauncher.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
              },
            contentAlignment = Alignment.Center
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                Icons.Default.AddPhotoAlternate,
                contentDescription = null,
                tint = neu.primaryAccent,
                modifier = Modifier.size(16.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = if (certificatePhotoUri.isBlank()) {
                  "Attach Attendance Certificate / Order Photo"
                } else {
                  "✓ Certificate Photo Attached (Tap to Change)"
                },
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = neu.primaryAccent
              )
            }
          }
        }

        Box(
          modifier = Modifier
            .fillMaxWidth()
            .neumorphicInset(shape = IosSharpWellShape, depth = 3.dp, blurRadius = 6.dp, neu = neu)
        ) {
          OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text("Reason / Remarks (e.g. DME Inspection, Pongal)") },
            shape = IosSharpWellShape,
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = neu.primaryAccent.copy(alpha = 0.55f),
              unfocusedBorderColor = Color.Transparent,
              focusedContainerColor = Color.Transparent,
              unfocusedContainerColor = Color.Transparent
            ),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("add_leave_notes_input")
          )
        }

        // Live TamilNaduLeaveRulesService Validation Preview
        val liveValidation = remember(selectedCat, startDate, effectiveEndDate, pairedDateIso, isHalfDay, existingRecords) {
          val targetYr = startDate.take(4).toLongOrNull() ?: 2026L
          val existingColsInYear = existingRecords.count { it.year == targetYr && it.category == LeaveCategory.COL }
          com.example.domain.TamilNaduLeaveRulesService.validateAndOptimizeLeaveSpell(
            category = selectedCat,
            startDateIso = startDate,
            endDateIso = effectiveEndDate,
            pairedDutyDateIso = pairedDateIso,
            colTakenInYear = existingColsInYear,
            isHalfDay = isHalfDay
          )
        }

        val dupAccentColor = when (duplicateGuardEval.verdict) {
          com.example.domain.DuplicateCheckVerdict.CLEAR_TO_LOG -> StatusVerifiedGreen
          com.example.domain.DuplicateCheckVerdict.PARTIAL_OVERLAP_AUTO_SPLICED -> BadgePlGold
          com.example.domain.DuplicateCheckVerdict.BLOCKED_DUPLICATE_OR_CONFLICT -> StatusAlertRed
        }

        Box(
          modifier = Modifier
            .fillMaxWidth()
            .neumorphicInset(
              shape = IosSharpWellShape,
              depth = 2.5.dp,
              blurRadius = 5.dp,
              accentTint = dupAccentColor,
              accentTintAlpha = 0.10f,
              borderColor = dupAccentColor.copy(alpha = 0.45f),
              neu = neu
            )
            .testTag("smart_duplicate_guard_banner")
        ) {
          Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            Text(
              text = duplicateGuardEval.headlineTitle,
              fontSize = 11.sp,
              fontWeight = FontWeight.ExtraBold,
              color = dupAccentColor
            )
            Text(
              text = duplicateGuardEval.detailedExplanation,
              fontSize = 10.sp,
              color = neu.textSecondary
            )
            val suggestedGh = duplicateGuardEval.suggestedReplacementGhDutyIso
            if (suggestedGh != null) {
              val cyanBtn = if (neu.isDark) Color(0xFF22D3EE) else BadgeColCyan
              Box(
                modifier = Modifier
                  .neumorphicExtruded(
                    shape = IosSharpMicroShape,
                    elevation = 2.dp,
                    blurRadius = 4.dp,
                    accentTint = cyanBtn,
                    accentTintAlpha = 0.14f,
                    borderAlpha = 0.50f,
                    neu = neu
                  )
                  .clickable {
                    pairedDateIso = suggestedGh
                    notes = "FIFO Auto-Switched to Unused GH Worked on $suggestedGh"
                  }
                  .testTag("switch_to_unused_gh_btn")
              ) {
                Text(
                  text = "⚡ 1-Tap Switch to Unused FIFO GH Duty: $suggestedGh",
                  fontFamily = JetBrainsMonoFontFamily,
                  fontSize = 10.sp,
                  fontWeight = FontWeight.Bold,
                  color = cyanBtn,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                )
              }
            }
          }
        }

        val ruleCheckColor = if (liveValidation.isCompliant) StatusVerifiedGreen else StatusAlertRed
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .neumorphicInset(
              shape = IosSharpWellShape,
              depth = 2.5.dp,
              blurRadius = 5.dp,
              accentTint = ruleCheckColor,
              accentTintAlpha = 0.10f,
              borderColor = ruleCheckColor.copy(alpha = 0.35f),
              neu = neu
            )
        ) {
          Column(modifier = Modifier.padding(10.dp)) {
            Text(
              text = if (liveValidation.isCompliant) {
                "✓ TN Rule Check: Debits ${liveValidation.netLeaveDebitedDays}d (${liveValidation.totalCalendarDays}d total stretch)"
              } else {
                liveValidation.violations.firstOrNull() ?: "Rule Alert"
              },
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
              color = ruleCheckColor
            )
            if (liveValidation.optimizationAdvice.isNotBlank()) {
              Text(
                text = liveValidation.optimizationAdvice,
                fontSize = 10.sp,
                color = neu.textSecondary
              )
            }
          }
        }

        Text(
          text = "Leave Status:",
          style = MaterialTheme.typography.labelLarge,
          color = neu.textPrimary
        )
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(vertical = 4.dp),
          horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
          com.example.data.LeaveStatus.entries.forEach { st ->
            val sel = selectedStatus == st
            Box(
              modifier = Modifier
                .then(
                  if (sel) {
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
                      depth = 2.dp,
                      blurRadius = 4.dp,
                      neu = neu
                    )
                  }
                )
                .clickable { selectedStatus = st }
            ) {
              Text(
                text = st.displayLabel,
                fontSize = 11.sp,
                fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                color = if (sel) Color.White else neu.textSecondary,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
              )
            }
          }
        }
      }
    },
    confirmButton = {
      NeumorphicFunctionalButton(
        text = when (duplicateGuardEval.verdict) {
          com.example.domain.DuplicateCheckVerdict.BLOCKED_DUPLICATE_OR_CONFLICT ->
            "Duplicate Blocked"
          com.example.domain.DuplicateCheckVerdict.PARTIAL_OVERLAP_AUTO_SPLICED ->
            "Save ${duplicateGuardEval.allowedDatesToLog.size} Non-Duplicate Day(s)"
          com.example.domain.DuplicateCheckVerdict.CLEAR_TO_LOG ->
            when {
              isMultiDayRange && autoSkipWeekendsAndGh && rangeSplicePreview != null ->
                "Save ${duplicateGuardEval.allowedDatesToLog.size} Working Day(s)"
              isMultiDayRange ->
                "Save ${duplicateGuardEval.allowedDatesToLog.size} Calendar Day(s)"
              else ->
                "Save Leave Entry"
            }
        },
        role = ActionButtonRole.CREATE_PRIMARY,
        icon = Icons.Default.Add,
        enabled = duplicateGuardEval.canProceed,
        onClick = {
          val isoRegex = Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")
          if (startDate.matches(isoRegex) && effectiveEndDate.matches(isoRegex) && duplicateGuardEval.canProceed) {
            val sessionTag = when (selectedSession) {
              HalfDaySession.FORENOON_FN -> "[FN] "
              HalfDaySession.AFTERNOON_AN -> "[AN] "
              HalfDaySession.FULL_DAY -> ""
            }
            val refTag = if (orderRefNo.isNotBlank()) " [Ref: ${orderRefNo.trim()}]" else ""
            val finalNotes = "$sessionTag${notes.ifBlank { selectedCat.fullTitle }}$refTag".trim()

            if (orderRefNo.isNotBlank() || certificatePhotoUri.isNotBlank()) {
              LedgerEnrichmentStore.saveMetaForRecord(
                context = context,
                meta = RecordAttachmentMeta(
                  recordKey = "${startDate}_${selectedCat.code}",
                  srState = SrReconciliationState.SUBMITTED_OFFICE,
                  orderRefNo = orderRefNo.trim(),
                  issuingAuthority = "TN MES / GEMC&H",
                  certificatePhotoUri = certificatePhotoUri
                )
              )
            }

            if ((autoSkipWeekendsAndGh && isMultiDayRange && rangeSplicePreview != null && onConfirmWorkingDaysOnly != null) ||
              (duplicateGuardEval.verdict == com.example.domain.DuplicateCheckVerdict.PARTIAL_OVERLAP_AUTO_SPLICED && onConfirmWorkingDaysOnly != null)
            ) {
              onConfirmWorkingDaysOnly(
                selectedCat.code,
                duplicateGuardEval.allowedDatesToLog,
                pairedDateIso,
                finalNotes,
                isHalfDay
              )
            } else {
              onConfirm(
                selectedCat.code,
                startDate,
                effectiveEndDate,
                pairedDateIso,
                finalNotes,
                selectedStatus.code,
                isHalfDay
              )
            }
          }
        },
        modifier = Modifier.testTag("confirm_add_leave_button")
      )
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel")
      }
    }
  )
}
