// Records every fixed word and number from the web game's core.js, so the Kotlin tests can check theirs match.
// Run from the project root:  node shared/tools/export_words.js        (writes the file)
//                             node shared/tools/export_words.js --check (exits 1 if the file is out of date)
const fs = require('fs'), path = require('path');
const R = path.join(__dirname, '..', '..');
const out = path.join(R, 'shared', 'src', 'jvmTest', 'resources', 'words.json');
const m = { exports: {} };
new Function('module', fs.readFileSync(path.join(R, 'data.js'), 'utf8') + fs.readFileSync(path.join(R, 'core.js'), 'utf8') +
  ';module.exports.T={SIZES,SHAPE_NAMES,SHAPE_NOTES,EVENTS,GIFT_AT,CHAPTERS,TWIST_ORDER,TWISTS,OPENS,OPEN_TEXT,OLD_OPENS,TIPS,REACH,HOWTO,CARDS,ACHIEVEMENTS,SETS,BGS,FINISHES,JAR,LOCKS_UNTIL,STRIPS,GRIDS,PER,TEN_FROM,SAME,STARTERS,PIGMENTS};')(m);
const T = m.exports.T;
const names = T.PIGMENTS.map((p) => p[0]);
const text = JSON.stringify({
  sizes: T.SIZES, shapeNames: T.SHAPE_NAMES, shapeNotes: T.SHAPE_NOTES, events: T.EVENTS, giftAt: T.GIFT_AT,
  chapters: T.CHAPTERS.map((c) => ({ name: c.name, from: c.from, to: c.to, want: c.want, shapes: c.shapes || null, size: c.size, stops: c.stops })),
  twistOrder: T.TWIST_ORDER, twists: T.TWISTS, opens: T.OPENS, openText: T.OPEN_TEXT, oldOpens: T.OLD_OPENS, tips: T.TIPS, reach: T.REACH,
  howto: T.HOWTO, cards: T.CARDS, achievements: T.ACHIEVEMENTS,
  sets: T.SETS.map((s) => ({ name: s.name, text: s.text, has: s.has.map((i) => names[i]) })),
  bgs: T.BGS.map((b) => ({ name: b[0], color: b[1], set: b[2] && b[2].set !== undefined ? b[2].set : null, endless: b[2] && b[2].endless !== undefined ? b[2].endless : null })),
  finishes: T.FINISHES, jar: T.JAR, locksUntil: T.LOCKS_UNTIL, strips: T.STRIPS, grids: T.GRIDS, per: T.PER, tenFrom: T.TEN_FROM, same: T.SAME,
  starters: T.STARTERS.map((i) => names[i]),
}, null, 1) + '\n';
if (process.argv.includes('--check')) {
  if (!fs.existsSync(out) || fs.readFileSync(out, 'utf8') !== text) { console.error('words.json is out of date: run node shared/tools/export_words.js'); process.exit(1); }
  console.log('words.json is current');
} else { fs.writeFileSync(out, text); console.log('wrote', out, text.length, 'bytes'); }
