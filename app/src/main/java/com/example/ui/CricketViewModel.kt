package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CricketRepository
import com.example.data.UserPreferencesRepository
import com.example.model.DataSourceMode
import com.example.model.MatchCategory
import com.example.model.MatchScorecardDetail
import com.example.model.MatchSummary
import com.example.model.PlayerProfile
import com.example.model.PlayerSearchItem
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

data class MatchesDashboardState(
  val matchesState: UiState<List<MatchSummary>> = UiState.Loading,
  val selectedCategory: MatchCategory = MatchCategory.ALL,
  val selectedFormat: String = "ALL",
  val searchQuery: String = "",
  val isRefreshing: Boolean = false,
  val lastUpdatedMs: Long? = null,
  val sourceMode: DataSourceMode = DataSourceMode.CRICKET_DATA_API,
  val noticeMessage: String? = null,
)

class CricketViewModel(application: Application) : AndroidViewModel(application) {

  private val repository = CricketRepository()
  private val prefs = UserPreferencesRepository(application.applicationContext)

  private val _dashboard = MutableStateFlow(MatchesDashboardState())
  val dashboard: StateFlow<MatchesDashboardState> = _dashboard.asStateFlow()

  private val _selectedScorecard = MutableStateFlow<UiState<MatchScorecardDetail>>(UiState.Loading)
  val selectedScorecard: StateFlow<UiState<MatchScorecardDetail>> = _selectedScorecard.asStateFlow()

  private val _playerQuery = MutableStateFlow("")
  val playerQuery: StateFlow<String> = _playerQuery.asStateFlow()

  private val _playerSearchState =
    MutableStateFlow<UiState<List<PlayerSearchItem>>>(UiState.Success(emptyList()))
  val playerSearchState: StateFlow<UiState<List<PlayerSearchItem>>> =
    _playerSearchState.asStateFlow()

  private val _selectedPlayer = MutableStateFlow<UiState<PlayerProfile>>(UiState.Loading)
  val selectedPlayer: StateFlow<UiState<PlayerProfile>> = _selectedPlayer.asStateFlow()

  val favoriteMatchIds: StateFlow<Set<String>> =
    prefs.favoriteMatchIds.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

  val savedPlayers: StateFlow<List<PlayerSearchItem>> =
    prefs.savedPlayers.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val autoRefreshEnabled: StateFlow<Boolean> =
    prefs.autoRefreshEnabled.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

  val filteredMatches: StateFlow<List<MatchSummary>> =
    combine(_dashboard) { arrayOfStates ->
      val state = arrayOfStates[0]
      val raw = (state.matchesState as? UiState.Success)?.data.orEmpty()
      raw.filter { match ->
        val categoryMatch =
          when (state.selectedCategory) {
            MatchCategory.ALL -> true
            MatchCategory.LIVE -> match.isLive
            MatchCategory.UPCOMING -> !match.isLive && !match.isEnded
            MatchCategory.RECENT -> match.isEnded
          }
        val formatMatch =
          when (state.selectedFormat) {
            "ALL" -> true
            else -> match.matchType.contains(state.selectedFormat, ignoreCase = true)
          }
        val queryMatch =
          state.searchQuery.isBlank() ||
            match.name.contains(state.searchQuery, ignoreCase = true) ||
            match.seriesName.contains(state.searchQuery, ignoreCase = true) ||
            match.teams.any {
              it.name.contains(state.searchQuery, ignoreCase = true) ||
                it.shortName.contains(state.searchQuery, ignoreCase = true)
            }
        categoryMatch && formatMatch && queryMatch
      }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  private var autoRefreshJob: Job? = null
  private var activeMatchDetailId: String? = null
  private var playerSearchJob: Job? = null

  init {
    refreshMatches(initialLoad = true)
    observeAutoRefresh()
  }

  private fun observeAutoRefresh() {
    autoRefreshJob?.cancel()
    autoRefreshJob =
      viewModelScope.launch {
        while (isActive) {
          delay(15_000L)
          if (autoRefreshEnabled.value) {
            refreshMatches(initialLoad = false)
            activeMatchDetailId?.let { loadMatchScorecard(it, showLoading = false) }
          }
        }
      }
  }

  fun refreshMatches(initialLoad: Boolean = false) {
    viewModelScope.launch {
      _dashboard.update {
        if (initialLoad && it.matchesState !is UiState.Success) {
          it.copy(matchesState = UiState.Loading, isRefreshing = true)
        } else {
          it.copy(isRefreshing = true)
        }
      }

      val result = repository.fetchLiveMatches()
      result.fold(
        onSuccess = { payload ->
          _dashboard.update {
            it.copy(
              matchesState = UiState.Success(payload.matches),
              isRefreshing = false,
              lastUpdatedMs = System.currentTimeMillis(),
              sourceMode = payload.sourceMode,
              noticeMessage = payload.noticeMessage,
            )
          }
          if (_playerQuery.value.isBlank()) {
            _playerSearchState.value = UiState.Success(repository.getDiscoveredPlayers())
          }
        },
        onFailure = { error ->
          _dashboard.update { current ->
            val keepExisting = current.matchesState is UiState.Success
            current.copy(
              matchesState =
                if (keepExisting) current.matchesState
                else UiState.Error(error.message ?: "Unable to reach live cricket servers"),
              isRefreshing = false,
              noticeMessage = if (keepExisting) "Offline: showing last synced scores" else null,
            )
          }
        },
      )
    }
  }

  fun setCategory(category: MatchCategory) {
    _dashboard.update { it.copy(selectedCategory = category) }
  }

  fun setFormatFilter(format: String) {
    _dashboard.update { it.copy(selectedFormat = format) }
  }

  fun setMatchSearchQuery(query: String) {
    _dashboard.update { it.copy(searchQuery = query) }
  }

  fun toggleAutoRefresh() {
    viewModelScope.launch { prefs.setAutoRefresh(!autoRefreshEnabled.value) }
  }

  fun toggleFavoriteMatch(matchId: String) {
    viewModelScope.launch { prefs.toggleFavoriteMatch(matchId) }
  }

  fun toggleSavedPlayer(player: PlayerSearchItem) {
    viewModelScope.launch { prefs.toggleSavedPlayer(player) }
  }

  fun openMatchScorecard(matchId: String) {
    activeMatchDetailId = matchId
    loadMatchScorecard(matchId, showLoading = true)
  }

  fun clearActiveMatchDetail() {
    activeMatchDetailId = null
  }

  fun loadMatchScorecard(matchId: String, showLoading: Boolean = true) {
    viewModelScope.launch {
      if (showLoading) {
        val cached = repository.getCachedMatch(matchId)
        if (cached != null) {
          _selectedScorecard.value = UiState.Success(MatchScorecardDetail(cached, emptyList()))
        } else {
          _selectedScorecard.value = UiState.Loading
        }
      }
      val res = repository.fetchMatchScorecard(matchId)
      res.fold(
        onSuccess = { detail ->
          _selectedScorecard.value = UiState.Success(detail)
          if (_playerQuery.value.isBlank()) {
            _playerSearchState.value = UiState.Success(repository.getDiscoveredPlayers())
          }
        },
        onFailure = { err ->
          if (_selectedScorecard.value !is UiState.Success) {
            _selectedScorecard.value = UiState.Error(err.message ?: "Failed to load scorecard")
          }
        },
      )
    }
  }

  fun updatePlayerQuery(query: String) {
    _playerQuery.value = query
    playerSearchJob?.cancel()
    playerSearchJob =
      viewModelScope.launch {
        if (query.isBlank()) {
          _playerSearchState.value = UiState.Success(repository.getDiscoveredPlayers())
          return@launch
        }
        delay(350L)
        _playerSearchState.value = UiState.Loading
        val res = repository.searchPlayers(query)
        _playerSearchState.value =
          res.fold(
            onSuccess = { UiState.Success(it) },
            onFailure = { UiState.Error(it.message ?: "Search failed") },
          )
      }
  }

  fun loadPlayerProfile(
    playerId: String,
    fallbackName: String? = null,
    fallbackCountry: String? = null,
  ) {
    viewModelScope.launch {
      _selectedPlayer.value = UiState.Loading
      val res = repository.fetchPlayerProfile(playerId, fallbackName, fallbackCountry)
      _selectedPlayer.value =
        res.fold(
          onSuccess = { UiState.Success(it) },
          onFailure = { UiState.Error(it.message ?: "Unable to load player stats") },
        )
    }
  }
}
