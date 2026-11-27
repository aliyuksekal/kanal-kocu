package com.benim.kanalkocu;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.res.Configuration;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.ViewGroup;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.window.OnBackInvokedDispatcher;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.webkit.WebViewAssetLoader;

import org.json.JSONObject;

/**
 * Kanal Koçu ana ekranı: arayüz uygulamanın içinden (assets/www) güvenli bir
 * https adresiyle açılır. Dış bağlantılar tarayıcıda / YouTube uygulamasında açılır.
 */
public class AnaEkran extends Activity {

    static final String KOK = "https://appassets.androidplatform.net";
    static final String SAYFA = KOK + "/assets/www/index.html";
    static final int ISTEK_DOSYA = 11, ISTEK_YETKI = 12, ISTEK_VIDEO = 13;
    static final int ZEMIN = 0xFF0F0F12;

    WebView web;
    FrameLayout kok;
    Kopru kopru;
    private WebViewAssetLoader yukleyici;
    private ValueCallback<Uri[]> dosyaGeriDonus;
    final Handler ui = new Handler(Looper.getMainLooper());
    /* Paylaş menüsünden gelen video bağlantısı: sayfa hazır olunca alınır */
    volatile String paylasilan = "";

    @SuppressLint({"SetJavaScriptEnabled", "AddJavascriptInterface"})
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);

        kok = new FrameLayout(this);
        kok.setBackgroundColor(ZEMIN);
        web = new WebView(this);
        web.setBackgroundColor(Color.TRANSPARENT);
        web.setVerticalScrollBarEnabled(false);
        web.setHorizontalScrollBarEnabled(false);
        kok.addView(web, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(kok);
        cubuklar(true);

        // Kenardan kenara ekran: sistem çubukları ve klavye kadar boşluk
        ViewCompat.setOnApplyWindowInsetsListener(kok, (v, ic) -> {
            Insets s = ic.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            Insets k = ic.getInsets(WindowInsetsCompat.Type.ime());
            v.setPadding(s.left, s.top, s.right, Math.max(s.bottom, k.bottom));
            return WindowInsetsCompat.CONSUMED;
        });

        WebView.setWebContentsDebuggingEnabled((getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0);

        WebSettings ws = web.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        ws.setAllowFileAccess(false);
        ws.setAllowContentAccess(false);
        ws.setJavaScriptCanOpenWindowsAutomatically(false);
        ws.setSupportMultipleWindows(false);
        ws.setSupportZoom(false);
        ws.setBuiltInZoomControls(false);
        ws.setTextZoom(100);
        ws.setMediaPlaybackRequiresUserGesture(true);
        if (Build.VERSION.SDK_INT >= 26) ws.setSafeBrowsingEnabled(true);

        yukleyici = new WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this))
                .build();

        kopru = new Kopru(this);
        web.addJavascriptInterface(kopru, "KanalNative");

        web.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                return yukleyici.shouldInterceptRequest(r.getUrl());
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl();
                if (KOK.equals(u.getScheme() + "://" + u.getHost())) return false;
                disariAc(u.toString());
                return true;
            }

            @Override
            public void onPageStarted(WebView v, String url, android.graphics.Bitmap f) {
                kopru.guvenli = url != null && url.startsWith(KOK + "/");
            }
        });

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (dosyaGeriDonus != null) dosyaGeriDonus.onReceiveValue(null);
                dosyaGeriDonus = cb;
                Intent i = new Intent(Intent.ACTION_GET_CONTENT);
                i.setType("image/*");
                i.addCategory(Intent.CATEGORY_OPENABLE);
                try {
                    startActivityForResult(i, ISTEK_DOSYA);
                } catch (ActivityNotFoundException e) {
                    dosyaGeriDonus = null;
                    cb.onReceiveValue(null);
                }
                return true;
            }
        });

        // Android 13+ yeni geri hareketi: sayfa kendi içinde geri gider
        if (Build.VERSION.SDK_INT >= 33) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::geri);
        }

        paylasimiAl(getIntent());
        web.loadUrl(SAYFA);
        Bekci.planla(this);
    }

    @Override
    protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        setIntent(i);
        paylasimiAl(i);
        if (!paylasilan.isEmpty()) js("window.paylasimGeldi && window.paylasimGeldi()");
    }

    private void paylasimiAl(Intent i) {
        if (i == null) return;
        if (Intent.ACTION_SEND.equals(i.getAction())) {
            String m = i.getStringExtra(Intent.EXTRA_TEXT);
            if (m != null) paylasilan = m.length() > 2000 ? m.substring(0, 2000) : m;
        }
        String acil = i.getStringExtra("ac");
        if (acil != null) paylasilan = "ac:" + acil;
    }

    void geri() {
        web.evaluateJavascript("window.geriGit ? window.geriGit() : false", s -> {
            if (!"true".equals(s)) finish();
        });
    }

    @SuppressWarnings("deprecation")
    @Override
    public void onBackPressed() {
        geri();
    }

    /** Durum ve gezinme çubuğu simgelerinin rengi: koyu temada açık simgeler. */
    void cubuklar(boolean koyu) {
        WindowInsetsControllerCompat c = WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        c.setAppearanceLightStatusBars(!koyu);
        c.setAppearanceLightNavigationBars(!koyu);
        kok.setBackgroundColor(koyu ? ZEMIN : 0xFFF7F7FA);
    }

    void disariAc(String adres) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(adres));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Exception ignored) {
        }
    }

    void js(String kod) {
        ui.post(() -> {
            if (web != null) web.evaluateJavascript(kod, null);
        });
    }

    /** JS tarafındaki bekleyen isteği yanıtlar: window.__yanit(no, veri) */
    void yanitla(String no, JSONObject veri) {
        js("window.__yanit && window.__yanit(" + JSONObject.quote(no) + "," + veri.toString() + ")");
    }

    @Override
    protected void onActivityResult(int istek, int sonuc, Intent veri) {
        super.onActivityResult(istek, sonuc, veri);
        if (istek == ISTEK_DOSYA) {
            if (dosyaGeriDonus != null) {
                Uri[] u = null;
                if (sonuc == RESULT_OK && veri != null && veri.getData() != null) u = new Uri[]{veri.getData()};
                dosyaGeriDonus.onReceiveValue(u);
                dosyaGeriDonus = null;
            }
        } else if (istek == ISTEK_YETKI) {
            kopru.yetkiSonucu(sonuc, veri);
        } else if (istek == ISTEK_VIDEO) {
            kopru.videoSonucu(sonuc, veri);
        }
    }

    @Override
    public void onConfigurationChanged(Configuration c) {
        super.onConfigurationChanged(c);
        js("window.sistemTemaDegisti && window.sistemTemaDegisti()");
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (web != null) {
            web.onResume();
            // YouTube'dan dönünce bekleyen yüklemeyi aramaya başla
            js("window.uygulamaDondu && window.uygulamaDondu()");
        }
    }

    @Override
    protected void onPause() {
        if (web != null) web.onPause();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (web != null) {
            web.destroy();
            web = null;
        }
        super.onDestroy();
    }
}
