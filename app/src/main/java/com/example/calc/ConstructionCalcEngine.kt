package com.example.calc

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.round

object ConstructionCalcEngine {

    const val N2_REVIEW_NOTE =
        "A 380 mm wall holds 0.38 m³ masonry per m²; at about 25% mortar by volume (approximate) " +
            "this gives about 0.095 m³/m², three times the base value. Replace N2 with a sourced norm before quoting a client."

    fun defaultNorms(): List<CalcNorm> = listOf(
        CalcNorm("N1", "Bricks per m² of 1.5-brick wall", 150.0, "pcs/m²", "External walls (1.5-brick)"),
        CalcNorm("N2", "Mortar per m² of 1.5-brick wall", 0.03, "m³/m²", "External walls (1.5-brick)", underReview = true, reviewNote = N2_REVIEW_NOTE),
        CalcNorm("N3", "Cement per m³ of M300 concrete", 350.0, "kg/m³", "Footing, plinth, seismic belt"),
        CalcNorm("N4", "Sand per m³ of M300 concrete", 0.55, "m³/m³", "Footing, plinth, seismic belt"),
        CalcNorm("N5", "Gravel (shag'al) per m³ of M300 concrete", 0.85, "m³/m³", "Footing, plinth, seismic belt"),
        CalcNorm("N6", "Waste factor (otxod)", 5.0, "%", "All materials")
    )

    private val symbols = DecimalFormatSymbols(Locale.US).apply {
        groupingSeparator = ','
        decimalSeparator = '.'
    }

    fun fmt(value: Double, maxDecimals: Int = 4): String {
        val pattern = if (maxDecimals <= 0) "#,##0" else "#,##0." + "#".repeat(maxDecimals)
        return DecimalFormat(pattern, symbols).format(value)
    }

    fun fmtUzs(value: Double): String {
        val uzsSymbols = DecimalFormatSymbols(Locale.US).apply {
            groupingSeparator = ' '
            decimalSeparator = '.'
        }
        return DecimalFormat("#,##0", uzsSymbols).format(round(value)) + " UZS"
    }

    fun round4(value: Double): Double = round(value * 10000.0) / 10000.0

    fun wasteFactor(wastePct: Double): Double = round4(1.0 + (wastePct / 100.0))

    fun ceilToPack(qty: Double, packSize: Double): Double {
        if (packSize <= 0.0) return round4(qty)
        return ceil(qty / packSize - 1e-12) * packSize
    }

    fun ceilUnits(qty: Double, packSize: Double): Double {
        if (packSize <= 0.0) return ceil(qty - 1e-12)
        return ceil(qty / packSize - 1e-12)
    }

    fun rebarMassPerMeterKg(diameterMm: Double): Double =
        round4(0.00617 * diameterMm * diameterMm)

    private fun normValue(norms: List<CalcNorm>, code: String, fallback: Double): Double =
        norms.firstOrNull { it.code == code }?.value ?: fallback

    private fun brickRateFor(thickness: BrickThickness, norms: List<CalcNorm>): Pair<Double, UncertaintyTag> =
        when (thickness) {
            BrickThickness.ONE -> 100.0 to UncertaintyTag.VERIFY
            BrickThickness.ONE_AND_HALF -> normValue(norms, "N1", 150.0) to UncertaintyTag.NONE
            BrickThickness.TWO -> 200.0 to UncertaintyTag.VERIFY
        }

    fun calculateStandard(
        inputs: StandardCalcInputs,
        norms: List<CalcNorm> = defaultNorms(),
        prices: Map<String, LineItemPrice> = emptyMap(),
        nowEpochMs: Long = System.currentTimeMillis()
    ): EstimateResult {
        val kW = wasteFactor(inputs.wastePct)
        val n2 = normValue(norms, "N2", 0.03)
        val n3 = normValue(norms, "N3", 350.0)
        val n4 = normValue(norms, "N4", 0.55)
        val n5 = normValue(norms, "N5", 0.85)
        val (brickRate, brickUncertainty) = brickRateFor(inputs.brickThickness, norms)

        val openingArea = inputs.openings.sumOf { it.totalAreaM2 }
        val effectiveWallArea = if (inputs.useGrossPlusOpenings) {
            (inputs.grossWallAreaM2 - openingArea).coerceAtLeast(0.0)
        } else {
            inputs.netWallAreaM2.coerceAtLeast(0.0)
        }
        val concreteV = inputs.concreteVolumeM3.coerceAtLeast(0.0)
        val bagKg = inputs.cementBagKg.coerceAtLeast(1.0)
        val warnings = mutableListOf<String>()

        if (inputs.brickThickness != BrickThickness.ONE_AND_HALF) {
            warnings.add("Brick norm for ${inputs.brickThickness.label} is approximate [VERIFY]; mortar norm is [NORM NEEDED].")
        }
        if (norms.firstOrNull { it.code == "N2" }?.underReview == true) {
            warnings.add("Norm N2 (mortar 0.03 m³/m²) is under review: $N2_REVIEW_NOTE")
        }

        val items = mutableListOf<CalculatedLineItem>()

        // W4 Bricks
        val bricksNet = round4(effectiveWallArea * brickRate)
        val bricksFinal = round4(bricksNet * kW)
        val bricksBuy = ceil(bricksFinal - 1e-12)
        val palletNote = inputs.palletSizePcs?.takeIf { it > 0 }?.let { pal ->
            val pallets = ceil(bricksBuy / pal).toInt()
            "$pallets pallets (${fmt(pal.toDouble(), 0)} pcs/pallet)"
        } ?: "[VERIFY pallet size]"

        items.add(
            CalculatedLineItem(
                lineItemId = "W4",
                group = "walls",
                name = "Bricks (${inputs.brickThickness.label} wall)",
                formula = "A_net × brick_rate × k_w",
                formulaText = "${fmt(effectiveWallArea)} m² × ${fmt(brickRate)} pcs/m² × ${fmt(kW)} = ${fmt(bricksFinal)} pcs → buy ${fmt(bricksBuy, 0)} pcs",
                inputs = listOf("A_net", "k_w"),
                normRefs = if (inputs.brickThickness == BrickThickness.ONE_AND_HALF) listOf("N1", "N6") else listOf("N6"),
                unit = "pcs",
                buyUnit = "pcs",
                qNet = bricksNet,
                qFinal = bricksFinal,
                qBuy = bricksBuy,
                packSize = 1.0,
                secondaryPackNote = palletNote,
                marketplaceCategory = "bricks",
                contractorPackage = "masonry_walls",
                trackingStage = "S6",
                uncertaintyTag = brickUncertainty,
                uncertaintyNote = if (brickUncertainty == UncertaintyTag.VERIFY) "Approximate brick count for ${inputs.brickThickness.label}; confirm with supplier." else "",
                price = prices["W4"]
            )
        )

        // W5 Mortar
        if (inputs.brickThickness == BrickThickness.ONE_AND_HALF) {
            val mortNet = round4(effectiveWallArea * n2)
            val mortFinal = round4(mortNet * kW)
            items.add(
                CalculatedLineItem(
                    lineItemId = "W5",
                    group = "walls",
                    name = "Masonry mortar (rastvor)",
                    formula = "A_net × N2 × k_w",
                    formulaText = "${fmt(effectiveWallArea)} m² × ${fmt(n2)} m³/m² × ${fmt(kW)} = ${fmt(mortFinal)} m³",
                    inputs = listOf("A_net", "k_w"),
                    normRefs = listOf("N2", "N6"),
                    unit = "m³",
                    buyUnit = "m³",
                    qNet = mortNet,
                    qFinal = mortFinal,
                    qBuy = mortFinal,
                    packSize = null,
                    secondaryPackNote = "Cement/sand split: [NORM NEEDED]",
                    marketplaceCategory = "mortar",
                    contractorPackage = "masonry_walls",
                    trackingStage = "S6",
                    uncertaintyTag = UncertaintyTag.UNDER_REVIEW,
                    uncertaintyNote = N2_REVIEW_NOTE,
                    price = prices["W5"]
                )
            )
        } else {
            items.add(
                CalculatedLineItem(
                    lineItemId = "W5",
                    group = "walls",
                    name = "Masonry mortar (${inputs.brickThickness.label})",
                    formula = "A_net × v_mort × k_w",
                    formulaText = "v_mort for ${inputs.brickThickness.label} is [NORM NEEDED]",
                    inputs = listOf("A_net", "v_mort", "k_w"),
                    normRefs = listOf("N6"),
                    unit = "m³",
                    buyUnit = "m³",
                    qNet = null,
                    qFinal = null,
                    qBuy = null,
                    packSize = null,
                    marketplaceCategory = "mortar",
                    contractorPackage = "masonry_walls",
                    trackingStage = "S6",
                    uncertaintyTag = UncertaintyTag.NORM_NEEDED,
                    uncertaintyNote = "Mortar norm for ${inputs.brickThickness.label} thickness is missing.",
                    price = prices["W5"]
                )
            )
        }

        // Foundation Concrete Route
        if (inputs.concreteRoute == ConcreteRoute.SITE_MIXED) {
            // F4a Cement
            val cemNet = round4(concreteV * n3)
            val cemFinal = round4(cemNet * kW)
            val cemBags = ceil(cemFinal / bagKg - 1e-12)
            items.add(
                CalculatedLineItem(
                    lineItemId = "F4a",
                    group = "foundation",
                    name = "Cement for M300 concrete",
                    formula = "V_conc × N3 × k_w",
                    formulaText = "${fmt(concreteV)} m³ × ${fmt(n3)} kg/m³ × ${fmt(kW)} = ${fmt(cemFinal)} kg → ⌈${fmt(cemFinal)} / ${fmt(bagKg)}⌉ = ${fmt(cemBags, 0)} bags",
                    inputs = listOf("V_conc", "k_w"),
                    normRefs = listOf("N3", "N6"),
                    unit = "kg",
                    buyUnit = "bags",
                    qNet = cemNet,
                    qFinal = cemFinal,
                    qBuy = cemBags,
                    packSize = bagKg,
                    secondaryPackNote = "${fmt(bagKg, 0)} kg bag [VERIFY with supplier]",
                    marketplaceCategory = "cement",
                    contractorPackage = "foundation_concrete",
                    trackingStage = "S4",
                    uncertaintyTag = UncertaintyTag.VERIFY,
                    uncertaintyNote = "Confirm ${fmt(bagKg, 0)} kg bag mass with supplier.",
                    price = prices["F4a"]
                )
            )

            // F4b Sand
            val sandNet = round4(concreteV * n4)
            val sandFinal = round4(sandNet * kW)
            val sandBuy = inputs.truckVolumeM3?.takeIf { it > 0 }?.let { tv ->
                round4(ceilToPack(sandFinal, tv))
            } ?: sandFinal
            val sandNote = inputs.truckVolumeM3?.takeIf { it > 0 }?.let { tv ->
                val trips = ceil(sandFinal / tv - 1e-12).toInt()
                "$trips truckloads × ${fmt(tv)} m³"
            } ?: "[VERIFY truck volume]"
            items.add(
                CalculatedLineItem(
                    lineItemId = "F4b",
                    group = "foundation",
                    name = "Sand (qum) for M300 concrete",
                    formula = "V_conc × N4 × k_w",
                    formulaText = "${fmt(concreteV)} m³ × ${fmt(n4)} m³/m³ × ${fmt(kW)} = ${fmt(sandFinal)} m³" +
                        if (inputs.truckVolumeM3 != null && inputs.truckVolumeM3 > 0) " → buy ${fmt(sandBuy)} m³" else "",
                    inputs = listOf("V_conc", "k_w"),
                    normRefs = listOf("N4", "N6"),
                    unit = "m³",
                    buyUnit = "m³",
                    qNet = sandNet,
                    qFinal = sandFinal,
                    qBuy = sandBuy,
                    packSize = inputs.truckVolumeM3,
                    secondaryPackNote = sandNote,
                    marketplaceCategory = "aggregates",
                    contractorPackage = "foundation_concrete",
                    trackingStage = "S4",
                    uncertaintyTag = if (inputs.truckVolumeM3 == null || inputs.truckVolumeM3 <= 0) UncertaintyTag.VERIFY else UncertaintyTag.NONE,
                    uncertaintyNote = if (inputs.truckVolumeM3 == null || inputs.truckVolumeM3 <= 0) "Set truck volume in inputs to round up loads." else "",
                    price = prices["F4b"]
                )
            )

            // F4c Gravel
            val gravNet = round4(concreteV * n5)
            val gravFinal = round4(gravNet * kW)
            val gravBuy = inputs.truckVolumeM3?.takeIf { it > 0 }?.let { tv ->
                round4(ceilToPack(gravFinal, tv))
            } ?: gravFinal
            val gravNote = inputs.truckVolumeM3?.takeIf { it > 0 }?.let { tv ->
                val trips = ceil(gravFinal / tv - 1e-12).toInt()
                "$trips truckloads × ${fmt(tv)} m³"
            } ?: "[VERIFY truck volume]"
            items.add(
                CalculatedLineItem(
                    lineItemId = "F4c",
                    group = "foundation",
                    name = "Gravel (shag'al) for M300 concrete",
                    formula = "V_conc × N5 × k_w",
                    formulaText = "${fmt(concreteV)} m³ × ${fmt(n5)} m³/m³ × ${fmt(kW)} = ${fmt(gravFinal)} m³" +
                        if (inputs.truckVolumeM3 != null && inputs.truckVolumeM3 > 0) " → buy ${fmt(gravBuy)} m³" else "",
                    inputs = listOf("V_conc", "k_w"),
                    normRefs = listOf("N5", "N6"),
                    unit = "m³",
                    buyUnit = "m³",
                    qNet = gravNet,
                    qFinal = gravFinal,
                    qBuy = gravBuy,
                    packSize = inputs.truckVolumeM3,
                    secondaryPackNote = gravNote,
                    marketplaceCategory = "aggregates",
                    contractorPackage = "foundation_concrete",
                    trackingStage = "S4",
                    uncertaintyTag = if (inputs.truckVolumeM3 == null || inputs.truckVolumeM3 <= 0) UncertaintyTag.VERIFY else UncertaintyTag.NONE,
                    uncertaintyNote = if (inputs.truckVolumeM3 == null || inputs.truckVolumeM3 <= 0) "Set truck volume in inputs to round up loads." else "",
                    price = prices["F4c"]
                )
            )
        } else {
            // F4d Ready-mix M300
            val readyFinal = round4(concreteV * kW)
            items.add(
                CalculatedLineItem(
                    lineItemId = "F4d",
                    group = "foundation",
                    name = "Ready-mix concrete M300",
                    formula = "V_conc × k_w",
                    formulaText = "${fmt(concreteV)} m³ × ${fmt(kW)} = ${fmt(readyFinal)} m³",
                    inputs = listOf("V_conc", "k_w"),
                    normRefs = listOf("N6"),
                    unit = "m³",
                    buyUnit = "m³",
                    qNet = round4(concreteV),
                    qFinal = readyFinal,
                    qBuy = readyFinal,
                    packSize = null,
                    secondaryPackNote = "Order from concrete plant",
                    marketplaceCategory = "concrete_plant",
                    contractorPackage = "foundation_concrete",
                    trackingStage = "S4",
                    price = prices["F4d"]
                )
            )
        }

        val costSummary = computeCostSummary(items, inputs.totalAreaM2, inputs.contingencyPct, nowEpochMs)
        return EstimateResult(
            lineItems = items,
            wasteFactorKw = kW,
            effectiveWallAreaM2 = round4(effectiveWallArea),
            costSummary = costSummary,
            warnings = warnings
        )
    }

    fun calculateDetailed(
        inputs: DetailedCalcInputs,
        norms: List<CalcNorm> = defaultNorms(),
        prices: Map<String, LineItemPrice> = emptyMap(),
        nowEpochMs: Long = System.currentTimeMillis()
    ): EstimateResult {
        val kW = wasteFactor(inputs.wastePct)
        val pExt = round4(2.0 * (inputs.footprintLengthM + inputs.footprintWidthM))
        val lF = round4(pExt + inputs.internalLoadWallLengthM)
        val warnings = mutableListOf<String>()
        val items = mutableListOf<CalculatedLineItem>()

        val n3 = normValue(norms, "N3", 350.0)
        val n4 = normValue(norms, "N4", 0.55)
        val n5 = normValue(norms, "N5", 0.85)
        val n2 = normValue(norms, "N2", 0.03)
        val (brickRate, brickUnc) = brickRateFor(inputs.brickThickness, norms)

        // F0 Foundation length (informational line item)
        items.add(
            CalculatedLineItem(
                lineItemId = "F0",
                group = "foundation",
                name = "Total strip foundation length (L_f)",
                formula = "P_ext + L_int",
                formulaText = "2×(${fmt(inputs.footprintLengthM)}+${fmt(inputs.footprintWidthM)}) + ${fmt(inputs.internalLoadWallLengthM)} = ${fmt(lF)} m",
                inputs = listOf("a", "b", "L_int"),
                normRefs = emptyList(),
                unit = "m",
                buyUnit = "m",
                qNet = lF,
                qFinal = lF,
                qBuy = lF,
                packSize = null,
                marketplaceCategory = "other",
                contractorPackage = "foundation_earthworks",
                trackingStage = "S1"
            )
        )

        // F1 Excavation
        val bf = inputs.footingWidthM
        val c = inputs.excavationClearanceM
        val hExc = inputs.excavationDepthM
        val vExc = if (bf != null && c != null && hExc != null) round4(lF * (bf + 2 * c) * hExc) else null
        items.add(
            CalculatedLineItem(
                lineItemId = "F1",
                group = "foundation",
                name = "Trench excavation",
                formula = "L_f × (b_f + 2c) × h_exc",
                formulaText = if (vExc != null) "${fmt(lF)} × (${fmt(bf!!)} + 2×${fmt(c!!)}) × ${fmt(hExc!!)} = ${fmt(vExc)} m³" else "Inputs b_f, c, h_exc needed [NORM NEEDED / Engineer]",
                inputs = listOf("L_f", "b_f", "c", "h_exc"),
                normRefs = emptyList(),
                unit = "m³",
                buyUnit = "m³",
                qNet = vExc,
                qFinal = vExc,
                qBuy = vExc,
                packSize = null,
                marketplaceCategory = "other",
                contractorPackage = "foundation_earthworks",
                trackingStage = "S1",
                uncertaintyTag = if (vExc == null) UncertaintyTag.NORM_NEEDED else UncertaintyTag.VERIFY,
                uncertaintyNote = "Soil report & working clearance c required from structural engineer.",
                price = prices["F1"]
            )
        )

        // F2 Base cushion
        val bBase = inputs.baseCushionWidthM
        val hBase = inputs.baseCushionHeightM
        val vBaseNet = if (bBase != null && hBase != null) round4(lF * bBase * hBase) else null
        val vBaseFinal = vBaseNet?.let { round4(it * kW) }
        items.add(
            CalculatedLineItem(
                lineItemId = "F2",
                group = "foundation",
                name = "Base cushion (sand-gravel podushka)",
                formula = "L_f × b_base × h_base × k_w",
                formulaText = if (vBaseFinal != null) "${fmt(lF)} × ${fmt(bBase!!)} × ${fmt(hBase!!)} × ${fmt(kW)} = ${fmt(vBaseFinal)} m³" else "Inputs b_base, h_base needed from engineer",
                inputs = listOf("L_f", "b_base", "h_base", "k_w"),
                normRefs = listOf("N6"),
                unit = "m³",
                buyUnit = "m³",
                qNet = vBaseNet,
                qFinal = vBaseFinal,
                qBuy = vBaseFinal,
                packSize = inputs.truckVolumeM3,
                marketplaceCategory = "aggregates",
                contractorPackage = "foundation_earthworks",
                trackingStage = "S2",
                uncertaintyTag = if (vBaseFinal == null) UncertaintyTag.VERIFY else UncertaintyTag.NONE,
                price = prices["F2"]
            )
        )

        // F3 Foundation concrete
        val hf = inputs.footingHeightM
        val bPl = inputs.plinthWidthM
        val hPl = inputs.plinthHeightM
        val vConc = if (bf != null && hf != null && bPl != null && hPl != null) {
            round4(lF * (bf * hf + bPl * hPl))
        } else null
        items.add(
            CalculatedLineItem(
                lineItemId = "F3",
                group = "foundation",
                name = "Foundation + plinth concrete (M300)",
                formula = "L_f × (b_f × h_f + b_pl × h_pl)",
                formulaText = if (vConc != null) "${fmt(lF)} × (${fmt(bf!!)}×${fmt(hf!!)} + ${fmt(bPl!!)}×${fmt(hPl!!)}) = ${fmt(vConc)} m³" else "Footing (b_f, h_f) & plinth (b_pl, h_pl) inputs needed",
                inputs = listOf("L_f", "b_f", "h_f", "b_pl", "h_pl"),
                normRefs = emptyList(),
                unit = "m³",
                buyUnit = "m³",
                qNet = vConc,
                qFinal = vConc?.let { round4(it * kW) },
                qBuy = vConc?.let { round4(it * kW) },
                packSize = null,
                marketplaceCategory = "concrete_plant",
                contractorPackage = "foundation_concrete",
                trackingStage = "S4",
                uncertaintyTag = UncertaintyTag.VERIFY,
                uncertaintyNote = "Confirm section sizes with Tashkent/regional KMK structural engineer.",
                price = prices["F3"]
            )
        )

        if (vConc != null) {
            val cemNet = round4(vConc * n3)
            val cemFinal = round4(cemNet * kW)
            items.add(
                CalculatedLineItem(
                    lineItemId = "F4a",
                    group = "foundation",
                    name = "Cement (site-mixed M300)",
                    formula = "V_conc × N3 × k_w",
                    formulaText = "${fmt(vConc)} × ${fmt(n3)} × ${fmt(kW)} = ${fmt(cemFinal)} kg → ${fmt(ceil(cemFinal / inputs.cementBagKg), 0)} bags",
                    inputs = listOf("V_conc", "k_w"),
                    normRefs = listOf("N3", "N6"),
                    unit = "kg",
                    buyUnit = "bags",
                    qNet = cemNet,
                    qFinal = cemFinal,
                    qBuy = ceil(cemFinal / inputs.cementBagKg - 1e-12),
                    packSize = inputs.cementBagKg,
                    marketplaceCategory = "cement",
                    contractorPackage = "foundation_concrete",
                    trackingStage = "S4",
                    uncertaintyTag = UncertaintyTag.VERIFY,
                    price = prices["F4a"]
                )
            )
            val sandFinal = round4(vConc * n4 * kW)
            items.add(
                CalculatedLineItem(
                    lineItemId = "F4b",
                    group = "foundation",
                    name = "Sand (site-mixed M300)",
                    formula = "V_conc × N4 × k_w",
                    formulaText = "${fmt(vConc)} × ${fmt(n4)} × ${fmt(kW)} = ${fmt(sandFinal)} m³",
                    inputs = listOf("V_conc", "k_w"),
                    normRefs = listOf("N4", "N6"),
                    unit = "m³",
                    buyUnit = "m³",
                    qNet = round4(vConc * n4),
                    qFinal = sandFinal,
                    qBuy = sandFinal,
                    packSize = inputs.truckVolumeM3,
                    marketplaceCategory = "aggregates",
                    contractorPackage = "foundation_concrete",
                    trackingStage = "S4",
                    price = prices["F4b"]
                )
            )
            val gravFinal = round4(vConc * n5 * kW)
            items.add(
                CalculatedLineItem(
                    lineItemId = "F4c",
                    group = "foundation",
                    name = "Gravel (site-mixed M300)",
                    formula = "V_conc × N5 × k_w",
                    formulaText = "${fmt(vConc)} × ${fmt(n5)} × ${fmt(kW)} = ${fmt(gravFinal)} m³",
                    inputs = listOf("V_conc", "k_w"),
                    normRefs = listOf("N5", "N6"),
                    unit = "m³",
                    buyUnit = "m³",
                    qNet = round4(vConc * n5),
                    qFinal = gravFinal,
                    qBuy = gravFinal,
                    packSize = inputs.truckVolumeM3,
                    marketplaceCategory = "aggregates",
                    contractorPackage = "foundation_concrete",
                    trackingStage = "S4",
                    price = prices["F4c"]
                )
            )
        }

        // F5 Rebar (longitudinal + stirrups)
        val nLong = inputs.longBarCount
        val dLong = inputs.longBarDiameterMm
        val kLap = inputs.lapFactor
        val mLong = if (nLong != null && dLong != null && kLap != null) {
            val md = rebarMassPerMeterKg(dLong)
            round4(nLong * lF * kLap * md * kW)
        } else null
        items.add(
            CalculatedLineItem(
                lineItemId = "F5a",
                group = "foundation",
                name = "Longitudinal rebar (armatura)",
                formula = "n_long × L_f × k_lap × (0.00617 × d²) × k_w",
                formulaText = if (mLong != null) {
                    "$nLong × ${fmt(lF)} × ${fmt(kLap!!)} × ${fmt(rebarMassPerMeterKg(dLong!!))} × ${fmt(kW)} = ${fmt(mLong)} kg"
                } else "Engineer inputs needed: bar count, diameter (mm), lap factor [NORM NEEDED]",
                inputs = listOf("n_long", "L_f", "k_lap", "d", "k_w"),
                normRefs = listOf("N6"),
                unit = "kg",
                buyUnit = "kg",
                qNet = mLong?.let { round4(it / kW) },
                qFinal = mLong,
                qBuy = mLong?.let { ceil(it - 1e-12) },
                packSize = 1.0,
                marketplaceCategory = "rebar",
                contractorPackage = "foundation_rebar",
                trackingStage = "S3",
                uncertaintyTag = if (mLong == null) UncertaintyTag.NORM_NEEDED else UncertaintyTag.VERIFY,
                price = prices["F5a"]
            )
        )

        val dSt = inputs.stirrupDiameterMm
        val sSt = inputs.stirrupSpacingM
        val mSt = if (bf != null && hf != null && dSt != null && sSt != null && sSt > 0) {
            val nSt = ceil(lF / sSt).toInt() + 1
            val lSt = round4(2.0 * ((bf - 2 * inputs.concreteCoverM) + (hf - 2 * inputs.concreteCoverM)) + inputs.hookAllowanceM)
            val mdSt = rebarMassPerMeterKg(dSt)
            round4(nSt * lSt * mdSt * kW)
        } else null
        items.add(
            CalculatedLineItem(
                lineItemId = "F5b",
                group = "foundation",
                name = "Stirrups (xomut rebar)",
                formula = "N_st × l_st × (0.00617 × d_st²) × k_w",
                formulaText = if (mSt != null) "Stirrups weight = ${fmt(mSt)} kg" else "Engineer inputs needed: b_f, h_f, d_st, spacing s",
                inputs = listOf("L_f", "s", "b_f", "h_f", "d_st", "k_w"),
                normRefs = listOf("N6"),
                unit = "kg",
                buyUnit = "kg",
                qNet = mSt?.let { round4(it / kW) },
                qFinal = mSt,
                qBuy = mSt?.let { ceil(it - 1e-12) },
                packSize = 1.0,
                marketplaceCategory = "rebar",
                contractorPackage = "foundation_rebar",
                trackingStage = "S3",
                uncertaintyTag = if (mSt == null) UncertaintyTag.VERIFY else UncertaintyTag.NONE,
                price = prices["F5b"]
            )
        )

        // F6 Formwork
        val rReuse = inputs.formworkReuses
        val aBoards = if (hf != null && hPl != null && rReuse != null && rReuse > 0) {
            val aForm = 2.0 * lF * (hf + hPl)
            round4((aForm / rReuse) * kW)
        } else null
        items.add(
            CalculatedLineItem(
                lineItemId = "F6",
                group = "foundation",
                name = "Formwork boards (opalubka)",
                formula = "2 × L_f × (h_f + h_pl) / r_reuse × k_w",
                formulaText = if (aBoards != null) "2×${fmt(lF)}×(${fmt(hf!!)}+${fmt(hPl!!)}) / ${fmt(rReuse!!)} × ${fmt(kW)} = ${fmt(aBoards)} m²" else "r_reuse [NORM NEEDED], h_f, h_pl required",
                inputs = listOf("L_f", "h_f", "h_pl", "r_reuse", "k_w"),
                normRefs = listOf("N6"),
                unit = "m²",
                buyUnit = "m²",
                qNet = aBoards?.let { round4(it / kW) },
                qFinal = aBoards,
                qBuy = aBoards,
                packSize = null,
                marketplaceCategory = "timber",
                contractorPackage = "foundation_rebar",
                trackingStage = "S3",
                uncertaintyTag = UncertaintyTag.NORM_NEEDED,
                price = prices["F6"]
            )
        )

        // F7 Waterproofing
        val hBg = inputs.belowGradeHeightM
        val aWp = if (bPl != null && hBg != null) round4((lF * bPl + pExt * hBg) * kW) else null
        items.add(
            CalculatedLineItem(
                lineItemId = "F7",
                group = "foundation",
                name = "Waterproofing area (gidroizolyatsiya)",
                formula = "(L_f × b_pl + P_ext × h_bg) × k_w",
                formulaText = if (aWp != null) "(${fmt(lF)}×${fmt(bPl!!)} + ${fmt(pExt)}×${fmt(hBg!!)}) × ${fmt(kW)} = ${fmt(aWp)} m²" else "Inputs b_pl, h_bg required",
                inputs = listOf("L_f", "b_pl", "P_ext", "h_bg", "k_w"),
                normRefs = listOf("N6"),
                unit = "m²",
                buyUnit = "m²",
                qNet = aWp?.let { round4(it / kW) },
                qFinal = aWp,
                qBuy = aWp,
                packSize = null,
                marketplaceCategory = "waterproofing",
                contractorPackage = "foundation_waterproofing",
                trackingStage = "S5",
                uncertaintyTag = UncertaintyTag.NORM_NEEDED,
                uncertaintyNote = "Product consumption per m² is [NORM NEEDED].",
                price = prices["F7"]
            )
        )

        // F8 Backfill
        val vBackfill = if (vExc != null && vBaseNet != null && bf != null && hf != null && bPl != null && hBg != null) {
            round4((vExc - vBaseNet - lF * (bf * hf + bPl * hBg)).coerceAtLeast(0.0))
        } else null
        items.add(
            CalculatedLineItem(
                lineItemId = "F8",
                group = "foundation",
                name = "Backfill volume",
                formula = "V_exc − V_base/k_w − L_f × (b_f×h_f + b_pl×h_bg)",
                formulaText = if (vBackfill != null) "${fmt(vExc!!)} − ${fmt(vBaseNet!!)} − ${fmt(lF * (bf!! * hf!! + bPl!! * hBg!!))} = ${fmt(vBackfill)} m³" else "Requires F1, F2, F3 & h_bg inputs",
                inputs = listOf("V_exc", "V_base", "L_f", "b_f", "h_f", "b_pl", "h_bg"),
                normRefs = emptyList(),
                unit = "m³",
                buyUnit = "m³",
                qNet = vBackfill,
                qFinal = vBackfill,
                qBuy = vBackfill,
                packSize = null,
                marketplaceCategory = "other",
                contractorPackage = "foundation_earthworks",
                trackingStage = "S5",
                price = prices["F8"]
            )
        )

        // W1–W3 Gross, openings, net wall areas
        val aExtGross = round4(pExt * inputs.wallHeightM)
        val aOpenExt = round4(inputs.openings.filter { it.group == "ext" }.sumOf { it.totalAreaM2 })
        val aExtNet = round4((aExtGross - aOpenExt).coerceAtLeast(0.0))

        // W4 External Bricks
        val bricksNet = round4(aExtNet * brickRate)
        val bricksFinal = round4(bricksNet * kW)
        val bricksBuy = ceil(bricksFinal - 1e-12)
        items.add(
            CalculatedLineItem(
                lineItemId = "W4",
                group = "walls",
                name = "External bricks (${inputs.brickThickness.label})",
                formula = "(P_ext × H_wall − A_open,ext) × brick_rate × k_w",
                formulaText = "(${fmt(aExtGross)} − ${fmt(aOpenExt)}) × ${fmt(brickRate)} × ${fmt(kW)} = ${fmt(bricksFinal)} pcs → ${fmt(bricksBuy, 0)} pcs",
                inputs = listOf("P_ext", "H_wall", "A_open,ext", "k_w"),
                normRefs = if (inputs.brickThickness == BrickThickness.ONE_AND_HALF) listOf("N1", "N6") else listOf("N6"),
                unit = "pcs",
                buyUnit = "pcs",
                qNet = bricksNet,
                qFinal = bricksFinal,
                qBuy = bricksBuy,
                packSize = 1.0,
                marketplaceCategory = "bricks",
                contractorPackage = "masonry_walls",
                trackingStage = "S6",
                uncertaintyTag = brickUnc,
                price = prices["W4"]
            )
        )

        // W5 Mortar
        val mortNet = round4(aExtNet * n2)
        val mortFinal = round4(mortNet * kW)
        items.add(
            CalculatedLineItem(
                lineItemId = "W5",
                group = "walls",
                name = "External wall mortar",
                formula = "A_net,ext × N2 × k_w",
                formulaText = "${fmt(aExtNet)} × ${fmt(n2)} × ${fmt(kW)} = ${fmt(mortFinal)} m³",
                inputs = listOf("A_net,ext", "k_w"),
                normRefs = listOf("N2", "N6"),
                unit = "m³",
                buyUnit = "m³",
                qNet = mortNet,
                qFinal = mortFinal,
                qBuy = mortFinal,
                packSize = null,
                marketplaceCategory = "mortar",
                contractorPackage = "masonry_walls",
                trackingStage = "S6",
                uncertaintyTag = UncertaintyTag.UNDER_REVIEW,
                uncertaintyNote = N2_REVIEW_NOTE,
                price = prices["W5"]
            )
        )

        // W6 Lintels
        val nLint = inputs.openings.sumOf { it.count * it.lintelsPerOpening }.toDouble()
        val totalLintLen = round4(inputs.openings.sumOf { it.count * it.lintelsPerOpening * (it.widthM + 2 * inputs.lintelBearingM) })
        items.add(
            CalculatedLineItem(
                lineItemId = "W6",
                group = "walls",
                name = "Lintels (peremichki)",
                formula = "∑(n_j × q_j), l = w_j + 2×l_b",
                formulaText = "${fmt(nLint, 0)} pcs, total length = ${fmt(totalLintLen)} m (bearing ${fmt(inputs.lintelBearingM)} m)",
                inputs = listOf("openings", "l_b"),
                normRefs = emptyList(),
                unit = "pcs",
                buyUnit = "pcs",
                qNet = nLint,
                qFinal = nLint,
                qBuy = nLint,
                packSize = 1.0,
                marketplaceCategory = "other",
                contractorPackage = "masonry_walls",
                trackingStage = "S6",
                uncertaintyTag = UncertaintyTag.VERIFY,
                price = prices["W6"]
            )
        )

        // W7 Seismic Belt
        val bBelt = inputs.beltWidthM
        val hBelt = inputs.beltHeightM
        val vBelt = if (bBelt != null && hBelt != null) round4(lF * bBelt * hBelt * kW) else null
        items.add(
            CalculatedLineItem(
                lineItemId = "W7a",
                group = "walls",
                name = "Seismic belt concrete (antiseysmik kamar)",
                formula = "(P_ext + L_int) × b_belt × h_belt × k_w",
                formulaText = if (vBelt != null) "${fmt(lF)} × ${fmt(bBelt!!)} × ${fmt(hBelt!!)} × ${fmt(kW)} = ${fmt(vBelt)} m³" else "Belt b_belt, h_belt [VERIFY against current KMK seismic code]",
                inputs = listOf("L_belt", "b_belt", "h_belt", "k_w"),
                normRefs = listOf("N6"),
                unit = "m³",
                buyUnit = "m³",
                qNet = vBelt?.let { round4(it / kW) },
                qFinal = vBelt,
                qBuy = vBelt,
                packSize = null,
                marketplaceCategory = "concrete_plant",
                contractorPackage = "seismic_belt",
                trackingStage = "S7",
                uncertaintyTag = UncertaintyTag.VERIFY,
                uncertaintyNote = "VERIFY against current KMK seismic code.",
                price = prices["W7a"]
            )
        )

        // W8 Masonry reinforcement mesh
        val nLayers = floor(inputs.wallHeightM / (inputs.meshEveryKCourses * inputs.masonryCourseHeightM)).toInt()
        val extThickM = when (inputs.brickThickness) {
            BrickThickness.ONE -> 0.25
            BrickThickness.ONE_AND_HALF -> 0.38
            BrickThickness.TWO -> 0.51
        }
        val aMesh = round4(nLayers * (pExt * extThickM + inputs.internalLoadWallLengthM * 0.25) * kW)
        items.add(
            CalculatedLineItem(
                lineItemId = "W8",
                group = "walls",
                name = "Masonry reinforcement mesh",
                formula = "⌊H_wall / (k×h_course)⌋ × ∑(L_g×t_g) × k_w",
                formulaText = "$nLayers layers × (${fmt(pExt)}×${fmt(extThickM)} + ${fmt(inputs.internalLoadWallLengthM)}×0.25) × ${fmt(kW)} = ${fmt(aMesh)} m²",
                inputs = listOf("H_wall", "k", "h_course", "k_w"),
                normRefs = listOf("N6"),
                unit = "m²",
                buyUnit = "m²",
                qNet = round4(aMesh / kW),
                qFinal = aMesh,
                qBuy = aMesh,
                packSize = null,
                marketplaceCategory = "rebar",
                contractorPackage = "masonry_walls",
                trackingStage = "S6",
                uncertaintyTag = UncertaintyTag.VERIFY,
                price = prices["W8"]
            )
        )

        warnings.add("Tashkent is a high-seismicity zone: structural dimensions must be verified against current KMK seismic code.")
        val costSummary = computeCostSummary(items, inputs.totalAreaM2, 0.0, nowEpochMs)
        return EstimateResult(
            lineItems = items,
            wasteFactorKw = kW,
            effectiveWallAreaM2 = aExtNet,
            costSummary = costSummary,
            warnings = warnings
        )
    }

    fun computeCostSummary(
        items: List<CalculatedLineItem>,
        totalAreaM2: Double,
        contingencyPct: Double,
        nowEpochMs: Long
    ): CostSummary {
        val pricedItems = items.filter { it.qBuy != null && it.marketplaceCategory != "other" || it.lineItemId in setOf("F1", "F8") }
        var missingMat = 0
        var missingLab = 0
        var missingDel = 0
        var expiredCount = 0

        var matSum = 0.0
        var labSum = 0.0
        var delSum = 0.0

        for (item in pricedItems) {
            if (item.price?.isExpired(nowEpochMs) == true) expiredCount++
            val mc = item.resolveMaterialCost(nowEpochMs)
            if (mc == null) missingMat++ else matSum += mc
            val lc = item.resolveLabourCost()
            if (lc == null) missingLab++ else labSum += lc
            val dc = item.resolveDeliveryCost()
            if (dc == null) missingDel++ else delSum += dc
        }

        val matTotal = if (missingMat == 0 && pricedItems.isNotEmpty()) round4(matSum) else null
        val labTotal = if (missingLab == 0 && pricedItems.isNotEmpty()) round4(labSum) else null
        val delTotal = if (missingDel == 0 && pricedItems.isNotEmpty()) round4(delSum) else null

        val grandTotal = if (matTotal != null && labTotal != null && delTotal != null) {
            round4((matTotal + labTotal + delTotal) * (1.0 + contingencyPct / 100.0))
        } else null
        val costPerM2 = if (grandTotal != null && totalAreaM2 > 0) round4(grandTotal / totalAreaM2) else null

        return CostSummary(
            materialsTotalUzs = matTotal,
            labourTotalUzs = labTotal,
            deliveryTotalUzs = delTotal,
            grandTotalUzs = grandTotal,
            costPerM2Uzs = costPerM2,
            missingMaterialPriceCount = missingMat,
            missingLabourRateCount = missingLab,
            missingDeliveryRateCount = missingDel,
            expiredPriceCount = expiredCount
        )
    }

    fun diffEstimates(
        oldItems: List<CalculatedLineItem>,
        newItems: List<CalculatedLineItem>,
        nowEpochMs: Long = System.currentTimeMillis()
    ): List<LineItemDiff> {
        val oldMap = oldItems.associateBy { it.lineItemId }
        val newMap = newItems.associateBy { it.lineItemId }
        val allIds = (oldMap.keys + newMap.keys).distinct()
        return allIds.map { id ->
            val o = oldMap[id]
            val n = newMap[id]
            val qOld = o?.qFinal
            val qNew = n?.qFinal
            LineItemDiff(
                lineItemId = id,
                name = n?.name ?: o?.name.orEmpty(),
                unit = n?.unit ?: o?.unit.orEmpty(),
                qFinalOld = qOld,
                qFinalNew = qNew,
                deltaQty = if (qOld != null && qNew != null) round4(qNew - qOld) else null,
                costOld = o?.resolveMaterialCost(nowEpochMs),
                costNew = n?.resolveMaterialCost(nowEpochMs)
            )
        }
    }

    fun exportLineItemsJson(
        projectId: String,
        estimateVersion: Int,
        items: List<CalculatedLineItem>,
        nowEpochMs: Long = System.currentTimeMillis()
    ): String {
        fun esc(s: String): String = s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n")
        fun numOrNull(d: Double?): String = d?.let {
            if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
        } ?: "null"
        fun strOrNull(s: String?): String = s?.let { "\"${esc(it)}\"" } ?: "null"

        val entries = items.joinToString(",\n") { item ->
            val p = item.price
            val unitPriceStr = item.resolveUnitPrice(nowEpochMs)?.toString() ?: "\"[CHECK]\""
            val inputsArr = item.inputs.joinToString(",") { "\"${esc(it)}\"" }
            val normsArr = item.normRefs.joinToString(",") { "\"${esc(it)}\"" }
            """  {
    "line_item_id": "${esc(item.lineItemId)}",
    "project_id": "${esc(projectId)}",
    "estimate_version": $estimateVersion,
    "group": "${esc(item.group)}",
    "name": "${esc(item.name)}",
    "formula": "${esc(item.formula)}",
    "formula_text": "${esc(item.formulaText)}",
    "inputs": [$inputsArr],
    "norm_refs": [$normsArr],
    "unit": "${esc(item.unit)}",
    "q_net": ${numOrNull(item.qNet)},
    "q_final": ${numOrNull(item.qFinal)},
    "q_buy": ${numOrNull(item.qBuy)},
    "buy_unit": "${esc(item.buyUnit)}",
    "pack_size": ${numOrNull(item.packSize)},
    "unit_price": $unitPriceStr,
    "price_source": ${strOrNull(p?.source)},
    "supplier_id": ${strOrNull(p?.supplierId)},
    "price_date": ${strOrNull(p?.priceDate)},
    "valid_until": ${strOrNull(p?.validUntilLabel)},
    "labour_rate": ${p?.labourRateUzs?.toString() ?: "\"[CHECK]\""},
    "contractor_package": "${esc(item.contractorPackage)}",
    "marketplace_category": "${esc(item.marketplaceCategory)}",
    "tracking_stage": "${esc(item.trackingStage)}",
    "q_delivered": null,
    "q_used": null
  }"""
        }
        return "[\n$entries\n]"
    }
}
