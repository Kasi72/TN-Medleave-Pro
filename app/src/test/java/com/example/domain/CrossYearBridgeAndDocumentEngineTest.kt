package com.example.domain

import com.example.data.LeaveRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CrossYearBridgeAndDocumentEngineTest {

  @Test
  fun crossYearScenarios_enforce10DayContinuousCeilingAndSplitQuotaAccounting() {
    val sampleRecords = listOf(
      // 8 CL used in 2026 -> 4 CL remaining in 2026
      LeaveRecord(id = "cl1", leaveType = "CL", dateIso = "2026-02-10", year = 2026L),
      LeaveRecord(id = "cl2", leaveType = "CL", dateIso = "2026-03-11", year = 2026L),
      LeaveRecord(id = "cl3", leaveType = "CL", dateIso = "2026-04-15", year = 2026L),
      LeaveRecord(id = "cl4", leaveType = "CL", dateIso = "2026-05-20", year = 2026L),
      LeaveRecord(id = "cl5", leaveType = "CL", dateIso = "2026-06-18", year = 2026L),
      LeaveRecord(id = "cl6", leaveType = "CL", dateIso = "2026-07-22", year = 2026L),
      LeaveRecord(id = "cl7", leaveType = "CL", dateIso = "2026-08-19", year = 2026L),
      LeaveRecord(id = "cl8", leaveType = "CL", dateIso = "2026-09-16", year = 2026L),
      // 1 Unclaimed GH Worked in late 2026 (eligible for 180-day COL carryover into Jan 2027)
      LeaveRecord(id = "gh1", leaveType = "GH_WORKED", dateIso = "2026-10-20", year = 2026L, pairedDateIso = "")
    )

    val summary2026 = LeaveOptimizerEngine.computeYearSummary(sampleRecords, 2026L)
    val summary2027 = LeaveOptimizerEngine.computeYearSummary(sampleRecords, 2027L)

    val scenarios = CrossYearPongalBridgeEngine.buildCrossYearScenarios(
      summary2026 = summary2026,
      summary2027 = summary2027,
      allRecords = sampleRecords,
      weekendPolicy = WeekendPolicy.SECOND_SATURDAY_AND_SUNDAY
    )

    assertEquals(4, scenarios.size)
    // Every scenario must strictly obey the 10-day continuous absence ceiling
    scenarios.forEach { scen ->
      assertTrue(
        "Scenario ${scen.id} exceeded 10-day ceiling: ${scen.maxContinuousStretchDays}",
        scen.isTenDayCompliant && scen.maxContinuousStretchDays <= 10
      )
    }

    // Verify Scenario 1 burns remaining 2026 quota before Dec 31
    val xmasScenario = scenarios.first { it.id == "cross_year_xmas_newyear_2026_2027" }
    assertTrue(xmasScenario.dec2026ClBurn > 0.0 || xmasScenario.dec2026RhBurn > 0)

    // Verify Scenario 2 (Grand Pongal 9-Day) uses 180d carryover COL or 2027 RH/CL
    val pongal9d = scenarios.first { it.id == "cross_year_grand_pongal_9d_2027" }
    assertEquals(9, pongal9d.totalDaysOff)
    assertTrue(pongal9d.carryoverColUsed >= 1 || pongal9d.jan2027RhDebit >= 1)

    // Verify Scenario 4 inserts a mandatory duty anchor day to keep a 12-day calendar window <= 10 continuous days
    val anchorCombo = scenarios.first { it.id == "cross_year_ten_day_anchor_combo_26_27" }
    assertEquals("2027-01-02", anchorCombo.mandatoryAnchorDutyDateIso)
    assertTrue(anchorCombo.maxContinuousStretchDays <= 10)
  }

  @Test
  fun officialDocumentEngine_generatesWhatsAppMemoAndFormalLetterAcrossAllThreeModes() {
    val baseReq = OfficialDocumentRequest(
      mode = OfficialDocumentMode.FORMAL_LEAVE_APPLICATION,
      officerName = "Dr. Kasi, M.D. (Psychiatry)",
      designation = "Professor & HOD",
      department = "Psychiatry",
      institution = "Government Erode Medical College & Hospital",
      ifhrmsId = "TNMS-2026-PSY",
      leaveTitle = "Grand Pongal 9-Day Festival Stretch",
      leaveCategoryLabel = "Cross-Year Split-Quota Leave",
      startDateIso = "2027-01-09",
      endDateIso = "2027-01-17",
      totalDaysCount = "9 Days",
      creditBreakdownSummary = "180d COL Carryover: 1 COL + 2027 Debit: 1 RH + 2 CL",
      pairedGhDateIso = "2026-11-08",
      relievingOfficerName = "Dr. Aravind (Assoc. Prof)",
      joiningDateIso = "2027-01-18",
      joiningSession = "FN"
    )

    OfficialDocumentMode.entries.forEach { mode ->
      val req = baseReq.copy(mode = mode)
      val waMemo = OfficialLeaveDocumentEngine.generateWhatsAppMemoText(req)
      val formalBody = OfficialLeaveDocumentEngine.generateFormalLetterBodyText(req)

      assertTrue(waMemo.contains("Dr. Kasi"))
      assertTrue(waMemo.contains("Dr. Aravind"))
      assertTrue(formalBody.contains(mode.pdfHeaderTitle))
      assertTrue(formalBody.contains("Government Erode Medical College & Hospital"))
    }
  }

  @Test
  fun optimizerTableShareEngine_formatsCleanWhatsAppVisualTableForCrossYearAndRangeCards() {
    val sampleRecords = listOf(
      LeaveRecord(id = "gh1", leaveType = "GH_WORKED", dateIso = "2026-10-20", year = 2026L, pairedDateIso = "")
    )
    val summary2026 = LeaveOptimizerEngine.computeYearSummary(sampleRecords, 2026L)
    val summary2027 = LeaveOptimizerEngine.computeYearSummary(sampleRecords, 2027L)
    val scenarios = CrossYearPongalBridgeEngine.buildCrossYearScenarios(
      summary2026 = summary2026,
      summary2027 = summary2027,
      allRecords = sampleRecords
    )

    val xmasTable = OptimizerTableShareEngine.fromCrossYearScenario(scenarios.first())
    val waText = OptimizerTableShareEngine.formatWhatsAppVisualTable(xmasTable)

    assertTrue(waText.contains("OPTIMIZER SCHEDULE TABLE"))
    assertTrue(waText.contains("DAY-BY-DAY HOLIDAY & BRIDGE TABLE"))
    assertTrue(waText.contains("Total Off"))
    assertTrue(waText.contains("Free GH/Wknd"))
    assertTrue(waText.contains("Credits Used"))
    assertTrue(waText.contains("Efficiency"))
    assertTrue(waText.contains("24 Dec '26"))
  }
}

