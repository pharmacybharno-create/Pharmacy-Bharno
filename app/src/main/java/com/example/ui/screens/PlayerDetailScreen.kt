package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.model.FormatStatSummary
import com.example.model.PlayerProfile
import com.example.model.PlayerSearchItem
import com.example.ui.UiState
import com.example.ui.components.CareerFormatBarChart
import com.example.ui.components.PitchEmptyState
import com.example.ui.theme.ScoreboardNumberSmall

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerDetailScreen(
  playerState: UiState<PlayerProfile>,
  isSaved: Boolean,
  onBack: () -> Unit,
  onRetry: () -> Unit,
  onToggleSave: (PlayerSearchItem) -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  var selectedFormat by rememberSaveable { mutableStateOf("ALL") }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    topBar = {
      TopAppBar(
        title = {
          val name = (playerState as? UiState.Success)?.data?.name ?: "Player Profile"
          Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        navigationIcon = {
          IconButton(
            onClick = onBack,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("player_back_button"),
          ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Navigate back")
          }
        },
        actions = {
          if (playerState is UiState.Success) {
            val p = playerState.data
            IconButton(
              onClick = {
                onToggleSave(
                  PlayerSearchItem(
                    id = p.id,
                    name = p.name,
                    country = p.country,
                    role = p.role,
                    sourceMode = p.sourceMode,
                  )
                )
              },
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("save_player_button"),
            ) {
              Icon(
                imageVector = if (isSaved) Icons.Filled.Star else Icons.Outlined.StarBorder,
                contentDescription = if (isSaved) "Unsave player" else "Save player",
                tint =
                  if (isSaved) MaterialTheme.colorScheme.secondary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.background,
        ),
      )
    },
  ) { innerPadding ->
    when (playerState) {
      is UiState.Loading -> {
        Box(
          modifier = Modifier.fillMaxSize().padding(innerPadding),
          contentAlignment = Alignment.Center,
        ) {
          CircularProgressIndicator()
        }
      }
      is UiState.Error -> {
        Box(
          modifier = Modifier.fillMaxSize().padding(innerPadding),
          contentAlignment = Alignment.Center,
        ) {
          PitchEmptyState(
            title = "Profile Unavailable",
            subtitle = playerState.message,
            actionLabel = "Retry",
            onAction = onRetry,
          )
        }
      }
      is UiState.Success -> {
        val profile = playerState.data
        val availableFormats =
          listOf("ALL") + (profile.battingStats + profile.bowlingStats).map { it.format }.distinct()

        val filteredBatting =
          profile.battingStats.filter { selectedFormat == "ALL" || it.format == selectedFormat }
        val filteredBowling =
          profile.bowlingStats.filter { selectedFormat == "ALL" || it.format == selectedFormat }

        LazyColumn(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          // Player Bio Hero Card
          item {
            PlayerBioHeaderCard(profile = profile)
          }

          if (availableFormats.size > 1) {
            item {
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(availableFormats) { fmt ->
                  FilterChip(
                    selected = selectedFormat == fmt,
                    onClick = { selectedFormat = fmt },
                    label = { Text(if (fmt == "ALL") "All Formats" else fmt) },
                  )
                }
              }
            }
          }

          // Batting Career Stats
          if (filteredBatting.isNotEmpty()) {
            item {
              CareerStatsTableCard(
                title = "Career Batting",
                isBowling = false,
                rows = filteredBatting,
              )
            }
            if (profile.battingStats.size >= 2) {
              item {
                Card(
                  shape = MaterialTheme.shapes.large,
                  colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                  CareerFormatBarChart(
                    stats = profile.battingStats,
                    metricLabel = "Career Runs",
                    modifier = Modifier.padding(16.dp),
                  )
                }
              }
            }
          }

          // Bowling Career Stats
          if (filteredBowling.isNotEmpty()) {
            item {
              CareerStatsTableCard(
                title = "Career Bowling",
                isBowling = true,
                rows = filteredBowling,
              )
            }
            if (profile.bowlingStats.size >= 2) {
              item {
                Card(
                  shape = MaterialTheme.shapes.large,
                  colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                  CareerFormatBarChart(
                    stats = profile.bowlingStats,
                    metricLabel = "Career Wickets",
                    modifier = Modifier.padding(16.dp),
                  )
                }
              }
            }
          }

          // Notice when career tables are not returned (e.g. no CricAPI key configured)
          if (profile.battingStats.isEmpty() && profile.bowlingStats.isEmpty()) {
            item {
              Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.padding(16.dp),
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                  verticalAlignment = Alignment.Top,
                ) {
                  Icon(
                    imageVector = Icons.Filled.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                  )
                  Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                      text = "Full Career Tables Require CricketData Key",
                      style = MaterialTheme.typography.titleSmall,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                      text = "Add CRICKET_API_KEY from CricketData.org in the AI Studio Secrets panel to unlock complete Test, ODI, T20I, and IPL batting & bowling career averages.",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun PlayerBioHeaderCard(profile: PlayerProfile) {
  Card(
    shape = MaterialTheme.shapes.extraLarge,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
  ) {
    Column(modifier = Modifier.padding(18.dp)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        val initials =
          profile.name
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .map { it.first().uppercaseChar() }
            .joinToString("")
            .ifBlank { "CR" }

        Box(
          modifier = Modifier
            .size(68.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
          contentAlignment = Alignment.Center,
        ) {
          if (!profile.imageUrl.isNullOrBlank()) {
            SubcomposeAsyncImage(
              model = profile.imageUrl,
              contentDescription = "${profile.name} portrait",
              modifier = Modifier.fillMaxSize().clip(CircleShape),
              contentScale = ContentScale.Crop,
              error = {
                Text(
                  text = initials,
                  style = MaterialTheme.typography.headlineSmall,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
              },
            )
          } else {
            Text(
              text = initials,
              style = MaterialTheme.typography.headlineSmall,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
          }
        }

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = profile.name,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
            ) {
              Text(
                text = profile.country,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
            if (!profile.role.isNullOrBlank()) {
              Text(
                text = profile.role,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary,
              )
            }
          }
        }
      }

      val metaItems = listOfNotNull(
        profile.battingStyle?.let { "Batting" to it },
        profile.bowlingStyle?.let { "Bowling" to it },
        profile.dateOfBirth?.let { "Born" to it },
        profile.placeOfBirth?.let { "Birthplace" to it },
      )
      if (metaItems.isNotEmpty()) {
        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
        Spacer(modifier = Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          metaItems.forEach { (label, value) ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun CareerStatsTableCard(
  title: String,
  isBowling: Boolean,
  rows: List<FormatStatSummary>,
) {
  Card(
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color =
          if (isBowling) MaterialTheme.colorScheme.secondary
          else MaterialTheme.colorScheme.primary,
      )
      Spacer(modifier = Modifier.height(10.dp))

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "FMT",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.weight(1f),
        )
        CareerHeaderCell("M", 34.dp)
        CareerHeaderCell(if (isBowling) "WKTS" else "RUNS", 48.dp)
        CareerHeaderCell(if (isBowling) "BBI" else "HS", 44.dp)
        CareerHeaderCell("AVE", 46.dp)
        CareerHeaderCell(if (isBowling) "ECON" else "SR", 48.dp)
        CareerHeaderCell(if (isBowling) "5W" else "100", 34.dp)
      }
      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

      rows.forEach { stat ->
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 9.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = stat.format,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          CareerValueCell(stat.matches, 34.dp)
          CareerValueCell(stat.primaryValue, 48.dp, bold = true)
          CareerValueCell(stat.bestValue, 44.dp)
          CareerValueCell(stat.average, 46.dp)
          CareerValueCell(stat.rateValue, 48.dp)
          CareerValueCell(stat.milestoneMajor, 34.dp)
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))
      }
    }
  }
}

@Composable
private fun CareerHeaderCell(text: String, width: androidx.compose.ui.unit.Dp) {
  Text(
    text = text,
    style = MaterialTheme.typography.labelSmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    textAlign = TextAlign.End,
    modifier = Modifier.width(width),
  )
}

@Composable
private fun CareerValueCell(
  text: String,
  width: androidx.compose.ui.unit.Dp,
  bold: Boolean = false,
) {
  Text(
    text = text,
    style = ScoreboardNumberSmall.copy(
      fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
    ),
    color = MaterialTheme.colorScheme.onSurface,
    textAlign = TextAlign.End,
    modifier = Modifier.width(width),
    maxLines = 1,
  )
}
