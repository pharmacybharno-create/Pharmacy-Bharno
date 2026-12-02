package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsCricket
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.MatchCategory
import com.example.model.MatchSummary
import com.example.ui.MatchesDashboardState
import com.example.ui.UiState
import com.example.ui.components.LivePulseBadge
import com.example.ui.components.MatchScoreCard
import com.example.ui.components.PitchEmptyState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MatchesScreen(
  dashboard: MatchesDashboardState,
  filteredMatches: List<MatchSummary>,
  favoriteIds: Set<String>,
  autoRefreshEnabled: Boolean,
  onSelectCategory: (MatchCategory) -> Unit,
  onSelectFormat: (String) -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onToggleAutoRefresh: () -> Unit,
  onRefresh: () -> Unit,
  onMatchClick: (MatchSummary) -> Unit,
  onToggleFavorite: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val formats = listOf("ALL", "T20", "ODI", "TEST")

  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val columns = if (maxWidth >= 640.dp) 2 else 1

    LazyVerticalGrid(
      columns = GridCells.Fixed(columns),
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Hero Stadium Banner
      item(span = { GridItemSpan(columns) }) {
        StadiumHeroHeader(
          dashboard = dashboard,
          autoRefreshEnabled = autoRefreshEnabled,
          onToggleAutoRefresh = onToggleAutoRefresh,
          onRefresh = onRefresh,
        )
      }

      // Notice Banner if using public feed / fallback
      if (!dashboard.noticeMessage.isNullOrBlank()) {
        item(span = { GridItemSpan(columns) }) {
          Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = dashboard.noticeMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }
      }

      // Search Bar
      item(span = { GridItemSpan(columns) }) {
        OutlinedTextField(
          value = dashboard.searchQuery,
          onValueChange = onSearchQueryChange,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("match_search_input"),
          placeholder = { Text("Filter by team, series, or tournament") },
          leadingIcon = {
            Icon(Icons.Filled.Search, contentDescription = "Search matches")
          },
          trailingIcon = {
            if (dashboard.searchQuery.isNotEmpty()) {
              IconButton(
                onClick = { onSearchQueryChange("") },
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(Icons.Filled.Clear, contentDescription = "Clear search")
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

      // Category & Format Filter Chips
      item(span = { GridItemSpan(columns) }) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(MatchCategory.entries) { category ->
              val selected = dashboard.selectedCategory == category
              FilterChip(
                selected = selected,
                onClick = { onSelectCategory(category) },
                label = { Text(category.label) },
                modifier = Modifier.testTag("filter_category_${category.name.lowercase()}"),
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                  selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
              )
            }
          }
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(formats) { fmt ->
              val selected = dashboard.selectedFormat == fmt
              FilterChip(
                selected = selected,
                onClick = { onSelectFormat(fmt) },
                label = { Text(if (fmt == "ALL") "All Formats" else fmt) },
                modifier = Modifier.testTag("filter_format_${fmt.lowercase()}"),
              )
            }
          }
        }
      }

      // Refresh progress bar
      if (dashboard.isRefreshing && dashboard.matchesState is UiState.Success) {
        item(span = { GridItemSpan(columns) }) {
          LinearProgressIndicator(
            modifier = Modifier
              .fillMaxWidth()
              .height(3.dp)
              .clip(RoundedCornerShape(2.dp))
          )
        }
      }

      // Main Content State
      when (val state = dashboard.matchesState) {
        is UiState.Loading -> {
          item(span = { GridItemSpan(columns) }) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 48.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
              Text(
                text = "Syncing live cricket scoreboards...",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
        is UiState.Error -> {
          item(span = { GridItemSpan(columns) }) {
            PitchEmptyState(
              title = "Scoreboard Unavailable",
              subtitle = state.message,
              actionLabel = "Retry Sync",
              onAction = onRefresh,
            )
          }
        }
        is UiState.Success -> {
          if (filteredMatches.isEmpty()) {
            item(span = { GridItemSpan(columns) }) {
              PitchEmptyState(
                title = "No Matches Found",
                subtitle = "Try switching match status or format filters, or refresh for upcoming fixtures.",
                actionLabel = "Refresh Feed",
                onAction = onRefresh,
              )
            }
          } else {
            items(
              items = filteredMatches,
              key = { it.id },
            ) { match ->
              MatchScoreCard(
                match = match,
                isFavorite = favoriteIds.contains(match.id),
                onClick = { onMatchClick(match) },
                onToggleFavorite = { onToggleFavorite(match.id) },
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun StadiumHeroHeader(
  dashboard: MatchesDashboardState,
  autoRefreshEnabled: Boolean,
  onToggleAutoRefresh: () -> Unit,
  onRefresh: () -> Unit,
) {
  val allMatches = (dashboard.matchesState as? UiState.Success)?.data.orEmpty()
  val liveCount = allMatches.count { it.isLive }
  val lastSyncText =
    dashboard.lastUpdatedMs?.let { ts ->
      val fmt = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
      "Updated ${fmt.format(Date(ts))}"
    } ?: "Connecting..."

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .height(176.dp)
      .clip(MaterialTheme.shapes.extraLarge)
  ) {
    Image(
      painter = painterResource(id = R.drawable.img_stadium_hero),
      contentDescription = "Floodlit international cricket stadium",
      modifier = Modifier.fillMaxSize(),
      contentScale = ContentScale.Crop,
    )
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            colors = listOf(
              Color(0x6606140F),
              Color(0xDD06140F),
            )
          )
        )
    )
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(18.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.SportsCricket,
            contentDescription = null,
            tint = Color(0xFF3CE88B),
            modifier = Modifier.size(22.dp),
          )
          Text(
            text = "CreaseLive",
            style = MaterialTheme.typography.headlineSmall,
            color = Color.White,
            fontWeight = FontWeight.Bold,
          )
        }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Surface(
            onClick = onToggleAutoRefresh,
            shape = RoundedCornerShape(50),
            color = if (autoRefreshEnabled) Color(0x443CE88B) else Color(0x44FFFFFF),
            modifier = Modifier.testTag("auto_refresh_toggle"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.Autorenew,
                contentDescription = "Toggle 15-second auto refresh",
                tint = Color.White,
                modifier = Modifier.size(14.dp),
              )
              Text(
                text = if (autoRefreshEnabled) "15s Auto" else "Paused",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
              )
            }
          }
          IconButton(
            onClick = onRefresh,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("refresh_matches_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Refresh,
              contentDescription = "Refresh live scores",
              tint = Color.White,
            )
          }
        }
      }

      Column {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          AnimatedVisibility(visible = liveCount > 0) {
            LivePulseBadge()
          }
          Text(
            text =
              if (liveCount > 0) "$liveCount Live Match${if (liveCount > 1) "es" else ""} In Progress"
              else "International & Franchise Cricket Center",
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
          )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = "$lastSyncText • ${dashboard.sourceMode.displayName}",
          style = MaterialTheme.typography.bodySmall,
          color = Color(0xCCEFF5F1),
        )
      }
    }
  }
}
