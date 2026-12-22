package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.calc.ConstructionCalcEngine
import com.example.data.AppRole
import com.example.data.MarketProduct
import com.example.data.RoleStatus
import com.example.data.SeedData
import com.example.i18n.LocalizedStrings
import com.example.ui.AppUiState
import com.example.ui.QurilishViewModel
import com.example.ui.components.CheckBadge
import com.example.ui.components.DemoTag
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AppTheme
import com.example.ui.theme.TabularNumberStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MarketplaceScreen(
    state: AppUiState,
    strings: LocalizedStrings,
    viewModel: QurilishViewModel
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("all") }
    var selectedRegion by remember { mutableStateOf("All") }
    var mapView by remember { mutableStateOf(false) }
    var buyTarget by remember { mutableStateOf<MarketProduct?>(null) }
    var addProductOpen by remember { mutableStateOf(false) }

    val sellerRole = state.myRoles.firstOrNull { AppRole.fromKey(it.role) == AppRole.SELLER }
    val isVerifiedSeller = sellerRole?.status == RoleStatus.VERIFIED.key || state.isRealAdmin

    val filtered = remember(state.products, searchQuery, selectedCategory, selectedRegion) {
        state.products
            .filter { selectedCategory == "all" || it.category == selectedCategory }
            .filter { selectedRegion == "All" || it.region == selectedRegion }
            .filter {
                searchQuery.isBlank() ||
                    it.name.contains(searchQuery, ignoreCase = true) ||
                    it.sellerName.contains(searchQuery, ignoreCase = true) ||
                    it.sourceLabel.contains(searchQuery, ignoreCase = true)
            }
            // Known prices first, [CHECK] last
            .sortedWith(compareBy({ it.priceUzs == null }, { it.priceUzs ?: Double.MAX_VALUE }))
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = strings.marketTitle,
                subtitle = "14 Uzbekistan regions • Verified quotes replace [CHECK]",
                trailing = {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { mapView = !mapView }, modifier = Modifier.height(48.dp)) {
                            Icon(if (mapView) Icons.Filled.ViewList else Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (mapView) "List" else "Map")
                        }
                        if (state.activeRole == AppRole.SELLER || state.isRealAdmin) {
                            Button(
                                onClick = { if (isVerifiedSeller) addProductOpen = true },
                                enabled = isVerifiedSeller,
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text("Add")
                            }
                        }
                    }
                }
            )
        }

        if (state.activeRole == AppRole.SELLER && !isVerifiedSeller) {
            item {
                Surface(
                    color = AppTheme.semantic.checkBg,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Your Seller role is Tasdiqlanmagan (Unverified). Publishing unlocks after Admin approval.",
                        color = AppTheme.semantic.checkFg,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                placeholder = { Text("Search brick, cement, rebar, source...") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SeedData.marketplaceCategories.forEach { (key, label) ->
                    FilterChip(
                        selected = selectedCategory == key,
                        onClick = { selectedCategory = key },
                        label = { Text(label) }
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = selectedRegion == "All",
                    onClick = { selectedRegion = "All" },
                    label = { Text("All 14 regions") }
                )
                SeedData.regions.forEach { region ->
                    FilterChip(
                        selected = selectedRegion == region,
                        onClick = { selectedRegion = region },
                        label = { Text(region) }
                    )
                }
            }
        }

        if (mapView) {
            item {
                UzbekistanStoresMapCanvas(regionFilter = selectedRegion, productCount = filtered.size)
            }
        }

        if (filtered.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.Storefront, contentDescription = null, modifier = Modifier.size(32.dp))
                        Text("No materials match your filters", style = MaterialTheme.typography.titleSmall)
                        Text("Try selecting All 14 regions or clearing the search query.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { product ->
                ProductCard(
                    product = product,
                    commissionPct = state.commissionPct,
                    onBuy = { buyTarget = product },
                    onRfq = {
                        viewModel.requestQuoteForLineItem(
                            lineItemId = "MKT",
                            name = product.name,
                            category = product.category,
                            qty = 1.0,
                            unit = product.unit,
                            region = product.region
                        )
                    }
                )
            }
        }
    }

    buyTarget?.let { product ->
        AlertDialog(
            onDismissRequest = { buyTarget = null },
            title = { Text("Order Intent (No payment)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(product.name, style = MaterialTheme.typography.titleSmall)
                    Text("Source: ${product.sourceLabel} • ${product.region}", style = MaterialTheme.typography.bodySmall)
                    if (product.priceUzs != null) {
                        val comm = product.priceUzs * (state.commissionPct / 100.0)
                        Text("Price: ${ConstructionCalcEngine.fmtUzs(product.priceUzs)}", style = TabularNumberStyle)
                        Text(
                            "Platform commission (${String.format("%.1f", state.commissionPct)}%): ${ConstructionCalcEngine.fmtUzs(comm)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        CheckBadge("Price [CHECK] — request quote first")
                        Text(
                            "A configurable ${String.format("%.1f", state.commissionPct)}% B2B commission (2–5% Admin setting) applies only to confirmed store sales.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.requestQuoteForLineItem("ORDER", product.name, product.category, 1.0, product.unit, product.region)
                    buyTarget = null
                }) { Text("Record RFQ Intent") }
            },
            dismissButton = { TextButton(onClick = { buyTarget = null }) { Text("Close") } }
        )
    }

    if (addProductOpen) {
        AddProductDialog(
            onDismiss = { addProductOpen = false },
            onPublish = { name, cat, region, unit, price, note ->
                viewModel.publishProduct(name, cat, region, unit, price, note)
                addProductOpen = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProductCard(
    product: MarketProduct,
    commissionPct: Double,
    onBuy: () -> Unit,
    onRfq: () -> Unit
) {
    ElevatedCard(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(product.name, style = MaterialTheme.typography.titleSmall)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${product.region} • ${product.sellerName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (product.demoFlag) DemoTag()
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(6.dp)) {
                    Text(product.sourceLabel, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                }
                if (product.priceUzs == null) {
                    CheckBadge("[CHECK] / ${product.unit}")
                } else {
                    Text(
                        "${ConstructionCalcEngine.fmtUzs(product.priceUzs)} / ${product.unit}",
                        style = TabularNumberStyle,
                        color = AppTheme.semantic.verifiedFg,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (product.stockNote.isNotBlank()) {
                Text(product.stockNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onRfq, modifier = Modifier.weight(1f).height(48.dp)) {
                    Text("Request Quote")
                }
                Button(onClick = onBuy, modifier = Modifier.weight(1f).height(48.dp)) {
                    Icon(Icons.Filled.ShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Sotib olish")
                }
            }
            Text(
                "Commission hook: ${String.format("%.1f", commissionPct)}% (display only)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun UzbekistanStoresMapCanvas(regionFilter: String, productCount: Int) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(190.dp)
            .clip(RoundedCornerShape(18.dp)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                // Grid lines
                for (i in 1..6) {
                    drawLine(primary.copy(alpha = 0.08f), Offset(w * i / 7f, 0f), Offset(w * i / 7f, h), 1f)
                }
                for (j in 1..4) {
                    drawLine(primary.copy(alpha = 0.08f), Offset(0f, h * j / 5f), Offset(w, h * j / 5f), 1f)
                }
                val pins = listOf(
                    Offset(w * 0.65f, h * 0.34f), // Tashkent
                    Offset(w * 0.78f, h * 0.44f), // Fergana/Andijan
                    Offset(w * 0.48f, h * 0.56f), // Samarkand
                    Offset(w * 0.34f, h * 0.52f), // Bukhara
                    Offset(w * 0.22f, h * 0.30f)  // Khorezm / Karakalpakstan
                )
                pins.forEach { p ->
                    drawCircle(secondary.copy(alpha = 0.22f), radius = 20f, center = p)
                    drawCircle(secondary, radius = 8f, center = p)
                    drawCircle(Color.White, radius = 3f, center = p)
                }
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp)
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.9f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text("Schematic Store Map — $regionFilter", style = MaterialTheme.typography.labelMedium)
                Text("$productCount listings across Uzbekistan demo depots", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun AddProductDialog(
    onDismiss: () -> Unit,
    onPublish: (String, String, String, String, Double?, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("bag (50 kg)") }
    var priceTxt by remember { mutableStateOf("") }
    var stockNote by remember { mutableStateOf("") }
    var region by remember { mutableStateOf("Toshkent shahri") }
    var category by remember { mutableStateOf("cement") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Publish Product") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Product name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("Unit (e.g. pc, m³, bag)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = priceTxt,
                    onValueChange = { priceTxt = it },
                    label = { Text("Price UZS (blank = [CHECK])") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = stockNote, onValueChange = { stockNote = it }, label = { Text("Stock / delivery note") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SeedData.regions.take(5).forEach { r ->
                        FilterChip(selected = region == r, onClick = { region = r }, label = { Text(r) })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onPublish(name, category, region, unit, priceTxt.toDoubleOrNull()?.takeIf { it > 0 }, stockNote) },
                enabled = name.trim().length >= 3
            ) { Text("Publish") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
