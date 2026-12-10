package com.ashwathai.bubbles.ui.consent

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ashwathai.bubbles.R
import com.ashwathai.bubbles.ui.theme.soap.SoapButton
import com.ashwathai.bubbles.ui.theme.soap.SoapCard
import com.ashwathai.bubbles.ui.theme.soap.SoapColors

/**
 * One-time ad choice for EEA/UK/CH players (V1.4_SPEC §1). Two equal buttons, no close,
 * no pre-selection. Until answered, ads are non-personalised. Changeable in Settings.
 */
@Composable
fun AdConsentCard(accent: Color, onAllow: () -> Unit, onDeny: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(SoapColors.NightTop.copy(alpha = 0.7f))
            // Swallow touches so bubbles underneath don't pop while the card is up.
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
            .padding(24.dp)
            .testTag("ad_consent_card")
    ) {
        SoapCard {
            Text(
                stringResource(R.string.consent_title),
                color = SoapColors.TextPrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.Light,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(R.string.consent_body),
                color = SoapColors.TextSecondary,
                fontSize = 15.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(24.dp))
            SoapButton(stringResource(R.string.consent_allow), onAllow, Modifier.testTag("consent_allow"), accent = accent)
            Spacer(Modifier.height(12.dp))
            SoapButton(stringResource(R.string.consent_deny), onDeny, Modifier.testTag("consent_deny"), accent = accent)
        }
    }
}
