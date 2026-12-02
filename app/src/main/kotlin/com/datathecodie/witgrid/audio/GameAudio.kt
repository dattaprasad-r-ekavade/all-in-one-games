package com.datathecodie.witgrid.audio

enum class SoundCue(val resourceName: String) {
    TAP("sfx_tap"),
    PLACE("sfx_place"),
    INVALID("sfx_invalid"),
    UNDO("sfx_undo"),
    HINT("sfx_hint"),
    WIN("sfx_win"),
    LOSE("sfx_lose"),
    MERGE("sfx_merge"),
    POUR("sfx_pour"),
    CARD_FLIP("sfx_card_flip"),
}

interface GameAudio {
    fun playCue(cue: SoundCue)
    fun startMusic()
    fun stopMusic()
    fun setVolumes(musicVolume: Float, effectsVolume: Float)
    fun setEnabled(effectsEnabled: Boolean, musicEnabled: Boolean)
}

fun interface RawResourceResolver {
    fun resolve(name: String): Int?
}

class CueResourceCache(private val resolver: RawResourceResolver) {
    private val resources = (SoundCue.entries.map { it.resourceName } + MUSIC_RESOURCE_NAME)
        .associateWith(resolver::resolve)

    fun cue(cue: SoundCue): Int? = resources[cue.resourceName]

    fun music(): Int? = resources[MUSIC_RESOURCE_NAME]

    companion object {
        const val MUSIC_RESOURCE_NAME = "music_main"
    }
}

fun volumeToGain(volume: Int): Float = volume.coerceIn(0, 100) / 100f

class FakeGameAudio : GameAudio {
    val playedCues = mutableListOf<SoundCue>()
    var musicPlaying: Boolean = false
        private set
    var musicVolume: Float = 0f
        private set
    var effectsVolume: Float = 0f
        private set
    var effectsEnabled: Boolean = true
        private set
    var musicEnabled: Boolean = false
        private set

    override fun playCue(cue: SoundCue) {
        if (effectsEnabled) playedCues += cue
    }

    override fun startMusic() {
        musicPlaying = musicEnabled
    }

    override fun stopMusic() {
        musicPlaying = false
    }

    override fun setVolumes(musicVolume: Float, effectsVolume: Float) {
        this.musicVolume = musicVolume.coerceIn(0f, 1f)
        this.effectsVolume = effectsVolume.coerceIn(0f, 1f)
    }

    override fun setEnabled(effectsEnabled: Boolean, musicEnabled: Boolean) {
        this.effectsEnabled = effectsEnabled
        this.musicEnabled = musicEnabled
        if (musicEnabled) startMusic() else stopMusic()
    }
}
