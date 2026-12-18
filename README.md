<p align="center">
  <img src="docs/images/logo.png" alt="Overdub logo" width="220">
</p>

<h1 align="center">Overdub</h1>

<p align="center">
  A small, no-fuss multitrack recorder for Android.<br>
  Record, layer takes, mix, and share.
</p>

<p align="center">
  <a href="../../releases/latest"><img src="https://img.shields.io/github/v/release/gwkalp/overdub?label=download" alt="Download"></a>
  <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white" alt="Android 8.0+">
  <img src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin">
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-MIT-blue" alt="MIT license"></a>
</p>

A small, no-fuss multitrack recorder for Android. Record a take, then record
another one on top while the first plays back. Bring in a song from your phone
and play along with it. Mix the tracks, then send the result straight to
WhatsApp (or anywhere else) as a compact M4A.

It is built for musicians who want to sketch an idea quickly, not for a full
DAW workflow: no metronome, no editing, no plugins. Just takes, a mixer and a
share button.

## Screenshots

**Transport bar.** Project switcher, Bluetooth mode, import, share and settings on top; stop, play and record next to the time display.

<p align="center"><img src="docs/images/toolbar.png" alt="Transport bar" width="420"></p>

**Tracks.** Each take is a coloured region with its waveform. Every track has mute, solo, pan and volume in its header.

<p align="center"><img src="docs/images/tracks.png" alt="Tracks" width="420"></p>

**Channel editor.** Tap a track to set its volume, pan, 3-band EQ and reverb.

<p align="center"><img src="docs/images/channel-editor.png" alt="Channel editor" width="420"></p>

## Features

- **Overdubbing.** Record new takes while everything else plays back.
- **Import audio.** Add MP3, M4A, WAV or any other format the phone can decode
  (up to 10 minutes), then record over it.
- **Per-track mixer.** Volume, pan, mute and solo on every track.
- **Channel strip.** Tap a track to open its editor:
  - a 3-band EQ (low shelf at 200 Hz, peak at 1 kHz, high shelf at 4 kHz,
    ±12 dB each);
  - a reverb send.
- **Waveforms.** Every track shows its waveform on a timeline with a playhead.
- **Projects.** Keep separate songs as separate projects, and switch, rename or
  delete them from the File menu. Everything saves automatically.
- **Export and share.** The mix is rendered to AAC/M4A, small enough to stay
  under WhatsApp's file limit, and opens the system share sheet.
- **Latency compensation.**
  - Bluetooth headphones delay what you hear, so each new take ends up late.
    Turn on the **BT** switch while using Bluetooth headphones and every new
    take is shifted back by the measured delay.
  - Separate values for Bluetooth and wired/speaker playback.
  - **Auto calibration:** hold one earbud against the phone's microphone and
    the app plays a few clicks and measures the round-trip delay for you.
- **Dark, DAW-style interface.** A light transport bar with an LCD time
  display, coloured regions and a level meter. Portrait layout.

## Install

Download the APK from the [Releases](../../releases) page, open it on your
phone and allow installing from that source when Android asks.

Requires Android 8.0 (API 26) or newer.

## Using it

| To… | Do this |
|---|---|
| Record | Tap ●. Tap ■ to stop. The take appears as a new track. |
| Record over existing tracks | Just tap ● again. Everything else plays while you record. |
| Add a song from the phone | **File › Import Audio…** |
| Adjust a track | Use the M / S buttons, pan knob and volume slider in its header. Double-tap the slider to reset it. |
| EQ and reverb | Tap the track to open the channel editor. Tap it again to close it. |
| Rename or delete a track | Tap its name or long-press it, or use the **Track** menu. |
| Share the mix | **File › Share Mix…** |
| New or other project | **File › New Project** and **File › Open Project** |
| Fix late overdubs | **View › Latency Settings…** and run the auto calibration. |

## Building

You need JDK 17 and the Android SDK (platform 35).

```bash
./gradlew assembleDebug        # APK in app/build/outputs/apk/debug/
./gradlew testDebugUnitTest    # unit tests (DSP, mixer, WAV I/O, latency, projects)
```

## How it works

- **Tech stack:** Kotlin and Jetpack Compose (Material 3), a single activity
  with a ViewModel and StateFlow.
- **Audio:**
  - Mono recording at 44.1 kHz with `AudioRecord`, and stereo playback with
    `AudioTrack`, both in one engine thread.
  - Takes are stored as WAV files. Imported files are decoded with
    `MediaCodec` and resampled.
- **Mixer:**
  - Per-track EQ (RBJ biquads), pan and volume.
  - A shared Freeverb-style reverb bus.
  - A soft clipper on the output.
  - The same mixer renders both live playback and export.
- **Export:** `MediaCodec` AAC encoder plus `MediaMuxer`, shared through a
  `FileProvider`.
- **Storage:** projects live in the app's private storage, one folder per
  project, each with a `project.json` file and the track WAVs.

```
app/src/main/java/com/overdub/app/
├── audio/   engine, mixer, DSP (EQ, reverb), decoder, exporter, latency
├── data/    tracks, projects, settings
└── ui/      toolbar, track lanes, channel editor, settings screen
```

## License

[MIT](LICENSE)
