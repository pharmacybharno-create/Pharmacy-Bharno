package com.example.network

import com.example.model.BattingRow
import com.example.model.BowlingRow
import com.example.model.DataSourceMode
import com.example.model.FormatStatSummary
import com.example.model.InningScore
import com.example.model.InningScorecard
import com.example.model.MatchScorecardDetail
import com.example.model.MatchSummary
import com.example.model.PlayerProfile
import com.example.model.PlayerSearchItem
import com.example.model.TeamDisplay
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

object CricketJsonParser {

  fun parseCricApiError(jsonString: String): String? {
    val root = runCatching { JSONObject(jsonString) }.getOrNull() ?: return null
    val status = root.optString("status", "")
    if (status.equals("success", ignoreCase = true)) return null
    return root.optString("reason").takeIf { it.isNotBlank() }
      ?: root.optString("message").takeIf { it.isNotBlank() }
      ?: "API returned status: $status"
  }

  fun parseCricApiCurrentMatches(jsonString: String): List<MatchSummary> {
    val root = JSONObject(jsonString)
    val dataArray = root.optJSONArray("data") ?: return emptyList()
    val result = mutableListOf<MatchSummary>()
    for (i in 0 until dataArray.length()) {
      val item = dataArray.optJSONObject(i) ?: continue
      result.add(parseCricApiMatchObject(item))
    }
    return result.sortedWith(
      compareByDescending<MatchSummary> { it.isLive }
        .thenBy { it.isEnded }
        .thenByDescending { it.dateTimeGmt }
    )
  }

  private fun parseCricApiMatchObject(obj: JSONObject): MatchSummary {
    val id = obj.optString("id")
    val name = obj.optString("name", "Cricket Match")
    val matchType = obj.optString("matchType", "match").uppercase(Locale.US)
    val status = obj.optString("status", "Scheduled")
    val venue = obj.optString("venue", "Venue TBA")
    val date = obj.optString("date", "")
    val dateTimeGmt = obj.optString("dateTimeGMT", "")
    val matchStarted = obj.optBoolean("matchStarted", false)
    val matchEnded = obj.optBoolean("matchEnded", false)
    val isLive = matchStarted && !matchEnded

    val teamNames = mutableListOf<String>()
    obj.optJSONArray("teams")?.let { arr ->
      for (i in 0 until arr.length()) {
        arr.optString(i).takeIf { it.isNotBlank() }?.let { teamNames.add(it) }
      }
    }

    val teamInfoMap = mutableMapOf<String, Pair<String, String?>>()
    obj.optJSONArray("teamInfo")?.let { arr ->
      for (i in 0 until arr.length()) {
        val ti = arr.optJSONObject(i) ?: continue
        val tName = ti.optString("name")
        val shortName = ti.optString("shortname").ifBlank { abbreviateTeam(tName) }
        val img = ti.optString("img").takeIf { it.isNotBlank() && it != "null" }
        if (tName.isNotBlank()) {
          teamInfoMap[tName.lowercase(Locale.US)] = shortName to img
        }
      }
    }

    val allScores = mutableListOf<InningScore>()
    obj.optJSONArray("score")?.let { arr ->
      for (i in 0 until arr.length()) {
        val sc = arr.optJSONObject(i) ?: continue
        val inning = sc.optString("inning", "Inning ${i + 1}")
        val runs = sc.optInt("r", 0)
        val wickets = sc.optInt("w", 0)
        val overs = formatOvers(sc.opt("o"))
        allScores.add(InningScore(inning, runs, wickets, overs))
      }
    }

    val teams =
      teamNames.mapIndexed { idx, teamName ->
        val info = teamInfoMap[teamName.lowercase(Locale.US)]
        val shortName = info?.first ?: abbreviateTeam(teamName)
        val logoUrl = info?.second
        val matchingInnings =
          allScores.filter { score ->
            score.inningName.contains(teamName, ignoreCase = true) ||
              score.inningName.contains(shortName, ignoreCase = true)
          }
        val assigned =
          if (matchingInnings.isNotEmpty()) matchingInnings
          else if (idx < allScores.size && teamNames.size == 2 && allScores.size <= 2) {
            listOf(allScores[idx])
          } else emptyList()

        TeamDisplay(
          name = teamName,
          shortName = shortName,
          logoUrl = logoUrl,
          innings = assigned,
        )
      }

    return MatchSummary(
      id = id,
      seriesId = obj.optString("series_id").takeIf { it.isNotBlank() },
      name = name,
      seriesName = obj.optString("series", ""),
      matchType = matchType,
      status = status,
      venue = venue,
      date = date,
      dateTimeGmt = dateTimeGmt,
      isLive = isLive,
      isEnded = matchEnded,
      teams = teams,
      tossWinner = obj.optString("tossWinner").takeIf { it.isNotBlank() },
      tossChoice = obj.optString("tossChoice").takeIf { it.isNotBlank() },
      matchWinner = obj.optString("matchWinner").takeIf { it.isNotBlank() },
      sourceMode = DataSourceMode.CRICKET_DATA_API,
    )
  }

  fun parseCricApiScorecard(jsonString: String): MatchScorecardDetail? {
    val root = JSONObject(jsonString)
    val data = root.optJSONObject("data") ?: return null
    val matchSummary = parseCricApiMatchObject(data)
    val scorecardArr = data.optJSONArray("scorecard") ?: JSONArray()
    val innings = mutableListOf<InningScorecard>()

    for (i in 0 until scorecardArr.length()) {
      val innObj = scorecardArr.optJSONObject(i) ?: continue
      val inningTitle = innObj.optString("inning", "Inning ${i + 1}")
      val batting = mutableListOf<BattingRow>()
      val bowling = mutableListOf<BowlingRow>()

      innObj.optJSONArray("batting")?.let { batArr ->
        for (j in 0 until batArr.length()) {
          val b = batArr.optJSONObject(j) ?: continue
          val batsmanObj = b.optJSONObject("batsman")
          val playerId = batsmanObj?.optString("id").orEmpty()
          val playerName =
            batsmanObj?.optString("name")?.takeIf { it.isNotBlank() }
              ?: b.optString("name", "Batter")
          val dismissal =
            b.optString("dismissal-text")
              .ifBlank { b.optString("dismissal") }
              .ifBlank { "not out" }
          val isNotOut =
            dismissal.contains("not out", ignoreCase = true) ||
              dismissal.contains("batting", ignoreCase = true)
          batting.add(
            BattingRow(
              playerId = playerId,
              name = playerName,
              dismissal = dismissal,
              isNotOut = isNotOut,
              runs = b.optInt("r", 0),
              balls = b.optInt("b", 0),
              fours = b.optInt("4s", 0),
              sixes = b.optInt("6s", 0),
              strikeRate = b.optDouble("sr", 0.0),
            )
          )
        }
      }

      innObj.optJSONArray("bowling")?.let { bowlArr ->
        for (j in 0 until bowlArr.length()) {
          val bw = bowlArr.optJSONObject(j) ?: continue
          val bowlerObj = bw.optJSONObject("bowler")
          val playerId = bowlerObj?.optString("id").orEmpty()
          val playerName =
            bowlerObj?.optString("name")?.takeIf { it.isNotBlank() }
              ?: bw.optString("name", "Bowler")
          bowling.add(
            BowlingRow(
              playerId = playerId,
              name = playerName,
              overs = formatOvers(bw.opt("o")),
              maidens = bw.optInt("m", 0),
              runsConceded = bw.optInt("r", 0),
              wickets = bw.optInt("w", 0),
              economy = bw.optDouble("eco", 0.0),
            )
          )
        }
      }

      val totalsObj = innObj.optJSONObject("totals")
      val totalRuns = totalsObj?.optInt("R") ?: batting.sumOf { it.runs }
      val totalWickets =
        totalsObj?.optInt("W") ?: batting.count { !it.isNotOut && it.dismissal != "not out" }
      val overs = totalsObj?.let { formatOvers(it.opt("O")) } ?: ""
      val extrasObj = innObj.optJSONObject("extras")
      val extrasText =
        extrasObj?.let { ex ->
          val totalEx = ex.optInt("r", 0)
          "Extras: $totalEx (b ${ex.optInt("b", 0)}, lb ${ex.optInt("lb", 0)}, w ${ex.optInt("w", 0)}, nb ${ex.optInt("nb", 0)})"
        }

      innings.add(
        InningScorecard(
          inningTitle = inningTitle,
          totalRuns = totalRuns,
          totalWickets = totalWickets,
          overs = overs,
          extrasText = extrasText,
          batting = batting,
          bowling = bowling,
        )
      )
    }

    return MatchScorecardDetail(match = matchSummary, innings = innings)
  }

  fun parseCricApiPlayersSearch(jsonString: String): List<PlayerSearchItem> {
    val root = JSONObject(jsonString)
    val dataArr = root.optJSONArray("data") ?: return emptyList()
    val items = mutableListOf<PlayerSearchItem>()
    for (i in 0 until dataArr.length()) {
      val obj = dataArr.optJSONObject(i) ?: continue
      val id = obj.optString("id")
      val name = obj.optString("name")
      if (id.isBlank() || name.isBlank()) continue
      items.add(
        PlayerSearchItem(
          id = id,
          name = name,
          country = obj.optString("country", "International"),
          sourceMode = DataSourceMode.CRICKET_DATA_API,
        )
      )
    }
    return items
  }

  fun parseCricApiPlayerProfile(jsonString: String): PlayerProfile? {
    val root = JSONObject(jsonString)
    val data = root.optJSONObject("data") ?: return null
    val id = data.optString("id")
    val name = data.optString("name")
    if (name.isBlank()) return null

    val statsArray = data.optJSONArray("stats") ?: JSONArray()
    val battingFormats = mutableListOf<FormatStatSummary>()
    val bowlingFormats = mutableListOf<FormatStatSummary>()

    // Detect whether CricAPI returned flat (fn, matchtype, stat, value) rows OR grouped format objects
    val flatMap = mutableMapOf<Pair<String, String>, MutableMap<String, String>>()
    var looksFlat = false
    for (i in 0 until statsArray.length()) {
      val item = statsArray.optJSONObject(i) ?: continue
      if (item.has("stat") && item.has("value") && item.has("fn")) {
        looksFlat = true
        val fn = item.optString("fn").lowercase(Locale.US)
        val matchType = item.optString("matchtype").lowercase(Locale.US)
        val statName = item.optString("stat").lowercase(Locale.US)
        val value = item.optString("value", "-")
        val map = flatMap.getOrPut(fn to matchType) { mutableMapOf() }
        map[statName] = value
      } else {
        val fn = item.optString("fn", "").lowercase(Locale.US)
        val matchType = item.optString("matchtype", fn).ifBlank { fn }
        val statCat = item.optString("stat", "batting").lowercase(Locale.US)
        val formattedType = formatCricketType(matchType)
        if (statCat == "bowling" || item.has("wkts")) {
          val wkts = item.optString("wkts", item.optString("w", "0"))
          bowlingFormats.add(
            FormatStatSummary(
              format = formattedType,
              category = "bowling",
              matches = item.optString("m", "-"),
              innings = item.optString("inn", "-"),
              primaryValue = wkts,
              bestValue = item.optString("bbi", item.optString("bbm", "-")),
              average = item.optString("ave", "-"),
              rateValue = item.optString("econ", item.optString("eco", "-")),
              milestoneMajor = item.optString("5w", "0"),
              milestoneMinor = item.optString("4w", "0"),
              numericPrimary = wkts.toDoubleOrNull() ?: 0.0,
            )
          )
        } else {
          val runs = item.optString("runs", "0")
          battingFormats.add(
            FormatStatSummary(
              format = formattedType,
              category = "batting",
              matches = item.optString("m", "-"),
              innings = item.optString("inn", "-"),
              primaryValue = runs,
              bestValue = item.optString("hs", "-"),
              average = item.optString("ave", "-"),
              rateValue = item.optString("sr", "-"),
              milestoneMajor = item.optString("100", item.optString("100s", "0")),
              milestoneMinor = item.optString("50", item.optString("50s", "0")),
              numericPrimary = runs.toDoubleOrNull() ?: 0.0,
            )
          )
        }
      }
    }

    if (looksFlat) {
      flatMap.forEach { (key, metrics) ->
        val (fn, matchType) = key
        val formattedType = formatCricketType(matchType)
        if (fn.contains("bowl")) {
          val wkts = metrics["wkts"] ?: metrics["wickets"] ?: "0"
          bowlingFormats.add(
            FormatStatSummary(
              format = formattedType,
              category = "bowling",
              matches = metrics["m"] ?: "-",
              innings = metrics["inn"] ?: "-",
              primaryValue = wkts,
              bestValue = metrics["bbi"] ?: metrics["bbm"] ?: "-",
              average = metrics["ave"] ?: metrics["avg"] ?: "-",
              rateValue = metrics["econ"] ?: metrics["eco"] ?: "-",
              milestoneMajor = metrics["5w"] ?: "0",
              milestoneMinor = metrics["4w"] ?: "0",
              numericPrimary = wkts.toDoubleOrNull() ?: 0.0,
              rawMetrics = metrics,
            )
          )
        } else {
          val runs = metrics["runs"] ?: "0"
          battingFormats.add(
            FormatStatSummary(
              format = formattedType,
              category = "batting",
              matches = metrics["m"] ?: "-",
              innings = metrics["inn"] ?: "-",
              primaryValue = runs,
              bestValue = metrics["hs"] ?: "-",
              average = metrics["ave"] ?: metrics["avg"] ?: "-",
              rateValue = metrics["sr"] ?: "-",
              milestoneMajor = metrics["100s"] ?: metrics["100"] ?: "0",
              milestoneMinor = metrics["50s"] ?: metrics["50"] ?: "0",
              numericPrimary = runs.toDoubleOrNull() ?: 0.0,
              rawMetrics = metrics,
            )
          )
        }
      }
    }

    return PlayerProfile(
      id = id,
      name = name,
      country = data.optString("country", "International"),
      dateOfBirth = data.optString("dateOfBirth").takeIf { it.isNotBlank() && it != "null" },
      placeOfBirth = data.optString("placeOfBirth").takeIf { it.isNotBlank() && it != "null" },
      role = data.optString("role").takeIf { it.isNotBlank() && it != "null" },
      battingStyle = data.optString("battingStyle").takeIf { it.isNotBlank() && it != "null" },
      bowlingStyle = data.optString("bowlingStyle").takeIf { it.isNotBlank() && it != "null" },
      imageUrl = data.optString("playerImg").takeIf { it.isNotBlank() && it != "null" },
      battingStats = battingFormats,
      bowlingStats = bowlingFormats,
      sourceMode = DataSourceMode.CRICKET_DATA_API,
    )
  }

  // --- ESPN Public Scoreboard Parser (Keyless Live Feed) ---

  fun parseEspnScorepanel(jsonString: String): List<MatchSummary> {
    val root = JSONObject(jsonString)
    val scoresArr = root.optJSONArray("scores") ?: return emptyList()
    val matches = mutableListOf<MatchSummary>()

    for (sIdx in 0 until scoresArr.length()) {
      val leagueBlock = scoresArr.optJSONObject(sIdx) ?: continue
      val leaguesArr = leagueBlock.optJSONArray("leagues")
      val leagueObj = leaguesArr?.optJSONObject(0)
      val seriesId = leagueObj?.optString("id")
      val seriesName = leagueObj?.optString("name").orEmpty()
      val matchFormat = leagueObj?.optString("abbreviation").orEmpty().ifBlank { "CRICKET" }

      val eventsArr = leagueBlock.optJSONArray("events") ?: continue
      for (eIdx in 0 until eventsArr.length()) {
        val eventObj = eventsArr.optJSONObject(eIdx) ?: continue
        val eventId = eventObj.optString("id")
        if (eventId.isBlank()) continue
        val eventName = eventObj.optString("name", eventObj.optString("shortName", "Match"))
        val date = eventObj.optString("date", "")
        val comp = eventObj.optJSONArray("competitions")?.optJSONObject(0) ?: continue
        val statusObj = comp.optJSONObject("status")
        val statusType = statusObj?.optJSONObject("type")
        val state = statusType?.optString("state", "pre").orEmpty()
        val isLive = state.equals("in", ignoreCase = true)
        val isEnded = statusType?.optBoolean("completed", false) == true ||
          state.equals("post", ignoreCase = true)
        val statusDetail =
          statusType?.optString("detail")?.takeIf { it.isNotBlank() }
            ?: statusType?.optString("shortDetail")?.takeIf { it.isNotBlank() }
            ?: statusType?.optString("description")
            ?: "Scheduled"

        val venueObj = comp.optJSONObject("venue")
        val venueName =
          listOfNotNull(
            venueObj?.optString("fullName")?.takeIf { it.isNotBlank() },
            venueObj?.optJSONObject("address")?.optString("city")?.takeIf { it.isNotBlank() },
          ).joinToString(", ").ifBlank { "International Venue" }

        val competitors = comp.optJSONArray("competitors") ?: JSONArray()
        val teams = mutableListOf<TeamDisplay>()
        var winnerName: String? = null
        for (cIdx in 0 until competitors.length()) {
          val cObj = competitors.optJSONObject(cIdx) ?: continue
          val teamObj = cObj.optJSONObject("team")
          val tName = teamObj?.optString("displayName").orEmpty().ifBlank { "Team ${cIdx + 1}" }
          val tShort = teamObj?.optString("abbreviation").orEmpty().ifBlank { abbreviateTeam(tName) }
          val logo = teamObj?.optString("logo")?.takeIf { it.isNotBlank() }
          if (cObj.optBoolean("winner", false)) {
            winnerName = tName
          }

          val parsedInnings = mutableListOf<InningScore>()
          val linescores = cObj.optJSONArray("linescores")
          if (linescores != null && linescores.length() > 0) {
            for (lIdx in 0 until linescores.length()) {
              val ls = linescores.optJSONObject(lIdx) ?: continue
              val displayVal = ls.optString("displayValue", "")
              val oversVal = ls.optString("overs", "")
              if (displayVal.isNotBlank()) {
                val (r, w) = parseScoreString(displayVal)
                parsedInnings.add(
                  InningScore(
                    inningName = "$tShort Inn ${ls.optInt("period", lIdx + 1)}",
                    runs = r,
                    wickets = w,
                    overs = oversVal,
                  )
                )
              }
            }
          } else {
            val rawScore = cObj.optString("score", "")
            if (rawScore.isNotBlank()) {
              val (r, w) = parseScoreString(rawScore)
              parsedInnings.add(
                InningScore(
                  inningName = tShort,
                  runs = r,
                  wickets = w,
                  overs = "",
                )
              )
            }
          }

          teams.add(
            TeamDisplay(
              name = tName,
              shortName = tShort,
              logoUrl = logo,
              innings = parsedInnings,
            )
          )
        }

        matches.add(
          MatchSummary(
            id = eventId,
            seriesId = seriesId,
            name = eventName,
            seriesName = seriesName,
            matchType = matchFormat.uppercase(Locale.US),
            status = statusDetail,
            venue = venueName,
            date = date.take(10),
            dateTimeGmt = date,
            isLive = isLive,
            isEnded = isEnded,
            teams = teams,
            matchWinner = winnerName,
            sourceMode = DataSourceMode.ESPN_PUBLIC_FEED,
          )
        )
      }
    }

    return matches.sortedWith(
      compareByDescending<MatchSummary> { it.isLive }
        .thenBy { it.isEnded }
        .thenByDescending { it.dateTimeGmt }
    )
  }

  fun parseEspnSummaryScorecard(
    jsonString: String,
    fallbackMatch: MatchSummary,
  ): MatchScorecardDetail {
    val root = JSONObject(jsonString)
    val inningsList = mutableListOf<InningScorecard>()

    // ESPN summary stores matchcard / rosters / header depending on tournament
    val matchCards = root.optJSONArray("matchcards")
    if (matchCards != null) {
      for (i in 0 until matchCards.length()) {
        val card = matchCards.optJSONObject(i) ?: continue
        val title = card.optString("headline", "Inning ${i + 1}")
        val total = card.optString("total", "")
        val (runs, wickets) = parseScoreString(total)
        val batting = mutableListOf<BattingRow>()
        val bowling = mutableListOf<BowlingRow>()

        card.optJSONArray("playerDetails")?.let { players ->
          for (p in 0 until players.length()) {
            val pObj = players.optJSONObject(p) ?: continue
            val pName = pObj.optString("playerName", "")
            if (pName.isBlank()) continue
            val pid = pObj.optString("playerId", pName)
            if (pObj.has("runs") && pObj.has("ballsFaced")) {
              val dismissal = pObj.optString("dismissal", "not out")
              batting.add(
                BattingRow(
                  playerId = pid,
                  name = pName,
                  dismissal = dismissal,
                  isNotOut = dismissal.contains("not out", ignoreCase = true),
                  runs = pObj.optInt("runs", 0),
                  balls = pObj.optInt("ballsFaced", 0),
                  fours = pObj.optInt("fours", 0),
                  sixes = pObj.optInt("sixes", 0),
                  strikeRate = pObj.optDouble("strikeRate", 0.0),
                )
              )
            } else if (pObj.has("overs") && pObj.has("wickets")) {
              bowling.add(
                BowlingRow(
                  playerId = pid,
                  name = pName,
                  overs = pObj.optString("overs", "0"),
                  maidens = pObj.optInt("maidens", 0),
                  runsConceded = pObj.optInt("conceded", 0),
                  wickets = pObj.optInt("wickets", 0),
                  economy = pObj.optDouble("economyRate", 0.0),
                )
              )
            }
          }
        }

        if (batting.isNotEmpty() || bowling.isNotEmpty()) {
          inningsList.add(
            InningScorecard(
              inningTitle = title,
              totalRuns = runs,
              totalWickets = wickets,
              overs = card.optString("overs", ""),
              extrasText = card.optString("extras").takeIf { it.isNotBlank() },
              batting = batting,
              bowling = bowling,
            )
          )
        }
      }
    }

    // Fallback: extract recent balls if ESPN commentary/situation exists
    val recentBalls = mutableListOf<String>()
    root.optJSONObject("situation")?.optJSONArray("lastOvers")?.let { overs ->
      for (i in 0 until overs.length()) {
        val ov = overs.optJSONObject(i)
        ov?.optJSONArray("balls")?.let { balls ->
          for (b in 0 until balls.length()) {
            balls.optString(b).takeIf { it.isNotBlank() }?.let { recentBalls.add(it) }
          }
        }
      }
    }

    return MatchScorecardDetail(
      match = fallbackMatch,
      innings = inningsList,
      recentBalls = recentBalls.takeLast(12),
    )
  }

  fun parseEspnPlayerSearch(jsonString: String): List<PlayerSearchItem> {
    val root = JSONObject(jsonString)
    val results = root.optJSONArray("results") ?: return emptyList()
    val players = mutableListOf<PlayerSearchItem>()
    for (i in 0 until results.length()) {
      val group = results.optJSONObject(i) ?: continue
      val contents = group.optJSONArray("contents") ?: continue
      for (j in 0 until contents.length()) {
        val item = contents.optJSONObject(j) ?: continue
        val id = item.optString("id").ifBlank {
          item.optString("uid").substringAfterLast(":", "")
        }
        val name = item.optString("displayName")
        val subtitle = item.optString("subtitle", "Cricket")
        if (id.isNotBlank() && name.isNotBlank()) {
          players.add(
            PlayerSearchItem(
              id = id,
              name = name,
              country = subtitle,
              sourceMode = DataSourceMode.ESPN_PUBLIC_FEED,
            )
          )
        }
      }
    }
    return players
  }

  private fun parseScoreString(raw: String): Pair<Int, Int> {
    val clean = raw.trim().substringBefore(" ")
    return if (clean.contains("/")) {
      val parts = clean.split("/")
      (parts.getOrNull(0)?.toIntOrNull() ?: 0) to (parts.getOrNull(1)?.toIntOrNull() ?: 0)
    } else {
      (clean.toIntOrNull() ?: 0) to 0
    }
  }

  private fun formatOvers(raw: Any?): String {
    return when (raw) {
      is Number -> {
        val d = raw.toDouble()
        if (d % 1.0 == 0.0) d.toInt().toString() else d.toString()
      }
      is String -> raw
      else -> "0"
    }
  }

  private fun abbreviateTeam(name: String): String {
    val words = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    return when {
      words.size >= 2 -> words.take(3).map { it.first().uppercaseChar() }.joinToString("")
      name.length >= 3 -> name.take(3).uppercase(Locale.US)
      else -> name.uppercase(Locale.US)
    }
  }

  private fun formatCricketType(raw: String): String {
    return when (raw.lowercase(Locale.US)) {
      "test" -> "Test"
      "odi" -> "ODI"
      "t20i" -> "T20I"
      "t20" -> "T20"
      "ipl" -> "IPL"
      "first_class", "fc" -> "First Class"
      "list_a", "lista" -> "List A"
      else -> raw.uppercase(Locale.US)
    }
  }
}
