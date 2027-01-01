package com.madder.game

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun Heading(text: String) {
    val t = LocalMad.current
    BasicText(text, Modifier.fillMaxWidth().semantics { contentDescription = text }, style = mad(21f, FontWeight.Bold, t.ink))
}

/** A boxed group of related settings. */
@Composable
fun NoteCard(content: @Composable () -> Unit) {
    val t = LocalMad.current
    Column(
        Modifier.fillMaxWidth().border(1.5.dp, t.line, RoundedCornerShape(16.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) { content() }
}

/** A row of choices where exactly one is picked. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Chips(items: List<String>, selected: Int, onPick: (Int) -> Unit) {
    val t = LocalMad.current
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for ((i, s) in items.withIndex()) {
            val on = i == selected
            Box(
                Modifier.heightIn(min = 44.dp)
                    .background(if (on) t.ink else Color.Transparent, CircleShape)
                    .border(2.dp, t.ink, CircleShape)
                    .semantics { role = Role.RadioButton; this.selected = on }
                    .clickable(role = Role.RadioButton) { onPick(i) }
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) { BasicText(s, style = mad(16f, FontWeight.SemiBold, if (on) t.bg else t.ink)) }
        }
    }
}

@Composable
fun Dot(hex: String, size: Float = 20f) {
    Box(Modifier.size(size.dp).background(colorOf(hex), CircleShape))
}

/** A single-line or multi-line text box. */
@Composable
fun Field(value: String, onChange: (String) -> Unit, hint: String, lines: Int = 1, label: String = hint) {
    val t = LocalMad.current
    Box(Modifier.fillMaxWidth().border(1.5.dp, t.line, RoundedCornerShape(12.dp)).padding(12.dp).semantics { contentDescription = label }) {
        BasicTextField(
            value, onChange, Modifier.fillMaxWidth(),
            textStyle = mad(17f, FontWeight.Normal, t.ink), cursorBrush = SolidColor(t.ink),
            minLines = lines, maxLines = if (lines == 1) 1 else 6,
            decorationBox = { inner -> if (value.isEmpty()) BasicText(hint, style = mad(17f, FontWeight.Normal, t.sub)); inner() },
        )
    }
}

/** A row of small boards that scrolls sideways. */
@Composable
fun SideRow(content: @Composable () -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) { content() }
}
