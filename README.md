# i-love-hue-too-clone-mockups

## Madder

A color sorting puzzle with a 300-level path that starts very easy, an endless mode, daily and weekend boards, four seasonal events, 46 pigments to collect, and a mixer for making boards. Some boards have a twist: memory, mirror, one pigment or lantern. Daily and event boards match each player's level.
Plain HTML, CSS and JavaScript with no build step, no accounts, no ads and no tracking.

Put these files on any HTTPS host (GitHub Pages works). Open the link on a phone, add it to the Home Screen, and it runs offline.
Progress is stored on each device. Use You > Copy my code to move it.

When you change any file, also change VERSION in `sw.js` so phones pick up the update.

License: all rights reserved, see `LICENSE`. The font, Familjen Grotesk, is under the license in `FONT-LICENSE.txt`.

## What is here

- Top level: the game itself.
- `mockups/`: the first seven design screens. They were made for a Claude design canvas and need its runtime, so they do not open on their own.
- `tools/`: `geo.py` makes the tile shapes, `data.py` writes `data.js`, `icon.js` draws the icons, and `build.py` writes the mockups. The Python scripts need numpy, scipy, shapely and python-sat.
- `tests/`: `node tests/rules.js` checks the game rules. `node tests/path.js` checks that the levels get harder in order. `node tests/newplayer.js` plays the whole path as a new player. `node tests/e2e.js` plays the game in a browser, including offline. `node tests/features.js` tries undo, help, targets, twists, weekends, sets, the gallery and sound settings. `node tests/motion.js` watches drags frame by frame to check that nothing jumps. `node tests/music.js` renders the music and checks its loudness, clicks and gaps. `node tests/names.js` checks that pigment names fit on every screen size. All but `rules.js` and `path.js` need Playwright.
