package com.benim.kanalkocu;

import android.Manifest;
import android.app.Activity;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.media.MediaMetadataRetriever;
import android.provider.OpenableColumns;
import android.util.Base64;
import java.io.File;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.webkit.JavascriptInterface;

import com.google.android.gms.auth.api.identity.AuthorizationRequest;
import com.google.android.gms.auth.api.identity.AuthorizationResult;
import com.google.android.gms.auth.api.identity.Identity;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.common.api.Scope;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Sayfa ile telefon arasındaki köprü. Yalnızca uygulamanın kendi sayfası kullanabilir. */
public class Kopru {

    static final String AYAR = "kanal";
    static final List<Scope> KAPSAM = Arrays.asList(
            new Scope("https://www.googleapis.com/auth/youtube.readonly"),
            new Scope("https://www.googleapis.com/auth/yt-analytics.readonly"),
            // video başlık/açıklama/etiket güncellemek için
            new Scope("https://www.googleapis.com/auth/youtube.force-ssl"));

    private final AnaEkran a;
    private final SharedPreferences ayar;
    private final ExecutorService is = Executors.newFixedThreadPool(4);
    volatile boolean guvenli = false;
    private volatile String bekleyenYetki, bekleyenVideo;

    Kopru(AnaEkran a) {
        this.a = a;
        this.ayar = a.getSharedPreferences(AYAR, Context.MODE_PRIVATE);
        Ag.hazirla(a);
    }

    /* Yalnızca bu adreslere istek gidebilir */
    static boolean izinliAdres(String adres) {
        try {
            URL u = new URL(adres);
            if (!"https".equals(u.getProtocol())) return false;
            String h = u.getHost().toLowerCase(Locale.ROOT);
            return h.equals("www.googleapis.com") || h.equals("youtubeanalytics.googleapis.com")
                    || h.equals("generativelanguage.googleapis.com") || h.equals("suggestqueries.google.com")
                    || h.equals("suggestqueries-clients6.youtube.com") || h.equals("www.youtube.com");
        } catch (Exception e) {
            return false;
        }
    }

    /** İnternet isteği (CORS sınırı olmadan). Sonuç: window.__yanit(no, {durum, metin}) */
    @JavascriptInterface
    public void istek(String no, String yontem, String adres, String basliklar, String govde) {
        if (!guvenli) return;
        is.execute(() -> {
            JSONObject s = new JSONObject();
            try {
                s.put("durum", 0);
                if (!izinliAdres(adres)) {
                    s.put("metin", "izinsiz adres");
                } else {
                    String[] r = Ag.gonder(yontem, adres, basliklar, govde);
                    s.put("durum", Integer.parseInt(r[0]));
                    s.put("metin", r[1]);
                }
            } catch (Exception e) {
                try {
                    s.put("metin", String.valueOf(e.getMessage()));
                } catch (Exception ignored) {
                }
            }
            a.yanitla(no, s);
        });
    }

    @JavascriptInterface
    public String ayarOku(String k) {
        if (!guvenli) return "";
        return ayar.getString(k, "");
    }

    @JavascriptInterface
    public void ayarYaz(String k, String v) {
        if (!guvenli) return;
        ayar.edit().putString(k, v == null ? "" : v).apply();
    }

    /** Google hesabıyla YouTube okuma ve Analytics izni. sor=false ise pencere açmadan dener. */
    @JavascriptInterface
    public void googleYetki(String no, boolean sor) {
        if (!guvenli) return;
        a.ui.post(() -> {
            AuthorizationRequest r = AuthorizationRequest.builder().setRequestedScopes(KAPSAM).build();
            Identity.getAuthorizationClient(a).authorize(r)
                    .addOnSuccessListener(res -> {
                        if (res.hasResolution()) {
                            if (!sor || res.getPendingIntent() == null) {
                                yetkiBitir(no, null, "izin_gerekli");
                                return;
                            }
                            try {
                                bekleyenYetki = no;
                                a.startIntentSenderForResult(res.getPendingIntent().getIntentSender(),
                                        AnaEkran.ISTEK_YETKI, null, 0, 0, 0);
                            } catch (Exception e) {
                                bekleyenYetki = null;
                                yetkiBitir(no, null, String.valueOf(e.getMessage()));
                            }
                        } else {
                            yetkiBitir(no, res.getAccessToken(), null);
                        }
                    })
                    .addOnFailureListener(e -> {
                        String m = String.valueOf(e.getMessage());
                        if (e instanceof ApiException) m = "kod:" + ((ApiException) e).getStatusCode() + " " + m;
                        yetkiBitir(no, null, m);
                    });
        });
    }

    void yetkiSonucu(int sonuc, Intent veri) {
        String no = bekleyenYetki;
        bekleyenYetki = null;
        if (no == null) return;
        try {
            AuthorizationResult r = Identity.getAuthorizationClient(a).getAuthorizationResultFromIntent(veri);
            yetkiBitir(no, r.getAccessToken(), r.getAccessToken() == null ? "iptal" : null);
        } catch (ApiException e) {
            yetkiBitir(no, null, "kod:" + e.getStatusCode());
        } catch (Exception e) {
            yetkiBitir(no, null, "iptal");
        }
    }

    private void yetkiBitir(String no, String jeton, String hata) {
        JSONObject s = new JSONObject();
        try {
            s.put("jeton", jeton == null ? "" : jeton);
            s.put("hata", hata == null ? "" : hata);
        } catch (Exception ignored) {
        }
        a.yanitla(no, s);
    }

    @JavascriptInterface
    public void kopyala(String metin) {
        if (!guvenli) return;
        a.ui.post(() -> {
            ClipboardManager c = (ClipboardManager) a.getSystemService(Context.CLIPBOARD_SERVICE);
            if (c != null) c.setPrimaryClip(ClipData.newPlainText("Kanal Koçu", metin));
        });
    }

    @JavascriptInterface
    public void paylas(String metin) {
        if (!guvenli) return;
        a.ui.post(() -> {
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("text/plain");
            i.putExtra(Intent.EXTRA_TEXT, metin);
            try {
                a.startActivity(Intent.createChooser(i, null));
            } catch (Exception ignored) {
            }
        });
    }

    @JavascriptInterface
    public void disariAc(String adres) {
        if (!guvenli || adres == null) return;
        Uri u = Uri.parse(adres);
        if (!"https".equals(u.getScheme())) return;
        a.ui.post(() -> a.disariAc(adres));
    }

    @JavascriptInterface
    public String dil() {
        return Locale.getDefault().getLanguage();
    }

    @JavascriptInterface
    public String surum() {
        return BuildConfig.VERSION_NAME;
    }

    @JavascriptInterface
    public void cubuk(boolean koyu) {
        if (!guvenli) return;
        a.ui.post(() -> a.cubuklar(koyu));
    }

    /** Paylaş menüsünden gelen metni bir kez verir. */
    @JavascriptInterface
    public String paylasilan() {
        if (!guvenli) return "";
        String s = a.paylasilan;
        a.paylasilan = "";
        return s;
    }

    @JavascriptInterface
    public boolean bildirimAcik() {
        if (Build.VERSION.SDK_INT < 33) return true;
        return a.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
    }

    @JavascriptInterface
    public void bildirimIzniIste() {
        if (!guvenli || Build.VERSION.SDK_INT < 33) return;
        a.ui.post(() -> a.requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 31));
    }

    /** Arka plan kontrolünü yeniden planlar (ayarlar değişince). */
    @JavascriptInterface
    public void bekciPlanla() {
        if (!guvenli) return;
        Bekci.planla(a);
    }

    @JavascriptInterface
    public void bekciSimdi() {
        if (!guvenli) return;
        Bekci.simdi(a);
    }

    /* ---------- Video yükleme yardımcıları ---------- */

    /** Telefondan video seçtirir. Sonuç: {uri, ad, boyut, sure, en, boy, mime, kare} */
    @JavascriptInterface
    public void videoSec(String no) {
        if (!guvenli) return;
        bekleyenVideo = no;
        a.ui.post(() -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("video/*");
            try {
                a.startActivityForResult(i, AnaEkran.ISTEK_VIDEO);
            } catch (Exception e) {
                bekleyenVideo = null;
                a.yanitla(no, new JSONObject());
            }
        });
    }

    void videoSonucu(int sonuc, Intent veri) {
        String no = bekleyenVideo;
        bekleyenVideo = null;
        if (no == null) return;
        if (sonuc != Activity.RESULT_OK || veri == null || veri.getData() == null) {
            a.yanitla(no, new JSONObject());
            return;
        }
        Uri u = veri.getData();
        try {
            a.getContentResolver().takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } catch (Exception ignored) {
        }
        is.execute(() -> {
            JSONObject s = new JSONObject();
            try {
                s.put("uri", u.toString());
                s.put("mime", String.valueOf(a.getContentResolver().getType(u)));
                try (Cursor c = a.getContentResolver().query(u, null, null, null, null)) {
                    if (c != null && c.moveToFirst()) {
                        int ad = c.getColumnIndex(OpenableColumns.DISPLAY_NAME), bo = c.getColumnIndex(OpenableColumns.SIZE);
                        if (ad >= 0) s.put("ad", c.getString(ad));
                        if (bo >= 0 && !c.isNull(bo)) s.put("boyut", c.getLong(bo));
                    }
                }
                MediaMetadataRetriever m = new MediaMetadataRetriever();
                try {
                    m.setDataSource(a, u);
                    String sure = m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
                    String en = m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH);
                    String boy = m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT);
                    String don = m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION);
                    s.put("sure", sure == null ? 0 : Long.parseLong(sure));
                    int w = en == null ? 0 : Integer.parseInt(en), h = boy == null ? 0 : Integer.parseInt(boy);
                    if ("90".equals(don) || "270".equals(don)) { int x = w; w = h; h = x; }
                    s.put("en", w);
                    s.put("boy", h);
                    Bitmap k = m.getFrameAtTime(1_000_000, MediaMetadataRetriever.OPTION_CLOSEST_SYNC);
                    if (k != null) {
                        int gen = 360, yuk = Math.max(1, Math.round(k.getHeight() * 360f / k.getWidth()));
                        Bitmap kk = Bitmap.createScaledBitmap(k, gen, yuk, true);
                        ByteArrayOutputStream o = new ByteArrayOutputStream();
                        kk.compress(Bitmap.CompressFormat.JPEG, 80, o);
                        s.put("kare", "data:image/jpeg;base64," + Base64.encodeToString(o.toByteArray(), Base64.NO_WRAP));
                    }
                } finally {
                    try { m.release(); } catch (Exception ignored) { }
                }
            } catch (Exception e) {
                try { s.put("hata", String.valueOf(e.getMessage())); } catch (Exception ignored) { }
            }
            a.yanitla(no, s);
        });
    }

    /** Videoyu Gemini Dosya API'sine yükler (ilerleme: window.__ilerleme(no, yüzde)). Sonuç: {durum, metin} */
    @JavascriptInterface
    public void geminiYukle(String no, String uriStr, String anahtar, String mime) {
        if (!guvenli) return;
        is.execute(() -> {
            JSONObject s = new JSONObject();
            File gecici = null;
            try {
                Uri u = Uri.parse(uriStr);
                long boyut = -1;
                try (android.content.res.AssetFileDescriptor fd = a.getContentResolver().openAssetFileDescriptor(u, "r")) {
                    if (fd != null) boyut = fd.getLength();
                } catch (Exception ignored) {
                }
                if (boyut <= 0) {
                    // boyutu bilinmiyorsa önce geçici dosyaya kopyala
                    gecici = new File(a.getCacheDir(), "yukleme.vid");
                    try (InputStream in = a.getContentResolver().openInputStream(u); OutputStream o = new java.io.FileOutputStream(gecici)) {
                        byte[] t = new byte[65536];
                        int n;
                        while ((n = in.read(t)) > 0) o.write(t, 0, n);
                    }
                    boyut = gecici.length();
                }
                String tur = (mime == null || mime.isEmpty() || "null".equals(mime)) ? "video/mp4" : mime;
                HttpURLConnection c1 = (HttpURLConnection) new URL("https://generativelanguage.googleapis.com/upload/v1beta/files").openConnection();
                c1.setRequestMethod("POST");
                c1.setConnectTimeout(30000);
                c1.setReadTimeout(60000);
                c1.setRequestProperty("x-goog-api-key", anahtar);
                c1.setRequestProperty("X-Goog-Upload-Protocol", "resumable");
                c1.setRequestProperty("X-Goog-Upload-Command", "start");
                c1.setRequestProperty("X-Goog-Upload-Header-Content-Length", String.valueOf(boyut));
                c1.setRequestProperty("X-Goog-Upload-Header-Content-Type", tur);
                c1.setRequestProperty("Content-Type", "application/json");
                if (!Ag.imza.isEmpty()) {
                    c1.setRequestProperty("X-Android-Package", Ag.paket);
                    c1.setRequestProperty("X-Android-Cert", Ag.imza);
                }
                c1.setDoOutput(true);
                try (OutputStream o = c1.getOutputStream()) {
                    o.write("{\"file\":{\"display_name\":\"kanalkocu\"}}".getBytes(StandardCharsets.UTF_8));
                }
                int d1 = c1.getResponseCode();
                String yer = c1.getHeaderField("x-goog-upload-url");
                if (d1 >= 300 || yer == null) {
                    s.put("durum", d1);
                    s.put("metin", oku(d1 >= 400 ? c1.getErrorStream() : c1.getInputStream()));
                    a.yanitla(no, s);
                    return;
                }
                HttpURLConnection c2 = (HttpURLConnection) new URL(yer).openConnection();
                c2.setRequestMethod("POST");
                c2.setConnectTimeout(30000);
                c2.setReadTimeout(300000);
                c2.setFixedLengthStreamingMode(boyut);
                c2.setRequestProperty("X-Goog-Upload-Offset", "0");
                c2.setRequestProperty("X-Goog-Upload-Command", "upload, finalize");
                c2.setDoOutput(true);
                try (InputStream in = gecici != null ? new java.io.FileInputStream(gecici) : a.getContentResolver().openInputStream(u);
                     OutputStream o = c2.getOutputStream()) {
                    byte[] t = new byte[65536];
                    long giden = 0;
                    int n, son = -1;
                    while ((n = in.read(t)) > 0) {
                        o.write(t, 0, n);
                        giden += n;
                        int yz = (int) (giden * 100 / boyut);
                        if (yz != son) {
                            son = yz;
                            a.js("window.__ilerleme && window.__ilerleme(" + JSONObject.quote(no) + "," + yz + ")");
                        }
                    }
                }
                int d2 = c2.getResponseCode();
                s.put("durum", d2);
                s.put("metin", oku(d2 >= 400 ? c2.getErrorStream() : c2.getInputStream()));
            } catch (Exception e) {
                try {
                    s.put("durum", 0);
                    s.put("metin", String.valueOf(e.getMessage()));
                } catch (Exception ignored) {
                }
            } finally {
                if (gecici != null) gecici.delete();
            }
            a.yanitla(no, s);
        });
    }

    private static String oku(InputStream in) throws Exception {
        if (in == null) return "";
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        byte[] t = new byte[8192];
        int n;
        while ((n = in.read(t)) > 0) b.write(t, 0, n);
        in.close();
        return b.toString("UTF-8");
    }

    /** Videoyu YouTube uygulamasının yükleme ekranına gönderir. YouTube yoksa paylaş menüsü açılır. */
    @JavascriptInterface
    public boolean youtubeyeGonder(String uriStr, String mime, String baslik) {
        if (!guvenli) return false;
        Uri u = Uri.parse(uriStr);
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType(mime == null || mime.isEmpty() || "null".equals(mime) ? "video/*" : mime);
        i.putExtra(Intent.EXTRA_STREAM, u);
        i.putExtra(Intent.EXTRA_TITLE, baslik);
        i.putExtra(Intent.EXTRA_SUBJECT, baslik);
        i.setClipData(ClipData.newRawUri("", u));
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        i.setPackage("com.google.android.youtube");
        try {
            a.startActivity(i);
            return true;
        } catch (Exception e) {
            i.setPackage(null);
            try {
                a.startActivity(Intent.createChooser(i, null).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
                return true;
            } catch (Exception e2) {
                return false;
            }
        }
    }

    /** Basit HTTP yardımcısı: hem köprü hem arka plan işçisi kullanır. */
    static class Ag {
        static volatile String paket = "", imza = "";

        /** Anahtar "Android uygulaması" ile kısıtlandıysa Google bu iki başlığa bakar. */
        static void hazirla(Context c) {
            if (!imza.isEmpty()) return;
            try {
                paket = c.getPackageName();
                android.content.pm.PackageManager pm = c.getPackageManager();
                android.content.pm.Signature[] imzalar;
                if (Build.VERSION.SDK_INT >= 28) {
                    imzalar = pm.getPackageInfo(paket, android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES)
                            .signingInfo.getApkContentsSigners();
                } else {
                    imzalar = pm.getPackageInfo(paket, android.content.pm.PackageManager.GET_SIGNATURES).signatures;
                }
                byte[] d = java.security.MessageDigest.getInstance("SHA-1").digest(imzalar[0].toByteArray());
                StringBuilder sb = new StringBuilder();
                for (byte x : d) sb.append(String.format(Locale.ROOT, "%02X", x));
                imza = sb.toString();
            } catch (Exception ignored) {
            }
        }

        static String[] gonder(String yontem, String adres, String basliklar, String govde) throws Exception {
            HttpURLConnection c = (HttpURLConnection) new URL(adres).openConnection();
            c.setConnectTimeout(20000);
            c.setReadTimeout(60000);
            c.setRequestMethod(yontem == null || yontem.isEmpty() ? "GET" : yontem);
            c.setRequestProperty("User-Agent", "KanalKocu/" + BuildConfig.VERSION_NAME + " (Android)");
            if (c.getURL().getHost().endsWith("googleapis.com") && !imza.isEmpty()) {
                c.setRequestProperty("X-Android-Package", paket);
                c.setRequestProperty("X-Android-Cert", imza);
            }
            if (basliklar != null && !basliklar.isEmpty()) {
                JSONObject b = new JSONObject(basliklar);
                Iterator<String> it = b.keys();
                while (it.hasNext()) {
                    String k = it.next();
                    c.setRequestProperty(k, b.getString(k));
                }
            }
            if (govde != null && !govde.isEmpty()) {
                c.setDoOutput(true);
                byte[] g = govde.getBytes(StandardCharsets.UTF_8);
                try (OutputStream o = c.getOutputStream()) {
                    o.write(g);
                }
            }
            int durum = c.getResponseCode();
            InputStream in = durum >= 400 ? c.getErrorStream() : c.getInputStream();
            String metin = "";
            if (in != null) {
                ByteArrayOutputStream b = new ByteArrayOutputStream();
                byte[] t = new byte[16384];
                int n, top = 0;
                while ((n = in.read(t)) > 0 && top < 8_000_000) {
                    b.write(t, 0, n);
                    top += n;
                }
                in.close();
                // Öneri servisi bazen Latin-1 döner; çoğu yanıt UTF-8
                String tur = c.getContentType();
                String cs = "UTF-8";
                if (tur != null && tur.toLowerCase(Locale.ROOT).contains("charset=")) {
                    cs = tur.substring(tur.toLowerCase(Locale.ROOT).indexOf("charset=") + 8).split(";")[0].trim();
                }
                try {
                    metin = b.toString(cs);
                } catch (Exception e) {
                    metin = b.toString("UTF-8");
                }
            }
            c.disconnect();
            return new String[]{String.valueOf(durum), metin};
        }
    }
}
