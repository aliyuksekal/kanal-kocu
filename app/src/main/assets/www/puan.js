/* Kanal Koçu — puanlama ve hesaplar (kelime puanı, SEO puanı, aykırı video, en iyi saat, kanal denetimi) */
'use strict';

const sinir = (x, a = 0, b = 100) => Math.max(a, Math.min(b, x));
function medyan(d) { const a = d.filter(x => isFinite(x)).sort((x, y) => x - y); if (!a.length) return 0; const m = a.length >> 1; return a.length % 2 ? a[m] : (a[m - 1] + a[m]) / 2; }
const log10 = x => Math.log10(Math.max(1, x));

/* ---------- Aykırı (patlayan) video: kanalın kendi ortalamasına göre kaç kat ---------- */
function aykiriIsaretle(videolar) {
  // Aynı türü (Shorts / uzun) kendi içinde karşılaştır; çok yeni videolar için saat başına izlenmeyle düzelt
  for (const tur of [true, false]) {
    const grup = videolar.filter(v => v.kisa === tur && !v.canli);
    const olgun = grup.filter(v => v.saat > 72);
    const ref = medyan((olgun.length >= 3 ? olgun : grup).map(v => v.izl)) || 1;
    grup.forEach(v => {
      let beklenen = ref;
      // ilk 3 günde video henüz olgunlaşmadı: beklenen izlenmeyi yaşa göre azalt
      if (v.saat < 72) beklenen = ref * Math.min(1, 0.35 + 0.65 * (v.saat / 72));
      v.kat = v.izl / Math.max(1, beklenen);
    });
  }
  videolar.forEach(v => { if (v.kat == null) v.kat = 1; });
  return videolar;
}

/* ---------- Kelime puanı (talep / rekabet / genel) ---------- */
function kelimePuani(kelime, arama, genis, bolgeSirasi) {
  const v = arama.videolar || [];
  const kelK = kelime.toLowerCase().trim();
  const parca = kelK.split(/\s+/).filter(w => w.length > 2);
  const ilk = v.slice(0, 20);
  const izlMed = medyan(ilk.map(x => x.izl));
  const vpdMed = medyan(ilk.map(x => x.izl / Math.max(1, x.saat / 24)));
  const yeni = ilk.filter(x => x.saat < 24 * 60);
  const yeniGuclu = yeni.filter(x => x.izl > Math.max(1000, izlMed * 0.5)).length;
  const aboneMed = medyan(ilk.map(x => x.kanalAbone || 0));
  const kucukKanalBasari = ilk.filter(x => (x.kanalAbone || 0) < 10000 && x.izl > 50000).length;
  const tamEslesme = ilk.filter(x => x.baslik.toLowerCase().includes(kelK)).length / Math.max(1, ilk.length);
  const parcaEslesme = ilk.filter(x => parca.length && parca.every(p => x.baslik.toLowerCase().includes(p))).length / Math.max(1, ilk.length);

  // Talep: izlenme gücü + öneri listesindeki yeri + genişletme zenginliği
  const izlGuc = sinir((log10(izlMed) - 2) / 4.5 * 100);           // 100 → 0, ~3M → 100
  const gunlukGuc = sinir((log10(vpdMed) - 1) / 4 * 100);
  const oneriGuc = genis ? sinir((genis.dogrudan.length / 10) * 60 + (genis.kendiSirasi === 0 ? 40 : genis.kendiSirasi > 0 ? 25 : 0)) : 40;
  const ilgiliGuc = genis ? sinir(genis.ilgili.length / 60 * 100) : 50;
  let talep = sinir(izlGuc * 0.35 + gunlukGuc * 0.3 + oneriGuc * 0.2 + ilgiliGuc * 0.15);
  if (bolgeSirasi != null && bolgeSirasi >= 0) talep = sinir(talep + 5);

  // Rekabet: büyük kanallar + başlıkta tam eşleşme + toplam sonuç + çok izlenen yeni videolar
  const aboneGuc = sinir((log10(aboneMed) - 3) / 4 * 100);         // 1K → 0, 10M → 100
  const sonucGuc = sinir((log10(arama.toplam) - 3) / 3.5 * 100);
  let rekabet = sinir(aboneGuc * 0.4 + (tamEslesme * 0.7 + parcaEslesme * 0.3) * 100 * 0.3 + sonucGuc * 0.2 + sinir(yeniGuclu / 8 * 100) * 0.1);
  rekabet = sinir(rekabet - kucukKanalBasari * 4);

  const genel = Math.round(sinir(talep * 0.55 + (100 - rekabet) * 0.45));
  // Tahmini aylık arama: talep puanından kaba ölçek (vidIQ gibi gerçek panel verisi yok)
  const tahmin = Math.round(Math.pow(10, 1.6 + talep / 100 * 4.2) / 10) * 10;
  return {
    talep: Math.round(talep), rekabet: Math.round(rekabet), genel, tahmin,
    izlMed, vpdMed, aboneMed, yeniGuclu, kucukKanalBasari, tamEslesme
  };
}
function puanEtiketi(p) { return p >= 80 ? t('p_cokIyi') : p >= 60 ? t('p_iyi') : p >= 40 ? t('p_orta') : p >= 20 ? t('p_zayif') : t('p_cokZayif'); }
function puanRengi(p) { return p >= 70 ? 'var(--yesil)' : p >= 45 ? 'var(--sari)' : 'var(--kirmizi)'; }
/* Kendi kanalının bu kelimede sıralanma şansı */
function sansim(benimAbone, kp) {
  if (benimAbone == null) return null;
  const oran = (benimAbone + 50) / Math.max(100, kp.aboneMed);
  let s = sinir(40 + log10(oran * 10) * 25 - kp.rekabet * 0.3 + kp.kucukKanalBasari * 6);
  return Math.round(s);
}

/* ---------- SEO puanı (başlık, açıklama, etiketler) ---------- */
const GUCLU_KELIMELER = ['what if', 'why', 'how', 'secret', 'never', 'shocking', 'insane', 'real', 'actually', 'truth', 'biggest', 'smallest', 'fastest', 'impossible', 'vs', 'only', 'every', 'nobody', 'finally', 'explained', 'hidden', 'strange', 'scary', 'mind', 'times', 'compared', 'size', 'scale',
  'neden', 'nasıl', 'gerçek', 'sır', 'asla', 'inanılmaz', 'en büyük', 'imkansız', 'kimse', 'şok'];
function seoPuani({ kelime = '', baslik = '', aciklama = '', etiketler = [], kisa = true }) {
  const m = []; const k = kelime.toLowerCase().trim();
  const B = baslik.toLowerCase(), A = aciklama.toLowerCase();
  const ekle = (ok, anahtar, agirlik, ipucu) => m.push({ ok: !!ok, metin: t(anahtar), agirlik, ipucu: ipucu ? t(ipucu) : '' });
  const kelimeVar = k && (B.includes(k) || k.split(/\s+/).filter(w => w.length > 2).every(w => B.includes(w)));
  ekle(k, 'seo_kelimeSec', 6, 'seo_kelimeSecI');
  ekle(kelimeVar, 'seo_baslikKelime', 16, 'seo_baslikKelimeI');
  ekle(kelimeVar && B.indexOf(k.split(' ')[0]) < 30, 'seo_baslikBas', 6, 'seo_baslikBasI');
  const bu = [...baslik].length;
  ekle(bu >= 20 && bu <= (kisa ? 60 : 70), 'seo_baslikUzunluk', 10, kisa ? 'seo_baslikUzunlukKI' : 'seo_baslikUzunlukI');
  ekle(GUCLU_KELIMELER.some(w => B.includes(w)) || /\d/.test(baslik) || /[?!]/.test(baslik), 'seo_baslikMerak', 8, 'seo_baslikMerakI');
  ekle(baslik && baslik !== baslik.toUpperCase(), 'seo_buyukHarf', 4, 'seo_buyukHarfI');
  ekle(k && A.slice(0, 160).includes(k), 'seo_aciklamaBas', 12, 'seo_aciklamaBasI');
  const kelSayi = aciklama.split(/\s+/).filter(Boolean).length;
  ekle(kisa ? kelSayi >= 25 : kelSayi >= 150, 'seo_aciklamaUzun', 8, kisa ? 'seo_aciklamaUzunKI' : 'seo_aciklamaUzunI');
  const hash = (aciklama.match(/#[\p{L}\d_]+/gu) || []).length + (baslik.match(/#[\p{L}\d_]+/gu) || []).length;
  ekle(hash >= 1 && hash <= 5, 'seo_hashtag', 6, 'seo_hashtagI');
  if (kisa) ekle(/#shorts/i.test(aciklama + ' ' + baslik), 'seo_shortsEtiket', 3, 'seo_shortsEtiketI');
  else ekle(/\d{1,2}:\d{2}/.test(aciklama), 'seo_zamanDamga', 4, 'seo_zamanDamgaI');
  ekle(/subscribe|abone|follow|takip|comment|yorum|like|beğen/i.test(aciklama), 'seo_cta', 4, 'seo_ctaI');
  const et = etiketler.map(x => x.trim()).filter(Boolean);
  const etUz = et.join(',').length;
  ekle(et.length >= 5, 'seo_etiketSayi', 6, 'seo_etiketSayiI');
  ekle(etUz <= 500, 'seo_etiketSinir', 4, 'seo_etiketSinirI');
  ekle(k && et.some(x => x.toLowerCase() === k), 'seo_etiketKelime', 8, 'seo_etiketKelimeI');
  const top = m.reduce((s, x) => s + x.agirlik, 0), al = m.reduce((s, x) => s + (x.ok ? x.agirlik : 0), 0);
  return { puan: Math.round(al / top * 100), maddeler: m, baslikUzunluk: bu, etiketUzunluk: etUz };
}

/* ---------- Etiket üretici (yapay zekâsız): öneriler + en iyi videoların etiketleri ---------- */
function etiketTopla(kelime, videolar, ilgili) {
  const say = new Map();
  const ekle = (e, p) => { e = e.toLowerCase().trim().replace(/\s+/g, ' '); if (e.length < 2 || e.length > 60) return; say.set(e, (say.get(e) || 0) + p); };
  ekle(kelime, 100);
  videolar.slice(0, 15).forEach((v, i) => v.etiketler.forEach(e => ekle(e, 3 + (15 - i) / 5)));
  (ilgili || []).slice(0, 25).forEach((x, i) => ekle(x.k, 4 + (25 - i) / 8));
  return [...say.entries()].sort((a, b) => b[1] - a[1]).map(([e, p]) => ({ e, p }));
}
/* 500 karakter sınırına sığacak kadar etiket seç */
function etiketSigdir(liste, sinirKar = 480) {
  const out = []; let uz = 0;
  for (const e of liste) { const l = e.length + (out.length ? 1 : 0); if (uz + l > sinirKar) continue; out.push(e); uz += l; }
  return out;
}

/* ---------- En iyi paylaşım saati ---------- */
// Ülkelerin temsilî saat dilimleri (ABD gibi büyük ülkelerde nüfusa göre ağırlıklı)
const ULKE_SAAT = {
  US: [['America/New_York', .47], ['America/Chicago', .29], ['America/Denver', .07], ['America/Los_Angeles', .17]],
  CA: [['America/Toronto', .6], ['America/Vancouver', .25], ['America/Edmonton', .15]],
  GB: [['Europe/London', 1]], IE: [['Europe/Dublin', 1]], DE: [['Europe/Berlin', 1]], FR: [['Europe/Paris', 1]], ES: [['Europe/Madrid', 1]],
  IT: [['Europe/Rome', 1]], NL: [['Europe/Amsterdam', 1]], BE: [['Europe/Brussels', 1]], PL: [['Europe/Warsaw', 1]], SE: [['Europe/Stockholm', 1]],
  NO: [['Europe/Oslo', 1]], DK: [['Europe/Copenhagen', 1]], FI: [['Europe/Helsinki', 1]], AT: [['Europe/Vienna', 1]], CH: [['Europe/Zurich', 1]],
  PT: [['Europe/Lisbon', 1]], GR: [['Europe/Athens', 1]], RO: [['Europe/Bucharest', 1]], CZ: [['Europe/Prague', 1]], HU: [['Europe/Budapest', 1]],
  UA: [['Europe/Kyiv', 1]], RU: [['Europe/Moscow', .8], ['Asia/Yekaterinburg', .2]], TR: [['Europe/Istanbul', 1]], AU: [['Australia/Sydney', .7], ['Australia/Perth', .3]],
  NZ: [['Pacific/Auckland', 1]], IN: [['Asia/Kolkata', 1]], PK: [['Asia/Karachi', 1]], BD: [['Asia/Dhaka', 1]], PH: [['Asia/Manila', 1]], ID: [['Asia/Jakarta', 1]],
  MY: [['Asia/Kuala_Lumpur', 1]], SG: [['Asia/Singapore', 1]], JP: [['Asia/Tokyo', 1]], KR: [['Asia/Seoul', 1]], VN: [['Asia/Ho_Chi_Minh', 1]], TH: [['Asia/Bangkok', 1]],
  BR: [['America/Sao_Paulo', 1]], MX: [['America/Mexico_City', 1]], AR: [['America/Argentina/Buenos_Aires', 1]], CO: [['America/Bogota', 1]], CL: [['America/Santiago', 1]],
  PE: [['America/Lima', 1]], ZA: [['Africa/Johannesburg', 1]], NG: [['Africa/Lagos', 1]], EG: [['Africa/Cairo', 1]], KE: [['Africa/Nairobi', 1]],
  SA: [['Asia/Riyadh', 1]], AE: [['Asia/Dubai', 1]], IL: [['Asia/Jerusalem', 1]], AZ: [['Asia/Baku', 1]], UZ: [['Asia/Tashkent', 1]], KZ: [['Asia/Almaty', 1]]
};
// Yerel saate göre tipik YouTube izleme yoğunluğu (0–23)
const IZLEME_EGRISI = [3, 2, 1.5, 1, 0.8, 0.8, 1.2, 2, 2.6, 3, 3.5, 4, 5, 5.2, 5.3, 5.8, 6.4, 7, 8, 9, 9.6, 9.2, 7.4, 5];
function yerelSaat(tz, utcSaat) {
  const d = new Date(Date.UTC(2026, 0, 1, utcSaat)); d.setUTCDate(new Date().getUTCDate()); d.setUTCMonth(new Date().getUTCMonth());
  try { return +new Intl.DateTimeFormat('en-US', { hour: 'numeric', hourCycle: 'h23', timeZone: tz }).format(d) % 24; } catch (e) { return utcSaat; }
}
/* ulkeler: [{ulke:'US', pay:0.4}] → Türkiye saatine göre 24 saatlik izleyici yoğunluğu ve öneri */
function enIyiSaat(ulkeler, benimTz = 'Europe/Istanbul') {
  const yog = new Array(24).fill(0);   // UTC saatine göre
  let top = 0;
  ulkeler.forEach(({ ulke, pay }) => {
    const dl = ULKE_SAAT[ulke]; if (!dl || !pay) return;
    top += pay;
    dl.forEach(([tz, w]) => { for (let u = 0; u < 24; u++) yog[u] += pay * w * IZLEME_EGRISI[yerelSaat(tz, u)]; });
  });
  if (!top) return null;
  // Türkiye saatine çevir
  const benim = new Array(24).fill(0);
  for (let u = 0; u < 24; u++) benim[yerelSaat(benimTz, u)] = yog[u] / top;
  // Paylaşım: zirveden 2 saat önce (ilk izlenmeleri toplayıp zirveye hazır olsun). 3 saatlik pencere toplamına bak.
  let enIyi = 0, enIyiPuan = -1;
  for (let h = 0; h < 24; h++) { const p = benim[(h + 1) % 24] + benim[(h + 2) % 24] * 1.2 + benim[(h + 3) % 24]; if (p > enIyiPuan) { enIyiPuan = p; enIyi = h; } }
  const zirve = benim.indexOf(Math.max(...benim));
  return { saatler: benim, oneri: enIyi, zirve };
}

/* ---------- Kanal denetimi ---------- */
function kanalDenetimi(k, videolar) {
  const m = [];
  const ekle = (ok, anahtar, ipucu, deger) => m.push({ ok: !!ok, metin: t(anahtar) + (deger != null ? ' — ' + deger : ''), ipucu: t(ipucu) });
  const son30 = videolar.filter(v => v.saat < 24 * 30);
  const kisaOran = videolar.length ? videolar.filter(v => v.kisa).length / videolar.length : 0;
  ekle(k.aciklama.length >= 200, 'd_aciklama', 'd_aciklamaI', k.aciklama.length + ' ' + t('karakter'));
  ekle(k.anahtarKelimeler.length > 10, 'd_anahtar', 'd_anahtarI');
  ekle(k.ulke, 'd_ulke', 'd_ulkeI', k.ulke || '-');
  ekle(k.banner, 'd_banner', 'd_bannerI');
  ekle(k.ozelAd, 'd_ozelAd', 'd_ozelAdI', k.ozelAd || '-');
  ekle(son30.length >= (kisaOran > 0.5 ? 12 : 4), 'd_siklik', 'd_siklikI', son30.length + ' / 30 ' + t('gun'));
  const etiketli = videolar.filter(v => v.etiketler.length >= 5).length / Math.max(1, videolar.length);
  ekle(etiketli >= 0.8, 'd_etiketler', 'd_etiketlerI', Math.round(etiketli * 100) + '%');
  const aciklamali = videolar.filter(v => v.aciklama.split(/\s+/).length >= 20).length / Math.max(1, videolar.length);
  ekle(aciklamali >= 0.8, 'd_aciklamalar', 'd_aciklamalarI', Math.round(aciklamali * 100) + '%');
  const ortBaslik = videolar.length ? Math.round(videolar.reduce((s, v) => s + [...v.baslik].length, 0) / videolar.length) : 0;
  ekle(ortBaslik >= 25 && ortBaslik <= 70, 'd_baslik', 'd_baslikI', ortBaslik + ' ' + t('karakter'));
  const hashli = videolar.filter(v => /#\w/.test(v.aciklama + v.baslik)).length / Math.max(1, videolar.length);
  ekle(hashli >= 0.7, 'd_hashtag', 'd_hashtagI', Math.round(hashli * 100) + '%');
  const etk = medyan(videolar.map(v => v.etkilesim));
  ekle(etk >= 0.03, 'd_etkilesim', 'd_etkilesimI', (etk * 100).toFixed(1) + '%');
  const dilli = videolar.filter(v => v.dil).length / Math.max(1, videolar.length);
  ekle(dilli >= 0.8 || k.varsayilanDil, 'd_dil', 'd_dilI');
  // tutarlılık: aykırı videoların oranı (konu tutuyor mu)
  const patlayan = videolar.filter(v => v.kat >= 2).length;
  ekle(patlayan >= 1, 'd_patlayan', 'd_patlayanI', String(patlayan));
  const puan = Math.round(m.filter(x => x.ok).length / m.length * 100);
  return { puan, maddeler: m };
}

/* ---------- YPP (para kazanma) ilerlemesi ---------- */
function yppDurumu(abone, shorts90, saat365) {
  return {
    tam: { abone: sinir(abone / 1000 * 100), shorts: shorts90 == null ? null : sinir(shorts90 / 10e6 * 100), saat: saat365 == null ? null : sinir(saat365 / 4000 * 100) },
    alt: { abone: sinir(abone / 500 * 100), shorts: shorts90 == null ? null : sinir(shorts90 / 3e6 * 100), saat: saat365 == null ? null : sinir(saat365 / 3000 * 100) }
  };
}
/* Büyüme tahmini: son günlerin eğimine göre hedefe kaç gün */
function hedefTahmini(anlik, hedef) {
  if (anlik.length < 3) return null;
  const son = anlik.slice(-30);
  const g = (new Date(son[son.length - 1].g) - new Date(son[0].g)) / 864e5;
  if (g < 2) return null;
  const hiz = (son[son.length - 1].a - son[0].a) / g;
  const kalan = hedef - son[son.length - 1].a;
  if (kalan <= 0) return { hiz, gun: 0 };
  if (hiz <= 0) return { hiz, gun: Infinity };
  return { hiz, gun: Math.ceil(kalan / hiz) };
}
