package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.model.MatchSummary
import com.example.model.PlayerSearchItem
import com.example.ui.MatchesDashboardState
import com.example.ui.UiState
import com.example.ui.components.MatchScoreCard
import com.example.ui.components.PitchEmptyState

@Composable
fun SavedScreen(
  dashboard: MatchesDashboardState,
  favoriteMatchIds: Set<String>,
  savedPlayers: List<PlayerSearchItem>,
  onMatchClick: (MatchSummary) -> Unit,
  onToggleFavoriteMatch: (String) -> Unit,
  onPlayerClick: (PlayerSearchItem) -> Unit,
  onToggleSavePlayer: (PlayerSearchItem) -> Unit,
  modifier: Modifier = Modifier,
) {
  val allMatches = (dashboard.matchesState as? UiState.Success)?.data.orEmpty()
  val pinnedMatches = allMatches.filter { favoriteMatchIds.contains(it.id) }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Column {
        Text(
          text = "Saved Tracker",
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = "Pinned live matches and tracked player profiles.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    if (pinnedMatches.isEmpty() && savedPlayers.isEmpty()) {
      item {
        PitchEmptyState(
          title = "Nothing Saved Yet",
          subtitle = "Tap the star icon on any match or player to pin them here for quick live score tracking.",
        )
      }
    } else {
      if (pinnedMatches.isNotEmpty()) {
        item {
          Text(
            text = "Pinned Matches (${pinnedMatches.size})",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
          )
        }
        items(items = pinnedMatches, key = { "fav_${it.id}" }) { match ->
          MatchScoreCard(
            match = match,
            isFavorite = true,
            onClick = { onMatchClick(match) },
            onToggleFavorite = { onToggleFavoriteMatch(match.id) },
          )
        }
      }

      if (savedPlayers.isNotEmpty()) {
        item {
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "Tracked Players (${savedPlayers.size})",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.secondary,
          )
        }
        items(items = savedPlayers, key = { "saved_p_${it.id}" }) { player ->
          PlayerRowCard(
            player = player,
            isSaved = true,
            onClick = { onPlayerClick(player) },
            onToggleSave = { onToggleSavePlayer(player) },
          )
        }
      }
    }
  }
}
