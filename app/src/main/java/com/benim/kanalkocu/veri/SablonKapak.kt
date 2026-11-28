package com.benim.kanalkocu.veri

import android.graphics.*
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint

/**
 * Ücretsiz kapak: yapay zekâ görsel modeli olmadan telefonda çizilir.
 * Arka plan (videodan kare / fotoğraf) + koyulaştırma + büyük, kenarlıklı başlık yazısı.
 */
object SablonKapak {
    /** Vurgu (son satır) renkleri: sarı, kırmızı, mavi, yeşil, beyaz */
    val VURGU = intArrayOf(Color.parseColor("#FFD400"), Color.parseColor("#FF3B5C"), Color.parseColor("#3DF5FF"), Color.parseColor("#7CFF4F"), Color.WHITE)

    /** Yazı ayarları: konum = yazı bloğunun ortasının yüksekliğe oranı (0 üst, 1 alt), olcek = yazı büyüklüğü */
    data class Ayar(val konum: Float = -1f, val olcek: Float = 1f, val renk: Int = 0)

    fun ciz(arka: Bitmap?, yazi0: String, dikey: Boolean, tarz: Int = 0, ayar: Ayar = Ayar(renk = tarz)): Bitmap {
        val w = if (dikey) 1080 else 1280; val h = if (dikey) 1920 else 720
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        // Arka plan: ortadan kırpılmış, hafif büyütülmüş kare ya da degrade
        if (arka != null) {
            val o = maxOf(w.toFloat() / arka.width, h.toFloat() / arka.height) * 1.06f
            val bw = arka.width * o; val bh = arka.height * o
            val p = Paint(Paint.FILTER_BITMAP_FLAG).apply {
                colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(1.35f) }.apply { postConcat(ColorMatrix(floatArrayOf(1.12f, 0f, 0f, 0f, 6f, 0f, 1.12f, 0f, 0f, 6f, 0f, 0f, 1.12f, 0f, 6f, 0f, 0f, 0f, 1f, 0f))) })
            }
            c.drawBitmap(arka, null, RectF((w - bw) / 2, (h - bh) / 2, (w + bw) / 2, (h + bh) / 2), p)
        } else {
            c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint().apply { shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), Color.parseColor("#2A0B6B"), Color.parseColor("#C2187A"), Shader.TileMode.CLAMP) })
        }
        // Yazının okunması için koyulaştırma + kenar gölgesi
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint().apply { shader = LinearGradient(0f, 0f, 0f, h.toFloat(), intArrayOf(Color.argb(190, 0, 0, 0), Color.argb(40, 0, 0, 0), Color.argb(150, 0, 0, 0)), floatArrayOf(0f, .55f, 1f), Shader.TileMode.CLAMP) })
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint().apply { shader = RadialGradient(w / 2f, h / 2f, maxOf(w, h) * .75f, Color.TRANSPARENT, Color.argb(150, 0, 0, 0), Shader.TileMode.CLAMP) })

        val yazi = yazi0.trim().uppercase()
        if (yazi.isNotEmpty()) {
            val genislik = (w * 0.86f).toInt()
            var boy = (if (dikey) 156f else 112f) * ayar.olcek.coerceIn(0.5f, 1.6f)
            val yuz = Typeface.create("sans-serif-black", Typeface.BOLD)
            fun dolgu(renk: Int) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = yuz; textSize = boy; color = renk; letterSpacing = -0.01f }
            fun duzen(p: TextPaint) = StaticLayout.Builder.obtain(yazi, 0, yazi.length, p, genislik).setAlignment(Layout.Alignment.ALIGN_CENTER).setLineSpacing(0f, 0.92f).setIncludePad(false).build()
            var l = duzen(dolgu(Color.WHITE))
            while ((l.lineCount > (if (dikey) 4 else 3) || l.height > h * 0.42f) && boy > 48f) { boy -= 6f; l = duzen(dolgu(Color.WHITE)) }
            val x = (w - genislik) / 2f
            // Yazı bloğunu istenen yüksekliğe ortala; Shorts/Reels düğmelerinin olduğu üst/alt şeritten uzak tut
            val merkez = (if (ayar.konum < 0) (if (dikey) 0.30f else 0.28f) else ayar.konum) * h
            val ust = h * (if (dikey) 0.08f else 0.04f); val alt = h * (if (dikey) 0.80f else 0.96f)
            val yaziY = (merkez - l.height / 2f).coerceIn(ust, maxOf(ust, alt - l.height))
            c.save(); c.translate(x, yaziY)
            // Kalın siyah kenar
            val kenar = dolgu(Color.BLACK).apply { style = Paint.Style.STROKE; strokeWidth = boy * 0.16f; strokeJoin = Paint.Join.ROUND }
            duzen(kenar).draw(c)
            // Son kelime vurgulu renkte: önce beyaz, sonra son satır vurgulu
            val beyaz = dolgu(Color.WHITE).apply { setShadowLayer(18f, 0f, 6f, Color.argb(160, 0, 0, 0)) }
            val lb = duzen(beyaz)
            lb.draw(c)
            if (lb.lineCount > 1) {
                val s = lb.getLineStart(lb.lineCount - 1); val e = lb.getLineEnd(lb.lineCount - 1)
                val son = yazi.substring(s, e).trim()
                val vp = dolgu(VURGU[ayar.renk.mod(VURGU.size)])
                val sw = vp.measureText(son)
                c.drawText(son, (genislik - sw) / 2f, lb.getLineBaseline(lb.lineCount - 1).toFloat(), vp)
            }
            c.restore()
        }
        return b
    }
}
