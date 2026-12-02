package com.datathecodie.witgrid.audio

import android.app.Activity
import android.app.Application
import android.os.Build
import android.os.Bundle
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.SoundPool
import com.datathecodie.witgrid.data.settings.AppSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

class AndroidGameAudio(
    context: Context,
    settings: Flow<AppSettings>,
) : GameAudio {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val resources = CueResourceCache(RawResourceResolver { name ->
        appContext.resources.getIdentifier(name, "raw", appContext.packageName).takeIf { it != 0 }
    })
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()
    private val soundPool = SoundPool.Builder()
        .setMaxStreams(MAX_CUE_STREAMS)
        .setAudioAttributes(attributes)
        .build()
    private val cueSamples = SoundCue.entries.mapNotNull { cue ->
        resources.cue(cue)?.let { resourceId -> cue to soundPool.load(appContext, resourceId, 1) }
    }.toMap()
    private var effectsEnabled = true
    private var musicEnabled = false
    private var musicVolume = DEFAULT_MUSIC_VOLUME
    private var effectsVolume = DEFAULT_EFFECTS_VOLUME
    private var musicRequested = false
    private var focusHeld = false
    private var focusInterrupted = false
    private var focusGain = 1f
    private var startedActivities = 0
    private var player: MediaPlayer? = null
    private val focusListener = AudioManager.OnAudioFocusChangeListener(::onAudioFocusChange)

    // AudioFocusRequest exists only from API 26; minSdk is 24, so older phones use the stream-based call.
    private val focusRequest: AudioFocusRequest? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(attributes)
                .setOnAudioFocusChangeListener(focusListener)
                .build()
        } else {
            null
        }

    private val activityCallbacks = object : Application.ActivityLifecycleCallbacks {
        override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
        override fun onActivityResumed(activity: Activity) = Unit
        override fun onActivityPaused(activity: Activity) = Unit
        override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
        override fun onActivityDestroyed(activity: Activity) = Unit

        override fun onActivityStarted(activity: Activity) {
            startedActivities += 1
            if (startedActivities == 1 && musicRequested) startMusic()
        }

        override fun onActivityStopped(activity: Activity) {
            startedActivities = (startedActivities - 1).coerceAtLeast(0)
            if (startedActivities == 0) {
                pauseMusic()
                abandonFocus()
            }
        }
    }

    init {
        (appContext as? Application)?.registerActivityLifecycleCallbacks(activityCallbacks)
        scope.launch {
            settings.collect { current ->
                setVolumes(volumeToGain(current.musicVolume), volumeToGain(current.effectsVolume))
                setEnabled(current.soundEnabled, current.musicEnabled)
            }
        }
    }

    override fun playCue(cue: SoundCue) {
        if (!effectsEnabled) return
        val sample = cueSamples[cue] ?: return
        soundPool.play(sample, effectsVolume, effectsVolume, 1, 0, cue.pitch())
    }

    override fun startMusic() {
        musicRequested = true
        if (!musicEnabled || !isForeground() || focusInterrupted) return
        val track = player ?: createMusicPlayer()?.also { player = it } ?: return
        if (!requestFocus()) return
        runCatching {
            applyMusicVolume()
            if (!track.isPlaying) track.start()
        }
    }

    override fun stopMusic() {
        musicRequested = false
        pauseMusic()
        abandonFocus()
    }

    override fun setVolumes(musicVolume: Float, effectsVolume: Float) {
        this.musicVolume = musicVolume.coerceIn(0f, 1f)
        this.effectsVolume = effectsVolume.coerceIn(0f, 1f)
        applyMusicVolume()
    }

    override fun setEnabled(effectsEnabled: Boolean, musicEnabled: Boolean) {
        this.effectsEnabled = effectsEnabled
        if (this.musicEnabled == musicEnabled) return
        this.musicEnabled = musicEnabled
        if (musicEnabled) startMusic() else stopMusic()
    }

    private fun createMusicPlayer(): MediaPlayer? {
        val resourceId = resources.music() ?: return null
        return runCatching {
            MediaPlayer.create(appContext, resourceId)?.apply {
                isLooping = true
                setVolume(musicVolume, musicVolume)
            }
        }.getOrNull()
    }

    private fun requestFocus(): Boolean {
        if (focusHeld) return true
        val result = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && focusRequest != null) {
            audioManager.requestAudioFocus(focusRequest)
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(focusListener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN)
        }
        focusHeld = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        return focusHeld
    }

    private fun abandonFocus() {
        val hadFocus = focusHeld
        focusHeld = false
        focusInterrupted = false
        focusGain = 1f
        if (hadFocus) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && focusRequest != null) {
                audioManager.abandonAudioFocusRequest(focusRequest)
            } else {
                @Suppress("DEPRECATION")
                audioManager.abandonAudioFocus(focusListener)
            }
        }
    }

    private fun onAudioFocusChange(change: Int) {
        if (!focusHeld) return
        when (change) {
            AudioManager.AUDIOFOCUS_GAIN -> {
                focusInterrupted = false
                focusGain = 1f
                applyMusicVolume()
                if (musicRequested && isForeground()) startMusic()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                focusGain = DUCK_GAIN
                applyMusicVolume()
            }
            AudioManager.AUDIOFOCUS_LOSS -> {
                pauseMusic()
                abandonFocus()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                focusInterrupted = true
                pauseMusic()
            }
        }
    }

    private fun applyMusicVolume() {
        val volume = musicVolume * focusGain
        player?.setVolume(volume, volume)
    }

    private fun pauseMusic() {
        runCatching {
            player?.let { if (it.isPlaying) it.pause() }
        }
    }

    private fun isForeground(): Boolean = startedActivities > 0

    fun release() {
        (appContext as? Application)?.unregisterActivityLifecycleCallbacks(activityCallbacks)
        stopMusic()
        player?.release()
        player = null
        soundPool.release()
        scope.cancel()
    }

    private fun SoundCue.pitch(): Float = if (this == SoundCue.MERGE) MERGE_PITCH else 1f

    private companion object {
        const val MAX_CUE_STREAMS = 6
        const val DUCK_GAIN = 0.3f
        const val MERGE_PITCH = 1.05f
        const val DEFAULT_MUSIC_VOLUME = 0.6f
        const val DEFAULT_EFFECTS_VOLUME = 0.8f
    }
}
