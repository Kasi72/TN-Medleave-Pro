package com.example.domain

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.BridgeDayStep
import com.example.data.InitialLeaveSeedData
import com.example.data.LeaveCategory
import com.example.data.LeaveRecord
import com.example.data.LeaveWorkflowMeta
import com.example.data.SmartLeaveBridge
import java.io.File
import java.io.FileOutputStream
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/**
 * Split-quota cross-year scenario model spanning December 2026 into January 2027
 * (Christmas -> New Year -> 5-Day Pongal Festival Window) with strict 10-day continuous
 * absence guardrails and 180-day COL carryover accounting.
 */
data class CrossYearBridgeScenario(
  val id: String,
  val badgeTag: String,
  val title: String,
  val subtitle: String,
  val startDateIso: String,
  val endDateIso: String,
  val totalDaysOff: Int,
  val maxContinuousStretchDays: Int,
  val mandatoryAnchorDutyDateIso: String? = null,
  val dec2026ClBurn: Double,
  val dec2026RhBurn: Int,
  val jan2027ClDebit: Double,
  val jan2027RhDebit: Int,
  val carryoverColUsed: Int,
  val freeHolidaysAndWeekends: Int,
  val roiMultiplier: String,
  val ruleComplianceBadge: String,
  val whyCommonsenseSummary: String,
  val dailySteps: List<CrossYearDayStep>
) {
  val totalLeaveCreditsSpent: Double
    get() = dec2026ClBurn + dec2026RhBurn + jan2027ClDebit + jan2027RhDebit + carryoverColUsed

  val isTenDayCompliant: Boolean
    get() = maxContinuousStretchDays <= 10

  fun toSmartLeaveBridge(): SmartLeaveBridge {
    val creditsFormatted = if (totalLeaveCreditsSpent % 1.0 == 0.0) {
      totalLeaveCreditsSpent.toInt()
    } else {
      totalLeaveCreditsSpent.toInt() + 1
    }
    val ratio = (totalDaysOff.toFloat() / totalLeaveCreditsSpent.coerceAtLeast(0.5).toFloat())
    return SmartLeaveBridge(
      id = id,
      title = title,
      startDateIso = startDateIso,
      endDateIso = endDateIso,
      totalDaysOff = totalDaysOff,
      leaveCreditsRequired = creditsFormatted,
      efficiencyRatio = ratio,
      recommendedMix = buildString {
        val parts = mutableListOf<String>()
        if (dec2026ClBurn > 0) parts.add("2026 Burn: ${formatCleanDouble(dec2026ClBurn)} CL")
        if (dec2026RhBurn > 0) parts.add("2026 Burn: $dec2026RhBurn RH")
        if (carryoverColUsed > 0) parts.add("180d COL Carryover: $carryoverColUsed COL")
        if (jan2027ClDebit > 0) parts.add("2027 Debit: ${formatCleanDouble(jan2027ClDebit)} CL")
        if (jan2027RhDebit > 0) parts.add("2027 Debit: $jan2027RhDebit RH")
        append(parts.ifEmpty { listOf("0 Credits") }.joinToString(" + "))
      },
      tnRuleComplianceNote = "$ruleComplianceBadge • $whyCommonsenseSummary",
      dayByDayBreakdown = dailySteps.map { step ->
        BridgeDayStep(
          dateIso = step.dateIso,
          dayLabel = step.dayLabel,
          badgeType = if (step.badgeType == "CL") "LEAVE_CREDIT" else step.badgeType,
          description = step.description
        )
      }
    )
  }

  private fun formatCleanDouble(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString() else String.format(Locale.US, "%.1f", value)
}

data class CrossYearDayStep(
  val dateIso: String,
  val dayLabel: String,
  val yearBucket: Int, // 2026 or 2027
  val badgeType: String, // "GH", "WEEKEND", "RH", "COL", "CL", "DUTY_ANCHOR"
  val description: String,
  val isLeaveDebit: Boolean,
  val isAlreadyLogged: Boolean = false
)

data class CrossYearQuotaSnapshot(
  val dec2026ClRemaining: Double,
  val dec2026RhRemaining: Int,
  val validCarryoverColCount: Int,
  val jan2027ClAvailable: Double,
  val jan2027RhAvailable: Int,
  val expiringColDatesIso: List<String>
)

/**
 * High-intelligence cross-year leave planner evaluating Dec 20, 2026 through Jan 20, 2027:
 * 1. Prioritizes burning remaining 2026 CL & RH on December dates (Dec 24–31) so zero days lapse on Dec 31.
 * 2. Carries over valid 2026 GH Worked -> COL credits into January 2027 within their statutory 180-day window.
 * 3. Strictly enforces the Tamil Nadu 10-day maximum continuous absence limit across Dec 31 -> Jan 1,
 *    inserting a strategic single mandatory duty anchor day when combining New Year and Pongal.
 */
object CrossYearPongalBridgeEngine {

  private val isoFmt: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE
  private val dayLabelFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, MMM dd", Locale.ENGLISH)

  fun computeQuotaSnapshot(
    summary2026: YearCreditSummary,
    summary2027: YearCreditSummary,
    allRecords: List<LeaveRecord>,
    referenceJanDate: LocalDate = LocalDate.of(2027, 1, 18)
  ): CrossYearQuotaSnapshot {
    val audit = LeaveOptimizerEngine.auditColAndGhWorked(allRecords, filterYear = null)
    val validCarryoverGh = audit.unusedGhRecords.filter { rec ->
      val ghDate = runCatching { LocalDate.parse(rec.dateIso, isoFmt) }.getOrNull() ?: return@filter false
      val expiry = ghDate.plusDays(180)
      !expiry.isBefore(LocalDate.of(2026, 12, 24)) && !ghDate.isAfter(referenceJanDate)
    }.sortedBy { it.dateIso }

    return CrossYearQuotaSnapshot(
      dec2026ClRemaining = summary2026.clRemaining.coerceAtLeast(0.0),
      dec2026RhRemaining = summary2026.rhRemaining.coerceAtLeast(0),
      validCarryoverColCount = validCarryoverGh.size,
      jan2027ClAvailable = summary2027.clRemaining.coerceAtLeast(0.0),
      jan2027RhAvailable = summary2027.rhRemaining.coerceAtLeast(0),
      expiringColDatesIso = validCarryoverGh.map { it.dateIso }
    )
  }

  fun buildCrossYearScenarios(
    summary2026: YearCreditSummary,
    summary2027: YearCreditSummary,
    allRecords: List<LeaveRecord>,
    weekendPolicy: WeekendPolicy = WeekendPolicy.SECOND_SATURDAY_AND_SUNDAY
  ): List<CrossYearBridgeScenario> {
    val quota = computeQuotaSnapshot(summary2026, summary2027, allRecords)
    val loggedDates = allRecords
      .filter { it.category in setOf(LeaveCategory.CL, LeaveCategory.RH, LeaveCategory.COL, LeaveCategory.EL) }
      .associateBy { it.dateIso }

    val ghByDate = (InitialLeaveSeedData.tnGovtPublicHolidays2026 +
      TnHolidays2027Catalog.tnGovtPublicHolidays2027 +
      TnHolidays2027Catalog.allSyncedPublicHolidays())
      .associateBy { it.dateIso }

    val rhByDate = (InitialLeaveSeedData.tnRestrictedHolidays2026 +
      TnHolidays2027Catalog.tnRestrictedHolidays2027 +
      TnHolidays2027Catalog.allSyncedRestrictedHolidays())
      .associateBy { it.dateIso }

    // Scenario 1: Year-End Expiring Quota Burn -> Christmas to New Year Cross-Boundary Bridge
    // Dec 24, 2026 (Thu - Christmas Eve RH) to Jan 03, 2027 (Sun) with Jan 02 (Sat) as optional anchor or 10-day exact cap
    // Notice Dec 24 to Jan 01 is 9 days; Dec 25 to Jan 03 is 10 days (exact 10-day ceiling!)
    val scenario1Start = if (quota.dec2026RhRemaining > 0) {
      LocalDate.of(2026, 12, 24)
    } else {
      LocalDate.of(2026, 12, 25)
    }
    // Keep continuous stretch <= 10 days strictly
    val scenario1End = if (scenario1Start == LocalDate.of(2026, 12, 24)) {
      LocalDate.of(2027, 1, 1) // 9 continuous days (Dec 24 .. Jan 01)
    } else {
      LocalDate.of(2027, 1, 3) // 10 continuous days (Dec 25 .. Jan 03)
    }

    val scenario1 = allocateScenario(
      id = "cross_year_xmas_newyear_2026_2027",
      badgeTag = "DEC 2026 → JAN 2027 YEAR-BOUNDARY BURN",
      title = "Christmas & New Year Split-Quota Bridge",
      subtitle = "Burns expiring 2026 CL/RH before Dec 31 + crosses into Jan 2027 without breaching 10d limit",
      start = scenario1Start,
      end = scenario1End,
      anchorDutyDate = null,
      quota = quota,
      ghByDate = ghByDate,
      rhByDate = rhByDate,
      loggedDates = loggedDates,
      weekendPolicy = weekendPolicy,
      rationale = "Prioritizes unavailed 2026 CL & RH on Dec 24–31 so zero days forfeit on Dec 31, while keeping continuous absence ≤10 days across Jan 1."
    )

    // Scenario 2: Grand Pongal 2027 9-Day Megabridge (Sat Jan 09, 2027 [2nd Sat] -> Sun Jan 17, 2027)
    // Jan 09 (2nd Sat), Jan 10 (Sun), Jan 11–13 (Mon–Wed: 3 credits using carryover COL/2027 RH/CL),
    // Jan 14 (Thu: Bhogi RH / Pongal Eve), Jan 15 (Fri: Thai Pongal GH), Jan 16 (Sat: Thiruvalluvar Day GH), Jan 17 (Sun: Uzhavar Thirunal GH)
    val scenario2 = allocateScenario(
      id = "cross_year_grand_pongal_9d_2027",
      badgeTag = "2ND SAT + PONGAL 9-DAY MEGABRIDGE",
      title = "Grand Pongal 9-Day Festival Stretch",
      subtitle = "Connects Jan 9–10 (2nd Sat/Sun) to the Jan 14–17 Pongal cluster using 180d COL carryover + 2027 RH/CL",
      start = LocalDate.of(2027, 1, 9),
      end = LocalDate.of(2027, 1, 17),
      anchorDutyDate = null,
      quota = quota,
      ghByDate = ghByDate,
      rhByDate = rhByDate,
      loggedDates = loggedDates,
      weekendPolicy = weekendPolicy,
      rationale = "harnesses 2nd Saturday (Jan 9) + Sunday (Jan 10) and the 4-day Pongal festival block (Jan 14–17) for a 9-day break within the 10-day FR cap."
    )

    // Scenario 3: Compact High-ROI 6-Day Pongal Express (Wed Jan 13, 2027 -> Mon Jan 18, 2027)
    // Uses only 1–2 credits (Bhogi RH / COL) for 5–6 days off
    val scenario3 = allocateScenario(
      id = "cross_year_pongal_express_6d_2027",
      badgeTag = "ULTRA-HIGH ROI • MINIMAL DEBIT",
      title = "Pongal Express 5-Day Festival Bridge",
      subtitle = "Wed Jan 13 (or Thu Jan 14 Bhogi RH) through Sun Jan 17 — maximum rest with 1–2 credits",
      start = LocalDate.of(2027, 1, 13),
      end = LocalDate.of(2027, 1, 17),
      anchorDutyDate = null,
      quota = quota,
      ghByDate = ghByDate,
      rhByDate = rhByDate,
      loggedDates = loggedDates,
      weekendPolicy = weekendPolicy,
      rationale = "Ideal when clinical OPD duties require presence earlier in January; pairs 180-day 2026 COL carryover + Bhogi RH with 3 back-to-back Pongal GHs."
    )

    // Scenario 4: Dual Year-Boundary + Early Jan Combo with Mandatory 10-Day Anchor Guard
    // Dec 25, 2026 -> Jan 05, 2027 (12 calendar days, split by mandatory Duty Anchor on Mon Jan 04 so max continuous stretch is 10d!)
    val scenario4 = allocateScenario(
      id = "cross_year_ten_day_anchor_combo_26_27",
      badgeTag = "10-DAY STATUTORY CEILING GUARD",
      title = "12-Day Dec→Jan Combo (With Jan 2 Duty Anchor)",
      subtitle = "Inserts 1 working anchor day on Sat Jan 2 to legally reset the 10-day continuous absence counter",
      start = LocalDate.of(2026, 12, 24),
      end = LocalDate.of(2027, 1, 4),
      anchorDutyDate = LocalDate.of(2027, 1, 2),
      quota = quota,
      ghByDate = ghByDate,
      rhByDate = rhByDate,
      loggedDates = loggedDates,
      weekendPolicy = weekendPolicy,
      rationale = "Demonstrates the 10-Day Continuous Absence Guard: a 12-day span (Dec 24–Jan 4) would breach the 10d limit unless broken by 1 OPD duty day on Jan 2 (creating a 9d block + 2d block)."
    )

    return listOf(scenario1, scenario2, scenario3, scenario4)
  }

  private fun allocateScenario(
    id: String,
    badgeTag: String,
    title: String,
    subtitle: String,
    start: LocalDate,
    end: LocalDate,
    anchorDutyDate: LocalDate?,
    quota: CrossYearQuotaSnapshot,
    ghByDate: Map<String, com.example.data.TnHolidayItem>,
    rhByDate: Map<String, com.example.data.TnHolidayItem>,
    loggedDates: Map<String, LeaveRecord>,
    weekendPolicy: WeekendPolicy,
    rationale: String
  ): CrossYearBridgeScenario {
    var rem26Cl = quota.dec2026ClRemaining
    var rem26Rh = quota.dec2026RhRemaining
    var remCol = quota.validCarryoverColCount
    var rem27Cl = quota.jan2027ClAvailable
    var rem27Rh = quota.jan2027RhAvailable

    var used26Cl = 0.0
    var used26Rh = 0
    var usedCol = 0
    var used27Cl = 0.0
    var used27Rh = 0
    var freeDays = 0

    val steps = mutableListOf<CrossYearDayStep>()
    var cur = start
    var currentStretch = 0
    var maxStretch = 0

    while (!cur.isAfter(end)) {
      val iso = cur.format(isoFmt)
      val dayLabel = cur.format(dayLabelFmt)
      val yr = cur.year
      val existing = loggedDates[iso]
      val gh = ghByDate[iso]
      val rh = rhByDate[iso]
      val isWknd = weekendPolicy.isWeekend(cur)

      if (anchorDutyDate != null && cur == anchorDutyDate) {
        // Mandatory Working Anchor Day resets the 10-day continuous absence counter
        currentStretch = 0
        steps.add(
          CrossYearDayStep(
            dateIso = iso,
            dayLabel = dayLabel,
            yearBucket = yr,
            badgeType = "DUTY_ANCHOR",
            description = "Mandatory Duty Anchor (Resets 10-Day Ceiling)",
            isLeaveDebit = false
          )
        )
      } else {
        currentStretch++
        if (currentStretch > maxStretch) maxStretch = currentStretch

        when {
          gh != null -> {
            freeDays++
            steps.add(
              CrossYearDayStep(
                dateIso = iso,
                dayLabel = dayLabel,
                yearBucket = yr,
                badgeType = "GH",
                description = "TN Public Holiday: ${gh.nameEnglish}",
                isLeaveDebit = false
              )
            )
          }
          isWknd -> {
            freeDays++
            val wkLabel = if (cur.dayOfWeek == DayOfWeek.SATURDAY) "2nd Saturday Off" else "Sunday Weekly Off"
            steps.add(
              CrossYearDayStep(
                dateIso = iso,
                dayLabel = dayLabel,
                yearBucket = yr,
                badgeType = "WEEKEND",
                description = wkLabel,
                isLeaveDebit = false
              )
            )
          }
          existing != null -> {
            val catCode = existing.category.shortLabel
            steps.add(
              CrossYearDayStep(
                dateIso = iso,
                dayLabel = dayLabel,
                yearBucket = yr,
                badgeType = catCode,
                description = "Already Logged ($catCode)",
                isLeaveDebit = true,
                isAlreadyLogged = true
              )
            )
          }
          yr == 2026 -> {
            // In December 2026: Burn expiring 2026 RH first (if RH day), then expiring 2026 CL, then COL
            if (rh != null && rem26Rh > 0) {
              rem26Rh--
              used26Rh++
              steps.add(
                CrossYearDayStep(
                  dateIso = iso,
                  dayLabel = dayLabel,
                  yearBucket = 2026,
                  badgeType = "RH",
                  description = "2026 Expiring RH Burn (${rh.nameEnglish})",
                  isLeaveDebit = true
                )
              )
            } else if (rem26Cl >= 1.0) {
              rem26Cl -= 1.0
              used26Cl += 1.0
              steps.add(
                CrossYearDayStep(
                  dateIso = iso,
                  dayLabel = dayLabel,
                  yearBucket = 2026,
                  badgeType = "CL",
                  description = "2026 Expiring CL Burn (Prevents Dec 31 Lapse)",
                  isLeaveDebit = true
                )
              )
            } else if (remCol > 0) {
              remCol--
              usedCol++
              steps.add(
                CrossYearDayStep(
                  dateIso = iso,
                  dayLabel = dayLabel,
                  yearBucket = 2026,
                  badgeType = "COL",
                  description = "Comp-Off Leave (180-Day FIFO GH Credit)",
                  isLeaveDebit = true
                )
              )
            } else {
              used26Cl += 1.0
              steps.add(
                CrossYearDayStep(
                  dateIso = iso,
                  dayLabel = dayLabel,
                  yearBucket = 2026,
                  badgeType = "CL",
                  description = "2026 Casual Leave (CL)",
                  isLeaveDebit = true
                )
              )
            }
          }
          else -> {
            // In January 2027: Prioritize 2027 RH on Bhogi/RH days, then 180-day carryover COL from 2026, then 2027 CL
            if (rh != null && rem27Rh > 0) {
              rem27Rh--
              used27Rh++
              steps.add(
                CrossYearDayStep(
                  dateIso = iso,
                  dayLabel = dayLabel,
                  yearBucket = 2027,
                  badgeType = "RH",
                  description = "2027 Restricted Holiday (${rh.nameEnglish})",
                  isLeaveDebit = true
                )
              )
            } else if (remCol > 0) {
              remCol--
              usedCol++
              steps.add(
                CrossYearDayStep(
                  dateIso = iso,
                  dayLabel = dayLabel,
                  yearBucket = 2027,
                  badgeType = "COL",
                  description = "Cross-Year 2026→27 COL Carryover (≤180d Valid)",
                  isLeaveDebit = true
                )
              )
            } else if (rem27Cl >= 1.0) {
              rem27Cl -= 1.0
              used27Cl += 1.0
              steps.add(
                CrossYearDayStep(
                  dateIso = iso,
                  dayLabel = dayLabel,
                  yearBucket = 2027,
                  badgeType = "CL",
                  description = "2027 Fresh Quota CL Debit",
                  isLeaveDebit = true
                )
              )
            } else {
              used27Cl += 1.0
              steps.add(
                CrossYearDayStep(
                  dateIso = iso,
                  dayLabel = dayLabel,
                  yearBucket = 2027,
                  badgeType = "CL",
                  description = "2027 Casual Leave (CL)",
                  isLeaveDebit = true
                )
              )
            }
          }
        }
      }
      cur = cur.plusDays(1)
    }

    val totalDaysOff = steps.count { it.badgeType != "DUTY_ANCHOR" }
    val totalCredits = (used26Cl + used26Rh + usedCol + used27Cl + used27Rh).coerceAtLeast(0.5)
    val roi = String.format(Locale.US, "%.1fx", totalDaysOff.toDouble() / totalCredits)
    val complianceBadge = if (anchorDutyDate != null) {
      "10d Ceiling Safe (${maxStretch}d Max Stretch via ${anchorDutyDate.format(DateTimeFormatter.ofPattern("MMM dd", Locale.ENGLISH))} Anchor)"
    } else {
      "10d Ceiling Safe (${maxStretch}d / 10d FR Limit)"
    }

    return CrossYearBridgeScenario(
      id = id,
      badgeTag = badgeTag,
      title = title,
      subtitle = subtitle,
      startDateIso = start.format(isoFmt),
      endDateIso = end.format(isoFmt),
      totalDaysOff = totalDaysOff,
      maxContinuousStretchDays = maxStretch,
      mandatoryAnchorDutyDateIso = anchorDutyDate?.format(isoFmt),
      dec2026ClBurn = used26Cl,
      dec2026RhBurn = used26Rh,
      jan2027ClDebit = used27Cl,
      jan2027RhDebit = used27Rh,
      carryoverColUsed = usedCol,
      freeHolidaysAndWeekends = freeDays,
      roiMultiplier = roi,
      ruleComplianceBadge = complianceBadge,
      whyCommonsenseSummary = rationale,
      dailySteps = steps
    )
  }
}

/**
 * 3-Mode Official Administrative Document Studio:
 *  1. FORMAL_LEAVE_APPLICATION: Prior leave/permission application to HOD / Dean through proper channel.
 *  2. CHARGE_HANDOVER_MEMO: Relieving Medical Officer OPD / Ward / Emergency charge-handover certificate.
 *  3. DUTY_JOINING_REPORT: Post-leave FN/AN return-to-duty joining report.
 *
 * Supports both:
 *  - 1-Tap Formatted WhatsApp / Clipboard Executive Memo
 *  - 1-Tap Official A4 PDF Letterhead Generation & Share Sheet
 */
enum class OfficialDocumentMode(val title: String, val shortTab: String, val pdfHeaderTitle: String) {
  FORMAL_LEAVE_APPLICATION(
    title = "Formal Leave / Permission Application",
    shortTab = "Leave Letter",
    pdfHeaderTitle = "OFFICIAL LEAVE & STATION PERMISSION APPLICATION"
  ),
  CHARGE_HANDOVER_MEMO(
    title = "Relieving Officer Charge-Handover Memo",
    shortTab = "Handover Memo",
    pdfHeaderTitle = "CLINICAL & WARD CHARGE-HANDOVER CERTIFICATE"
  ),
  DUTY_JOINING_REPORT(
    title = "Post-Leave Duty Joining Report",
    shortTab = "Joining Report",
    pdfHeaderTitle = "OFFICIAL RETURN-TO-DUTY JOINING REPORT"
  )
}

/**
 * Represents a specific leave date and category assigned by the officer to be included in the leave letter.
 */
data class AssignedLeaveDayItem(
  val dateIso: String,
  val categoryCode: String,
  val isHalfDay: Boolean = false,
  val pairedGhDateIso: String = ""
)

data class OfficialDocumentRequest(
  val mode: OfficialDocumentMode,
  val officerName: String,
  val designation: String,
  val department: String,
  val institution: String,
  val ifhrmsId: String,
  val leaveTitle: String,
  val leaveCategoryLabel: String,
  val startDateIso: String,
  val endDateIso: String,
  val totalDaysCount: String,
  val creditBreakdownSummary: String,
  val pairedGhDateIso: String = "",
  val relievingOfficerName: String = "Senior Duty Assistant Professor (On Rotation)",
  val relievingContact: String = "",
  val sanctionOrderRef: String = "",
  val joiningDateIso: String = "",
  val joiningSession: String = "FN",
  val clinicalWardNote: String = "OPD, Inpatient Ward Rounds, Emergency Liaison & Academic classes arranged.",
  val assignedLeaveItems: List<AssignedLeaveDayItem> = emptyList(),
  val placeLine: String = "Perundurai",
  val districtLine: String = "Perundurai, Erode District",
  val leaveReasonText: String = "personal reasons"
)

object OfficialLeaveDocumentEngine {

  private val isoFmt: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE
  private val displayFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy (EEE)", Locale.ENGLISH)
  private val dotDateFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale.ENGLISH)

  fun formatDateFriendly(dateIso: String): String {
    if (dateIso.isBlank()) return "—"
    return runCatching { LocalDate.parse(dateIso.trim().take(10), isoFmt).format(displayFmt) }.getOrDefault(dateIso)
  }

  /**
   * Formats an ISO date ("2027-01-14") into "14.01.2027" matching the uploaded template [DD.MM.2027].
   */
  fun formatDotDate(dateIso: String): String {
    if (dateIso.isBlank()) return LocalDate.now().format(dotDateFmt)
    return runCatching {
      LocalDate.parse(dateIso.trim().take(10), isoFmt).format(dotDateFmt)
    }.getOrDefault(dateIso.trim())
  }

  private fun numberToWord(count: Int): String = when (count) {
    1 -> "one"
    2 -> "two"
    3 -> "three"
    4 -> "four"
    5 -> "five"
    6 -> "six"
    7 -> "seven"
    8 -> "eight"
    9 -> "nine"
    10 -> "ten"
    11 -> "eleven"
    12 -> "twelve"
    else -> count.toString()
  }

  private fun normalizeCategoryCode(raw: String): String {
    val upper = raw.trim().uppercase(Locale.US)
    return when {
      upper == "HALF_CL" || upper == "0.5 CL" -> "HALF_CL"
      upper.startsWith("CL") || upper.contains("CASUAL") -> "CL"
      upper.startsWith("RH") || upper.startsWith("RL") || upper.contains("RESTRICTED") -> "RH"
      upper.startsWith("COL") || upper.contains("COMPENSATORY") -> "COL"
      upper.startsWith("EL") || upper.contains("EARNED") -> "EL"
      upper.startsWith("ML") || upper.startsWith("MCL") || upper.contains("MEDICAL") -> "ML"
      upper.contains("MATERNITY") -> "MATERNITY"
      upper.contains("PATERNITY") -> "PATERNITY"
      upper.startsWith("SCL") || upper.contains("SPECIAL") -> "SCL"
      upper.startsWith("ON_DUTY") || upper == "OD" -> "ON_DUTY"
      else -> "CL"
    }
  }

  fun categoryToLowercaseLeaveName(categoryCode: String): String {
    return when (normalizeCategoryCode(categoryCode)) {
      "CL", "HALF_CL" -> "casual leave"
      "RH" -> "restricted holiday leave"
      "COL" -> "compensatory off leave"
      "EL" -> "earned leave"
      "ML" -> "medical leave"
      "MATERNITY" -> "maternity leave"
      "PATERNITY" -> "paternity leave"
      "SCL" -> "special casual leave"
      "ON_DUTY" -> "other duty permission"
      else -> "casual leave"
    }
  }

  internal fun formatDepartmentWithPrefix(department: String): String {
    val trimmed = department.trim()
    return if (trimmed.startsWith("Department of", ignoreCase = true)) {
      trimmed
    } else {
      "Department of $trimmed"
    }
  }

  internal fun formatCleanInstitutionName(institution: String): String {
    val trimmed = institution.trim()
    return if (trimmed.equals("Govt. Erode Medical College & Hospital, Perundurai", ignoreCase = true)) {
      "Government Erode Medical College and Hospital"
    } else {
      trimmed.substringBefore(", Perundurai").trim().ifBlank { "Government Erode Medical College and Hospital" }
    }
  }

  private fun joinDotDatesNatural(dotDates: List<String>): String {
    val distinct = dotDates.distinct()
    return when (distinct.size) {
      0 -> ""
      1 -> distinct[0]
      2 -> "${distinct[0]} and ${distinct[1]}"
      else -> "${distinct.dropLast(1).joinToString(", ")} and ${distinct.last()}"
    }
  }

  /**
   * Dynamically builds the exact (SubjectLine, BodyLeavePhrase) matching the uploaded PDF template:
   *  - Single day:
   *      Sub:  "Sub. Request for one day of casual leave on 24.12.2026 - Reg."
   *      Body: "one day of casual leave on 24.12.2026"
   *  - Multi-day same category:
   *      Sub:  "Sub. Request for two days of casual leave on 28.12.2026 and 29.12.2026 - Reg."
   *      Body: "two days of casual leave on 28.12.2026 and 29.12.2026"
   *  - Multi-day split / mixed categories (e.g. RH + CL + COL):
   *      Sub:  "Sub. Request for one day of restricted holiday leave on 14.01.2027 and one day of casual leave on 18.01.2027 - Reg."
   *      Body: "one day of restricted holiday leave on 14.01.2027 and one day of casual leave on 18.01.2027"
   */
  fun buildTemplateSubjectAndBodyClause(req: OfficialDocumentRequest): Pair<String, String> {
    val effectiveItems = req.assignedLeaveItems
      .filter {
        it.categoryCode.uppercase(Locale.US) !in setOf("GH", "WEEKEND", "FREE", "DUTY", "DUTY_ANCHOR")
      }
      .sortedBy { it.dateIso }
      .ifEmpty {
        val inferredCat = when {
          req.leaveCategoryLabel.contains("Restricted", ignoreCase = true) ||
            req.creditBreakdownSummary.contains("RH", ignoreCase = true) && !req.creditBreakdownSummary.contains("CL", ignoreCase = true) -> "RH"
          req.leaveCategoryLabel.contains("Compensatory", ignoreCase = true) ||
            req.creditBreakdownSummary.contains("COL", ignoreCase = true) && !req.creditBreakdownSummary.contains("CL", ignoreCase = true) -> "COL"
          req.leaveCategoryLabel.contains("Earned", ignoreCase = true) ||
            req.creditBreakdownSummary.contains("EL", ignoreCase = true) -> "EL"
          req.leaveCategoryLabel.contains("Medical", ignoreCase = true) -> "ML"
          req.leaveCategoryLabel.contains("Maternity", ignoreCase = true) -> "MATERNITY"
          req.leaveCategoryLabel.contains("Paternity", ignoreCase = true) -> "PATERNITY"
          req.leaveCategoryLabel.contains("Special", ignoreCase = true) -> "SCL"
          else -> "CL"
        }
        val start = runCatching { LocalDate.parse(req.startDateIso.trim().take(10), isoFmt) }.getOrNull()
        val end = runCatching { LocalDate.parse(req.endDateIso.trim().take(10), isoFmt) }.getOrNull()
        if (start != null && end != null && !end.isBefore(start) && ChronoUnit.DAYS.between(start, end) in 1..14) {
          val list = mutableListOf<AssignedLeaveDayItem>()
          var cur: LocalDate = start
          while (!cur.isAfter(end)) {
            if (cur.dayOfWeek != DayOfWeek.SUNDAY) {
              list.add(AssignedLeaveDayItem(dateIso = cur.format(isoFmt), categoryCode = inferredCat))
            }
            cur = cur.plusDays(1)
          }
          list.ifEmpty {
            listOf(AssignedLeaveDayItem(dateIso = req.startDateIso, categoryCode = inferredCat, pairedGhDateIso = req.pairedGhDateIso))
          }
        } else {
          listOf(
            AssignedLeaveDayItem(
              dateIso = req.startDateIso,
              categoryCode = inferredCat,
              isHalfDay = req.totalDaysCount.contains("0.5") || req.totalDaysCount.contains("Half", ignoreCase = true),
              pairedGhDateIso = req.pairedGhDateIso
            )
          )
        }
      }

    // Group items by normalized category preserving order of first appearance
    val grouped = linkedMapOf<String, MutableList<AssignedLeaveDayItem>>()
    effectiveItems.forEach { item ->
      val norm = if (item.isHalfDay) "HALF_CL" else normalizeCategoryCode(item.categoryCode)
      grouped.getOrPut(norm) { mutableListOf() }.add(item)
    }

    val subjectGroupPhrases = mutableListOf<String>()
    val bodyGroupPhrases = mutableListOf<String>()

    grouped.forEach { (normCat, items) ->
      val catLower = categoryToLowercaseLeaveName(normCat)
      val datesDot = items.map { formatDotDate(it.dateIso) }
      val dateJoined = joinDotDatesNatural(datesDot)
      val count = items.size

      val basePhrase = when {
        normCat == "HALF_CL" && count == 1 -> "half day of $catLower on $dateJoined"
        count == 1 -> "one day of $catLower on $dateJoined"
        else -> "${numberToWord(count)} days of $catLower on $dateJoined"
      }
      subjectGroupPhrases.add(basePhrase)

      val pairedGh = items.firstNotNullOfOrNull { it.pairedGhDateIso.takeIf { p -> p.isNotBlank() } }
        ?: req.pairedGhDateIso.takeIf { it.isNotBlank() && normCat == "COL" }
      val bodyPhrase = if (pairedGh != null && normCat == "COL") {
        "$basePhrase (in lieu of Government Holiday duty performed on ${formatDotDate(pairedGh)})"
      } else {
        basePhrase
      }
      bodyGroupPhrases.add(bodyPhrase)
    }

    val combinedSubjectClause = when (subjectGroupPhrases.size) {
      0 -> "one day of casual leave on ${formatDotDate(req.startDateIso)}"
      1 -> subjectGroupPhrases[0]
      2 -> "${subjectGroupPhrases[0]} and ${subjectGroupPhrases[1]}"
      else -> "${subjectGroupPhrases.dropLast(1).joinToString(", ")}, and ${subjectGroupPhrases.last()}"
    }

    val combinedBodyClause = when (bodyGroupPhrases.size) {
      0 -> "one day of casual leave on ${formatDotDate(req.startDateIso)}"
      1 -> bodyGroupPhrases[0]
      2 -> "${bodyGroupPhrases[0]} and ${bodyGroupPhrases[1]}"
      else -> "${bodyGroupPhrases.dropLast(1).joinToString(", ")}, and ${bodyGroupPhrases.last()}"
    }

    val subjectLine = "Sub. Request for $combinedSubjectClause - Reg."
    return subjectLine to combinedBodyClause
  }

  fun fromLeaveRecord(
    context: Context,
    record: LeaveRecord,
    workflow: LeaveWorkflowMeta?,
    mode: OfficialDocumentMode = OfficialDocumentMode.FORMAL_LEAVE_APPLICATION
  ): OfficialDocumentRequest {
    val officerName = com.example.ui.HodProfileSettingsStore.getOfficerName(context)
    val designation = com.example.ui.HodProfileSettingsStore.getDesignation(context)
    val department = com.example.ui.HodProfileSettingsStore.getDepartment(context)
    val college = com.example.ui.HodProfileSettingsStore.getCollege(context)
    val ifhrmsId = com.example.ui.HodProfileSettingsStore.getIfhrmsId(context)
    val joinDate = workflow?.joiningDateIso?.takeIf { it.isNotBlank() }
      ?: JoiningReportAndShareGenerator.computeDefaultJoiningDateIso(record.dateIso)
    val reliever = workflow?.relievingOfficer?.takeIf { it.isNotBlank() }
      ?: "Duty Assistant / Associate Professor ($department)"
    val durationStr = if (record.isHalfDay) "0.5 Day (Half-Day)" else "1.0 Day"

    return OfficialDocumentRequest(
      mode = mode,
      officerName = officerName,
      designation = designation,
      department = department,
      institution = college,
      ifhrmsId = ifhrmsId,
      leaveTitle = "${record.category.fullTitle} (${record.category.shortLabel})",
      leaveCategoryLabel = record.category.fullTitle,
      startDateIso = record.dateIso,
      endDateIso = record.dateIso,
      totalDaysCount = durationStr,
      creditBreakdownSummary = "${record.category.shortLabel} ($durationStr)" +
        if (record.pairedDateIso.isNotBlank()) " • In lieu of GH Worked on ${record.pairedDateIso}" else "",
      pairedGhDateIso = record.pairedDateIso,
      relievingOfficerName = reliever,
      relievingContact = workflow?.relievingContact.orEmpty(),
      sanctionOrderRef = workflow?.sanctionOrderNo.orEmpty(),
      joiningDateIso = joinDate,
      joiningSession = workflow?.joiningSession?.takeIf { it == "FN" || it == "AN" } ?: "FN",
      clinicalWardNote = workflow?.workflowNotes?.takeIf { it.isNotBlank() }
        ?: record.notes.ifBlank { "OPD, Inpatient Ward Rounds & Emergency Duty coverage arranged." },
      assignedLeaveItems = listOf(
        AssignedLeaveDayItem(
          dateIso = record.dateIso,
          categoryCode = record.category.name,
          isHalfDay = record.isHalfDay,
          pairedGhDateIso = record.pairedDateIso
        )
      )
    )
  }

  fun fromCrossYearScenario(
    context: Context,
    scenario: CrossYearBridgeScenario,
    mode: OfficialDocumentMode = OfficialDocumentMode.FORMAL_LEAVE_APPLICATION
  ): OfficialDocumentRequest {
    val officerName = com.example.ui.HodProfileSettingsStore.getOfficerName(context)
    val designation = com.example.ui.HodProfileSettingsStore.getDesignation(context)
    val department = com.example.ui.HodProfileSettingsStore.getDepartment(context)
    val college = com.example.ui.HodProfileSettingsStore.getCollege(context)
    val ifhrmsId = com.example.ui.HodProfileSettingsStore.getIfhrmsId(context)
    val joinDate = JoiningReportAndShareGenerator.computeDefaultJoiningDateIso(scenario.endDateIso)
    val bridge = scenario.toSmartLeaveBridge()
    val assignedItems = scenario.dailySteps
      .filter { it.isLeaveDebit }
      .map { step ->
        AssignedLeaveDayItem(
          dateIso = step.dateIso,
          categoryCode = step.badgeType
        )
      }

    return OfficialDocumentRequest(
      mode = mode,
      officerName = officerName,
      designation = designation,
      department = department,
      institution = college,
      ifhrmsId = ifhrmsId,
      leaveTitle = scenario.title,
      leaveCategoryLabel = "Cross-Year Split-Quota Leave (${bridge.recommendedMix})",
      startDateIso = scenario.startDateIso,
      endDateIso = scenario.endDateIso,
      totalDaysCount = "${scenario.totalDaysOff} Days (${scenario.ruleComplianceBadge})",
      creditBreakdownSummary = bridge.recommendedMix,
      relievingOfficerName = "Duty Assistant / Associate Professor ($department)",
      joiningDateIso = joinDate,
      joiningSession = "FN",
      clinicalWardNote = scenario.whyCommonsenseSummary,
      assignedLeaveItems = assignedItems
    )
  }

  fun fromAiRecommendation(
    context: Context,
    rec: AiLeaveRecommendation,
    mode: OfficialDocumentMode = OfficialDocumentMode.FORMAL_LEAVE_APPLICATION
  ): OfficialDocumentRequest {
    val officerName = com.example.ui.HodProfileSettingsStore.getOfficerName(context)
    val designation = com.example.ui.HodProfileSettingsStore.getDesignation(context)
    val department = com.example.ui.HodProfileSettingsStore.getDepartment(context)
    val college = com.example.ui.HodProfileSettingsStore.getCollege(context)
    val ifhrmsId = com.example.ui.HodProfileSettingsStore.getIfhrmsId(context)
    val joinDate = JoiningReportAndShareGenerator.computeDefaultJoiningDateIso(rec.endDateIso)

    val assignedItems = rec.dailyPlan
      .filter { it.creditType.uppercase(Locale.US) in setOf("CL", "HALF_CL", "RH", "COL", "EL", "ML", "SCL") }
      .map { step ->
        AssignedLeaveDayItem(
          dateIso = step.dateIso,
          categoryCode = step.creditType.uppercase(Locale.US),
          isHalfDay = step.creditType.equals("HALF_CL", ignoreCase = true)
        )
      }

    return OfficialDocumentRequest(
      mode = mode,
      officerName = officerName,
      designation = designation,
      department = department,
      institution = college,
      ifhrmsId = ifhrmsId,
      leaveTitle = rec.title,
      leaveCategoryLabel = rec.creditMixSummary,
      startDateIso = rec.startDateIso,
      endDateIso = rec.endDateIso,
      totalDaysCount = "${rec.totalDaysOff} Days (${rec.tnRuleComplianceCheck})",
      creditBreakdownSummary = rec.creditMixSummary,
      relievingOfficerName = "Duty Assistant / Associate Professor ($department)",
      joiningDateIso = joinDate,
      joiningSession = "FN",
      clinicalWardNote = rec.whyOptimalForHod,
      assignedLeaveItems = assignedItems
    )
  }

  fun fromAssignedDates(
    context: Context,
    title: String,
    startDateIso: String,
    endDateIso: String,
    totalDaysOff: Int,
    assignedItems: List<AssignedLeaveDayItem>,
    mode: OfficialDocumentMode = OfficialDocumentMode.FORMAL_LEAVE_APPLICATION
  ): OfficialDocumentRequest {
    val officerName = com.example.ui.HodProfileSettingsStore.getOfficerName(context)
    val designation = com.example.ui.HodProfileSettingsStore.getDesignation(context)
    val department = com.example.ui.HodProfileSettingsStore.getDepartment(context)
    val college = com.example.ui.HodProfileSettingsStore.getCollege(context)
    val ifhrmsId = com.example.ui.HodProfileSettingsStore.getIfhrmsId(context)
    val joinDate = JoiningReportAndShareGenerator.computeDefaultJoiningDateIso(endDateIso)
    val summaryMix = assignedItems
      .groupBy { normalizeCategoryCode(it.categoryCode) }
      .entries
      .joinToString(" + ") { (cat, list) -> "${list.size} $cat" }
      .ifBlank { "1 CL" }

    return OfficialDocumentRequest(
      mode = mode,
      officerName = officerName,
      designation = designation,
      department = department,
      institution = college,
      ifhrmsId = ifhrmsId,
      leaveTitle = title,
      leaveCategoryLabel = summaryMix,
      startDateIso = startDateIso,
      endDateIso = endDateIso,
      totalDaysCount = "$totalDaysOff Days",
      creditBreakdownSummary = summaryMix,
      relievingOfficerName = "Duty Assistant / Associate Professor ($department)",
      joiningDateIso = joinDate,
      joiningSession = "FN",
      clinicalWardNote = "OPD, Inpatient Ward Rounds & Emergency Duty coverage arranged.",
      assignedLeaveItems = assignedItems
    )
  }

  /**
   * Generates a crisp, ready-to-send WhatsApp / Clipboard memo tailored to the selected document mode.
   * For FORMAL_LEAVE_APPLICATION, returns the exact clean Leave Letter format so sharing to WhatsApp
   * sends the ready-to-submit leave letter directly.
   */
  fun generateWhatsAppMemoText(req: OfficialDocumentRequest): String {
    val dateRange = if (req.startDateIso == req.endDateIso) {
      formatDateFriendly(req.startDateIso)
    } else {
      "${formatDateFriendly(req.startDateIso)} → ${formatDateFriendly(req.endDateIso)}"
    }
    val joinDateStr = formatDateFriendly(
      req.joiningDateIso.ifBlank { JoiningReportAndShareGenerator.computeDefaultJoiningDateIso(req.endDateIso) }
    )

    return when (req.mode) {
      OfficialDocumentMode.FORMAL_LEAVE_APPLICATION -> generateFormalLetterBodyText(req)

      OfficialDocumentMode.CHARGE_HANDOVER_MEMO -> buildString {
        appendLine("*CLINICAL & WARD CHARGE-HANDOVER MEMO*")
        appendLine("*Dept. of ${req.department} • ${req.institution}*")
        appendLine("━━━━━━━━━━━━━━━━━━━━━━")
        appendLine("• *Handing Over Officer:* ${req.officerName} (${req.designation})")
        appendLine("• *Relieving Officer In-Charge:* ${req.relievingOfficerName}" +
          if (req.relievingContact.isNotBlank()) " (${req.relievingContact})" else "")
        appendLine("• *Coverage Dates:* $dateRange")
        appendLine("• *Leave Category:* ${req.leaveCategoryLabel}")
        appendLine("• *Handover Scope:* ${req.clinicalWardNote}")
        appendLine("• *Return to Duty:* $joinDateStr (${req.joiningSession})")
        if (req.sanctionOrderRef.isNotBlank()) {
          appendLine("• *Office / HOD Ref:* ${req.sanctionOrderRef}")
        }
        append("Kindly acknowledge clinical charge handover for the above period.")
      }

      OfficialDocumentMode.DUTY_JOINING_REPORT -> buildString {
        appendLine("*POST-LEAVE RETURN-TO-DUTY JOINING REPORT*")
        appendLine("*${req.institution}*")
        appendLine("━━━━━━━━━━━━━━━━━━━━━━")
        appendLine("• *Officer:* ${req.officerName} (${req.designation}, ${req.department})")
        if (req.ifhrmsId.isNotBlank()) appendLine("• *IFHRMS ID:* ${req.ifhrmsId}")
        appendLine("• *Joined Duty On:* $joinDateStr — *${req.joiningSession}* Session")
        appendLine("• *After Availing:* ${req.leaveTitle} ($dateRange)")
        if (req.pairedGhDateIso.isNotBlank()) {
          appendLine("• *Paired GH Duty Worked:* ${formatDateFriendly(req.pairedGhDateIso)}")
        }
        appendLine("• *Charge Taken Over From:* ${req.relievingOfficerName}")
        if (req.sanctionOrderRef.isNotBlank()) {
          appendLine("• *Sanction Ref:* ${req.sanctionOrderRef}")
        }
        append("Resumed full OPD, Ward & Academic duties. Kindly record in the Service Register / IFHRMS ledger.")
      }
    }
  }

  /**
   * Generates the formal leave letter body text matching the exact uploaded leave letter template:
   *  - Top Row: `Ref: ...../Psy/GECH/<YEAR>` on left, `Date: DD.MM.YYYY` & `Place: Perundurai` on right
   *  - Horizontal divider line across the header
   *  - `From` with indented bold `Dr. P. Kasikrishnaraja`, `Associate Professor, Department of Psychiatry`, etc.
   *  - `To` with indented bold `The Dean`, `Government Erode Medical College and Hospital`, etc.
   *  - Bold Subject line: `Sub. Request for ... - Reg.`
   *  - `Respected Sir/Madam,` + first-line indented body paragraph
   *  - Right-column left-aligned signature block (`Yours faithfully,`, `[Signature]`, bold Officer Name, Designation & Department)
   */
  fun generateFormalLetterBodyText(req: OfficialDocumentRequest): String {
    val todayDotStr = LocalDate.now().format(dotDateFmt)
    val leaveYear = req.startDateIso.trim().take(4).takeIf { it.length == 4 && it.all(Char::isDigit) }
      ?: LocalDate.now().year.toString()
    val refLine = req.sanctionOrderRef.takeIf { it.isNotBlank() } ?: "...../Psy/GECH/$leaveYear"
    val deptFull = formatDepartmentWithPrefix(req.department)
    val cleanInst = formatCleanInstitutionName(req.institution)
    val (subjectLine, bodyLeaveClause) = buildTemplateSubjectAndBodyClause(req)

    val dateRange = if (req.startDateIso == req.endDateIso) {
      formatDateFriendly(req.startDateIso)
    } else {
      "${formatDateFriendly(req.startDateIso)} to ${formatDateFriendly(req.endDateIso)}"
    }
    val joinDateStr = formatDateFriendly(
      req.joiningDateIso.ifBlank { JoiningReportAndShareGenerator.computeDefaultJoiningDateIso(req.endDateIso) }
    )
    val sessionLong = if (req.joiningSession == "AN") "Afternoon (A.N.)" else "Forenoon (F.N.)"

    return when (req.mode) {
      OfficialDocumentMode.FORMAL_LEAVE_APPLICATION -> buildString {
        appendLine("Ref: $refLine                  Date: $todayDotStr")
        appendLine("                                           Place: ${req.placeLine}")
        appendLine("────────────────────────────────────────────────────────────")
        appendLine()
        appendLine("From")
        appendLine("    ${req.officerName}")
        appendLine("    ${req.designation}, $deptFull")
        appendLine("    $cleanInst")
        appendLine("    ${req.districtLine}")
        appendLine()
        appendLine("To")
        appendLine("    The Dean")
        appendLine("    $cleanInst")
        appendLine("    ${req.districtLine}")
        appendLine()
        appendLine(subjectLine)
        appendLine()
        appendLine("Respected Sir/Madam,")
        appendLine()
        appendLine("      I request you to kindly grant me $bodyLeaveClause due to ${req.leaveReasonText.ifBlank { "personal reasons" }}. I will make the necessary arrangements to ensure that my duties are covered during my absence.")
        appendLine()
        appendLine()
        appendLine("                                    Yours faithfully,")
        appendLine()
        appendLine()
        appendLine("                                    [Signature]")
        appendLine("                                    ${req.officerName}")
        appendLine("                                    ${req.designation}, $deptFull")
      }.trimEnd()

      OfficialDocumentMode.CHARGE_HANDOVER_MEMO -> buildString {
        appendLine(req.mode.pdfHeaderTitle)
        appendLine("TAMIL NADU MEDICAL EDUCATION SERVICE")
        appendLine("══════════════════════════════════════════════")
        appendLine("Date: $todayDotStr")
        appendLine()
        appendLine("DEPARTMENT: $deptFull")
        appendLine("INSTITUTION: $cleanInst")
        appendLine()
        appendLine("1. Handing Over Medical Officer : ${req.officerName} (${req.designation})")
        appendLine("2. Relieving Medical Officer    : ${req.relievingOfficerName}" +
          if (req.relievingContact.isNotBlank()) " [Contact: ${req.relievingContact}]" else "")
        appendLine("3. Period of Charge Handover    : $dateRange (${req.totalDaysCount})")
        appendLine("4. Nature of Leave / Duty       : ${req.leaveTitle} (${req.creditBreakdownSummary})")
        appendLine("5. Scheduled Duty Resumption    : $joinDateStr ($sessionLong)")
        appendLine()
        appendLine("CLINICAL & ADMINISTRATIVE HANDOVER PARTICULARS:")
        appendLine("  ${req.clinicalWardNote}")
        appendLine("  All acute inpatient care plans, emergency call rosters, and statutory registers have been briefed to the relieving officer.")
        appendLine()
        appendLine("Handed Over By: ____________________ (${req.officerName})")
        appendLine("Taken Over By : ____________________ (${req.relievingOfficerName})")
        appendLine("Countersigned : ____________________ (Head of Department / Dean)")
      }.trim()

      OfficialDocumentMode.DUTY_JOINING_REPORT -> buildString {
        appendLine(req.mode.pdfHeaderTitle)
        appendLine("TAMIL NADU MEDICAL EDUCATION SERVICE")
        appendLine("══════════════════════════════════════════════")
        appendLine("Date: $joinDateStr")
        appendLine()
        appendLine("From:")
        appendLine("  ${req.officerName}")
        appendLine("  ${req.designation}, $deptFull")
        appendLine("  $cleanInst")
        appendLine()
        appendLine("To:")
        appendLine("  The Dean,")
        appendLine("  $cleanInst")
        appendLine("  ${req.districtLine}")
        appendLine()
        appendLine("Respected Sir/Madam,")
        appendLine()
        appendLine("Sub: Establishment – TN Medical Service – Return to duty after availing ${req.leaveTitle} – Joining Report submitted – Reg.")
        appendLine("Ref: ${req.sanctionOrderRef.ifBlank { "Leave Application & Sanction for $dateRange" }}")
        appendLine()
        appendLine("With reference to the above, I have the honour to report myself for duty on the $sessionLong of $joinDateStr after availing $bodyLeaveClause.")
        if (req.pairedGhDateIso.isNotBlank()) {
          appendLine("In-Lieu GH Duty Reference: Paired against Government Holiday duty performed on ${formatDotDate(req.pairedGhDateIso)}.")
        }
        appendLine()
        appendLine("I have assumed full clinical, OPD, inpatient ward, and administrative charges from ${req.relievingOfficerName}. Kindly accept my joining report and record the same in the Service Register / IFHRMS portal.")
        appendLine()
        appendLine("Yours faithfully,")
        appendLine()
        appendLine(req.officerName)
        appendLine("${req.designation}, $deptFull")
      }.trim()
    }
  }

  /**
   * Renders an authentic, print-ready A4 Official PDF Document.
   * When req.mode == FORMAL_LEAVE_APPLICATION, renders the EXACT clean white A4 Serif layout
   * matching the user's uploaded leave letter template image.
   */
  fun exportAndShareOfficialA4Pdf(
    context: Context,
    req: OfficialDocumentRequest
  ): Result<File> {
    return runCatching {
      val a4Width = 595
      val a4Height = 842

      val pdf = PdfDocument()
      val page = pdf.startPage(PdfDocument.PageInfo.Builder(a4Width, a4Height, 1).create())
      val canvas: Canvas = page.canvas

      if (req.mode == OfficialDocumentMode.FORMAL_LEAVE_APPLICATION) {
        drawExactTemplateLeaveLetterPdf(canvas, a4Width, a4Height, req)
      } else {
        drawAdministrativeMemoOrJoiningPdf(canvas, a4Width, a4Height, req)
      }

      pdf.finishPage(page)

      val exportDir = File(context.cacheDir, "exports").apply { if (!exists()) mkdirs() }
      val safeSlug = "${req.mode.name}_${req.startDateIso}".replace(Regex("[^a-zA-Z0-9_-]"), "_").take(48)
      val outFile = File(exportDir, "Casual_Leave_Letter_${safeSlug}.pdf")
      FileOutputStream(outFile).use { pdf.writeTo(it) }
      pdf.close()

      val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
      val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "${req.mode.title} — ${req.officerName} (${req.startDateIso})")
        putExtra(Intent.EXTRA_TEXT, generateFormalLetterBodyText(req))
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
      val chooser = Intent.createChooser(shareIntent, "Share / Print Official Leave Letter PDF").apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(chooser)
      outFile
    }
  }

  /**
   * Draws the exact clean A4 Leave Letter template matching the user's uploaded reference image:
   *  - Pure white A4 page, Georgia/Times Serif typography
   *  - Top-left: `Ref: ...../Psy/GECH/<YEAR>` | Top-right: `Date: DD.MM.YYYY` and `Place: Perundurai`
   *  - Crisp horizontal rule spanning from leftMargin to rightMargin below the header
   *  - Left: `From` (Bold), followed by indented (+28pt) Bold `Dr. P. Kasikrishnaraja` and regular address lines
   *  - Left: `To` (Bold), followed by indented (+28pt) Bold `The Dean` and regular institution lines
   *  - Bold Subject line: `Sub. Request for <dynamic assigned leave days & types> - Reg.`
   *  - `Respected Sir/Madam,` and first-line indented (+34pt) body paragraph
   *  - Right-column left-aligned sign-off block: `Yours faithfully,`, `[Signature]`, Bold Officer Name, and Designation/Dept
   */
  private fun drawExactTemplateLeaveLetterPdf(
    canvas: Canvas,
    a4Width: Int,
    a4Height: Int,
    req: OfficialDocumentRequest
  ) {
    // Pure white page background
    canvas.drawColor(Color.WHITE)

    val leftMargin = 62f
    val rightMargin = a4Width - 62f
    val indentedLeft = leftMargin + 28f
    val firstLineBodyIndent = 34f
    val contentWidth = rightMargin - leftMargin
    val lineHeight = 20f

    val serifRegular = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.rgb(15, 23, 42)
      textSize = 12f
      typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
    }
    val serifBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.rgb(15, 23, 42)
      textSize = 12.2f
      typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
    }
    val serifMuted = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.rgb(71, 85, 105)
      textSize = 12f
      typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
    }
    val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.rgb(30, 41, 59)
      strokeWidth = 1f
      style = Paint.Style.STROKE
    }

    val todayDotStr = LocalDate.now().format(dotDateFmt)
    val leaveYear = req.startDateIso.trim().take(4).takeIf { it.length == 4 && it.all(Char::isDigit) }
      ?: LocalDate.now().year.toString()
    val refLine = req.sanctionOrderRef.takeIf { it.isNotBlank() } ?: "...../Psy/GECH/$leaveYear"
    val deptFull = formatDepartmentWithPrefix(req.department)
    val cleanInst = formatCleanInstitutionName(req.institution)
    val (subjectLine, bodyLeaveClause) = buildTemplateSubjectAndBodyClause(req)

    // 1. Top Header Row: Left = Ref, Right = Date & Place
    var y = 80f
    serifRegular.textAlign = Paint.Align.LEFT
    canvas.drawText("Ref: $refLine", leftMargin, y, serifRegular)

    serifRegular.textAlign = Paint.Align.RIGHT
    canvas.drawText("Date: $todayDotStr", rightMargin, y, serifRegular)
    y += 18f
    canvas.drawText("Place: ${req.placeLine}", rightMargin, y, serifRegular)

    // Horizontal divider line directly under the header block
    y += 14f
    canvas.drawLine(leftMargin, y, rightMargin, y, rulePaint)

    // 2. From Block (Left-Aligned label, indented officer lines with bold name)
    serifRegular.textAlign = Paint.Align.LEFT
    serifBold.textAlign = Paint.Align.LEFT
    y += 30f
    canvas.drawText("From", leftMargin, y, serifBold)
    y += lineHeight + 2f
    canvas.drawText(req.officerName, indentedLeft, y, serifBold)
    y += lineHeight
    canvas.drawText("${req.designation}, $deptFull", indentedLeft, y, serifRegular)
    y += lineHeight
    canvas.drawText(cleanInst, indentedLeft, y, serifRegular)
    y += lineHeight
    canvas.drawText(req.districtLine, indentedLeft, y, serifRegular)

    // 3. To Block (Left-Aligned label, indented recipient lines with bold "The Dean")
    y += 28f
    canvas.drawText("To", leftMargin, y, serifBold)
    y += lineHeight + 2f
    canvas.drawText("The Dean", indentedLeft, y, serifBold)
    y += lineHeight
    canvas.drawText(cleanInst, indentedLeft, y, serifRegular)
    y += lineHeight
    canvas.drawText(req.districtLine, indentedLeft, y, serifRegular)

    // 4. Subject Line (Bold, Word-Wrapped)
    y += 32f
    y = drawWrappedParagraph(
      canvas = canvas,
      text = subjectLine,
      left = leftMargin,
      startY = y,
      maxWidth = contentWidth,
      lineSpacing = lineHeight,
      paint = serifBold,
      firstLineIndent = 0f
    )

    // 5. Salutation
    y += 14f
    canvas.drawText("Respected Sir/Madam,", leftMargin, y, serifRegular)

    // 6. Body Paragraph (First-line indented by +34pt as shown in reference template)
    y += 26f
    val bodyParagraph = "I request you to kindly grant me $bodyLeaveClause due to ${req.leaveReasonText.ifBlank { "personal reasons" }}. I will make the necessary arrangements to ensure that my duties are covered during my absence."
    y = drawWrappedParagraph(
      canvas = canvas,
      text = bodyParagraph,
      left = leftMargin,
      startY = y,
      maxWidth = contentWidth,
      lineSpacing = lineHeight + 2f,
      paint = serifRegular,
      firstLineIndent = firstLineBodyIndent
    )

    // 7. Bottom-Right Sign-off Block (Left-aligned within the right-hand signature column, matching reference image)
    val signatureColLeft = (a4Width * 0.485f).coerceAtMost(rightMargin - 210f)
    val sigStartY = maxOf(y + 44f, 500f).coerceAtMost(a4Height - 140f)
    serifRegular.textAlign = Paint.Align.LEFT
    serifBold.textAlign = Paint.Align.LEFT
    serifMuted.textAlign = Paint.Align.LEFT

    canvas.drawText("Yours faithfully,", signatureColLeft, sigStartY, serifRegular)
    val sigLabelY = sigStartY + 46f
    canvas.drawText("[Signature]", signatureColLeft, sigLabelY, serifMuted)
    val nameY = sigLabelY + lineHeight + 2f
    canvas.drawText(req.officerName, signatureColLeft, nameY, serifBold)
    val desigY = nameY + lineHeight
    canvas.drawText("${req.designation}, $deptFull", signatureColLeft, desigY, serifRegular)
  }

  private fun drawWrappedParagraph(
    canvas: Canvas,
    text: String,
    left: Float,
    startY: Float,
    maxWidth: Float,
    lineSpacing: Float,
    paint: Paint,
    firstLineIndent: Float = 0f
  ): Float {
    var y = startY
    val words = text.split(" ")
    var currentLine = ""
    var isFirstLine = true
    for (w in words) {
      val candidate = if (currentLine.isEmpty()) w else "$currentLine $w"
      val lineAvailableWidth = if (isFirstLine) (maxWidth - firstLineIndent) else maxWidth
      if (paint.measureText(candidate) <= lineAvailableWidth) {
        currentLine = candidate
      } else {
        val xPos = if (isFirstLine) (left + firstLineIndent) else left
        canvas.drawText(currentLine, xPos, y, paint)
        y += lineSpacing
        currentLine = w
        isFirstLine = false
      }
    }
    if (currentLine.isNotEmpty()) {
      val xPos = if (isFirstLine) (left + firstLineIndent) else left
      canvas.drawText(currentLine, xPos, y, paint)
      y += lineSpacing
    }
    return y
  }

  private fun drawAdministrativeMemoOrJoiningPdf(
    canvas: Canvas,
    a4Width: Int,
    a4Height: Int,
    req: OfficialDocumentRequest
  ) {
    val marginH = 38f
    val contentW = a4Width - (marginH * 2f)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val navyHeader = Color.rgb(10, 37, 64)
    val emeraldAccent = Color.rgb(5, 150, 105)
    val slateDark = Color.rgb(30, 41, 59)
    val slateMuted = Color.rgb(100, 116, 139)

    canvas.drawColor(Color.WHITE)

    paint.color = navyHeader
    canvas.drawRoundRect(RectF(marginH, 30f, a4Width - marginH, 106f), 10f, 10f, paint)
    paint.color = emeraldAccent
    canvas.drawRoundRect(RectF(marginH, 30f, a4Width - marginH, 36f), 4f, 4f, paint)

    val centerX = a4Width / 2f
    paint.textAlign = Paint.Align.CENTER
    paint.color = Color.WHITE
    paint.typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
    paint.textSize = 11.5f
    canvas.drawText(formatCleanInstitutionName(req.institution).uppercase(Locale.ENGLISH), centerX, 64f, paint)

    paint.color = Color.rgb(224, 242, 254)
    paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    paint.textSize = 10f
    canvas.drawText(req.mode.pdfHeaderTitle, centerX, 86f, paint)

    var y = 132f
    val bodyLines = generateFormalLetterBodyText(req).lines().drop(3)
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = slateDark
      textSize = 11f
      typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
    }
    val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.BLACK
      textSize = 11f
      typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
    }

    bodyLines.forEach { line ->
      if (line.isBlank()) {
        y += 12f
      } else {
        val activePaint = if (
          line.startsWith("Sub") ||
          line.startsWith("Ref:") ||
          line.startsWith("From") ||
          line.startsWith("To") ||
          line.startsWith("CLINICAL")
        ) boldPaint else bodyPaint
        y = drawWrappedParagraph(canvas, line, marginH + 4f, y, contentW - 8f, 17f, activePaint)
      }
    }

    paint.textAlign = Paint.Align.LEFT
    paint.color = slateMuted
    paint.textSize = 7.5f
    canvas.drawText(
      "TN MedLeave Pro • Official A4 Administrative Document (${req.mode.shortTab})",
      marginH,
      a4Height - 20f,
      paint
    )
  }
}

/**
 * Computes the single-card "Smart Today & Next Action" Command Deck state for the Overview dashboard
 * with zero-clutter auto-hide for resolved/empty alert slots.
 */
data class TodayCommandDeckState(
  val todayFormatted: String,
  val statusPillText: String,
  val statusHeadline: String,
  val statusSubtext: String,
  val isOnLeaveToday: Boolean,
  val isOnDutyToday: Boolean,
  val nextBridgeTitle: String,
  val nextBridgeWindowText: String,
  val nextBridgeDaysAway: Long,
  val nextBridgeTotalDaysOff: Int,
  val expiring2026QuotaText: String?, // auto-null when 0 expiring risk
  val expiringColAlertText: String?,  // auto-null when 0 expiring COLs
  val pendingPaperworkText: String?,  // auto-null when 0 pending paperwork
  val featuredCrossYearScenario: CrossYearBridgeScenario,
  val latestLeaveRecordForDoc: LeaveRecord?
)

object TodayCommandDeckEngine {

  private val isoFmt: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE
  private val headerDateFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, dd MMM yyyy", Locale.ENGLISH)

  fun evaluate(
    state: com.example.ui.LeaveUiState.Success,
    dutyShifts: List<com.example.data.DutyShift>,
    watchdog: ExpiryWatchdogSummary?,
    today: LocalDate = LocalDate.now()
  ): TodayCommandDeckState {
    val todayIso = today.format(isoFmt)
    val todayLeave = state.allRecords.firstOrNull {
      it.dateIso == todayIso &&
        it.category in setOf(
          LeaveCategory.CL,
          LeaveCategory.RH,
          LeaveCategory.COL,
          LeaveCategory.EL,
          LeaveCategory.ML,
          LeaveCategory.MATERNITY,
          LeaveCategory.PATERNITY,
          LeaveCategory.SCL
        )
    }
    val todayDuty = dutyShifts.firstOrNull { it.dateIso == todayIso }
    val todayGhRecord = state.allRecords.firstOrNull {
      it.dateIso == todayIso && (it.category == LeaveCategory.GH_WORKED || it.category == LeaveCategory.ON_DUTY)
    }

    val summary2027 = LeaveOptimizerEngine.computeYearSummary(state.allRecords, 2027L)
    val crossYearScenarios = CrossYearPongalBridgeEngine.buildCrossYearScenarios(
      summary2026 = state.summary2026,
      summary2027 = summary2027,
      allRecords = state.allRecords
    )
    val featuredCrossYear = crossYearScenarios.first()

    // Find next upcoming bridge from today
    val upcomingBridge = state.smartBridges
      .mapNotNull { b ->
        val start = runCatching { LocalDate.parse(b.startDateIso, isoFmt) }.getOrNull() ?: return@mapNotNull null
        if (!start.isBefore(today)) b to ChronoUnit.DAYS.between(today, start) else null
      }
      .minByOrNull { it.second }

    val nextTitle = upcomingBridge?.first?.title ?: featuredCrossYear.title
    val nextDaysAway = upcomingBridge?.second ?: runCatching {
      ChronoUnit.DAYS.between(today, LocalDate.parse(featuredCrossYear.startDateIso, isoFmt)).coerceAtLeast(0L)
    }.getOrDefault(14L)
    val nextDaysOff = upcomingBridge?.first?.totalDaysOff ?: featuredCrossYear.totalDaysOff
    val nextWindowText = upcomingBridge?.first?.let { "${it.startDateIso} → ${it.endDateIso}" }
      ?: "${featuredCrossYear.startDateIso} → ${featuredCrossYear.endDateIso}"

    val (statusPill, headline, subtext) = when {
      todayLeave != null -> Triple(
        "ON ${todayLeave.category.shortLabel} TODAY",
        "${todayLeave.category.fullTitle} Active Today",
        todayLeave.notes.ifBlank { "Tap '1-Tap Letter & Handover' below to share memo or prepare Joining Report." }
      )
      todayDuty != null -> Triple(
        "ROSTER DUTY TODAY",
        "${todayDuty.shiftTypeEnum.label} Scheduled",
        todayDuty.departmentNote.ifBlank { "Protected clinical duty shift active on your roster." }
      )
      todayGhRecord != null -> Triple(
        "HOSPITAL DUTY TODAY",
        "${todayGhRecord.category.fullTitle} Logged",
        todayGhRecord.notes.ifBlank { "Eligible for 180-day Compensatory Off (COL) pairing if GH Worked." }
      )
      else -> Triple(
        "CLINICAL DUTY • READY",
        "Next High-ROI Stretch: $nextTitle ($nextDaysOff Days Off)",
        if (nextDaysAway == 0L) "Window starts today ($nextWindowText)" else "Starts in $nextDaysAway days ($nextWindowText) • Tap Dec→Jan Planner to optimize."
      )
    }

    // Auto-hide alert rows: only populate if actionable
    val cl26Rem = state.summary2026.clRemaining
    val rh26Rem = state.summary2026.rhRemaining
    val expiring2026QuotaText = if (cl26Rem > 0.0 || rh26Rem > 0) {
      val clStr = if (cl26Rem % 1.0 == 0.0) cl26Rem.toInt().toString() else String.format(Locale.US, "%.1f", cl26Rem)
      "2026 Year-End Quota Left: $clStr CL + $rh26Rem RH (Use before Dec 31 via Cross-Year Bridge)"
    } else null

    val urgentCols = (watchdog?.criticalColCount ?: 0) + (watchdog?.expiringSoonColCount ?: 0)
    val freeCols = state.colGhAuditAllYears.availableUnusedGhCount
    val expiringColAlertText = when {
      urgentCols > 0 -> "$urgentCols GH Worked credit(s) approaching 180-day COL expiry — pair or carry into Jan Pongal!"
      freeCols > 0 -> "$freeCols Unclaimed GH Worked credit(s) ready for 180-day Cross-Year COL carryover"
      else -> null
    }

    val pendingPaperworkCount = watchdog?.paperworkAlerts?.size ?: 0
    val pendingPaperworkText = if (pendingPaperworkCount > 0) {
      "${watchdog?.paperworkAlerts?.firstOrNull()?.headline ?: "$pendingPaperworkCount leave entry awaiting HOD memo / joining report"}"
    } else null

    val latestLeaveForDoc = todayLeave ?: state.allRecords
      .filter {
        it.category in setOf(
          LeaveCategory.CL,
          LeaveCategory.RH,
          LeaveCategory.COL,
          LeaveCategory.EL,
          LeaveCategory.ML,
          LeaveCategory.MATERNITY,
          LeaveCategory.PATERNITY,
          LeaveCategory.SCL
        )
      }
      .maxByOrNull { it.dateIso }

    return TodayCommandDeckState(
      todayFormatted = today.format(headerDateFmt),
      statusPillText = statusPill,
      statusHeadline = headline,
      statusSubtext = subtext,
      isOnLeaveToday = todayLeave != null,
      isOnDutyToday = todayDuty != null || todayGhRecord != null,
      nextBridgeTitle = nextTitle,
      nextBridgeWindowText = nextWindowText,
      nextBridgeDaysAway = nextDaysAway,
      nextBridgeTotalDaysOff = nextDaysOff,
      expiring2026QuotaText = expiring2026QuotaText,
      expiringColAlertText = expiringColAlertText,
      pendingPaperworkText = pendingPaperworkText,
      featuredCrossYearScenario = featuredCrossYear,
      latestLeaveRecordForDoc = latestLeaveForDoc
    )
  }
}

/**
 * Single row in a structured Optimizer Schedule & Credit Allocation Table for WhatsApp & A4 PDF export.
 */
data class OptimizerTableRow(
  val index: Int,
  val dateIso: String,
  val dateShort: String,
  val dayShort: String,
  val statusTag: String,
  val creditCost: String,
  val particulars: String,
  val isFreeDay: Boolean
)

/**
 * Universal tabular representation of any Optimizer Card (Cross-Year Split-Quota Bridge,
 * M3 Selected Date Range Breakdown, Smart Leave Bridge, or AI Strategic Recommendation).
 */
data class OptimizerShareableCardTable(
  val cardTitle: String,
  val windowRangeText: String,
  val complianceBadgeText: String,
  val totalDaysOffText: String,
  val freeDaysText: String,
  val creditsUsedText: String,
  val efficiencyRoiText: String,
  val quotaMixSummary: String,
  val strategicNote: String,
  val rows: List<OptimizerTableRow>
)

/**
 * Formats any Optimizer card into:
 *  1. A crisp, visually aligned monospace WhatsApp Table (for instant visual scanning in chat).
 *  2. A print-ready, color-coded A4 Schedule Table PDF (via Android's native PdfDocument).
 */
object OptimizerTableShareEngine {

  private val isoFmt: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE
  private val shortDateFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("dd MMM ''yy", Locale.ENGLISH)
  private val dayShortFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH)

  private fun parseDateSafe(dateIso: String): LocalDate? =
    runCatching { LocalDate.parse(dateIso.trim().take(10), isoFmt) }.getOrNull()

  private fun formatShortDate(dateIso: String, fallback: String = dateIso): String {
    val parsed = parseDateSafe(dateIso) ?: return fallback.take(11)
    return parsed.format(shortDateFmt)
  }

  private fun formatDayShort(dateIso: String, fallbackLabel: String = ""): String {
    val parsed = parseDateSafe(dateIso)
    if (parsed != null) return parsed.format(dayShortFmt)
    return fallbackLabel.substringBefore(",").trim().take(3).ifBlank { "Day" }
  }

  /**
   * Builds a shareable table from a Cross-Year Dec 2026 -> Jan 2027 Pongal Bridge Scenario card.
   */
  fun fromCrossYearScenario(scenario: CrossYearBridgeScenario): OptimizerShareableCardTable {
    val cl26Str = if (scenario.dec2026ClBurn % 1.0 == 0.0) {
      scenario.dec2026ClBurn.toInt().toString()
    } else {
      String.format(Locale.US, "%.1f", scenario.dec2026ClBurn)
    }
    val cl27Str = if (scenario.jan2027ClDebit % 1.0 == 0.0) {
      scenario.jan2027ClDebit.toInt().toString()
    } else {
      String.format(Locale.US, "%.1f", scenario.jan2027ClDebit)
    }
    val totalCredits = scenario.totalLeaveCreditsSpent
    val totalCrStr = if (totalCredits % 1.0 == 0.0) {
      "${totalCredits.toInt()} Cr"
    } else {
      String.format(Locale.US, "%.1f Cr", totalCredits)
    }

    val mixParts = mutableListOf<String>()
    if (scenario.dec2026ClBurn > 0 || scenario.dec2026RhBurn > 0) {
      mixParts.add("2026 Burn: $cl26Str CL / ${scenario.dec2026RhBurn} RH")
    }
    if (scenario.carryoverColUsed > 0) {
      mixParts.add("180d COL Carryover: ${scenario.carryoverColUsed}d")
    }
    if (scenario.jan2027ClDebit > 0 || scenario.jan2027RhDebit > 0) {
      mixParts.add("2027 Debit: $cl27Str CL / ${scenario.jan2027RhDebit} RH")
    }

    val tableRows = scenario.dailySteps.mapIndexed { idx, step ->
      val yrSuffix = "'${step.yearBucket.toString().takeLast(2)}"
      val (tag, cost, isFree) = when (step.badgeType) {
        "GH" -> Triple("FREE GH", "0.0 Cr", true)
        "WEEKEND" -> Triple("WEEKEND", "0.0 Cr", true)
        "DUTY_ANCHOR" -> Triple("DUTY", "0.0 Cr", true)
        "RH" -> Triple("RH $yrSuffix", "1.0 Cr", false)
        "COL" -> Triple("COL 180d", "1.0 Cr", false)
        else -> Triple("CL $yrSuffix", "1.0 Cr", false)
      }
      OptimizerTableRow(
        index = idx + 1,
        dateIso = step.dateIso,
        dateShort = formatShortDate(step.dateIso),
        dayShort = formatDayShort(step.dateIso, step.dayLabel),
        statusTag = tag,
        creditCost = cost,
        particulars = step.description,
        isFreeDay = isFree
      )
    }

    return OptimizerShareableCardTable(
      cardTitle = scenario.title,
      windowRangeText = "${scenario.startDateIso} → ${scenario.endDateIso}",
      complianceBadgeText = scenario.ruleComplianceBadge,
      totalDaysOffText = "${scenario.totalDaysOff} Days",
      freeDaysText = "${scenario.freeHolidaysAndWeekends} Days",
      creditsUsedText = totalCrStr,
      efficiencyRoiText = "${scenario.roiMultiplier} ROI",
      quotaMixSummary = mixParts.joinToString(" • ").ifBlank { "Split-Quota Optimized" },
      strategicNote = scenario.whyCommonsenseSummary,
      rows = tableRows
    )
  }

  /**
   * Builds a shareable table from the M3 DateRangePicker Selected Range Breakdown card.
   */
  fun fromM3RangeBreakdown(
    startDateIso: String,
    endDateIso: String,
    totalDaysSelected: Int,
    freeHolidayOrWeekendDays: Int,
    leaveCreditsRequired: Int,
    efficiencyRatio: String,
    exceedsTenDayCap: Boolean,
    rows: List<OptimizerTableRow>
  ): OptimizerShareableCardTable {
    val clCount = rows.count { !it.isFreeDay && !it.statusTag.contains("RH") }
    val rhCount = rows.count { !it.isFreeDay && it.statusTag.contains("RH") }
    val mixParts = mutableListOf<String>()
    if (clCount > 0) mixParts.add("$clCount CL Bridge")
    if (rhCount > 0) mixParts.add("$rhCount RH/RL Credit")
    if (freeHolidayOrWeekendDays > 0) mixParts.add("$freeHolidayOrWeekendDays Free GH/Weekend")

    val complianceText = if (exceedsTenDayCap) {
      "Exceeds TN 10-Day Continuous Absence Cap ($totalDaysSelected Days)"
    } else {
      "TN Leave Rules 1933 Compliant • ≤10d Continuous Ceiling Verified"
    }

    return OptimizerShareableCardTable(
      cardTitle = "Holiday & Bridge Splicing Breakdown ($startDateIso → $endDateIso)",
      windowRangeText = "$startDateIso → $endDateIso",
      complianceBadgeText = complianceText,
      totalDaysOffText = "$totalDaysSelected Days",
      freeDaysText = "$freeHolidayOrWeekendDays Days",
      creditsUsedText = "$leaveCreditsRequired Cr",
      efficiencyRoiText = "$efficiencyRatio Yield",
      quotaMixSummary = mixParts.joinToString(" • ").ifBlank { "Zero-Debit Window" },
      strategicNote = "Day-by-Day Holiday & Bridge Splicing Breakdown generated from TN MedLeave Pro Optimizer Calendar.",
      rows = rows
    )
  }

  /**
   * Builds a shareable table from a SmartLeaveBridge card.
   */
  fun fromSmartLeaveBridge(bridge: SmartLeaveBridge): OptimizerShareableCardTable {
    val freeCount = bridge.dayByDayBreakdown.count {
      it.badgeType.uppercase(Locale.US) in setOf("GH", "WEEKEND")
    }
    val rows = bridge.dayByDayBreakdown.mapIndexed { idx, step ->
      val upper = step.badgeType.uppercase(Locale.US)
      val isFree = upper in setOf("GH", "WEEKEND")
      val tag = when (upper) {
        "GH" -> "FREE GH"
        "WEEKEND" -> "WEEKEND"
        "RH" -> "RH/RL"
        "COL" -> "COL 180d"
        else -> upper.take(8)
      }
      val cost = if (isFree) "0.0 Cr" else "1.0 Cr"
      val dayPart = step.dayLabel.substringBefore(",").trim().take(3)
      val datePart = step.dayLabel.substringAfter(",", step.dayLabel).trim().take(11)
      OptimizerTableRow(
        index = idx + 1,
        dateIso = bridge.startDateIso,
        dateShort = datePart.ifBlank { step.dayLabel.take(11) },
        dayShort = dayPart.ifBlank { "Day" },
        statusTag = tag,
        creditCost = cost,
        particulars = step.description,
        isFreeDay = isFree
      )
    }

    return OptimizerShareableCardTable(
      cardTitle = bridge.title,
      windowRangeText = "${bridge.startDateIso} → ${bridge.endDateIso}",
      complianceBadgeText = bridge.tnRuleComplianceNote,
      totalDaysOffText = "${bridge.totalDaysOff} Days",
      freeDaysText = "$freeCount Days",
      creditsUsedText = "${bridge.leaveCreditsRequired} Cr",
      efficiencyRoiText = "${bridge.efficiencyRatio}x Yield",
      quotaMixSummary = bridge.recommendedMix,
      strategicNote = bridge.tnRuleComplianceNote,
      rows = rows
    )
  }

  /**
   * Builds a shareable table from an AI Leave Recommendation card.
   */
  fun fromAiRecommendation(rec: AiLeaveRecommendation): OptimizerShareableCardTable {
    val freeCount = rec.dailyPlan.count {
      it.creditType.uppercase(Locale.US) in setOf("GH", "WEEKEND", "FREE", "DUTY")
    }
    val rows = rec.dailyPlan.mapIndexed { idx, step ->
      val upper = step.creditType.uppercase(Locale.US)
      val isFree = upper in setOf("GH", "WEEKEND", "FREE", "DUTY")
      val tag = when (upper) {
        "GH" -> "FREE GH"
        "WEEKEND" -> "WEEKEND"
        "RH" -> "RH/RL"
        "COL" -> "COL 180d"
        "HALF_CL" -> "0.5 CL"
        else -> upper.take(8)
      }
      val cost = when {
        isFree -> "0.0 Cr"
        upper == "HALF_CL" -> "0.5 Cr"
        else -> "1.0 Cr"
      }
      val dayPart = step.dayLabel.substringBefore(" ").trim().take(3)
      val datePart = step.dayLabel.substringAfter(" ", step.dayLabel).trim().take(11)
      OptimizerTableRow(
        index = idx + 1,
        dateIso = step.dayLabel,
        dateShort = datePart.ifBlank { step.dayLabel.take(11) },
        dayShort = dayPart.ifBlank { "Day" },
        statusTag = tag,
        creditCost = cost,
        particulars = step.description,
        isFreeDay = isFree
      )
    }

    val creditsFmt = if (rec.leaveCreditsUsed % 1.0 == 0.0) {
      "${rec.leaveCreditsUsed.toInt()} Cr"
    } else {
      String.format(Locale.US, "%.1f Cr", rec.leaveCreditsUsed)
    }

    return OptimizerShareableCardTable(
      cardTitle = rec.title,
      windowRangeText = "${rec.startDateIso} → ${rec.endDateIso}",
      complianceBadgeText = rec.tnRuleComplianceCheck,
      totalDaysOffText = "${rec.totalDaysOff} Days",
      freeDaysText = "$freeCount Days",
      creditsUsedText = creditsFmt,
      efficiencyRoiText = "${rec.efficiencyMultiplier}x ROI",
      quotaMixSummary = rec.creditMixSummary,
      strategicNote = rec.whyOptimalForHod,
      rows = rows
    )
  }

  /**
   * Formats the Optimizer card into a visually structured, monospace-aligned WhatsApp Table
   * so the user can scan dates, days, credit tags, costs, and holiday particulars immediately.
   */
  fun formatWhatsAppVisualTable(table: OptimizerShareableCardTable): String {
    return buildString {
      appendLine("*📊 TN MEDLEAVE PRO • OPTIMIZER SCHEDULE TABLE*")
      appendLine("*${table.cardTitle}*")
      appendLine("🗓️ *Window:* ${table.windowRangeText}")
      appendLine("✅ *Compliance:* ${table.complianceBadgeText}")
      appendLine()
      appendLine("```")
      appendLine("┌───────────────┬──────────────────┐")
      appendLine(String.format(Locale.US, "│ %-13s │ %-16s │", "Total Off", table.totalDaysOffText.take(16)))
      appendLine(String.format(Locale.US, "│ %-13s │ %-16s │", "Free GH/Wknd", table.freeDaysText.take(16)))
      appendLine(String.format(Locale.US, "│ %-13s │ %-16s │", "Credits Used", table.creditsUsedText.take(16)))
      appendLine(String.format(Locale.US, "│ %-13s │ %-16s │", "Efficiency", table.efficiencyRoiText.take(16)))
      appendLine("└───────────────┴──────────────────┘")
      appendLine("```")
      if (table.quotaMixSummary.isNotBlank()) {
        appendLine("🎯 *Quota Mix:* ${table.quotaMixSummary}")
      }
      appendLine()
      appendLine("*📋 DAY-BY-DAY HOLIDAY & BRIDGE TABLE*")
      appendLine("```")
      appendLine(String.format(Locale.US, "%-2s | %-10s | %-3s | %-8s | %-6s | %s", "#", "Date", "Day", "Tag", "Debit", "Particulars"))
      appendLine("---+------------+-----+----------+--------+-----------------------")
      table.rows.forEach { row ->
        val numStr = String.format(Locale.US, "%02d", row.index)
        val dateCol = row.dateShort.take(10).padEnd(10)
        val dayCol = row.dayShort.take(3).padEnd(3)
        val tagCol = row.statusTag.take(8).padEnd(8)
        val costCol = row.creditCost.take(6).padEnd(6)
        val partCol = row.particulars.take(26)
        appendLine("$numStr | $dateCol | $dayCol | $tagCol | $costCol | $partCol")
      }
      appendLine("```")
      if (table.strategicNote.isNotBlank()) {
        appendLine("💡 *Summary:* ${table.strategicNote}")
      }
    }.trim()
  }

  /**
   * Renders a high-contrast, color-coded A4 Schedule Table PDF for the Optimizer Card and launches Android's Share/Print sheet.
   */
  fun exportAndShareTablePdf(
    context: Context,
    table: OptimizerShareableCardTable
  ): Result<File> {
    return runCatching {
      val a4Width = 595
      val a4Height = 842
      val marginH = 32f
      val contentW = a4Width - (marginH * 2f)

      val pdf = PdfDocument()
      val page = pdf.startPage(PdfDocument.PageInfo.Builder(a4Width, a4Height, 1).create())
      val canvas: Canvas = page.canvas
      val paint = Paint(Paint.ANTI_ALIAS_FLAG)

      val navyDark = Color.rgb(15, 23, 42)
      val emeraldAccent = Color.rgb(5, 150, 105)
      val cyanAccent = Color.rgb(2, 132, 199)
      val goldAccent = Color.rgb(180, 83, 9)
      val slateDark = Color.rgb(30, 41, 59)
      val slateMuted = Color.rgb(100, 116, 139)
      val zebraEven = Color.rgb(248, 250, 252)
      val zebraOdd = Color.WHITE
      val borderLight = Color.rgb(203, 213, 225)

      // 1. Top Header Banner
      val headerRect = RectF(marginH, 28f, a4Width - marginH, 108f)
      paint.style = Paint.Style.FILL
      paint.color = navyDark
      canvas.drawRoundRect(headerRect, 10f, 10f, paint)

      paint.color = emeraldAccent
      canvas.drawRoundRect(RectF(marginH, 28f, a4Width - marginH, 34f), 4f, 4f, paint)

      paint.textAlign = Paint.Align.LEFT
      paint.color = Color.rgb(110, 231, 183)
      paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
      paint.textSize = 8.5f
      canvas.drawText("TN MEDLEAVE PRO • AI OPTIMIZER SCHEDULE & BRIDGE BREAKDOWN TABLE", marginH + 14f, 50f, paint)

      paint.color = Color.WHITE
      paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      paint.textSize = 13f
      canvas.drawText(table.cardTitle.take(62), marginH + 14f, 70f, paint)

      paint.color = Color.rgb(186, 230, 253)
      paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
      paint.textSize = 9f
      canvas.drawText("Window: ${table.windowRangeText}  •  ${table.complianceBadgeText.take(58)}", marginH + 14f, 88f, paint)

      // 2. 4-Column KPI Summary Strip
      var y = 120f
      val kpiItems = listOf(
        Triple("TOTAL OFF", table.totalDaysOffText, emeraldAccent),
        Triple("FREE GH / WKND", table.freeDaysText, goldAccent),
        Triple("CREDITS USED", table.creditsUsedText, cyanAccent),
        Triple("EFFICIENCY ROI", table.efficiencyRoiText, emeraldAccent)
      )
      val gap = 8f
      val boxW = (contentW - (gap * 3f)) / 4f
      val boxH = 48f

      kpiItems.forEachIndexed { idx, (label, value, accentColor) ->
        val left = marginH + idx * (boxW + gap)
        val rect = RectF(left, y, left + boxW, y + boxH)
        paint.style = Paint.Style.FILL
        paint.color = zebraEven
        canvas.drawRoundRect(rect, 8f, 8f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1f
        paint.color = borderLight
        canvas.drawRoundRect(rect, 8f, 8f, paint)
        paint.style = Paint.Style.FILL

        paint.textAlign = Paint.Align.CENTER
        val cx = left + (boxW / 2f)
        paint.color = slateMuted
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        paint.textSize = 7.8f
        canvas.drawText(label, cx, y + 18f, paint)

        paint.color = accentColor
        paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        paint.textSize = 12f
        canvas.drawText(value.take(14), cx, y + 36f, paint)
      }

      y += boxH + 10f

      // 3. Quota Mix Bar
      val mixRect = RectF(marginH, y, a4Width - marginH, y + 24f)
      paint.style = Paint.Style.FILL
      paint.color = Color.rgb(240, 253, 244)
      canvas.drawRoundRect(mixRect, 6f, 6f, paint)
      paint.style = Paint.Style.STROKE
      paint.color = Color.rgb(167, 243, 208)
      canvas.drawRoundRect(mixRect, 6f, 6f, paint)
      paint.style = Paint.Style.FILL

      paint.textAlign = Paint.Align.LEFT
      paint.color = emeraldAccent
      paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
      paint.textSize = 8.5f
      canvas.drawText("Quota Allocation Mix: ${table.quotaMixSummary.take(86)}", marginH + 10f, y + 15.5f, paint)

      y += 36f

      // 4. Structured Day-by-Day Table Header
      val colX = floatArrayOf(
        marginH,               // # (width 28)
        marginH + 28f,         // Date (width 76)
        marginH + 104f,        // Day (width 42)
        marginH + 146f,        // Tag (width 76)
        marginH + 222f,        // Debit (width 56)
        marginH + 278f         // Particulars (remaining width)
      )
      val tableRight = a4Width - marginH
      val headerH = 24f
      val tableHeaderRect = RectF(marginH, y, tableRight, y + headerH)
      paint.style = Paint.Style.FILL
      paint.color = navyDark
      canvas.drawRoundRect(tableHeaderRect, 6f, 6f, paint)

      paint.color = Color.WHITE
      paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      paint.textSize = 8.5f
      val headers = listOf("#", "DATE", "DAY", "QUOTA / TAG", "DEBIT", "HOLIDAY & BRIDGE PARTICULARS")
      headers.forEachIndexed { i, h ->
        canvas.drawText(h, colX[i] + 6f, y + 15.5f, paint)
      }

      y += headerH

      // 5. Table Rows
      val maxRows = table.rows.take(22)
      val rowH = 22f
      maxRows.forEachIndexed { idx, row ->
        val rowTop = y + (idx * rowH)
        val rowRect = RectF(marginH, rowTop, tableRight, rowTop + rowH)
        paint.style = Paint.Style.FILL
        paint.color = if (idx % 2 == 0) zebraOdd else zebraEven
        canvas.drawRect(rowRect, paint)

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 0.6f
        paint.color = borderLight
        canvas.drawRect(rowRect, paint)

        // Vertical column dividers
        for (c in 1 until colX.size) {
          canvas.drawLine(colX[c], rowTop, colX[c], rowTop + rowH, paint)
        }
        paint.style = Paint.Style.FILL

        val textY = rowTop + 14.5f
        paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        paint.textSize = 8.5f
        paint.color = slateMuted
        canvas.drawText(String.format(Locale.US, "%02d", row.index), colX[0] + 6f, textY, paint)

        paint.color = slateDark
        canvas.drawText(row.dateShort.take(11), colX[1] + 6f, textY, paint)
        canvas.drawText(row.dayShort.take(4), colX[2] + 6f, textY, paint)

        // Status Tag pill
        val tagColor = when {
          row.statusTag.contains("GH") -> goldAccent
          row.statusTag.contains("WEEKEND") -> emeraldAccent
          row.statusTag.contains("COL") -> cyanAccent
          row.statusTag.contains("RH") -> Color.rgb(13, 148, 136)
          else -> navyDark
        }
        paint.color = tagColor
        canvas.drawText(row.statusTag.take(10), colX[3] + 6f, textY, paint)

        paint.color = if (row.isFreeDay) emeraldAccent else cyanAccent
        canvas.drawText(row.creditCost.take(8), colX[4] + 6f, textY, paint)

        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        paint.color = slateDark
        canvas.drawText(row.particulars.take(48), colX[5] + 6f, textY, paint)
      }

      y += (maxRows.size * rowH) + 14f

      // 6. Strategic Rationale & Compliance Box
      if (y + 52f < a4Height - 30f) {
        val noteRect = RectF(marginH, y, tableRight, y + 46f)
        paint.style = Paint.Style.FILL
        paint.color = zebraEven
        canvas.drawRoundRect(noteRect, 6f, 6f, paint)
        paint.style = Paint.Style.STROKE
        paint.color = borderLight
        canvas.drawRoundRect(noteRect, 6f, 6f, paint)
        paint.style = Paint.Style.FILL

        paint.color = navyDark
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        paint.textSize = 8f
        canvas.drawText("STRATEGIC RATIONALE & STATUTORY COMPLIANCE (TN LEAVE RULES 1933 / FR ANNEXURE VII):", marginH + 10f, y + 15f, paint)

        paint.color = slateDark
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        paint.textSize = 8.2f
        canvas.drawText(table.strategicNote.take(105), marginH + 10f, y + 31f, paint)
      }

      // Footer
      val todayFmt = LocalDate.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH))
      paint.color = slateMuted
      paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
      paint.textSize = 7.5f
      canvas.drawText(
        "Generated by TN MedLeave Pro • Visual Optimizer Schedule Table • $todayFmt",
        marginH,
        a4Height - 18f,
        paint
      )

      pdf.finishPage(page)

      val exportDir = File(context.cacheDir, "exports").apply { if (!exists()) mkdirs() }
      val safeSlug = table.cardTitle.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(38)
      val outFile = File(exportDir, "TN_MedLeave_Table_${safeSlug}.pdf")
      FileOutputStream(outFile).use { pdf.writeTo(it) }
      pdf.close()

      val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
      val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "Optimizer Schedule Table — ${table.cardTitle}")
        putExtra(Intent.EXTRA_TEXT, formatWhatsAppVisualTable(table))
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
      val chooser = Intent.createChooser(shareIntent, "Share Optimizer Schedule Table PDF").apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(chooser)
      outFile
    }
  }
}

