# ExoPlayer Demo

[![CI](https://github.com/halilozel1903/ExoPlayerDemo/actions/workflows/ci.yml/badge.svg)](https://github.com/halilozel1903/ExoPlayerDemo/actions/workflows/ci.yml)
![Kotlin 2.5](https://img.shields.io/badge/Kotlin-2.5-7F52FF?logo=kotlin&logoColor=white)
![Media3 1.11](https://img.shields.io/badge/Media3-1.11-34A853)
![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)
[![License: MIT](https://img.shields.io/badge/license-MIT-green)](LICENSE)

A Kotlin app that plays HLS, DASH and MP4 with ExoPlayer from [Jetpack Media3](https://developer.android.com/media/media3), and shows how to use what the player offers beyond play and pause.

| Playing | Video quality | Streams | Full screen |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/playing.png" width="220" alt="Playing"> | <img src="docs/screenshots/quality.png" width="220" alt="Video quality"> | <img src="docs/screenshots/streams.png" width="220" alt="Streams"> | <img src="docs/screenshots/landscape.png" width="220" alt="Full screen"> |

The video is [Tears of Steel](https://mango.blender.org/), an open movie by the Blender Foundation (CC BY 3.0).

## Features

- Pick the video quality, the audio track and the subtitles, or leave the choice to the player
- Playback speed from half to double, mute, repeat and shuffle
- Three ways to fit the video: whole picture, zoomed or stretched
- Picture in picture, with the button or by leaving the app while a video plays
- Full screen when you turn the phone
- Live numbers in the corner: time played, bitrate, dropped frames and bandwidth
- Headset and Bluetooth buttons control the player
- Goes on at the same place, with the same settings, after a trip to another app
- An error message with a button to try again

## How it works

| File | What to look at |
| --- | --- |
| [`MainActivity`](app/src/main/java/com/halil/ozel/exoplayerdemo/MainActivity.kt) | Creates the player when the app becomes visible and releases it when it does not |
| [`TrackSelectionHelper`](app/src/main/java/com/halil/ozel/exoplayerdemo/TrackSelectionHelper.kt) | Lists the tracks of the stream, and uses a `TrackSelectionOverride` to stay on one of them |
| [`DemoStreams`](app/src/main/java/com/halil/ozel/exoplayerdemo/DemoStreams.kt) | The playlist. Add your own stream here |
| [`PlaybackStatsText`](app/src/main/java/com/halil/ozel/exoplayerdemo/PlaybackStatsText.kt) | The line with the numbers of `PlaybackStatsListener` |

The player is set up for real use:

| Setting | What it does |
| --- | --- |
| `setAudioAttributes(…, true)` | Pauses for a phone call or for another app that plays sound |
| `setHandleAudioBecomingNoisy(true)` | Pauses when the headphones are unplugged |
| `setWakeMode(C.WAKE_MODE_NETWORK)` | Keeps the phone and the Wi-Fi awake while a video plays |
| `DefaultLoadErrorHandlingPolicy(6)` | Tries a failed download six times before it gives up |
| `CmcdConfiguration` | Sends [CMCD](https://developer.android.com/reference/androidx/media3/exoplayer/upstream/CmcdConfiguration) data that a CDN can use to help the player |

ExoPlayer needs one library for each kind of adaptive stream. After that, `MediaItem.fromUri(…)` finds out by itself what it has to play:

```kotlin
implementation("androidx.media3:media3-exoplayer:1.11.2")
implementation("androidx.media3:media3-exoplayer-hls:1.11.2")
implementation("androidx.media3:media3-exoplayer-dash:1.11.2")
implementation("androidx.media3:media3-ui:1.11.2")
```

The player lives in the activity, so there is no playback in the background. For that you need a [`MediaSessionService`](https://developer.android.com/media/media3/session/background-playback).

Videos with copy protection are in a project of their own: [ExoPlayerDrm](https://github.com/halilozel1903/ExoPlayerDrm).

## Streams

All three come from the [demo app of Media3](https://github.com/androidx/media/blob/release/demos/main/src/main/assets/media.exolist.json).

| Stream | Format |
| --- | --- |
| Apple BIPBOP | HLS, with several audio tracks and subtitles |
| Tears of Steel | DASH, from low quality to HD |
| Screens | One MP4 file, 480p |

## Run it

Open the project in a current Android Studio and run the `app` configuration, or build it from the command line with JDK 21:

```bash
git clone https://github.com/halilozel1903/ExoPlayerDemo.git
cd ExoPlayerDemo
./gradlew installDebug
```

The tests run with `./gradlew testDebugUnitTest`.

## Support

If this project helped you, you can [buy me a coffee](https://www.buymeacoffee.com/halilozel1903).

## License

MIT, see [LICENSE](LICENSE).
