package com.example.calc

import kotlin.math.abs

enum class BrickThickness(val label: String, val defaultNormRef: String?, val verifyTag: Boolean) {
    ONE("1 brick", null, true),
    ONE_AND_HALF("1.5 bricks", "N1", false),
    TWO("2 bricks", null, true)
}

enum class ConcreteRoute(val label: String) {
    SITE_MIXED("site_mixed"),
    READY_MIX("ready_mix")
}

enum class UncertaintyTag {
    NONE,
    VERIFY,
    NORM_NEEDED,
    UNDER_REVIEW
}

data class CalcNorm(
    val code: String,
    val description: String,
    val value: Double,
    val unit: String,
    val appliesTo: String,
    val underReview: Boolean = false,
    val reviewNote: String = ""
)

data class WallOpening(
    val id: String,
    val label: String,
    val group: String, // "ext" | "int" | "part"
    val widthM: Double,
    val heightM: Double,
    val count: Int,
    val lintelsPerOpening: Int = 1
) {
    val totalAreaM2: Double get() = widthM * heightM * count
}

data class StandardCalcInputs(
    val netWallAreaM2: Double = 180.0,
    val useGrossPlusOpenings: Boolean = false,
    val grossWallAreaM2: Double = 204.0,
    val openings: List<WallOpening> = emptyList(),
    val wallHeightM: Double = 3.0,
    val brickThickness: BrickThickness = BrickThickness.ONE_AND_HALF,
    val concreteVolumeM3: Double = 45.0,
    val concreteRoute: ConcreteRoute = ConcreteRoute.SITE_MIXED,
    val cementBagKg: Double = 50.0,
    val palletSizePcs: Int? = null,
    val truckVolumeM3: Double? = null,
    val wastePct: Double = 5.0,
    val totalAreaM2: Double = 120.0,
    val contingencyPct: Double = 0.0
)

data class DetailedCalcInputs(
    val footprintLengthM: Double = 12.0,
    val footprintWidthM: Double = 10.0,
    val internalLoadWallLengthM: Double = 14.0,
    val internalPartitionLengthM: Double = 16.0,
    val wallHeightM: Double = 3.0,
    val brickThickness: BrickThickness = BrickThickness.ONE_AND_HALF,
    val openings: List<WallOpening> = listOf(
        WallOpening("op_win", "Window", "ext", 1.5, 1.4, 6, 2),
        WallOpening("op_door", "Entry door", "ext", 1.0, 2.1, 1, 2)
    ),
    // Engineer-supplied structural dimensions (never guessed as building-code defaults!)
    val footingWidthM: Double? = null,
    val footingHeightM: Double? = null,
    val excavationClearanceM: Double? = null,
    val excavationDepthM: Double? = null,
    val baseCushionWidthM: Double? = null,
    val baseCushionHeightM: Double? = null,
    val plinthWidthM: Double? = null,
    val plinthHeightM: Double? = null,
    val belowGradeHeightM: Double? = null,
    val longBarCount: Int? = null,
    val longBarDiameterMm: Double? = null,
    val stirrupDiameterMm: Double? = null,
    val stirrupSpacingM: Double? = null,
    val concreteCoverM: Double = 0.05,
    val hookAllowanceM: Double = 0.15,
    val lapFactor: Double? = null,
    val formworkReuses: Double? = null,
    val lintelBearingM: Double = 0.25,
    val beltWidthM: Double? = null,
    val beltHeightM: Double? = null,
    val masonryCourseHeightM: Double = 0.077,
    val meshEveryKCourses: Int = 5,
    val wastePct: Double = 5.0,
    val cementBagKg: Double = 50.0,
    val palletSizePcs: Int? = null,
    val truckVolumeM3: Double? = null,
    val totalAreaM2: Double = 120.0
)

data class LineItemPrice(
    val unitPriceUzs: Double?,
    val priceUnit: String = "",
    val source: String? = null, // "manual" | "supplier quote" | "marketplace listing"
    val supplierId: String? = null,
    val supplierName: String? = null,
    val priceDate: String? = null,
    val validUntilEpochMs: Long? = null,
    val validUntilLabel: String? = null,
    val labourRateUzs: Double? = null,
    val deliveryCostPerTripUzs: Double? = null,
    val tripCapacity: Double? = null
) {
    fun isExpired(nowEpochMs: Long): Boolean {
        val expiry = validUntilEpochMs ?: return false
        return nowEpochMs > expiry
    }

    fun effectiveUnitPrice(nowEpochMs: Long): Double? {
        if (unitPriceUzs == null || isExpired(nowEpochMs)) return null
        return unitPriceUzs
    }
}

data class CalculatedLineItem(
    val lineItemId: String,
    val group: String, // "foundation" | "walls"
    val name: String,
    val formula: String,
    val formulaText: String,
    val inputs: List<String>,
    val normRefs: List<String>,
    val unit: String,
    val buyUnit: String,
    val qNet: Double?,
    val qFinal: Double?,
    val qBuy: Double?,
    val packSize: Double?,
    val secondaryPackNote: String? = null,
    val marketplaceCategory: String,
    val contractorPackage: String,
    val trackingStage: String,
    val uncertaintyTag: UncertaintyTag = UncertaintyTag.NONE,
    val uncertaintyNote: String = "",
    val price: LineItemPrice? = null
) {
    fun resolveUnitPrice(nowEpochMs: Long): Double? = price?.effectiveUnitPrice(nowEpochMs)

    fun resolveMaterialCost(nowEpochMs: Long): Double? {
        val p = resolveUnitPrice(nowEpochMs) ?: return null
        val q = qBuy ?: return null
        return q * p
    }

    fun resolveLabourCost(): Double? {
        val r = price?.labourRateUzs ?: return null
        val q = qNet ?: return null
        return q * r
    }

    fun resolveDeliveryCost(): Double? {
        val d = price?.deliveryCostPerTripUzs ?: return null
        val cap = price?.tripCapacity ?: return null
        val q = qBuy ?: return null
        if (cap <= 0.0) return null
        val trips = kotlin.math.ceil(q / cap)
        return trips * d
    }
}

data class CostSummary(
    val materialsTotalUzs: Double?,
    val labourTotalUzs: Double?,
    val deliveryTotalUzs: Double?,
    val grandTotalUzs: Double?,
    val costPerM2Uzs: Double?,
    val missingMaterialPriceCount: Int,
    val missingLabourRateCount: Int,
    val missingDeliveryRateCount: Int,
    val expiredPriceCount: Int
)

data class EstimateResult(
    val lineItems: List<CalculatedLineItem>,
    val wasteFactorKw: Double,
    val effectiveWallAreaM2: Double,
    val costSummary: CostSummary,
    val warnings: List<String> = emptyList()
)

data class VarianceCheck(
    val deltaFraction: Double,
    val deltaPct: Double,
    val flagged: Boolean
) {
    companion object {
        fun evaluate(qUsed: Double, qFinal: Double, thresholdPct: Double = 10.0): VarianceCheck {
            if (qFinal <= 0.0) return VarianceCheck(0.0, 0.0, false)
            val delta = (qUsed - qFinal) / qFinal
            val pct = delta * 100.0
            // Strictly greater than threshold (10.0% exact is NOT flagged)
            return VarianceCheck(delta, pct, abs(pct) > thresholdPct + 1e-9)
        }
    }
}

data class LineItemDiff(
    val lineItemId: String,
    val name: String,
    val unit: String,
    val qFinalOld: Double?,
    val qFinalNew: Double?,
    val deltaQty: Double?,
    val costOld: Double?,
    val costNew: Double?
)
