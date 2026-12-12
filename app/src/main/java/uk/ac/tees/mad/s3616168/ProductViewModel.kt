package uk.ac.tees.mad.s3616168

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import kotlinx.coroutines.launch
import retrofit2.HttpException
import kotlin.coroutines.cancellation.CancellationException

sealed interface DetailState {
    object Loading : DetailState
    data class Success(val product: ProductDto, val fromCache: Boolean = false) : DetailState
    object NotFound : DetailState
    object Error : DetailState
}

class ProductViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = HistoryDatabase.get(application).historyDao()
    private val gson = Gson()

    var state by mutableStateOf<DetailState>(DetailState.Loading)
        private set

    private var loadedBarcode: String? = null

    fun load(barcode: String) {
        if (barcode == loadedBarcode && state is DetailState.Success) return
        loadedBarcode = barcode
        state = DetailState.Loading
        viewModelScope.launch {
            state = try {
                val response = ApiClient.api.getProduct(barcode, FIELDS)
                val product = response.product
                if (response.status == 1 && product != null) {
                    saveToHistory(barcode, product)
                    DetailState.Success(product)
                } else {
                    DetailState.NotFound
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: HttpException) {
                if (e.code() == 404) DetailState.NotFound else cachedOrError(barcode)
            } catch (e: Exception) {
                cachedOrError(barcode)
            }
        }
    }

    private suspend fun saveToHistory(barcode: String, product: ProductDto) {
        dao.upsert(
            HistoryItem(
                barcode = barcode,
                name = product.name,
                brands = product.brands,
                imageUrl = product.imageUrl,
                productJson = gson.toJson(product),
                scannedAt = System.currentTimeMillis()
            )
        )
    }

    /** Offline fallback: show the saved copy of the product if we have one. */
    private suspend fun cachedOrError(barcode: String): DetailState {
        val cached = dao.getByBarcode(barcode) ?: return DetailState.Error
        return try {
            DetailState.Success(gson.fromJson(cached.productJson, ProductDto::class.java), fromCache = true)
        } catch (e: Exception) {
            DetailState.Error
        }
    }

    companion object {
        private const val FIELDS =
            "product_name,brands,image_url,nutriscore_grade,ingredients_text,allergens_tags,nutriments"
    }
}