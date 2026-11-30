package com.example.domain

import com.example.data.LeaveCategory
import com.example.data.LeaveRecord
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/**
 * Represents a structured Tamil Nadu Government Leave Rule definition under the
 * Tamil Nadu Leave Rules, 1933, TN Fundamental Rules (Annexure VII), and latest
 * Human Resources Management (HRM FR-III) Dept. G.O. amendments (2021–2026).
 */
data class TnLeaveRuleSpec(
  val category: LeaveCategory,
  val statutoryCitation: String,
  val annualEntitlementDesc: String,
  val maxAccumulationDays: Int?,
  val maxContinuousStretchDays: Int,
  val canCombineWithCasualLeave: Boolean,
  val canPrefixSuffixHolidays: Boolean,
  val interveningHolidaysCountAsLeave: Boolean,
  val expiryOrCarryForwardRule: String,
  val medicalOfficerSpecialClause: String
)

/**
 * Represents a Tamil Nadu Special Leave & Latest Amendment rule specification
 * (Maternity, Paternity, Miscarriage/MTP, Adoption, Surrogacy, Special CL,
 * EL Surrender Restoration G.O.Ms.No.35, COL 20d Cap, UEL-PA, Study Leave,
 * Special Disability Leave & FR 71 Medical Fitness).
 */
data class TnSpecialLeaveRuleSpec(
  val id: String,
  val title: String,
  val linkedCategory: LeaveCategory?,
  val goReference: String,
  val statutorySection: String,
  val entitlementBadge: String,
  val eligibilityCriteria: String,
  val payAndEncashmentRule: String,
  val combinationAndHolidayRule: String,
  val effectiveUpdateNote: String
)

/**
 * Result of validating a proposed leave spell against Tamil Nadu Government Leave Rules.
 */
data class TnRuleValidationResult(
  val isCompliant: Boolean,
  val category: LeaveCategory,
  val totalCalendarDays: Int,
  val netLeaveDebitedDays: Double,
  val prefixedSuffixedHolidayDays: Int,
  val interveningHolidayDays: Int,
  val statutoryReference: String,
  val violations: List<String>,
  val optimizationAdvice: String
)

/**
 * Multi-Year Service Account Balance for Earned Leave (EL), Medical Leave (ML),
 * and statutory limits under Tamil Nadu Leave Rules, 1933 & 2025–2026 G.O.s.
 */
data class TnServiceLeaveAccount(
  val elCreditedPerHalfYear: Int = 15,
  val elAnnualCredit: Int = 30,
  val elMaxAccumulationCap: Int = 240,
  val elMaxPerSpell: Int = 180,
  val elSurrenderEncashmentMaxDays: Int = 15,
  val elSurrenderRestoredEffectiveDate: String = "2025-10-01",
  val elTotalTaken2023To2026: Int,
  val mlCareerCeilingDays: Int = 540,
  val mlMaxWithoutMedicalBoardSingleSpell: Int = 60,
  val mlTotalTaken2023To2026: Int,
  val mlRemainingCareerQuota: Int,
  val clAnnualQuota: Int = 12,
  val clMaxTotalAbsenceStretchWithHolidays: Int = 10,
  val rhAnnualQuota: Int = 3,
  val colAnnualMaxDays: Int = 20,
  val colValidityMonthsFromDuty: Int = 6,
  val maternityMaxDays: Int = 365,
  val paternityMaxDays: Int = 15,
  val adoptionMaxDays: Int = 270
)

/**
 * Authoritative Business Logic Service defining the Tamil Nadu Government Leave Rules
 * (TN Leave Rules, 1933, TN Fundamental Rules Annexure VII, & HRM G.O.s through 2025–2026)
 * for validation, statutory audit, UI display, and Gemini AI guidance.
 */
object TamilNaduLeaveRulesService {

  // Statutory Constants (TN Leave Rules, 1933, Fundamental Rules & 2025–2026 Amendments)
  const val CL_ANNUAL_QUOTA_DAYS = 12
  const val CL_MAX_STRETCH_INCLUDING_HOLIDAYS = 10
  const val RH_ANNUAL_QUOTA_DAYS = 3
  const val COL_MAX_ANNUAL_DAYS = 20 // FR Annexure VII annual COL cap (20 days/calendar year)
  const val COL_EXPIRY_WINDOW_DAYS = 180 // 6 months validity from In-Lieu / GH Worked date
  const val EL_HALF_YEARLY_CREDIT_DAYS = 15 // Jan 1 & Jul 1 for Permanent Officers
  const val EL_ANNUAL_CREDIT_DAYS = 30
  const val EL_MAX_ACCUMULATION_CAP_DAYS = 240
  const val EL_MAX_CONTINUOUS_SPELL_DAYS = 180
  const val EL_SURRENDER_ENCASHMENT_MAX_DAYS = 15 // Restored w.e.f. 01.10.2025 (G.O.Ms.No.35)
  const val EL_SURRENDER_RESTORED_DATE_ISO = "2025-10-01"
  const val ML_MAX_CAREER_QUOTA_DAYS = 540 // 18 Months in entire service on full pay
  const val ML_MEDICAL_BOARD_THRESHOLD_DAYS = 60

  // Special Leave Statutory Constants (Latest TNFR & G.O.s)
  const val MATERNITY_MAX_DAYS = 365 // G.O.(Ms) No.84 (23.08.2021) + 2026 3rd-Child Parity
  const val MATERNITY_OVER_THREE_CHILDREN_DAYS = 84 // 12 weeks if >3 surviving children
  const val PATERNITY_MAX_DAYS = 15 // 2026 TN Amendment (<3 surviving children)
  const val PATERNITY_PRE_DELIVERY_DAYS = 15
  const val PATERNITY_POST_BIRTH_MONTHS = 6
  const val MISCARRIAGE_ABORTION_MAX_DAYS = 45 // 6 weeks (FR 101)
  const val ADOPTION_LEAVE_MAX_DAYS = 270 // FR 101(ab) / G.O.(Ms) No.150 P&AR (31.10.2018)
  const val SURROGACY_LEAVE_MAX_DAYS = 270 // TN Welfare Commissioning Mother Framework
  const val SCL_MALE_VASECTOMY_DAYS = 8 // FR 85 Ruling (3) & Annexure VII
  const val SCL_FEMALE_TUBECTOMY_DAYS = 20 // Non-puerperal tubectomy
  const val SCL_BLOOD_DONATION_DAYS = 1
  const val UEL_PA_MAX_SINGLE_SPELL_DAYS = 90
  const val UEL_PA_MAX_LIFETIME_DAYS = 180
  const val UEL_PA_RETIREMENT_ENCASHMENT_CAP_DAYS = 90 // 50% unused PA up to 90d under Rule 7(iii)

  private val ruleSpecs: Map<LeaveCategory, TnLeaveRuleSpec> = mapOf(
    LeaveCategory.CL to TnLeaveRuleSpec(
      category = LeaveCategory.CL,
      statutoryCitation = "TN Fundamental Rules, Annexure VII (Casual Leave Rules)",
      annualEntitlementDesc = "12 days per calendar year (Jan 1 – Dec 31); availed as full or ½ day (FN/AN).",
      maxAccumulationDays = CL_ANNUAL_QUOTA_DAYS,
      maxContinuousStretchDays = CL_MAX_STRETCH_INCLUDING_HOLIDAYS,
      canCombineWithCasualLeave = true,
      canPrefixSuffixHolidays = true,
      interveningHolidaysCountAsLeave = false,
      expiryOrCarryForwardRule = "Lapses automatically on December 31 if unavailed.",
      medicalOfficerSpecialClause = "Total absence (CL + RH + COL + prefixed/suffixed/intervening Govt Holidays & Sundays) MUST NOT exceed 10 days at a time. Cannot be combined with Earned Leave (EL), Medical Leave (ML), Maternity, or Paternity Leave."
    ),
    LeaveCategory.RH to TnLeaveRuleSpec(
      category = LeaveCategory.RH,
      statutoryCitation = "TN Fundamental Rules, Annexure VII & Annual TN G.O. on Restricted Holidays (RL)",
      annualEntitlementDesc = "3 days per calendar year chosen from the notified TN Restricted Holiday (RL) list.",
      maxAccumulationDays = RH_ANNUAL_QUOTA_DAYS,
      maxContinuousStretchDays = CL_MAX_STRETCH_INCLUDING_HOLIDAYS,
      canCombineWithCasualLeave = true,
      canPrefixSuffixHolidays = true,
      interveningHolidaysCountAsLeave = false,
      expiryOrCarryForwardRule = "Lapses on December 31 if unavailed.",
      medicalOfficerSpecialClause = "Treated akin to Casual Leave; can be combined with CL, COL, and Government Holidays subject to the 10-day total continuous absence ceiling."
    ),
    LeaveCategory.COL to TnLeaveRuleSpec(
      category = LeaveCategory.COL,
      statutoryCitation = "TN Fundamental Rules, Annexure VII (Compensatory Casual Leave / Turn Duty Rules)",
      annualEntitlementDesc = "1 day COL earned per declared Holiday / Turn Duty worked; capped at 20 days per calendar year.",
      maxAccumulationDays = COL_MAX_ANNUAL_DAYS,
      maxContinuousStretchDays = CL_MAX_STRETCH_INCLUDING_HOLIDAYS,
      canCombineWithCasualLeave = true,
      canPrefixSuffixHolidays = true,
      interveningHolidaysCountAsLeave = false,
      expiryOrCarryForwardRule = "Must be availed within 6 months (180 days) from the GH Worked / turn duty date; non-encashable.",
      medicalOfficerSpecialClause = "Maximum 20 COL days permitted per calendar year under TNFR. Every COL must pair 1-to-1 with a verified 'GH Worked' / 'In Lieu of' duty date and combined CL+RH+COL+holiday stretch stays <= 10 days."
    ),
    LeaveCategory.IN_LIEU to TnLeaveRuleSpec(
      category = LeaveCategory.IN_LIEU,
      statutoryCitation = "TN Medical Code & Turn Duty Register Rules",
      annualEntitlementDesc = "Records the exact holiday/weekend turn duty date cited when claiming a COL.",
      maxAccumulationDays = COL_MAX_ANNUAL_DAYS,
      maxContinuousStretchDays = 365,
      canCombineWithCasualLeave = true,
      canPrefixSuffixHolidays = true,
      interveningHolidaysCountAsLeave = false,
      expiryOrCarryForwardRule = "Valid for 6 months (180 days) from duty date for claiming COL.",
      medicalOfficerSpecialClause = "Must cross-verify 1-to-1 with the Hospital Duty Roster and GH Worked register."
    ),
    LeaveCategory.PL to TnLeaveRuleSpec(
      category = LeaveCategory.PL,
      statutoryCitation = "TN Public Holiday / Hospital Turn Permission Rules",
      annualEntitlementDesc = "Public Holiday off or compensatory holiday permission availed by clinical HOD/Faculty.",
      maxAccumulationDays = null,
      maxContinuousStretchDays = CL_MAX_STRETCH_INCLUDING_HOLIDAYS,
      canCombineWithCasualLeave = true,
      canPrefixSuffixHolidays = true,
      interveningHolidaysCountAsLeave = false,
      expiryOrCarryForwardRule = "Calendar year accounting.",
      medicalOfficerSpecialClause = "Can bridge weekends and RH/CL spells up to the 10-day continuous absence limit."
    ),
    LeaveCategory.GH_WORKED to TnLeaveRuleSpec(
      category = LeaveCategory.GH_WORKED,
      statutoryCitation = "TN Medical Service Hospital Holiday Duty & FR Annexure VII Rules",
      annualEntitlementDesc = "Hospital duty performed on a notified TN Government Holiday; generates 1 COL credit (up to 20/yr).",
      maxAccumulationDays = COL_MAX_ANNUAL_DAYS,
      maxContinuousStretchDays = 365,
      canCombineWithCasualLeave = true,
      canPrefixSuffixHolidays = true,
      interveningHolidaysCountAsLeave = false,
      expiryOrCarryForwardRule = "Generates 1 Compensatory Off (COL) credit valid for 6 months (180 days).",
      medicalOfficerSpecialClause = "Audited 1-to-1 against COL taken so every COL is backed by a verified GH Worked date."
    ),
    LeaveCategory.EL to TnLeaveRuleSpec(
      category = LeaveCategory.EL,
      statutoryCitation = "TN Leave Rules, 1933 (Rules 8–12) & G.O.(Ms) No. 35, HRM (FR-III), dt. 30.06.2025",
      annualEntitlementDesc = "15 days on Jan 1 & 15 days on Jul 1 (30d/yr). Up to 15d annual EL Surrender Encashment restored w.e.f. 01.10.2025.",
      maxAccumulationDays = EL_MAX_ACCUMULATION_CAP_DAYS,
      maxContinuousStretchDays = EL_MAX_CONTINUOUS_SPELL_DAYS,
      canCombineWithCasualLeave = false,
      canPrefixSuffixHolidays = true,
      interveningHolidaysCountAsLeave = true,
      expiryOrCarryForwardRule = "Accumulates up to 240 days (plus up to 15d/yr encashable surrender at 12-month interval w.e.f. Oct 1, 2025; Letter (Ms) 08.12.2025 quarterly block for 2020–2025 recruits).",
      medicalOfficerSpecialClause = "RULE 8 OPTIMIZATION & G.O.35 ENCASHMENT: Public holidays/weekends INSIDE an EL spell ARE debited from EL, whereas strictly prefixed/suffixed holidays are FREE. Periodical EL surrender (up to 15 days at 1/30th monthly pay/day) resumed Oct 1, 2025."
    ),
    LeaveCategory.ML to TnLeaveRuleSpec(
      category = LeaveCategory.ML,
      statutoryCitation = "TN Leave Rules, 1933 — Rule 15 & FR 71 (Unearned Leave on Medical Certificate)",
      annualEntitlementDesc = "Up to 540 days (18 months) lifetime on full pay for permanent officers (>=2 yrs service; slabs apply).",
      maxAccumulationDays = ML_MAX_CAREER_QUOTA_DAYS,
      maxContinuousStretchDays = EL_MAX_CONTINUOUS_SPELL_DAYS,
      canCombineWithCasualLeave = false,
      canPrefixSuffixHolidays = true,
      interveningHolidaysCountAsLeave = true,
      expiryOrCarryForwardRule = "Lifetime service ceiling of 540 days.",
      medicalOfficerSpecialClause = "Spells >60 days (or repeated short spells) require Regional Medical Board clearance, and rejoining from UEL-MC requires an FR 71 medical fitness certificate. Combinable with EL/Maternity, NEVER with CL/RH/COL."
    ),
    LeaveCategory.ON_DUTY to TnLeaveRuleSpec(
      category = LeaveCategory.ON_DUTY,
      statutoryCitation = "TN Fundamental Rules — Rule 9(6) (Other Duty / Official Deputations)",
      annualEntitlementDesc = "Treated as full duty for DME reviews, TN Dr. MGR Medical University exams, NMC inspections, and official conferences.",
      maxAccumulationDays = null,
      maxContinuousStretchDays = 365,
      canCombineWithCasualLeave = true,
      canPrefixSuffixHolidays = true,
      interveningHolidaysCountAsLeave = false,
      expiryOrCarryForwardRule = "No leave account debit.",
      medicalOfficerSpecialClause = "Requires official relieving/attendance certificate from DME / University / Dean."
    ),
    LeaveCategory.WEEK_OFF to TnLeaveRuleSpec(
      category = LeaveCategory.WEEK_OFF,
      statutoryCitation = "TN Hospital 24-Hour Call & Weekly Off Roster Rules",
      annualEntitlementDesc = "Scheduled weekly off following continuous hospital call duty.",
      maxAccumulationDays = null,
      maxContinuousStretchDays = 10,
      canCombineWithCasualLeave = true,
      canPrefixSuffixHolidays = true,
      interveningHolidaysCountAsLeave = false,
      expiryOrCarryForwardRule = "Must be availed in the same roster week.",
      medicalOfficerSpecialClause = "Does not debit CL or EL balance."
    ),
    LeaveCategory.MATERNITY to TnLeaveRuleSpec(
      category = LeaveCategory.MATERNITY,
      statutoryCitation = "TN Fundamental Rules — Rule 101(a), G.O.(Ms) No. 84 HRM (23.08.2021) & 2026 3rd-Child Parity Amendment",
      annualEntitlementDesc = "365 days (12 months) on full pay for 1st, 2nd & 3rd surviving child (2026 extension); 84 days (12 wks) if >3 surviving children; 45 days for miscarriage/MTP.",
      maxAccumulationDays = MATERNITY_MAX_DAYS,
      maxContinuousStretchDays = MATERNITY_MAX_DAYS,
      canCombineWithCasualLeave = false,
      canPrefixSuffixHolidays = true,
      interveningHolidaysCountAsLeave = true,
      expiryOrCarryForwardRule = "Not debited against EL/ML account. Also applies to non-permanent/newly appointed women staff (G.O.Ms.No.164).",
      medicalOfficerSpecialClause = "365-day span counts calendar days (intervening GH/weekends included); strictly prefixed/suffixed holidays extend total absence free. May be combined in continuation with EL/ML/UEL-PA on medical grounds."
    ),
    LeaveCategory.PATERNITY to TnLeaveRuleSpec(
      category = LeaveCategory.PATERNITY,
      statutoryCitation = "Tamil Nadu Fundamental Rules — 2026 Paternity Leave Amendment",
      annualEntitlementDesc = "15 days on full pay for married male TN Govt servants with fewer than 3 (<3) surviving children.",
      maxAccumulationDays = PATERNITY_MAX_DAYS,
      maxContinuousStretchDays = PATERNITY_MAX_DAYS,
      canCombineWithCasualLeave = false,
      canPrefixSuffixHolidays = true,
      interveningHolidaysCountAsLeave = true,
      expiryOrCarryForwardRule = "Must be availed starting up to 15 days before expected delivery OR within 6 months of actual childbirth; lapses if unused within window.",
      medicalOfficerSpecialClause = "Does NOT debit CL or EL balance. Intervening holidays fall inside the 15-day spell. Submit birth/EDD certificate through Dean/HOD office."
    ),
    LeaveCategory.ADOPTION to TnLeaveRuleSpec(
      category = LeaveCategory.ADOPTION,
      statutoryCitation = "TN FR 101(ab), G.O.(Ms) No. 150 P&AR (31.10.2018), G.O.(Ms) No. 2 SW&NMP (05.01.2018) & TN Surrogacy Welfare Parity",
      annualEntitlementDesc = "270 days full pay for female officers (<2 surviving children) legally adopting a child <1 yr old, or 270 days under TN commissioning-mother surrogacy parity.",
      maxAccumulationDays = ADOPTION_LEAVE_MAX_DAYS,
      maxContinuousStretchDays = ADOPTION_LEAVE_MAX_DAYS,
      canCombineWithCasualLeave = false,
      canPrefixSuffixHolidays = true,
      interveningHolidaysCountAsLeave = true,
      expiryOrCarryForwardRule = "Not debited against EL/ML account; availed in a continuous spell immediately following valid adoption/birth.",
      medicalOfficerSpecialClause = "Requires registered Adoption Deed / CARA order (or surrogacy birth/commissioning documentation) submitted via Head of Institution."
    ),
    LeaveCategory.SCL to TnLeaveRuleSpec(
      category = LeaveCategory.SCL,
      statutoryCitation = "TN Fundamental Rules — FR 85 Ruling (3) & Annexure VII (Special Casual Leave)",
      annualEntitlementDesc = "Separate from 12d CL: Male vasectomy 8d, Female tubectomy 20d (incl. <1yr temporary staff), Blood Donation 1d, Household Quarantine as notified.",
      maxAccumulationDays = SCL_FEMALE_TUBECTOMY_DAYS,
      maxContinuousStretchDays = SCL_FEMALE_TUBECTOMY_DAYS,
      canCombineWithCasualLeave = true,
      canPrefixSuffixHolidays = true,
      interveningHolidaysCountAsLeave = false,
      expiryOrCarryForwardRule = "Granted per qualifying event (no annual debit to 12d CL or EL).",
      medicalOfficerSpecialClause = "Unlike ordinary CL, Special CL CAN be combined with regular leave (EL/HPL) for family planning or quarantine escalation and does not consume your 12-day annual CL quota."
    ),
    LeaveCategory.UEL_PA to TnLeaveRuleSpec(
      category = LeaveCategory.UEL_PA,
      statutoryCitation = "Tamil Nadu Leave Rules, 1933 — Unearned Leave on Private Affairs & Rule 7(iii)",
      annualEntitlementDesc = "Approved probationers: up to 90 days at a stretch (max 180 days career; <=180d when combined with EL). 50% unused PA encashable at retirement (up to 90d).",
      maxAccumulationDays = UEL_PA_MAX_LIFETIME_DAYS,
      maxContinuousStretchDays = UEL_PA_MAX_SINGLE_SPELL_DAYS,
      canCombineWithCasualLeave = false,
      canPrefixSuffixHolidays = true,
      interveningHolidaysCountAsLeave = true,
      expiryOrCarryForwardRule = "Lifetime cap 180 days (first 90d after probation; balance 90d after 10 yrs service; 50% encashment up to 90d at retirement).",
      medicalOfficerSpecialClause = "Paid at half-average pay during service; however, at superannuation 50% of unused UEL-PA (up to 90 days) is encashable as lump-sum leave salary under Rule 7(iii)."
    )
  )

  private val specialLeaveRulesCatalog: List<TnSpecialLeaveRuleSpec> = listOf(
    TnSpecialLeaveRuleSpec(
      id = "maternity_365_2026",
      title = "Maternity Leave (1st, 2nd & 3rd Child Parity)",
      linkedCategory = LeaveCategory.MATERNITY,
      goReference = "G.O.(Ms) No. 84 HRM (23.08.2021) + 2026 3rd-Child Extension",
      statutorySection = "TN Fundamental Rules — FR 101(a)",
      entitlementBadge = "365 Days • Full Pay",
      eligibilityCriteria = "Permanent & non-permanent women TN Govt employees (incl. G.O.164 appointees) for up to 3 surviving children (3rd child parity extended in 2026). If >3 surviving children: 84 days (12 weeks).",
      payAndEncashmentRule = "100% full pay & allowances; does NOT debit EL or ML balance.",
      combinationAndHolidayRule = "365-day span counts calendar days; prefixed/suffixed GH & Sundays add free days. Combinable with EL/UEL-MC.",
      effectiveUpdateNote = "2026 Landmark Update: Full 365 days paid maternity leave extended to the 3rd child on par with 1st & 2nd children."
    ),
    TnSpecialLeaveRuleSpec(
      id = "paternity_15_2026",
      title = "Paternity Leave (TN Govt Male Employees)",
      linkedCategory = LeaveCategory.PATERNITY,
      goReference = "2026 TN State Paternity Leave Amendment",
      statutorySection = "TN Fundamental Rules (Paternity Rules)",
      entitlementBadge = "15 Days • Full Pay",
      eligibilityCriteria = "Married male Tamil Nadu Government servants with fewer than 3 (<3) surviving children.",
      payAndEncashmentRule = "100% full pay & allowances; separate from CL/EL balances.",
      combinationAndHolidayRule = "Avail starting up to 15 days before expected delivery date (EDD) OR within 6 months post-childbirth; non-convertible to cash.",
      effectiveUpdateNote = "2026 New Entitlement: Brings TN State male employees parity with structured 15-day pre/post-birth childcare window."
    ),
    TnSpecialLeaveRuleSpec(
      id = "miscarriage_mtp_45",
      title = "Miscarriage / Abortion / MTP Leave",
      linkedCategory = LeaveCategory.MATERNITY,
      goReference = "FR 101(a) Medical Termination & Miscarriage Provision",
      statutorySection = "TN Fundamental Rules — FR 101",
      entitlementBadge = "45 Days (6 Wks) • Full Pay",
      eligibilityCriteria = "Women TN Govt employees experiencing miscarriage, abortion, or lawful MTP; admissible IRRESPECTIVE of number of surviving children.",
      payAndEncashmentRule = "Full pay for up to 6 weeks (45 days) with Registered Medical Practitioner / Obstetric certificate.",
      combinationAndHolidayRule = "Not debited from EL/ML; combinable with EL or UEL-MC if extended recovery is medically certified.",
      effectiveUpdateNote = "Verified intact alongside the 365-day Maternity Leave provisions."
    ),
    TnSpecialLeaveRuleSpec(
      id = "adoption_270",
      title = "Child Adoption Special Leave",
      linkedCategory = LeaveCategory.ADOPTION,
      goReference = "G.O.(Ms) No. 150 P&AR (31.10.2018) & G.O.(Ms) No. 2 SW&NMP (05.01.2018)",
      statutorySection = "TN Fundamental Rules — FR 101(ab)",
      entitlementBadge = "270 Days • Full Pay",
      eligibilityCriteria = "Female TN Govt servants with fewer than 2 (<2) surviving children legally adopting a child below 1 year of age.",
      payAndEncashmentRule = "Full pay without debiting EL/ML balance; requires valid registered adoption deed / CARA order.",
      combinationAndHolidayRule = "Continuous spell from formal handover/adoption; combinable in continuation with EL/UEL.",
      effectiveUpdateNote = "Enhanced parity protection in Tamil Nadu service for adoptive mothers."
    ),
    TnSpecialLeaveRuleSpec(
      id = "surrogacy_270",
      title = "Surrogacy Maternity Leave (Commissioning Mother)",
      linkedCategory = LeaveCategory.ADOPTION,
      goReference = "TN State Women Employee Welfare Parity Framework",
      statutorySection = "TNFR Maternity & Childcare Welfare Extension",
      entitlementBadge = "270 Days • Full Pay",
      eligibilityCriteria = "Women TN Govt servants becoming mothers via lawful surrogacy (commissioning mother) meeting statutory child-count norms.",
      payAndEncashmentRule = "Full pay & service continuity without EL/ML debit; attach medical & surrogacy agreement records.",
      combinationAndHolidayRule = "Prefix/suffix GH permitted; combinable with EL/UEL-MC.",
      effectiveUpdateNote = "Distinguish TN State 270-day welfare norm from Central CCS 180-day surrogacy rules."
    ),
    TnSpecialLeaveRuleSpec(
      id = "el_surrender_go35_2025",
      title = "Earned Leave (EL) Surrender & Encashment Restoration",
      linkedCategory = LeaveCategory.EL,
      goReference = "G.O.(Ms) No. 35, HRM (FR-III) (30.06.2025) & Letter (Ms) 08.12.2025",
      statutorySection = "TN Leave Rules, 1933 — Rules 8–12",
      entitlementBadge = "15 Days / Yr • Encashable",
      eligibilityCriteria = "All permanent & eligible TN Govt employees. Suspended since Apr 2020; fully RESTORED w.e.f. October 1, 2025.",
      payAndEncashmentRule = "Surrender up to 15 days once every 12 months (or 30d/24m) at 1/30th monthly pay+DA per day. Recruits from 27.04.2020–30.09.2025 follow quarterly cycles per Dec 2025 HRM Letter.",
      combinationAndHolidayRule = "Requires sufficient EL balance (max accumulation 240d; +15d Jan 1 & Jul 1). Does NOT trigger Rule 8 intervening holiday loss because surrendered days are cashed out without absence.",
      effectiveUpdateNote = "Major 2025–2026 Restoration: Lifted the 5-year COVID EL surrender freeze effective Oct 1, 2025."
    ),
    TnSpecialLeaveRuleSpec(
      id = "scl_family_blood_quarantine",
      title = "Special Casual Leave (Sterilization, Blood & Quarantine)",
      linkedCategory = LeaveCategory.SCL,
      goReference = "FR 85 Ruling (3) & Annexure VII (Special CL)",
      statutorySection = "TN Fundamental Rules — FR 85",
      entitlementBadge = "8d M / 20d F / 1d Blood",
      eligibilityCriteria = "Male Vasectomy: 8 days; Female Non-Puerperal Tubectomy: 20 days (even for <1 yr temporary staff); Licensed Blood Donation: 1 day; Infectious Household Quarantine: per Medical Officer advisory.",
      payAndEncashmentRule = "Full pay; ZERO debit from your 12-day annual ordinary CL or EL balance.",
      combinationAndHolidayRule = "Special CL for family planning & quarantine CAN be combined with Earned Leave (EL) or regular leave.",
      effectiveUpdateNote = "Essential for clinical staff donating blood or undergoing family welfare procedures."
    ),
    TnSpecialLeaveRuleSpec(
      id = "col_20_cap_annex_vii",
      title = "Compensatory Off Leave (COL) Annual Ceiling & Expiry",
      linkedCategory = LeaveCategory.COL,
      goReference = "FR Annexure VII (Compensatory Holiday Rules)",
      statutorySection = "TN Fundamental Rules — Annexure VII",
      entitlementBadge = "Max 20d/Yr • 180d Valid",
      eligibilityCriteria = "1 day COL per declared Government Holiday / Turn Duty actually worked ('GH Worked' / 'In Lieu of').",
      payAndEncashmentRule = "Maximum 20 COL days per calendar year; CANNOT be encashed or accumulated across years beyond 6 months.",
      combinationAndHolidayRule = "Must be availed within 6 months (180 days) of duty date; combined CL+RH+COL+holidays stretch MUST NOT exceed 10 days.",
      effectiveUpdateNote = "Corrected annual ceiling is 20 days/calendar year (10 days applies to max continuous stretch)."
    ),
    TnSpecialLeaveRuleSpec(
      id = "uel_pa_rule7",
      title = "Unearned Leave on Private Affairs (UEL-PA) & Retirement Cash",
      linkedCategory = LeaveCategory.UEL_PA,
      goReference = "TN Leave Rules, 1933 — UEL-PA & Rule 7(iii)",
      statutorySection = "TN Leave Rules, 1933",
      entitlementBadge = "90d/Spell • 50% Ret. Cash",
      eligibilityCriteria = "Approved probationers: 90 days in first 10 yrs, up to 180 days lifetime; max 90 days per spell (or <=180d combined with EL).",
      payAndEncashmentRule = "Half-average pay while availed; 50% of unused UEL-PA (up to 90 days) is encashable at retirement under Rule 7(iii).",
      combinationAndHolidayRule = "Combinable with EL up to 180d total spell; intervening holidays inside UEL-PA debit UEL-PA.",
      effectiveUpdateNote = "Preserving unused UEL-PA adds up to 90 days cash value at superannuation."
    ),
    TnSpecialLeaveRuleSpec(
      id = "study_disability_fr71",
      title = "Study Leave (FR 84), Special Disability Leave (FR 83) & FR 71 Fitness",
      linkedCategory = LeaveCategory.ON_DUTY,
      goReference = "TN Fundamental Rules — FR 84, FR 83/83-A & FR 71",
      statutorySection = "TN Fundamental Rules",
      entitlementBadge = "Duty/Medical Protection",
      eligibilityCriteria = "Study Leave (FR 84) for approved PG/Super-Specialty/Research beneficial to TNMS; Special Disability Leave (FR 83) for injury/illness contracted in line of hospital duty.",
      payAndEncashmentRule = "Special Disability Leave is granted on medical board recommendation without debiting EL/ML. Rejoining after UEL-MC/illness requires FR 71 Fitness Certificate.",
      combinationAndHolidayRule = "FR 71 certificate from Authorized Medical Attendant / Board is mandatory before duty resumption.",
      effectiveUpdateNote = "Key statutory safeguard for Medical Officers in clinical/psychiatry duty."
    )
  )

  fun getAllRuleSpecs(): List<TnLeaveRuleSpec> = LeaveCategory.entries.mapNotNull { ruleSpecs[it] }

  fun getRuleSpec(category: LeaveCategory): TnLeaveRuleSpec =
    ruleSpecs[category] ?: ruleSpecs.getValue(LeaveCategory.CL)

  fun getAllSpecialLeaveRules(): List<TnSpecialLeaveRuleSpec> = specialLeaveRulesCatalog

  /**
   * Computes the officer's multi-year Earned Leave (EL) & Medical Leave (ML) service account
   * metrics across all recorded years alongside latest 2025–2026 statutory limits.
   */
  fun computeServiceLeaveAccount(allRecords: List<LeaveRecord>): TnServiceLeaveAccount {
    val elTotal = allRecords.count { it.category == LeaveCategory.EL }
    val mlTotal = allRecords.count { it.category == LeaveCategory.ML }
    return TnServiceLeaveAccount(
      elTotalTaken2023To2026 = elTotal,
      mlTotalTaken2023To2026 = mlTotal,
      mlRemainingCareerQuota = (ML_MAX_CAREER_QUOTA_DAYS - mlTotal).coerceAtLeast(0)
    )
  }

  /**
   * Validates any proposed leave spell (startDate .. endDate) for a specific `LeaveCategory`
   * against the Tamil Nadu Leave Rules, 1933, Fundamental Rules Annexure VII, & 2025–2026 G.O.s.
   */
  fun validateAndOptimizeLeaveSpell(
    category: LeaveCategory,
    startDateIso: String,
    endDateIso: String,
    pairedDutyDateIso: String = "",
    clRemainingInYear: Double = 3.0,
    rhRemainingInYear: Int = 2,
    colTakenInYear: Int = 0,
    survivingChildrenCount: Int = 0,
    isHalfDay: Boolean = false
  ): TnRuleValidationResult {
    val spec = getRuleSpec(category)
    return try {
      val fmt = DateTimeFormatter.ISO_LOCAL_DATE
      val start = LocalDate.parse(startDateIso, fmt)
      val end = LocalDate.parse(endDateIso, fmt)
      val spellYear = start.year

      if (end.isBefore(start)) {
        return TnRuleValidationResult(
          isCompliant = false,
          category = category,
          totalCalendarDays = 0,
          netLeaveDebitedDays = 0.0,
          prefixedSuffixedHolidayDays = 0,
          interveningHolidayDays = 0,
          statutoryReference = spec.statutoryCitation,
          violations = listOf("End date ($endDateIso) cannot be earlier than start date ($startDateIso)."),
          optimizationAdvice = "Select an end date on or after $startDateIso."
        )
      }

      val ghMap = TnHolidays2027Catalog.allSyncedPublicHolidays().associateBy { it.dateIso }
      val rhMap = TnHolidays2027Catalog.allSyncedRestrictedHolidays().associateBy { it.dateIso }

      fun isPublicHolidayOrWeekend(d: LocalDate): Boolean {
        val iso = d.format(fmt)
        return d.dayOfWeek == DayOfWeek.SATURDAY ||
          d.dayOfWeek == DayOfWeek.SUNDAY ||
          ghMap.containsKey(iso)
      }

      val totalDaysInSpell = ChronoUnit.DAYS.between(start, end).toInt() + 1

      // Count contiguous prefixed holidays/weekends immediately preceding `start`
      var prefixDays = 0
      var probeBefore = start.minusDays(1)
      while (isPublicHolidayOrWeekend(probeBefore) && prefixDays < 7) {
        prefixDays++
        probeBefore = probeBefore.minusDays(1)
      }

      // Count contiguous suffixed holidays/weekends immediately following `end`
      var suffixDays = 0
      var probeAfter = end.plusDays(1)
      while (isPublicHolidayOrWeekend(probeAfter) && suffixDays < 7) {
        suffixDays++
        probeAfter = probeAfter.plusDays(1)
      }

      var interveningHolidays = 0
      var workingDaysInSpell = 0
      var rhEligibleInSpell = 0
      var d = start
      while (!d.isAfter(end)) {
        val iso = d.format(fmt)
        if (isPublicHolidayOrWeekend(d)) {
          interveningHolidays++
        } else {
          workingDaysInSpell++
          if (rhMap.containsKey(iso)) {
            rhEligibleInSpell++
          }
        }
        d = d.plusDays(1)
      }

      val violations = mutableListOf<String>()
      val totalContinuousAbsence = totalDaysInSpell + prefixDays + suffixDays

      // Net leave debited calculation under TN Leave Rules:
      // - EL, ML, MATERNITY, PATERNITY, ADOPTION, UEL_PA: calendar days inside spell count (intervening holidays included).
      // - CL, RH, COL, SCL: public holidays/weekends are NOT debited as leave.
      val netDebited: Double = when {
        isHalfDay && totalDaysInSpell == 1 -> 0.5
        spec.interveningHolidaysCountAsLeave -> totalDaysInSpell.toDouble()
        else -> workingDaysInSpell.toDouble()
      }

      // Check 1: 10-Day Continuous Stretch Rule for CL / RH / COL / PL (Annexure VII)
      if (category in listOf(LeaveCategory.CL, LeaveCategory.RH, LeaveCategory.COL, LeaveCategory.PL)) {
        if (totalContinuousAbsence > CL_MAX_STRETCH_INCLUDING_HOLIDAYS) {
          violations.add(
            "Exceeds TN 10-Day Continuous Absence Rule (Annexure VII): Spell ($totalDaysInSpell days) + prefixed/suffixed holidays (${prefixDays + suffixDays} days) = $totalContinuousAbsence days (>10 days max)."
          )
        }
      }

      // Check 2: Annual CL Quota
      if (category == LeaveCategory.CL && netDebited > clRemainingInYear) {
        violations.add(
          "Insufficient $spellYear CL Balance: Requires $netDebited CL, but only $clRemainingInYear CL remaining out of $CL_ANNUAL_QUOTA_DAYS."
        )
      }

      // Check 3: Annual RH Eligibility & Quota
      if (category == LeaveCategory.RH) {
        if (totalDaysInSpell > rhRemainingInYear) {
          violations.add(
            "Insufficient $spellYear RH Balance: Requires $totalDaysInSpell RH, but only $rhRemainingInYear RH remaining out of $RH_ANNUAL_QUOTA_DAYS."
          )
        }
        if (totalDaysInSpell == 1 && !rhMap.containsKey(startDateIso)) {
          violations.add(
            "$startDateIso is not on the notified $spellYear Tamil Nadu Restricted Holiday (RL) list."
          )
        }
      }

      // Check 4: COL 20-Day Annual Ceiling + 6-Month (180-Day) Validity
      if (category == LeaveCategory.COL) {
        if (colTakenInYear + netDebited > COL_MAX_ANNUAL_DAYS) {
          violations.add(
            "Exceeds TNFR Annexure VII Annual COL Cap: $colTakenInYear + ${netDebited.toInt()} exceeds the $COL_MAX_ANNUAL_DAYS-day annual COL limit in $spellYear."
          )
        }
        if (pairedDutyDateIso.isNotBlank()) {
          try {
            val dutyDate = LocalDate.parse(pairedDutyDateIso, fmt)
            val gapDays = ChronoUnit.DAYS.between(dutyDate, start)
            if (gapDays < 0) {
              violations.add(
                "Invalid Pairing: COL date ($startDateIso) cannot precede GH Worked date ($pairedDutyDateIso)."
              )
            } else if (gapDays > COL_EXPIRY_WINDOW_DAYS) {
              violations.add(
                "TN Turn Duty Rule Warning: COL on $startDateIso is $gapDays days after GH Worked ($pairedDutyDateIso), exceeding the 6-month ($COL_EXPIRY_WINDOW_DAYS-day) validity window."
              )
            }
          } catch (_: Exception) {
          }
        }
      }

      // Check 5: Earned Leave (EL) 180-Day Single Spell Ceiling
      if (category == LeaveCategory.EL && totalDaysInSpell > EL_MAX_CONTINUOUS_SPELL_DAYS) {
        violations.add(
          "Exceeds TN Earned Leave Rule 8 ceiling of $EL_MAX_CONTINUOUS_SPELL_DAYS days at a stretch."
        )
      }

      // Check 6: Medical Leave (ML) 60-Day Medical Board Reference
      if (category == LeaveCategory.ML && totalDaysInSpell > ML_MEDICAL_BOARD_THRESHOLD_DAYS) {
        violations.add(
          "TN Medical Leave Rule 15 Note: UEL on Medical Certificate exceeding 60 days ($totalDaysInSpell days) requires clearance from the Regional Medical Board & FR 71 fitness to rejoin."
        )
      }

      // Check 7: Maternity Leave FR 101(a) (365d for 1st-3rd surviving child; 84d if >3 children)
      if (category == LeaveCategory.MATERNITY) {
        val allowedDays = if (survivingChildrenCount > 3) MATERNITY_OVER_THREE_CHILDREN_DAYS else MATERNITY_MAX_DAYS
        if (totalDaysInSpell > allowedDays) {
          violations.add(
            if (survivingChildrenCount > 3) {
              "TN FR 101(a) Limit: Maternity Leave for >3 surviving children is capped at $MATERNITY_OVER_THREE_CHILDREN_DAYS days (12 weeks); requested $totalDaysInSpell days."
            } else {
              "TN FR 101(a) Limit: Maternity Leave is capped at $MATERNITY_MAX_DAYS days (including 2026 3rd-child parity); requested $totalDaysInSpell days."
            }
          )
        }
      }

      // Check 8: Paternity Leave (15 days full pay; <3 surviving children)
      if (category == LeaveCategory.PATERNITY) {
        if (survivingChildrenCount >= 3) {
          violations.add(
            "TNFR 2026 Paternity Rule: Admissible only for married male employees with fewer than 3 (<3) surviving children."
          )
        }
        if (totalDaysInSpell > PATERNITY_MAX_DAYS) {
          violations.add(
            "TNFR 2026 Paternity Limit: Capped at $PATERNITY_MAX_DAYS days on full pay; requested $totalDaysInSpell days."
          )
        }
      }

      // Check 9: Child Adoption / Surrogacy Leave (270 days)
      if (category == LeaveCategory.ADOPTION && totalDaysInSpell > ADOPTION_LEAVE_MAX_DAYS) {
        violations.add(
          "TN FR 101(ab) Adoption / Surrogacy Limit: Capped at $ADOPTION_LEAVE_MAX_DAYS days on full pay; requested $totalDaysInSpell days."
        )
      }

      // Check 10: Special Casual Leave (SCL) ceiling check (20d tubectomy max)
      if (category == LeaveCategory.SCL && netDebited > SCL_FEMALE_TUBECTOMY_DAYS) {
        violations.add(
          "TN FR 85 Ruling (3): Standard Special CL sterilization cap is $SCL_MALE_VASECTOMY_DAYS days (male vasectomy) / $SCL_FEMALE_TUBECTOMY_DAYS days (female tubectomy); verify sanction order for quarantine."
        )
      }

      // Check 11: Unearned Leave on Private Affairs (UEL-PA) 90-day spell ceiling
      if (category == LeaveCategory.UEL_PA && totalDaysInSpell > UEL_PA_MAX_SINGLE_SPELL_DAYS) {
        violations.add(
          "TN Leave Rules 1933 UEL-PA Limit: Single spell cannot exceed $UEL_PA_MAX_SINGLE_SPELL_DAYS days (max $UEL_PA_MAX_LIFETIME_DAYS days lifetime / combined with EL)."
        )
      }

      // Build smart optimization advice
      val advice = buildString {
        when (category) {
          LeaveCategory.EL -> {
            if (interveningHolidays > 0) {
              append("💡 TN Earned Leave Optimizer Tip: Your EL spell ($startDateIso to $endDateIso) encloses $interveningHolidays weekend/GH day(s) debited from EL ($netDebited EL debited). Start on Monday or end on Friday to keep weekends prefixed/suffixed FREE! G.O.(Ms) No.35 restored 15d annual EL surrender encashment w.e.f. 01.10.2025.")
            } else {
              append("✅ Optimal EL Spell: Zero weekends/GH trapped inside the spell; ${prefixDays + suffixDays} adjacent holiday(s) prefixed/suffixed FREE! G.O.(Ms) No.35 restored 15d annual EL surrender encashment w.e.f. 01.10.2025.")
            }
          }
          LeaveCategory.ML -> {
            append("ℹ️ TN Medical Leave (UEL-MC) Rule 15 & FR 71: Debits $netDebited day(s) from your 540-day career ceiling. FR 71 fitness certificate is required on return; combinable with EL/Maternity, never with CL/RH/COL.")
          }
          LeaveCategory.CL, LeaveCategory.COL, LeaveCategory.RH -> {
            append("✅ Total absence is $totalContinuousAbsence days (including ${prefixDays + suffixDays + interveningHolidays} free weekend/GH days) for only $netDebited leave credit(s) debited.")
            if (category == LeaveCategory.COL) {
              append(" Remember TNFR caps COL at $COL_MAX_ANNUAL_DAYS days/year & 180-day expiry.")
            }
            if (rhEligibleInSpell > 0 && category != LeaveCategory.RH) {
              append(" Includes $rhEligibleInSpell notified Restricted Holiday(s) — consider using an RH credit instead of CL!")
            }
          }
          LeaveCategory.MATERNITY -> {
            append("🌸 FR 101(a) Maternity Leave: $totalDaysInSpell calendar days on full pay (0 debit to EL/ML). Extended to 365 days for 1st–3rd children under 2026 parity (Miscarriage/MTP: 45 days regardless of child count).")
          }
          LeaveCategory.PATERNITY -> {
            append("👶 TNFR 2026 Paternity Leave: $totalDaysInSpell / $PATERNITY_MAX_DAYS days on full pay (<3 surviving children). Must start within 15 days pre-EDD or 6 months post-birth; 0 debit to CL/EL.")
          }
          LeaveCategory.ADOPTION -> {
            append("🏡 FR 101(ab) Adoption / Surrogacy Leave: $totalDaysInSpell / $ADOPTION_LEAVE_MAX_DAYS days on full pay (0 debit to EL/ML). Attach CARA / Adoption Deed or Surrogacy birth record.")
          }
          LeaveCategory.SCL -> {
            append("🩺 FR 85 Special Casual Leave: Debits 0 days from your 12-day ordinary CL quota (Vasectomy 8d, Tubectomy 20d, Blood Donation 1d, or Quarantine). Combinable with EL/regular leave.")
          }
          LeaveCategory.UEL_PA -> {
            append("📋 TN UEL-PA Rule 7(iii): $totalDaysInSpell / $UEL_PA_MAX_SINGLE_SPELL_DAYS days spell ceiling. Preserving unused UEL-PA unlocks 50% retirement encashment (up to $UEL_PA_RETIREMENT_ENCASHMENT_CAP_DAYS days).")
          }
          else -> {
            append("Validated under ${spec.statutoryCitation}.")
          }
        }
      }

      TnRuleValidationResult(
        isCompliant = violations.isEmpty(),
        category = category,
        totalCalendarDays = totalContinuousAbsence,
        netLeaveDebitedDays = netDebited,
        prefixedSuffixedHolidayDays = prefixDays + suffixDays,
        interveningHolidayDays = interveningHolidays,
        statutoryReference = spec.statutoryCitation,
        violations = violations,
        optimizationAdvice = advice
      )
    } catch (e: Exception) {
      TnRuleValidationResult(
        isCompliant = false,
        category = category,
        totalCalendarDays = 0,
        netLeaveDebitedDays = 0.0,
        prefixedSuffixedHolidayDays = 0,
        interveningHolidayDays = 0,
        statutoryReference = spec.statutoryCitation,
        violations = listOf("Invalid date format. Use YYYY-MM-DD."),
        optimizationAdvice = ""
      )
    }
  }
}
