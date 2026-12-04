#!/usr/bin/env python3
"""Niş Bulucu gece tarayıcısı.

Her gece kendi kendine:
  1. Konu listesindeki (tohumlar.txt) ve kendi keşfettiği niş kelimelerini YouTube'da arar,
  2. Yükselen (genç ve hızlı büyüyen) kanalları ve patlayan videoları bulur,
  3. Her aranan nişi ölçer ve puanlar (talep, yeni kanalların payı, rekabet, patlama),
  4. Bulduğu videoların başlıklarından ve YouTube arama önerilerinden YENİ niş kelimeleri çıkarır;
     bunlar ertesi gece aranır. Böylece konu listesi kendiliğinden büyür.

Kullanım:  YT_ANAHTAR=... python3 nis_tara.py tohumlar.txt eski_veri.json yeni_veri.json nis.json
  veri.json: tam veritabanı (günlük geçmişle), nis.json: uygulamanın indirdiği küçük dosya
Yalnızca Python standart kitaplığı kullanır.
"""
import datetime as dt
import json
import math
import os
import re
import statistics
import sys
import time
import urllib.error
import urllib.parse
import urllib.request

TABAN = "https://www.googleapis.com/youtube/v3/"
ANAHTAR = os.environ.get("YT_ANAHTAR", "").strip()
GUNLUK_ARAMA = int(os.environ.get("NIS_ARAMA", "55"))  # arama başı 100 birim
KESIF_PAYI = 30                                        # bu aramaların en fazla kaçı keşfedilen nişlere
KOTA_SINIRI = 9000                                     # günlük 10.000'in altında kal
EN_COK_KANAL = 4000
EN_COK_VIDEO = 400
EN_COK_KESIF = 300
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


def oneriler(q):
    """YouTube arama önerileri (kota harcamaz)"""
    adres = "https://suggestqueries.google.com/complete/search?" + urllib.parse.urlencode(
        {"client": "firefox", "ds": "yt", "hl": "en", "gl": "us", "q": q})
    try:
        with urllib.request.urlopen(adres, timeout=15) as r:
            j = json.loads(r.read().decode("utf-8", "replace"))
        return [s for s in j[1] if isinstance(s, str)]
    except Exception:
        return []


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
                    konular.append((konu.strip(), k.strip().lower()))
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
        return 9999


def hesapla(k):
    """Kanalın büyümesi ve fırsat puanı"""
    yas = max(1, gun_farki(k["ac"], GUN))
    g = k.get("g", [])
    gunluk_abone = gunluk_izl = None
    if len(g) >= 2:
        ilk, son = g[0], g[-1]
        gun = gun_farki(ilk[0], son[0])
        if 1 <= gun < 9999:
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


# ---------- Başlıklardan niş kelimesi çıkarma ----------
DURAK = set("""
a an the and or but if of to in on at by for from with without into onto over under about after before
is are was were be been being am do does did done have has had having i me my we our you your he she it its
they them their this that these those what which who whom whose why how when where there here than then so too
very can could will would should may might must just not no yes all any some more most less many much each every
one two three four five six seven eight nine ten first last new old best top worst full part ep episode season
video videos shorts short official music live stream vs versus feat ft today day days week year years
month time times real really ever never always only even still also like get got make made makes
go goes went see seen watch look looks need want wants know think come comes came take takes way ways thing things
world life people man men woman women guy guys kid kids boy girl
amp quot reaction reacts react trailer teaser subscribe compilation edit edits moments clip clips
shortsfeed viral trending fyp foryou tiktok youtube omg wow lol funny tiny huge big small biggest smallest
don can't won't didn't isn't aren't wasn't i'm you're he's she's it's that's let's here's
explained explain explains seconds second minutes minute hours hour part episode ending insane crazy amazing incredible shocking
""".split())


def parcalar(baslik):
    """Başlığı durak kelimelerinde ve noktalamada böler, kelime öbekleri döndürür"""
    b = baslik.lower()
    b = re.sub(r"#\w+", " | ", b)
    b = re.sub(r"[^a-z' ]+", " | ", b)
    out, cur = [], []
    for w in b.split():
        w = w.strip("'")
        if w == "|" or w in DURAK or len(w) < 3:
            if cur:
                out.append(cur)
            cur = []
        else:
            cur.append(w)
    if cur:
        out.append(cur)
    return out


def obekler(baslik):
    s = set()
    for p in parcalar(baslik):
        for n in (2, 3):
            for i in range(len(p) - n + 1):
                s.add(" ".join(p[i:i + n]))
    return s


def nis_puani(o):
    talep = min(1.0, math.log10(1 + o["ti"]) / 7.5)
    firsat = min(1.0, o["gp"] / 0.5)
    patlama = min(1.0, o["px"] / 10)
    rekabet = 1 - min(1.0, math.log10(1 + o["ma"]) / 6)
    return int(round(100 * (0.30 * talep + 0.35 * firsat + 0.15 * patlama + 0.20 * rekabet)))


def main():
    if not ANAHTAR:
        print("YT_ANAHTAR gizlisi yok; paylaşılan tarama atlandı (uygulama telefonda kendisi tarar).")
        sys.exit(0)
    tohum_yol, eski_yol, yeni_yol, uyg_yol = sys.argv[1:5]
    tohumlar = tohumlari_oku(tohum_yol)
    tohum_set = {k for _, k in tohumlar}
    try:
        with open(eski_yol, encoding="utf-8") as f:
            eski = json.load(f)
    except Exception:
        eski = {}
    kanallar = {k["id"]: k for k in eski.get("kanallar", [])}
    eski_videolar = {v["id"]: v for v in eski.get("videolar", [])}
    nisler = {n["k"]: n for n in eski.get("nisler", [])}          # ölçülen her niş kelimesi
    kesif = {x["k"]: x for x in eski.get("kesif", [])}            # keşfedilen, aranacak kelimeler
    tur = int(eski.get("tur", 0))

    # 1) Bu gecenin aramaları: önce keşfedilenler (yeniler, sonra iyi puanlıların yeniden ölçümü), kalanı tohumlar
    secilen = []
    yeniler = sorted((x for x in kesif.values() if not x.get("olc")), key=lambda x: -x.get("on", 0))
    for x in yeniler[:KESIF_PAYI * 2 // 3]:
        secilen.append((x["t"], x["k"], True))
    eskiler = sorted((x for x in kesif.values() if x.get("olc") and gun_farki(x["olc"], GUN) >= 3),
                     key=lambda x: -nisler.get(x["k"], {}).get("p", 0))
    for x in eskiler:
        if len(secilen) >= KESIF_PAYI:
            break
        secilen.append((x["t"], x["k"], True))
    kalan = GUNLUK_ARAMA - len(secilen)
    n = len(tohumlar)
    basla = (tur * 25) % max(1, n)
    for i in range(min(kalan, n)):
        t, k = tohumlar[(basla + i) % n]
        secilen.append((t, k, False))

    sonra = (BUGUN - dt.timedelta(days=14)).strftime("%Y-%m-%dT%H:%M:%SZ")
    video_konu, arama_sonuc, aranan = {}, {}, []
    for konu, kelime, kesifmi in secilen:
        try:
            j = api("search", 100, part="snippet", type="video", q=kelime, order="viewCount", maxResults=50,
                    publishedAfter=sonra, relevanceLanguage="en", regionCode="US")
        except RuntimeError:
            print("Kota sınırına gelindi, aramalar durdu.")
            break
        idler = [(it.get("id") or {}).get("videoId") for it in j.get("items", [])]
        idler = [i for i in idler if i]
        arama_sonuc[kelime] = idler
        aranan.append((konu, kelime, kesifmi))
        for vid in idler:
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

    liste = [k for k in kanallar.values() if gun_farki(k.get("s", GUN), GUN) <= 21]
    liste.sort(key=lambda k: (k.get("p", 0), k.get("gi", 0)), reverse=True)
    liste = liste[:EN_COK_KANAL]
    liste_id = {k["id"] for k in liste}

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
    video_id = {v["id"] for v in videolar}

    # 4) Her aranan nişi ölç ve puanla
    for konu, kelime, kesifmi in aranan:
        vs = [yeni_v[i] for i in arama_sonuc.get(kelime, []) if i in yeni_v]
        if not vs:
            continue
        ti = sum(v["i"] for v in vs)
        genc = [v for v in vs if v["k"] in bilgi and gun_farki(bilgi[v["k"]]["ac"], GUN) <= 365]
        gp = sum(v["i"] for v in genc) / ti if ti else 0.0
        kids = list(dict.fromkeys(v["k"] for v in vs))
        abl = [bilgi[k]["a"] for k in kids if k in bilgi and bilgi[k]["a"] > 0]
        ma = int(statistics.median(abl)) if abl else 0
        px = sum(1 for v in vs if v["k"] in bilgi and bilgi[v["k"]]["a"] > 0 and v["i"] / max(200, bilgi[v["k"]]["a"]) >= 3)
        kats = [v["c"] for v in vs if v["c"]]
        genc_kanal = list(dict.fromkeys(v["k"] for v in sorted(genc, key=lambda v: -v["i"])))
        o = {
            "k": kelime, "t": konu, "y": 1 if kesifmi else 0, "olc": GUN,
            "ti": ti, "gp": round(gp, 3), "yk": len(genc_kanal), "ma": ma, "px": px,
            "sk": round(sum(1 for v in vs if 0 < v["s"] <= 180) / len(vs), 2),
            "c": max(set(kats), key=kats.count) if kats else "",
            "kn": [k for k in genc_kanal if k in liste_id][:8],
            "vd": [v["id"] for v in sorted(vs, key=lambda v: -v["i"]) if v["id"] in video_id][:6],
        }
        o["p"] = nis_puani(o)
        onceki = nisler.get(kelime)
        if onceki and onceki.get("olc") != GUN:
            o["op"] = onceki.get("p", o["p"])
        elif onceki:
            o["op"] = onceki.get("op", o["p"])
        o["ilk"] = (onceki or {}).get("ilk", GUN)
        nisler[kelime] = o
        if kelime in kesif:
            kesif[kelime]["olc"] = GUN
            kesif[kelime]["n"] = kesif[kelime].get("n", 0) + 1

    # 5) Yeni niş kelimeleri keşfet
    bilinen = tohum_set | set(kesif) | set(nisler)
    # 5a) Yükselen kanalların ve patlayan videoların başlıklarında ortak geçen kelime öbekleri
    say, kanal_say, konu_say = {}, {}, {}
    for v in yeni_v.values():
        if not (v["k"] in liste_id or v["id"] in video_id):
            continue
        agirlik = math.log10(10 + v["i"])
        for ob in obekler(v["b"]):
            say[ob] = say.get(ob, 0) + agirlik
            kanal_say.setdefault(ob, set()).add(v["k"])
            if v.get("t"):
                konu_say.setdefault(ob, {}).setdefault(v["t"], 0)
                konu_say[ob][v["t"]] += 1
    # En az 3 farklı kanalın kullandığı öbekler (tek kanalın dizi adı değil, gerçek bir akım)
    adaylar = [(ob, s) for ob, s in say.items() if len(kanal_say[ob]) >= 3 and ob not in bilinen]
    adaylar.sort(key=lambda x: -x[1])
    eklenen = 0
    for ob, s in adaylar:
        if eklenen >= 15:
            break
        # "space facts" varken "amazing space facts" gibi kapsayan/kapsanan öbekleri ekleme
        if any((ob in b or b in ob) for b in bilinen if len(b) > 4):
            continue
        ks = konu_say.get(ob) or {}
        konu = max(ks, key=ks.get) if ks else "Discovered"
        kesif[ob] = {"k": ob, "t": konu, "kay": "baslik", "ek": GUN, "on": round(s, 1)}
        bilinen.add(ob)
        eklenen += 1
    # 5b) En iyi nişlerin YouTube arama önerileri (kota harcamaz)
    iyi = sorted(nisler.values(), key=lambda x: -x.get("p", 0))[:8]
    eklenen2 = 0
    for nn in iyi:
        if eklenen2 >= 10:
            break
        for s in oneriler(nn["k"])[:6]:
            s = s.strip().lower()
            if eklenen2 >= 10 or s in bilinen or len(s) > 40 or len(s.split()) > 4 or not re.fullmatch(r"[a-z0-9' ]+", s):
                continue
            kesif[s] = {"k": s, "t": nn["t"], "kay": "oneri", "ek": GUN, "on": nn.get("p", 0) / 10}
            bilinen.add(s)
            eklenen2 += 1
        time.sleep(0.3)

    # Zayıf keşifleri ayıkla: iki kez ölçülüp 35 puanın altında kalanlar, 10 günde sırası gelmeyenler
    for k in list(kesif):
        x = kesif[k]
        p = nisler.get(k, {}).get("p")
        if (x.get("n", 0) >= 2 and (p or 0) < 35) or (not x.get("olc") and gun_farki(x.get("ek", GUN), GUN) > 10):
            del kesif[k]
    if len(kesif) > EN_COK_KESIF:
        tut = sorted(kesif.values(), key=lambda x: -(nisler.get(x["k"], {}).get("p", 0) or x.get("on", 0)))[:EN_COK_KESIF]
        kesif = {x["k"]: x for x in tut}
    # 21 günden eski ölçümleri at
    nisler = {k: v for k, v in nisler.items() if gun_farki(v.get("olc", GUN), GUN) <= 21}

    cikti = {
        "surum": 2, "guncel": BUGUN.strftime("%Y-%m-%dT%H:%M:%SZ"), "tur": tur + 1, "kota": kota,
        "konular": list(dict.fromkeys(k for k, _ in tohumlar)),
        "kanallar": liste, "videolar": videolar,
        "nisler": sorted(nisler.values(), key=lambda x: -x["p"]),
        "kesif": list(kesif.values()),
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
    uyg = dict(cikti, kanallar=[kucult(k) for k in liste], nisler=cikti["nisler"][:150], kesif=len(kesif))
    with open(uyg_yol, "w", encoding="utf-8") as f:
        json.dump(uyg, f, ensure_ascii=False, separators=(",", ":"))
    print(f"Tamam: {len(liste)} kanal, {len(videolar)} patlayan video, {len(nisler)} ölçülen niş, "
          f"{eklenen + eklenen2} yeni keşif (toplam {len(kesif)}), {kota} kota birimi.")


if __name__ == "__main__":
    main()
