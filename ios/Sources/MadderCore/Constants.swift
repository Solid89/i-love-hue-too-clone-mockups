import Foundation

// Fixed tables: events, chapters, twists, sets, backgrounds. Same words and numbers as core.js.

public struct EventDef {
    public let id: String, name: String, m: Int, d: Int, text: String
    public let stops: [String], gifts: [String], twist: String
}

public let SIZES: [String: Int] = ["quick": 0, "main": 1, "long": 2]
public let SHAPE_NAMES: [String: String] = ["hat": "The hat", "rhomb": "Rhombs", "seed": "Sunflower", "cairo": "Cairo", "rose": "Rose", "brick": "Herringbone", "scale": "Scales", "floret": "Florets", "spiral": "Spiral", "glass": "Glass"]
public let SHAPE_NOTES: [String: String] = [
    "hat": "Every tile is the same shape, called the hat. It can cover a floor of any size and never fall into a repeating pattern.",
    "rhomb": "Two diamonds, one wide and one narrow. Fitted together this way, they never settle into a repeating pattern.",
    "seed": "The tiles spiral out the way seeds do in the head of a sunflower.",
    "cairo": "Five-sided tiles, named after the paving on some streets in Cairo.",
    "rose": "Rings of kites that open out like petals from the center.",
    "brick": "Bricks laid in a zigzag, the way old wooden floors often are.",
    "scale": "Rounded tiles that overlap in rows, like the scales of a fish.",
    "floret": "Five-sided petals, set six to a flower.",
    "spiral": "Curved tiles that wind out from a round center.",
    "glass": "No two tiles are alike, as in a stained glass window."]

public let EVENTS: [EventDef] = [
    EventDef(id: "green", name: "First Green", m: 3, d: 20, text: "Twelve boards for the first days of spring, from dark soil to blossom. Each one you finish colors a petal.", stops: ["#2b3a33", "#2f7d57", "#8fbf4f", "#f0df72", "#f3a3b8"], gifts: ["Sap green", "Cobalt green", "Aureolin"], twist: "mirror"),
    EventDef(id: "noon", name: "High Noon", m: 6, d: 20, text: "Twelve boards for the longest days of the year, from noon to the last of the light. Each one you finish colors a petal.", stops: ["#f6e27a", "#f7a63a", "#e8553a", "#c23a7a", "#3f3f9e"], gifts: ["Cadmium yellow", "Realgar", "Cerulean"], twist: "single"),
    EventDef(id: "harvest", name: "Harvest", m: 9, d: 22, text: "Twelve boards for shorter days, from ripe grain to dusk. Each one you finish colors a petal.", stops: ["#f0c04a", "#dd7a2c", "#b33a2a", "#7a2440", "#4a3a78"], gifts: ["Raw sienna", "Dragon's blood", "Weld"], twist: "memory"),
    EventDef(id: "night", name: "The Long Night", m: 12, d: 21, text: "Twelve boards, starting on the longest night of the year. Each one you finish lights a petal, a little brighter than the last.", stops: ["#1f2558", "#55368f", "#b64a7e", "#ef7a50", "#f7cc62"], gifts: ["Lamp black", "Egyptian blue", "Orpiment"], twist: "lantern"),
]
public let GIFT_AT = [4, 8, 12]
public let EVENT_DAYS = 14
public let STARTER_NAMES = ["Rose madder", "Gamboge", "Ultramarine", "Verdigris"]

public struct Chapter {
    public let name: String, from: Int, to: Int, want: Double
    public let shapes: [String]?, size: Int
    public let stops: [String]
}
public let PER = 15
private let chapterRaw: [(String, Int, Int, Double, [String]?, Int)] = [
    ("First colors", 2, 7, 0.1, nil, 0), ("Across and down", 3, 10, 0.08, nil, 0), ("Cairo", 5, 11, 0.062, ["cairo"], 0), ("Sunflower", 6, 12, 0.056, ["seed", "cairo"], 0),
    ("Herringbone", 7, 14, 0.052, ["brick", "seed", "cairo"], 0), ("The hat", 8, 15, 0.048, ["hat", "brick", "seed"], 0), ("Rhombs", 9, 16, 0.045, ["rhomb", "hat", "cairo", "brick"], 0),
    ("Scales", 10, 17, 0.042, ["scale", "rhomb", "seed", "hat"], 0), ("Rose", 11, 19, 0.04, ["rose", "scale", "brick", "rhomb"], 0), ("Bigger boards", 12, 22, 0.036, ["cairo", "hat", "seed", "brick", "scale"], 1),
    ("Florets", 13, 24, 0.033, ["floret", "rose", "rhomb", "brick"], 1), ("Wide open", 15, 26, 0.031, ["hat", "floret", "scale", "seed", "cairo"], 1), ("Spiral", 17, 28, 0.029, ["spiral", "floret", "rose", "rhomb"], 1),
    ("Turning", 19, 31, 0.027, ["brick", "spiral", "scale", "seed", "floret"], 1), ("Glass", 21, 34, 0.025, ["glass", "spiral", "cairo", "rhomb"], 1), ("Fewer dots", 24, 38, 0.024, ["rose", "glass", "floret", "brick", "seed"], 1),
    ("Long roads", 28, 46, 0.022, ["scale", "rhomb", "glass", "spiral", "hat"], 2), ("Hundreds of hues", 34, 54, 0.02, ["floret", "cairo", "rose", "brick", "seed"], 2), ("Almost bare", 40, 64, 0.018, ["glass", "spiral", "scale", "rhomb", "cairo"], 2), ("Fine shades", 46, 76, 0.016, ["seed", "floret", "brick", "glass", "rhomb"], 2),
]
private let chapterColors = ["#f3b32a", "#e4472f", "#cf3a68", "#7a3f9c", "#3338ad", "#3b93c6", "#43a99a", "#7db04f"]
public let CHAPTERS: [Chapter] = chapterRaw.enumerated().map { k, r in
    Chapter(name: r.0, from: r.1, to: r.2, want: r.3, shapes: r.4, size: r.5, stops: [chapterColors[k % 8], chapterColors[(k + 1) % 8]])
}
public let LAST = CHAPTERS.count * PER
public let LOCKS_UNTIL = 45
let STRIPS = ["s5", "s5", "s6", "s6", "s6", "s6", "s7", "s7", "s7", "s8", "s7", "s8", "s8", "s9", "s9"]
let STRIP_LOOSE = [2, 3, 3, 4, 4, 3, 4, 5, 5, 6, 4, 5, 6, 6, 7]
let GRIDS = ["g33", "g33", "g43", "g43", "g43", "g33", "g43", "g44", "g44", "g44", "g43", "g44", "g54", "g54", "g54"]

public let TWIST_ORDER = ["memory", "single", "mirror", "lantern"]
public struct Twist { public let name: String, tip: String }
public let TWISTS: [String: Twist] = [
    "memory": Twist(name: "Memory", tip: "A few colors here are out of place on purpose. Look closely, then put them back from memory."),
    "mirror": Twist(name: "Mirror", tip: "The two halves match, so most colors appear twice."),
    "single": Twist(name: "One pigment", tip: "One pigment all over, from pale to deep and from dull to vivid."),
    "lantern": Twist(name: "Lantern", tip: "Your finger carries the light. Slide it around to see."),
]

public let PATH_GIFT_STOPS: [Int] = [3] + (1...(LAST / PER)).map { $0 * PER }
public let OPENS: [String: Int] = ["shelf": 3, "mix": 20, "quick": 45, "event": 75, "main": 120, "long": 180]
public let OPEN_TEXT: [Int: String] = [3: "Your shelf is open. The pigments you find are kept there.", 20: "Mix is open. Make boards from your own pigments.", 45: "Today is open, with a small new board every day.", 75: "Events are open. There is a small one every weekend and a big one each season.", 120: "The main daily board is open.", 180: "The long daily board is open.", 300: "Endless is open. There is always another board."]
public let TIP_TEXT: [Int: String] = [
    1: "Two tiles are in the wrong place. Drag one onto the other so the colors change smoothly.",
    2: "Tiles with a dot are right and stay put. Sort the others.",
    3: "Stuck? Hold the peek button to see the finished board.",
    4: "As you drag, an outline shows which tile you will swap with.",
    5: "Find the tile closest to the dotted one, and work along from there.",
    6: "A lighter one. Every few levels there is a board to rest on.",
    16: "Now colors change across and down. Look at the neighbors on every side.",
    18: "Start beside a dotted tile, where there is most to compare.",
    31: "New shape, same idea: five-sided tiles.",
    34: "Place the odd ones out first. The close shades get easier once they are gone.",
    46: "From here a tile you place right is never locked, whatever the casual mode setting.",
    136: "More tiles from here, but many are already right.",
    226: "Fewer dots to lean on. Sort by area first, then fine-tune.",
    286: "The last chapter. Try another background if two shades look alike."]
public let OLD_OPENS: [String: Int] = ["shelf": 3, "mix": 12, "quick": 25, "event": 30, "main": 40, "long": 50]
public let JAR = 6
public let SAME = 0.011
public let TEN_FROM = 20814
public let REACH: [String: Double] = ["quick": 1, "main": 1.25, "long": 1.6]
let PLAIN_FIVE = ["hat", "rhomb", "seed", "cairo", "rose"]

public struct SetDef { public let name: String, text: String, has: [String] }
public let SET_DEFS: [SetDef] = [
    SetDef(name: "From the ground", text: "Earth, dug up and washed.", has: ["Red ochre", "Yellow ochre", "Raw umber", "Burnt sienna", "Green earth", "Venetian red"]),
    SetDef(name: "The dye pot", text: "Colors from roots, leaves, insects and sea snails.", has: ["Rose madder", "Carmine", "Indigo", "Tyrian purple"]),
    SetDef(name: "Ground stone", text: "Bright minerals, crushed to powder.", has: ["Vermilion", "Malachite", "Azurite", "Ultramarine"]),
    SetDef(name: "Handle with care", text: "Beautiful and poisonous.", has: ["Red lead", "Naples yellow", "Scheele's green", "Lead white"]),
    SetDef(name: "Cobalt", text: "One metal, very different colors.", has: ["Smalt", "Cobalt blue", "Cobalt violet"]),
    SetDef(name: "Old workshops", text: "Made by hand, long before chemistry had a name.", has: ["Verdigris", "Maya blue", "Han purple"]),
    SetDef(name: "From the lab", text: "Colors that chemists made, some of them by accident.", has: ["Prussian blue", "Viridian", "Manganese violet", "Quinacridone", "YInMn blue", "Cadmium red"]),
    SetDef(name: "The paint box", text: "Good company for any other color.", has: ["Potter's pink", "Lead-tin yellow", "Gamboge", "Chromium oxide"]),
    SetDef(name: "Four seasons", text: "All twelve pigments from the seasonal events.", has: EVENTS.flatMap { $0.gifts }),
]

public struct Background {
    public let name: String, color: String
    public let set: Int?, endless: Int?
}
public let BGS: [Background] = [
    Background(name: "Gray", color: "#c9c9c9", set: nil, endless: nil), Background(name: "Black", color: "#0d0d0d", set: nil, endless: nil), Background(name: "White", color: "#ffffff", set: nil, endless: nil),
    Background(name: "Clay", color: "#d6c6b4", set: 0, endless: nil), Background(name: "Linen", color: "#e9e0cf", set: 1, endless: nil), Background(name: "Slate", color: "#383f46", set: 2, endless: nil),
    Background(name: "Bottle", color: "#17322b", set: 3, endless: nil), Background(name: "Midnight", color: "#171f3b", set: 4, endless: nil), Background(name: "Terracotta", color: "#4b2d26", set: 5, endless: nil),
    Background(name: "Fog", color: "#b9c2c9", set: 6, endless: nil), Background(name: "Parchment", color: "#efe7cd", set: 7, endless: nil), Background(name: "Plum", color: "#2f1d36", set: 8, endless: nil),
    Background(name: "Moss", color: "#2c3522", set: nil, endless: 10), Background(name: "Mist", color: "#cfd8d2", set: nil, endless: 25), Background(name: "Dusk", color: "#3b3350", set: nil, endless: 50), Background(name: "Blush", color: "#e6d2ce", set: nil, endless: 100),
]
/// Name and weekends needed.
public let FINISHES: [(name: String, weekends: Int)] = [("Ripple", 0), ("Sweep", 1), ("Bloom", 3), ("Turn", 6)]

// ---- the tutorial: the words are the same as the web game's (a test compares them)
public let TWISTS_LISTED = ["memory", "mirror", "single", "lantern"]
public let HOWTO: [(title: String, text: String)] = [
    ("The goal", "Drag the tiles until the colors blend smoothly from one side to the other. Some tiles are already in the right place. The rest are mixed up."),
    ("Moving tiles", "Drag a tile onto another one to swap them. An outline shows which tile you will swap with. If you prefer, choose Tap in You, then tap one tile and another."),
    ("Dotted tiles", "A tile with a dot is already right and never moves. Use the dotted tiles as your guide. Work out from them."),
    ("Moves, target and stars", "The count shows your moves. The black number is the target. Finish within the target, without help, and you earn a star."),
    ("Undo, peek and place one", "Undo takes back your last swap. Hold to peek shows the finished board while you hold it. On Memory boards, peeking counts as help. Place one puts a tile where it belongs, up to three times a board, and then the board earns no star."),
    ("Pigments", "Some boards give you a pigment, a real historical color with its own story. Your Shelf keeps them. Pigments fill sets, and a finished set opens a new background."),
    ("Daily and weekend boards", "Today opens after level 45 with a new board every day. Longer boards open later. Each weekend has three boards of its own."),
    ("Events", "Events open after level 75 and stay for a short time. Their boards give pigments that come only from events."),
    ("Streak and awards", "Finish a board each day to build your streak. It ends if a whole day passes with none. Awards on the Shelf track how far you have come."),
    ("Casual mode", "On by default. A tile you place stays free, with no dot and no lock. Turn it off in You, and on early boards a correct tile gets a dot and locks."),
    ("Twists", "Now and then a board plays differently. " + TWISTS_LISTED.map { "\(TWISTS[$0]!.name): \(TWISTS[$0]!.tip)" }.joined(separator: " ")),
]

/// One-time cards: a title, then paragraphs. Each shows once, and only for a first the player has not had yet.
public let CARD_TEXT: [String: [String]] = [
    "star": ["Your first star", "A star means you finished within the target number of moves, without help.", "The target is the black number beside your moves. Stars add up to awards."],
    "pigment": ["A pigment for your shelf", "You found a pigment. Pigments are real historical colors, each with a story.", "They are kept on your Shelf. Pigments fill sets, and a finished set opens a new background."],
    "daily": ["Daily boards", "A new board arrives every day, matched to your level.", "Finish one each day to build your streak."],
    "event": ["Events", "Events stay open for a short time. Their boards give pigments that come only from events.", "Finish the boards before the event closes."],
    "stuck": ["Stuck?", "Hold to peek shows the finished board while you hold it. Place one puts a tile where it belongs, but then the board earns no star.", "Undo takes back your last swap."],
]
