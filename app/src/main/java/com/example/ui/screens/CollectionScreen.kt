package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.DairyFormatters
import com.example.ui.theme.MeadowEmerald
import com.example.ui.theme.MeadowEmeraldLight
import com.example.data.MilkCollection
import com.example.data.DeliveryShift
import com.example.data.RateChart
import com.example.viewmodel.DairyDataSnapshot

/**
 * Doodh collection (supplier side): sample ka FAT/SNF bharte hi rate list se rate
 * aur kul raqam apne aap nikal aati hai. Record supplier ke naam se save hota hai.
 */
@Composable
fun CollectionScreen(
    snapshot: DairyDataSnapshot,
    selectedDateKey: String,
    onBack: () -> Unit,
    onSaveCollection: (
        supplierName: String,
        sampleNo: String,
        shift: DeliveryShift,
        quantityLiters: Double,
        fat: Double,
        snf: Double,
        ratePerLiter: Double,
        totalAmount: Double
    ) -> Unit,
    onDeleteCollection: (String) -> Unit,
    onUpdateFatSnf: (MilkCollection, Double, Double, Double) -> Unit,
    onAddGoods: (supplierName: String, itemName: String, quantity: Double, unit: String, ratePerUnit: Double, amount: Double) -> Unit,
    onAddSupplier: (String, String, String) -> Unit,
    onOpenProfile: (String) -> Unit,
    onDeleteSupplier: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var supplierName by remember { mutableStateOf("") }
    var sampleNo by remember { mutableStateOf("") }
    var shift by remember { mutableStateOf(DeliveryShift.MORNING) }
    var qtyText by remember { mutableStateOf("") }
    var fatText by remember { mutableStateOf("") }
    var snfText by remember { mutableStateOf("") }
    var rateOverrideText by remember { mutableStateOf("") }

    val qty = qtyText.toDoubleOrNull() ?: 0.0
    val fat = fatText.toDoubleOrNull() ?: 0.0
    val snf = snfText.toDoubleOrNull() ?: 0.0
    val chartRate = if (fat > 0.0 && snf > 0.0) {
        RateChart.rateFor(fat, snf, snapshot.importedRates, snapshot.rateOverrides)
    } else {
        0.0
    }
    val rateOverride = rateOverrideText.toDoubleOrNull() ?: 0.0
    val rate = if (rateOverride > 0.0) rateOverride else chartRate
    val total = DairyFormatters.roundTwoDecimals(qty * rate)
    val fatSnfOk = (fatText.isBlank() && snfText.isBlank()) || (fat > 0.0 && snf > 0.0)
    val canSave = supplierName.isNotBlank() && qty > 0.0 && fatSnfOk

    val todayCollections = remember(snapshot.collections, selectedDateKey) {
        snapshot.collections.filter { it.dateKey == selectedDateKey }
    }
    val todayLiters = DairyFormatters.roundTwoDecimals(todayCollections.sumOf { it.quantityLiters })
    val todayAmount = DairyFormatters.roundTwoDecimals(todayCollections.sumOf { it.totalAmount })

    // --- Supplier search (naam likhte hi detail) ---
    var searchQuery by remember { mutableStateOf("") }
    val searchResults = remember(searchQuery, snapshot.suppliers, snapshot.supplierSummaries, snapshot.collections) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) {
            emptyList()
        } else {
            val names = LinkedHashSet<String>()
            snapshot.suppliers.forEach { names.add(it.name) }
            snapshot.supplierSummaries.forEach { names.add(it.supplierName) }
            names.filter { it.lowercase().contains(q) }.map { name ->
                val summary = snapshot.supplierSummaries.firstOrNull { it.supplierName == name }
                val last = snapshot.collections
                    .filter { it.supplierName == name }
                    .maxByOrNull { it.createdAt?.seconds ?: 0L }
                Triple(name, summary, last)
            }
        }
    }

    // --- Line mode (ghar-ghar collection, automatic next) ---
    var newSupplierName by remember { mutableStateOf("") }
    var newSupplierPhone by remember { mutableStateOf("") }
    var newSupplierVillage by remember { mutableStateOf("") }
    // v3.0: supplier save ke baad bada confirmation popup.
    var supplierSavedName by remember { mutableStateOf<String?>(null) }
    // v3.0: Contacts picker (optional; mana kare to manual entry chalti hai).
    val pickSupplierContact = com.example.ui.components.rememberContactPicker { n, p ->
        if (p.isNotBlank()) newSupplierPhone = p
        if (newSupplierName.isBlank() && n.isNotBlank()) newSupplierName = n
    }

    // v3.0: Supplier save confirmation popup.
    supplierSavedName?.let { savedName ->
        com.example.ui.components.SaveSuccessDialog(
            title = "✅ Supplier जुड़ गया",
            name = savedName,
            onDismiss = { supplierSavedName = null }
        )
    }
    var lineActive by remember { mutableStateOf(false) }
    var lineIndex by remember { mutableStateOf(0) }
    var lineFinished by remember { mutableStateOf(false) }
    var routeSample by remember { mutableStateOf("") }
    var routeQtyText by remember { mutableStateOf("") }
    val routeQty = routeQtyText.toDoubleOrNull() ?: 0.0
    var lineSavedCount by remember { mutableStateOf(0) }
    var lineGoodsAmount by remember { mutableStateOf(0.0) }
    var lineGoodsCount by remember { mutableStateOf(0) }
    var gItem by remember { mutableStateOf("") }
    var gQtyText by remember { mutableStateOf("") }
    var gUnit by remember { mutableStateOf("BORI") }
    var gRateText by remember { mutableStateOf("") }
    val gQty = gQtyText.toDoubleOrNull() ?: 0.0
    val gRate = gRateText.toDoubleOrNull() ?: 0.0
    val gTotal = DairyFormatters.roundTwoDecimals(gQty * gRate)
    var lineLiters by remember { mutableStateOf(0.0) }
    var lineAmount by remember { mutableStateOf(0.0) }
    val roster = snapshot.suppliers

    fun advanceLine() {
        if (lineIndex < roster.size - 1) {
            lineIndex += 1
        } else {
            lineActive = false
            lineFinished = true
        }
    }

    LaunchedEffect(lineActive, lineIndex) {
        val sup = if (lineActive) roster.getOrNull(lineIndex) else null
        if (sup != null) {
            supplierName = sup.name
            sampleNo = ""
            qtyText = ""
            fatText = ""
            snfText = ""
        }
    }

    // Line mode ab DEFAULT hai: screen khulte hi (aur date/shift badalte hi)
    // line apne aap wahi se shuru hoti hai jahan us date+shift ki entry baaki hai।
    var lineAutoStarted by remember(selectedDateKey, shift) { mutableStateOf(false) }
    LaunchedEffect(roster, selectedDateKey, shift, lineAutoStarted) {
        if (!lineAutoStarted && roster.isNotEmpty() && !lineFinished) {
            lineAutoStarted = true
            lineSavedCount = 0
            lineGoodsAmount = 0.0
            lineGoodsCount = 0
            lineLiters = 0.0
            lineAmount = 0.0
            val firstPending = roster.indexOfFirst { sup ->
                snapshot.collections.none {
                    it.supplierName == sup.name && it.dateKey == selectedDateKey &&
                        it.parsedShift == shift
                }
            }
            lineIndex = if (firstPending >= 0) firstPending else 0
            lineActive = true
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "वापस"
                )
            }
            Column {
                Text(
                    text = "दूध Collection (FAT/SNF)",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = DairyFormatters.formatShortDateHi(selectedDateKey),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!lineActive) {
            item(key = "supplier_search") {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Supplier खोजो",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            label = { Text("नाम लिखो — detail तुरंत आ जाएगी") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (searchQuery.isNotBlank()) {
                            if (searchResults.isEmpty()) {
                                Text(
                                    text = "इस नाम का कोई supplier नहीं मिला।",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                searchResults.forEach { (name, summary, last) ->
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = name,
                                                style = MaterialTheme.typography.bodyLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.weight(1f)
                                            )
                                            OutlinedButton(onClick = {
                                                supplierName = name
                                                searchQuery = ""
                                            }) {
                                                Text("Entry भरो")
                                            }
                                        }
                                        if (summary != null) {
                                            Text(
                                                text = "कुल: ${summary.entriesCount} बार • " +
                                                    "${DairyFormatters.formatLiters(summary.totalLiters)} • " +
                                                    DairyFormatters.formatRupees(summary.totalAmount),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (last != null) {
                                            Text(
                                                text = "आखिरी: ${DairyFormatters.formatShortDateHi(last.dateKey)} • " +
                                                    "FAT ${last.fat} / SNF ${last.snf} • " +
                                                    "${DairyFormatters.formatRupees(last.ratePerLiter)}/लीटर",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            }

            item(key = "supplier_line") {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "🚶 Line — घर-घर Collection",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        when {
                            lineFinished -> {
                                Text(
                                    text = "✅ Line पूरी हो गई! $lineSavedCount घरों से दूध लिया • " +
                                        "कुल ${DairyFormatters.formatLiters(lineLiters)} " +
                                        "(rate dairy par FAT/SNF ke baad lagega)" +
                                        if (lineGoodsCount > 0) {
                                            " • समान दिया: ${DairyFormatters.formatRupees(DairyFormatters.roundToRupee(lineGoodsAmount))} ($lineGoodsCount बार)"
                                        } else {
                                            ""
                                        },
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                OutlinedButton(onClick = { lineFinished = false }) {
                                    Text("ठीक है")
                                }
                            }
                            lineActive -> {
                                Text(
                                    text = "घर ${lineIndex + 1} / ${roster.size}: " +
                                        (roster.getOrNull(lineIndex)?.name ?: ""),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Sirf sample number aur litre bharo — rate dairy par " +
                                        "FAT/SNF ke baad lagega. Save dabate hi agla ghar khud khulega।",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedTextField(
                                    value = routeSample,
                                    onValueChange = { routeSample = it },
                                    label = { Text("1. Sample Number (botal/bag par likha)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = routeQtyText,
                                    onValueChange = { routeQtyText = it },
                                    label = { Text("2. Doodh (Litre)") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    DeliveryShift.entries.forEach { option ->
                                        FilterChip(
                                            selected = shift == option,
                                            onClick = { shift = option },
                                            label = { Text(option.label) }
                                        )
                                    }
                                }
                                Button(
                                    onClick = {
                                        val cName = roster.getOrNull(lineIndex)?.name ?: ""
                                        if (cName.isNotBlank() && routeQty > 0.0) {
                                            onSaveCollection(
                                                cName, routeSample.trim(), shift,
                                                routeQty, 0.0, 0.0, 0.0, 0.0
                                            )
                                            lineSavedCount += 1
                                            lineLiters = DairyFormatters.roundTwoDecimals(lineLiters + routeQty)
                                            routeSample = ""
                                            routeQtyText = ""
                                            advanceLine()
                                        }
                                    },
                                    enabled = routeQty > 0.0,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Doodh Save — Agla Ghar",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { advanceLine() }) {
                                        Text("⏭ Skip — अगला घर")
                                    }
                                    OutlinedButton(onClick = { lineActive = false }) {
                                        Text("✖ Line बंद करो")
                                    }
                                }
                                HorizontalDivider()
                                val currentName = roster.getOrNull(lineIndex)?.name ?: ""
                                Text(
                                    text = "📦 समान दिया — $currentName को (खल/चारा)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("सरसों खल", "खल", "चारा").forEach { preset ->
                                        FilterChip(
                                            selected = gItem == preset,
                                            onClick = { gItem = preset },
                                            label = { Text(preset) }
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = gItem,
                                    onValueChange = { gItem = it },
                                    label = { Text("समान का नाम") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedTextField(
                                        value = gQtyText,
                                        onValueChange = { gQtyText = it },
                                        label = { Text("मात्रा") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = gRateText,
                                        onValueChange = { gRateText = it },
                                        label = { Text("Rate (₹)") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // v3.2: बोरी/किलो ab segmented pill control me (kaam wahi)
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Row(modifier = Modifier.padding(4.dp)) {
                                            listOf("BORI" to "बोरी", "KG" to "किलो").forEach { (unit, label) ->
                                                val isSel = gUnit == unit
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = if (isSel) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        Color.Transparent
                                                    },
                                                    modifier = Modifier.clickable { gUnit = unit }
                                                ) {
                                                    Text(
                                                        text = label,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = if (isSel) {
                                                            MaterialTheme.colorScheme.onPrimary
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurfaceVariant
                                                        },
                                                        modifier = Modifier.padding(
                                                            horizontal = 16.dp,
                                                            vertical = 7.dp
                                                        )
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (gTotal > 0.0) {
                                        Text(
                                            text = "कुल: ${DairyFormatters.formatRupees(gTotal)}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                Button(
                                    onClick = {
                                        onAddGoods(
                                            currentName,
                                            gItem.trim(),
                                            gQty,
                                            gUnit,
                                            gRate,
                                            gTotal
                                        )
                                        lineGoodsAmount = DairyFormatters.roundTwoDecimals(lineGoodsAmount + gTotal)
                                        lineGoodsCount += 1
                                        gQtyText = ""
                                        gRateText = ""
                                    },
                                    enabled = currentName.isNotBlank() && gItem.isNotBlank() && gQty > 0.0 && gRate > 0.0,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                ) {
                                    Text(
                                        text = "सामान जोड़ो",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                val todaysGoodsForCurrent = snapshot.supplierTransactions.filter {
                                    it.supplierName == currentName && it.dateKey == selectedDateKey &&
                                        it.type == "GOODS" && !it.isHome
                                }
                                if (todaysGoodsForCurrent.isNotEmpty()) {
                                    Text(
                                        text = "आज इस घर को दिया: " + todaysGoodsForCurrent.joinToString(" • ") {
                                            "${it.itemName} ${DairyFormatters.formatRupees(it.amount)}"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            else -> {
                                if (roster.isEmpty()) {
                                    Text(
                                        text = "पहले अपने supplier (घर) एक-एक करके जोड़ो — फिर line शुरू करके " +
                                            "एक के बाद एक घर का दूध भरते जाओ, अगला घर अपने आप आएगा।",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    roster.forEachIndexed { index, sup ->
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "${index + 1}. ${sup.name}",
                                                style = MaterialTheme.typography.bodyLarge,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clickable { onOpenProfile(sup.name) }
                                            )
                                            IconButton(onClick = { onDeleteSupplier(sup.id) }) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Delete,
                                                    contentDescription = "हटाओ",
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }
                                    }
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = newSupplierName,
                                            onValueChange = { newSupplierName = it },
                                            label = { Text("नया supplier / घर") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedButton(
                                            onClick = {
                                                if (newSupplierName.isNotBlank()) {
                                                    val addedName = newSupplierName.trim()
                                                    onAddSupplier(
                                                        addedName,
                                                        newSupplierPhone.trim(),
                                                        newSupplierVillage.trim()
                                                    )
                                                    supplierSavedName = addedName
                                                    newSupplierName = ""
                                                    newSupplierPhone = ""
                                                    newSupplierVillage = ""
                                                }
                                            }
                                        ) {
                                            Text("जोड़ो")
                                        }
                                    }
                                    OutlinedTextField(
                                        value = newSupplierPhone,
                                        onValueChange = { newSupplierPhone = it },
                                        label = { Text("Phone / WhatsApp नंबर (sheet भेजने के लिए)") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    androidx.compose.material3.TextButton(
                                        onClick = pickSupplierContact
                                    ) {
                                        Text("📇 Contacts से नंबर चुनें")
                                    }
                                    OutlinedTextField(
                                        value = newSupplierVillage,
                                        onValueChange = { newSupplierVillage = it },
                                        label = { Text("गाँव / घर की जानकारी (route)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                Button(
                                    onClick = {
                                        lineSavedCount = 0
                                        lineGoodsAmount = 0.0
                                        lineGoodsCount = 0
                                        lineLiters = 0.0
                                        lineAmount = 0.0
                                        lineIndex = 0
                                        lineFinished = false
                                        lineActive = true
                                    },
                                    enabled = roster.isNotEmpty(),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("🚶 Line शुरू करो")
                                }
                            }
                        }
                    }
                }
            }

            if (!lineActive) {
            item(key = "collection_form") {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = supplierName,
                            onValueChange = { supplierName = it },
                            label = { Text("सप्लायर का नाम") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = sampleNo,
                                onValueChange = { sampleNo = it },
                                label = { Text("सैंपल नंबर") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = qtyText,
                                onValueChange = { qtyText = it },
                                label = { Text("दूध (लीटर)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DeliveryShift.entries.forEach { option ->
                                FilterChip(
                                    selected = shift == option,
                                    onClick = { shift = option },
                                    label = { Text(option.label) }
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = fatText,
                                onValueChange = { fatText = it },
                                label = { Text("FAT (जैसे 5.0)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = snfText,
                                onValueChange = { snfText = it },
                                label = { Text("SNF (जैसे 7.9)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (fat > 0.0 && snf > 0.0) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "रेट: ${DairyFormatters.formatRupees(rate)} / लीटर",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (qty > 0.0) {
                                    Text(
                                        text = "कुल रकम: ${DairyFormatters.formatRupees(total)}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (snf < 8.0) {
                                    Text(
                                        text = "नोट: SNF 8.0 से कम है, इसलिए ₹0.75 प्रति पॉइंट कटौती लगी है।",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = rateOverrideText,
                                onValueChange = { rateOverrideText = it },
                                label = { Text("Apna rate (₹/Litre) — khaali rakho to chart rate") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (rateOverride > 0.0) {
                                Text(
                                    text = "Is entry par tumhara rate lagega: ${DairyFormatters.formatRupees(rate)}/Litre",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                        if (fatText.isBlank() && snfText.isBlank()) {
                            Text(
                                text = "FAT/SNF खाली छोड़ोगे तो entry pending दर्ज होगी — dairy पर machine से निकालकर नीचे वाली list से बाद में भर सकेंगे।",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Button(
                            onClick = {
                                onSaveCollection(
                                    supplierName.trim(),
                                    sampleNo.trim(),
                                    shift,
                                    qty,
                                    fat,
                                    snf,
                                    rate,
                                    total
                                )
                                if (lineActive) {
                                    lineSavedCount += 1
                                    lineLiters = DairyFormatters.roundTwoDecimals(lineLiters + qty)
                                    lineAmount = DairyFormatters.roundTwoDecimals(lineAmount + total)
                                    advanceLine()
                                }
                                sampleNo = ""
                                qtyText = ""
                                fatText = ""
                                snfText = ""
                                rateOverrideText = ""
                            },
                            enabled = canSave,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("दूध दर्ज करो")
                        }
                    }
                }
            }
            }

            val pendingToday = todayCollections.filter { it.fat == 0.0 }
            if (pendingToday.isNotEmpty()) {
                item(key = "pending_title") {
                    Text(
                        text = "🏭 Dairy par FAT/SNF Bharo (${pendingToday.size}) — naam, sample, litre pehle se save hai, sirf FAT/SNF bharo, rate khud lagega",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                items(items = pendingToday, key = { "pend_${it.id}" }) { col ->
                    PendingFatSnfRow(col = col, onUpdateFatSnf = onUpdateFatSnf, importedRates = snapshot.importedRates, rateOverrides = snapshot.rateOverrides)
                }
            }

            item(key = "day_totals") {
                val dayGoods = snapshot.supplierTransactions.filter {
                    it.dateKey == selectedDateKey && it.type == "GOODS" && !it.isHome
                }
                val dayGoodsTotal = DairyFormatters.roundToRupee(dayGoods.sumOf { it.amount })
                val goodsByItem = dayGoods
                    .groupBy { it.itemName to it.unit }
                    .map { (key, list) ->
                        Triple(
                            key.first,
                            key.second,
                            DairyFormatters.roundToRupee(list.sumOf { it.amount }) to
                                list.sumOf { it.quantity }
                        )
                    }
                val pendingCount = todayCollections.count { it.fat == 0.0 }
                // v3.2: modern deep-green gradient summary card (data bilkul wahi)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.linearGradient(listOf(MeadowEmerald, MeadowEmeraldLight))
                        )
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "दिन का कुल जोड़ — ${DairyFormatters.formatShortDateHi(selectedDateKey)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "कुल दूध लिया",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Text(
                            text = "${DairyFormatters.formatLiters(todayLiters)} • " +
                                DairyFormatters.formatRupees(DairyFormatters.roundToRupee(todayAmount)),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        if (pendingCount > 0) {
                            Text(
                                text = "⏳ $pendingCount sample का FAT/SNF बाकी है — उनकी रकम भरते ही इसमें जुड़ जाएगी।",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFFFE082)
                            )
                        }
                        Text(
                            text = "कुल समान दिया: ${DairyFormatters.formatRupees(dayGoodsTotal)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                        goodsByItem.forEach { (itemName, unit, amtQty) ->
                            Text(
                                text = "• $itemName: ${amtQty.second} ${if (unit == "KG") "किलो" else "बोरी"} • ${DairyFormatters.formatRupees(amtQty.first)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.92f)
                            )
                        }
                    }
                }
            }

            item(key = "collection_today_title") {
                Text(
                    // v3.2: kul jod par Vijay ka round-off rule (poora rupaya, half-down) — sirf display
                    text = "आज का Collection — ${DairyFormatters.formatLiters(todayLiters)} • " +
                        DairyFormatters.formatRupees(DairyFormatters.roundToRupee(todayAmount)),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (todayCollections.isEmpty()) {
                item(key = "collection_empty") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "आज अभी कोई दूध दर्ज नहीं हुआ। ऊपर पहला sample भरो।",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp)
                        )
                    }
                }
            } else {
                items(items = todayCollections, key = { "col_${it.id}" }) { col ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = col.supplierName +
                                        if (col.sampleNo.isNotBlank()) " • सैंपल ${col.sampleNo}" else "",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (col.fat == 0.0) {
                                        "${col.parsedShift.label} • " +
                                            "${DairyFormatters.formatLiters(col.quantityLiters)} • " +
                                            "FAT/SNF बाकी है"
                                    } else {
                                        "${col.parsedShift.label} • " +
                                            "${DairyFormatters.formatLiters(col.quantityLiters)} • " +
                                            "FAT ${col.fat} / SNF ${col.snf} • " +
                                            "${DairyFormatters.formatRupees(col.ratePerLiter)}/लीटर"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (col.fat == 0.0) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                            Text(
                                text = DairyFormatters.formatRupees(col.totalAmount),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(onClick = { onDeleteCollection(col.id) }) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = "हटाओ",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }

            if (snapshot.supplierSummaries.isNotEmpty()) {
                item(key = "supplier_totals_title") {
                    Text(
                        text = "सप्लायरों का कुल हिसाब",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                items(items = snapshot.supplierSummaries, key = { "sup_${it.supplierName}" }) { sup ->
                    // v3.2: safed rounded card + avatar initial; rakam par round-off
                    // rule (poora rupaya, half-down) — sirf display, entry exact rehti hai
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = sup.supplierName.trim().firstOrNull()?.uppercase() ?: "?",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = sup.supplierName,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "${sup.entriesCount} बार • ${DairyFormatters.formatLiters(sup.totalLiters)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = DairyFormatters.formatRupees(
                                    DairyFormatters.roundToRupee(sup.totalAmount)
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PendingFatSnfRow(
    col: MilkCollection,
    onUpdateFatSnf: (MilkCollection, Double, Double, Double) -> Unit,
    importedRates: Map<String, Double>,
    rateOverrides: Map<String, Double>
) {
    var fatText by remember(col.id) { mutableStateOf("") }
    var snfText by remember(col.id) { mutableStateOf("") }
    var overrideText by remember(col.id) { mutableStateOf("") }
    val fat = fatText.toDoubleOrNull() ?: 0.0
    val snf = snfText.toDoubleOrNull() ?: 0.0
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = col.supplierName +
                    if (col.sampleNo.isNotBlank()) " • सैंपल ${col.sampleNo}" else "",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "${col.parsedShift.label} • ${DairyFormatters.formatLiters(col.quantityLiters)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = fatText,
                    onValueChange = { fatText = it },
                    label = { Text("FAT") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = snfText,
                    onValueChange = { snfText = it },
                    label = { Text("SNF") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = { onUpdateFatSnf(col, fat, snf, overrideText.toDoubleOrNull() ?: 0.0) },
                    enabled = fat > 0.0 && snf > 0.0,
                    modifier = Modifier.align(Alignment.CenterVertically)
                ) {
                    Text("Rate लगाओ")
                }
            }
            if (fat > 0.0 && snf > 0.0) {
                val chartRate = RateChart.rateFor(fat, snf, importedRates, rateOverrides)
                val effRate = overrideText.toDoubleOrNull()?.takeIf { it > 0.0 } ?: chartRate
                Text(
                    text = "Chart rate: ${DairyFormatters.formatRupees(chartRate)}/Litre • " +
                        "Kul: ${DairyFormatters.formatRupees(DairyFormatters.roundTwoDecimals(col.quantityLiters * effRate))}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                OutlinedTextField(
                    value = overrideText,
                    onValueChange = { overrideText = it },
                    label = { Text("Apna rate (₹/Litre) — khaali = chart rate") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
