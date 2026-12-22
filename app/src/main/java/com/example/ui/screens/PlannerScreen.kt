package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.calc.ConstructionCalcEngine
import com.example.data.PlannerRoom
import com.example.i18n.LocalizedStrings
import com.example.ui.AppUiState
import com.example.ui.QurilishViewModel
import com.example.ui.components.SectionHeader
import com.example.ui.theme.FormulaTextStyle

@Composable
fun PlannerScreen(
    state: AppUiState,
    strings: LocalizedStrings,
    viewModel: QurilishViewModel,
    onTransferToCalculator: () -> Unit
) {
    var mode3D by remember { mutableIntStateOf(0) } // 0 = 2D Grid, 1 = 3D Isometric
    var newRoomName by remember { mutableStateOf("Bathroom") }
    var newRoomW by remember { mutableStateOf(3f) }
    var newRoomH by remember { mutableStateOf(2.5f) }

    val rooms = state.plannerRooms
    val minX = rooms.minOfOrNull { it.xM } ?: 0f
    val maxX = rooms.maxOfOrNull { it.xM + it.widthM } ?: 10f
    val minY = rooms.minOfOrNull { it.yM } ?: 0f
    val maxY = rooms.maxOfOrNull { it.yM + it.heightM } ?: 9f
    val extLen = (maxX - minX).toDouble()
    val extWid = (maxY - minY).toDouble()
    val pExt = 2.0 * (extLen + extWid)
    val floorArea = rooms.sumOf { (it.widthM * it.heightM).toDouble() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = strings.plannerTitle,
                subtitle = "Metre-scaled grid • Extruded 3D preview • Direct BOQ link"
            )
        }

        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = mode3D == 0,
                    onClick = { mode3D = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    icon = { Icon(Icons.Filled.GridOn, contentDescription = null, modifier = Modifier.size(16.dp)) }
                ) { Text("2D Floor Plan") }
                SegmentedButton(
                    selected = mode3D == 1,
                    onClick = { mode3D = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    icon = { Icon(Icons.Filled.ViewInAr, contentDescription = null, modifier = Modifier.size(16.dp)) }
                ) { Text("3D Preview") }
            }
        }

        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp)
                    .clip(RoundedCornerShape(18.dp)),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                if (mode3D == 0) {
                    FloorPlan2DCanvas(rooms = rooms)
                } else {
                    FloorPlan3DIsometricCanvas(rooms = rooms, wallHeightM = state.plannerWallHeightM.toFloat())
                }
            }
        }

        item {
            ElevatedCard(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Extracted Geometry Summary", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Footprint: ${ConstructionCalcEngine.fmt(extLen, 1)} × ${ConstructionCalcEngine.fmt(extWid, 1)} m  |  P_ext = ${ConstructionCalcEngine.fmt(pExt, 1)} m",
                        style = FormulaTextStyle
                    )
                    Text(
                        "Floor area: ${ConstructionCalcEngine.fmt(floorArea, 1)} m²  |  Gross ext wall = ${ConstructionCalcEngine.fmt(pExt * state.plannerWallHeightM, 1)} m²",
                        style = FormulaTextStyle
                    )
                    Text("Wall height H_wall: ${String.format("%.1f", state.plannerWallHeightM)} m", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = state.plannerWallHeightM.toFloat(),
                        onValueChange = { viewModel.updatePlannerWallHeight(it.toDouble()) },
                        valueRange = 2.4f..5.0f
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { viewModel.undoPlanner() },
                            enabled = state.plannerHistory.isNotEmpty(),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Undo")
                        }
                        Button(
                            onClick = {
                                viewModel.transferPlanToCalculator()
                                onTransferToCalculator()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("transfer_plan_button")
                        ) {
                            Icon(Icons.Filled.Calculate, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.calcFromPlan)
                        }
                    }
                }
            }
        }

        item {
            ElevatedCard(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Add Room to Grid", style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(
                        value = newRoomName,
                        onValueChange = { newRoomName = it },
                        label = { Text("Room label") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Width: ${"%.1f".format(newRoomW)} m  •  Length: ${"%.1f".format(newRoomH)} m", style = FormulaTextStyle)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Slider(value = newRoomW, onValueChange = { newRoomW = it }, valueRange = 2f..8f, modifier = Modifier.weight(1f))
                        Slider(value = newRoomH, onValueChange = { newRoomH = it }, valueRange = 2f..8f, modifier = Modifier.weight(1f))
                    }
                    Button(
                        onClick = { viewModel.addPlannerRoom(newRoomName, newRoomW, newRoomH) },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add Room")
                    }
                }
            }
        }
    }
}

@Composable
private fun FloorPlan2DCanvas(rooms: List<PlannerRoom>) {
    val textMeasurer = rememberTextMeasurer()
    val slate = MaterialTheme.colorScheme.primary
    val terra = MaterialTheme.colorScheme.secondary
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
        val maxXM = (rooms.maxOfOrNull { it.xM + it.widthM } ?: 10f).coerceAtLeast(10f)
        val maxYM = (rooms.maxOfOrNull { it.yM + it.heightM } ?: 9f).coerceAtLeast(9f)
        val scale = minOf(size.width / (maxXM + 1f), size.height / (maxYM + 1f))

        // Metre grid
        for (gx in 0..maxXM.toInt() + 1) {
            drawLine(gridColor.copy(alpha = 0.55f), Offset(gx * scale, 0f), Offset(gx * scale, (maxYM + 1f) * scale), 1f)
        }
        for (gy in 0..maxYM.toInt() + 1) {
            drawLine(gridColor.copy(alpha = 0.55f), Offset(0f, gy * scale), Offset((maxXM + 1f) * scale, gy * scale), 1f)
        }

        rooms.forEachIndexed { idx, r ->
            val left = r.xM * scale
            val top = r.yM * scale
            val w = r.widthM * scale
            val h = r.heightM * scale
            val fill = if (idx % 2 == 0) slate.copy(alpha = 0.14f) else terra.copy(alpha = 0.14f)
            drawRect(color = fill, topLeft = Offset(left, top), size = Size(w, h))
            drawRect(color = slate, topLeft = Offset(left, top), size = Size(w, h), style = Stroke(width = 6f))
            // Window indicator on top edge
            if (w > 40f) {
                drawLine(Color(0xFF0EA5E9), Offset(left + w * 0.3f, top), Offset(left + w * 0.7f, top), strokeWidth = 8f)
            }
            val label = "${r.label}\n${"%.1f".format(r.widthM)}×${"%.1f".format(r.heightM)}m"
            val measured = textMeasurer.measure(
                label,
                style = TextStyle(color = slate, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            )
            drawText(
                measured,
                topLeft = Offset(
                    left + (w - measured.size.width) / 2f,
                    top + (h - measured.size.height) / 2f
                )
            )
        }
    }
}

@Composable
private fun FloorPlan3DIsometricCanvas(rooms: List<PlannerRoom>, wallHeightM: Float) {
    val slate = MaterialTheme.colorScheme.primary
    val terra = MaterialTheme.colorScheme.secondary

    Canvas(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        val origin = Offset(size.width * 0.5f, size.height * 0.18f)
        val unit = minOf(size.width, size.height) / 18f
        val zScale = wallHeightM * unit * 0.75f

        fun iso(x: Float, y: Float, z: Float): Offset = Offset(
            origin.x + (x - y) * unit * 0.86f,
            origin.y + (x + y) * unit * 0.5f - z
        )

        rooms.forEachIndexed { idx, r ->
            val x1 = r.xM
            val y1 = r.yM
            val x2 = r.xM + r.widthM
            val y2 = r.yM + r.heightM

            val floor = Path().apply {
                moveTo(iso(x1, y1, 0f).x, iso(x1, y1, 0f).y)
                lineTo(iso(x2, y1, 0f).x, iso(x2, y1, 0f).y)
                lineTo(iso(x2, y2, 0f).x, iso(x2, y2, 0f).y)
                lineTo(iso(x1, y2, 0f).x, iso(x1, y2, 0f).y)
                close()
            }
            val rightWall = Path().apply {
                moveTo(iso(x2, y1, 0f).x, iso(x2, y1, 0f).y)
                lineTo(iso(x2, y2, 0f).x, iso(x2, y2, 0f).y)
                lineTo(iso(x2, y2, zScale).x, iso(x2, y2, zScale).y)
                lineTo(iso(x2, y1, zScale).x, iso(x2, y1, zScale).y)
                close()
            }
            val frontWall = Path().apply {
                moveTo(iso(x1, y2, 0f).x, iso(x1, y2, 0f).y)
                lineTo(iso(x2, y2, 0f).x, iso(x2, y2, 0f).y)
                lineTo(iso(x2, y2, zScale).x, iso(x2, y2, zScale).y)
                lineTo(iso(x1, y2, zScale).x, iso(x1, y2, zScale).y)
                close()
            }

            drawPath(floor, color = slate.copy(alpha = 0.12f))
            drawPath(rightWall, color = if (idx % 2 == 0) slate.copy(alpha = 0.75f) else terra.copy(alpha = 0.75f))
            drawPath(frontWall, color = if (idx % 2 == 0) slate.copy(alpha = 0.55f) else terra.copy(alpha = 0.55f))
            drawPath(rightWall, color = Color.White.copy(alpha = 0.65f), style = Stroke(2f))
            drawPath(frontWall, color = Color.White.copy(alpha = 0.65f), style = Stroke(2f))
        }
    }
}
