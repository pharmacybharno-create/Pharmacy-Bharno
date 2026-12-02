package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.DataSourceMode
import com.example.model.PlayerSearchItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "creaslive_prefs")

class UserPreferencesRepository(private val context: Context) {

  private object Keys {
    val FAVORITE_MATCH_IDS = stringSetPreferencesKey("favorite_match_ids")
    val SAVED_PLAYERS = stringSetPreferencesKey("saved_players")
    val AUTO_REFRESH_ENABLED = booleanPreferencesKey("auto_refresh_enabled")
  }

  val favoriteMatchIds: Flow<Set<String>> =
    context.dataStore.data.map { prefs -> prefs[Keys.FAVORITE_MATCH_IDS] ?: emptySet() }

  val savedPlayers: Flow<List<PlayerSearchItem>> =
    context.dataStore.data.map { prefs ->
      (prefs[Keys.SAVED_PLAYERS] ?: emptySet()).mapNotNull { encoded ->
        val parts = encoded.split("|")
        if (parts.size >= 2) {
          PlayerSearchItem(
            id = parts[0],
            name = parts[1],
            country = parts.getOrElse(2) { "International" },
            sourceMode =
              if (parts.getOrNull(3) == DataSourceMode.ESPN_PUBLIC_FEED.name) {
                DataSourceMode.ESPN_PUBLIC_FEED
              } else {
                DataSourceMode.CRICKET_DATA_API
              },
          )
        } else null
      }.sortedBy { it.name }
    }

  val autoRefreshEnabled: Flow<Boolean> =
    context.dataStore.data.map { prefs -> prefs[Keys.AUTO_REFRESH_ENABLED] ?: true }

  suspend fun toggleFavoriteMatch(matchId: String) {
    context.dataStore.edit { prefs ->
      val current = prefs[Keys.FAVORITE_MATCH_IDS]?.toMutableSet() ?: mutableSetOf()
      if (!current.add(matchId)) {
        current.remove(matchId)
      }
      prefs[Keys.FAVORITE_MATCH_IDS] = current
    }
  }

  suspend fun toggleSavedPlayer(player: PlayerSearchItem) {
    val encoded = "${player.id}|${player.name.replace("|", " ")}|${player.country.replace("|", " ")}|${player.sourceMode.name}"
    context.dataStore.edit { prefs ->
      val current = prefs[Keys.SAVED_PLAYERS]?.toMutableSet() ?: mutableSetOf()
      val existing = current.find { it.startsWith("${player.id}|") }
      if (existing != null) {
        current.remove(existing)
      } else {
        current.add(encoded)
      }
      prefs[Keys.SAVED_PLAYERS] = current
    }
  }

  suspend fun setAutoRefresh(enabled: Boolean) {
    context.dataStore.edit { prefs -> prefs[Keys.AUTO_REFRESH_ENABLED] = enabled }
  }
}
