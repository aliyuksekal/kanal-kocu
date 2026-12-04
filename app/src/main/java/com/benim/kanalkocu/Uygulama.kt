package com.benim.kanalkocu

import android.app.Application
import com.benim.kanalkocu.veri.Ag
import com.benim.kanalkocu.veri.Ayar
import com.benim.kanalkocu.veri.Bekci
import com.benim.kanalkocu.veri.NisIsci
import com.benim.kanalkocu.veri.Onbellek
import com.benim.kanalkocu.veri.YT

class Uygulama : Application() {
    override fun onCreate() {
        super.onCreate()
        Ayar.baslat(this)
        Onbellek.baslat(this)
        Ag.hazirla(this)
        YT.bag = this
        Bekci.planla(this)
        NisIsci.planla(this)
    }
}
