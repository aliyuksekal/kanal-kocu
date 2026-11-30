#!/usr/bin/env python3
"""Niş Bulucu gece tarayıcısı.

YouTube Data API ile yükselen (yeni açılıp hızla büyüyen) kanalları ve
abone sayısına göre normalin çok üstünde izlenen (patlayan) videoları bulur.
Önceki veritabanını (nis.json) okur, kanalların günlük anlık görüntülerini ekler,
böylece veritabanı her gün büyür ve gerçek büyüme hızı hesaplanır.

Kullanım:  YT_ANAHTAR=... python3 nis_tara.py tohumlar.txt eski_veri.json yeni_veri.json nis.json
  veri.json: tam veritabanı (günlük geçmişle), nis.json: uygulamanın indirdiği küçük dosya
Yalnızca Python standart kitaplığı kullanır.
"""
import datetime as dt
import json
import math
import os
import re
import sys
import time
import urllib.error
import urllib.parse
import urllib.request

TABAN = "https://www.googleapis.com/youtube/v3/"
ANAHTAR = os.environ.get("YT_ANAHTAR", "").strip()
GUNLUK_ARAMA = int(os.environ.get("NIS_ARAMA", "55"))  # arama başı 100 birim
KOTA_SINIRI = 9000                                     # günlük 10.000'in altında kal
EN_COK_KANAL = 4000
EN_COK_VIDEO = 400
GECMIS_GUN = 45

kota = 0
BUGUN = dt.datetime.now(dt.timezone.utc)
GUN = BUGUN.strftime("%Y-%m-%d")


def api(yol, birim, **p):
    global kota
    if kota + birim > KOTA_SINIRI:
        raise RuntimeError("kota")
    p = {k: v for k, v in p.items() if v not in (None, "")}
    p["key"] = ANAHTAR
    adres = TABAN + yol + "?" + urllib.parse.urlencode(p)
    for deneme in range(3):
        try:
            with urllib.request.urlopen(adres, timeout=40) as r:
                kota += birim
                return json.loads(r.read().decode("utf-8"))
        except urllib.error.HTTPError as e:
            govde = e.read().decode("utf-8", "replace")
            if e.code == 403 and "quota" in govde.lower():
                raise RuntimeError("kota")
            if e.code >= 500 and deneme < 2:
                time.sleep(3)
                continue
            print(f"API hatası {yol} {e.code}: {govde[:300]}", file=sys.stderr)
            return {}
        except Exception as e:  # ağ
            if deneme < 2:
                time.sleep(3)
                continue
            print(f"Ağ hatası {yol}: {e}", file=sys.stderr)
            return {}
    return {}


def tarih(s):
    try:
        return dt.datetime.fromisoformat(s.replace("Z", "+00:00"))
    except Exception:
        return BUGUN


def sure_sn(iso):
    m = re.match(r"P(?:(\d+)D)?T?(?:(\d+)H)?(?:(\d+)M)?(?:(\d+)S)?", iso or "")
    if not m:
        return 0
    g = [int(x or 0) for x in m.groups()]
    return g[0] * 86400 + g[1] * 3600 + g[2] * 60 + g[3]


def resim(sn):
    t = sn.get("thumbnails") or {}
    for k in ("medium", "default", "high"):
        u = (t.get(k) or {}).get("url")
        if u:
            return u
    return ""


def tohumlari_oku(yol):
    konular = []
    with open(yol, encoding="utf-8") as f:
        for satir in f:
            satir = satir.strip()
            if not satir or satir.startswith("#") or ":" not in satir:
                continue
            konu, kelimeler = satir.split(":", 1)
            for k in kelimeler.split(","):
                if k.strip():
                    konular.append((konu.strip(), k.strip()))
    return konular


def videolari_al(idler):
    out = {}
    idler = list(dict.fromkeys(i for i in idler if i))
    for i in range(0, len(idler), 50):
        try:
            j = api("videos", 1, part="snippet,statistics,contentDetails", id=",".join(idler[i:i + 50]), maxResults=50)
        except RuntimeError:
            break
        for v in j.get("items", []):
            sn, st = v.get("snippet", {}), v.get("statistics", {})
            out[v["id"]] = {
                "id": v["id"], "b": sn.get("title", ""), "k": sn.get("channelId", ""), "ka": sn.get("channelTitle", ""),
                "y": sn.get("publishedAt", "")[:10], "i": int(st.get("viewCount", 0) or 0),
                "s": sure_sn(v.get("contentDetails", {}).get("duration")), "c": sn.get("categoryId", ""),
            }
    return out


def kanallari_al(idler):
    out = {}
    idler = list(dict.fromkeys(i for i in idler if i))
    for i in range(0, len(idler), 50):
        try:
            j = api("channels", 1, part="snippet,statistics", id=",".join(idler[i:i + 50]), maxResults=50)
        except RuntimeError:
            break
        for c in j.get("items", []):
            sn, st = c.get("snippet", {}), c.get("statistics", {})
            out[c["id"]] = {
                "ad": sn.get("title", ""), "r": resim(sn), "u": sn.get("country", ""),
                "ac": sn.get("publishedAt", "")[:10],
                "a": 0 if st.get("hiddenSubscriberCount") else int(st.get("subscriberCount", 0) or 0),
                "i": int(st.get("viewCount", 0) or 0), "v": int(st.get("videoCount", 0) or 0),
            }
    return out


def gun_farki(a, b):
    try:
        return (dt.date.fromisoformat(b) - dt.date.fromisoformat(a)).days
    except Exception:
        return 0


def hesapla(k):
    """Büyüme ve fırsat puanı"""
    yas = max(1, gun_farki(k["ac"], GUN))
    g = k.get("g", [])
    gunluk_abone = gunluk_izl = None
    if len(g) >= 2:
        ilk, son = g[0], g[-1]
        gun = gun_farki(ilk[0], son[0])
        if gun >= 1:
            gunluk_abone = max(0.0, (son[1] - ilk[1]) / gun)
            gunluk_izl = max(0.0, (son[2] - ilk[2]) / gun)
    if gunluk_abone is None:
        gunluk_abone = k["a"] / yas
        gunluk_izl = k["i"] / yas
    k["ga"] = round(gunluk_abone, 1)
    k["gi"] = round(gunluk_izl)
    ort = k["i"] / max(1, k["v"])
    oran = ort / max(100, k["a"])
    puan = (
        32 * min(1.0, math.log10(1 + oran * 4) / math.log10(9))
        + 24 * (1 - min(yas, 730) / 730)
        + 28 * min(1.0, math.log10(1 + gunluk_izl) / 5.5)
        + 16 * min(1.0, 40 / max(40, k["v"]))
    )
    k["p"] = int(round(max(0, min(100, puan))))
    return k


def main():
    if not ANAHTAR:
        print("YT_ANAHTAR gizlisi yok. GitHub > Settings > Secrets > Actions > YT_ANAHTAR ekle.")
        sys.exit(1)
    tohum_yol, eski_yol, yeni_yol, uyg_yol = sys.argv[1:5]
    konular = tohumlari_oku(tohum_yol)
    try:
        with open(eski_yol, encoding="utf-8") as f:
            eski = json.load(f)
    except Exception:
        eski = {}
    kanallar = {k["id"]: k for k in eski.get("kanallar", [])}
    eski_videolar = {v["id"]: v for v in eski.get("videolar", [])}
    tur = int(eski.get("tur", 0))

    # 1) Bugünün aramaları: konuları sırayla döndür
    n = len(konular)
    basla = (tur * GUNLUK_ARAMA) % max(1, n)
    secilen = [konular[(basla + i) % n] for i in range(min(GUNLUK_ARAMA, n))]
    sonra = (BUGUN - dt.timedelta(days=14)).strftime("%Y-%m-%dT%H:%M:%SZ")
    video_konu = {}
    for konu, kelime in secilen:
        try:
            j = api("search", 100, part="snippet", type="video", q=kelime, order="viewCount", maxResults=50,
                    publishedAfter=sonra, relevanceLanguage="en", regionCode="US")
        except RuntimeError:
            print("Kota sınırına gelindi, aramalar durdu.")
            break
        for it in j.get("items", []):
            vid = (it.get("id") or {}).get("videoId")
            if vid:
                video_konu.setdefault(vid, konu)

    # Ucuz ek kaynak: popüler listeler (1 birim)
    for bolge in ("US", "GB", "CA", "AU"):
        try:
            j = api("videos", 1, part="id", chart="mostPopular", regionCode=bolge, maxResults=50)
        except RuntimeError:
            break
        for it in j.get("items", []):
            video_konu.setdefault(it["id"], "")

    yeni_v = videolari_al(list(video_konu) + list(eski_videolar))
    for vid, v in yeni_v.items():
        v["t"] = video_konu.get(vid) or eski_videolar.get(vid, {}).get("t", "")

    # 2) Kanal bilgisi: yeni bulunanlar + veritabanındakiler (anlık görüntü için)
    kanal_konu, kanal_kat = {}, {}
    for v in yeni_v.values():
        if v["t"]:
            kanal_konu.setdefault(v["k"], v["t"])
        kanal_kat.setdefault(v["k"], []).append((v["c"], v["s"]))
    bilgi = kanallari_al(list(kanal_kat) + list(kanallar))

    for kid, b in bilgi.items():
        yas = gun_farki(b["ac"], GUN)
        var = kid in kanallar
        # Yeni kanal ancak gençse ve biraz çekiş varsa eklenir
        if not var and not (yas <= 730 and b["v"] >= 3 and b["i"] >= 50_000 and (b["a"] >= 500 or b["a"] == 0)):
            continue
        k = kanallar.get(kid, {"id": kid, "ilk": GUN, "g": [], "t": "", "c": "", "sk": 0})
        k.update(b)
        if kanal_konu.get(kid) and not k.get("t"):
            k["t"] = kanal_konu[kid]
        ornek = kanal_kat.get(kid, [])
        if ornek:
            kats = [c for c, _ in ornek if c]
            if kats:
                k["c"] = max(set(kats), key=kats.count)
            k["sk"] = round(sum(1 for _, s in ornek if 0 < s <= 180) / len(ornek), 2)
        g = [x for x in k.get("g", []) if x[0] != GUN]
        g.append([GUN, b["a"], b["i"]])
        k["g"] = g[-GECMIS_GUN:]
        k["s"] = GUN
        kanallar[kid] = hesapla(k)

    # Uzun süredir güncellenmeyen ya da sönmüş kanalları at, en iyileri tut
    liste = [k for k in kanallar.values() if gun_farki(k.get("s", GUN), GUN) <= 21]
    liste.sort(key=lambda k: (k.get("p", 0), k.get("gi", 0)), reverse=True)
    liste = liste[:EN_COK_KANAL]

    # 3) Patlayan videolar: izlenme / abone oranı yüksek, son 30 gün
    abone = {k: b["a"] for k, b in bilgi.items()}
    for k in liste:
        abone.setdefault(k["id"], k["a"])
    videolar = []
    for v in yeni_v.values():
        a = abone.get(v["k"])
        if a is None or a == 0 or gun_farki(v["y"], GUN) > 30 or v["i"] < 30_000:
            continue
        kat = v["i"] / max(200, a)
        if kat >= 3:
            v["a"] = a
            v["x"] = round(kat, 1)
            videolar.append(v)
    videolar.sort(key=lambda v: v["x"] * math.log10(10 + v["i"]), reverse=True)
    videolar = videolar[:EN_COK_VIDEO]

    cikti = {
        "surum": 1, "guncel": BUGUN.strftime("%Y-%m-%dT%H:%M:%SZ"), "tur": tur + 1, "kota": kota,
        "konular": list(dict.fromkeys(k for k, _ in konular)),
        "kanallar": liste, "videolar": videolar,
    }
    with open(yeni_yol, "w", encoding="utf-8") as f:
        json.dump(cikti, f, ensure_ascii=False, separators=(",", ":"))
    # Uygulama dosyası: geçmiş en fazla 8 noktaya indirilir, iç alanlar atılır
    def kucult(k):
        g = k.get("g", [])
        if len(g) > 8:
            adim = (len(g) - 1) / 7
            g = [g[round(i * adim)] for i in range(8)]
        return {x: y for x, y in k.items() if x not in ("g", "s", "ilk")} | {"g": [[a, b] for _, a, b in g]}
    uyg = dict(cikti, kanallar=[kucult(k) for k in liste])
    with open(uyg_yol, "w", encoding="utf-8") as f:
        json.dump(uyg, f, ensure_ascii=False, separators=(",", ":"))
    print(f"Tamam: {len(liste)} kanal, {len(videolar)} patlayan video, {kota} kota birimi.")


if __name__ == "__main__":
    main()
