@file:androidx.annotation.OptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])

package moe.ouom.neriplayer.core.player.url.resolve

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import moe.ouom.neriplayer.common.R as CoreCommonR
import moe.ouom.neriplayer.common.logging.NPLogger
import moe.ouom.neriplayer.core.player.lifecycle.runtime.PlayerEngineHandles
import moe.ouom.neriplayer.core.player.preferences.PlayerPreferencesOwner
import moe.ouom.neriplayer.core.player.quality.TrafficAwarePlaybackQuality
import moe.ouom.neriplayer.core.player.resolver.netease.NeteaseFallbackResolver
import moe.ouom.neriplayer.core.player.network.isPlaybackNetworkUsable
import moe.ouom.neriplayer.core.player.runtime.refresh.RefreshResolverSideEffects
import moe.ouom.neriplayer.core.player.url.*
import moe.ouom.neriplayer.data.model.SongItem
import moe.ouom.neriplayer.data.model.playback.*
import moe.ouom.neriplayer.data.model.qqmusic.library.QQMusicAudioStream
import moe.ouom.neriplayer.platform.qqmusic.api.client.QQMusicClient

internal class QQMusicPlaybackUrls(
    private val engine: PlayerEngineHandles,
    private val playerPreferences: PlayerPreferencesOwner,
    private val qqMusicClient: () -> QQMusicClient,
    private val trafficAwarePlaybackQuality: TrafficAwarePlaybackQuality,
    private val neteaseFallbackResolver: NeteaseFallbackResolver,
    private val events: PlaybackUrlEventsPort
) {
    internal suspend fun getQQMusicAudioUrl(
        song: SongItem,
        suppressError: Boolean = false,
        sideEffects: RefreshResolverSideEffects = RefreshResolverSideEffects()
    ): SongUrlResult = withContext(Dispatchers.IO) {
        val songMid = song.audioId?.trim()?.takeIf(String::isNotBlank)
        if (songMid == null) {
            if (!suppressError) {
                sideEffects.emitError {
                    events.postPlayerEvent(
                        PlayerEvent.ShowError(events.getLocalizedString(CoreCommonR.string.error_no_play_url))
                    )
                }
            }
            return@withContext SongUrlResult.Failure
        }
        try {
            val preferredQuality = trafficAwarePlaybackQuality.effectiveQqMusicQuality()
            val stream = qqMusicClient().getPlaybackStream(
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
                    events.getLocalizedString(CoreCommonR.string.player_qq_music_preview_only)
                } else {
                    null
                },
                expectedContentLength = stream.contentLength,
                audioInfo = buildQqMusicPlaybackAudioInfo(stream) { events.getLocalizedString(it) },
                representationIdentity = "qqmusic-$songMid-${stream.qualityKey}",
                isPreviewClip = stream.isPreviewClip
            )
            if (stream.isPreviewClip && playerPreferences.quality.qqMusicAutoSourceSwitchEnabled) {
                neteaseFallbackResolver.tryResolveQqMusicAutoBiliSource(song)?.let {
                    return@withContext it
                }
            }
            return@withContext result
        } catch (error: Exception) {
            if (error is CancellationException) throw error
            NPLogger.e("NERI-PlayerManager", "Failed to get QQ Music play url: mid=$songMid", error)
            if (playerPreferences.quality.qqMusicAutoSourceSwitchEnabled) {
                neteaseFallbackResolver.tryResolveQqMusicAutoBiliSource(song)?.let {
                    return@withContext it
                }
            }
            if (!suppressError && isPlaybackNetworkUsable(engine.application)) {
                sideEffects.emitError {
                    events.postPlayerEvent(
                        PlayerEvent.ShowError(
                            events.getLocalizedString(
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


    internal suspend fun resolveQQMusicListenTogetherShareableStreams(
        song: SongItem
    ): ShareableListenTogetherStreamResolution = withContext(Dispatchers.IO) {
        val songMid = song.audioId?.trim()?.takeIf(String::isNotBlank)
            ?: return@withContext ShareableListenTogetherStreamResolution(emptyList(), false)
        val quality = trafficAwarePlaybackQuality.effectiveQqMusicQuality()
        val stream = try {
            qqMusicClient().getPlaybackStream(
                songMid = songMid,
                mediaMid = song.subAudioId,
                preferredQuality = quality
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            return@withContext ShareableListenTogetherStreamResolution(emptyList(), false)
        }
        val streamUrls = (listOf(stream.url) + stream.candidateUrls)
            .filter(::isDirectStreamUrl)
            .distinct()
            .take(moe.ouom.neriplayer.data.ltw.mapping.MAX_LISTEN_TOGETHER_STREAM_URL_CANDIDATES)
            .map { streamUrl ->
                decorateListenTogetherStreamUrl(
                    streamUrl = streamUrl,
                    source = PlaybackAudioSource.QQ_MUSIC,
                    qualityKey = stream.qualityKey
                )
            }
        ShareableListenTogetherStreamResolution(
            streamUrls = streamUrls,
            isPreviewOnly = stream.isPreviewClip
        )
    }


}
