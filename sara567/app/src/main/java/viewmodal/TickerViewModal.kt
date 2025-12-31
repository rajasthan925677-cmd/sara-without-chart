package viewmodal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.IgnoreExtraProperties
import firebase.FirebaseTickerHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

@IgnoreExtraProperties
data class HomeTickerState(
    var adminMessage: String = "Welcome to Sara 567.",
    var whatsapp1: String = "",
    var whatsapp2: String = "",
    val isLoading: Boolean = true,
    val error: String? = null
)

class HomeTickerViewModel(
    private val firebaseHelper: FirebaseTickerHelper = FirebaseTickerHelper()
) : ViewModel() {

    private val _state = MutableStateFlow(HomeTickerState())
    val state: StateFlow<HomeTickerState> = _state

    init {
        loadTicker()
    }

    private fun loadTicker() {
        viewModelScope.launch {
            firebaseHelper.getHomeTicker()
                .catch { e ->
                 //   Log.e("HomeTickerViewModel", "Error fetching ticker: ${e.message}")
                    _state.value = _state.value.copy(
                        isLoading = false,
                        error = "Failed to load ticker data: ${e.message}"
                    )
                }
                .collect { ticker ->
                    _state.value = HomeTickerState(
                        adminMessage = ticker.adminMessage,
                        whatsapp1 = ticker.whatsapp1,
                        whatsapp2 = ticker.whatsapp2,
                        isLoading = false,
                        error = null
                    )
                }
        }
    }
}