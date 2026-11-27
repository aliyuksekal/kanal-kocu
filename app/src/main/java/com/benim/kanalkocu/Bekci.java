package com.benim.kanalkocu;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import org.json.JSONArray;
import org.json.JSONObject;

import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/**
 * Arka plan bekçisi: birkaç saatte bir rakiplerin yeni videolarını kontrol eder,
 * kendi kanalının abone/izlenme anlık görüntüsünü kaydeder (büyüme grafiği için).
 */
public class Bekci extends Worker {

    static final String AD = "kanal-bekci";
    static final String KANAL = "uyarilar";

    public Bekci(@NonNull Context c, @NonNull WorkerParameters p) {
        super(c, p);
    }

    static void planla(Context c) {
        Constraints k = new Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build();
        PeriodicWorkRequest r = new PeriodicWorkRequest.Builder(Bekci.class, 4, TimeUnit.HOURS)
                .setConstraints(k).build();
        WorkManager.getInstance(c).enqueueUniquePeriodicWork(AD, ExistingPeriodicWorkPolicy.KEEP, r);
    }

    static void simdi(Context c) {
        Constraints k = new Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build();
        WorkManager.getInstance(c).enqueue(new OneTimeWorkRequest.Builder(Bekci.class).setConstraints(k).build());
    }

    @NonNull
    @Override
    public Result doWork() {
        Context c = getApplicationContext();
        SharedPreferences ay = c.getSharedPreferences(Kopru.AYAR, Context.MODE_PRIVATE);
        Kopru.Ag.hazirla(c);
        String anahtar = ay.getString("anahtar", "").trim();
        // API anahtarı yoksa Google girişinin iznini sessizce kullan (pencere açmadan)
        String jeton = anahtar.isEmpty() ? jetonAl(c) : null;
        if (anahtar.isEmpty() && jeton == null) return Result.success();
        yetki = anahtar.isEmpty() ? "" : anahtar;
        bearer = jeton == null ? "" : jeton;
        try {
            anlikKaydet(c, ay, anahtar);
        } catch (Exception ignored) {
        }
        try {
            if (!"0".equals(ay.getString("uyari", "1"))) rakipleriKontrol(c, ay, anahtar);
        } catch (Exception ignored) {
        }
        return Result.success();
    }

    private String yetki = "", bearer = "";

    private static String jetonAl(Context c) {
        try {
            com.google.android.gms.auth.api.identity.AuthorizationRequest r =
                    com.google.android.gms.auth.api.identity.AuthorizationRequest.builder().setRequestedScopes(Kopru.KAPSAM).build();
            com.google.android.gms.auth.api.identity.AuthorizationResult s = com.google.android.gms.tasks.Tasks.await(
                    com.google.android.gms.auth.api.identity.Identity.getAuthorizationClient(c).authorize(r), 30, TimeUnit.SECONDS);
            return s.hasResolution() ? null : s.getAccessToken();
        } catch (Exception e) {
            return null;
        }
    }

    /** Anahtar varsa ?key= ile, yoksa Google izniyle (Bearer) istek */
    private JSONObject al(String adres) throws Exception {
        String bas = "";
        if (!yetki.isEmpty()) adres += "&key=" + k(yetki);
        else bas = new JSONObject().put("Authorization", "Bearer " + bearer).toString();
        String[] r = Kopru.Ag.gonder("GET", adres, bas, "");
        if (!"200".equals(r[0])) throw new Exception("durum " + r[0]);
        return new JSONObject(r[1]);
    }

    private static String k(String s) throws Exception {
        return URLEncoder.encode(s, "UTF-8");
    }

    /** Kendi kanalının günlük sayıları: büyüme grafiği ve dönüm noktası bildirimi */
    private void anlikKaydet(Context c, SharedPreferences ay, String anahtar) throws Exception {
        String kanal = ay.getString("kanal", "").trim();
        if (kanal.isEmpty()) return;
        JSONObject j = al("https://www.googleapis.com/youtube/v3/channels?part=statistics&id=" + k(kanal) + "");
        JSONArray it = j.optJSONArray("items");
        if (it == null || it.length() == 0) return;
        JSONObject st = it.getJSONObject(0).getJSONObject("statistics");
        long abone = st.optLong("subscriberCount"), izl = st.optLong("viewCount"), vid = st.optLong("videoCount");
        String gun = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());

        JSONArray liste;
        try {
            liste = new JSONArray(ay.getString("anlik", "[]"));
        } catch (Exception e) {
            liste = new JSONArray();
        }
        long onceki = -1;
        if (liste.length() > 0) {
            JSONObject son = liste.getJSONObject(liste.length() - 1);
            onceki = son.optLong("a", -1);
            if (gun.equals(son.optString("g"))) liste.remove(liste.length() - 1);
        }
        JSONObject yeni = new JSONObject();
        yeni.put("g", gun);
        yeni.put("a", abone);
        yeni.put("i", izl);
        yeni.put("v", vid);
        liste.put(yeni);
        while (liste.length() > 730) liste.remove(0);
        ay.edit().putString("anlik", liste.toString()).apply();

        // Dönüm noktası: 100, 250, 500, 1000, 2500 ... abone
        if (onceki >= 0 && abone > onceki) {
            long[] esik = {100, 250, 500, 1000, 2500, 5000, 10000, 25000, 50000, 100000, 250000, 500000, 1000000};
            for (long e : esik) {
                if (onceki < e && abone >= e) {
                    bildir(c, 9000 + (int) (e % 1000), c.getString(R.string.tebrik_baslik),
                            String.format(c.getString(R.string.tebrik_govde), String.valueOf(e)), "panel");
                    break;
                }
            }
        }
    }

    /** Rakiplerin yeni videoları */
    private void rakipleriKontrol(Context c, SharedPreferences ay, String anahtar) throws Exception {
        JSONArray rakipler = new JSONArray(ay.getString("rakipler", "[]"));
        JSONObject gorulen;
        try {
            gorulen = new JSONObject(ay.getString("gorulen", "{}"));
        } catch (Exception e) {
            gorulen = new JSONObject();
        }
        int no = 100;
        for (int i = 0; i < rakipler.length() && i < 40; i++) {
            JSONObject r = rakipler.getJSONObject(i);
            String yukleme = r.optString("y");
            if (yukleme.isEmpty()) continue;
            JSONObject j;
            try {
                j = al("https://www.googleapis.com/youtube/v3/playlistItems?part=contentDetails,snippet&maxResults=1&playlistId="
                        + k(yukleme));
            } catch (Exception e) {
                continue;
            }
            JSONArray it = j.optJSONArray("items");
            if (it == null || it.length() == 0) continue;
            JSONObject v = it.getJSONObject(0);
            String vid = v.getJSONObject("contentDetails").optString("videoId");
            String baslik = v.getJSONObject("snippet").optString("title");
            String eski = gorulen.optString(yukleme, "");
            if (!vid.isEmpty() && !vid.equals(eski)) {
                if (!eski.isEmpty()) {
                    bildir(c, no++, String.format(c.getString(R.string.rakip_baslik), r.optString("ad")), baslik, "video:" + vid);
                }
                gorulen.put(yukleme, vid);
            }
        }
        ay.edit().putString("gorulen", gorulen.toString()).apply();
    }

    static void bildir(Context c, int no, String baslik, String govde, String ac) {
        if (Build.VERSION.SDK_INT >= 33
                && c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return;
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26 && nm != null && nm.getNotificationChannel(KANAL) == null) {
            nm.createNotificationChannel(new NotificationChannel(KANAL, c.getString(R.string.kanal_uyari), NotificationManager.IMPORTANCE_DEFAULT));
        }
        Intent i = new Intent(c, AnaEkran.class);
        i.putExtra("ac", ac);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pi = PendingIntent.getActivity(c, no, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        NotificationCompat.Builder b = new NotificationCompat.Builder(c, KANAL)
                .setSmallIcon(R.drawable.ic_bildirim)
                .setContentTitle(baslik)
                .setContentText(govde)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(govde))
                .setAutoCancel(true)
                .setContentIntent(pi);
        try {
            NotificationManagerCompat.from(c).notify(no, b.build());
        } catch (SecurityException ignored) {
        }
    }

}
