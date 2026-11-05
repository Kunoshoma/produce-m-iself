package dev.kunoshoma.produce.ui.avatar

import android.graphics.BitmapFactory
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import dev.kunoshoma.produce.avatar.AvatarImage
import dev.kunoshoma.produce.core.avatar.AvatarMood
import dev.kunoshoma.produce.ui.theme.Accent
import dev.kunoshoma.produce.ui.theme.NightSurfaceHigh
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** 自分で設定した立ち絵（表情ごと）。Activity が AvatarStore から流し込む。 */
val LocalAvatarImages = compositionLocalOf<Map<AvatarMood, AvatarImage>> { emptyMap() }

/**
 * 分身ちゃんの立ち絵。設定した画像があればそれ（その表情が無ければ「ふつう」の画像）、
 * 無ければ組み込みの分身ちゃんを描く。ふわっと上下に揺れる。
 */
@Composable
fun AvatarPortrait(mood: AvatarMood, modifier: Modifier = Modifier, animate: Boolean = true) {
    val images = LocalAvatarImages.current
    val image = images[mood] ?: images[AvatarMood.NORMAL]
    val bob = if (animate) {
        val t = rememberInfiniteTransition(label = "bob")
        val v by t.animateFloat(
            initialValue = 0f, targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "bobValue",
        )
        v
    } else 0f
    val m = modifier.graphicsLayer { translationY = -bob * 4.dp.toPx() }
    if (image != null) CustomPortrait(image, m) else DefaultAvatar(mood, m)
}

@Composable
private fun CustomPortrait(image: AvatarImage, modifier: Modifier) {
    val bitmap by produceState<ImageBitmap?>(initialValue = null, image.file.path, image.version) {
        value = withContext(Dispatchers.IO) { runCatching { BitmapFactory.decodeFile(image.file.path)?.asImageBitmap() }.getOrNull() }
    }
    val b = bitmap
    if (b == null) {
        Box(modifier)
    } else {
        Image(bitmap = b, contentDescription = "分身ちゃん", modifier = modifier, contentScale = ContentScale.Fit, alignment = Alignment.BottomCenter)
    }
}

/** 吹き出し。 */
@Composable
fun SpeechBubble(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier
            .background(NightSurfaceHigh, RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

// ---- 組み込みの分身ちゃん（自分の立ち絵を入れるまでの仮の子） ----

private val Hair = Color(0xFF6B4FA0)
private val HairShade = Color(0xFF55407F)
private val Skin = Color(0xFFFFE3D1)
private val Eye = Color(0xFF3A2A5C)
private val Blush = Color(0xFFFF8FA3)
private val Mouth = Color(0xFFC2415A)
private val Ribbon = Color(0xFFFF6FA5)
private val Tear = Color(0xFF7CC7FF)
private val Star = Color(0xFFFFD54F)

@Composable
fun DefaultAvatar(mood: AvatarMood, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val r = minOf(w * 0.30f, h * 0.24f)
        val cx = w / 2f
        val cy = h * 0.36f
        val stroke = r * 0.07f

        // 後ろ髪
        drawCircle(HairShade, radius = r * 1.12f, center = Offset(cx, cy))
        drawRoundRect(
            HairShade, topLeft = Offset(cx - r * 1.12f, cy), size = Size(r * 2.24f, r * 1.5f),
            cornerRadius = CornerRadius(r * 0.5f, r * 0.5f),
        )
        // 体（ワンピース）
        val body = Path().apply {
            moveTo(cx - r * 0.55f, cy + r * 0.95f)
            lineTo(cx + r * 0.55f, cy + r * 0.95f)
            lineTo(cx + r * 1.25f, h * 0.99f)
            lineTo(cx - r * 1.25f, h * 0.99f)
            close()
        }
        drawRect(Skin, topLeft = Offset(cx - r * 0.16f, cy + r * 0.8f), size = Size(r * 0.32f, r * 0.3f))
        drawPath(body, Accent)
        // 襟
        val collar = Path().apply {
            moveTo(cx - r * 0.5f, cy + r * 0.97f)
            lineTo(cx, cy + r * 1.35f)
            lineTo(cx + r * 0.5f, cy + r * 0.97f)
            close()
        }
        drawPath(collar, Color.White.copy(alpha = 0.85f))
        // 顔
        drawCircle(Skin, radius = r, center = Offset(cx, cy))
        // 前髪
        drawArc(
            Hair, startAngle = 180f, sweepAngle = 180f, useCenter = true,
            topLeft = Offset(cx - r * 1.06f, cy - r * 1.08f), size = Size(r * 2.12f, r * 1.3f),
        )
        val bangs = Path().apply {
            val top = cy - r * 0.45f
            moveTo(cx - r * 1.0f, top)
            val n = 5
            for (i in 0 until n) {
                val x0 = cx - r * 1.0f + (2f * r / n) * i
                val x1 = x0 + (2f * r / n)
                lineTo((x0 + x1) / 2f, top + r * if (i % 2 == 0) 0.32f else 0.22f)
                lineTo(x1, top)
            }
            close()
        }
        drawPath(bangs, Hair)
        // リボン
        val rx = cx + r * 0.62f
        val ry = cy - r * 0.92f
        drawPath(Path().apply { moveTo(rx, ry); lineTo(rx - r * 0.38f, ry - r * 0.22f); lineTo(rx - r * 0.32f, ry + r * 0.22f); close() }, Ribbon)
        drawPath(Path().apply { moveTo(rx, ry); lineTo(rx + r * 0.38f, ry - r * 0.22f); lineTo(rx + r * 0.32f, ry + r * 0.22f); close() }, Ribbon)
        drawCircle(Ribbon, radius = r * 0.09f, center = Offset(rx, ry))

        drawFace(mood, cx, cy, r, stroke)
    }
}

private fun DrawScope.drawFace(mood: AvatarMood, cx: Float, cy: Float, r: Float, stroke: Float) {
    val ey = cy + r * 0.12f
    val exs = listOf(cx - r * 0.4f, cx + r * 0.4f)
    val eyeW = r * 0.26f
    val eyeH = r * 0.36f
    fun openEye(x: Float, scale: Float = 1f) {
        drawOval(Eye, topLeft = Offset(x - eyeW * scale / 2, ey - eyeH * scale / 2), size = Size(eyeW * scale, eyeH * scale))
        drawCircle(Color.White, radius = eyeW * 0.2f * scale, center = Offset(x + eyeW * 0.15f, ey - eyeH * 0.18f))
    }
    fun arcEye(x: Float, up: Boolean) {
        // up = にっこり（^）、!up = 閉じ目（u）
        drawArc(
            Eye, startAngle = if (up) 200f else 20f, sweepAngle = 140f, useCenter = false,
            topLeft = Offset(x - eyeW * 0.7f, ey - eyeH * 0.3f), size = Size(eyeW * 1.4f, eyeH * 0.6f),
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
    }
    fun blush() {
        exs.forEach { x ->
            val bx = if (x < cx) x - r * 0.18f else x + r * 0.18f
            drawOval(Blush.copy(alpha = 0.45f), topLeft = Offset(bx - r * 0.16f, cy + r * 0.36f), size = Size(r * 0.32f, r * 0.14f))
        }
    }
    val my = cy + r * 0.52f
    when (mood) {
        AvatarMood.NORMAL -> {
            exs.forEach { openEye(it) }
            blush()
            drawArc(Mouth, 20f, 140f, false, Offset(cx - r * 0.16f, my - r * 0.1f), Size(r * 0.32f, r * 0.18f), style = Stroke(stroke, cap = StrokeCap.Round))
        }
        AvatarMood.HAPPY -> {
            exs.forEach { arcEye(it, up = true) }
            blush()
            drawArc(Mouth, 0f, 180f, true, Offset(cx - r * 0.2f, my - r * 0.12f), Size(r * 0.4f, r * 0.3f))
        }
        AvatarMood.SPARKLE -> {
            exs.forEach { x ->
                openEye(x, 1.1f)
                drawStar(Offset(x - eyeW * 0.1f, ey), r * 0.11f, Color.White)
            }
            blush()
            drawArc(Mouth, 0f, 180f, true, Offset(cx - r * 0.22f, my - r * 0.12f), Size(r * 0.44f, r * 0.34f))
            drawStar(Offset(cx - r * 1.25f, cy - r * 0.9f), r * 0.2f, Star)
            drawStar(Offset(cx + r * 1.3f, cy - r * 0.2f), r * 0.15f, Star)
            drawStar(Offset(cx - r * 1.35f, cy + r * 0.4f), r * 0.12f, Star)
        }
        AvatarMood.TIRED -> {
            exs.forEach { x ->
                // 半目：上半分を前髪色のまぶたで隠す
                openEye(x, 0.9f)
                drawRect(Skin, topLeft = Offset(x - eyeW, ey - eyeH * 0.6f), size = Size(eyeW * 2f, eyeH * 0.55f))
                drawLine(Eye, Offset(x - eyeW * 0.6f, ey - eyeH * 0.05f), Offset(x + eyeW * 0.6f, ey - eyeH * 0.05f), strokeWidth = stroke, cap = StrokeCap.Round)
            }
            val wave = Path().apply {
                moveTo(cx - r * 0.18f, my)
                cubicTo(cx - r * 0.09f, my - r * 0.06f, cx - r * 0.03f, my + r * 0.06f, cx, my)
                cubicTo(cx + r * 0.03f, my - r * 0.06f, cx + r * 0.09f, my + r * 0.06f, cx + r * 0.18f, my)
            }
            drawPath(wave, Mouth, style = Stroke(stroke, cap = StrokeCap.Round))
            drawDrop(Offset(cx + r * 1.0f, cy - r * 0.35f), r * 0.13f)
        }
        AvatarMood.SAD -> {
            exs.forEach { openEye(it, 0.85f) }
            // 下がり眉
            drawLine(Eye, Offset(exs[0] - eyeW * 0.6f, ey - eyeH * 0.75f), Offset(exs[0] + eyeW * 0.5f, ey - eyeH * 0.95f), strokeWidth = stroke * 0.8f, cap = StrokeCap.Round)
            drawLine(Eye, Offset(exs[1] + eyeW * 0.6f, ey - eyeH * 0.75f), Offset(exs[1] - eyeW * 0.5f, ey - eyeH * 0.95f), strokeWidth = stroke * 0.8f, cap = StrokeCap.Round)
            drawArc(Mouth, 200f, 140f, false, Offset(cx - r * 0.15f, my - r * 0.02f), Size(r * 0.3f, r * 0.18f), style = Stroke(stroke, cap = StrokeCap.Round))
            drawDrop(Offset(exs[1] + eyeW * 0.2f, ey + eyeH * 0.75f), r * 0.1f)
        }
        AvatarMood.SLEEPY -> {
            exs.forEach { arcEye(it, up = false) }
            blush()
            drawCircle(Mouth, radius = r * 0.06f, center = Offset(cx, my))
            // Zz
            val zx = cx + r * 1.05f
            val zy = cy - r * 1.0f
            listOf(1f to 0f, 0.7f to r * 0.45f).forEach { (s, dy) ->
                val z = r * 0.22f * s
                val p = Path().apply {
                    moveTo(zx - z + dy * 0.6f, zy - z + dy)
                    lineTo(zx + z + dy * 0.6f, zy - z + dy)
                    lineTo(zx - z + dy * 0.6f, zy + z + dy)
                    lineTo(zx + z + dy * 0.6f, zy + z + dy)
                }
                drawPath(p, Tear, style = Stroke(stroke * 0.8f, cap = StrokeCap.Round))
            }
        }
    }
}

private fun DrawScope.drawStar(c: Offset, size: Float, color: Color) {
    val p = Path().apply {
        moveTo(c.x, c.y - size)
        lineTo(c.x + size * 0.25f, c.y - size * 0.25f)
        lineTo(c.x + size, c.y)
        lineTo(c.x + size * 0.25f, c.y + size * 0.25f)
        lineTo(c.x, c.y + size)
        lineTo(c.x - size * 0.25f, c.y + size * 0.25f)
        lineTo(c.x - size, c.y)
        lineTo(c.x - size * 0.25f, c.y - size * 0.25f)
        close()
    }
    drawPath(p, color)
}

/** しずく（汗・涙）。 */
private fun DrawScope.drawDrop(c: Offset, size: Float) {
    drawCircle(Tear, radius = size, center = Offset(c.x, c.y + size * 0.5f))
    drawPath(
        Path().apply {
            moveTo(c.x, c.y - size * 1.4f)
            lineTo(c.x + size * 0.9f, c.y + size * 0.2f)
            lineTo(c.x - size * 0.9f, c.y + size * 0.2f)
            close()
        },
        Tear,
    )
}
