# Madder shared engine

All of Madder's rules in Kotlin, for the Android app and (later, if wanted) the iPhone app. No outside libraries.
It makes every board from its id, keeps a player's progress, reads and writes `MADDER1.` progress codes, and makes the
game's sounds as plain samples. Each rule is checked against the web game's own numbers.

Package `madder`. Start from `Engine()`:

```kotlin
val e = Engine()
val store = e.decodeStore(savedJsonOrNull, today)      // today is "2026-12-31"
val pl = store.players[store.cur]!!
val s = e.openBoard(pl, "p:1")                          // a board to play
e.swap(s, pl, 0, 3, today)                              // Ignored, Moved or Solved; the player is updated
saveFile(e.encodeStore(store))                          // keep this string
```

| Area | Where |
| --- | --- |
| Boards, levels, daily shapes, geometry | `Engine.kt` |
| What is open, gifts, events, weekends, sets | `Rules.kt` |
| A board being played: swap, undo, Place one, next board | `Play.kt` |
| Progress codes, merging | `Codes.kt` |
| Achievements, leaderboards, reminders, streak, sync merge, tutorial card rules, saved file | `Services.kt` |
| Tile notes, win sound, calm music (float samples) | `Synth.kt` |
| Fixed tables and all the words | `Constants.kt` |

## Run the tests

```
cd shared && ./gradlew jvmTest
```

Needs JDK 17 or newer. Reads `../ios/Tests/MadderCoreTests/golden.json` (recorded from the web game) and
`src/jvmTest/resources/words.json`. If the web game's words change, run `node shared/tools/export_words.js`;
`node tests/words.js` fails when that file is out of date. The data file `DataJson.kt` is made by
`node shared/tools/export_data.js` from the web game's `data.js`.

## Using it from an Android app

Checked here with a throwaway app (not kept in the repo): an Android module with `minSdk = 26` compiled against this
project and built a debug APK. In the Android project's `settings.gradle.kts`:

```kotlin
includeBuild("../shared") { dependencySubstitution { substitute(module("madder:shared")).using(project(":")) } }
```

and in the app module: `implementation("madder:shared")`. If a build is refused with "429 Too Many Requests" from
`repo.maven.apache.org`, put `maven { url = uri("https://repo1.maven.org/maven2") }` ahead of the plugin portal.

## Not checked yet

- Nothing has run on a phone, or in an emulator. Only the JVM tests and the APK build above have run.
- The iPhone targets (`iosArm64`, `iosSimulatorArm64`, `iosX64`) are declared but can be built only on a Mac with Xcode.
- The sound code makes the right samples; nothing has played them through speakers.
- The iPhone app still uses its own Swift `MadderCore`. Nothing switches it to this engine unless Alfred decides to.
