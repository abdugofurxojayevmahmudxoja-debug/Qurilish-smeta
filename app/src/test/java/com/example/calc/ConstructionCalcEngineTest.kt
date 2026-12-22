package com.example.calc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ConstructionCalcEngineTest {

    @Test
    fun workedExample_180m2_45m3_siteMixed_matchesExactNumbers() {
        val result = ConstructionCalcEngine.calculateStandard(
            StandardCalcInputs(
                netWallAreaM2 = 180.0,
                concreteVolumeM3 = 45.0,
                concreteRoute = ConcreteRoute.SITE_MIXED,
                cementBagKg = 50.0,
                wastePct = 5.0
            )
        )

        val bricks = result.lineItems.first { it.lineItemId == "W4" }
        val mortar = result.lineItems.first { it.lineItemId == "W5" }
        val cement = result.lineItems.first { it.lineItemId == "F4a" }
        val sand = result.lineItems.first { it.lineItemId == "F4b" }
        val gravel = result.lineItems.first { it.lineItemId == "F4c" }

        assertEquals(27000.0, bricks.qNet!!, 0.0001)
        assertEquals(28350.0, bricks.qFinal!!, 0.0001)
        assertEquals(28350.0, bricks.qBuy!!, 0.0001)

        assertEquals(5.4, mortar.qNet!!, 0.0001)
        assertEquals(5.67, mortar.qFinal!!, 0.0001)
        assertEquals(UncertaintyTag.UNDER_REVIEW, mortar.uncertaintyTag)

        assertEquals(15750.0, cement.qNet!!, 0.0001)
        assertEquals(16537.5, cement.qFinal!!, 0.0001)
        assertEquals(331.0, cement.qBuy!!, 0.0001)

        assertEquals(24.75, sand.qNet!!, 0.0001)
        assertEquals(25.9875, sand.qFinal!!, 0.0001)

        assertEquals(38.25, gravel.qNet!!, 0.0001)
        assertEquals(40.1625, gravel.qFinal!!, 0.0001)

        // All prices missing -> [CHECK] propagation makes totals null
        assertNull(result.costSummary.materialsTotalUzs)
        assertNull(result.costSummary.grandTotalUzs)
    }

    @Test
    fun workedExample_readyMix_matchesExactNumber() {
        val result = ConstructionCalcEngine.calculateStandard(
            StandardCalcInputs(
                netWallAreaM2 = 180.0,
                concreteVolumeM3 = 45.0,
                concreteRoute = ConcreteRoute.READY_MIX,
                wastePct = 5.0
            )
        )
        val readyMix = result.lineItems.first { it.lineItemId == "F4d" }
        assertEquals(45.0, readyMix.qNet!!, 0.0001)
        assertEquals(47.25, readyMix.qFinal!!, 0.0001)
        assertEquals(47.25, readyMix.qBuy!!, 0.0001)
    }

    @Test
    fun roundUpBehavior_forBagsAndTruckloads() {
        val result = ConstructionCalcEngine.calculateStandard(
            StandardCalcInputs(
                netWallAreaM2 = 10.0,
                concreteVolumeM3 = 10.0,
                cementBagKg = 50.0,
                truckVolumeM3 = 10.0,
                wastePct = 5.0
            )
        )
        // Sand = 10 * 0.55 * 1.05 = 5.775 m3 -> ceil to 10 m3 truck = 10 m3
        val sand = result.lineItems.first { it.lineItemId == "F4b" }
        assertEquals(5.775, sand.qFinal!!, 0.0001)
        assertEquals(10.0, sand.qBuy!!, 0.0001)

        // Cement = 10 * 350 * 1.05 = 3675 kg -> 73.5 -> ceil = 74 bags
        val cement = result.lineItems.first { it.lineItemId == "F4a" }
        assertEquals(74.0, cement.qBuy!!, 0.0001)
    }

    @Test
    fun checkPropagation_oneMissingPriceMakesTotalNull() {
        val prices = mapOf(
            "W4" to LineItemPrice(unitPriceUzs = 1000.0, source = "manual"),
            "W5" to LineItemPrice(unitPriceUzs = 500000.0, source = "manual"),
            "F4d" to LineItemPrice(unitPriceUzs = null, source = "manual") // missing!
        )
        val result = ConstructionCalcEngine.calculateStandard(
            StandardCalcInputs(netWallAreaM2 = 10.0, concreteVolumeM3 = 5.0, concreteRoute = ConcreteRoute.READY_MIX),
            prices = prices
        )
        assertNull(result.costSummary.materialsTotalUzs)
        assertNull(result.costSummary.grandTotalUzs)
        assertTrue(result.costSummary.missingMaterialPriceCount >= 1)
    }

    @Test
    fun expiredPriceRevertsToCheck() {
        val now = 2_000_000_000L
        val expiredPrice = LineItemPrice(unitPriceUzs = 1200.0, validUntilEpochMs = now - 1000L)
        val validPrice = LineItemPrice(unitPriceUzs = 1200.0, validUntilEpochMs = now + 10000L)
        assertNull(expiredPrice.effectiveUnitPrice(now))
        assertEquals(1200.0, validPrice.effectiveUnitPrice(now)!!, 0.0001)
    }

    @Test
    fun varianceFlag_atExact10PctNotFlagged_above10PctFlagged() {
        val exact10 = VarianceCheck.evaluate(qUsed = 110.0, qFinal = 100.0, thresholdPct = 10.0)
        assertFalse(exact10.flagged)
        assertEquals(10.0, exact10.deltaPct, 0.0001)

        val above10 = VarianceCheck.evaluate(qUsed = 110.1, qFinal = 100.0, thresholdPct = 10.0)
        assertTrue(above10.flagged)

        val negativeAbove10 = VarianceCheck.evaluate(qUsed = 89.5, qFinal = 100.0, thresholdPct = 10.0)
        assertTrue(negativeAbove10.flagged)
    }

    @Test
    fun wasteFactor_variesCorrectly() {
        assertEquals(1.0, ConstructionCalcEngine.wasteFactor(0.0), 0.0001)
        assertEquals(1.05, ConstructionCalcEngine.wasteFactor(5.0), 0.0001)
        assertEquals(1.12, ConstructionCalcEngine.wasteFactor(12.0), 0.0001)
    }

    @Test
    fun detailedFoundationAndWall_computesFormulas() {
        val detail = ConstructionCalcEngine.calculateDetailed(
            DetailedCalcInputs(
                footprintLengthM = 12.0,
                footprintWidthM = 10.0,
                internalLoadWallLengthM = 14.0,
                wallHeightM = 3.0,
                footingWidthM = 0.6,
                footingHeightM = 0.4,
                plinthWidthM = 0.4,
                plinthHeightM = 0.5,
                longBarCount = 4,
                longBarDiameterMm = 12.0,
                lapFactor = 1.1
            )
        )
        val f0 = detail.lineItems.first { it.lineItemId == "F0" }
        val f3 = detail.lineItems.first { it.lineItemId == "F3" }
        val f5a = detail.lineItems.first { it.lineItemId == "F5a" }
        assertEquals(58.0, f0.qNet!!, 0.0001) // 2*(12+10)+14 = 58
        assertEquals(58.0 * (0.24 + 0.20), f3.qNet!!, 0.0001)
        assertNotNull(f5a.qFinal)
        assertTrue(ConstructionCalcEngine.rebarMassPerMeterKg(12.0) in 0.88..0.89)
    }

    @Test
    fun exportJson_followsContractSchema() {
        val result = ConstructionCalcEngine.calculateStandard(StandardCalcInputs())
        val json = ConstructionCalcEngine.exportLineItemsJson("proj_1", 1, result.lineItems)
        assertTrue(json.contains("\"line_item_id\": \"W4\""))
        assertTrue(json.contains("\"unit_price\": \"[CHECK]\""))
        assertTrue(json.contains("\"estimate_version\": 1"))
        assertTrue(json.contains("\"q_final\": 28350"))
    }
}
