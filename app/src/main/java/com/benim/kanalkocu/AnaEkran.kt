package com.benim.kanalkocu

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import com.benim.kanalkocu.ui.KanalTema
import com.benim.kanalkocu.ui.UygulamaKoku
import com.benim.kanalkocu.veri.Yetki
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import kotlinx.coroutines.CompletableDeferred

/** Ekranlardan çağrılan telefon işlemleri (seçiciler, izinler) */
object Telefon {
    var videoSec: suspend () -> Uri? = { null }
    var resimSec: suspend () -> Uri? = { null }
    var bildirimIzni: () -> Unit = {}
    /** Uygulamaya her dönüşte artar (YouTube'dan dönünce yüklemeyi aramak için) */
    val donus = mutableIntStateOf(0)
    /** Bildirim ya da paylaşımdan gelen hedef ekran */
    val hedef = mutableStateOf<String?>(null)
}

class AnaEkran : AppCompatActivity() {
    private var yetkiBekleyen: CompletableDeferred<AuthorizationResult?>? = null
    private var dosyaBekleyen: CompletableDeferred<Uri?>? = null

    private val yetkiPenceresi = registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { r ->
        val sonuc = try { Identity.getAuthorizationClient(this).getAuthorizationResultFromIntent(r.data) } catch (_: Exception) { null }
        yetkiBekleyen?.complete(sonuc); yetkiBekleyen = null
    }
    private val videoSecici: ActivityResultLauncher<Array<String>> = registerForActivityResult(ActivityResultContracts.OpenDocument()) { u ->
        if (u != null) try { contentResolver.takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) {}
        dosyaBekleyen?.complete(u); dosyaBekleyen = null
    }
    private val resimSecici = registerForActivityResult(ActivityResultContracts.GetContent()) { u -> dosyaBekleyen?.complete(u); dosyaBekleyen = null }
    private val izin = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        enableEdgeToEdge(SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT), SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT))
        Yetki.pencere = { pi ->
            val d = CompletableDeferred<AuthorizationResult?>(); yetkiBekleyen = d
            yetkiPenceresi.launch(IntentSenderRequest.Builder(pi.intentSender).build()); d.await()
        }
        Telefon.videoSec = { val d = CompletableDeferred<Uri?>(); dosyaBekleyen = d; videoSecici.launch(arrayOf("video/*")); d.await() }
        Telefon.resimSec = { val d = CompletableDeferred<Uri?>(); dosyaBekleyen = d; resimSecici.launch("image/*"); d.await() }
        Telefon.bildirimIzni = { if (Build.VERSION.SDK_INT >= 33) izin.launch(Manifest.permission.POST_NOTIFICATIONS) }
        hedefAl(intent)
        setContent { KanalTema { UygulamaKoku() } }
    }

    override fun onNewIntent(i: Intent) { super.onNewIntent(i); setIntent(i); hedefAl(i) }

    override fun onResume() { super.onResume(); Telefon.donus.intValue++ }

    private fun hedefAl(i: Intent?) {
        if (i == null) return
        if (i.action == Intent.ACTION_SEND) i.getStringExtra(Intent.EXTRA_TEXT)?.let { Telefon.hedef.value = "paylas:" + it.take(2000) }
        i.getStringExtra("ac")?.let { Telefon.hedef.value = it }
    }
}
