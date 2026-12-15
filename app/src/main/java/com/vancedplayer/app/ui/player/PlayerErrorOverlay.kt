package com.vancedplayer.app.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Oynatıcı hata ekranı. Tam ekranda mesaj + "YouTube'da aç" ve "Sonraki videoya geç" düğmeleri;
 * mini oynatıcı ve küçük pencerede (PiP) yalnızca kısa bir uyarı.
 */
@Composable
internal fun PlayerErrorOverlay(
    info: PlayerErrorInfo,
    compact: Boolean,
    countdown: Int?,
    autoSkipStopped: Boolean,
    onOpenYouTube: () -> Unit,
    onNext: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xF2000000))
            .padding(if (compact) 4.dp else 12.dp),
        contentAlignment = Alignment.Center
    ) {
        if (compact) {
            Text(
                "Oynatılamıyor",
                color = Color.White,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                maxLines = 2
            )
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(info.message, color = Color.White, fontSize = 13.sp, textAlign = TextAlign.Center)
                if (countdown != null) {
                    Text(
                        "$countdown sn içinde sonraki videoya geçiliyor…",
                        color = Color(0xFFBBBBBB),
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                } else if (autoSkipStopped) {
                    Text(
                        "Üst üste ${PlayerErrors.MAX_CONSECUTIVE} video oynatılamadı; otomatik geçiş durduruldu.",
                        color = Color(0xFFBBBBBB),
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (info.canOpenOnYouTube) {
                        Button(
                            onClick = onOpenYouTube,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) { Text("YouTube'da aç", fontSize = 12.sp) }
                    }
                    if (onNext != null) {
                        OutlinedButton(
                            onClick = onNext,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) { Text("Sonraki videoya geç", fontSize = 12.sp, color = Color.White) }
                    }
                }
            }
        }
    }
}
