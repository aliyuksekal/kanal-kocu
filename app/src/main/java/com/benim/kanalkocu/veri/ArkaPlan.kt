package com.benim.kanalkocu.veri

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.benim.kanalkocu.AnaEkran
import com.benim.kanalkocu.R
import java.util.concurrent.atomic.AtomicInteger

/**
 * Uzun işler (video yükleme, Gemini analizi, kapak çizimi) sürerken uygulama arka plana atılsa da
 * telefon internetini kesmesin diye ön plan hizmeti + ilerleme bildirimi.
 */
object ArkaPlan {
    private const val KANAL = "isler"
    const val NO = 7100
    private val sayac = AtomicInteger(0)
    @Volatile var metin = ""
    @Volatile var yuzde = -1
    /** Uygulama ekranda mı (AnaEkran günceller) */
    @Volatile var onde = true
    /** Hizmet startForeground'u çağırdı mı (çağırmadan durdurmak Android'de çökmeye yol açar) */
    @Volatile var servisAcik = false

    private fun kanal(c: Context) {
        if (Build.VERSION.SDK_INT >= 26) {
            val nm = c.getSystemService(NotificationManager::class.java)
            if (nm.getNotificationChannel(KANAL) == null) nm.createNotificationChannel(NotificationChannel(KANAL, c.getString(R.string.isBildirimKanal), NotificationManager.IMPORTANCE_LOW))
        }
    }

    fun bildirim(c: Context): Notification {
        kanal(c)
        val pi = PendingIntent.getActivity(c, 0, Intent(c, AnaEkran::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        return NotificationCompat.Builder(c, KANAL).setSmallIcon(R.drawable.ic_bildirim).setContentTitle(c.getString(R.string.uyg_ad))
            .setContentText(metin.ifBlank { c.getString(R.string.isSuruyor) }).setOngoing(true).setOnlyAlertOnce(true).setContentIntent(pi)
            .setProgress(100, yuzde.coerceAtLeast(0), yuzde !in 0..100).build()
    }

    fun aktif() = sayac.get() > 0

    /** İş başlarken çağrılır (iç içe çağrılar sayılır) */
    fun basla(c: Context, m: String) {
        metin = m; yuzde = -1
        if (sayac.getAndIncrement() == 0) try { ContextCompat.startForegroundService(c, Intent(c, ArkaPlanServis::class.java)) } catch (_: Exception) {}
        else guncelle(c, m, -1)
    }

    fun guncelle(c: Context, m: String, y: Int) {
        metin = m; yuzde = y
        if (sayac.get() > 0) try { c.getSystemService(NotificationManager::class.java).notify(NO, bildirim(c)) } catch (_: Exception) {}
    }

    /** İş bitince; uygulama arka plandaysa sonuç bildirimi gösterir */
    fun bitir(c: Context, sonuc: String? = null) {
        if (sayac.decrementAndGet() <= 0) {
            sayac.set(0)
            if (servisAcik) { servisAcik = false; try { c.stopService(Intent(c, ArkaPlanServis::class.java)) } catch (_: Exception) {} }
            if (!onde && sonuc != null) Bekci.bildir(c, NO + 1, c.getString(R.string.uyg_ad), sonuc, "")
        }
    }

    /** Bir işi ön plan hizmeti içinde çalıştırır */
    suspend fun <T> ile(c: Context, m: String, bitti: String? = null, is_: suspend () -> T): T {
        basla(c, m)
        var tamam = false
        try { return is_().also { tamam = true } } finally { bitir(c, if (tamam) bitti else c.getString(R.string.isHata)) }
    }
}

class ArkaPlanServis : Service() {
    override fun onBind(i: Intent?): IBinder? = null
    override fun onStartCommand(i: Intent?, f: Int, id: Int): Int {
        try {
            if (Build.VERSION.SDK_INT >= 29) startForeground(ArkaPlan.NO, ArkaPlan.bildirim(this), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
            else startForeground(ArkaPlan.NO, ArkaPlan.bildirim(this))
            ArkaPlan.servisAcik = true
            // İş bu arada bittiyse hemen kapan
            if (!isAktif()) { ArkaPlan.servisAcik = false; stopSelf() }
        } catch (_: Exception) { stopSelf() }
        return START_NOT_STICKY
    }
    private fun isAktif() = ArkaPlan.aktif()
    override fun onTimeout(startId: Int, fgsType: Int) { ArkaPlan.servisAcik = false; stopSelf() }
}
