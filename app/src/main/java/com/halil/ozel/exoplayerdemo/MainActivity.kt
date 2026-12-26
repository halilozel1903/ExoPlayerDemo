package com.halil.ozel.exoplayerdemo

import android.app.PictureInPictureParams
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.annotation.OptIn
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.exoplayer.analytics.PlaybackStats
import androidx.media3.exoplayer.analytics.PlaybackStatsListener
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.upstream.CmcdConfiguration
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.session.MediaSession
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.SubtitleView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.halil.ozel.exoplayerdemo.databinding.ActivityMainBinding
import java.util.UUID

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private var player: ExoPlayer? = null
    private var mediaSession: MediaSession? = null
    private var playbackPosition = 0L
    private var mediaItemIndex = 0
    private var playWhenReady = true
    private var playbackSpeed = PlaybackSpeed.NORMAL
    private var isMuted = false
    private var repeatMode = Player.REPEAT_MODE_OFF
    private var shuffleModeEnabled = false
    private var resizeMode = ResizeModeCycle.FIT
    private val cmcdSessionId: String = UUID.randomUUID().toString()

    private val trackSelectionHelper = TrackSelectionHelper(this) { player }

    private val playerListener = object : Player.Listener {
        override fun onPlayerError(error: PlaybackException) {
            showPlaybackError(error)
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) = updatePipParams(isPlaying)

        // The settings menu of the player view changes the speed too.
        override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
            playbackSpeed = playbackParameters.speed
            updateSpeedText()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_READY || playbackState == Player.STATE_BUFFERING) {
                hidePlaybackError()
            }
        }

        override fun onMediaItemTransition(
            mediaItem: MediaItem?,
            reason: Int,
        ) {
            hidePlaybackError()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // The app is always dark, so the icons of the system bars are always light.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        savedInstanceState?.let(::restorePlayback)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            view.updatePadding(bars.left, bars.top, bars.right, bars.bottom)
            WindowInsetsCompat.CONSUMED
        }
        setupSpeedControls()
        setupMuteControl()
        setupPipControl()
        setupStreamAndTrackControls()
        setupRetryControl()
        setupResizeControl()
        applySubtitleStyle()
        updateLayout(resources.configuration)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        updateLayout(newConfig)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        rememberPlayback()
        outState.putInt(KEY_ITEM, mediaItemIndex)
        outState.putLong(KEY_POSITION, playbackPosition)
        outState.putBoolean(KEY_PLAY, playWhenReady)
        outState.putFloat(KEY_SPEED, playbackSpeed)
        outState.putBoolean(KEY_MUTED, isMuted)
        outState.putInt(KEY_REPEAT, repeatMode)
        outState.putBoolean(KEY_SHUFFLE, shuffleModeEnabled)
        outState.putInt(KEY_RESIZE, resizeMode)
    }

    private fun restorePlayback(state: Bundle) {
        mediaItemIndex = state.getInt(KEY_ITEM)
        playbackPosition = state.getLong(KEY_POSITION)
        playWhenReady = state.getBoolean(KEY_PLAY)
        playbackSpeed = state.getFloat(KEY_SPEED)
        isMuted = state.getBoolean(KEY_MUTED)
        repeatMode = state.getInt(KEY_REPEAT)
        shuffleModeEnabled = state.getBoolean(KEY_SHUFFLE)
        resizeMode = state.getInt(KEY_RESIZE)
    }

    override fun onStart() {
        super.onStart()
        initializePlayer()
    }

    override fun onStop() {
        super.onStop()
        if (!isInPictureInPictureMode) {
            releasePlayer()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        releasePlayer()
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        // Android 12 and newer do this by themselves, see updatePipParams().
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S && player?.isPlaying == true) enterPipMode()
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        onPipModeChanged(isInPictureInPictureMode)
    }

    @OptIn(UnstableApi::class)
    private fun initializePlayer() {
        if (player != null) {
            return
        }

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        val mediaSourceFactory = DefaultMediaSourceFactory(this)
            .setCmcdConfigurationFactory { mediaItem ->
                CmcdConfiguration(
                    cmcdSessionId,
                    mediaItem.mediaId,
                    object : CmcdConfiguration.RequestConfig {},
                )
            }
            .setLoadErrorHandlingPolicy(
                DefaultLoadErrorHandlingPolicy(MIN_LOADABLE_RETRY_COUNT),
            )

        val exoPlayer = ExoPlayer.Builder(this)
            .setSeekBackIncrementMs(SEEK_INCREMENT_MS)
            .setSeekForwardIncrementMs(SEEK_INCREMENT_MS)
            .setMediaSourceFactory(mediaSourceFactory)
            .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()

        val statsListener = PlaybackStatsListener(/* keepHistory = */ false, /* callback = */ null)
        exoPlayer.addAnalyticsListener(statsListener)
        exoPlayer.addAnalyticsListener(object : AnalyticsListener {
            override fun onEvents(player: Player, events: AnalyticsListener.Events) {
                updateStatsOverlay(statsListener.combinedPlaybackStats)
            }
        })

        exoPlayer.playWhenReady = playWhenReady
        exoPlayer.setPlaybackSpeed(playbackSpeed)
        exoPlayer.volume = if (isMuted) 0f else 1f
        exoPlayer.repeatMode = repeatMode
        exoPlayer.shuffleModeEnabled = shuffleModeEnabled
        exoPlayer.setMediaItems(DemoStreams.mediaItems(), mediaItemIndex, playbackPosition)
        exoPlayer.addListener(playerListener)
        exoPlayer.prepare()

        mediaSession = MediaSession.Builder(this, exoPlayer).build()
        binding.playerView.player = exoPlayer
        binding.playerView.resizeMode = resizeMode
        player = exoPlayer
        updateStatsOverlay(statsListener.combinedPlaybackStats)
    }

    @OptIn(UnstableApi::class)
    private fun updateStatsOverlay(stats: PlaybackStats) {
        binding.statsText.text = PlaybackStatsText.format(
            playTimeMs = stats.totalPlayTimeMs,
            meanVideoBitrateBps = stats.meanVideoFormatBitrate,
            droppedFrames = stats.totalDroppedFrames,
            meanBandwidthBps = stats.meanBandwidth,
        )
    }

    private fun setupSpeedControls() {
        binding.increaseSpeedButton.setOnClickListener { changePlaybackSpeed(PlaybackSpeed.faster(playbackSpeed)) }
        binding.decreaseSpeedButton.setOnClickListener { changePlaybackSpeed(PlaybackSpeed.slower(playbackSpeed)) }
        updateSpeedText()
    }

    private fun setupMuteControl() {
        binding.muteToggleButton.setOnClickListener {
            isMuted = !isMuted
            player?.volume = if (isMuted) 0f else 1f
            updateMuteButton()
        }
        updateMuteButton()
    }

    private fun setupPipControl() {
        binding.pipButton.isEnabled = packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
        binding.pipButton.setOnClickListener { enterPipMode() }
    }

    private fun setupStreamAndTrackControls() {
        binding.streamButton.setOnClickListener { showStreamPicker() }
        binding.videoTracksButton.setOnClickListener { trackSelectionHelper.showVideoTracks() }
        binding.audioTracksButton.setOnClickListener { trackSelectionHelper.showAudioTracks() }
        binding.textTracksButton.setOnClickListener { trackSelectionHelper.showTextTracks() }
    }

    private fun setupRetryControl() {
        binding.retryButton.setOnClickListener {
            hidePlaybackError()
            player?.prepare()
            player?.play()
        }
    }

    private fun showStreamPicker() {
        val player = player ?: return
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.choose_stream)
            .setItems(DemoStreams.titles()) { _, which ->
                player.seekTo(which, 0L)
                player.prepare()
                player.play()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun showPlaybackError(error: PlaybackException) {
        binding.errorMessage.text = getString(
            R.string.playback_error,
            "${error.errorCodeName}: ${error.message}",
        )
        binding.errorContainer.isVisible = true
    }

    private fun hidePlaybackError() {
        binding.errorContainer.isVisible = false
    }

    @OptIn(UnstableApi::class)
    private fun setupResizeControl() {
        binding.resizeButton.setOnClickListener {
            resizeMode = ResizeModeCycle.next(binding.playerView.resizeMode)
            binding.playerView.resizeMode = resizeMode
            updateResizeButton()
        }
        updateResizeButton()
    }

    private fun updateResizeButton() {
        binding.resizeButton.setText(ResizeModeCycle.labelRes(resizeMode))
    }

    @OptIn(UnstableApi::class)
    private fun applySubtitleStyle() {
        binding.playerView.subtitleView?.apply {
            setStyle(
                CaptionStyleCompat(
                    Color.WHITE,
                    Color.TRANSPARENT,
                    Color.TRANSPARENT,
                    CaptionStyleCompat.EDGE_TYPE_OUTLINE,
                    Color.BLACK,
                    /* typeface = */ null,
                )
            )
            setFractionalTextSize(SubtitleView.DEFAULT_TEXT_SIZE_FRACTION * 1.2f)
            setBottomPaddingFraction(0.08f)
        }
    }

    private fun changePlaybackSpeed(speed: Float) {
        playbackSpeed = speed
        player?.setPlaybackSpeed(playbackSpeed)
        updateSpeedText()
    }

    private fun updateSpeedText() {
        binding.textSpeed.text = getString(R.string.speed_format, playbackSpeed)
    }

    private fun updateMuteButton() {
        binding.muteToggleButton.setText(if (isMuted) R.string.unmute else R.string.mute)
    }

    private fun enterPipMode() {
        if (!binding.pipButton.isEnabled) return
        enterPictureInPictureMode(pipParams(isPlaying = false))
    }

    /** A video that plays follows the user to the home screen. A paused one doesn't. */
    private fun updatePipParams(isPlaying: Boolean) {
        if (binding.pipButton.isEnabled) setPictureInPictureParams(pipParams(isPlaying))
    }

    private fun pipParams(isPlaying: Boolean): PictureInPictureParams {
        val video = Rect().also(binding.playerView::getGlobalVisibleRect)
        return PictureInPictureParams.Builder()
            .setAspectRatio(Rational(16, 9))
            .setSourceRectHint(video)
            .apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) setAutoEnterEnabled(isPlaying)
            }
            .build()
    }

    @OptIn(UnstableApi::class)
    private fun onPipModeChanged(isInPictureInPictureMode: Boolean) {
        binding.playerView.useController = !isInPictureInPictureMode
        binding.statsText.isVisible = !isInPictureInPictureMode
        updateLayout(resources.configuration)
        if (isInPictureInPictureMode) {
            hidePlaybackError()
        }
    }

    /** The video fills the screen when the phone is turned. The buttons come back in portrait. */
    private fun updateLayout(configuration: Configuration) {
        val fullScreen = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        binding.playbackControls.isVisible = !fullScreen && !isInPictureInPictureMode
        WindowCompat.getInsetsController(window, binding.root).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (fullScreen) hide(WindowInsetsCompat.Type.systemBars()) else show(WindowInsetsCompat.Type.systemBars())
        }
    }

    private fun rememberPlayback() {
        player?.let { exoPlayer ->
            playbackPosition = exoPlayer.currentPosition
            mediaItemIndex = exoPlayer.currentMediaItemIndex
            playWhenReady = exoPlayer.playWhenReady
            repeatMode = exoPlayer.repeatMode
            shuffleModeEnabled = exoPlayer.shuffleModeEnabled
        }
    }

    private fun releasePlayer() {
        player?.let { exoPlayer ->
            rememberPlayback()
            exoPlayer.removeListener(playerListener)
            binding.playerView.player = null
            mediaSession?.release()
            mediaSession = null
            exoPlayer.release()
        }
        player = null
    }

    companion object {
        private const val SEEK_INCREMENT_MS = 15_000L
        private const val MIN_LOADABLE_RETRY_COUNT = 6
        private const val KEY_ITEM = "item"
        private const val KEY_POSITION = "position"
        private const val KEY_PLAY = "play"
        private const val KEY_SPEED = "speed"
        private const val KEY_MUTED = "muted"
        private const val KEY_REPEAT = "repeat"
        private const val KEY_SHUFFLE = "shuffle"
        private const val KEY_RESIZE = "resize"
    }
}
