# Madder for iPhone and iPad

A native Swift version of Madder. It plays offline, keeps its save file on the device, and uses the same rules as the web game.

There are two parts:

- **MadderCore** (`Package.swift`, `Sources/`, `Tests/`): all the game rules, the generated sound and the save file. It has no screens. It builds and is tested on Mac and Linux. Its 33 tests check it against the web game's rules: every board of every level comes out identical, the same play-through gives the same gifts, and a save code from one opens in the other.
- **The app** (`App/`): the SwiftUI screens, touch, motion, sound output and haptics.

## Build it (on a Mac with Xcode 15 or later)

```sh
brew install xcodegen
cd ios
xcodegen            # makes Madder.xcodeproj from project.yml
open Madder.xcodeproj
```

In Xcode:

1. Click the **Madder** project, then the **Madder** target, then **Signing & Capabilities**. Pick your Apple ID under **Team**. If the bundle id `com.madder.game` is taken, change it to something of yours.
2. Pick an iPhone or iPad (or a simulator) at the top and press **Run**.

To check the rules first: `swift test` inside `ios/` (about 40 seconds).

## iCloud, Game Center and reminders

- **iCloud sync** uses iCloud's key-value store. The save is joined with what is already there and never replaced. The newest settings win. Two different people who share a slot stay apart.
- **Game Center** reports 21 achievements and 3 leaderboards. Their ids are in `Sources/MadderCore/Services.swift`: `madder.first`, `madder.boards100` and so on, and `madder.lb.stars`, `madder.lb.pigments`, `madder.lb.endless`. Create each in App Store Connect with exactly those ids. An achievement is worth a point value of your choice. Each fills from 0 to 100 percent.
- **Reminders** are local only and opt-in: at most three (a day, three days and a week after the last play, at 6 pm), then nothing.

For these to work in Xcode: select the **Madder** target, **Signing & Capabilities**, and check that **iCloud** (Key-value storage) and **Game Center** are listed. `xcodegen` writes them in from `project.yml`. The App ID must have both capabilities turned on in your Apple Developer account.

## What has and has not been checked

The rules library is tested. The screens were written on a Linux machine with no Xcode, so **the app has never been compiled or run**. Expect a few compile errors on the first build. Typical ones are a misspelled name or a type Swift cannot work out. They are small, and each one names its file and line. If you hit one, send the error text back and it can be fixed.

New with the tutorial (all untested on a device): the tile that trembles on level 1 (an outline instead with Reduce Motion), the **How to play** sheet in You, and the one-time **Got it** cards (first star, first pigment, first daily board, first event, stuck). The words for these come from `Constants.swift` and match the web game. The web test `tests/tutorial.js` checks that.

Not yet heard or felt by anyone: the sound (made from numbers, checked for clicks and loudness, not by ear), the vibration on landing, and the spring motion of tiles.

## Where things are

| File | What it does |
| --- | --- |
| `App/RootView.swift` | App start, tab bar, colors |
| `App/AppModel.swift` | The save, today's date, the board being played, sounds on swap |
| `App/Views/BoardView.swift` | The board: drag, tap, springs, memory and lantern twists, finish wave |
| `App/Views/PlayView.swift` | The play screen and the win panel |
| `App/Views/PathView.swift`, `TodayView.swift`, `EventView.swift`, `ShelfView.swift`, `MixView.swift`, `YouView.swift` | The other screens |
| `App/Sound.swift` | Plays the notes and music from `Synth` |
| `App/Resources/` | The typeface (Familjen Grotesk, OFL license) |
| `project.yml` | The Xcode project description |

The save file is `madder.json` in the app's Application Support folder. It is the same format as the web game's save, and the **Copy my code** and **Load a code** buttons work between the two.

## Put it on a phone

A free Apple ID lets you run it on your own iPhone for seven days at a time. To keep it longer or share it with a friend through TestFlight, an Apple Developer account is needed.
