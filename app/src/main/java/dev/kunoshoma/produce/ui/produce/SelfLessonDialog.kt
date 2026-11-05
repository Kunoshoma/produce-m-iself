package dev.kunoshoma.produce.ui.produce

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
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
import dev.kunoshoma.produce.data.db.ActionTemplateEntity
import dev.kunoshoma.produce.domain.HomeState
import dev.kunoshoma.produce.ui.components.AxisDot

/**
 * 自主レッスン：3 択に出ていなくても、自分で選んで始める（時間帯の指定も無視）。
 * 「ながら OK」をオンにすると、このレッスン中は娯楽アプリ（音楽を流す YouTube など）を開いても止めない。
 */
@Composable
fun SelfLessonDialog(s: HomeState, onStart: (templateId: Long, allowApps: Boolean) -> Unit, onDismiss: () -> Unit) {
    val list = s.templates.filter { it.enabled && !it.deleted }
    var selected by remember { mutableStateOf<ActionTemplateEntity?>(null) }
    var allowApps by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("自主レッスン") },
        text = {
            Column {
                Text("やりたいものを選んで始める。3 択の引き直しは使わない。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.padding(top = 8.dp))
                Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                    if (list.isEmpty()) Text("有効なアクションがないよ。アクション管理で追加してね。")
                    list.forEach { t ->
                        val affordable = t.staminaCost <= s.day.stamina
                        Row(
                            Modifier.fillMaxWidth().clickable(enabled = affordable) { selected = t; allowApps = t.allowApps }.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = selected?.id == t.id, onClick = { selected = t; allowApps = t.allowApps }, enabled = affordable)
                            AxisDot(t.axis)
                            Spacer(Modifier.width(6.dp))
                            Column(Modifier.weight(1f)) {
                                Text(t.name, fontWeight = FontWeight.SemiBold, color = if (affordable) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    "${t.durationMin} 分 ・ 体力 −${t.staminaCost} ・ +${t.baseGain}" +
                                        (if (t.allowApps) " ・ ながら OK" else "") + (if (!affordable) " ・ 体力が足りない" else ""),
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                if (selected != null) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text("ながら OK")
                            Text("レッスン中も YouTube などを開ける（音楽を流しながら散歩など）。脱線に数えない", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = allowApps, onCheckedChange = { allowApps = it })
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { selected?.let { onStart(it.id, allowApps) } }, enabled = selected != null) { Text("始める") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("やめる") } },
    )
}
