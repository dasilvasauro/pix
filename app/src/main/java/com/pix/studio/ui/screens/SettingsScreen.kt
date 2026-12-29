package com.pix.studio.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pix.studio.BuildConfig
import com.pix.studio.model.AccentOption
import com.pix.studio.ui.theme.LocalPixAccent
import com.pix.studio.ui.theme.MichromaFont
import com.pix.studio.ui.theme.PixColors
import com.pix.studio.ui.theme.PixUiFont

/**
 * Minimal pure AMOLED Settings screen:
 *  - Accent color configuration (Sistema / Azul Marinho / Branco / Laranja / Vermelho / Amarelo)
 *  - Interface sounds & tactile vibration toggles
 */
@Composable
fun SettingsScreen(
    soundEnabled: Boolean,
    hapticsEnabled: Boolean,
    accentOption: AccentOption,
    onSelectAccent: (AccentOption) -> Unit,
    onToggleSound: () -> Unit,
    onToggleHaptics: () -> Unit,
    onBack: () -> Unit
) {
    val accent = LocalPixAccent.current
    BackHandler { onBack() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PixColors.Void)
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(bottom = 28.dp)
    ) {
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
                fontFamily = PixUiFont,
                fontSize = 13.sp,
                letterSpacing = 1.6.sp
            )
        }

        HorizontalDivider(thickness = 0.75.dp, color = PixColors.HairlineSubtle)

        // Accent color selector
        Text(
            text = "COR DE ACENTO",
            color = PixColors.TextTertiary,
            fontFamily = PixUiFont,
            fontSize = 9.sp,
            letterSpacing = 1.4.sp,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
        )

        AccentOption.entries.forEach { option ->
            val selected = option == accentOption
            val previewSwatch = option.staticPalette().swatch
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectAccent(option) }
                    .padding(horizontal = 16.dp, vertical = 13.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .background(previewSwatch, RectangleShape)
                            .border(
                                width = if (selected) 1.5.dp else 0.75.dp,
                                color = if (selected) PixColors.TextPrimary else PixColors.Hairline,
                                shape = RectangleShape
                            )
                    )
                    Column {
                        Text(
                            text = option.label,
                            color = if (selected) PixColors.TextPrimary else PixColors.TextSecondary,
                            fontFamily = PixUiFont,
                            fontSize = 11.sp
                        )
                        if (option == AccentOption.SYSTEM) {
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "Dinâmico do celular (padrão: azul marinho)",
                                color = PixColors.TextTertiary,
                                fontFamily = PixUiFont,
                                fontSize = 8.sp
                            )
                        }
                    }
                }

                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(width = 16.dp, height = 2.dp)
                            .background(accent.foreground)
                    )
                }
            }
            HorizontalDivider(
                thickness = 0.5.dp,
                color = PixColors.HairlineSubtle,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Feedback section
        Text(
            text = "INTERFACE",
            color = PixColors.TextTertiary,
            fontFamily = PixUiFont,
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
            fontFamily = PixUiFont,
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
                fontSize = 12.sp,
                letterSpacing = 2.sp
            )
            Text(
                text = "v${BuildConfig.VERSION_NAME}",
                color = PixColors.TextSecondary,
                fontFamily = PixUiFont,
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
    val accent = LocalPixAccent.current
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
                fontFamily = PixUiFont,
                fontSize = 11.sp
            )
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = subtitle,
                color = PixColors.TextSecondary,
                fontFamily = PixUiFont,
                fontSize = 9.sp
            )
        }

        Box(
            modifier = Modifier
                .background(if (enabled) accent.fill else PixColors.Void, RectangleShape)
                .border(
                    width = 0.75.dp,
                    color = if (enabled) accent.fill else PixColors.Hairline,
                    shape = RectangleShape
                )
                .padding(horizontal = 12.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (enabled) "ON" else "OFF",
                color = if (enabled) accent.onFill else PixColors.TextTertiary,
                fontFamily = PixUiFont,
                fontSize = 9.sp,
                letterSpacing = 1.sp
            )
        }
    }
}
