@file:androidx.annotation.OptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])

package moe.ouom.neriplayer.core.player.url

import moe.ouom.neriplayer.data.model.server.isServerSong

import moe.ouom.neriplayer.core.player.host.PlayerDependencies
import moe.ouom.neriplayer.core.player.network.holdPlaybackForNetworkIfOffline
import moe.ouom.neriplayer.core.player.network.isPlaybackNetworkUsable
import moe.ouom.neriplayer.core.player.host.PlayerDownloadAccess
import moe.ouom.neriplayer.core.player.runtime.source.retrySongUrlResolution

import moe.ouom.neriplayer.core.player.runtime.source.SONG_URL_RESOLUTION_RETRY_COUNT

import moe.ouom.neriplayer.data.identity.sameIdentityAs
import moe.ouom.neriplayer.data.identity.stableKey

import android.net.Uri
import android.os.SystemClock
import androidx.core.net.toUri
import androidx.media3.common.PlaybackException
import androidx.media3.common.util.StuckPlayerException
import androidx.media3.datasource.cache.ContentMetadata
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import moe.ouom.neriplayer.common.R as CoreCommonR
import moe.ouom.neriplayer.data.model.bilibili.skip.BiliSponsorBlockTarget
import moe.ouom.neriplayer.platform.bilibili.playback.resolver.resolveBiliSong
import moe.ouom.neriplayer.core.player.PlayerManager
import moe.ouom.neriplayer.core.player.media.PlaybackMediaItemFactory
import moe.ouom.neriplayer.data.model.playback.storage.PlayerLocalPlaybackResolution as LocalPlaybackReferenceResolution
import moe.ouom.neriplayer.core.player.lifecycle.updateAudioOffloadPreferences
import moe.ouom.neriplayer.data.model.playback.PlaybackAudioInfo
import moe.ouom.neriplayer.data.model.playback.PlaybackAudioSource
import moe.ouom.neriplayer.data.model.playback.deriveCodecLabel
import moe.ouom.neriplayer.data.model.playback.PlayerEvent
import moe.ouom.neriplayer.data.model.playback.SongUrlResult
import moe.ouom.neriplayer.core.player.policy.audio.mergeLocalPlaybackAudioInfoWithRemoteQuality
import moe.ouom.neriplayer.data.model.playback.PlaybackCommandSource
import moe.ouom.neriplayer.core.player.runtime.refresh.RefreshDeferredCompletion
import moe.ouom.neriplayer.core.player.runtime.refresh.RefreshRequestHandle
import moe.ouom.neriplayer.core.player.runtime.refresh.RefreshRequestSemantics
import moe.ouom.neriplayer.core.player.runtime.refresh.RefreshResolverSideEffects
import moe.ouom.neriplayer.core.player.runtime.refresh.RefreshResultSideEffects
import moe.ouom.neriplayer.core.player.runtime.refresh.RefreshResultKind
import moe.ouom.neriplayer.core.player.runtime.refresh.RefreshSideEffectGate
import moe.ouom.neriplayer.core.player.policy.command.resolvePlaybackStartPlan
import moe.ouom.neriplayer.core.player.runtime.refresh.resolveRefreshApplyAction
import moe.ouom.neriplayer.core.player.runtime.refresh.resolveRefreshedMediaStartPosition
import moe.ouom.neriplayer.core.player.runtime.refresh.shouldApplyRefreshResult
import moe.ouom.neriplayer.core.player.runtime.refresh.YouTubePlaybackRecoveryStrategy
import moe.ouom.neriplayer.core.player.playback.advanceAfterPlaybackFailure
import moe.ouom.neriplayer.core.player.playback.BiliSponsorBlockPlaybackController
import moe.ouom.neriplayer.core.player.playback.BiliVideoSkipPlaybackController
import moe.ouom.neriplayer.core.player.playback.preparePlayerForManagedStart
import moe.ouom.neriplayer.core.player.playback.startProgressUpdates
import moe.ouom.neriplayer.core.player.prefetch.consumeGenericUrlPrefetch
import moe.ouom.neriplayer.core.player.quality.effectiveBiliQuality
import moe.ouom.neriplayer.core.player.quality.effectiveNeteaseQuality
import moe.ouom.neriplayer.core.player.quality.effectiveYouTubeQuality
import moe.ouom.neriplayer.core.player.quality.effectiveQqMusicQuality
import moe.ouom.neriplayer.platform.netease.api.playback.parser.NeteasePlaybackResponseParser
import moe.ouom.neriplayer.core.player.resolver.netease.tryResolveNeteaseAutoBiliSource
import moe.ouom.neriplayer.core.player.resolver.netease.tryResolveNeteaseMatchedLocalSource
import moe.ouom.neriplayer.core.player.resolver.netease.tryResolveQqMusicAutoBiliSource
import moe.ouom.neriplayer.core.player.watchdog.configureActivePlaybackCandidates
import moe.ouom.neriplayer.core.player.watchdog.currentPlaybackCandidate
import moe.ouom.neriplayer.core.player.watchdog.resetPlaybackProgressAdvanceBaseline
import moe.ouom.neriplayer.core.player.watchdog.schedulePlaybackStartupWatchdog
import moe.ouom.neriplayer.data.model.bilibili.playback.BiliAudioStreamInfo
import moe.ouom.neriplayer.data.model.qqmusic.library.QQMusicAudioStream
import moe.ouom.neriplayer.data.model.bilibili.skip.BiliVideoSkipTarget
import moe.ouom.neriplayer.platform.youtube.api.transport.extractYouTubeMusicVideoId
import moe.ouom.neriplayer.data.model.SongItem
import moe.ouom.neriplayer.common.logging.NPLogger
import moe.ouom.neriplayer.common.logging.playbackLogReference
import moe.ouom.neriplayer.data.local.media.LocalSongSupport
import moe.ouom.neriplayer.data.local.media.source.ResolvedLocalMediaSource
import moe.ouom.neriplayer.data.model.stableKey
import moe.ouom.neriplayer.data.ltw.mapping.MAX_LISTEN_TOGETHER_STREAM_URL_CANDIDATES
import moe.ouom.neriplayer.core.player.ltw.toListenTogetherTrackOrNull
import moe.ouom.neriplayer.data.ltw.mapping.trustedListenTogetherStreamUrls
import moe.ouom.neriplayer.data.ltw.playback.shouldPreferListenTogetherSourceBeforeNeteaseFallback
import moe.ouom.neriplayer.data.ltw.playback.shouldSuppressListenTogetherResolverError
import moe.ouom.neriplayer.common.coroutines.runCatchingNonCancellation
import java.io.File
import kotlin.time.Duration.Companion.milliseconds

internal suspend fun PlayerManager.getQQMusicAudioUrl(
    song: SongItem,
    suppressError: Boolean = false,
    sideEffects: RefreshResolverSideEffects = RefreshResolverSideEffects()
): SongUrlResult = withContext(Dispatchers.IO) {
    val songMid = song.audioId?.trim()?.takeIf(String::isNotBlank)
    if (songMid == null) {
        if (!suppressError) {
            sideEffects.emitError {
                postPlayerEvent(
                    PlayerEvent.ShowError(getLocalizedString(CoreCommonR.string.error_no_play_url))
                )
            }
        }
        return@withContext SongUrlResult.Failure
    }
    try {
        val preferredQuality = trafficAwarePlaybackQuality.effectiveQqMusicQuality()
        val stream = qqMusicClient.getPlaybackStream(
            songMid = songMid,
            mediaMid = song.subAudioId,
            preferredQuality = preferredQuality
        )
        if (stream.qualityKey != preferredQuality) {
            NPLogger.w(
                "NERI-PlayerManager",
                "QQ Music stream quality fallback: mid=$songMid, preferred=$preferredQuality, resolved=${stream.qualityKey}"
            )
        }
        val result = SongUrlResult.Success(
            url = stream.url,
            candidateUrls = stream.candidateUrls,
            durationMs = song.durationMs.takeIf { it > 0L },
            mimeType = stream.mimeType,
            noticeMessage = if (stream.isPreviewClip) {
                getLocalizedString(CoreCommonR.string.player_qq_music_preview_only)
            } else {
                null
            },
            expectedContentLength = stream.contentLength,
            audioInfo = buildQqMusicPlaybackAudioInfo(stream) { getLocalizedString(it) },
            representationIdentity = "qqmusic-$songMid-${stream.qualityKey}",
            isPreviewClip = stream.isPreviewClip
        )
        if (stream.isPreviewClip && qqMusicAutoSourceSwitchEnabled) {
            neteaseFallbackResolver.tryResolveQqMusicAutoBiliSource(song)?.let {
                return@withContext it
            }
        }
        return@withContext result
    } catch (error: Exception) {
        if (error is CancellationException) throw error
        NPLogger.e("NERI-PlayerManager", "Failed to get QQ Music play url: mid=$songMid", error)
        if (qqMusicAutoSourceSwitchEnabled) {
            neteaseFallbackResolver.tryResolveQqMusicAutoBiliSource(song)?.let {
                return@withContext it
            }
        }
        if (!suppressError && isPlaybackNetworkUsable(application)) {
            sideEffects.emitError {
                postPlayerEvent(
                    PlayerEvent.ShowError(
                        getLocalizedString(
                            CoreCommonR.string.player_playback_url_error_detail,
                            error.message.orEmpty()
                        )
                    )
                )
            }
        }
        SongUrlResult.Failure
    }
}

private fun buildQqMusicPlaybackAudioInfo(
    stream: QQMusicAudioStream,
    getLocalizedString: (Int) -> String
): PlaybackAudioInfo {
    val qualityKey = stream.qualityKey.trim().lowercase().ifBlank { "exhigh" }
    return PlaybackAudioInfo(
        source = PlaybackAudioSource.QQ_MUSIC,
        qualityKey = qualityKey,
        qualityLabel = qualityLabelForQqMusic(qualityKey, getLocalizedString),
        qualityOptions = buildQqMusicQualityOptions(getLocalizedString),
        codecLabel = deriveCodecLabel(stream.mimeType),
        mimeType = stream.mimeType
    )
}

