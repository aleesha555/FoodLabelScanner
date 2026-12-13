package uk.ac.tees.mad.s3616168

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import java.util.Locale

/** Screens 600dp wide or more (tablets, phones in landscape) use a two-column layout. */
@Composable
private fun isWideScreen(): Boolean = LocalConfiguration.current.screenWidthDp >= 600

// ---------------------------------------------------------------- Splash

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    LaunchedEffect(Unit) {
        delay(1500)
        onFinished()
    }
    Box(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.primary),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "Food Label Scanner",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimary
            )
            Text(
                "Scan. Understand. Choose better.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onPrimary
            )
        }
    }
}

// ---------------------------------------------------------------- Scan

@Composable
fun ScanScreen(onLookup: (String) -> Unit, onHistory: () -> Unit) {
    var barcode by remember { mutableStateOf("") }
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasCameraPermission = granted }

    val cameraPart: @Composable (Modifier) -> Unit = { modifier ->
        Card(modifier, shape = RoundedCornerShape(16.dp)) {
            if (hasCameraPermission) {
                Column {
                    BarcodeScannerView(
                        onBarcodeDetected = onLookup,
                        modifier = Modifier.fillMaxWidth().height(240.dp)
                    )
                    Text(
                        "Point the camera at a product barcode.",
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                Column(
                    Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Camera permission is needed to scan barcodes. You can also type the barcode instead.")
                    Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
                        Text("Allow camera")
                    }
                }
            }
        }
    }

    val manualPart: @Composable (Modifier) -> Unit = { modifier ->
        Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = barcode,
                onValueChange = { input ->
                    if (input.length <= 14 && input.all { it.isDigit() }) barcode = input
                },
                label = { Text("Or type the barcode") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = { onLookup(barcode) },
                enabled = barcode.length >= 8,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Look up product")
            }
            OutlinedButton(onClick = onHistory, modifier = Modifier.fillMaxWidth()) {
                Text("View history")
            }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            "Scan a product",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        if (isWideScreen()) {
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                cameraPart(Modifier.weight(1f))
                manualPart(Modifier.weight(1f))
            }
        } else {
            cameraPart(Modifier.fillMaxWidth())
            manualPart(Modifier.fillMaxWidth())
        }
    }
}

// ---------------------------------------------------------------- Detail

@Composable
fun DetailScreen(
    barcode: String,
    onBack: () -> Unit,
    viewModel: ProductViewModel = viewModel()
) {
    LaunchedEffect(barcode) { viewModel.load(barcode) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "Product details",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Text("Barcode: $barcode", style = MaterialTheme.typography.bodyMedium)

        when (val s = viewModel.state) {
            is DetailState.Success -> {
                if (s.fromCache) {
                    Text(
                        "You are offline. Showing the saved copy of this product.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                ProductInfo(s.product)
            }
            DetailState.Loading -> Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CircularProgressIndicator()
                Text("Loading...")
            }
            DetailState.NotFound ->
                Text("Product not found in the Open Food Facts database.")
            DetailState.Error -> {
                Text("Could not load the product. Check your internet connection.")
                Button(onClick = { viewModel.load(barcode) }) { Text("Retry") }
            }
        }

        OutlinedButton(onClick = onBack) { Text("Back") }
    }
}

@Composable
fun ProductInfo(product: ProductDto) {
    if (isWideScreen()) {
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ProductHeader(product)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ProductDetails(product)
            }
        }
    } else {
        ProductHeader(product)
        ProductDetails(product)
    }
}

@Composable
private fun ProductHeader(product: ProductDto) {
    product.imageUrl?.let {
        AsyncImage(
            model = it,
            contentDescription = product.name,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .clip(RoundedCornerShape(16.dp))
        )
    }
    Text(
        product.name ?: "Unnamed product",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.SemiBold
    )
    product.brands?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
    product.nutriScore?.let { NutriScoreBadge(it) }
}

@Composable
private fun NutriScoreBadge(grade: String) {
    val letter = grade.uppercase()
    val (background, text) = when (letter) {
        "A" -> Color(0xFF038141) to Color.White
        "B" -> Color(0xFF85BB2F) to Color.Black
        "C" -> Color(0xFFFECB02) to Color.Black
        "D" -> Color(0xFFEE8100) to Color.Black
        "E" -> Color(0xFFE63E11) to Color.White
        else -> Color.Gray to Color.White
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Nutri-Score", style = MaterialTheme.typography.titleMedium)
        Box(
            Modifier.size(36.dp).clip(RoundedCornerShape(8.dp)).background(background),
            contentAlignment = Alignment.Center
        ) {
            Text(letter, color = text, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProductDetails(product: ProductDto) {
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Nutrition per 100 g", style = MaterialTheme.typography.titleMedium)
            val n = product.nutriments
            NutritionRow("Energy", n?.energyKcal, "kcal")
            NutritionRow("Fat", n?.fat, "g")
            NutritionRow("Sugars", n?.sugars, "g")
            NutritionRow("Salt", n?.salt, "g")
            NutritionRow("Protein", n?.proteins, "g")
        }
    }

    val allergens = product.allergens.orEmpty()
    if (allergens.isNotEmpty()) {
        Text("Allergens", style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            allergens.forEach { tag ->
                AssistChip(onClick = {}, label = { Text(tag.substringAfter(":")) })
            }
        }
    }

    product.ingredients?.let {
        Text("Ingredients", style = MaterialTheme.typography.titleMedium)
        Text(it)
    }

    Text(
        "Data: Open Food Facts. Information may be incomplete.",
        style = MaterialTheme.typography.bodySmall
    )
}

@Composable
fun NutritionRow(label: String, value: Double?, unit: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label)
        Text(if (value == null) "-" else String.format(Locale.UK, "%.1f %s", value, unit))
    }
}

// ---------------------------------------------------------------- History

@Composable
fun HistoryScreen(
    onBack: () -> Unit,
    onOpen: (String) -> Unit,
    viewModel: HistoryViewModel = viewModel()
) {
    val items by viewModel.items.collectAsState()

    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            "History",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        val list = items
        when {
            list == null -> CircularProgressIndicator()
            list.isEmpty() -> Text("Your scanned products will appear here.")
            else -> LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(list, key = { it.barcode }) { item ->
                    Card(Modifier.fillMaxWidth().clickable { onOpen(item.barcode) }) {
                        Row(
                            Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AsyncImage(
                                model = item.imageUrl,
                                contentDescription = item.name,
                                modifier = Modifier.size(56.dp).clip(RoundedCornerShape(8.dp))
                            )
                            Column(Modifier.weight(1f)) {
                                Text(
                                    item.name ?: "Unnamed product",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(item.brands ?: item.barcode, style = MaterialTheme.typography.bodySmall)
                            }
                            TextButton(onClick = { viewModel.delete(item.barcode) }) { Text("Delete") }
                        }
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = onBack) { Text("Back") }
            if (!list.isNullOrEmpty()) {
                TextButton(onClick = { viewModel.clearAll() }) { Text("Clear all") }
            }
        }
    }
}
