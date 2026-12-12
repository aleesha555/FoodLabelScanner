package uk.ac.tees.mad.s3616168

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HistoryViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = HistoryDatabase.get(application).historyDao()

    val items: StateFlow<List<HistoryItem>?> = dao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun delete(barcode: String) {
        viewModelScope.launch { dao.delete(barcode) }
    }

    fun clearAll() {
        viewModelScope.launch { dao.clearAll() }
    }
}
