package moe.ouom.neriplayer.ui.screen.host

import moe.ouom.neriplayer.core.di.AppContainer
import moe.ouom.neriplayer.platform.youtube.api.transport.stableYouTubeMusicId

internal fun recordHostPlaylistOpen(id: Long, name: String, picUrl: String?, trackCount: Int, source: String) {
    AppContainer.launchBackgroundIo {
        AppContainer.playlistUsageRepo.recordOpen(id = id, name = name, picUrl = picUrl, trackCount = trackCount, source = source)
    }
}

@androidx.compose.runtime.Composable
internal fun HostQqMusicPlaylist(
    playlist: moe.ouom.neriplayer.ui.viewmodel.tab.QQMusicPlaylist,
    onBack: () -> Unit,
    onSongClick: (List<moe.ouom.neriplayer.data.model.SongItem>, Int) -> Unit,
    offlineMode: Boolean
) {
    moe.ouom.neriplayer.ui.screen.playlist.QQMusicPlaylistDetailScreen(
        playlist = playlist, onBack = onBack, onSongClick = onSongClick, offlineMode = offlineMode
    )
}

internal fun recordHostYouTubePlaylistOpen(pl: moe.ouom.neriplayer.ui.viewmodel.tab.YouTubeMusicPlaylist) {
    AppContainer.launchBackgroundIo {
        AppContainer.playlistUsageRepo.recordOpen(
            id = stableYouTubeMusicId(
                pl.playlistId.ifBlank { pl.browseId }
            ),
            name = pl.title,
            picUrl = pl.coverUrl,
            trackCount = pl.trackCount,
            source = "youtubeMusic",
            browseId = pl.browseId,
            playlistId = pl.playlistId
        )
    }
}
