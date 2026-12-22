package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Construction
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppRole
import com.example.ui.components.BrandWordmark
import com.example.ui.components.VerifiedStatusBadge

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingRoleScreen(
    onRoleSelected: (AppRole) -> Unit
) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                BrandWordmark()
                Text(
                    "Siz kimsiz? / Who are you?",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Choose your primary role. Homeowner activates immediately. Craftsman, Seller, and Company roles begin as Unverified until Admin approval.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                RoleOptionCard(
                    icon = Icons.Filled.Home,
                    title = "Foydalanuvchi (Homeowner / Client)",
                    subtitle = "Calculate house costs, save versions, post projects, track construction 24/7.",
                    verifiedNow = true,
                    tag = "role_card_client",
                    onClick = { onRoleSelected(AppRole.CLIENT) }
                )
                RoleOptionCard(
                    icon = Icons.Filled.Construction,
                    title = "Usta (Craftsman / Architect / Builder)",
                    subtitle = "Apply to E'lonlar, submit daily Live Tracker reports, showcase portfolio.",
                    verifiedNow = false,
                    tag = "role_card_usta",
                    onClick = { onRoleSelected(AppRole.USTA) }
                )
                RoleOptionCard(
                    icon = Icons.Filled.Storefront,
                    title = "Qurilish materiallari sotuvchisi (Seller)",
                    subtitle = "Manage store profile, publish products with dated prices, answer RFQs.",
                    verifiedNow = false,
                    tag = "role_card_seller",
                    onClick = { onRoleSelected(AppRole.SELLER) }
                )
                RoleOptionCard(
                    icon = Icons.Filled.Apartment,
                    title = "Kompaniya (Construction Company)",
                    subtitle = "Showcase projects, manage teams, receive leads, coordinate milestones.",
                    verifiedNow = false,
                    tag = "role_card_company",
                    onClick = { onRoleSelected(AppRole.COMPANY) }
                )

                Spacer(Modifier.height(4.dp))
                Text(
                    "Identity verification providers (Tez orada / coming soon):",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("OneID", "MyID", "Face ID", "Mobile ID", "ERI").forEach { provider ->
                        OutlinedButton(
                            onClick = {},
                            enabled = false,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("$provider • Tez orada", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoleOptionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    verifiedNow: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                VerifiedStatusBadge(
                    verified = verifiedNow,
                    label = if (verifiedNow) "Active immediately" else "Tasdiqlanmagan (Admin review)"
                )
            }
        }
    }
}
