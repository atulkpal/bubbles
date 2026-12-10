package com.ashwathai.bubbles.ui.theme.soap

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Full-width rounded Soap button (the menu's style). [primary] glows in the lamp colour. */
@Composable
fun SoapButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    accent: Color = SoapColors.Lamp
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(50))
            .background(if (primary) accent.copy(alpha = 0.22f) else SoapColors.PillFill)
            .border(1.dp, if (primary) accent.copy(alpha = 0.8f) else SoapColors.PillStroke, RoundedCornerShape(50))
            .clickable(onClickLabel = label) { onClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(label, color = SoapColors.TextPrimary, fontSize = 16.sp, textAlign = TextAlign.Center)
    }
}

/** The night-room card used for pause and result screens. */
@Composable
fun SoapCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.verticalGradient(listOf(SoapColors.NightHaze, SoapColors.NightTop)))
            .border(1.dp, SoapColors.PillStroke, RoundedCornerShape(28.dp))
            .padding(horizontal = 24.dp, vertical = 28.dp),
        content = content
    )
}
