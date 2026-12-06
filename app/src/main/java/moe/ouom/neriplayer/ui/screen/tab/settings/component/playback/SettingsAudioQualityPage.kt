package moe.ouom.neriplayer.ui.screen.tab.settings.component.playback

import androidx.compose.runtime.*
import moe.ouom.neriplayer.ui.settings.route.AppPlaybackSettingsState
import moe.ouom.neriplayer.ui.settings.route.AppAudioQualitySettingsActions
import moe.ouom.neriplayer.ui.screen.tab.settings.playback.SettingsQualityPresentation

@Composable
internal fun SettingsAudioQualityPage(
    playbackState: AppPlaybackSettingsState,
    qualityActions: AppAudioQualitySettingsActions,
    qualityPresentation: SettingsQualityPresentation,
    settingsHighlightTargetId: String?,
    settingsHighlightPulse: Int,
    onSettingsHighlightFinished: () -> Unit
) {
    var showQualityDialog by remember { mutableStateOf(false) }
    var showQqMusicQualityDialog by remember { mutableStateOf(false) }
    var showYouTubeQualityDialog by remember { mutableStateOf(false) }
    var showBiliQualityDialog by remember { mutableStateOf(false) }
    var showMobileDataNeteaseQualityDialog by remember { mutableStateOf(false) }
    var showMobileDataQqMusicQualityDialog by remember { mutableStateOf(false) }
    var showMobileDataYouTubeQualityDialog by remember { mutableStateOf(false) }
    var showMobileDataBiliQualityDialog by remember { mutableStateOf(false) }
    SettingsAudioQualitySection(
        expanded = true,
        arrowRotation = 0f,
        onExpandedChange = {},
        showHeader = false,
        qualityLabel = qualityPresentation.neteaseLabel,
        preferredQuality = playbackState.defaultAudioQuality.preferredQuality,
        onQualityChange = qualityActions.onQualityChange,
        qqMusicQualityLabel = qualityPresentation.qqMusicLabel,
        qqMusicPreferredQuality =
            playbackState.defaultAudioQuality.qqMusicPreferredQuality,
        onQqMusicQualityChange = qualityActions.onQqMusicQualityChange,
        youtubeQualityLabel = qualityPresentation.youtubeLabel,
        youtubePreferredQuality = playbackState.defaultAudioQuality.youtubePreferredQuality,
        onYouTubeQualityChange = qualityActions.onYouTubeQualityChange,
        biliQualityLabel = qualityPresentation.biliLabel,
        biliPreferredQuality = playbackState.defaultAudioQuality.biliPreferredQuality,
        onBiliQualityChange = qualityActions.onBiliQualityChange,
        mobileDataFollowDefaultAudioQuality = playbackState.defaultAudioQuality.mobileDataFollowDefaultAudioQuality,
        onMobileDataFollowDefaultAudioQualityChange =
            qualityActions.onMobileDataFollowDefaultAudioQualityChange,
        mobileDataNeteaseQualityLabel = qualityPresentation.mobileNeteaseLabel,
        mobileDataNeteaseAudioQuality = qualityPresentation.mobileNeteaseValue,
        onMobileDataNeteaseAudioQualityChange =
            qualityActions.onMobileDataNeteaseAudioQualityChange,
        mobileDataQqMusicQualityLabel =
            qualityPresentation.mobileQqMusicLabel,
        mobileDataQqMusicAudioQuality =
            qualityPresentation.mobileQqMusicValue,
        onMobileDataQqMusicAudioQualityChange =
            qualityActions.onMobileDataQqMusicAudioQualityChange,
        mobileDataYouTubeQualityLabel = qualityPresentation.mobileYouTubeLabel,
        mobileDataYouTubeAudioQuality = qualityPresentation.mobileYouTubeValue,
        onMobileDataYouTubeAudioQualityChange =
            qualityActions.onMobileDataYouTubeAudioQualityChange,
        mobileDataBiliQualityLabel = qualityPresentation.mobileBiliLabel,
        mobileDataBiliAudioQuality = qualityPresentation.mobileBiliValue,
        onMobileDataBiliAudioQualityChange = qualityActions.onMobileDataBiliAudioQualityChange,
        showQualityDialog = showQualityDialog,
        onShowQualityDialogChange = { showQualityDialog = it },
        showQqMusicQualityDialog = showQqMusicQualityDialog,
        onShowQqMusicQualityDialogChange = {
            showQqMusicQualityDialog = it
        },
        showYouTubeQualityDialog = showYouTubeQualityDialog,
        onShowYouTubeQualityDialogChange = {
            showYouTubeQualityDialog = it
        },
        showBiliQualityDialog = showBiliQualityDialog,
        onShowBiliQualityDialogChange = { showBiliQualityDialog = it },
        showMobileDataNeteaseQualityDialog = showMobileDataNeteaseQualityDialog,
        onShowMobileDataNeteaseQualityDialogChange = {
            showMobileDataNeteaseQualityDialog = it
        },
        showMobileDataQqMusicQualityDialog =
            showMobileDataQqMusicQualityDialog,
        onShowMobileDataQqMusicQualityDialogChange = {
            showMobileDataQqMusicQualityDialog = it
        },
        showMobileDataYouTubeQualityDialog = showMobileDataYouTubeQualityDialog,
        onShowMobileDataYouTubeQualityDialogChange = {
            showMobileDataYouTubeQualityDialog = it
        },
        showMobileDataBiliQualityDialog = showMobileDataBiliQualityDialog,
        onShowMobileDataBiliQualityDialogChange = {
            showMobileDataBiliQualityDialog = it
        },
        highlightTargetId = settingsHighlightTargetId,
        highlightPulse = settingsHighlightPulse,
        onHighlightFinished = onSettingsHighlightFinished
    )
}
