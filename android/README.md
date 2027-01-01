# Madder for Android

Jetpack Compose app, Android 8 (API 26) and newer, package `com.madder.game`. All the rules come from `../shared`
(the Kotlin engine the iPhone app can use too); this folder only holds the screens, touch, sound output and the
player's file. It mirrors the Swift app in `../ios/App`.

## Where it stands

Built and exercised by the tests: the Path (chapters, levels, Start/Continue), playing a board by drag with
Undo/Place one/Hold to peek buttons, the win panel (finished, star, next board), and the tablet layout.

Written but not yet exercised by any test or device: the outline of the tile a drag will swap with, the spring motion,
the memory look, the lantern, the level 1 tremble (and its outline for people who turned animations off), backgrounds,
tile and win sounds, haptics, the saved file's reload, and the streak line.

Today and You are built (settings, players, code copy and load, privacy and support links; pictures in the tests).

The Shelf is built too (pigment wall, sets, awards, gallery).

Event is built (twelve-petal rose, weekend boards, gifts).

How to play, the one-time tutorial cards, the Casual mode card after level 5 and the title page are built.

Mix is built (corners, shapes, size, play), and the Shelf has its "Mix a board with it" button.

Not built yet: the
calm music, Play Games, reminders, backup and sync, Play Billing. The tab bar shows only Path for now.

## Build and test

```
cd android
ANDROID_HOME=<sdk with platform 34 and build-tools 34.0.0> ./gradlew :app:assembleDebug     # app/build/outputs/apk/debug/
ANDROID_HOME=<sdk> ./gradlew :app:testDebugUnitTest                                          # also writes app/build/shots/*.png
```

The unit tests include `ScreenTest`, which runs under Robolectric: it draws the real screens, takes pictures
(`app/build/shots`), and plays level 1 to the end with simulated touches. If Maven Central refuses downloads with
"429 Too Many Requests", `settings.gradle.kts` already puts `repo1.maven.org` first; the tests fetch Robolectric's
Android jar from a Google mirror of Maven Central (see `app/build.gradle.kts`).

## Not checked

Nothing here has run on a phone or an emulator (there is none in the build environment). The pictures come from
Robolectric, which draws with Android's own graphics code but is not a device: real touch feel, spring motion,
haptics, audio output and fonts on a real screen are all unchecked.
