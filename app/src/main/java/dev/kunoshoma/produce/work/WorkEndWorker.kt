package dev.kunoshoma.produce.work

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import dev.kunoshoma.produce.data.settings.Settings
import dev.kunoshoma.produce.data.settings.SettingsRepository
import dev.kunoshoma.produce.domain.ProduceRepository
import dev.kunoshoma.produce.notify.Notifications
import kotlinx.coroutines.CancellationException
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit

/**
 * 終業時刻に「おつかれ！今日の仕事どうだった？」を通知する（SPEC 3.9）。
 * 毎日終業時刻に 1 回走り、仕事の日でまだ記録していなければ通知する。予約の仕方は ReportWorker の境界ジョブと同じ：
 * アプリ起動時は KEEP、自分自身は次回分を APPEND_OR_REPLACE、終業時刻を変えたときだけ REPLACE。
 */
class WorkEndWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface Deps {
        fun repo(): ProduceRepository
        fun settings(): SettingsRepository
        fun notifications(): Notifications
    }

    override suspend fun doWork(): Result {
        val deps = EntryPointAccessors.fromApplication(applicationContext, Deps::class.java)
        try {
            val status = deps.repo().workStatusNow()
            if (status.shouldAsk) deps.notifications().workEnd(status.costs)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "work end check failed", e)
        } finally {
            if (!isStopped) {
                val hour = runCatching { deps.settings().current().work.endHour }.getOrDefault(Settings().work.endHour)
                runCatching { scheduleNext(applicationContext, hour, ExistingWorkPolicy.APPEND_OR_REPLACE) }
                    .onFailure { Log.e(TAG, "schedule next work end failed", it) }
            }
        }
        return Result.success()
    }

    companion object {
        private const val TAG = "WorkEndWorker"
        private const val NAME = "work_end"

        /** アプリ起動時。予約済み・実行中なら触らない。 */
        fun schedule(context: Context, endHour: Int) = scheduleNext(context, endHour, ExistingWorkPolicy.KEEP)

        /** 次の終業時刻（＋1 分）に 1 回走らせる。 */
        fun scheduleNext(context: Context, endHour: Int, policy: ExistingWorkPolicy = ExistingWorkPolicy.REPLACE) {
            val zone = ZoneId.systemDefault()
            val now = Instant.now().atZone(zone)
            var next = now.toLocalDate().atTime(LocalTime.of(endHour.coerceIn(0, 23), 1)).atZone(zone)
            if (!next.isAfter(now)) next = next.plusDays(1)
            WorkManager.getInstance(context).enqueueUniqueWork(
                NAME,
                policy,
                OneTimeWorkRequestBuilder<WorkEndWorker>()
                    .setInitialDelay(Duration.between(now, next).toMillis(), TimeUnit.MILLISECONDS)
                    .build(),
            )
        }
    }
}
