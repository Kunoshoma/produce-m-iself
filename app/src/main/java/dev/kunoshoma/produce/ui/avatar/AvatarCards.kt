package dev.kunoshoma.produce.ui.avatar

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.kunoshoma.produce.core.avatar.AvatarRules
import dev.kunoshoma.produce.domain.HomeState
import dev.kunoshoma.produce.domain.avatarContext
import dev.kunoshoma.produce.domain.avatarSeed
import dev.kunoshoma.produce.ui.components.Pill
import dev.kunoshoma.produce.ui.components.ProduceCard
import dev.kunoshoma.produce.ui.theme.Accent
import java.text.NumberFormat

/**
 * ホームの一番上：分身ちゃんの立ち絵・ステージ・ファン数・ひとこと。
 * 立ち絵をタップすると次のセリフ。
 */
@Composable
fun AvatarCard(s: HomeState) {
    var tap by remember { mutableStateOf(0) }
    val ctx = s.avatarContext()
    val mood = AvatarRules.mood(ctx)
    val total = s.totals.values.sum()
    val stage = AvatarRules.stage(total)
    ProduceCard {
        Row(verticalAlignment = Alignment.Bottom) {
            AvatarPortrait(
                mood,
                Modifier.width(120.dp).height(170.dp)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { tap++ },
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(s.settings.avatarName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(6.dp))
                    Pill(stage.title, Accent)
                }
                Text(
                    "ファン ${NumberFormat.getIntegerInstance().format(AvatarRules.fans(total))} 人",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SpeechBubble(AvatarRules.line(ctx, s.settings.callYou, s.avatarSeed, tap), Modifier.fillMaxWidth())
            }
        }
        Spacer(Modifier.height(10.dp))
        val next = stage.nextTotal
        if (next != null) {
            val nextTitle = AvatarRules.STAGES.getOrNull(stage.index + 1)?.second ?: ""
            Text("「$nextTitle」まで あと ${next - total}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            LinearProgressIndicator(progress = { stage.progress(total) }, modifier = Modifier.fillMaxWidth(), color = Accent)
        } else {
            Text("最高ステージ到達！", style = MaterialTheme.typography.labelSmall, color = Accent)
        }
    }
}

/** 3 択画面・割り込み画面の上に出す小さい分身ちゃん＋ひとこと。 */
@Composable
fun AvatarHeader(s: HomeState, interrupting: Boolean = false, modifier: Modifier = Modifier) {
    var tap by remember { mutableStateOf(0) }
    val ctx = s.avatarContext(interrupting = interrupting)
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
        AvatarPortrait(
            AvatarRules.mood(ctx),
            Modifier.size(width = 72.dp, height = 100.dp)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { tap++ },
        )
        Spacer(Modifier.width(8.dp))
        SpeechBubble(AvatarRules.line(ctx, s.settings.callYou, s.avatarSeed + if (interrupting) 7 else 0, tap), Modifier.weight(1f))
    }
}
