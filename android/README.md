# Madder for Android

Jetpack Compose app, Android 8 (API 26) and newer, package `com.madder.game`. All the rules come from `../shared`
(the Kotlin engine the iPhone app can use too); this folder only holds the screens, touch, sound output and the
player's file. It mirrors the Swift app in `../ios/App`.

## Where it stands

Built and exercised by the tests: the Path (chapters, levels, Start/Continue), playing a board by drag with
Undo/Place one/Hold to peek buttons, the win panel (finished, star, next board), and the tablet layout.

Tap mode (tap two tiles) is tested too. Written but not yet exercised by any test or device: the outline of the tile a drag will swap with, the spring motion,
the memory look, the lantern, the level 1 tremble (and its outline for people who turned animations off), backgrounds,
tile and win sounds, haptics, the saved file's reload, and the streak line.

Today and You are built (settings, players, code copy and load, privacy and support links; pictures in the tests).

The Shelf is built too (pigment wall, sets, awards, gallery).

Event is built (twelve-petal rose, weekend boards, gifts).

How to play, the one-time tutorial cards, the Casual mode card after level 5 and the title page are built.

Mix is built (corners, shapes, size, play), and the Shelf has its "Mix a board with it" button.

Also built: calm music (Off, Soft, Fuller in You; plays while the app is in front), opt-in reminders (a day, three
days and a week out at six in the evening; Android 13's notification permission is asked for only when the player turns
them on), the streak line on Today and the win panel, Google Play Games reporting, and Google backup of the save.

Not built yet: Play Billing (gated by Kelvin's word on price and release).

## Things that need setting up outside the code

- **Play Games:** fill in `app/src/main/res/values/games_ids.xml` from the Play Console (project id, and the id for each of
  the 21 achievements and 3 leaderboards). Achievements with a goal above 1 should be incremental with total steps equal
  to the goal. Until the project id is filled in, the game never touches Play Games.
- **Backup:** `res/xml/backup_rules.xml` and `data_extraction_rules.xml` put the save (`madder.json`) in the phone's
  Google backup. Android restores it when a new phone is set up from that backup.
- **Signing and the Play Store listing:** not started. Kelvin's word first.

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
haptics, audio output (tile sounds and the music), the look on a real screen, and real notifications are all unchecked.
Play Games has only been tested against a fake client; the real Google library compiles into the app but has never been
signed in. Whether the app starts cleanly with the blank Play Games project id is also unchecked.
