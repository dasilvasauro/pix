package com.pix.studio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pix.studio.ui.theme.LocalPixAccent
import com.pix.studio.ui.theme.MichromaFont
import com.pix.studio.ui.theme.PixColors

/**
 * Pure AMOLED straight-line confirmation dialog for destructive actions
 * (resetting all adjustments, removing a photo from a frame, deleting a recipe, etc.).
 */
@Composable
fun PixConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    isDestructive: Boolean = true,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val accent = LocalPixAccent.current
    val confirmBg = if (isDestructive) PixColors.Danger else accent.fill
    val confirmBorder = if (isDestructive) PixColors.Danger else accent.foreground

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RectangleShape,
        containerColor = PixColors.CardElevated,
        title = {
            Text(
                text = title.uppercase(),
                color = PixColors.TextPrimary,
                fontFamily = MichromaFont,
                fontSize = 11.sp,
                letterSpacing = 1.sp
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = message,
                    color = PixColors.TextSecondary,
                    fontFamily = MichromaFont,
                    fontSize = 8.sp,
                    lineHeight = 13.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
            }
        },
        confirmButton = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .background(PixColors.Void, RectangleShape)
                        .border(0.75.dp, PixColors.Hairline, RectangleShape)
                        .clickable { onDismiss() }
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "CANCELAR",
                        color = PixColors.TextSecondary,
                        fontFamily = MichromaFont,
                        fontSize = 8.sp,
                        letterSpacing = 0.7.sp
                    )
                }

                Box(
                    modifier = Modifier
                        .background(confirmBg, RectangleShape)
                        .border(0.75.dp, confirmBorder, RectangleShape)
                        .clickable { onConfirm() }
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = confirmLabel.uppercase(),
                        color = PixColors.TextPrimary,
                        fontFamily = MichromaFont,
                        fontSize = 8.sp,
                        letterSpacing = 0.7.sp
                    )
                }
            }
        },
        dismissButton = null
    )
}
