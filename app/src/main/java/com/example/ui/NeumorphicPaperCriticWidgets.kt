package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Shield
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ColGhAuditSummary
import com.example.domain.TnHolidays2027Catalog
import com.example.domain.YearCreditSummary
import com.example.ui.theme.BadgePlGold
import com.example.ui.theme.EmeraldOptimal
import com.example.ui.theme.IosSharpCardShape
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalNeumorphicColors
import com.example.ui.theme.SkyPrimary
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private fun formatCleanQuota(v: Double): String {
  return if (v % 1.0 == 0.0) {
    v.toInt().toString()
  } else {
    String.format(java.util.Locale.ENGLISH, "%.1f", v)
  }
}

/**
 * Data model for each of the 6 axes in the ui-neumorphism Governance Scorecard & Hexagonal Fingerprint.
 */
data class SixAxisLeaveDimension(
  val shortLabel: String,
  val pillLabel: String,
  val fullTitleWithWeight: String,
  val pillFractionText: String,
  val tenPointScore: Int,
  val progressFraction: Float,
  val accentColor: Color,
  val analyticalSummary: String
)

/**
 * Computes the 6 calibrated dimensions and overall 0..100 composite score from live YearCreditSummary & ColGhAuditSummary.
 */
fun buildSixAxisLeaveDimensions(
  summary: YearCreditSummary,
  audit: ColGhAuditSummary,
  primarySlate: Color,
  emeraldAccent: Color,
  amberAccent: Color
): Pair<Int, List<SixAxisLeaveDimension>> {
  val clRem = summary.clRemaining.coerceAtLeast(0.0)
  val clQuota = summary.clQuota.toDouble().coerceAtLeast(12.0)
  val clFrac = (clRem / clQuota).toFloat().coerceIn(0f, 1f)
  val clScore10 = (clFrac * 10f).roundToInt().coerceIn(1, 10)

  val totalCol = audit.totalColTaken.coerceAtLeast(1)
  val pairedCol = audit.fullyAccountedColCount.coerceAtLeast(0)
  val colFrac = if (audit.totalColTaken == 0) 1f else (pairedCol.toFloat() / totalCol.toFloat()).coerceIn(0f, 1f)
  val colScore10 = (colFrac * 10f).roundToInt().coerceIn(1, 10)

  val rhRem = summary.rhRemaining.coerceAtLeast(0)
  val rhQuota = summary.rhQuota.coerceAtLeast(3)
  val rhFrac = (rhRem.toFloat() / rhQuota.toFloat()).coerceIn(0f, 1f)
  val rhScore10 = (rhFrac * 10f).roundToInt().coerceIn(1, 10)

  val totalGhPool = maxOf(summary.inLieuWorked, summary.colTaken + audit.availableUnusedGhCount, 1)
  val ghUtilizedOrActive = (summary.colTaken + audit.availableUnusedGhCount).coerceAtMost(totalGhPool)
  val ghFrac = (ghUtilizedOrActive.toFloat() / totalGhPool.toFloat()).coerceIn(0.35f, 1f)
  val ghScore10 = (ghFrac * 10f).roundToInt().coerceIn(4, 10)

  val elUsed = summary.elTaken + summary.mlTaken
  val elReserveScore10 = (10 - (elUsed / 4)).coerceIn(5, 10)
  val elFrac = (elReserveScore10 / 10f).coerceIn(0f, 1f)

  val srAuditScore10 = if (audit.unaccountedColCount == 0) 9 else 7
  val srFrac = srAuditScore10 / 10f

  val composite100 = (
    (clScore10 * 2.5f) +
      (colScore10 * 2.0f) +
      (rhScore10 * 1.5f) +
      (ghScore10 * 1.5f) +
      (elReserveScore10 * 1.5f) +
      (srAuditScore10 * 1.0f)
    ).roundToInt().coerceIn(45, 99)

  val dimensions = listOf(
    SixAxisLeaveDimension(
      shortLabel = "CL",
      pillLabel = "CASUAL LEAVE",
      fullTitleWithWeight = "Casual Leave Reserve (25%)",
      pillFractionText = "${formatCleanQuota(clRem)}/${summary.clQuota}",
      tenPointScore = clScore10,
      progressFraction = clFrac,
      accentColor = primarySlate,
      analyticalSummary = "Annual 12-day statutory CL entitlement under TN Leave Rules (${formatCleanQuota(summary.clTaken)}d availed, ${formatCleanQuota(clRem)}d remaining; 10-day continuous spell cap)."
    ),
    SixAxisLeaveDimension(
      shortLabel = "COL",
      pillLabel = "COMP-OFF (COL)",
      fullTitleWithWeight = "Comp-Off ↔ GH Pairing (20%)",
      pillFractionText = "${audit.fullyAccountedColCount}/${maxOf(audit.totalColTaken, summary.inLieuWorked)}",
      tenPointScore = colScore10,
      progressFraction = colFrac,
      accentColor = emeraldAccent,
      analyticalSummary = "1-to-1 FIFO pairing between Compensatory Leave (COL) and Holiday Duty (GH Worked) within the 180-day statutory validity window."
    ),
    SixAxisLeaveDimension(
      shortLabel = "RL",
      pillLabel = "RESTRICTED RL",
      fullTitleWithWeight = "Restricted Holiday Quota (15%)",
      pillFractionText = "${summary.rhRemaining}/${summary.rhQuota}",
      tenPointScore = rhScore10,
      progressFraction = rhFrac,
      accentColor = primarySlate,
      analyticalSummary = "3 optional festival holidays per calendar year from notified Tamil Nadu G.O. list (${summary.rhTaken} availed, ${summary.rhRemaining} remaining)."
    ),
    SixAxisLeaveDimension(
      shortLabel = "GH",
      pillLabel = "GH CREDITS",
      fullTitleWithWeight = "Unused GH Duty Credits (15%)",
      pillFractionText = "${audit.availableUnusedGhCount}/${totalGhPool}",
      tenPointScore = ghScore10,
      progressFraction = ghFrac,
      accentColor = amberAccent,
      analyticalSummary = "${audit.availableUnusedGhCount} unclaimed Holiday Duty (GH Worked) credit(s) ready for 0-CL sandwich bridge conversion at GEMC&H."
    ),
    SixAxisLeaveDimension(
      shortLabel = "EL",
      pillLabel = "EARNED & MED",
      fullTitleWithWeight = "Earned Leave Career Bank (15%)",
      pillFractionText = "$elReserveScore10/10",
      tenPointScore = elReserveScore10,
      progressFraction = elFrac,
      accentColor = primarySlate,
      analyticalSummary = "${summary.elTaken} EL and ${summary.mlTaken} ML day(s) utilized in ${summary.year}; preserves 240-day encashment ceiling under TN Fundamental Rules."
    ),
    SixAxisLeaveDimension(
      shortLabel = "SR",
      pillLabel = "SR VERIFIED",
      fullTitleWithWeight = "IFHRMS & SR Readiness (10%)",
      pillFractionText = "$srAuditScore10/10",
      tenPointScore = srAuditScore10,
      progressFraction = srFrac,
      accentColor = if (srAuditScore10 >= 8) emeraldAccent else amberAccent,
      analyticalSummary = "Service Register (SR) and Dean's Office E-Section reconciliation across ${summary.onDutyTaken} On-Duty (OD) and ${summary.colTaken} COL entries."
    )
  )

  return composite100 to dimensions
}

/**
 * Screenshot 2 Top Card:
 * 1) Circular 3D Neumorphic Dial Gauge (with radial tick marks + arc + centered score) + Soft Tinted Badges (CL & COL)
 * 2) 2x3 Grid of 6 Deeply Carved 3D Inset Neumorphic Score Pills ("small graph superb pills with texts")
 * 3) Stadium Segmented Service Year Track (2023 .. 2027)
 */
@Composable
fun NeumorphicGovernanceScoreHeroCard(
  summary: YearCreditSummary,
  colGhAudit: ColGhAuditSummary,
  officerName: String,
  officerRoleAndCollege: String,
  selectedYear: Long,
  onSelectYear: (Long) -> Unit,
  onClickPill: () -> Unit,
  modifier: Modifier = Modifier
) {
  val neu = LocalNeumorphicColors.current
  val amberGold = Color(0xFFC47A15)
  val (compositeScore, dimensions) = remember(summary, colGhAudit, neu.primaryAccent) {
    buildSixAxisLeaveDimensions(
      summary = summary,
      audit = colGhAudit,
      primarySlate = neu.primaryAccent,
      emeraldAccent = EmeraldOptimal,
      amberAccent = amberGold
    )
  }

  val softSciBg = if (neu.isDark) Color(0xFF213147) else Color(0xFFD2DCEE)
  val softSciText = if (neu.isDark) Color(0xFF93C5FD) else Color(0xFF335C87)
  val softExtBg = if (neu.isDark) Color(0xFF17362B) else Color(0xFFCBE6D8)
  val softExtText = if (neu.isDark) Color(0xFF6EE7B7) else Color(0xFF1E7E57)

  Box(
    modifier = modifier
      .fillMaxWidth()
      .neumorphicExtruded(
        shape = RoundedCornerShape(24.dp),
        elevation = 6.5.dp,
        blurRadius = 13.dp,
        neu = neu
      )
      .padding(16.dp)
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
      // 1. Top Row: Circular 3D Neumorphic Dial Gauge + Weighted Score Header & Soft Tinted Pill Badges
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
      ) {
        // Circular 3D Neumorphic Dial Gauge (Extruded outer ring + Carved inset dial well + Tick-mark arc)
        NeumorphicCircularDialGauge(
          score = compositeScore,
          label = "GOVERNANCE",
          accentColor = neu.primaryAccent
        )

        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Text(
            text = "WEIGHTED GOVERNANCE SCORE",
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 10.5.sp,
            lineHeight = 13.sp,
            letterSpacing = 0.35.sp,
            fontWeight = FontWeight.ExtraBold,
            color = neu.primaryAccent,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
          )

          // Two soft tinted pill badges (exact match to "SCI 4/5" & "EXT 4/5" in Screenshot 2)
          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(softSciBg)
                .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
              Text(
                text = "CL ${formatCleanQuota(summary.clRemaining)}/${summary.clQuota}",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = softSciText,
                maxLines = 1,
                softWrap = false
              )
            }

            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(softExtBg)
                .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
              Text(
                text = "COL ${colGhAudit.fullyAccountedColCount}/${maxOf(colGhAudit.totalColTaken, summary.inLieuWorked)}",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = softExtText,
                maxLines = 1,
                softWrap = false
              )
            }
          }

          Text(
            text = "Calibrated 6-axis composite ($compositeScore/100)",
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 10.5.sp,
            lineHeight = 13.5.sp,
            color = neu.textSecondary,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
          )
          Text(
            text = "$officerName • $officerRoleAndCollege",
            style = MaterialTheme.typography.bodySmall,
            fontSize = 10.sp,
            lineHeight = 12.5.sp,
            color = neu.textSecondary.copy(alpha = 0.85f),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
          )
        }
      }

      // 2. The 2x3 Grid of "Superb Recessed Neumorphic Score Pills" (Exact match to Screenshot 2)
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        dimensions.chunked(3).forEach { rowItems ->
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            rowItems.forEach { dim ->
              NeumorphicRecessedScorePill(
                label = dim.pillLabel,
                valueText = dim.pillFractionText,
                onClick = onClickPill,
                modifier = Modifier
                  .weight(1f)
                  .fillMaxHeight()
              )
            }
          }
        }
      }

      // 3. Stadium Segmented Service Year Track (2023 | 2024 | 2025 | 2026 | 2027)
      IosSegmentedYearSelector(
        years = TnHolidays2027Catalog.supportedServiceYears,
        selectedYear = selectedYear,
        onSelectYear = onSelectYear
      )
    }
  }
}

/**
 * Chronograph-grade Circular 3D Neumorphic Dial Gauge:
 * - Spring-animated arc sweep with soft luminous leading tip jewel
 * - Progressive illuminated radial instrument tick marks (lit up to active score, bold major quartiles)
 * - Smooth rolling odometer counter with tabular numerals (tnum)
 */
@Composable
fun NeumorphicCircularDialGauge(
  score: Int,
  label: String,
  accentColor: Color,
  modifier: Modifier = Modifier
) {
  val neu = LocalNeumorphicColors.current
  val targetFraction = (score / 100f).coerceIn(0.08f, 1f)
  val animatedFraction by animateFloatAsState(
    targetValue = targetFraction,
    animationSpec = spring(
      dampingRatio = 0.78f,
      stiffness = 200f
    ),
    label = "dial_arc_fraction"
  )
  val animatedScore by animateIntAsState(
    targetValue = score,
    animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
    label = "dial_odometer_score"
  )

  // Outer Extruded 3D Circular Bezel Ring
  Box(
    modifier = modifier
      .size(100.dp)
      .neumorphicExtruded(
        shape = CircleShape,
        elevation = 5.5.dp,
        blurRadius = 11.dp,
        accentTint = accentColor,
        accentTintAlpha = 0.05f,
        neu = neu
      ),
    contentAlignment = Alignment.Center
  ) {
    // Inner Carved 3D Circular Dial Well
    Box(
      modifier = Modifier
        .size(84.dp)
        .neumorphicInset(
          shape = CircleShape,
          depth = 3.8.dp,
          blurRadius = 7.5.dp,
          neu = neu
        ),
      contentAlignment = Alignment.Center
    ) {
      val mutedTickColor = neu.darkShadow.copy(alpha = if (neu.isDark) 0.62f else 0.50f)
      val litTickColor = accentColor.copy(alpha = if (neu.isDark) 0.92f else 0.85f)
      val trackColor = neu.darkShadow.copy(alpha = if (neu.isDark) 0.35f else 0.25f)
      val arcGlowTip = lerp(accentColor, Color.White, 0.35f)

      Canvas(modifier = Modifier.fillMaxSize()) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val outerR = (size.minDimension / 2f) - 7.dp.toPx()
        val startAngleDeg = 145f
        val totalSweepDeg = 250f
        val currentSweepDeg = totalSweepDeg * animatedFraction

        // 1. Subtle Full Gauge Track Arc
        val arcTopLeft = Offset(cx - outerR, cy - outerR)
        val arcSize = Size(outerR * 2f, outerR * 2f)
        drawArc(
          color = trackColor,
          startAngle = startAngleDeg,
          sweepAngle = totalSweepDeg,
          useCenter = false,
          topLeft = arcTopLeft,
          size = arcSize,
          style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
        )

        // 2. Soft Luminous Outer Aura + Crisp Active Progress Arc
        drawArc(
          color = accentColor.copy(alpha = 0.22f),
          startAngle = startAngleDeg,
          sweepAngle = currentSweepDeg,
          useCenter = false,
          topLeft = arcTopLeft,
          size = arcSize,
          style = Stroke(width = 8.5.dp.toPx(), cap = StrokeCap.Round)
        )
        drawArc(
          color = accentColor,
          startAngle = startAngleDeg,
          sweepAngle = currentSweepDeg,
          useCenter = false,
          topLeft = arcTopLeft,
          size = arcSize,
          style = Stroke(width = 5.5.dp.toPx(), cap = StrokeCap.Round)
        )

        // 3. Progressive Illuminated Radial Instrument Tick Marks
        val tickCount = 20
        val tickOuterR = outerR - 5.dp.toPx()
        for (i in 0..tickCount) {
          val tickRatio = i.toFloat() / tickCount.toFloat()
          val isMajor = i % 5 == 0
          val isLit = tickRatio <= animatedFraction + 0.01f
          val tickLen = if (isMajor) 4.4.dp.toPx() else 2.8.dp.toPx()
          val tickInnerR = tickOuterR - tickLen
          val deg = startAngleDeg + (totalSweepDeg * tickRatio)
          val rad = Math.toRadians(deg.toDouble())
          val cosA = cos(rad).toFloat()
          val sinA = sin(rad).toFloat()
          drawLine(
            color = if (isLit) litTickColor else mutedTickColor,
            start = Offset(cx + tickInnerR * cosA, cy + tickInnerR * sinA),
            end = Offset(cx + tickOuterR * cosA, cy + tickOuterR * sinA),
            strokeWidth = if (isMajor) 1.65.dp.toPx() else 1.15.dp.toPx(),
            cap = StrokeCap.Round
          )
        }

        // 4. Chronograph Leading Tip Jewel at the end of the active sweep
        val tipAngleRad = Math.toRadians((startAngleDeg + currentSweepDeg).toDouble())
        val tipCenter = Offset(
          x = cx + outerR * cos(tipAngleRad).toFloat(),
          y = cy + outerR * sin(tipAngleRad).toFloat()
        )
        drawCircle(
          color = accentColor.copy(alpha = 0.30f),
          radius = 5.4.dp.toPx(),
          center = tipCenter
        )
        drawCircle(
          color = arcGlowTip,
          radius = 2.8.dp.toPx(),
          center = tipCenter
        )
        drawCircle(
          color = Color.White,
          radius = 1.25.dp.toPx(),
          center = tipCenter
        )
      }

      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.padding(top = 4.dp)
      ) {
        Text(
          text = animatedScore.toString(),
          style = MaterialTheme.typography.titleLarge,
          fontFamily = JetBrainsMonoFontFamily,
          fontSize = 21.sp,
          lineHeight = 23.sp,
          fontWeight = FontWeight.ExtraBold,
          color = accentColor
        )
        Text(
          text = label,
          fontFamily = JetBrainsMonoFontFamily,
          fontSize = 7.sp,
          lineHeight = 9.sp,
          letterSpacing = 0.3.sp,
          fontWeight = FontWeight.ExtraBold,
          color = neu.textSecondary
        )
      }
    }
  }
}

/**
 * Single Carved 3D Inset Neumorphic Score Pill from the 2x3 Grid with tactile press-response & tabular alignment.
 */
@Composable
fun NeumorphicRecessedScorePill(
  label: String,
  valueText: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val neu = LocalNeumorphicColors.current
  val haptics = LocalHapticFeedback.current
  val interactionSource = remember { MutableInteractionSource() }
  Box(
    modifier = modifier
      .defaultMinSize(minHeight = 62.dp)
      .neumorphicPressScale(interactionSource, pressedScale = 0.968f)
      .neumorphicInset(
        shape = RoundedCornerShape(16.dp),
        depth = 4.2.dp,
        blurRadius = 8.5.dp,
        neu = neu
      )
      .clickable(
        interactionSource = interactionSource,
        indication = null
      ) {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onClick()
      }
      .padding(horizontal = 8.dp, vertical = 10.dp),
    contentAlignment = Alignment.Center
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
      Text(
        text = label.uppercase(),
        fontFamily = JetBrainsMonoFontFamily,
        fontSize = 8.5.sp,
        lineHeight = 10.5.sp,
        letterSpacing = 0.35.sp,
        fontWeight = FontWeight.Bold,
        color = neu.textSecondary,
        textAlign = TextAlign.Center,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis
      )
      Text(
        text = valueText,
        style = MaterialTheme.typography.titleMedium,
        fontFamily = JetBrainsMonoFontFamily,
        fontSize = 15.5.sp,
        lineHeight = 19.sp,
        fontWeight = FontWeight.ExtraBold,
        color = neu.textPrimary,
        textAlign = TextAlign.Center,
        maxLines = 1,
        softWrap = false
      )
    }
  }
}

/**
 * Screenshot 2 Bottom Card + Screenshot 3 Weighted Progress Bars with Terminal Dots:
 * - Section dot header: "● STRUCTURED LEAVE GOVERNANCE RUBRIC (6-AXIS WEIGHTED COMPOSITE)"
 * - Extruded 3D Card containing:
 *   1) Header row: "WEIGHTED 96/100" on left, "CL 8/12" + "COL 5/5" soft tinted pills on right
 *   2) Left Carved 3D Square Well with live 6-Axis Hexagonal Radar / Spider Graph + Right "6-AXIS FINGERPRINT" explanation
 *   3) 6 Weighted Progress Rows with right-aligned X/10 fractions, slim rounded progress bars, terminal dots at the right end of each track, and 2-line monospace statutory descriptions.
 */
@Composable
fun NeumorphicSixAxisFingerprintCard(
  summary: YearCreditSummary,
  colGhAudit: ColGhAuditSummary,
  modifier: Modifier = Modifier,
  initiallyShowAllBreakdownBars: Boolean = true
) {
  val neu = LocalNeumorphicColors.current
  val amberGold = Color(0xFFC47A15)
  var showDetailedBars by remember { mutableStateOf(initiallyShowAllBreakdownBars) }

  val (compositeScore, dimensions) = remember(summary, colGhAudit, neu.primaryAccent) {
    buildSixAxisLeaveDimensions(
      summary = summary,
      audit = colGhAudit,
      primarySlate = neu.primaryAccent,
      emeraldAccent = EmeraldOptimal,
      amberAccent = amberGold
    )
  }

  val softSciBg = if (neu.isDark) Color(0xFF213147) else Color(0xFFD2DCEE)
  val softSciText = if (neu.isDark) Color(0xFF93C5FD) else Color(0xFF335C87)
  val softExtBg = if (neu.isDark) Color(0xFF17362B) else Color(0xFFCBE6D8)
  val softExtText = if (neu.isDark) Color(0xFF6EE7B7) else Color(0xFF1E7E57)

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    // Tracked Monospace Dot Section Header (matching Screenshot 2: "● STRUCTURED APPRAISAL RUBRIC (6-AXIS WEIGHTED COMPOSITE)")
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Box(
        modifier = Modifier
          .size(7.dp)
          .clip(CircleShape)
          .background(neu.primaryAccent)
      )
      Text(
        text = "STRUCTURED LEAVE GOVERNANCE RUBRIC (6-AXIS WEIGHTED COMPOSITE)",
        fontFamily = JetBrainsMonoFontFamily,
        fontSize = 10.sp,
        lineHeight = 13.sp,
        letterSpacing = 0.6.sp,
        fontWeight = FontWeight.Bold,
        color = neu.textSecondary,
        maxLines = 2
      )
    }

    // Main Extruded 3D Card
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .neumorphicExtruded(
          shape = RoundedCornerShape(24.dp),
          elevation = 6.5.dp,
          blurRadius = 13.dp,
          neu = neu
        )
        .padding(16.dp)
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // 1. Card Top Row: "WEIGHTED 96/100" + Soft Tinted Pills ("FR 5/5" & "IFHRMS 5/5")
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "WEIGHTED $compositeScore/100",
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 12.5.sp,
            letterSpacing = 0.35.sp,
            fontWeight = FontWeight.ExtraBold,
            color = neu.primaryAccent
          )

          Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(softSciBg)
                .padding(horizontal = 9.dp, vertical = 3.5.dp)
            ) {
              Text(
                text = "FR 5/5",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                color = softSciText
              )
            }
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(softExtBg)
                .padding(horizontal = 9.dp, vertical = 3.5.dp)
            ) {
              Text(
                text = "IFHRMS 5/5",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                color = softExtText
              )
            }
          }
        }

        // 2. Two-Column 6-Axis Radar Fingerprint Well + Monospace Description (Exact match to Screenshot 2 bottom)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(14.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          // Left: Carved 3D Inset Square Well housing the 6-Axis Hexagonal Radar Graph
          Box(
            modifier = Modifier
              .size(156.dp)
              .neumorphicInset(
                shape = RoundedCornerShape(22.dp),
                depth = 4.5.dp,
                blurRadius = 9.dp,
                neu = neu
              )
              .padding(8.dp),
            contentAlignment = Alignment.Center
          ) {
            SixAxisHexagonalRadarCanvas(
              dimensions = dimensions,
              polygonColor = neu.primaryAccent,
              gridColor = neu.darkShadow.copy(alpha = if (neu.isDark) 0.55f else 0.45f),
              labelColor = neu.primaryAccent
            )
          }

          // Right: "6-AXIS FINGERPRINT" & Weighted Hexagonal Profile Explanation
          Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Text(
              text = "6-AXIS FINGERPRINT",
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 11.sp,
              letterSpacing = 0.35.sp,
              fontWeight = FontWeight.ExtraBold,
              color = neu.primaryAccent
            )
            Text(
              text = "Weighted hexagonal profile across Casual Leave (25%), COL Pairing (20%), Restricted RL (15%), GH Credits (15%), Earned Leave (15%), and SR Audit (10%).",
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 10.5.sp,
              lineHeight = 15.sp,
              color = neu.textSecondary
            )

            // Toggle Pill for 6-Axis Detailed Progress Bars
            Box(
              modifier = Modifier
                .padding(top = 2.dp)
                .neumorphicExtruded(
                  shape = RoundedCornerShape(50),
                  elevation = 2.8.dp,
                  blurRadius = 5.5.dp,
                  neu = neu
                )
                .clickable { showDetailedBars = !showDetailedBars }
                .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
              Text(
                text = if (showDetailedBars) "Hide 6-Axis Rubric ▴" else "View 6-Axis Rubric ▾",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = neu.primaryAccent
              )
            }
          }
        }

        // 3. Screenshot 3: 6-Axis Weighted Progress Bars with Terminal Dots & Monospace Analytical Summaries
        AnimatedVisibility(
          visible = showDetailedBars,
          enter = expandVertically() + fadeIn(),
          exit = shrinkVertically() + fadeOut()
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            NeumorphicGroovedDivider()

            dimensions.forEach { dim ->
              NeumorphicTerminalProgressMetricRow(
                titleWithWeight = dim.fullTitleWithWeight,
                scoreFractionText = "${dim.tenPointScore} / 10",
                progressFraction = dim.progressFraction,
                accentColor = dim.accentColor,
                descriptionText = dim.analyticalSummary
              )
            }
          }
        }
      }
    }
  }
}

/**
 * Custom Canvas drawing the kinetic 6-Axis Hexagonal Radar / Spider Chart inside the carved neumorphic well.
 * Smoothly spring-morphs all 6 vertices when switching years or logging leaves, with a soft radial inner-glow fill.
 */
@Composable
private fun SixAxisHexagonalRadarCanvas(
  dimensions: List<SixAxisLeaveDimension>,
  polygonColor: Color,
  gridColor: Color,
  labelColor: Color
) {
  val animatedFractions = dimensions.mapIndexed { idx, dim ->
    val targetFrac = (dim.tenPointScore / 10f).coerceIn(0.20f, 1.0f)
    animateFloatAsState(
      targetValue = targetFrac,
      animationSpec = spring(
        dampingRatio = 0.74f,
        stiffness = 220f
      ),
      label = "radar_vertex_$idx"
    ).value
  }

  Canvas(modifier = Modifier.fillMaxSize()) {
    if (dimensions.isEmpty()) return@Canvas
    val cx = size.width / 2f
    val cy = size.height / 2f
    val maxRadius = (min(size.width, size.height) / 2f) - 22.dp.toPx()
    val count = dimensions.size

    fun pointAt(index: Int, radiusFraction: Float): Offset {
      val angleDeg = -90f + (index * (360f / count))
      val rad = Math.toRadians(angleDeg.toDouble())
      val r = maxRadius * radiusFraction
      return Offset(
        x = cx + (r * cos(rad)).toFloat(),
        y = cy + (r * sin(rad)).toFloat()
      )
    }

    // 1. 3 Concentric Hexagonal Web Rings (33%, 66%, 100%)
    listOf(0.33f, 0.66f, 1.0f).forEach { ringFrac ->
      val ringPath = Path().apply {
        for (i in 0 until count) {
          val pt = pointAt(i, ringFrac)
          if (i == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
        }
        close()
      }
      drawPath(
        path = ringPath,
        color = gridColor,
        style = Stroke(width = 1.dp.toPx())
      )
    }

    // 2. 6 Radial Spokes from Center to Outer Vertices
    for (i in 0 until count) {
      val outerPt = pointAt(i, 1.0f)
      drawLine(
        color = gridColor,
        start = Offset(cx, cy),
        end = outerPt,
        strokeWidth = 1.dp.toPx()
      )
    }

    // 3. Weighted Morphing Data Polygon with Soft Radial Inner-Glow Gradient Fill + 2.dp Crisp Stroke
    val dataPath = Path().apply {
      for (i in 0 until count) {
        val frac = animatedFractions.getOrElse(i) { 0.20f }
        val pt = pointAt(i, frac)
        if (i == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
      }
      close()
    }
    val radialFill = Brush.radialGradient(
      colors = listOf(
        polygonColor.copy(alpha = 0.08f),
        polygonColor.copy(alpha = 0.24f),
        polygonColor.copy(alpha = 0.36f)
      ),
      center = Offset(cx, cy),
      radius = maxRadius.coerceAtLeast(16f)
    )
    drawPath(
      path = dataPath,
      brush = radialFill
    )
    drawPath(
      path = dataPath,
      color = polygonColor,
      style = Stroke(width = 2.dp.toPx())
    )

    // 4. Illuminated Vertex Nodes (soft outer halo + white center + crisp ring) + Monospace Vertex Labels
    val textPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
      color = labelColor.toArgb()
      textSize = 8.5.sp.toPx()
      typeface = android.graphics.Typeface.create(android.graphics.Typeface.MONOSPACE, android.graphics.Typeface.BOLD)
      textAlign = android.graphics.Paint.Align.CENTER
    }

    for (i in 0 until count) {
      val dim = dimensions[i]
      val frac = animatedFractions.getOrElse(i) { 0.20f }
      val vertexPt = pointAt(i, frac)

      drawCircle(
        color = polygonColor.copy(alpha = 0.22f),
        radius = 5.4.dp.toPx(),
        center = vertexPt
      )
      drawCircle(
        color = Color.White,
        radius = 3.2.dp.toPx(),
        center = vertexPt
      )
      drawCircle(
        color = polygonColor,
        radius = 3.2.dp.toPx(),
        center = vertexPt,
        style = Stroke(width = 1.7.dp.toPx())
      )

      val labelPt = pointAt(i, 1.27f)
      drawContext.canvas.nativeCanvas.drawText(
        "${dim.shortLabel} ${dim.tenPointScore}",
        labelPt.x,
        labelPt.y + (3.dp.toPx()),
        textPaint
      )
    }
  }
}

/**
 * Single Weighted Metric Row with spring-sweeping glossy progress bar, glowing terminal dot halo, and tabular score fraction.
 */
@Composable
fun NeumorphicTerminalProgressMetricRow(
  titleWithWeight: String,
  scoreFractionText: String,
  progressFraction: Float,
  accentColor: Color,
  descriptionText: String,
  modifier: Modifier = Modifier
) {
  val neu = LocalNeumorphicColors.current
  val targetClamped = progressFraction.coerceIn(0.06f, 1f)
  val animatedClamped by animateFloatAsState(
    targetValue = targetClamped,
    animationSpec = spring(
      dampingRatio = 0.80f,
      stiffness = 240f
    ),
    label = "rubric_metric_bar"
  )
  val topGloss = lerp(accentColor, Color.White, 0.34f)

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(5.dp)
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = titleWithWeight,
        style = MaterialTheme.typography.titleSmall,
        fontSize = 13.5.sp,
        fontWeight = FontWeight.SemiBold,
        color = neu.textPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f)
      )
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = scoreFractionText,
        style = MaterialTheme.typography.labelMedium,
        fontFamily = JetBrainsMonoFontFamily,
        fontSize = 12.5.sp,
        fontWeight = FontWeight.ExtraBold,
        color = accentColor
      )
    }

    // Progress Track with Spring-Animated Glossy Bar Fill + Haloed Signature Terminal Dot
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(10.dp),
      contentAlignment = Alignment.CenterStart
    ) {
      // Subtle recessed track line
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(6.dp)
          .clip(RoundedCornerShape(50))
          .background(neu.darkShadow.copy(alpha = if (neu.isDark) 0.35f else 0.22f))
      )

      // Active spring-animated colored bar fill with subtle top specular gloss
      Box(
        modifier = Modifier
          .fillMaxWidth(animatedClamped.coerceIn(0.06f, 1f))
          .height(6.dp)
          .clip(RoundedCornerShape(50))
          .background(
            Brush.verticalGradient(
              colors = listOf(topGloss, accentColor)
            )
          )
      )

      // Signature Colored Terminal Dot with soft translucent halo at the right end of the track
      Box(
        modifier = Modifier
          .align(Alignment.CenterEnd)
          .size(10.dp)
          .clip(CircleShape)
          .background(accentColor.copy(alpha = 0.24f)),
        contentAlignment = Alignment.Center
      ) {
        Box(
          modifier = Modifier
            .size(5.dp)
            .clip(CircleShape)
            .background(accentColor)
        )
      }
    }

    Text(
      text = descriptionText,
      fontFamily = JetBrainsMonoFontFamily,
      fontSize = 10.5.sp,
      lineHeight = 14.5.sp,
      color = neu.textSecondary
    )
  }
}
