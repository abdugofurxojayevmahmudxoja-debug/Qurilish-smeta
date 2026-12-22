package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.calc.ConstructionCalcEngine
import com.example.data.AppRole
import com.example.data.MemberTier
import com.example.data.RoleStatus
import com.example.data.SeedData
import com.example.i18n.LocalizedStrings
import com.example.i18n.supportedLanguages
import com.example.ui.AppUiState
import com.example.ui.QurilishViewModel
import com.example.ui.components.CheckBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.VerifiedStatusBadge
import com.example.ui.theme.AppTheme
import com.example.ui.theme.FormulaTextStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileSettingsScreen(
    state: AppUiState,
    strings: LocalizedStrings,
    viewModel: QurilishViewModel,
    onShowUpgrade: () -> Unit,
    onSignOut: () -> Unit
) {
    val activeRoleRecord = state.myRoles.firstOrNull { AppRole.fromKey(it.role) == state.activeRole }
    val isVerified = activeRoleRecord?.status == RoleStatus.VERIFIED.key || state.isRealAdmin
    var nameInput by remember(state.displayName) { mutableStateOf(state.displayName) }
    var bioInput by remember(state.profile?.bio) { mutableStateOf(state.profile?.bio.orEmpty()) }
    var wasteInput by remember(state.settings.wastePct) { mutableStateOf(state.settings.wastePct.toString()) }
    var thresholdInput by remember(state.settings.varianceThresholdPct) { mutableStateOf(state.settings.varianceThresholdPct.toString()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Profile Header
        item {
            ElevatedCard(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(state.displayName, style = MaterialTheme.typography.headlineSmall)
                            Text(state.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        VerifiedStatusBadge(
                            verified = isVerified,
                            label = if (isVerified) strings.verifiedBadge else strings.unverifiedBadge
                        )
                    }
                    Text("Active Role: ${state.activeRole.labelUz} (${state.activeRole.labelEn})", style = MaterialTheme.typography.labelLarge)
                    OutlinedTextField(value = nameInput, onValueChange = { nameInput = it }, label = { Text("Display Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = bioInput, onValueChange = { bioInput = it }, label = { Text("Bio / About") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { viewModel.saveProfile(nameInput, state.profile?.phone.orEmpty(), state.profile?.region ?: "Toshkent shahri", bioInput, state.profile?.specialty.orEmpty(), state.profile?.education.orEmpty(), state.profile?.portfolioNote.orEmpty()) },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Save Profile") }
                        OutlinedButton(onClick = onShowUpgrade, modifier = Modifier.height(48.dp)) {
                            Icon(Icons.Filled.WorkspacePremium, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Premium")
                        }
                    }
                }
            }
        }

        // Request Additional Roles
        item {
            ElevatedCard(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Multi-Role Requests", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(AppRole.CLIENT, AppRole.USTA, AppRole.SELLER, AppRole.COMPANY).forEach { role ->
                            val held = state.myRoles.any { AppRole.fromKey(it.role) == role }
                            FilterChip(
                                selected = held,
                                onClick = { if (!held) viewModel.selectInitialRole(role) else viewModel.switchActiveRole(role) },
                                label = { Text(if (held) "✓ ${role.labelUz}" else "+ ${role.labelUz}") }
                            )
                        }
                    }
                }
            }
        }

        // Admin Panel (visible ONLY to verified admin abdugofurxojayevmahmudxoja@gmail.com)
        if (state.isRealAdmin) {
            item {
                SectionHeader(
                    title = strings.adminPanel,
                    subtitle = "Approve role requests, assign ratings/tiers, set 2–5% commission"
                )
            }
            item {
                ElevatedCard(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Text("Marketplace Commission: ${String.format("%.1f", state.commissionPct)}%", style = MaterialTheme.typography.titleSmall)
                        }
                        Slider(
                            value = state.commissionPct.toFloat(),
                            onValueChange = { viewModel.adminSetCommission(it.toDouble()) },
                            valueRange = 2.0f..5.0f,
                            steps = 5
                        )
                    }
                }
            }
            items(state.allRolesAdmin, key = { it.id }) { req ->
                ElevatedCard(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("${req.displayName} — ${req.role} (${req.status})", style = MaterialTheme.typography.titleSmall)
                        Text("${req.email} • Tier: ${req.tier} • Rating: ${req.rating ?: "—"}", style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { viewModel.adminApproveRole(req.id, true, req.rating ?: 4.5, MemberTier.SILVER) },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Approve")
                            }
                            OutlinedButton(
                                onClick = { viewModel.adminApproveRole(req.id, false, 1.0, MemberTier.STANDARD) },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Reject")
                            }
                        }
                    }
                }
            }
        }

        // My Norms (N1-N6)
        item {
            SectionHeader(
                title = strings.myNorms,
                subtitle = "Editable per user • N2 mortar norm is flagged under review"
            )
        }
        items(state.norms, key = { it.code }) { norm ->
            var valTxt by remember(norm.value) { mutableStateOf(norm.value.toString()) }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, if (norm.underReview) AppTheme.semantic.checkBorder else MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${norm.code}: ${norm.description}", style = MaterialTheme.typography.labelLarge)
                            Text("${norm.appliesTo} (${norm.unit})", style = FormulaTextStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        OutlinedTextField(
                            value = valTxt,
                            onValueChange = { raw ->
                                valTxt = raw
                                raw.toDoubleOrNull()?.let { viewModel.updateNormValue(norm.code, it) }
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.width(100.dp)
                        )
                    }
                    if (norm.underReview) {
                        CheckBadge("UNDER REVIEW")
                        Text(ConstructionCalcEngine.N2_REVIEW_NOTE, style = MaterialTheme.typography.bodySmall, color = AppTheme.semantic.checkFg)
                    }
                }
            }
        }

        // Calculator Settings
        item {
            ElevatedCard(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings.settingsTitle, style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = wasteInput,
                            onValueChange = { wasteInput = it },
                            label = { Text("Default Waste %") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = thresholdInput,
                            onValueChange = { thresholdInput = it },
                            label = { Text("Variance Flag %") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Button(
                        onClick = {
                            viewModel.updateSettings(
                                wastePct = wasteInput.toDoubleOrNull() ?: 5.0,
                                varianceThresholdPct = thresholdInput.toDoubleOrNull() ?: 10.0,
                                bagKg = state.settings.defaultBagKg,
                                soundEnabled = state.settings.soundEnabled
                            )
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("Save Calculator Rules") }
                }
            }
        }

        // 18-Language Picker (RTL support for Persian & Dari)
        item {
            ElevatedCard(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Language (18 languages • RTL ready)", style = MaterialTheme.typography.titleSmall)
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        supportedLanguages.forEach { lang ->
                            FilterChip(
                                selected = state.languageCode == lang.code,
                                onClick = { viewModel.setLanguage(lang.code) },
                                label = {
                                    Text(if (lang.reviewed) lang.label else "${lang.label} • MT")
                                }
                            )
                        }
                    }
                    Text(
                        "MT = machine translated, needs review. Terms [CHECK], [VERIFY], formulas, and units stay untranslated.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Telegram Link & Sign Out
        item {
            ElevatedCard(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Telegram Bot: @Aqlli_hisob_bot (Qurilish hisobchisi Pro smeta)", style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Sign Out")
                    }
                }
            }
        }
    }
}
