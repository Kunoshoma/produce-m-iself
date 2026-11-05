package dev.kunoshoma.produce.core.avatar

import dev.kunoshoma.produce.core.model.Condition
import dev.kunoshoma.produce.core.model.DayPart
import dev.kunoshoma.produce.core.model.LessonResult
import kotlin.random.Random

/**
 * 分身ちゃん（SPEC 11.2 の先行実装）。プロデュースする相手＝自分の分身。
 * 表情（立ち絵の差分）とセリフ、ステージ（アイドルとしての格）を状態から決める。
 */
enum class AvatarMood(val label: String) {
    NORMAL("ふつう"),
    HAPPY("うれしい"),
    SPARKLE("絶好調"),
    TIRED("つかれた"),
    SAD("しょんぼり"),
    SLEEPY("おやすみ"),
}

/** 分身ちゃんが今の状況を判断するための材料。 */
data class AvatarContext(
    val stamina: Int,
    val staminaMax: Int,
    val condition: Condition,
    val dayPart: DayPart,
    val lessonsToday: Int,
    val streak: Int,
    /** 直近（2 時間以内）のレッスン結果。なければ null。 */
    val recentResult: LessonResult? = null,
    val recentLessonName: String? = null,
    val isClosed: Boolean = false,
    val isOffDay: Boolean = false,
    val activeLesson: Boolean = false,
    /** 進行中のレッスンが「ながら OK」。 */
    val lessonAllowsApps: Boolean = false,
    val activeRest: Boolean = false,
    val comebackEligible: Boolean = false,
    /** 仕事の消耗をまだ聞いていない（終業後）。 */
    val askingWork: Boolean = false,
    /** 今日記録した仕事の消耗。 */
    val workCost: Int? = null,
    val themeAxisLabel: String? = null,
    /** 割り込み画面で娯楽アプリを止めたところか。 */
    val interrupting: Boolean = false,
)

/** アイドルとしての段階。獲得の累計で上がる。 */
data class Stage(val index: Int, val title: String, val minTotal: Int, val nextTotal: Int?) {
    /** 次のステージまでの進み具合 0.0〜1.0（最終段階は 1.0）。 */
    fun progress(total: Int): Float =
        if (nextTotal == null) 1f else ((total - minTotal).toFloat() / (nextTotal - minTotal)).coerceIn(0f, 1f)
}

object AvatarRules {
    /** ステージの閾値（累計獲得）。1 日 50 前後で、ひと月ほどで「新人アイドル」。 */
    val STAGES: List<Pair<Int, String>> = listOf(
        0 to "練習生",
        200 to "研修生",
        600 to "デビュー",
        1500 to "新人アイドル",
        3000 to "人気アイドル",
        6000 to "トップアイドル",
        10000 to "伝説のアイドル",
    )

    /** ファン数＝累計獲得 × 10（数字が大きいほうが楽しい）。 */
    fun fans(total: Int): Int = total.coerceAtLeast(0) * 10

    fun stage(total: Int): Stage {
        val t = total.coerceAtLeast(0)
        val i = STAGES.indexOfLast { t >= it.first }.coerceAtLeast(0)
        return Stage(i, STAGES[i].second, STAGES[i].first, STAGES.getOrNull(i + 1)?.first)
    }

    fun mood(c: AvatarContext): AvatarMood {
        val ratio = if (c.staminaMax > 0) c.stamina.toFloat() / c.staminaMax else 1f
        return when {
            c.isClosed -> AvatarMood.SLEEPY
            c.activeLesson -> if (ratio <= 0.3f) AvatarMood.TIRED else AvatarMood.HAPPY
            c.recentResult == LessonResult.FAILED -> AvatarMood.SAD
            c.recentResult == LessonResult.SUCCESS && ratio > 0.3f -> AvatarMood.HAPPY
            ratio <= 0.3f -> AvatarMood.TIRED
            c.isOffDay -> AvatarMood.HAPPY
            c.condition == Condition.EXCELLENT -> AvatarMood.SPARKLE
            c.condition == Condition.GOOD -> AvatarMood.HAPPY
            else -> AvatarMood.NORMAL
        }
    }

    /**
     * セリフ。[you] は呼び方（既定「プロデューサー」）。[tap] はタップ回数で、押すたびに別のセリフになる。
     * 同じ状況・同じ日なら同じセリフ（画面を描き直すたびに変わらない）。
     */
    fun line(c: AvatarContext, you: String, seed: Long, tap: Int = 0): String {
        val options = lines(c, you)
        if (options.isEmpty()) return "$you！"
        val r = Random(seed * 31 + options.size)
        val start = r.nextInt(options.size)
        return options[(start + tap) % options.size]
    }

    private fun lines(c: AvatarContext, you: String): List<String> {
        val ratio = if (c.staminaMax > 0) c.stamina.toFloat() / c.staminaMax else 1f
        return when {
            c.interrupting && c.activeLesson -> listOf(
                "$you、いまレッスン中だよ！最後まで見ててほしいな",
                "ちょっと待って！レッスン終わってからにしよ？",
                "いま集中してるところ…あとちょっとだから！",
            )
            c.interrupting -> listOf(
                "$you、それ見る前に…わたしのこと、どうする？",
                "ねえねえ、ちょっとだけ待って！",
                "休むならちゃんと休も。でも、レッスンもしたいな〜",
            )
            c.isClosed -> listOf(
                "おやすみ、$you。今日もおつかれさま",
                "明日もいっしょにがんばろうね。おやすみ〜",
            )
            c.askingWork -> listOf(
                "おかえり、$you！お仕事どうだった？",
                "お仕事おつかれさま！今日はどれくらい大変だった？",
            )
            c.activeLesson && c.lessonAllowsApps -> listOf(
                "音楽聴きながらいこ〜♪ いってらっしゃい！",
                "ながらでも続けたらえらい！がんばろ",
                "好きな曲だとテンション上がるよね〜",
            )
            c.activeLesson -> listOf(
                "レッスン中！ちゃんと見ててね",
                "がんばってるよ〜！終わったら褒めて！",
                "集中、集中…！",
            )
            c.activeRest -> listOf(
                "ちょっと休憩中〜。時間になったら戻るね",
                "休むのも大事なお仕事だよね",
            )
            c.recentResult == LessonResult.FAILED -> listOf(
                "うう…うまくいかなかった。でも正直に言えたから、次は +10% だよ",
                "失敗しちゃった…次はもっと短いのからやってみる？",
            )
            c.recentResult == LessonResult.SUCCESS -> listOf(
                "やった！${c.recentLessonName ?: "レッスン"}ちゃんとできたよ、$you！",
                "見てた？いまの、けっこうよかったよね！",
                "えへへ、ちょっと成長した気がする！",
            )
            c.recentResult == LessonResult.PARTIAL -> listOf(
                "うーん、ちょっと微妙だったかも。でも積み重ねだよね",
                "半分くらいはできた！次はもっといける",
            )
            ratio <= 0.3f && c.workCost != null && c.workCost >= 80 -> listOf(
                "お仕事きつかったね…今日は無理しないでいいよ",
                "もうへとへと…休んでも怒らない？",
            )
            ratio <= 0.3f -> listOf(
                "ちょっと疲れちゃった…休憩してもいい？",
                "体力ピンチ…軽いのか、休むのがいいな",
            )
            c.isOffDay -> listOf(
                "今日はオフ！ゆっくりしよ〜",
                "オフの日はオフ！ちゃんと休むのもプロデュースだよね",
            )
            c.comebackEligible && c.lessonsToday == 0 -> listOf(
                "ひさしぶり、$you！今日の 1 本目は気合い入るよ（+30%）",
                "待ってたよ〜！また一緒にやろ！",
            )
            c.condition == Condition.EXCELLENT -> listOf(
                "${c.streak} 日連続！絶好調だよ、$you！",
                "いまならなんでもできそう！どんどんいこ！",
            )
            c.lessonsToday == 0 && c.dayPart == DayPart.MORNING -> listOf(
                "おはよう、$you！今日はなにする？",
                "おはよ〜！今日もプロデュースよろしくね",
            ) + listOfNotNull(c.themeAxisLabel?.let { "今週のお題は「$it」だって。がんばるね！" })
            c.lessonsToday == 0 -> listOf(
                "$you、今日はまだレッスンしてないよ？",
                "ねえ、1 本だけやってみない？",
            ) + listOfNotNull(c.themeAxisLabel?.let { "今週のお題は「$it」！やるとボーナスつくよ" })
            c.lessonsToday >= 3 -> listOf(
                "今日はもう ${c.lessonsToday} 本！わたし、がんばってるよね？",
                "いっぱいやったね〜。そろそろ休憩もアリかも",
            )
            else -> listOf(
                "今日は ${c.lessonsToday} 本やったね。この調子！",
                "$you、次はどうする？",
                "もうちょっとだけ、いける気がする！",
            )
        }
    }

    /** レッスン結果を記録した直後のひとこと。 */
    fun resultLine(result: LessonResult, gain: Int, you: String, honesty: Boolean): String = when (result) {
        LessonResult.SUCCESS -> if (gain >= 20) "見て見て、+$gain！すごくない？ありがとう、$you！" else "+$gain！ちゃんとできたよ、$you！"
        LessonResult.PARTIAL -> "+$gain。ちょっと微妙だったけど、ちゃんと前に進んでるよ"
        LessonResult.FAILED -> if (honesty) "また失敗…でも正直に言ったから次も +10%！" else "うまくいかなかった…でも言ってくれてありがと。次は +10% だよ"
    }

    /** ステージが上がったときのひとこと。 */
    fun stageUpLine(stage: Stage, you: String): String = "やったー！「${stage.title}」になれたよ！$you のおかげ！"
}
