// Fixed tables: events, chapters, twists, sets, backgrounds. Same words and numbers as core.js and the Swift app.
package madder

data class EventDef(val id: String, val name: String, val m: Int, val d: Int, val text: String, val stops: List<String>, val gifts: List<String>, val twist: String)
data class Chapter(val name: String, val from: Int, val to: Int, val want: Double, val shapes: List<String>?, val size: Int, val stops: List<String>)
data class Twist(val name: String, val tip: String)
data class SetDef(val name: String, val text: String, val has: List<String>)
data class Background(val name: String, val color: String, val set: Int?, val endless: Int?)

val SIZES: Map<String, Int> = mapOf("quick" to 0, "main" to 1, "long" to 2)
val SHAPE_NAMES: Map<String, String> = mapOf("hat" to "The hat", "rhomb" to "Rhombs", "seed" to "Sunflower", "cairo" to "Cairo", "rose" to "Rose", "brick" to "Herringbone", "scale" to "Scales", "floret" to "Florets", "spiral" to "Spiral", "glass" to "Glass")
val SHAPE_NOTES: Map<String, String> = mapOf(
    "hat" to "Every tile is the same shape, called the hat. It can cover a floor of any size and never fall into a repeating pattern.",
    "rhomb" to "Two diamonds, one wide and one narrow. Fitted together this way, they never settle into a repeating pattern.",
    "seed" to "The tiles spiral out the way seeds do in the head of a sunflower.",
    "cairo" to "Five-sided tiles, named after the paving on some streets in Cairo.",
    "rose" to "Rings of kites that open out like petals from the center.",
    "brick" to "Bricks laid in a zigzag, the way old wooden floors often are.",
    "scale" to "Rounded tiles that overlap in rows, like the scales of a fish.",
    "floret" to "Five-sided petals, set six to a flower.",
    "spiral" to "Curved tiles that wind out from a round center.",
    "glass" to "No two tiles are alike, as in a stained glass window.")
val REACH: Map<String, Double> = mapOf("quick" to 1.0, "main" to 1.25, "long" to 1.6)
val OPENS: Map<String, Int> = mapOf("shelf" to 3, "mix" to 20, "quick" to 45, "event" to 75, "main" to 120, "long" to 180)
val OLD_OPENS: Map<String, Int> = mapOf("shelf" to 3, "mix" to 12, "quick" to 25, "event" to 30, "main" to 40, "long" to 50)
val OPEN_TEXT: Map<Int, String> = mapOf(3 to "Your shelf is open. The pigments you find are kept there.", 20 to "Mix is open. Make boards from your own pigments.", 45 to "Today is open, with a small new board every day.", 75 to "Events are open. There is a small one every weekend and a big one each season.", 120 to "The main daily board is open.", 180 to "The long daily board is open.", 300 to "Endless is open. There is always another board.")
val TIP_TEXT: Map<Int, String> = mapOf(
    1 to "Two tiles are in the wrong place. Drag one onto the other so the colors change smoothly.",
    2 to "Tiles with a dot are right and stay put. Sort the others.",
    3 to "Stuck? Hold the peek button to see the finished board.",
    4 to "As you drag, an outline shows which tile you will swap with.",
    5 to "Find the tile closest to the dotted one, and work along from there.",
    6 to "A lighter one. Every few levels there is a board to rest on.",
    16 to "Now colors change across and down. Look at the neighbors on every side.",
    18 to "Start beside a dotted tile, where there is most to compare.",
    31 to "New shape, same idea: five-sided tiles.",
    34 to "Place the odd ones out first. The close shades get easier once they are gone.",
    46 to "From here a tile you place right is never locked, whatever the casual mode setting.",
    136 to "More tiles from here, but many are already right.",
    226 to "Fewer dots to lean on. Sort by area first, then fine-tune.",
    286 to "The last chapter. Try another background if two shades look alike.")
val EVENTS: List<EventDef> = listOf(
    EventDef(id = "green", name = "First Green", m = 3, d = 20, text = "Twelve boards for the first days of spring, from dark soil to blossom. Each one you finish colors a petal.", stops = listOf("#2b3a33", "#2f7d57", "#8fbf4f", "#f0df72", "#f3a3b8"), gifts = listOf("Sap green", "Cobalt green", "Aureolin"), twist = "mirror"),
    EventDef(id = "noon", name = "High Noon", m = 6, d = 20, text = "Twelve boards for the longest days of the year, from noon to the last of the light. Each one you finish colors a petal.", stops = listOf("#f6e27a", "#f7a63a", "#e8553a", "#c23a7a", "#3f3f9e"), gifts = listOf("Cadmium yellow", "Realgar", "Cerulean"), twist = "single"),
    EventDef(id = "harvest", name = "Harvest", m = 9, d = 22, text = "Twelve boards for shorter days, from ripe grain to dusk. Each one you finish colors a petal.", stops = listOf("#f0c04a", "#dd7a2c", "#b33a2a", "#7a2440", "#4a3a78"), gifts = listOf("Raw sienna", "Dragon's blood", "Weld"), twist = "memory"),
    EventDef(id = "night", name = "The Long Night", m = 12, d = 21, text = "Twelve boards, starting on the longest night of the year. Each one you finish lights a petal, a little brighter than the last.", stops = listOf("#1f2558", "#55368f", "#b64a7e", "#ef7a50", "#f7cc62"), gifts = listOf("Lamp black", "Egyptian blue", "Orpiment"), twist = "lantern"),
)
val GIFT_AT = listOf(4, 8, 12)
const val EVENT_DAYS = 14
val STARTER_NAMES = listOf("Rose madder", "Gamboge", "Ultramarine", "Verdigris")
const val PER = 15
private class Raw(val name: String, val from: Int, val to: Int, val want: Double, val shapes: List<String>?, val size: Int)
private val chapterRaw = listOf(
    Raw("First colors", 2, 7, 0.1, null, 0), Raw("Across and down", 3, 10, 0.08, null, 0), Raw("Cairo", 5, 11, 0.062, listOf("cairo"), 0), Raw("Sunflower", 6, 12, 0.056, listOf("seed", "cairo"), 0),
    Raw("Herringbone", 7, 14, 0.052, listOf("brick", "seed", "cairo"), 0), Raw("The hat", 8, 15, 0.048, listOf("hat", "brick", "seed"), 0), Raw("Rhombs", 9, 16, 0.045, listOf("rhomb", "hat", "cairo", "brick"), 0),
    Raw("Scales", 10, 17, 0.042, listOf("scale", "rhomb", "seed", "hat"), 0), Raw("Rose", 11, 19, 0.04, listOf("rose", "scale", "brick", "rhomb"), 0), Raw("Bigger boards", 12, 22, 0.036, listOf("cairo", "hat", "seed", "brick", "scale"), 1),
    Raw("Florets", 13, 24, 0.033, listOf("floret", "rose", "rhomb", "brick"), 1), Raw("Wide open", 15, 26, 0.031, listOf("hat", "floret", "scale", "seed", "cairo"), 1), Raw("Spiral", 17, 28, 0.029, listOf("spiral", "floret", "rose", "rhomb"), 1),
    Raw("Turning", 19, 31, 0.027, listOf("brick", "spiral", "scale", "seed", "floret"), 1), Raw("Glass", 21, 34, 0.025, listOf("glass", "spiral", "cairo", "rhomb"), 1), Raw("Fewer dots", 24, 38, 0.024, listOf("rose", "glass", "floret", "brick", "seed"), 1),
    Raw("Long roads", 28, 46, 0.022, listOf("scale", "rhomb", "glass", "spiral", "hat"), 2), Raw("Hundreds of hues", 34, 54, 0.02, listOf("floret", "cairo", "rose", "brick", "seed"), 2), Raw("Almost bare", 40, 64, 0.018, listOf("glass", "spiral", "scale", "rhomb", "cairo"), 2), Raw("Fine shades", 46, 76, 0.016, listOf("seed", "floret", "brick", "glass", "rhomb"), 2),
)
private val chapterColors = listOf("#f3b32a", "#e4472f", "#cf3a68", "#7a3f9c", "#3338ad", "#3b93c6", "#43a99a", "#7db04f")
val CHAPTERS: List<Chapter> = chapterRaw.mapIndexed { k, r -> Chapter(r.name, r.from, r.to, r.want, r.shapes, r.size, listOf(chapterColors[k % 8], chapterColors[(k + 1) % 8])) }
val LAST = CHAPTERS.size * PER
const val LOCKS_UNTIL = 45
internal val STRIPS = listOf("s5", "s5", "s6", "s6", "s6", "s6", "s7", "s7", "s7", "s8", "s7", "s8", "s8", "s9", "s9")
internal val STRIP_LOOSE = listOf(2, 3, 3, 4, 4, 3, 4, 5, 5, 6, 4, 5, 6, 6, 7)
internal val GRIDS = listOf("g33", "g33", "g43", "g43", "g43", "g33", "g43", "g44", "g44", "g44", "g43", "g44", "g54", "g54", "g54")

val TWIST_ORDER = listOf("memory", "single", "mirror", "lantern")
val TWISTS: Map<String, Twist> = mapOf(
    "memory" to Twist(name = "Memory", tip = "A few colors here are out of place on purpose. Look closely, then put them back from memory."),
    "mirror" to Twist(name = "Mirror", tip = "The two halves match, so most colors appear twice."),
    "single" to Twist(name = "One pigment", tip = "One pigment all over, from pale to deep and from dull to vivid."),
    "lantern" to Twist(name = "Lantern", tip = "Your finger carries the light. Slide it around to see."),
)
val PATH_GIFT_STOPS: List<Int> = listOf(3) + (1..(LAST / PER)).map { it * PER }
const val JAR = 6
const val SAME = 0.011
const val TEN_FROM = 20814
internal val PLAIN_FIVE = listOf("hat", "rhomb", "seed", "cairo", "rose")
val SET_DEFS: List<SetDef> = listOf(
    SetDef(name = "From the ground", text = "Earth, dug up and washed.", has = listOf("Red ochre", "Yellow ochre", "Raw umber", "Burnt sienna", "Green earth", "Venetian red")),
    SetDef(name = "The dye pot", text = "Colors from roots, leaves, insects and sea snails.", has = listOf("Rose madder", "Carmine", "Indigo", "Tyrian purple")),
    SetDef(name = "Ground stone", text = "Bright minerals, crushed to powder.", has = listOf("Vermilion", "Malachite", "Azurite", "Ultramarine")),
    SetDef(name = "Handle with care", text = "Beautiful and poisonous.", has = listOf("Red lead", "Naples yellow", "Scheele's green", "Lead white")),
    SetDef(name = "Cobalt", text = "One metal, very different colors.", has = listOf("Smalt", "Cobalt blue", "Cobalt violet")),
    SetDef(name = "Old workshops", text = "Made by hand, long before chemistry had a name.", has = listOf("Verdigris", "Maya blue", "Han purple")),
    SetDef(name = "From the lab", text = "Colors that chemists made, some of them by accident.", has = listOf("Prussian blue", "Viridian", "Manganese violet", "Quinacridone", "YInMn blue", "Cadmium red")),
    SetDef(name = "The paint box", text = "Good company for any other color.", has = listOf("Potter's pink", "Lead-tin yellow", "Gamboge", "Chromium oxide")),
    SetDef(name = "Four seasons", text = "All twelve pigments from the seasonal events.", has = EVENTS.flatMap { it.gifts }),
)
val BGS: List<Background> = listOf(
    Background(name = "Gray", color = "#c9c9c9", set = null, endless = null), Background(name = "Black", color = "#0d0d0d", set = null, endless = null), Background(name = "White", color = "#ffffff", set = null, endless = null),
    Background(name = "Clay", color = "#d6c6b4", set = 0, endless = null), Background(name = "Linen", color = "#e9e0cf", set = 1, endless = null), Background(name = "Slate", color = "#383f46", set = 2, endless = null),
    Background(name = "Bottle", color = "#17322b", set = 3, endless = null), Background(name = "Midnight", color = "#171f3b", set = 4, endless = null), Background(name = "Terracotta", color = "#4b2d26", set = 5, endless = null),
    Background(name = "Fog", color = "#b9c2c9", set = 6, endless = null), Background(name = "Parchment", color = "#efe7cd", set = 7, endless = null), Background(name = "Plum", color = "#2f1d36", set = 8, endless = null),
    Background(name = "Moss", color = "#2c3522", set = null, endless = 10), Background(name = "Mist", color = "#cfd8d2", set = null, endless = 25), Background(name = "Dusk", color = "#3b3350", set = null, endless = 50), Background(name = "Blush", color = "#e6d2ce", set = null, endless = 100),
)
class Finish(val name: String, val weekends: Int)
val FINISHES: List<Finish> = listOf(Finish("Ripple", 0), Finish("Sweep", 1), Finish("Bloom", 3), Finish("Turn", 6))
val TWISTS_LISTED = listOf("memory", "mirror", "single", "lantern")
class HowTo(val title: String, val text: String)
val HOWTO: List<HowTo> = listOf(
    HowTo("The goal", "Drag the tiles until the colors blend smoothly from one side to the other. Some tiles are already in the right place. The rest are mixed up."),
    HowTo("Moving tiles", "Drag a tile onto another one to swap them. An outline shows which tile you will swap with. If you prefer, choose Tap in You, then tap one tile and another."),
    HowTo("Dotted tiles", "A tile with a dot is already right and never moves. Use the dotted tiles as your guide. Work out from them."),
    HowTo("Moves, target and stars", "The count shows your moves. The black number is the target. Finish within the target, without help, and you earn a star."),
    HowTo("Undo, peek and place one", "Undo takes back your last swap. Hold to peek shows the finished board while you hold it. On Memory boards, peeking counts as help. Place one puts a tile where it belongs, up to three times a board, and then the board earns no star."),
    HowTo("Pigments", "Some boards give you a pigment, a real historical color with its own story. Your Shelf keeps them. Pigments fill sets, and a finished set opens a new background."),
    HowTo("Daily and weekend boards", "Today opens after level 45 with a new board every day. Longer boards open later. Each weekend has three boards of its own."),
    HowTo("Events", "Events open after level 75 and stay for a short time. Their boards give pigments that come only from events."),
    HowTo("Streak and awards", "Finish a board each day to build your streak. It ends if a whole day passes with none. Awards on the Shelf track how far you have come."),
    HowTo("Casual mode", "On by default. A tile you place stays free, with no dot and no lock. Turn it off in You, and on early boards a correct tile gets a dot and locks."),
    HowTo("Twists", "Now and then a board plays differently. " + TWISTS_LISTED.joinToString(" ") { "${TWISTS[it]!!.name}: ${TWISTS[it]!!.tip}" }),
)
val CARD_TEXT: Map<String, List<String>> = mapOf(
    "star" to listOf("Your first star", "A star means you finished within the target number of moves, without help.", "The target is the black number beside your moves. Stars add up to awards."),
    "pigment" to listOf("A pigment for your shelf", "You found a pigment. Pigments are real historical colors, each with a story.", "They are kept on your Shelf. Pigments fill sets, and a finished set opens a new background."),
    "daily" to listOf("Daily boards", "A new board arrives every day, matched to your level.", "Finish one each day to build your streak."),
    "event" to listOf("Events", "Events stay open for a short time. Their boards give pigments that come only from events.", "Finish the boards before the event closes."),
    "stuck" to listOf("Stuck?", "Hold to peek shows the finished board while you hold it. Place one puts a tile where it belongs, but then the board earns no star.", "Undo takes back your last swap."),
)
