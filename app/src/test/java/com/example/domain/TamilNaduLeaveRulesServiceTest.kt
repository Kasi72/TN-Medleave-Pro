package com.example.domain

import com.example.data.LeaveCategory
import com.example.data.LeaveRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TamilNaduLeaveRulesServiceTest {

  @Test
  fun `COL rule spec reflects 20 days annual ceiling and 180 day validity`() {
    val colSpec = TamilNaduLeaveRulesService.getRuleSpec(LeaveCategory.COL)
    assertEquals(20, TamilNaduLeaveRulesService.COL_MAX_ANNUAL_DAYS)
    assertEquals(20, colSpec.maxAccumulationDays)
    assertEquals(10, colSpec.maxContinuousStretchDays)
    assertEquals(180, TamilNaduLeaveRulesService.COL_EXPIRY_WINDOW_DAYS)

    val exceedCapResult = TamilNaduLeaveRulesService.validateAndOptimizeLeaveSpell(
      category = LeaveCategory.COL,
      startDateIso = "2026-12-07",
      endDateIso = "2026-12-07",
      colTakenInYear = 20
    )
    assertFalse(exceedCapResult.isCompliant)
    assertTrue(exceedCapResult.violations.any { it.contains("20-day annual COL limit") })
  }

  @Test
  fun `EL rule spec reflects restored 15-day surrender under GO 35 and Rule 8 intervening debit`() {
    val elSpec = TamilNaduLeaveRulesService.getRuleSpec(LeaveCategory.EL)
    assertEquals(15, TamilNaduLeaveRulesService.EL_SURRENDER_ENCASHMENT_MAX_DAYS)
    assertEquals("2025-10-01", TamilNaduLeaveRulesService.EL_SURRENDER_RESTORED_DATE_ISO)
    assertTrue(elSpec.statutoryCitation.contains("G.O.(Ms) No. 35"))
    assertTrue(elSpec.interveningHolidaysCountAsLeave)

    val account = TamilNaduLeaveRulesService.computeServiceLeaveAccount(
      listOf(
        LeaveRecord(id = "el1", leaveType = "EL", dateIso = "2026-06-01", year = 2026L),
        LeaveRecord(id = "ml1", leaveType = "ML", dateIso = "2026-06-02", year = 2026L)
      )
    )
    assertEquals(15, account.elSurrenderEncashmentMaxDays)
    assertEquals("2025-10-01", account.elSurrenderRestoredEffectiveDate)
    assertEquals(20, account.colAnnualMaxDays)
    assertEquals(365, account.maternityMaxDays)
    assertEquals(15, account.paternityMaxDays)
  }

  @Test
  fun `Maternity Leave allows 365 days up to 3rd child and caps above 3 children at 84 days`() {
    val thirdChildOk = TamilNaduLeaveRulesService.validateAndOptimizeLeaveSpell(
      category = LeaveCategory.MATERNITY,
      startDateIso = "2026-01-01",
      endDateIso = "2026-12-31", // 365 calendar days
      survivingChildrenCount = 2 // expecting 3rd child
    )
    assertTrue(thirdChildOk.isCompliant)
    assertEquals(365.0, thirdChildOk.netLeaveDebitedDays, 0.01)

    val fourthChildOverLimit = TamilNaduLeaveRulesService.validateAndOptimizeLeaveSpell(
      category = LeaveCategory.MATERNITY,
      startDateIso = "2026-01-01",
      endDateIso = "2026-04-10", // 100 days (>84d for >3 surviving children)
      survivingChildrenCount = 4
    )
    assertFalse(fourthChildOverLimit.isCompliant)
    assertTrue(fourthChildOverLimit.violations.any { it.contains("84 days") })
  }

  @Test
  fun `Paternity Leave enforces 15-day max and fewer than 3 surviving children`() {
    val validPaternity = TamilNaduLeaveRulesService.validateAndOptimizeLeaveSpell(
      category = LeaveCategory.PATERNITY,
      startDateIso = "2026-12-01",
      endDateIso = "2026-12-15",
      survivingChildrenCount = 1
    )
    assertTrue(validPaternity.isCompliant)
    assertEquals(15.0, validPaternity.netLeaveDebitedDays, 0.01)

    val overDays = TamilNaduLeaveRulesService.validateAndOptimizeLeaveSpell(
      category = LeaveCategory.PATERNITY,
      startDateIso = "2026-12-01",
      endDateIso = "2026-12-20",
      survivingChildrenCount = 1
    )
    assertFalse(overDays.isCompliant)

    val threeOrMoreChildren = TamilNaduLeaveRulesService.validateAndOptimizeLeaveSpell(
      category = LeaveCategory.PATERNITY,
      startDateIso = "2026-12-01",
      endDateIso = "2026-12-10",
      survivingChildrenCount = 3
    )
    assertFalse(threeOrMoreChildren.isCompliant)
    assertTrue(threeOrMoreChildren.violations.any { it.contains("fewer than 3") })
  }

  @Test
  fun `Special leave catalog covers all TN 2025-2026 rules including Miscarriage, Adoption, Surrogacy, SCL, and UEL-PA`() {
    val specialIds = TamilNaduLeaveRulesService.getAllSpecialLeaveRules().map { it.id }.toSet()
    assertTrue("maternity_365_2026" in specialIds)
    assertTrue("paternity_15_2026" in specialIds)
    assertTrue("miscarriage_mtp_45" in specialIds)
    assertTrue("adoption_270" in specialIds)
    assertTrue("surrogacy_270" in specialIds)
    assertTrue("el_surrender_go35_2025" in specialIds)
    assertTrue("scl_family_blood_quarantine" in specialIds)
    assertTrue("col_20_cap_annex_vii" in specialIds)
    assertTrue("uel_pa_rule7" in specialIds)
    assertTrue("study_disability_fr71" in specialIds)

    val uelPaOverSpell = TamilNaduLeaveRulesService.validateAndOptimizeLeaveSpell(
      category = LeaveCategory.UEL_PA,
      startDateIso = "2026-01-01",
      endDateIso = "2026-04-15"
    )
    assertFalse(uelPaOverSpell.isCompliant)
    assertTrue(uelPaOverSpell.violations.any { it.contains("90 days") })
  }
}
