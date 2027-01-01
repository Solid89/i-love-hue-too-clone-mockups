package com.madder.game

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import madder.*

/** A dimmed screen with a card in the middle. Taps outside the card do nothing. */
@Composable
private fun CardFrame(content: @Composable () -> Unit) {
    val t = LocalMad.current
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.5f)).clickable(enabled = false) {}, contentAlignment = Alignment.Center) {
        Column(
            Modifier.padding(20.dp).widthIn(max = 420.dp)
                .background(t.bg, RoundedCornerShape(24.dp)).border(2.dp, t.ink, RoundedCornerShape(24.dp))
                .verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) { content() }
    }
}

@Composable
private fun CardTitle(text: String) {
    val t = LocalMad.current
    BasicText(text, Modifier.fillMaxWidth().semantics { heading() }, style = mad(30f, FontWeight.Bold, t.ink))
}

/** A one-time tutorial card. It comes back for nobody who has tapped Got it. */
@Composable
fun TutorialCard(m: AppModel, id: String) {
    val t = CARD_TEXT[id] ?: listOf("", "")
    CardFrame {
        CardTitle(t[0])
        for (p in t.drop(1)) Body(p)
        PillButton("Got it", filled = true) { m.dismissCard() }
    }
}

/** A card that explains casual mode and lets the player turn it on or off. */
@Composable
fun CasualCard(m: AppModel) {
    val locking = m.pl.lock == true
    CardFrame {
        CardTitle("Casual mode")
        Body("Tiles you move into the right place stay free, with no dot and no lock. You can move them again any time, and nothing tells you they are right.")
        Body("Turn casual mode off and a correct tile gets a dot and locks in place on early boards.")
        Chips(listOf("Off", "On"), if (locking) 0 else 1) { i -> m.update { it.lock = i == 0 } }
        PillButton("Done", filled = true) { m.update { it.cas = true } }
        Body("You can change this any time in You, under Casual mode.", size = 14f)
    }
}

/** Short answers about every part of the game. Open from You, any time. */
@Composable
fun HowToScreen(m: AppModel) {
    val t = LocalMad.current
    BackHandler { m.howOpen = false }
    Box(Modifier.fillMaxSize().background(t.bg).clickable(enabled = false) {}, contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 640.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Title("How to play", 36f)
            Body("Short answers. Nothing here is needed to start.", bold = true)
            for (s in HOWTO) NoteCard { Heading(s.title); Body(s.text, size = 16f) }
            PillButton("Back to You") { m.howOpen = false }
        }
    }
}

/** The page shown for a moment when the game opens. Tap to go straight in. */
@Composable
fun TitleScreen(m: AppModel, done: () -> Unit) {
    val calm = rememberCalm()
    val colors = listOf("#f3b32a", "#e4472f", "#d9477f", "#3338ad")
    var turn by remember { mutableIntStateOf(0) }
    val pop = remember { Animatable(if (calm) 1f else 0.7f) }
    val fade = remember { Animatable(if (calm) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!calm) { fade.animateTo(1f, spring(stiffness = Spring.StiffnessLow)); pop.animateTo(1f, spring(0.7f, Spring.StiffnessLow)) }
    }
    LaunchedEffect(Unit) {
        repeat(3) { delay(450); turn++ }
        delay(350)
        done()
    }
    Box(
        Modifier.fillMaxSize().background(colorOf("#a05679")).clickable { done() }
            .semantics(mergeDescendants = true) { contentDescription = "Madder. Tap to start." },
        contentAlignment = Alignment.Center,
    ) {
        Column(Modifier.alpha(fade.value), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(22.dp)) {
            Hat(m.e.hat, colors[turn % colors.size], false, Modifier.size(width = 190.dp, height = 150.dp).scale(pop.value))
            BasicText("Madder", style = mad(56f, FontWeight.Bold, Color.White, -2f))
            BasicText("Collect the colors of history", style = mad(18f, FontWeight.Normal, Color.White.copy(alpha = 0.9f)).copy(textAlign = TextAlign.Center))
        }
    }
}
