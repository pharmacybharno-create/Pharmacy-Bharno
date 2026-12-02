package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.PlayerSearchItem
import com.example.ui.UiState
import com.example.ui.components.PitchEmptyState

@Composable
fun PlayersScreen(
  query: String,
  searchState: UiState<List<PlayerSearchItem>>,
  savedPlayers: List<PlayerSearchItem>,
  onQueryChange: (String) -> Unit,
  onPlayerClick: (PlayerSearchItem) -> Unit,
  onToggleSavePlayer: (PlayerSearchItem) -> Unit,
  modifier: Modifier = Modifier,
) {
  val quickSearchNames = listOf("Kohli", "Bumrah", "Cummins", "Root", "Williamson", "Rashid")
  val savedIds = savedPlayers.map { it.id }.toSet()

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Column {
        Text(
          text = "Player Statistics",
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = "Search international & franchise cricketers for Test, ODI, and T20 career stats.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    item {
      OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("player_search_input"),
        placeholder = { Text("Search player name (e.g. Virat Kohli)") },
        leadingIcon = {
          Icon(Icons.Filled.Search, contentDescription = "Search players")
        },
        trailingIcon = {
          if (query.isNotEmpty()) {
            IconButton(
              onClick = { onQueryChange("") },
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(Icons.Filled.Clear, contentDescription = "Clear player search")
            }
          }
        },
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        colors = OutlinedTextFieldDefaults.colors(
          focusedContainerColor = MaterialTheme.colorScheme.surface,
          unfocusedContainerColor = MaterialTheme.colorScheme.surface,
        ),
      )
    }

    item {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(quickSearchNames) { name ->
          AssistChip(
            onClick = { onQueryChange(name) },
            label = { Text(name) },
            leadingIcon = {
              Icon(
                imageVector = Icons.Filled.PersonSearch,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
            },
            modifier = Modifier.testTag("quick_player_${name.lowercase()}"),
          )
        }
      }
    }

    when (searchState) {
      is UiState.Loading -> {
        item {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 40.dp),
            contentAlignment = Alignment.Center,
          ) {
            CircularProgressIndicator()
          }
        }
      }
      is UiState.Error -> {
        item {
          PitchEmptyState(
            title = "Search Unavailable",
            subtitle = searchState.message,
            actionLabel = "Retry",
            onAction = { onQueryChange(query) },
          )
        }
      }
      is UiState.Success -> {
        val list = searchState.data
        if (list.isEmpty()) {
          item {
            PitchEmptyState(
              title = if (query.isBlank()) "Discover Players" else "No Players Found",
              subtitle =
                if (query.isBlank()) {
                  "Tap a player from any live match scorecard or use the search bar above to view full career statistics."
                } else {
                  "No cricket profiles matched \"$query\". Try a surname or full name."
                },
            )
          }
        } else {
          item {
            Text(
              text =
                if (query.isBlank()) "Players from Recent Scorecards"
                else "Search Results (${list.size})",
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }
          items(items = list, key = { it.id }) { player ->
            PlayerRowCard(
              player = player,
              isSaved = savedIds.contains(player.id),
              onClick = { onPlayerClick(player) },
              onToggleSave = { onToggleSavePlayer(player) },
            )
          }
        }
      }
    }
  }
}

@Composable
fun PlayerRowCard(
  player: PlayerSearchItem,
  isSaved: Boolean,
  onClick: () -> Unit,
  onToggleSave: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Card(
    onClick = onClick,
    modifier = modifier
      .fillMaxWidth()
      .testTag("player_card_${player.id}"),
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      val initials =
        player.name
          .split(" ")
          .filter { it.isNotBlank() }
          .take(2)
          .map { it.first().uppercaseChar() }
          .joinToString("")
          .ifBlank { "CR" }

      Box(
        modifier = Modifier
          .size(44.dp)
          .clip(CircleShape)
          .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = initials,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
      }

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = player.name,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = listOfNotNull(
            player.country.takeIf { it.isNotBlank() },
            player.role?.takeIf { it.isNotBlank() },
          ).joinToString(" • "),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      IconButton(
        onClick = onToggleSave,
        modifier = Modifier.minimumInteractiveComponentSize(),
      ) {
        Icon(
          imageVector = if (isSaved) Icons.Filled.Star else Icons.Outlined.StarBorder,
          contentDescription = if (isSaved) "Unsave player" else "Save player",
          tint =
            if (isSaved) MaterialTheme.colorScheme.secondary
            else MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Icon(
        imageVector = Icons.Filled.ChevronRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
