package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.BattingRow
import com.example.model.BowlingRow
import com.example.model.InningScorecard
import com.example.model.MatchScorecardDetail
import com.example.ui.UiState
import com.example.ui.components.BoundaryBreakdownBar
import com.example.ui.components.LivePulseBadge
import com.example.ui.components.PitchEmptyState
import com.example.ui.components.TeamCrestBadge
import com.example.ui.theme.BoundaryFourBlue
import com.example.ui.theme.BoundarySixPurple
import com.example.ui.theme.LiveBadgeRed
import com.example.ui.theme.NotOutGreen
import com.example.ui.theme.ScoreboardNumberLarge
import com.example.ui.theme.ScoreboardNumberMedium
import com.example.ui.theme.ScoreboardNumberSmall

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatchScorecardScreen(
  scorecardState: UiState<MatchScorecardDetail>,
  isFavorite: Boolean,
  onBack: () -> Unit,
  onRefresh: () -> Unit,
  onToggleFavorite: () -> Unit,
  onPlayerClick: (playerId: String, playerName: String) -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  var selectedInningIdx by rememberSaveable { mutableIntStateOf(0) }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    topBar = {
      TopAppBar(
        title = {
          val title =
            (scorecardState as? UiState.Success)?.data?.match?.matchType?.let { "$it Scorecard" }
              ?: "Match Center"
          Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        navigationIcon = {
          IconButton(
            onClick = onBack,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("scorecard_back_button"),
          ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Navigate back")
          }
        },
        actions = {
          IconButton(
            onClick = onToggleFavorite,
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Icon(
              imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
              contentDescription = "Save match",
              tint =
                if (isFavorite) MaterialTheme.colorScheme.secondary
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          IconButton(
            onClick = onRefresh,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("scorecard_refresh_button"),
          ) {
            Icon(Icons.Filled.Refresh, contentDescription = "Refresh scorecard")
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.background,
        ),
      )
    },
  ) { innerPadding ->
    when (scorecardState) {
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
            title = "Scorecard Unavailable",
            subtitle = scorecardState.message,
            actionLabel = "Try Again",
            onAction = onRefresh,
          )
        }
      }
      is UiState.Success -> {
        val detail = scorecardState.data
        val match = detail.match
        val innings = detail.innings
        val safeIdx = selectedInningIdx.coerceIn(0, (innings.size - 1).coerceAtLeast(0))

        LazyColumn(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          // Match Header Card
          item {
            Card(
              shape = MaterialTheme.shapes.large,
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(
                1.dp,
                if (match.isLive) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
              ),
            ) {
              Column(modifier = Modifier.padding(16.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = match.seriesName.ifBlank { match.name },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  if (match.isLive) LivePulseBadge()
                }

                Spacer(modifier = Modifier.height(12.dp))

                match.teams.forEachIndexed { idx, team ->
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(10.dp),
                      modifier = Modifier.weight(1f),
                    ) {
                      TeamCrestBadge(team.name, team.shortName, team.logoUrl, size = 36.dp)
                      Text(
                        text = team.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                      if (team.innings.isEmpty()) {
                        Text("--", style = ScoreboardNumberMedium)
                      } else {
                        team.innings.forEach { inn ->
                          Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                          ) {
                            Text(inn.formattedScore, style = ScoreboardNumberLarge)
                            if (inn.overs.isNotBlank()) {
                              Text(
                                text = "(${inn.overs} ov)",
                                style = ScoreboardNumberSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 2.dp),
                              )
                            }
                          }
                        }
                      }
                    }
                  }
                  if (idx < match.teams.lastIndex) {
                    Spacer(modifier = Modifier.height(10.dp))
                  }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                Spacer(modifier = Modifier.height(10.dp))

                Text(
                  text = match.status,
                  style = MaterialTheme.typography.titleSmall,
                  color =
                    if (match.isLive) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = match.venue,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!match.tossWinner.isNullOrBlank()) {
                  Spacer(modifier = Modifier.height(4.dp))
                  Text(
                    text = "Toss: ${match.tossWinner} elected to ${match.tossChoice ?: "play"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                  )
                }
              }
            }
          }

          // Recent Balls Strip
          if (detail.recentBalls.isNotEmpty()) {
            item {
              Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              ) {
                Column(modifier = Modifier.padding(14.dp)) {
                  Text(
                    text = "Recent Deliveries",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Spacer(modifier = Modifier.height(8.dp))
                  LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(detail.recentBalls) { ball ->
                      val chipColor =
                        when {
                          ball.contains("W", ignoreCase = true) -> LiveBadgeRed
                          ball == "6" -> BoundarySixPurple
                          ball == "4" -> BoundaryFourBlue
                          else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                      val textColor =
                        if (ball == "4" || ball == "6" || ball.contains("W", ignoreCase = true)) {
                          Color.White
                        } else {
                          MaterialTheme.colorScheme.onSurface
                        }
                      Box(
                        modifier = Modifier
                          .size(34.dp)
                          .clip(CircleShape)
                          .background(chipColor),
                        contentAlignment = Alignment.Center,
                      ) {
                        Text(
                          text = ball,
                          style = ScoreboardNumberSmall,
                          color = textColor,
                          fontWeight = FontWeight.Bold,
                        )
                      }
                    }
                  }
                }
              }
            }
          }

          // Innings Tabs + Scorecard Tables
          if (innings.isEmpty()) {
            item {
              PitchEmptyState(
                title = "Detailed Scorecard Pending",
                subtitle = "Ball-by-ball batting and bowling cards appear once play begins or full scorecard data is published.",
              )
            }
          } else {
            item {
              PrimaryTabRow(
                selectedTabIndex = safeIdx,
                containerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.clip(MaterialTheme.shapes.medium),
              ) {
                innings.forEachIndexed { idx, inn ->
                  Tab(
                    selected = idx == safeIdx,
                    onClick = { selectedInningIdx = idx },
                    text = {
                      Text(
                        text = inn.inningTitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    },
                    modifier = Modifier.testTag("inning_tab_$idx"),
                  )
                }
              }
            }

            item {
              AnimatedContent(
                targetState = innings[safeIdx],
                label = "inning_scorecard_transition",
              ) { currentInning ->
                InningScorecardContent(
                  inning = currentInning,
                  onPlayerClick = onPlayerClick,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun InningScorecardContent(
  inning: InningScorecard,
  onPlayerClick: (playerId: String, playerName: String) -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    // Batting Table Card
    if (inning.batting.isNotEmpty()) {
      Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Batting",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = "${inning.totalRuns}/${inning.totalWickets}" +
                if (inning.overs.isNotBlank()) " (${inning.overs} ov)" else "",
              style = ScoreboardNumberMedium,
            )
          }

          Spacer(modifier = Modifier.height(10.dp))
          BattingTableHeader()
          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

          inning.batting.forEach { batter ->
            BattingTableRow(
              row = batter,
              onClick = { onPlayerClick(batter.playerId.ifBlank { batter.name }, batter.name) },
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))
          }

          if (!inning.extrasText.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = inning.extrasText,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      // Run Breakdown Visual
      val foursRuns = inning.batting.sumOf { it.fours * 4 }
      val sixesRuns = inning.batting.sumOf { it.sixes * 6 }
      val totalScore = inning.totalRuns.coerceAtLeast(foursRuns + sixesRuns)
      val otherRuns = (totalScore - foursRuns - sixesRuns).coerceAtLeast(0)
      Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      ) {
        BoundaryBreakdownBar(
          foursRuns = foursRuns,
          sixesRuns = sixesRuns,
          otherRuns = otherRuns,
          modifier = Modifier.padding(14.dp),
        )
      }
    }

    // Bowling Table Card
    if (inning.bowling.isNotEmpty()) {
      Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Text(
            text = "Bowling",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.secondary,
          )
          Spacer(modifier = Modifier.height(10.dp))
          BowlingTableHeader()
          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

          inning.bowling.forEach { bowler ->
            BowlingTableRow(
              row = bowler,
              onClick = { onPlayerClick(bowler.playerId.ifBlank { bowler.name }, bowler.name) },
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))
          }
        }
      }
    }
  }
}

@Composable
private fun BattingTableHeader() {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = "BATTER",
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.weight(1f),
    )
    StatHeaderCell("R", 34.dp)
    StatHeaderCell("B", 34.dp)
    StatHeaderCell("4s", 28.dp)
    StatHeaderCell("6s", 28.dp)
    StatHeaderCell("SR", 52.dp)
  }
}

@Composable
private fun BattingTableRow(
  row: BattingRow,
  onClick: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .minimumInteractiveComponentSize()
      .padding(vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
          text = row.name + if (row.isNotOut) "*" else "",
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = FontWeight.SemiBold,
          color =
            if (row.isNotOut) NotOutGreen
            else MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Icon(
          imageVector = Icons.Filled.ChevronRight,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(14.dp),
        )
      }
      Text(
        text = row.dismissal,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    StatValueCell(row.runs.toString(), 34.dp, bold = true)
    StatValueCell(row.balls.toString(), 34.dp)
    StatValueCell(row.fours.toString(), 28.dp)
    StatValueCell(row.sixes.toString(), 28.dp)
    StatValueCell(String.format(java.util.Locale.US, "%.1f", row.strikeRate), 52.dp)
  }
}

@Composable
private fun BowlingTableHeader() {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = "BOWLER",
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.weight(1f),
    )
    StatHeaderCell("O", 36.dp)
    StatHeaderCell("M", 28.dp)
    StatHeaderCell("R", 34.dp)
    StatHeaderCell("W", 30.dp)
    StatHeaderCell("ECON", 48.dp)
  }
}

@Composable
private fun BowlingTableRow(
  row: BowlingRow,
  onClick: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .minimumInteractiveComponentSize()
      .padding(vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
      modifier = Modifier.weight(1f),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = row.name,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Icon(
        imageVector = Icons.Filled.ChevronRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(14.dp),
      )
    }
    StatValueCell(row.overs, 36.dp)
    StatValueCell(row.maidens.toString(), 28.dp)
    StatValueCell(row.runsConceded.toString(), 34.dp)
    StatValueCell(
      row.wickets.toString(),
      30.dp,
      bold = row.wickets > 0,
      highlightColor = if (row.wickets >= 3) MaterialTheme.colorScheme.primary else null,
    )
    StatValueCell(String.format(java.util.Locale.US, "%.2f", row.economy), 48.dp)
  }
}

@Composable
private fun StatHeaderCell(text: String, width: androidx.compose.ui.unit.Dp) {
  Text(
    text = text,
    style = MaterialTheme.typography.labelSmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    textAlign = TextAlign.End,
    modifier = Modifier.width(width),
  )
}

@Composable
private fun StatValueCell(
  text: String,
  width: androidx.compose.ui.unit.Dp,
  bold: Boolean = false,
  highlightColor: Color? = null,
) {
  Text(
    text = text,
    style = ScoreboardNumberSmall.copy(
      fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
    ),
    color = highlightColor ?: MaterialTheme.colorScheme.onSurface,
    textAlign = TextAlign.End,
    modifier = Modifier.width(width),
  )
}
