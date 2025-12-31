package viewmodal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import firebase.FirebaseHelper
import firebase.Game
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class HomeState(
    val games: List<Game> = emptyList(),
    val isLoading: Boolean = false,
    val message: String? = null,
    val error: String? = null
)

class HomeViewModel : ViewModel() {
    private val firebaseHelper = FirebaseHelper()
    private val _homeState = MutableStateFlow(HomeState())
    val homeState: StateFlow<HomeState> = _homeState
    private val lastActiveStates = mutableMapOf<String, Boolean>()
    private val _serverTime = MutableStateFlow<Date?>(null)
    private var serverTimeJob: Job? = null
    private var initialLoadDone = false

    init {
        viewModelScope.launch {
            try {
                firebaseHelper.ensureServerTimeDoc()
                monitorServerTime()
                listenToGames()
            } catch (e: Exception) {
                _homeState.value = _homeState.value.copy(
                    isLoading = false,
                    error = "Failed to initialize data: ${e.message}"
                )
            }
        }
    }

    private suspend fun monitorServerTime() {
        serverTimeJob?.cancel()
        serverTimeJob = viewModelScope.launch(Dispatchers.IO) {
            while (isActive) {
                try {
                    val serverTime = firebaseHelper.getServerTime()
                    withContext(Dispatchers.Main) {
                        _serverTime.value = serverTime
                    }
                } catch (e: Exception) {
                    if (e.message?.contains("PERMISSION_DENIED") == true) {
                        serverTimeJob?.cancel()
                        return@launch
                    }
                    withContext(Dispatchers.Main) {
                        _serverTime.value = Date()
                    }
                }
                delay(30000)
            }
        }
    }

    private fun listenToGames() {
        if (!initialLoadDone) {
            _homeState.value = HomeState(isLoading = true)
        }

        firebaseHelper.listenGames { games ->
            viewModelScope.launch(Dispatchers.Default) {
                val serverTime = _serverTime.value ?: Date()
                val updatedGames = games.map { game ->
                    val isActive = checkCardActive(game, serverTime)
                    // Log to verify data
                    println("Updating game: ${game.gameName}, isActive: $isActive, enabled: ${game.enabled}")
                    if (lastActiveStates[game.id] == false && isActive) {
                        firebaseHelper.resetResults(game.id) { success ->
                            if (!success) {
                                _homeState.value = _homeState.value.copy(error = "Failed to reset results")
                            }
                        }
                    }
                    lastActiveStates[game.id] = isActive
                    game.copy(isCardActive = isActive)
                }

                withContext(Dispatchers.Main) {
                    _homeState.value = HomeState(
                        games = updatedGames,
                        isLoading = false,
                        message = if (updatedGames.isEmpty()) "No games found!" else null,
                        error = null
                    )
                    initialLoadDone = true
                }
            }
        }
    }

    private fun checkCardActive(game: Game, serverTime: Date): Boolean {
        val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())

        val openTimeStr = game.openTime.trim()
        val openCal = if (openTimeStr.isNotEmpty()) {
            try {
                Calendar.getInstance().apply {
                    time = sdf.parse(openTimeStr) ?: Date()
                }
            } catch (e: ParseException) {
                Calendar.getInstance().apply { time = serverTime }
            }
        } else {
            Calendar.getInstance().apply { time = serverTime }
        }

        val closeTimeStr = game.closeTime.trim()
        val closeCal = if (closeTimeStr.isNotEmpty()) {
            try {
                Calendar.getInstance().apply {
                    time = sdf.parse(closeTimeStr) ?: Date()
                }
            } catch (e: ParseException) {
                Calendar.getInstance().apply {
                    time = serverTime
                    add(Calendar.HOUR_OF_DAY, 1)
                }
            }
        } else {
            Calendar.getInstance().apply {
                time = serverTime
                add(Calendar.HOUR_OF_DAY, 1)
            }
        }

        val todayCal = Calendar.getInstance().apply { time = serverTime }
        openCal.set(Calendar.YEAR, todayCal.get(Calendar.YEAR))
        openCal.set(Calendar.MONTH, todayCal.get(Calendar.MONTH))
        openCal.set(Calendar.DAY_OF_MONTH, todayCal.get(Calendar.DAY_OF_MONTH))

        closeCal.set(Calendar.YEAR, todayCal.get(Calendar.YEAR))
        closeCal.set(Calendar.MONTH, todayCal.get(Calendar.MONTH))
        closeCal.set(Calendar.DAY_OF_MONTH, todayCal.get(Calendar.DAY_OF_MONTH))

        openCal.add(Calendar.HOUR_OF_DAY, -12)

        val timeActive = serverTime.after(openCal.time) && serverTime.before(closeCal.time)

        // Log to debug
        println("Game: ${game.gameName}, timeActive: $timeActive, enabled: ${game.enabled}, isCardActive: ${timeActive && game.enabled}")

        return timeActive && game.enabled  // Changed to game.enabled
    }

    fun updateGame(gameId: String, updatedGame: Game) {
        firebaseHelper.updateGame(gameId, updatedGame) { success ->
            if (!success) {
                _homeState.value = _homeState.value.copy(error = "Failed to update game")
            }
        }
    }

    fun addGame(game: Game) {
        firebaseHelper.addGame(game) { success ->
            if (!success) {
                _homeState.value = _homeState.value.copy(error = "Failed to add game")
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        firebaseHelper.stopListening()
        serverTimeJob?.cancel()
    }
}