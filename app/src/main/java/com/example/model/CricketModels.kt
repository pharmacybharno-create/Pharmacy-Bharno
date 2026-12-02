package com.example.model

enum class MatchCategory(val label: String) {
  ALL("All"),
  LIVE("Live"),
  UPCOMING("Upcoming"),
  RECENT("Results"),
}

enum class DataSourceMode(val displayName: String) {
  CRICKET_DATA_API("CricketData Live API"),
  ESPN_PUBLIC_FEED("ESPN Public Live Feed"),
}

data class InningScore(
  val inningName: String,
  val runs: Int,
  val wickets: Int,
  val overs: String,
) {
  val formattedScore: String
    get() = "$runs/$wickets"
}

data class TeamDisplay(
  val name: String,
  val shortName: String,
  val logoUrl: String? = null,
  val innings: List<InningScore> = emptyList(),
)

data class MatchSummary(
  val id: String,
  val seriesId: String? = null,
  val name: String,
  val seriesName: String = "",
  val matchType: String,
  val status: String,
  val venue: String,
  val date: String,
  val dateTimeGmt: String,
  val isLive: Boolean,
  val isEnded: Boolean,
  val teams: List<TeamDisplay>,
  val tossWinner: String? = null,
  val tossChoice: String? = null,
  val matchWinner: String? = null,
  val currentRunRate: String? = null,
  val requiredRunRate: String? = null,
  val sourceMode: DataSourceMode,
)

data class BattingRow(
  val playerId: String,
  val name: String,
  val dismissal: String,
  val isNotOut: Boolean,
  val runs: Int,
  val balls: Int,
  val fours: Int,
  val sixes: Int,
  val strikeRate: Double,
)

data class BowlingRow(
  val playerId: String,
  val name: String,
  val overs: String,
  val maidens: Int,
  val runsConceded: Int,
  val wickets: Int,
  val economy: Double,
)

data class InningScorecard(
  val inningTitle: String,
  val totalRuns: Int,
  val totalWickets: Int,
  val overs: String,
  val extrasText: String? = null,
  val batting: List<BattingRow>,
  val bowling: List<BowlingRow>,
)

data class MatchScorecardDetail(
  val match: MatchSummary,
  val innings: List<InningScorecard>,
  val recentBalls: List<String> = emptyList(),
)

data class PlayerSearchItem(
  val id: String,
  val name: String,
  val country: String,
  val role: String? = null,
  val sourceMode: DataSourceMode = DataSourceMode.CRICKET_DATA_API,
)

data class FormatStatSummary(
  val format: String,
  val category: String, // "batting" or "bowling"
  val matches: String,
  val innings: String,
  val primaryValue: String, // Runs or Wickets
  val bestValue: String, // High Score or Best Bowling
  val average: String,
  val rateValue: String, // Strike Rate or Economy
  val milestoneMajor: String, // 100s or 5W
  val milestoneMinor: String, // 50s or 4W
  val numericPrimary: Double,
  val rawMetrics: Map<String, String> = emptyMap(),
)

data class PlayerProfile(
  val id: String,
  val name: String,
  val country: String,
  val dateOfBirth: String? = null,
  val placeOfBirth: String? = null,
  val role: String? = null,
  val battingStyle: String? = null,
  val bowlingStyle: String? = null,
  val imageUrl: String? = null,
  val battingStats: List<FormatStatSummary> = emptyList(),
  val bowlingStats: List<FormatStatSummary> = emptyList(),
  val recentMatchStats: List<PlayerRecentPerformance> = emptyList(),
  val sourceMode: DataSourceMode = DataSourceMode.CRICKET_DATA_API,
)

data class PlayerRecentPerformance(
  val matchName: String,
  val summary: String,
)
