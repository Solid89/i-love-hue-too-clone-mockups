package com.madder.game

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import madder.BGS
import madder.pathDone

@Composable
fun RootScreen(m: AppModel, withTitle: Boolean = false) {
    var showTitle by remember { mutableStateOf(withTitle) }
    val pl = m.pl
    // The Event page is always midnight blue, so the whole screen including the tab bar follows it.
    val theme = if (m.tab == Tab.Event && m.session == null) NightTheme else MadTheme.from(BGS.getOrNull(pl.bg)?.color ?: "#c9c9c9")
    CompositionLocalProvider(LocalMad provides theme) {
        Box(Modifier.fillMaxSize().background(theme.bg).windowInsetsPadding(WindowInsets.safeDrawing)) {
            LaunchedEffect(m.tab, m.session == null) { if (m.session == null) m.coachTab(current(m)) }
            if (m.session != null) PlayScreen(m)
            else Column(Modifier.fillMaxSize()) {
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                    val wide = maxWidth >= 600.dp
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                        when (m.tab) {
                            Tab.Path -> PathScreen(m, wide)
                            Tab.Today -> TodayScreen(m, wide)
                            Tab.Event -> EventScreen(m, wide)
                            Tab.Mix -> MixScreen(m, wide)
                            Tab.Shelf -> ShelfScreen(m, wide)
                            Tab.You -> YouScreen(m, wide)
                            else -> ComingSoon(m.tab)
                        }
                    }
                }
                TabBar(m)
            }
            if (m.session == null && m.tab == Tab.Path && m.e.pathDone(pl) >= 5 && pl.cas != true && !showTitle) CasualCard(m)
            m.card?.let { if (!showTitle) TutorialCard(m, it) }
            if (m.howOpen) HowToScreen(m)
            if (showTitle) TitleScreen(m) { showTitle = false }
        }
    }
}

private fun current(m: AppModel): Tab = if (m.tabOpen(m.tab) || m.tab == Tab.You || m.tab == Tab.Path) m.tab else Tab.Path

@Composable
private fun ComingSoon(tab: Tab) {
    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Title(tab.title)
        Body("This screen is not built in the Android app yet. The Path is the first one to play.")
    }
}

@Composable
private fun TabBar(m: AppModel) {
    val t = LocalMad.current
    Column(Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().heightIn(min = 1.dp).background(t.line))
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            for (tab in Tab.entries) if (m.tabOpen(tab)) {
                val on = m.tab == tab
                Box(
                    Modifier.heightIn(min = 52.dp).padding(horizontal = 6.dp).clickable(role = Role.Tab) { m.tab = tab },
                    contentAlignment = Alignment.Center,
                ) { BasicText(tab.title, style = mad(16f, if (on) FontWeight.Bold else FontWeight.Medium, if (on) t.ink else t.sub)) }
            }
        }
    }
}
