package dev.kunoshoma.produce.avatar

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.kunoshoma.produce.core.avatar.AvatarMood
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/** 立ち絵 1 枚。[version] はファイルを差し替えたときに画面が読み直すためのキー。 */
data class AvatarImage(val file: File, val version: Long)

/**
 * 自分で選んだ立ち絵の保存先（アプリ専用の内部ストレージ）。
 * 写真ピッカーで選んだ画像を縮小して PNG で保存する（透過はそのまま残る）。権限は要らない。
 * 表情ごとに 1 枚。無い表情は「ふつう」の絵で代用し、それも無ければ組み込みの分身ちゃんを描く。
 */
@Singleton
class AvatarStore @Inject constructor(@ApplicationContext private val context: Context) {
    private val dir = File(context.filesDir, "avatar")

    private val _images = MutableStateFlow(scan())
    val images: StateFlow<Map<AvatarMood, AvatarImage>> = _images.asStateFlow()

    private fun file(mood: AvatarMood) = File(dir, "${mood.name.lowercase()}.png")

    private fun scan(): Map<AvatarMood, AvatarImage> =
        AvatarMood.entries.mapNotNull { m -> file(m).takeIf { it.isFile }?.let { m to AvatarImage(it, it.lastModified()) } }.toMap()

    /** 画像を取り込む。長辺 1200px までに縮める。 */
    suspend fun import(mood: AvatarMood, uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) } ?: error("画像を開けなかった")
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / sample > MAX_SIDE * 2) sample *= 2
            val decoded = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) }
                ?: error("画像を読めなかった")
            val scale = MAX_SIDE.toFloat() / maxOf(decoded.width, decoded.height)
            val bitmap = if (scale < 1f) {
                Bitmap.createScaledBitmap(decoded, (decoded.width * scale).toInt().coerceAtLeast(1), (decoded.height * scale).toInt().coerceAtLeast(1), true)
            } else {
                decoded
            }
            dir.mkdirs()
            val tmp = File(dir, "${mood.name.lowercase()}.tmp")
            tmp.outputStream().use { out -> check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) { "保存できなかった" } }
            val target = file(mood)
            if (target.exists()) target.delete()
            check(tmp.renameTo(target)) { "保存できなかった" }
            _images.value = scan()
        }
    }

    fun remove(mood: AvatarMood) {
        file(mood).delete()
        _images.value = scan()
    }

    private companion object {
        const val MAX_SIDE = 1200
    }
}
