## Brief: FIX9 - Sound and music: settings and an audio service (no audio files yet)

Owner: "add background music option, with settings and things, i will give music later (and feedback includes music cues too)." Read docs/reports/fidelity-parity-research.md section 2.8 (Sound). `AppSettings.soundEnabled` already exists in data/settings but nothing plays sound.

1. Settings: add `musicEnabled` (default false) and `musicVolume` / `effectsVolume` (Int 0-100, defaults 60 / 80) to AppSettings + DataStore (follow the existing keys pattern, with migration defaults). Settings screen: a "Sound" section with Sound effects switch + volume slider, Music switch + volume slider. Strings in a new strings_sound.xml.
2. Audio service behind an interface (`GameAudio`: playCue(cue: SoundCue), startMusic(), stopMusic(), setVolumes(...)) with a fake for tests and a real Android implementation: SoundPool for cues (max 6 streams, USAGE_GAME), MediaPlayer for one looping music track, audio focus handled (pause on loss, duck on transient loss), music paused when the app goes to background (ProcessLifecycle or Activity onStop - whichever is already available without a new library) and resumed on return.
3. `SoundCue` enum: TAP, PLACE, INVALID, UNDO, HINT, WIN, LOSE, MERGE, POUR, CARD_FLIP. Map each to an optional raw resource name (`sfx_tap`, ...) and music to `music_main`; if a resource does not exist yet, the call is a silent no-op (look it up with `resources.getIdentifier` once at startup and cache). Do not add any audio files.
4. Wire cues at the app level only where it is one line and safe: TAP from the shared press feedback is NOT in scope (another task owns components); WIN on the result screen appearing; HINT when a hint is used; UNDO on undo. Wire through the existing play callbacks in PlayScreen.kt / ResultScreen.kt, not inside games/**.
5. No new libraries (no Media3/ExoPlayer).

Owns: app/src/main/kotlin/com/datathecodie/witgrid/data/settings/**, a new package app/src/main/kotlin/com/datathecodie/witgrid/audio/**, ui/screens/settings/**, WitgridApp.kt (service creation only), ui/screens/play/PlayScreen.kt and ui/screens/result/ResultScreen.kt (one-line cue calls only), res/values/strings_sound.xml, tests.
Tests: settings round-trip for the new fields; cue resolution returns null for missing resources (fake resolver); volume mapping 0-100 -> 0f-1f.
