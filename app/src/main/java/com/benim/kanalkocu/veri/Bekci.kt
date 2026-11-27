package com.benim.kanalkocu.veri

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.benim.kanalkocu.AnaEkran
import com.benim.kanalkocu.R
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/** Arka plan: rakiplerin yeni videoları, günlük abone anlık görüntüsü ve dönüm noktası bildirimleri */
class Bekci(c: Context, p: WorkerParameters) : CoroutineWorker(c, p) {
    companion object {
        private const val AD = "kanal-bekci"
        private const val KANAL = "uyarilar"
        private fun kosul() = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
        fun planla(c: Context) = WorkManager.getInstance(c).enqueueUniquePeriodicWork(AD, ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<Bekci>(4, TimeUnit.HOURS).setConstraints(kosul()).build())
        fun simdi(c: Context) = WorkManager.getInstance(c).enqueue(OneTimeWorkRequestBuilder<Bekci>().setConstraints(kosul()).build())

        fun bildir(c: Context, no: Int, baslik: String, govde: String, ac: String) {
            if (Build.VERSION.SDK_INT >= 33 && c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
            val nm = c.getSystemService(NotificationManager::class.java)
            if (Build.VERSION.SDK_INT >= 26 && nm.getNotificationChannel(KANAL) == null)
                nm.createNotificationChannel(NotificationChannel(KANAL, c.getString(R.string.kanal_uyari), NotificationManager.IMPORTANCE_DEFAULT))
            val i = Intent(c, AnaEkran::class.java).putExtra("ac", ac).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            val pi = PendingIntent.getActivity(c, no, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val b = NotificationCompat.Builder(c, KANAL).setSmallIcon(R.drawable.ic_bildirim).setContentTitle(baslik).setContentText(govde)
                .setStyle(NotificationCompat.BigTextStyle().bigText(govde)).setAutoCancel(true).setContentIntent(pi)
            try { NotificationManagerCompat.from(c).notify(no, b.build()) } catch (_: SecurityException) {}
        }
    }

    override suspend fun doWork(): Result {
        val c = applicationContext
        Ayar.baslat(c); Onbellek.baslat(c); Ag.hazirla(c); YT.bag = c
        if (!Ayar.hazir()) return Result.success()
        // Google izni pencere açmadan alınamıyorsa (yeni izin gerekiyorsa) sessizce geç
        if (Ayar.anahtar.isBlank()) try { Yetki.al(c, false) } catch (_: Exception) { return Result.success() }
        try { anlik(c) } catch (_: Exception) {}
        try { if (Ayar.uyari) rakipler(c) } catch (_: Exception) {}
        return Result.success()
    }

    private suspend fun anlik(c: Context) {
        if (Ayar.kanal.isBlank()) return
        val onceki = YT.anliklar().lastOrNull()?.a ?: -1
        val k = YT.kanallar(listOf(Ayar.kanal), 0).firstOrNull() ?: return
        YT.anlikEkle(k)
        if (onceki >= 0 && k.abone > onceki) {
            val esik = longArrayOf(100, 250, 500, 1000, 2500, 5000, 10000, 25000, 50000, 100000, 250000, 500000, 1000000)
            esik.firstOrNull { onceki < it && k.abone >= it }?.let {
                bildir(c, 9000 + (it % 1000).toInt(), c.getString(R.string.tebrik_baslik), String.format(c.getString(R.string.tebrik_govde), it.toString()), "panel")
            }
        }
    }

    private suspend fun rakipler(c: Context) {
        val gorulen = Ayar.nesne("gorulen") ?: JSONObject()
        var no = 100
        Ayar.rakipler.take(40).forEach { r ->
            if (r.y.isBlank()) return@forEach
            val v = try { YT.al("playlistItems", mapOf("part" to "contentDetails,snippet", "maxResults" to 1, "playlistId" to r.y), 0) } catch (_: Exception) { return@forEach }
            val it0 = v.optJSONArray("items").nesneler().firstOrNull() ?: return@forEach
            val vid = it0.optJSONObject("contentDetails")?.optString("videoId") ?: return@forEach
            val eski = gorulen.optString(r.y)
            if (vid != eski) {
                if (eski.isNotEmpty()) bildir(c, no++, String.format(c.getString(R.string.rakip_baslik), r.ad), it0.optJSONObject("snippet")?.optString("title") ?: "", "video:$vid")
                gorulen.put(r.y, vid)
            }
        }
        Ayar.nesneKoy("gorulen", gorulen)
    }
}
