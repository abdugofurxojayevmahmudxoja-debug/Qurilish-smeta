package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.calc.BrickThickness
import com.example.calc.CalculatedLineItem
import com.example.calc.ConcreteRoute
import com.example.calc.ConstructionCalcEngine
import com.example.calc.EstimateResult
import com.example.calc.UncertaintyTag
import com.example.i18n.LocalizedStrings
import com.example.ui.AiExtractUiState
import com.example.ui.AppUiState
import com.example.ui.QurilishViewModel
import com.example.ui.components.CheckBadge
import com.example.ui.components.NormNeededBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.VerifyBadge
import com.example.ui.theme.AppTheme
import com.example.ui.theme.FormulaTextStyle
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.TabularNumberStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalculatorScreen(
    state: AppUiState,
    strings: LocalizedStrings,
    viewModel: QurilishViewModel,
    onJumpToMarket: () -> Unit,
    onShowUpgrade: () -> Unit
) {
    val context = LocalContext.current
    var calcMode by remember { mutableIntStateOf(0) } // 0=Standard, 1=AI Prompt, 2=Detailed Pro
    var showVersions by remember { mutableStateOf(false) }
    var editingPriceItem by remember { mutableStateOf<CalculatedLineItem?>(null) }
    var saveDialogVisible by remember { mutableStateOf(false) }
    var saveName by remember { mutableStateOf("120 m² Brick House") }
    var aiPromptText by remember { mutableStateOf("") }

    val activeResult = if (calcMode == 2) state.detailedResult else state.standardResult

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .clip(RoundedCornerShape(20.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_house_1797940041970),
                    contentDescription = "House estimator hero",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xE0142742), Color(0x88142742), Color(0x22142742))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        strings.calcTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "k_w = ${ConstructionCalcEngine.fmt(activeResult.wasteFactorKw)} (+${ConstructionCalcEngine.fmt(state.standardInputs.wastePct, 1)}% otxod)",
                        style = FormulaTextStyle,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CheckBadge("[CHECK] prices")
                        VerifyBadge("N1–N6 norms")
                    }
                }
            }
        }

        // Mode Switcher
        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                val modes = listOf(strings.modeStandard, strings.modeAi, "${strings.modeDetail} ★")
                modes.forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = calcMode == idx,
                        onClick = { calcMode = idx },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = modes.size),
                        modifier = Modifier.testTag("calc_mode_$idx")
                    ) {
                        Text(label, maxLines = 1, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        // Mode-Specific Inputs
        when (calcMode) {
            0 -> item { StandardInputsCard(state, strings, viewModel) }
            1 -> item {
                AiPromptExtractorCard(
                    promptText = aiPromptText,
                    onPromptChange = { aiPromptText = it },
                    extractState = state.aiExtractState,
                    strings = strings,
                    onExtract = { viewModel.runAiParameterExtraction(aiPromptText) },
                    onApply = {
                        viewModel.applyExtractedParams(it)
                        calcMode = 0
                    }
                )
            }
            2 -> item { DetailedProInputsCard(state, viewModel, onShowUpgrade) }
        }

        // Grand Total Cost Summary (strict [CHECK] propagation!)
        item {
            CostSummaryCard(
                result = activeResult,
                strings = strings,
                onCopyJson = { viewModel.copyBoqJson(context, detailed = calcMode == 2) },
                onSaveVersion = { saveDialogVisible = true },
                onToggleVersions = { showVersions = !showVersions },
                onPdfClick = onShowUpgrade
            )
        }

        // Versions History & Compare Drawer
        if (showVersions) {
            item {
                VersionsHistoryCard(
                    estimates = state.savedEstimates,
                    onDelete = { viewModel.deleteEstimate(it) }
                )
            }
        }

        // Warnings (N2 review note / approximate thickness / KMK seismic zone)
        if (activeResult.warnings.isNotEmpty()) {
            item {
                val sem = AppTheme.semantic
                Surface(
                    color = sem.checkBg.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, sem.checkBorder.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        activeResult.warnings.forEach { warn ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                                Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = sem.checkFg, modifier = Modifier.size(16.dp))
                                Text(warn, style = MaterialTheme.typography.bodySmall, color = sem.checkFg)
                            }
                        }
                    }
                }
            }
        }

        // BOQ Section Header
        item {
            SectionHeader(
                title = "Bill of Quantities (${activeResult.lineItems.size} items)",
                subtitle = "Tap any row to expand exact Formula & Q_net / Q_final / Q_buy stages"
            )
        }

        // Line Items
        items(activeResult.lineItems, key = { it.lineItemId }) { item ->
            BoqLineItemCard(
                item = item,
                strings = strings,
                onEditPrice = { editingPriceItem = item },
                onRequestQuote = {
                    viewModel.requestQuoteForLineItem(
                        lineItemId = item.lineItemId,
                        name = item.name,
                        category = item.marketplaceCategory,
                        qty = item.qBuy ?: 0.0,
                        unit = item.buyUnit,
                        region = state.profile?.region ?: "Toshkent shahri"
                    )
                    onJumpToMarket()
                }
            )
        }
    }

    // Attach / Clear Unit Price Dialog
    editingPriceItem?.let { target ->
        PriceEntryDialog(
            item = target,
            onDismiss = { editingPriceItem = null },
            onSave = { price, supplier, days ->
                viewModel.setLineItemPrice(target.lineItemId, price, supplier, days)
                editingPriceItem = null
            }
        )
    }

    // Save Estimate Version Dialog
    if (saveDialogVisible) {
        AlertDialog(
            onDismissRequest = { saveDialogVisible = false },
            title = { Text(strings.saveVersion) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Saves an immutable snapshot (v${(state.savedEstimates.maxOfOrNull { it.version } ?: 0) + 1}) with current N1–N6 norm values.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = saveName,
                        onValueChange = { saveName = it },
                        label = { Text("Estimate name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveEstimateVersion(
                        name = saveName,
                        mode = when (calcMode) { 1 -> "ai"; 2 -> "detail"; else -> "standard" }
                    )
                    saveDialogVisible = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { saveDialogVisible = false }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StandardInputsCard(
    state: AppUiState,
    strings: LocalizedStrings,
    viewModel: QurilishViewModel
) {
    val inp = state.standardInputs
    var wallText by remember(inp.netWallAreaM2) { mutableStateOf(ConstructionCalcEngine.fmt(inp.netWallAreaM2, 2).replace(",", "")) }
    var concreteText by remember(inp.concreteVolumeM3) { mutableStateOf(ConstructionCalcEngine.fmt(inp.concreteVolumeM3, 2).replace(",", "")) }
    var wasteText by remember(inp.wastePct) { mutableStateOf(ConstructionCalcEngine.fmt(inp.wastePct, 1).replace(",", "")) }
    var truckText by remember(inp.truckVolumeM3) { mutableStateOf(inp.truckVolumeM3?.toString().orEmpty()) }
    var palletText by remember(inp.palletSizePcs) { mutableStateOf(inp.palletSizePcs?.toString().orEmpty()) }

    ElevatedCard(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Project Inputs", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = inp.netWallAreaM2 == 180.0 && inp.concreteVolumeM3 == 45.0,
                        onClick = {
                            viewModel.updateStandardInputs {
                                it.copy(netWallAreaM2 = 180.0, concreteVolumeM3 = 45.0, wastePct = 5.0, useGrossPlusOpenings = false)
                            }
                        },
                        label = { Text("180m² / 45m³ Check") }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = wallText,
                    onValueChange = { raw ->
                        wallText = raw
                        raw.toDoubleOrNull()?.takeIf { it >= 0.0 }?.let { v ->
                            viewModel.updateStandardInputs { it.copy(netWallAreaM2 = v, useGrossPlusOpenings = false) }
                        }
                    },
                    label = { Text(strings.wallAreaLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("input_wall_area")
                )
                OutlinedTextField(
                    value = concreteText,
                    onValueChange = { raw ->
                        concreteText = raw
                        raw.toDoubleOrNull()?.takeIf { it >= 0.0 }?.let { v ->
                            viewModel.updateStandardInputs { it.copy(concreteVolumeM3 = v) }
                        }
                    },
                    label = { Text(strings.concreteVolLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("input_concrete_volume")
                )
            }

            Text("Wall thickness", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BrickThickness.entries.forEach { t ->
                    FilterChip(
                        selected = inp.brickThickness == t,
                        onClick = { viewModel.updateStandardInputs { it.copy(brickThickness = t) } },
                        label = { Text(if (t.verifyTag) "${t.label} [VERIFY]" else t.label) }
                    )
                }
            }

            Text("Concrete route (M300)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = inp.concreteRoute == ConcreteRoute.SITE_MIXED,
                    onClick = { viewModel.updateStandardInputs { it.copy(concreteRoute = ConcreteRoute.SITE_MIXED) } },
                    label = { Text("Site-mixed (F4a–c)") }
                )
                FilterChip(
                    selected = inp.concreteRoute == ConcreteRoute.READY_MIX,
                    onClick = { viewModel.updateStandardInputs { it.copy(concreteRoute = ConcreteRoute.READY_MIX) } },
                    label = { Text("Ready-mix (F4d)") }
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = wasteText,
                    onValueChange = { raw ->
                        wasteText = raw
                        raw.toDoubleOrNull()?.takeIf { it in 0.0..50.0 }?.let { v ->
                            viewModel.updateStandardInputs { it.copy(wastePct = v) }
                        }
                    },
                    label = { Text(strings.wasteLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = truckText,
                    onValueChange = { raw ->
                        truckText = raw
                        viewModel.updateStandardInputs { it.copy(truckVolumeM3 = raw.toDoubleOrNull()?.takeIf { v -> v > 0 }) }
                    },
                    label = { Text("Truck (m³)") },
                    placeholder = { Text("[VERIFY]") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = palletText,
                    onValueChange = { raw ->
                        palletText = raw
                        viewModel.updateStandardInputs { it.copy(palletSizePcs = raw.toIntOrNull()?.takeIf { v -> v > 0 }) }
                    },
                    label = { Text("Pallet (pcs)") },
                    placeholder = { Text("[VERIFY]") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun AiPromptExtractorCard(
    promptText: String,
    onPromptChange: (String) -> Unit,
    extractState: AiExtractUiState,
    strings: LocalizedStrings,
    onExtract: () -> Unit,
    onApply: (com.example.data.ExtractedHouseParams) -> Unit
) {
    ElevatedCard(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Text("AI Parameter Extractor (Gemini)", style = MaterialTheme.typography.titleMedium)
            }
            Text(
                "Describe your house in Uzbek, Russian, or English. AI extracts ONLY numeric dimensions — our deterministic engine computes all quantities.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = promptText,
                onValueChange = onPromptChange,
                label = { Text("e.g., 1-qavatli g'ishtli uy 120 m², devor 180 m², poydevor beton 45 m³, balandligi 3 m") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth().testTag("ai_prompt_input")
            )
            Button(
                onClick = onExtract,
                enabled = extractState !is AiExtractUiState.Loading && promptText.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
            ) {
                if (extractState is AiExtractUiState.Loading) {
                    CircularProgressIndicator(Modifier.size(20.dp), Color.White, strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Extract Parameters")
                }
            }

            when (extractState) {
                is AiExtractUiState.Success -> {
                    val p = extractState.params
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("What AI Understood (verify before calculating):", style = MaterialTheme.typography.labelLarge)
                            Text("• Total area: ${p.totalAreaM2 ?: "null"} m²", style = FormulaTextStyle)
                            Text("• Net wall area: ${p.netWallAreaM2 ?: "null"} m²", style = FormulaTextStyle)
                            Text("• Concrete M300: ${p.concreteVolumeM3 ?: "null"} m³", style = FormulaTextStyle)
                            Text("• Wall height: ${p.wallHeightM ?: "null"} m | Thickness: ${p.brickThickness ?: "null"}", style = FormulaTextStyle)
                            if (p.missingFields.isNotEmpty()) {
                                Text("Missing: ${p.missingFields.joinToString(", ")}", style = MaterialTheme.typography.bodySmall, color = AppTheme.semantic.checkFg)
                            }
                            Button(onClick = { onApply(p) }, modifier = Modifier.fillMaxWidth()) {
                                Text("Apply to Standard Engine")
                            }
                        }
                    }
                }
                is AiExtractUiState.Error -> {
                    Text(extractState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                else -> Unit
            }

            Text(strings.aiNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun DetailedProInputsCard(
    state: AppUiState,
    viewModel: QurilishViewModel,
    onShowUpgrade: () -> Unit
) {
    val d = state.detailedInputs
    var lenTxt by remember(d.footprintLengthM) { mutableStateOf(d.footprintLengthM.toString()) }
    var widTxt by remember(d.footprintWidthM) { mutableStateOf(d.footprintWidthM.toString()) }
    var footWTxt by remember(d.footingWidthM) { mutableStateOf(d.footingWidthM?.toString().orEmpty()) }
    var footHTxt by remember(d.footingHeightM) { mutableStateOf(d.footingHeightM?.toString().orEmpty()) }
    var beltWTxt by remember(d.beltWidthM) { mutableStateOf(d.beltWidthM?.toString().orEmpty()) }
    var beltHTxt by remember(d.beltHeightM) { mutableStateOf(d.beltHeightM?.toString().orEmpty()) }

    ElevatedCard(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Batafsil hisob (F0–F8 & W1–W8)", style = MaterialTheme.typography.titleMedium)
                OutlinedButton(onClick = onShowUpgrade, modifier = Modifier.height(48.dp)) {
                    Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Pro", style = MaterialTheme.typography.labelSmall)
                }
            }
            Text(
                "Engineer-supplied structural dimensions stay blank until entered — never guessed as defaults.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = lenTxt,
                    onValueChange = { raw -> lenTxt = raw; raw.toDoubleOrNull()?.let { v -> viewModel.updateDetailedInputs { it.copy(footprintLengthM = v) } } },
                    label = { Text("Length a (m)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = widTxt,
                    onValueChange = { raw -> widTxt = raw; raw.toDoubleOrNull()?.let { v -> viewModel.updateDetailedInputs { it.copy(footprintWidthM = v) } } },
                    label = { Text("Width b (m)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = footWTxt,
                    onValueChange = { raw -> footWTxt = raw; viewModel.updateDetailedInputs { it.copy(footingWidthM = raw.toDoubleOrNull()) } },
                    label = { Text("Footing b_f (m)") },
                    placeholder = { Text("Eng.") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = footHTxt,
                    onValueChange = { raw -> footHTxt = raw; viewModel.updateDetailedInputs { it.copy(footingHeightM = raw.toDoubleOrNull()) } },
                    label = { Text("Footing h_f (m)") },
                    placeholder = { Text("Eng.") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = beltWTxt,
                    onValueChange = { raw -> beltWTxt = raw; viewModel.updateDetailedInputs { it.copy(beltWidthM = raw.toDoubleOrNull()) } },
                    label = { Text("Belt b_belt (m)") },
                    placeholder = { Text("KMK") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = beltHTxt,
                    onValueChange = { raw -> beltHTxt = raw; viewModel.updateDetailedInputs { it.copy(beltHeightM = raw.toDoubleOrNull()) } },
                    label = { Text("Belt h_belt (m)") },
                    placeholder = { Text("KMK") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun CostSummaryCard(
    result: EstimateResult,
    strings: LocalizedStrings,
    onCopyJson: () -> Unit,
    onSaveVersion: () -> Unit,
    onToggleVersions: () -> Unit,
    onPdfClick: () -> Unit
) {
    val cs = result.costSummary
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.primary,
        contentColor = Color.White,
        tonalElevation = 3.dp
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(strings.totalEstimate, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.8f))
                    Spacer(Modifier.height(2.dp))
                    if (cs.grandTotalUzs != null) {
                        Text(ConstructionCalcEngine.fmtUzs(cs.grandTotalUzs), style = MaterialTheme.typography.headlineMedium, color = Color.White)
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CheckBadge("[CHECK]")
                            Text(
                                "${cs.missingMaterialPriceCount} prices / ${cs.missingLabourRateCount} labour missing",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                    }
                }
                if (cs.materialsTotalUzs != null) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Materials only", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.75f))
                        Text(ConstructionCalcEngine.fmtUzs(cs.materialsTotalUzs), style = TabularNumberStyle, color = Color.White)
                    }
                }
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onSaveVersion,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(48.dp).testTag("save_version_button")
                ) {
                    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.saveVersion, style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onCopyJson,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(48.dp).testTag("copy_json_button")
                ) {
                    Icon(Icons.Filled.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.copyJson, style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onToggleVersions,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Versions", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onPdfClick,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("PDF ★", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun VersionsHistoryCard(
    estimates: List<com.example.data.EstimateRecord>,
    onDelete: (String) -> Unit
) {
    ElevatedCard(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Saved Versions (Immutable N+1)", style = MaterialTheme.typography.titleSmall)
            if (estimates.isEmpty()) {
                Text("No saved versions yet. Tap Save Version to record a snapshot.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                estimates.forEach { est ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("v${est.version} • ${est.name}", style = MaterialTheme.typography.labelLarge)
                            Text(
                                "Wall ${ConstructionCalcEngine.fmt(est.wallAreaM2, 1)} m² • Concrete ${ConstructionCalcEngine.fmt(est.concreteVolumeM3, 1)} m³ • +${est.wastePct}%",
                                style = FormulaTextStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onDelete(est.id) }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete estimate", modifier = Modifier.size(20.dp))
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BoqLineItemCard(
    item: CalculatedLineItem,
    strings: LocalizedStrings,
    onEditPrice: () -> Unit,
    onRequestQuote: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val now = System.currentTimeMillis()
    val unitPrice = item.resolveUnitPrice(now)
    val matCost = item.resolveMaterialCost(now)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded },
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        item.lineItemId,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(item.name, style = MaterialTheme.typography.titleSmall)
                    Text("${item.trackingStage} • ${item.marketplaceCategory}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Hide formula" else "Show formula",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 3 stages: Q_net | Q_final | Q_buy
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                QtyColumn("Q_net", item.qNet?.let { "${ConstructionCalcEngine.fmt(it)} ${item.unit}" } ?: "—")
                QtyColumn("Q_final (+otxod)", item.qFinal?.let { "${ConstructionCalcEngine.fmt(it)} ${item.unit}" } ?: "—")
                QtyColumn("Q_buy (⌈ceil⌉)", item.qBuy?.let { "${ConstructionCalcEngine.fmt(it, if (item.buyUnit in listOf("pcs", "bags")) 0 else 4)} ${item.buyUnit}" } ?: "—", highlight = true)
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                when (item.uncertaintyTag) {
                    UncertaintyTag.VERIFY -> VerifyBadge("[VERIFY]")
                    UncertaintyTag.NORM_NEEDED -> NormNeededBadge("[NORM NEEDED]")
                    UncertaintyTag.UNDER_REVIEW -> CheckBadge("N2 REVIEW")
                    UncertaintyTag.NONE -> Unit
                }
                if (unitPrice == null) {
                    CheckBadge("Price: [CHECK]")
                } else {
                    Text(
                        "Price: ${ConstructionCalcEngine.fmtUzs(unitPrice)} / ${item.buyUnit}",
                        style = FormulaTextStyle,
                        color = AppTheme.semantic.verifiedFg
                    )
                }
                if (matCost != null) {
                    Text(
                        "Cost: ${ConstructionCalcEngine.fmtUzs(matCost)}",
                        style = TabularNumberStyle,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("${strings.formulaLabel}: ${item.formula}", style = FormulaTextStyle, fontWeight = FontWeight.Bold)
                    Text(item.formulaText, style = FormulaTextStyle, color = MaterialTheme.colorScheme.onSurface)
                    if (!item.secondaryPackNote.isNullOrBlank()) {
                        Text("Pack: ${item.secondaryPackNote}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (item.uncertaintyNote.isNotBlank()) {
                        Text(item.uncertaintyNote, style = MaterialTheme.typography.bodySmall, color = AppTheme.semantic.checkFg)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onEditPrice, modifier = Modifier.height(48.dp)) {
                            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Set price")
                        }
                        if (item.marketplaceCategory != "other") {
                            Button(onClick = onRequestQuote, modifier = Modifier.height(48.dp)) {
                                Icon(Icons.Filled.ShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("RFQ")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QtyColumn(label: String, value: String, highlight: Boolean = false) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            style = TabularNumberStyle,
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            fontFamily = MonoFontFamily
        )
    }
}

@Composable
private fun PriceEntryDialog(
    item: CalculatedLineItem,
    onDismiss: () -> Unit,
    onSave: (Double?, String, Int) -> Unit
) {
    var priceTxt by remember { mutableStateOf(item.price?.unitPriceUzs?.toLong()?.toString().orEmpty()) }
    var supplierTxt by remember { mutableStateOf(item.price?.supplierName.orEmpty()) }
    var validDaysTxt by remember { mutableStateOf("30") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Unit price: ${item.lineItemId}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Enter a dated quote per ${item.buyUnit}. Leave empty to revert to [CHECK].",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = priceTxt,
                    onValueChange = { priceTxt = it },
                    label = { Text("UZS per ${item.buyUnit}") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = supplierTxt,
                    onValueChange = { supplierTxt = it },
                    label = { Text("Supplier / Source name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = validDaysTxt,
                    onValueChange = { validDaysTxt = it },
                    label = { Text("Quote validity (days)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    priceTxt.toDoubleOrNull()?.takeIf { it > 0 },
                    supplierTxt,
                    validDaysTxt.toIntOrNull()?.coerceIn(1, 365) ?: 30
                )
            }) { Text("Save price") }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { onSave(null, "", 0) }) { Text("Clear [CHECK]") }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    )
}
