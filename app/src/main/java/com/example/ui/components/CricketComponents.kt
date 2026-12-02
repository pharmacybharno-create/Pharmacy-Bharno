package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.R
import com.example.model.FormatStatSummary
import com.example.model.MatchSummary
import com.example.model.TeamDisplay
import com.example.ui.theme.BoundaryFourBlue
import com.example.ui.theme.BoundarySixPurple
import com.example.ui.theme.LiveBadgeRed
import com.example.ui.theme.ScoreboardNumberLarge
import com.example.ui.theme.ScoreboardNumberMedium
import com.example.ui.theme.ScoreboardNumberSmall

@Composable
fun LivePulseBadge(modifier: Modifier = Modifier) {
  val infiniteTransition = rememberInfiniteTransition(label = "live_pulse")
  val dotAlpha by infiniteTransition.animateFloat(
    initialValue = 1f,
    targetValue = 0.25f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 750),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "pulse_alpha",
  )

  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(50),
    color = LiveBadgeRed.copy(alpha = 0.16f),
    border = BorderStroke(1.dp, LiveBadgeRed.copy(alpha = 0.5f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Box(
        modifier = Modifier
          .size(7.dp)
          .alpha(dotAlpha)
          .clip(CircleShape)
          .background(LiveBadgeRed)
      )
      Text(
        text = "LIVE",
        style = MaterialTheme.typography.labelSmall,
        color = LiveBadgeRed,
        fontWeight = FontWeight.Bold,
      )
    }
  }
}

@Composable
fun TeamCrestBadge(
  teamName: String,
  shortName: String,
  logoUrl: String?,
  size: Dp = 34.dp,
  modifier: Modifier = Modifier,
) {
  val palette = listOf(
    MaterialTheme.colorScheme.primary,
    MaterialTheme.colorScheme.secondary,
    BoundaryFourBlue,
    BoundarySixPurple,
  )
  val accentColor = palette[kotlin.math.abs(teamName.hashCode()) % palette.size]

  Box(
    modifier = modifier
      .size(size)
      .clip(CircleShape)
      .background(accentColor.copy(alpha = 0.16f))
      .border(1.dp, accentColor.copy(alpha = 0.45f), CircleShape),
    contentAlignment = Alignment.Center,
  ) {
    if (!logoUrl.isNullOrBlank()) {
      SubcomposeAsyncImage(
        model = logoUrl,
        contentDescription = "$teamName logo",
        modifier = Modifier.fillMaxSize().clip(CircleShape),
        contentScale = ContentScale.Crop,
        error = {
          Text(
            text = shortName.take(3),
            style = MaterialTheme.typography.labelSmall,
            color = accentColor,
            fontWeight = FontWeight.Bold,
          )
        },
      )
    } else {
      Text(
        text = shortName.take(3),
        style = MaterialTheme.typography.labelSmall,
        color = accentColor,
        fontWeight = FontWeight.Bold,
      )
    }
  }
}

@Composable
fun MatchScoreCard(
  match: MatchSummary,
  isFavorite: Boolean,
  onClick: () -> Unit,
  onToggleFavorite: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val borderColor =
    if (match.isLive) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
    else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)

  Card(
    onClick = onClick,
    modifier = modifier
      .fillMaxWidth()
      .testTag("match_card_${match.id}"),
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, borderColor),
    elevation = CardDefaults.cardElevation(defaultElevation = if (match.isLive) 4.dp else 1.dp),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      // Header Row: Format Badge, Series/Date, Live Pulse, Favorite Star
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(6.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
          ) {
            Text(
              text = match.matchType.ifBlank { "MATCH" },
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            )
          }
          if (match.isLive) {
            LivePulseBadge()
          } else if (match.isEnded) {
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            ) {
              Text(
                text = "FINAL",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
              )
            }
          } else {
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f),
            ) {
              Text(
                text = "UPCOMING",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
              )
            }
          }
          if (match.seriesName.isNotBlank()) {
            Text(
              text = match.seriesName,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        IconButton(
          onClick = onToggleFavorite,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("favorite_match_${match.id}"),
        ) {
          Icon(
            imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
            contentDescription = if (isFavorite) "Remove from saved matches" else "Save match",
            tint =
              if (isFavorite) MaterialTheme.colorScheme.secondary
              else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      // Teams & Scores
      val teamsToShow = match.teams.ifEmpty {
        listOf(
          TeamDisplay(match.name.substringBefore(" vs ", match.name), "TM1"),
          TeamDisplay(match.name.substringAfter(" vs ", "TBA"), "TM2"),
        )
      }

      teamsToShow.forEachIndexed { idx, team ->
        TeamScoreRow(
          team = team,
          isWinner = match.matchWinner != null && match.matchWinner.equals(team.name, ignoreCase = true),
        )
        if (idx < teamsToShow.lastIndex) {
          Spacer(modifier = Modifier.height(10.dp))
        }
      }

      Spacer(modifier = Modifier.height(12.dp))
      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
      Spacer(modifier = Modifier.height(10.dp))

      // Footer Status + Venue
      Text(
        text = match.status,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = if (match.isLive) FontWeight.SemiBold else FontWeight.Medium,
        color =
          if (match.isLive) MaterialTheme.colorScheme.primary
          else MaterialTheme.colorScheme.onSurface,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
      if (match.venue.isNotBlank()) {
        Spacer(modifier = Modifier.height(3.dp))
        Text(
          text = match.venue,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun TeamScoreRow(
  team: TeamDisplay,
  isWinner: Boolean,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      modifier = Modifier.weight(1f),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      TeamCrestBadge(
        teamName = team.name,
        shortName = team.shortName,
        logoUrl = team.logoUrl,
      )
      Column {
        Text(
          text = team.name,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = if (isWinner) FontWeight.Bold else FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = team.shortName,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    if (team.innings.isEmpty()) {
      Text(
        text = "--",
        style = ScoreboardNumberMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    } else {
      Column(horizontalAlignment = Alignment.End) {
        team.innings.forEachIndexed { idx, inn ->
          Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = inn.formattedScore,
              style = if (idx == team.innings.lastIndex) ScoreboardNumberLarge else ScoreboardNumberMedium,
              color =
                if (isWinner) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurface,
            )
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
}

@Composable
fun BoundaryBreakdownBar(
  foursRuns: Int,
  sixesRuns: Int,
  otherRuns: Int,
  modifier: Modifier = Modifier,
) {
  val total = (foursRuns + sixesRuns + otherRuns).coerceAtLeast(1)
  val foursColor = BoundaryFourBlue
  val sixesColor = BoundarySixPurple
  val otherColor = MaterialTheme.colorScheme.primary

  Column(modifier = modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "Run Distribution",
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = "$total runs",
        style = ScoreboardNumberSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Spacer(modifier = Modifier.height(8.dp))
    Canvas(
      modifier = Modifier
        .fillMaxWidth()
        .height(12.dp)
        .clip(RoundedCornerShape(6.dp))
    ) {
      val w = size.width
      val h = size.height
      val foursW = w * (foursRuns.toFloat() / total)
      val sixesW = w * (sixesRuns.toFloat() / total)
      val otherW = (w - foursW - sixesW).coerceAtLeast(0f)

      drawRoundRect(
        color = foursColor,
        topLeft = Offset.Zero,
        size = Size(foursW, h),
        cornerRadius = CornerRadius(4f, 4f),
      )
      drawRect(
        color = sixesColor,
        topLeft = Offset(foursW, 0f),
        size = Size(sixesW, h),
      )
      drawRoundRect(
        color = otherColor,
        topLeft = Offset(foursW + sixesW, 0f),
        size = Size(otherW, h),
        cornerRadius = CornerRadius(4f, 4f),
      )
    }
    Spacer(modifier = Modifier.height(8.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      LegendDot("4s: $foursRuns", foursColor)
      LegendDot("6s: $sixesRuns", sixesColor)
      LegendDot("Running/Extras: $otherRuns", otherColor)
    }
  }
}

@Composable
private fun LegendDot(label: String, color: Color) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
fun CareerFormatBarChart(
  stats: List<FormatStatSummary>,
  metricLabel: String,
  modifier: Modifier = Modifier,
) {
  if (stats.isEmpty()) return
  val maxVal = stats.maxOfOrNull { it.numericPrimary }?.coerceAtLeast(1.0) ?: 1.0
  val primaryColor = MaterialTheme.colorScheme.primary
  val secondaryColor = MaterialTheme.colorScheme.secondary
  val trackColor = MaterialTheme.colorScheme.surfaceVariant

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Text(
      text = "$metricLabel by Format",
      style = MaterialTheme.typography.titleSmall,
      color = MaterialTheme.colorScheme.onSurface,
    )
    stats.forEachIndexed { idx, stat ->
      val ratio = (stat.numericPrimary / maxVal).toFloat().coerceIn(0.05f, 1f)
      val barColor = if (idx % 2 == 0) primaryColor else secondaryColor
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = stat.format,
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.width(74.dp),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Box(
          modifier = Modifier
            .weight(1f)
            .height(14.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(trackColor)
        ) {
          Canvas(modifier = Modifier.fillMaxSize()) {
            drawRoundRect(
              brush = Brush.horizontalGradient(listOf(barColor.copy(alpha = 0.75f), barColor)),
              size = Size(size.width * ratio, size.height),
              cornerRadius = CornerRadius(14f, 14f),
            )
          }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
          text = stat.primaryValue,
          style = ScoreboardNumberMedium,
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.width(56.dp),
        )
      }
    }
  }
}

@Composable
fun PitchEmptyState(
  title: String,
  subtitle: String,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .fillMaxWidth()
      .padding(24.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Image(
      painter = painterResource(id = R.drawable.img_pitch_empty),
      contentDescription = "Cricket stumps on emerald pitch",
      modifier = Modifier
        .fillMaxWidth()
        .height(180.dp)
        .clip(MaterialTheme.shapes.large),
      contentScale = ContentScale.Crop,
    )
    Spacer(modifier = Modifier.height(18.dp))
    Text(
      text = title,
      style = MaterialTheme.typography.titleLarge,
      color = MaterialTheme.colorScheme.onSurface,
    )
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = subtitle,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    if (actionLabel != null && onAction != null) {
      Spacer(modifier = Modifier.height(16.dp))
      Button(
        onClick = onAction,
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .testTag("empty_retry_button"),
      ) {
        Icon(
          imageVector = Icons.Filled.Refresh,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(actionLabel)
      }
    }
  }
}
