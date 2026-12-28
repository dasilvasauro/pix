package com.pix.studio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pix.studio.BuildConfig
import com.pix.studio.ui.theme.MichromaFont
import com.pix.studio.ui.theme.PixColors

/**
 * Minimal pure AMOLED Settings screen with straight architectural lines.
 */
@Composable
fun SettingsScreen(
    soundEnabled: Boolean,
    hapticsEnabled: Boolean,
    onToggleSound: () -> Unit,
    onToggleHaptics: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PixColors.Void)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Straight-line top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(PixColors.Void, RectangleShape)
                    .border(0.75.dp, PixColors.Hairline, RectangleShape)
                    .clickable { onBack() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Voltar",
                    tint = PixColors.TextPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = "CONFIGURAÇÕES",
                color = PixColors.TextPrimary,
                fontFamily = MichromaFont,
                fontSize = 13.sp,
                letterSpacing = 1.6.sp
            )
        }

        HorizontalDivider(thickness = 0.75.dp, color = PixColors.HairlineSubtle)

        // Feedback section
        Text(
            text = "INTERFACE",
            color = PixColors.TextTertiary,
            fontFamily = MichromaFont,
            fontSize = 9.sp,
            letterSpacing = 1.4.sp,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
        )

        SettingToggleRow(
            title = "Sons da interface",
            subtitle = "Cliques táteis sutis nos controles",
            enabled = soundEnabled,
            onClick = onToggleSound
        )

        HorizontalDivider(
            thickness = 0.75.dp,
            color = PixColors.HairlineSubtle,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        SettingToggleRow(
            title = "Vibração tátil",
            subtitle = "Resposta mecânica ao ajustar",
            enabled = hapticsEnabled,
            onClick = onToggleHaptics
        )

        HorizontalDivider(thickness = 0.75.dp, color = PixColors.HairlineSubtle)

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "SOBRE",
            color = PixColors.TextTertiary,
            fontFamily = MichromaFont,
            fontSize = 9.sp,
            letterSpacing = 1.4.sp,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "PIX",
                color = PixColors.TextPrimary,
                fontFamily = MichromaFont,
                fontSize = 11.sp,
                letterSpacing = 2.sp
            )
            Text(
                text = "v${BuildConfig.VERSION_NAME}",
                color = PixColors.TextSecondary,
                fontFamily = MichromaFont,
                fontSize = 10.sp
            )
        }

        HorizontalDivider(thickness = 0.75.dp, color = PixColors.HairlineSubtle)
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 18.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
            Text(
                text = title,
                color = PixColors.TextPrimary,
                fontFamily = MichromaFont,
                fontSize = 11.sp
            )
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = subtitle,
                color = PixColors.TextSecondary,
                fontFamily = MichromaFont,
                fontSize = 9.sp
            )
        }

        Box(
            modifier = Modifier
                .background(if (enabled) Color.White else PixColors.Void, RectangleShape)
                .border(
                    width = 0.75.dp,
                    color = if (enabled) Color.White else PixColors.Hairline,
                    shape = RectangleShape
                )
                .padding(horizontal = 12.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (enabled) "ON" else "OFF",
                color = if (enabled) PixColors.Void else PixColors.TextTertiary,
                fontFamily = MichromaFont,
                fontSize = 9.sp,
                letterSpacing = 1.sp
            )
        }
    }
}
