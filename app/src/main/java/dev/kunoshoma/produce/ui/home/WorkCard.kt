package dev.kunoshoma.produce.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.kunoshoma.produce.core.rules.WorkRules
import dev.kunoshoma.produce.domain.WorkStatus
import dev.kunoshoma.produce.ui.components.Pill
import dev.kunoshoma.produce.ui.components.ProduceCard
import dev.kunoshoma.produce.ui.theme.Accent

/** 楽だった / ふつう / きつかった の 3 択ボタン。真ん中（基本）を強調する。 */
@Composable
private fun WorkCostButtons(w: WorkStatus, enabled: Boolean, onRecord: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        w.costs.forEachIndexed { i, cost ->
            val label = "${WorkRules.levelLabel(i)}\n−$cost"
            val selected = w.recordedCost == cost
            if (selected || (w.recordedCost == null && i == 1)) {
                Button(onClick = { onRecord(cost) }, enabled = enabled, modifier = Modifier.weight(1f)) { Text(label, textAlign = androidx.compose.ui.text.style.TextAlign.Center) }
            } else {
                OutlinedButton(onClick = { onRecord(cost) }, enabled = enabled, modifier = Modifier.weight(1f)) { Text(label, textAlign = androidx.compose.ui.text.style.TextAlign.Center) }
            }
        }
    }
}

/** 終業後・未記録のときに 3 択画面や割り込み画面の上に出す、聞くだけのカード。 */
@Composable
fun WorkAskCard(w: WorkStatus, enabled: Boolean = true, onRecord: (Int) -> Unit) {
    if (!w.shouldAsk) return
    ProduceCard {
        Text("お仕事おつかれさま！今日の仕事どうだった？", fontWeight = FontWeight.Bold)
        Text("選んだぶん体力が減る。先に付けておくと 3 択が今の体力で引ける。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        WorkCostButtons(w, enabled, onRecord)
    }
}

/**
 * ホームの仕事カード（SPEC 3.9）。
 * - 仕事の日・終業前：時間の表示と「今日は休みだった」
 * - 仕事の日・終業後：3 択で消耗を記録（記録後も付け直せる）
 * - 休みの日：理由の表示と「休日出勤した」
 */
@Composable
fun WorkCard(
    w: WorkStatus,
    onRecord: (Int?) -> Unit,
    onDayOff: () -> Unit,
    onWorkday: (Boolean) -> Unit,
) {
    if (!w.enabled) return
    var confirmOff by remember { mutableStateOf(false) }
    ProduceCard {
        if (!w.isWorkday) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("今日は仕事なし", fontWeight = FontWeight.SemiBold)
                    w.reason?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
                TextButton(onClick = { onWorkday(true) }) { Text("仕事だった") }
            }
            return@ProduceCard
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("今日は仕事の日", fontWeight = FontWeight.SemiBold)
                    if (w.reason != null) { Spacer(Modifier.width(6.dp)); Pill(w.reason, Accent) }
                }
                Text("${w.startHour}:00〜${w.endHour}:00", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (w.reason == "休日出勤") {
                TextButton(onClick = { onWorkday(false) }) { Text("やっぱり休み") }
            } else {
                TextButton(onClick = { confirmOff = true }) { Text("今日は休みだった") }
            }
        }
        when {
            w.recordedCost != null -> {
                Spacer(Modifier.height(8.dp))
                val label = w.recordedLabel?.let { "$it・" } ?: ""
                Text("仕事の消耗：$label−${w.recordedCost}（体力 −${w.deducted}）", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(6.dp))
                Text("付け直す", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                WorkCostButtons(w, enabled = true) { onRecord(it) }
            }
            w.afterWork -> {
                Spacer(Modifier.height(8.dp))
                Text("お仕事おつかれさま！今日の仕事どうだった？", fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                WorkCostButtons(w, enabled = true) { onRecord(it) }
            }
            else -> {
                Text("${w.endHour} 時を過ぎたら、仕事の消耗（基本 −${w.costs.getOrElse(1) { 60 }}）を記録しよう", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    if (confirmOff) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { confirmOff = false },
            title = { Text("今日は休みにする？") },
            text = { Text("特別な休みとして登録する（設定からいつでも外せる）。記録済みの仕事の消耗は取り消して体力を戻す。") },
            confirmButton = { TextButton(onClick = { confirmOff = false; onDayOff() }) { Text("休みにする") } },
            dismissButton = { TextButton(onClick = { confirmOff = false }) { Text("やめる") } },
        )
    }
}
