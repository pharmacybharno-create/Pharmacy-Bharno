package com.example

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.SportsCricket
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.SportsCricket
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.CricketViewModel
import com.example.ui.screens.MatchScorecardScreen
import com.example.ui.screens.MatchesScreen
import com.example.ui.screens.PlayerDetailScreen
import com.example.ui.screens.PlayersScreen
import com.example.ui.screens.SavedScreen
import com.example.ui.theme.CreaseLiveTheme

object CricketRoutes {
  const val ROUTE_MATCHES = "matches"
  const val ROUTE_PLAYERS = "players"
  const val ROUTE_SAVED = "saved"
  const val ROUTE_MATCH_DETAIL = "match_detail/{matchId}"
  const val ROUTE_PLAYER_DETAIL = "player_detail/{playerId}?name={name}&country={country}"

  fun matchDetail(matchId: String): String = "match_detail/${Uri.encode(matchId)}"

  fun playerDetail(playerId: String, name: String, country: String): String =
    "player_detail/${Uri.encode(playerId)}?name=${Uri.encode(name)}&country=${Uri.encode(country)}"
}

private data class TopLevelTab(
  val route: String,
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
)

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      CreaseLiveTheme {
        CreaseLiveApp()
      }
    }
  }
}

@Composable
fun CreaseLiveApp(viewModel: CricketViewModel = viewModel()) {
  val navController = rememberNavController()
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = navBackStackEntry?.destination?.route

  val dashboard by viewModel.dashboard.collectAsStateWithLifecycle()
  val filteredMatches by viewModel.filteredMatches.collectAsStateWithLifecycle()
  val favoriteIds by viewModel.favoriteMatchIds.collectAsStateWithLifecycle()
  val savedPlayers by viewModel.savedPlayers.collectAsStateWithLifecycle()
  val autoRefreshEnabled by viewModel.autoRefreshEnabled.collectAsStateWithLifecycle()
  val scorecardState by viewModel.selectedScorecard.collectAsStateWithLifecycle()
  val playerQuery by viewModel.playerQuery.collectAsStateWithLifecycle()
  val playerSearchState by viewModel.playerSearchState.collectAsStateWithLifecycle()
  val playerDetailState by viewModel.selectedPlayer.collectAsStateWithLifecycle()

  val tabs = listOf(
    TopLevelTab(
      route = CricketRoutes.ROUTE_MATCHES,
      labelRes = R.string.nav_live_matches,
      selectedIcon = Icons.Filled.SportsCricket,
      unselectedIcon = Icons.Outlined.SportsCricket,
      testTag = "nav_tab_matches",
    ),
    TopLevelTab(
      route = CricketRoutes.ROUTE_PLAYERS,
      labelRes = R.string.nav_players,
      selectedIcon = Icons.Filled.Groups,
      unselectedIcon = Icons.Outlined.Groups,
      testTag = "nav_tab_players",
    ),
    TopLevelTab(
      route = CricketRoutes.ROUTE_SAVED,
      labelRes = R.string.nav_favorites,
      selectedIcon = Icons.Filled.Star,
      unselectedIcon = Icons.Outlined.StarBorder,
      testTag = "nav_tab_saved",
    ),
  )

  val showTopLevelNav =
    currentRoute == CricketRoutes.ROUTE_MATCHES ||
      currentRoute == CricketRoutes.ROUTE_PLAYERS ||
      currentRoute == CricketRoutes.ROUTE_SAVED

  fun navigateToTab(route: String) {
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavigationRail = maxWidth >= 600.dp

    Scaffold(
      modifier = Modifier.fillMaxSize(),
      containerColor = MaterialTheme.colorScheme.background,
      contentWindowInsets = WindowInsets.safeDrawing,
      bottomBar = {
        if (showTopLevelNav && !useNavigationRail) {
          NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
            tabs.forEach { tab ->
              val selected = currentRoute == tab.route
              NavigationBarItem(
                selected = selected,
                onClick = { navigateToTab(tab.route) },
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = stringResource(tab.labelRes),
                  )
                },
                label = { Text(stringResource(tab.labelRes)) },
                modifier = Modifier.testTag(tab.testTag),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding)
      ) {
        if (showTopLevelNav && useNavigationRail) {
          NavigationRail(
            modifier = Modifier.fillMaxHeight(),
            containerColor = MaterialTheme.colorScheme.surface,
          ) {
            tabs.forEach { tab ->
              val selected = currentRoute == tab.route
              NavigationRailItem(
                selected = selected,
                onClick = { navigateToTab(tab.route) },
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = stringResource(tab.labelRes),
                  )
                },
                label = { Text(stringResource(tab.labelRes)) },
                modifier = Modifier.testTag(tab.testTag),
              )
            }
          }
        }

        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
          NavHost(
            navController = navController,
            startDestination = CricketRoutes.ROUTE_MATCHES,
          ) {
            composable(CricketRoutes.ROUTE_MATCHES) {
              MatchesScreen(
                dashboard = dashboard,
                filteredMatches = filteredMatches,
                favoriteIds = favoriteIds,
                autoRefreshEnabled = autoRefreshEnabled,
                onSelectCategory = viewModel::setCategory,
                onSelectFormat = viewModel::setFormatFilter,
                onSearchQueryChange = viewModel::setMatchSearchQuery,
                onToggleAutoRefresh = viewModel::toggleAutoRefresh,
                onRefresh = { viewModel.refreshMatches(initialLoad = false) },
                onMatchClick = { match ->
                  viewModel.openMatchScorecard(match.id)
                  navController.navigate(CricketRoutes.matchDetail(match.id))
                },
                onToggleFavorite = viewModel::toggleFavoriteMatch,
              )
            }

            composable(CricketRoutes.ROUTE_PLAYERS) {
              PlayersScreen(
                query = playerQuery,
                searchState = playerSearchState,
                savedPlayers = savedPlayers,
                onQueryChange = viewModel::updatePlayerQuery,
                onPlayerClick = { player ->
                  viewModel.loadPlayerProfile(player.id, player.name, player.country)
                  navController.navigate(
                    CricketRoutes.playerDetail(player.id, player.name, player.country)
                  )
                },
                onToggleSavePlayer = viewModel::toggleSavedPlayer,
              )
            }

            composable(CricketRoutes.ROUTE_SAVED) {
              SavedScreen(
                dashboard = dashboard,
                favoriteMatchIds = favoriteIds,
                savedPlayers = savedPlayers,
                onMatchClick = { match ->
                  viewModel.openMatchScorecard(match.id)
                  navController.navigate(CricketRoutes.matchDetail(match.id))
                },
                onToggleFavoriteMatch = viewModel::toggleFavoriteMatch,
                onPlayerClick = { player ->
                  viewModel.loadPlayerProfile(player.id, player.name, player.country)
                  navController.navigate(
                    CricketRoutes.playerDetail(player.id, player.name, player.country)
                  )
                },
                onToggleSavePlayer = viewModel::toggleSavedPlayer,
              )
            }

            composable(
              route = CricketRoutes.ROUTE_MATCH_DETAIL,
              arguments = listOf(navArgument("matchId") { type = NavType.StringType }),
            ) { backStack ->
              val matchId = Uri.decode(backStack.arguments?.getString("matchId").orEmpty())
              MatchScorecardScreen(
                scorecardState = scorecardState,
                isFavorite = favoriteIds.contains(matchId),
                onBack = {
                  viewModel.clearActiveMatchDetail()
                  navController.popBackStack()
                },
                onRefresh = { viewModel.loadMatchScorecard(matchId, showLoading = false) },
                onToggleFavorite = { viewModel.toggleFavoriteMatch(matchId) },
                onPlayerClick = { playerId, playerName ->
                  viewModel.loadPlayerProfile(playerId, playerName, null)
                  navController.navigate(
                    CricketRoutes.playerDetail(playerId, playerName, "International")
                  )
                },
              )
            }

            composable(
              route = CricketRoutes.ROUTE_PLAYER_DETAIL,
              arguments = listOf(
                navArgument("playerId") { type = NavType.StringType },
                navArgument("name") { type = NavType.StringType; defaultValue = "" },
                navArgument("country") { type = NavType.StringType; defaultValue = "" },
              ),
            ) { backStack ->
              val playerId = Uri.decode(backStack.arguments?.getString("playerId").orEmpty())
              val name = Uri.decode(backStack.arguments?.getString("name").orEmpty())
              val country = Uri.decode(backStack.arguments?.getString("country").orEmpty())
              PlayerDetailScreen(
                playerState = playerDetailState,
                isSaved = savedPlayers.any { it.id == playerId },
                onBack = { navController.popBackStack() },
                onRetry = {
                  viewModel.loadPlayerProfile(
                    playerId,
                    name.ifBlank { null },
                    country.ifBlank { null },
                  )
                },
                onToggleSave = viewModel::toggleSavedPlayer,
              )
            }
          }
        }
      }
    }
  }
}
