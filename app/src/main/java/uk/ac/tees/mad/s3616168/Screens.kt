package uk.ac.tees.mad.s3616168

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.core.content.ContextCompat
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import java.util.Locale

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    LaunchedEffect(Unit) {
        delay(1500)
        onFinished()
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("Food Label Scanner", style = MaterialTheme.typography.headlineLarge)
    }
}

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

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Scan a product", style = MaterialTheme.typography.headlineMedium)

        if (hasCameraPermission) {
            BarcodeScannerView(
                onBarcodeDetected = onLookup,
                modifier = Modifier.fillMaxWidth().height(260.dp)
            )
            Text("Point the camera at a product barcode.")
        } else {
            Text("Camera permission is needed to scan barcodes. You can also type the barcode below.")
            Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
                Text("Allow camera")
            }
        }

        OutlinedTextField(
            value = barcode,
            onValueChange = { input ->
                if (input.length <= 14 && input.all { it.isDigit() }) barcode = input
            },
            label = { Text("Or type the barcode") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true
        )
        Button(onClick = { onLookup(barcode) }, enabled = barcode.length >= 8) {
            Text("Look up product")
        }
        TextButton(onClick = onHistory) { Text("View history") }
    }
}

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
        Text("Product details", style = MaterialTheme.typography.headlineMedium)
        Text("Barcode: $barcode")

        when (val s = viewModel.state) {
            is DetailState.Success -> ProductInfo(s.product)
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

        Button(onClick = onBack) { Text("Back") }
    }
}
@Composable
fun ProductInfo(product: ProductDto) {
    val imageUrl = product.imageUrl
    if (imageUrl != null) {
        AsyncImage(
            model = imageUrl,
            contentDescription = product.name,
            modifier = Modifier.fillMaxWidth().height(200.dp)
        )
    }
    Text(product.name ?: "Unnamed product", style = MaterialTheme.typography.headlineSmall)
    product.brands?.let { Text(it) }
    product.nutriScore?.let { Text("Nutri-Score: ${it.uppercase()}") }

    Text("Nutrition per 100 g", style = MaterialTheme.typography.titleMedium)
    val n = product.nutriments
    NutritionRow("Energy", n?.energyKcal, "kcal")
    NutritionRow("Fat", n?.fat, "g")
    NutritionRow("Sugars", n?.sugars, "g")
    NutritionRow("Salt", n?.salt, "g")
    NutritionRow("Protein", n?.proteins, "g")

    val allergens = product.allergens.orEmpty()
    if (allergens.isNotEmpty()) {
        Text("Allergens", style = MaterialTheme.typography.titleMedium)
        Text(allergens.joinToString(", ") { it.substringAfter(":") })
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

@Composable
fun HistoryScreen(onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("History", style = MaterialTheme.typography.headlineMedium)
        Text("Your scanned products will appear here.")
        Button(onClick = onBack) { Text("Back") }
    }
}
