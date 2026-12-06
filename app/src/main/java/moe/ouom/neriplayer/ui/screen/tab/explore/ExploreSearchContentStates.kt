package moe.ouom.neriplayer.ui.screen.tab.explore

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import moe.ouom.neriplayer.data.local.playlist.LocalPlaylistRepository
import moe.ouom.neriplayer.data.local.playlist.launchLocalPlaylistMutation
import moe.ouom.neriplayer.data.model.SongItem
import moe.ouom.neriplayer.ui.feedback.showNeriSnackbar
import moe.ouom.neriplayer.ui.haptic.HapticTextButton
import moe.ouom.neriplayer.ui.i18n.asString
import moe.ouom.neriplayer.ui.screen.playlist.FavoriteSongLookup
import moe.ouom.neriplayer.ui.viewmodel.tab.ExploreUiState
import moe.ouom.neriplayer.ui.viewmodel.tab.ExploreViewModel
import moe.ouom.neriplayer.ui.viewmodel.tab.QQMusicPlaylist
import moe.ouom.neriplayer.ui.viewmodel.tab.SearchSource
import moe.ouom.neriplayer.ui.viewmodel.tab.toQQMusicPlaylist
import moe.ouom.neriplayer.R as AppR
import moe.ouom.neriplayer.common.R as CoreCommonR

@Composable
internal fun rememberQqDiscoverFavoriteToggle(
    repo: LocalPlaylistRepository, localPlaylistsReady: Boolean, snackbarHostState: SnackbarHostState
): (SongItem, Boolean) -> Unit {
    val scope = rememberCoroutineScope()
    val favoriteAddedText = stringResource(CoreCommonR.string.favorite_added)
    val favoriteRemovedText = stringResource(CoreCommonR.string.favorite_removed)
    return toggle@ { song, isFavorite ->
        if (!localPlaylistsReady) return@toggle
        scope.launchLocalPlaylistMutation("toggleFavoriteFromQQMusicDiscover") {
            if (isFavorite) {
                repo.removeFromFavorites(song)
            } else {
                repo.addToFavorites(song)
            }
        }
        scope.launch {
            snackbarHostState.showNeriSnackbar(
                if (isFavorite) favoriteRemovedText else favoriteAddedText
            )
        }
    }
}

@Composable
internal fun QqMusicDiscoverPage(
    ui: ExploreUiState,
    vm: ExploreViewModel,
    onSongClick: (List<SongItem>, Int) -> Unit,
    favoriteSongLookup: FavoriteSongLookup,
    toggleQQMusicDiscoverFavorite: (SongItem, Boolean) -> Unit,
    showExploreSnackbar: (String) -> Unit,
    onQqMusicPlaylistClick: (QQMusicPlaylist) -> Unit,
    offlineMode: Boolean, gridState: LazyGridState, isTabletLayout: Boolean
) {
    if (!ui.isQQMusicLoggedIn) {
        Box(Modifier.fillMaxSize(), Alignment.Center) {
            Text(
                text = stringResource(AppR.string.qq_music_explore_login_hint),
                style = MaterialTheme.typography.bodyLarge
            )
        }
    } else {
        QQMusicExploreContent(
            state = ui.qqMusicDiscover,
            onRetry = { vm.loadQQMusicDiscover(force = true) },
            onSongClick = onSongClick,
            favoriteSongLookup = favoriteSongLookup,
            onFavoriteToggle = toggleQQMusicDiscoverFavorite,
            onShowSnackbar = showExploreSnackbar,
            onPlaylistClick = { playlist ->
                onQqMusicPlaylistClick(playlist.toQQMusicPlaylist())
            },
            offlineMode = offlineMode,
            gridState = gridState,
            isTabletLayout = isTabletLayout
        )
    }
}

@Composable
internal fun ExploreEmptySearchResults(
    ui: ExploreUiState,
    miniPlayerHeight: Dp,
    onLoadMore: () -> Unit
) {
    Box(
        Modifier
            .fillMaxSize()
            .padding(bottom = miniPlayerHeight),
        Alignment.Center
    ) {
        val loadError = ui.searchLoadMoreError
        when {
            ui.searchLoadingMore -> SearchLoadingMoreRow()
            loadError != null -> SearchLoadMoreErrorRow(loadError.asString(), onLoadMore)
            ui.searchHasMore -> HapticTextButton(onClick = onLoadMore) {
                Text(stringResource(CoreCommonR.string.youtube_creator_load_more))
            }
            else -> Text(stringResource(CoreCommonR.string.search_no_result))
        }
    }
}

@Composable
internal fun QqMusicSearchLoginHint(
    ui: ExploreUiState,
): Unit {
    if (ui.selectedSearchSource == SearchSource.QQ_MUSIC && !ui.isQQMusicLoggedIn) {
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(AppR.string.qq_music_explore_login_hint),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
internal fun ExploreSearchError(ui: ExploreUiState, miniPlayerHeight: Dp) {
    Box(
        Modifier
            .fillMaxSize()
            .padding(bottom = miniPlayerHeight),
        Alignment.Center
    ) {
        Text(ui.searchError!!.asString(), color = MaterialTheme.colorScheme.error)
    }
}
