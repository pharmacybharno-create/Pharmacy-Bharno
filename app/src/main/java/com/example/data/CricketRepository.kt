package com.example.data

import com.example.BuildConfig
import com.example.model.DataSourceMode
import com.example.model.MatchScorecardDetail
import com.example.model.MatchSummary
import com.example.model.PlayerProfile
import com.example.model.PlayerSearchItem
import com.example.network.CricApiService
import com.example.network.CricketJsonParser
import com.example.network.CricketNetworkModule
import com.example.network.EspnCricketService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

data class MatchesFetchResult(
  val matches: List<MatchSummary>,
  val sourceMode: DataSourceMode,
  val hasConfiguredApiKey: Boolean,
  val noticeMessage: String? = null,
)

class CricketRepository(
  private val cricApi: CricApiService = CricketNetworkModule.cricApiService,
  private val espnApi: EspnCricketService = CricketNetworkModule.espnCricketService,
) {
  private val cachedMatches = mutableMapOf<String, MatchSummary>()
  private val discoveredPlayers = mutableMapOf<String, PlayerSearchItem>()

  private fun validCricketApiKey(): String? {
    val key = BuildConfig.CRICKET_API_KEY.trim()
    if (key.isBlank() || key == "MY_CRICKET_API_KEY") return null
    return key
  }

  suspend fun fetchLiveMatches(): Result<MatchesFetchResult> =
    withContext(Dispatchers.IO) {
      val apiKey = validCricketApiKey()
      if (apiKey != null) {
        val cricResult = runCatching {
          val response = cricApi.getCurrentMatches(apiKey = apiKey, offset = 0)
          val body = response.body()?.string().orEmpty()
          if (!response.isSuccessful) {
            throw IOException("CricketData HTTP ${response.code()}")
          }
          val apiErr = CricketJsonParser.parseCricApiError(body)
          if (apiErr != null) {
            throw IOException(apiErr)
          }
          CricketJsonParser.parseCricApiCurrentMatches(body)
        }
        if (cricResult.isSuccess) {
          val list = cricResult.getOrDefault(emptyList())
          list.forEach { cachedMatches[it.id] = it }
          return@withContext Result.success(
            MatchesFetchResult(
              matches = list,
              sourceMode = DataSourceMode.CRICKET_DATA_API,
              hasConfiguredApiKey = true,
            )
          )
        }
      }

      // Public keyless live feed when CRICKET_API_KEY is not configured or CricAPI quota is hit
      return@withContext runCatching {
        val response = espnApi.getScorepanel()
        if (!response.isSuccessful) {
          throw IOException("Live feed unavailable (HTTP ${response.code()})")
        }
        val body = response.body()?.string().orEmpty()
        val matches = CricketJsonParser.parseEspnScorepanel(body)
        matches.forEach { cachedMatches[it.id] = it }
        MatchesFetchResult(
          matches = matches,
          sourceMode = DataSourceMode.ESPN_PUBLIC_FEED,
          hasConfiguredApiKey = apiKey != null,
          noticeMessage =
            if (apiKey == null) {
              "Using live public cricket feed. Configure CRICKET_API_KEY in AI Studio Secrets for full CricketData career stats."
            } else {
              "CricketData API limit reached — switched to live public feed."
            },
        )
      }
    }

  suspend fun fetchMatchScorecard(matchId: String): Result<MatchScorecardDetail> =
    withContext(Dispatchers.IO) {
      val cached = cachedMatches[matchId]
      val apiKey = validCricketApiKey()

      if (apiKey != null && (cached == null || cached.sourceMode == DataSourceMode.CRICKET_DATA_API)) {
        val cricScorecard = runCatching {
          val response = cricApi.getMatchScorecard(apiKey = apiKey, matchId = matchId)
          val body = response.body()?.string().orEmpty()
          if (!response.isSuccessful) throw IOException("HTTP ${response.code()}")
          val apiErr = CricketJsonParser.parseCricApiError(body)
          if (apiErr != null) throw IOException(apiErr)
          CricketJsonParser.parseCricApiScorecard(body)
            ?: throw IOException("Scorecard not available yet")
        }
        if (cricScorecard.isSuccess) {
          val detail = cricScorecard.getOrThrow()
          cacheDiscoveredPlayersFromScorecard(detail)
          return@withContext Result.success(detail)
        }
      }

      val match = cached ?: return@withContext Result.failure(IllegalStateException("Match not found"))
      val seriesId = match.seriesId
      if (!seriesId.isNullOrBlank()) {
        val espnDetail = runCatching {
          val response = espnApi.getMatchSummary(seriesId = seriesId, eventId = matchId)
          if (!response.isSuccessful) throw IOException("HTTP ${response.code()}")
          val body = response.body()?.string().orEmpty()
          val detail = CricketJsonParser.parseEspnSummaryScorecard(body, match)
          cacheDiscoveredPlayersFromScorecard(detail)
          detail
        }
        if (espnDetail.isSuccess) {
          return@withContext espnDetail
        }
      }

      return@withContext Result.success(
        MatchScorecardDetail(match = match, innings = emptyList())
      )
    }

  suspend fun searchPlayers(query: String): Result<List<PlayerSearchItem>> =
    withContext(Dispatchers.IO) {
      val trimmed = query.trim()
      if (trimmed.isBlank()) {
        return@withContext Result.success(discoveredPlayers.values.toList().sortedBy { it.name })
      }

      val apiKey = validCricketApiKey()
      if (apiKey != null) {
        val cricPlayers = runCatching {
          val response = cricApi.searchPlayers(apiKey = apiKey, offset = 0, query = trimmed)
          val body = response.body()?.string().orEmpty()
          if (!response.isSuccessful) throw IOException("HTTP ${response.code()}")
          val apiErr = CricketJsonParser.parseCricApiError(body)
          if (apiErr != null) throw IOException(apiErr)
          CricketJsonParser.parseCricApiPlayersSearch(body)
        }
        if (cricPlayers.isSuccess) {
          return@withContext cricPlayers
        }
      }

      // Public ESPN player search + local match-discovered players
      val espnSearch = runCatching {
        val response = espnApi.searchPlayers(query = trimmed)
        if (!response.isSuccessful) throw IOException("HTTP ${response.code()}")
        val body = response.body()?.string().orEmpty()
        CricketJsonParser.parseEspnPlayerSearch(body)
      }

      val localMatches =
        discoveredPlayers.values.filter {
          it.name.contains(trimmed, ignoreCase = true) ||
            it.country.contains(trimmed, ignoreCase = true)
        }

      return@withContext if (espnSearch.isSuccess) {
        val combined = (localMatches + espnSearch.getOrDefault(emptyList())).distinctBy { it.id }
        Result.success(combined)
      } else if (localMatches.isNotEmpty()) {
        Result.success(localMatches)
      } else {
        espnSearch
      }
    }

  suspend fun fetchPlayerProfile(
    playerId: String,
    fallbackName: String? = null,
    fallbackCountry: String? = null,
  ): Result<PlayerProfile> =
    withContext(Dispatchers.IO) {
      val apiKey = validCricketApiKey()
      if (apiKey != null) {
        val cricProfile = runCatching {
          val response = cricApi.getPlayerInfo(apiKey = apiKey, playerId = playerId)
          val body = response.body()?.string().orEmpty()
          if (!response.isSuccessful) throw IOException("HTTP ${response.code()}")
          val apiErr = CricketJsonParser.parseCricApiError(body)
          if (apiErr != null) throw IOException(apiErr)
          CricketJsonParser.parseCricApiPlayerProfile(body)
            ?: throw IOException("Player profile unavailable")
        }
        if (cricProfile.isSuccess) {
          return@withContext cricProfile
        }
      }

      // Attempt ESPN athlete profile lookup if ID is numeric
      if (playerId.all { it.isDigit() }) {
        val espnProfile = runCatching {
          val url = "https://site.web.api.espn.com/apis/common/v3/sports/cricket/athletes/$playerId"
          val response = espnApi.getAthleteOverview(url)
          if (!response.isSuccessful) throw IOException("HTTP ${response.code()}")
          val body = response.body()?.string().orEmpty()
          parseEspnAthleteProfile(body, playerId, fallbackName, fallbackCountry)
        }
        if (espnProfile.isSuccess) {
          return@withContext espnProfile
        }
      }

      val known = discoveredPlayers[playerId]
      return@withContext Result.success(
        PlayerProfile(
          id = playerId,
          name = fallbackName ?: known?.name ?: "Cricket Player",
          country = fallbackCountry ?: known?.country ?: "International",
          role = known?.role ?: "Active Match Player",
          sourceMode = DataSourceMode.ESPN_PUBLIC_FEED,
        )
      )
    }

  private fun parseEspnAthleteProfile(
    jsonString: String,
    playerId: String,
    fallbackName: String?,
    fallbackCountry: String?,
  ): PlayerProfile {
    val root = org.json.JSONObject(jsonString)
    val athlete = root.optJSONObject("athlete") ?: root
    val name = athlete.optString("displayName", fallbackName ?: "Player")
    val country =
      athlete.optJSONObject("team")?.optString("displayName")
        ?: athlete.optJSONObject("citizenship")?.optString("name")
        ?: fallbackCountry
        ?: "International"
    val role = athlete.optJSONObject("position")?.optString("displayName")
    val dob = athlete.optString("dateOfBirth").takeIf { it.isNotBlank() }?.take(10)
    val pob = athlete.optJSONObject("birthPlace")?.optString("displayText")?.takeIf { it.isNotBlank() }
    val headshot = athlete.optJSONObject("headshot")?.optString("href")?.takeIf { it.isNotBlank() }

    return PlayerProfile(
      id = playerId,
      name = name,
      country = country,
      dateOfBirth = dob,
      placeOfBirth = pob,
      role = role,
      imageUrl = headshot,
      sourceMode = DataSourceMode.ESPN_PUBLIC_FEED,
    )
  }

  private fun cacheDiscoveredPlayersFromScorecard(detail: MatchScorecardDetail) {
    val matchLabel = detail.match.name
    detail.innings.forEach { inn ->
      inn.batting.forEach { b ->
        if (b.playerId.isNotBlank()) {
          discoveredPlayers[b.playerId] =
            PlayerSearchItem(
              id = b.playerId,
              name = b.name,
              country = matchLabel,
              role = "Batter",
              sourceMode = detail.match.sourceMode,
            )
        }
      }
      inn.bowling.forEach { bw ->
        if (bw.playerId.isNotBlank()) {
          discoveredPlayers[bw.playerId] =
            PlayerSearchItem(
              id = bw.playerId,
              name = bw.name,
              country = matchLabel,
              role = "Bowler",
              sourceMode = detail.match.sourceMode,
            )
        }
      }
    }
  }

  fun getCachedMatch(matchId: String): MatchSummary? = cachedMatches[matchId]

  fun getDiscoveredPlayers(): List<PlayerSearchItem> =
    discoveredPlayers.values.toList().sortedBy { it.name }
}
