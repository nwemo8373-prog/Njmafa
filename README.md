# NAJM MUSIC — نجم ميوزيك

**AI Premium Music Player & Audio Studio** (Kotlin + Jetpack Compose + Material 3 + Media3)

## Features

- **Offline Music Library**: MediaStore + Storage Access Framework (SAF) supporting MP3, WAV, FLAC, AAC, M4A, OGG, and OPUS; Artists, Albums, Folders, Recent, Most Played, Favorites, Playlists, Quick Search, Queue, Shuffle/Repeat, and Last-Position Resumption.
- **Now Playing**: Dynamic `Palette` ambient backgrounds, 3D tilt cover art, live FFT/playback spectrum visualizer, playback speed (0.5x–2.0x), sleep timer, and queue manager.
- **NAJM AI STUDIO (Stem Separation)**:
  - **On-Device Offline Mode**: Uses `onnxruntime-android` (`OrtEnvironment`/`OrtSession`) with `MediaCodec` PCM decoding and hardware RAM/ABI verification. Import a compatible Demucs ONNX model (`htdemucs_4s.onnx` with `[1, 2, T]` stereo input and `[1, 4, 2, T]` stems output) directly in AI Studio. No fake stems are ever generated if a model is missing.
  - **Cloud Backend Mode**: Real Retrofit/OkHttp integration with `backend/` (FastAPI + official `demucs` `htdemucs` model). Requires explicit user upload consent.
- **NAJM DRUM STUDIO & Beat Maker**: 9 velocity-ready pads (`SoundPool`), 6 synthesized kits (including Arabic Percussion & Oriental Drums), SAF custom sample import, and 16-step BPM sequencer with Room persistence.
- **Audio Equalizer DSP**: Hardware `Equalizer`, `BassBoost`, `Virtualizer`, `LoudnessEnhancer`, stereo balance, safe volume limiter, and 9 presets (including Arabic Music).
- **Synchronized LRC Lyrics & Karaoke**: Timestamped `.lrc` parser, fullscreen mode, explicit-consent `RECORD_AUDIO` mic capture, and dual-track PCM vocal mixer.
- **Bluetooth, Lock Screen & Notifications**: Media3 `MediaSessionService` with `foregroundServiceType="mediaPlayback"`, AVRCP car/headset controls, becoming-noisy auto-pause, and optional privacy metadata masking.
- **Privacy & Security**: Android Keystore AES-256 PIN vault + `BiometricPrompt` fingerprint unlock. Firebase is strictly optional and disabled cleanly when `google-services.json` is absent.

## Obtaining & Using the Local AI Stem Model

1. Export or obtain an ONNX-converted 4-stem HTDemucs model named `htdemucs_4s.onnx` (input tensor `[1, 2, T]` at 44.1 kHz, output tensor `[1, 4, 2, T]` for Drums, Bass, Other, Vocals).
2. Open **NAJM AI STUDIO** in the app and tap **Import htdemucs_4s.onnx Model** to select it via Storage Access Framework.
3. Or deploy `backend/` (`docker build -t najm-demucs ./backend && docker run -p 8080:8080 najm-demucs`) and enter its HTTPS URL in AI Studio.

## Automated Build & GitHub Releases

Push this repository to GitHub to run `.github/workflows/build-apk.yml`, which executes Robolectric unit tests, builds `najm-music-debug.apk`, uploads the workflow artifact, and publishes a tagged GitHub Release. Enable GitHub Pages from `docs/` via `.github/workflows/pages.yml`.
