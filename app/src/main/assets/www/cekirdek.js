/* Kanal Koçu — çekirdek: ayarlar, köprü, önbellek, YouTube / Analytics / öneri servisleri */
'use strict';

const N = window.KanalNative || null;

/* ---------- Ayarlar ---------- */
const AYAR_ANAHTAR = 'kk_ayar';
const YEREL_AYNA = ['anahtar', 'kanal', 'uyari'];   // arka plan bekçisinin de okuduğu ayarlar
let AY = {};
try { AY = JSON.parse(localStorage.getItem(AYAR_ANAHTAR) || '{}') || {}; } catch (e) { AY = {}; }
const VARSAYILAN = {
  tema: 'koyu', dil: '', icerikDili: 'en', bolge: 'US', bolgeler: ['US', 'GB', 'DE'],
  anahtar: '', aiAnahtar: '', aiModel: 'gemini-2.5-flash', kanal: '', kanalAd: '', nis: '',
  rakipler: [], kayitliKelimeler: [], fikirler: [], tanitimGoruldu: false, kurulumBitti: false,
  uyari: '1', googleBagli: false, sohbet: [], hedefAbone: 1000
};
function ay(k) { return (k in AY) ? AY[k] : VARSAYILAN[k]; }
function ayKoy(k, v) {
  AY[k] = v;
  try { localStorage.setItem(AYAR_ANAHTAR, JSON.stringify(AY)); } catch (e) { onbellekTemizle(); try { localStorage.setItem(AYAR_ANAHTAR, JSON.stringify(AY)); } catch (e2) {} }
  if (N && YEREL_AYNA.includes(k)) N.ayarYaz(k, String(v == null ? '' : v));
  if (N && k === 'rakipler') N.ayarYaz('rakipler', JSON.stringify((v || []).map(r => ({ id: r.id, ad: r.ad, y: r.y }))));
}
// Telefon tarafıyla eşitle (uygulama yeniden kurulduysa vb.)
(function () {
  if (!N) return;
  for (const k of YEREL_AYNA) if (AY[k] != null) N.ayarYaz(k, String(AY[k]));
  if (AY.rakipler) N.ayarYaz('rakipler', JSON.stringify(AY.rakipler.map(r => ({ id: r.id, ad: r.ad, y: r.y }))));
})();

/* ---------- Köprü: telefon üzerinden HTTP (CORS yok) ---------- */
let _no = 0; const _bek = {};
window.__yanit = (no, v) => { const f = _bek[no]; delete _bek[no]; if (f) f(v); };
function yerel(fn, ...arg) {
  return new Promise(res => { const no = 'i' + (++_no); _bek[no] = res; N[fn](no, ...arg); });
}
async function http(yontem, adres, basliklar, govde) {
  if (N) {
    const r = await yerel('istek', yontem, adres, JSON.stringify(basliklar || {}), govde || '');
    return { durum: r.durum, metin: r.metin || '' };
  }
  // Tarayıcıda deneme
  try {
    const r = await fetch(adres, { method: yontem, headers: basliklar || {}, body: govde || undefined });
    return { durum: r.status, metin: await r.text() };
  } catch (e) { return { durum: 0, metin: String(e) }; }
}

/* ---------- Önbellek ---------- */
const OB = 'kk_c:';
function onbellekTemizle(hepsi) {
  const sil = [];
  for (let i = 0; i < localStorage.length; i++) { const k = localStorage.key(i); if (k && k.startsWith(OB)) sil.push(k); }
  // önce en eskiler
  if (!hepsi) sil.sort((a, b) => (JSON.parse(localStorage.getItem(a) || '{"z":0}').z || 0) - (JSON.parse(localStorage.getItem(b) || '{"z":0}').z || 0)).splice(Math.ceil(sil.length / 2));
  sil.forEach(k => localStorage.removeItem(k));
}
function obAl(k, ttlDk) {
  try {
    const v = JSON.parse(localStorage.getItem(OB + k) || 'null');
    if (v && Date.now() - v.z < ttlDk * 60000) return v.d;
  } catch (e) {}
  return null;
}
function obKoy(k, d) {
  const s = JSON.stringify({ z: Date.now(), d });
  if (s.length > 600000) return;
  try { localStorage.setItem(OB + k, s); } catch (e) { onbellekTemizle(); try { localStorage.setItem(OB + k, s); } catch (e2) {} }
}

/* ---------- Kota (YouTube günlük 10.000 birim, Pasifik gece yarısı sıfırlanır) ---------- */
function kotaGunu() { return new Date().toLocaleDateString('en-CA', { timeZone: 'America/Los_Angeles' }); }
function kotaEkle(b) {
  const g = kotaGunu(); const k = ay('kota') || {};
  const y = k.g === g ? k : { g, b: 0 };
  y.b += b; ayKoy('kota', y);
}
function kotaKullanilan() { const k = ay('kota') || {}; return k.g === kotaGunu() ? k.b : 0; }

/* ---------- Hatalar ---------- */
class ApiHata extends Error {
  constructor(kod, mesaj, durum) { super(mesaj || kod); this.kod = kod; this.durum = durum; }
}
function hataMetni(e) {
  const k = e && e.kod;
  const m = {
    anahtarYok: t('h_anahtarYok'), keyInvalid: t('h_anahtarGecersiz'), badRequest: t('h_anahtarGecersiz'),
    accessNotConfigured: t('h_apiKapali'), SERVICE_DISABLED: t('h_apiKapali'), quotaExceeded: t('h_kota'),
    dailyLimitExceeded: t('h_kota'), ag: t('h_ag'), yetki: t('h_yetki'), aiYok: t('h_aiYok'),
    aiHata: t('h_ai'), aiKota: t('h_aiKota'), bulunamadi: t('h_bulunamadi'), forbidden: t('h_yasak'), ipRefererBlocked: t('h_kisit'),
    API_KEY_ANDROID_APP_BLOCKED: t('h_kisit'), API_KEY_INVALID: t('h_anahtarGecersiz'),
    API_KEY_SERVICE_BLOCKED: t('h_kisitApi'), API_KEY_HTTP_REFERRER_BLOCKED: t('h_kisit'), API_KEY_IP_ADDRESS_BLOCKED: t('h_kisit'),
    API_KEY_IOS_APP_BLOCKED: t('h_kisit'), commentsDisabled: t('h_yorumKapali'), PERMISSION_DENIED: t('h_yasak'), accessNotConfigured: t('h_apiKapali')
  };
  if (m[k]) return m[k] + (['forbidden', 'PERMISSION_DENIED', 'aiHata', 'aiKota'].includes(k) && e.message ? ' — ' + String(e.message).slice(0, 180) : '');
  return (t('h_genel') + (e && e.message ? ' (' + String(e.message).slice(0, 160) + ')' : ''));
}
function apiHatasiCoz(durum, metin) {
  let j = null; try { j = JSON.parse(metin); } catch (e) {}
  const er = j && j.error;
  if (!er) return new ApiHata(durum === 0 ? 'ag' : 'genel', String(metin).slice(0, 200), durum);
  // Ayrıntılı neden (API_KEY_SERVICE_BLOCKED vb.) genel nedenden (forbidden) daha açıklayıcıdır
  const ayr = (er.details || []).find(d => d.reason);
  const genel = er.errors && er.errors[0] && er.errors[0].reason;
  const neden = (ayr && ayr.reason) || genel || er.status || 'genel';
  return new ApiHata(neden, er.message, durum);
}

/* ---------- Google hesabı (Analytics) ---------- */
let _jeton = null, _jetonZaman = 0;
async function jetonAl(sor) {
  if (_jeton && Date.now() - _jetonZaman < 45 * 60000) return _jeton;
  if (!N) throw new ApiHata('yetki', 'telefon gerekli');
  const r = await yerel('googleYetki', !!sor);
  if (r.jeton) { _jeton = r.jeton; _jetonZaman = Date.now(); ayKoy('googleBagli', true); return _jeton; }
  throw new ApiHata('yetki', r.hata || 'izin yok');
}
function jetonUnut() { _jeton = null; _jetonZaman = 0; }

/* ---------- YouTube Data API ---------- */
const YT = 'https://www.googleapis.com/youtube/v3/';
const BIRIM = { search: 100, videos: 1, channels: 1, playlistItems: 1, commentThreads: 1, videoCategories: 1, i18nRegions: 1 };
function sorgu(p) {
  return Object.entries(p).filter(([, v]) => v !== undefined && v !== null && v !== '')
    .map(([k, v]) => encodeURIComponent(k) + '=' + encodeURIComponent(v)).join('&');
}
function hazir() { return !!((ay('anahtar') || '').trim() || ay('googleBagli')); }
async function yt(yol, p, { ttl = 60, jetonla = false } = {}) {
  const anahtar = (ay('anahtar') || '').trim();
  // API anahtarı yoksa Google girişinin izniyle çalışır
  if (!anahtar && ay('googleBagli')) jetonla = true;
  if (!anahtar && !jetonla) throw new ApiHata('anahtarYok');
  const ok = yol + '?' + sorgu(p) + (jetonla ? '#j' : '');
  if (ttl > 0) { const c = obAl(ok, ttl); if (c) return c; }
  for (let deneme = 0; deneme < 2; deneme++) {
    let adres = YT + yol + '?' + sorgu(p), bas = {};
    if (jetonla) bas.Authorization = 'Bearer ' + await jetonAl(false);
    else adres += '&key=' + encodeURIComponent(anahtar);
    const r = await http('GET', adres, bas);
    if (r.durum === 200) {
      kotaEkle(BIRIM[yol] || 1);
      const j = JSON.parse(r.metin);
      if (ttl > 0) obKoy(ok, j);
      return j;
    }
    if (r.durum === 401 && jetonla && deneme === 0) { jetonUnut(); continue; }
    throw apiHatasiCoz(r.durum, r.metin);
  }
}
async function analitik(p, ttl = 120) {
  const ok = 'an:' + sorgu(p);
  const c = obAl(ok, ttl); if (c) return c;
  for (let deneme = 0; deneme < 2; deneme++) {
    const j = await jetonAl(false);
    const r = await http('GET', 'https://youtubeanalytics.googleapis.com/v2/reports?' + sorgu(Object.assign({ ids: 'channel==MINE' }, p)), { Authorization: 'Bearer ' + j });
    if (r.durum === 200) { const v = JSON.parse(r.metin); obKoy(ok, v); return v; }
    if (r.durum === 401 && deneme === 0) { jetonUnut(); continue; }
    throw apiHatasiCoz(r.durum, r.metin);
  }
}
/* Analytics tablo satırlarını nesneye çevirir */
function satirlar(j) {
  const b = (j.columnHeaders || []).map(h => h.name);
  return (j.rows || []).map(r => Object.fromEntries(r.map((v, i) => [b[i], v])));
}

/* ---------- Yardımcı veri dönüştürme ---------- */
function sureSn(iso) {
  const m = /P(?:(\d+)D)?T?(?:(\d+)H)?(?:(\d+)M)?(?:(\d+)S)?/.exec(iso || '');
  if (!m) return 0;
  return (+(m[1] || 0)) * 86400 + (+(m[2] || 0)) * 3600 + (+(m[3] || 0)) * 60 + (+(m[4] || 0));
}
function videoDuzle(v) {
  const s = v.snippet || {}, st = v.statistics || {}, cd = v.contentDetails || {};
  const yayin = new Date(s.publishedAt || Date.now());
  const saat = Math.max(1, (Date.now() - yayin.getTime()) / 3600000);
  const izl = +st.viewCount || 0, beg = +st.likeCount || 0, yor = +st.commentCount || 0;
  const sn = sureSn(cd.duration);
  return {
    id: v.id && v.id.videoId ? v.id.videoId : v.id, baslik: s.title || '', aciklama: s.description || '',
    kanalId: s.channelId, kanalAd: s.channelTitle, yayin, saat, izl, beg, yor,
    etiketler: s.tags || [], sure: sn, kisa: sn > 0 && sn <= 180, kategori: s.categoryId,
    resim: ((s.thumbnails || {}).high || (s.thumbnails || {}).medium || (s.thumbnails || {}).default || {}).url || '',
    vph: izl / saat, etkilesim: izl ? (beg + yor) / izl : 0, dil: s.defaultAudioLanguage || s.defaultLanguage || '',
    canli: s.liveBroadcastContent && s.liveBroadcastContent !== 'none'
  };
}
function kanalDuzle(c) {
  const s = c.snippet || {}, st = c.statistics || {}, b = (c.brandingSettings || {}).channel || {};
  return {
    id: c.id, ad: s.title, aciklama: s.description || '', ozelAd: s.customUrl || '',
    resim: ((s.thumbnails || {}).medium || (s.thumbnails || {}).default || {}).url || '',
    abone: +st.subscriberCount || 0, aboneGizli: !!st.hiddenSubscriberCount, izl: +st.viewCount || 0, video: +st.videoCount || 0,
    y: ((c.contentDetails || {}).relatedPlaylists || {}).uploads || '', ulke: s.country || '',
    acilis: s.publishedAt ? new Date(s.publishedAt) : null, anahtarKelimeler: b.keywords || '',
    varsayilanDil: s.defaultLanguage || b.defaultLanguage || '', banner: !!((c.brandingSettings || {}).image || {}).bannerExternalUrl
  };
}

/* ---------- YouTube işlemleri ---------- */
const PARCA_KANAL = 'snippet,statistics,contentDetails,brandingSettings';
async function kanallarAl(idler, ttl = 360) {
  const out = [];
  for (let i = 0; i < idler.length; i += 50) {
    const j = await yt('channels', { part: PARCA_KANAL, id: idler.slice(i, i + 50).join(','), maxResults: 50 }, { ttl });
    (j.items || []).forEach(c => out.push(kanalDuzle(c)));
  }
  return out;
}
async function videolarAl(idler, ttl = 30) {
  const out = [];
  for (let i = 0; i < idler.length; i += 50) {
    const j = await yt('videos', { part: 'snippet,statistics,contentDetails', id: idler.slice(i, i + 50).join(','), maxResults: 50 }, { ttl });
    (j.items || []).forEach(v => out.push(videoDuzle(v)));
  }
  return out;
}
/* Bağlantı, @kullanıcıadı, kanal kimliği ya da isimden kanal bulur */
async function kanalBul(girdi) {
  let g = (girdi || '').trim();
  if (!g) throw new ApiHata('bulunamadi');
  let m = /channel\/(UC[\w-]{22})/.exec(g) || /^(UC[\w-]{22})$/.exec(g);
  if (m) { const k = await kanallarAl([m[1]]); if (k[0]) return k[0]; throw new ApiHata('bulunamadi'); }
  m = /youtube\.com\/(@[^/?#\s]+)/.exec(g) || /^(@[^/?#\s]+)$/.exec(g);
  if (m) {
    const j = await yt('channels', { part: PARCA_KANAL, forHandle: decodeURIComponent(m[1]) }, { ttl: 1440 });
    if (j.items && j.items[0]) return kanalDuzle(j.items[0]);
  }
  m = /youtube\.com\/(?:c|user)\/([^/?#\s]+)/.exec(g);
  if (m) {
    const j = await yt('channels', { part: PARCA_KANAL, forUsername: m[1] }, { ttl: 1440 });
    if (j.items && j.items[0]) return kanalDuzle(j.items[0]);
    g = m[1];
  }
  // Video bağlantısı verildiyse videonun kanalı
  const vid = videoIdBul(g);
  if (vid) { const v = await videolarAl([vid]); if (v[0]) { const k = await kanallarAl([v[0].kanalId]); if (k[0]) return k[0]; } }
  // tek kelimelik ad: önce @ad dene (1 birim), sonra arama (100 birim)
  if (/^[\w.-]{3,30}$/.test(g)) {
    const j = await yt('channels', { part: PARCA_KANAL, forHandle: '@' + g }, { ttl: 1440 });
    if (j.items && j.items[0]) return kanalDuzle(j.items[0]);
  }
  const s = await yt('search', { part: 'snippet', type: 'channel', q: g, maxResults: 1 }, { ttl: 1440 });
  const id = s.items && s.items[0] && s.items[0].id.channelId;
  if (!id) throw new ApiHata('bulunamadi');
  return (await kanallarAl([id]))[0];
}
function videoIdBul(g) {
  g = (g || '').trim();
  const m = /(?:v=|youtu\.be\/|shorts\/|live\/|embed\/)([\w-]{11})/.exec(g) || /^([\w-]{11})$/.exec(g);
  return m ? m[1] : null;
}
/* Kanalın son videoları (yükleme listesinden, ucuz) */
async function sonVideolar(yukleme, adet = 30, ttl = 30) {
  const idler = []; let sayfa = '';
  while (idler.length < adet) {
    const j = await yt('playlistItems', { part: 'contentDetails', playlistId: yukleme, maxResults: Math.min(50, adet - idler.length), pageToken: sayfa }, { ttl });
    (j.items || []).forEach(i => idler.push(i.contentDetails.videoId));
    sayfa = j.nextPageToken; if (!sayfa) break;
  }
  return idler.length ? (await videolarAl(idler, ttl)).sort((a, b) => b.yayin - a.yayin) : [];
}
async function aramaYap(q, { bolge, siralama = 'relevance', adet = 25, sure, sonra, dil } = {}) {
  const j = await yt('search', {
    part: 'snippet', type: 'video', q, maxResults: adet, order: siralama, regionCode: bolge && bolge !== 'GLOBAL' ? bolge : undefined,
    relevanceLanguage: dil, videoDuration: sure, publishedAfter: sonra
  }, { ttl: 360 });
  const idler = (j.items || []).map(i => i.id.videoId).filter(Boolean);
  const v = idler.length ? await videolarAl(idler, 120) : [];
  const sira = Object.fromEntries(idler.map((id, i) => [id, i]));
  v.sort((a, b) => sira[a.id] - sira[b.id]);
  return { videolar: v, toplam: (j.pageInfo || {}).totalResults || 0 };
}
async function populerAl(bolge, kategori, adet = 50) {
  const p = { part: 'snippet,statistics,contentDetails', chart: 'mostPopular', regionCode: bolge, maxResults: adet, videoCategoryId: kategori || undefined };
  let j;
  try { j = await yt('videos', p, { ttl: 90 }); }
  catch (e) { if (kategori) { p.videoCategoryId = undefined; j = await yt('videos', p, { ttl: 90 }); } else throw e; }
  return (j.items || []).map(videoDuzle);
}
async function yorumlarAl(videoId, adet = 100) {
  const j = await yt('commentThreads', { part: 'snippet,replies', videoId, maxResults: Math.min(100, adet), order: 'time', textFormat: 'plainText' }, { ttl: 20 });
  return (j.items || []).map(c => {
    const s = c.snippet.topLevelComment.snippet;
    return {
      id: c.id, videoId, yazar: s.authorDisplayName, yazarKanal: (s.authorChannelId || {}).value, resim: s.authorProfileImageUrl,
      metin: s.textDisplay || s.textOriginal || '', beg: s.likeCount || 0, zaman: new Date(s.publishedAt), yanit: c.snippet.totalReplyCount || 0,
      yanitlar: ((c.replies || {}).comments || []).map(r => (r.snippet.authorChannelId || {}).value)
    };
  });
}

/* ---------- YouTube arama önerileri (ücretsiz, kota harcamaz) ---------- */
async function oneriler(q, { dil, bolge } = {}) {
  q = (q || '').trim(); if (!q) return [];
  const hl = dil || ay('icerikDili') || 'en', gl = (bolge && bolge !== 'GLOBAL') ? bolge.toLowerCase() : 'us';
  const ok = 'sg:' + hl + gl + ':' + q.toLowerCase();
  const c = obAl(ok, 720); if (c) return c;
  const r = await http('GET', 'https://suggestqueries.google.com/complete/search?' + sorgu({ client: 'firefox', ds: 'yt', hl, gl, q }), {});
  if (r.durum !== 200) throw new ApiHata('ag', 'öneri ' + r.durum);
  let liste = [];
  try {
    const t0 = r.metin.trim();
    const j = t0.startsWith('[') ? JSON.parse(t0) : JSON.parse(t0.slice(t0.indexOf('('), t0.lastIndexOf(')')).slice(1));
    liste = (j[1] || []).map(x => Array.isArray(x) ? x[0] : x).filter(x => typeof x === 'string');
  } catch (e) { liste = []; }
  obKoy(ok, liste);
  return liste;
}
/* Kelimeyi harf ve soru ekleriyle genişletip ilgili aramaları toplar (Kelime Araştırma) */
async function oneriGenislet(q, secenek = {}, ekler) {
  const tohumlar = [q];
  const e = ekler || ['', 'a', 'b', 'c', 'd', 'e', 'f', 'g', 'h', 'i', 'k', 'm', 'n', 'p', 'r', 's', 't', 'w'];
  e.forEach(h => { if (h) tohumlar.push(q + ' ' + h); });
  const on = (secenek.dil || ay('icerikDili')) === 'en' ? ['how ', 'what if ', 'why ', 'best '] : [];
  on.forEach(o => tohumlar.push(o + q));
  const skor = new Map();
  const sonuc = await Promise.all(tohumlar.map(tq => oneriler(tq, secenek).catch(() => [])));
  sonuc.forEach((liste, ti) => liste.forEach((s, i) => {
    const k = s.toLowerCase().trim(); if (k === q.toLowerCase()) return;
    const p = (ti === 0 ? 3 : 1) * (10 - Math.min(9, i));
    skor.set(k, (skor.get(k) || 0) + p);
  }));
  const tam = sonuc[0] || [];
  return {
    ilgili: [...skor.entries()].sort((a, b) => b[1] - a[1]).slice(0, 60).map(([k, p]) => ({ k, p })),
    dogrudan: tam,
    // aranan kelime kendi önerilerinde ilk sıralarda çıkıyorsa talep yüksektir
    kendiSirasi: tam.findIndex(s => s.toLowerCase().trim() === q.toLowerCase().trim())
  };
}

/* ---------- Gemini (yapay zekâ) ---------- */
/* Anahtarın kullanabildiği metin modelleri, en yeni "flash" önce (1 gün önbellek) */
async function aiModelleri(anahtar) {
  const k = ay('aiModeller');
  if (k && k.l && k.l.length && Date.now() - k.z < 864e5) return k.l;
  try {
    const r = await http('GET', 'https://generativelanguage.googleapis.com/v1beta/models?pageSize=200', { 'x-goog-api-key': anahtar });
    if (r.durum !== 200) return [];
    const l = (JSON.parse(r.metin).models || [])
      .filter(m => (m.supportedGenerationMethods || []).includes('generateContent'))
      .map(m => String(m.name || '').replace(/^models\//, ''))
      .filter(n => /^gemini-/.test(n) && /flash/.test(n) && !/lite|image|tts|audio|live|embed|vision|thinking|exp|robotics|computer/.test(n));
    // sürüm numarasına göre: 3.8 > 3 > 2.5; aynı sürümde kararlı olan önce
    const surum = n => { const x = /gemini-(\d+(?:\.\d+)?)/.exec(n); return x ? +x[1] : 0; };
    l.sort((a, b) => surum(b) - surum(a) || (/preview/.test(a) - /preview/.test(b)) || a.length - b.length);
    if (l.length) ayKoy('aiModeller', { z: Date.now(), l });
    return l;
  } catch (e) { return []; }
}
async function ai(istem, { json = false, sistem = '', gecmis = null, sicaklik = 0.8, dosya = null } = {}) {
  const anahtar = (ay('aiAnahtar') || '').trim();
  if (!anahtar) throw new ApiHata('aiYok');
  const icerik = gecmis ? gecmis.map(m => ({ role: m.r === 'k' ? 'user' : 'model', parts: [{ text: m.m }] })) : [];
  icerik.push({ role: 'user', parts: [...(dosya ? [{ file_data: { mime_type: dosya.mime, file_uri: dosya.uri } }] : []), { text: istem }] });
  const govde = {
    contents: icerik,
    generationConfig: Object.assign({ temperature: sicaklik, maxOutputTokens: 8192 }, json ? { responseMimeType: 'application/json' } : {})
  };
  if (sistem) govde.systemInstruction = { parts: [{ text: sistem }] };
  // Açık modelleri Google'a sor: model adları değişince uygulama bozulmasın
  const liste = await aiModelleri(anahtar);
  const modeller = [...new Set([...liste.slice(0, 3), 'gemini-flash-latest'])];
  const bekle = ms => new Promise(z => setTimeout(z, ms));
  let son = null;
  for (let mi = 0; mi < modeller.length && mi < 6; mi++) {
    const m = modeller[mi];
    // 2.5 ve sonrası "düşünme" jetonlarını da çıktıdan sayar: yanıt yarıda kesilmesin
    govde.generationConfig.maxOutputTokens = /2\.0/.test(m) ? 8192 : 32768;
    for (let deneme = 0; deneme < 3; deneme++) {
      const r = await http('POST', 'https://generativelanguage.googleapis.com/v1beta/models/' + m + ':generateContent',
        { 'Content-Type': 'application/json', 'x-goog-api-key': anahtar }, JSON.stringify(govde));
      if (r.durum === 200) {
        let j = {}; try { j = JSON.parse(r.metin); } catch (e) {}
        const aday = (j.candidates || [])[0] || {};
        const metin = ((aday.content || {}).parts || []).filter(p => !p.thought).map(p => p.text || '').join('');
        if (!metin.trim()) {
          son = new ApiHata('aiHata', 'boş yanıt (' + (aday.finishReason || (j.promptFeedback || {}).blockReason || '?') + ')');
          break;   // sonraki modeli dene
        }
        if (m !== ay('aiModel')) ayKoy('aiModel', m);
        if (!json) return metin;
        try { return JSON.parse(metin); } catch (e) {}
        try {
          const a = metin.indexOf('{') >= 0 && (metin.indexOf('[') < 0 || metin.indexOf('{') < metin.indexOf('[')) ? '{' : '[';
          return JSON.parse(metin.slice(metin.indexOf(a), metin.lastIndexOf(a === '{' ? '}' : ']') + 1));
        } catch (e) { son = new ApiHata('aiHata', 'yanıt yarım kaldı (' + (aday.finishReason || '?') + ')'); break; }
      }
      son = apiHatasiCoz(r.durum, r.metin);
      if (r.durum === 429 || r.durum === 503 || r.durum === 500) {
        // ücretsiz dakika sınırı / yoğunluk: Google'ın söylediği süre kadar bekle, sonra tekrar
        const g = /retry in ([\d.]+)s/i.exec(r.metin) || /"retryDelay":\s*"(\d+)s"/.exec(r.metin);
        const sn = g ? Math.min(60, Math.ceil(+g[1]) + 1) : (r.durum === 429 ? 20 : 5);
        if (deneme < 2 && !/per ?day|PerDay/i.test(r.metin)) { await bekle(sn * 1000); continue; }
        break;
      }
      if (r.durum === 404 || r.durum === 400 && /model|max_?output/i.test(r.metin)) {
        // "no longer available ... use models/gemini-X" → önerilen modeli hemen dene
        const o = /use (?:models\/)?(gemini-[\w.-]+)/i.exec(r.metin);
        const onerilen = o && o[1].replace(/[.]+$/, '');
        if (onerilen && !modeller.includes(onerilen)) modeller.splice(mi + 1, 0, onerilen);
        ayKoy('aiModeller', null);   // liste eskimiş: bir sonrakinde yeniden sor
        break;
      }
      if (son && (son.kod === 'API_KEY_INVALID' || /API key/i.test(son.message || ''))) throw new ApiHata('API_KEY_INVALID');
      throw new ApiHata('aiHata', (son && son.message) || ('HTTP ' + r.durum));
    }
  }
  if (son && son.durum === 429) throw new ApiHata('aiKota', son.message);
  ayKoy('aiModeller', null);
  throw new ApiHata('aiHata', son && son.message);
}

/* ---------- Kendi kanalım ---------- */
async function kanalim(ttl = 60) {
  let id = ay('kanal');
  if (!id && ay('googleBagli')) {
    try {
      const j = await yt('channels', { part: PARCA_KANAL, mine: 'true' }, { ttl: 0, jetonla: true });
      if (j.items && j.items[0]) { const kn = kanalDuzle(j.items[0]); ayKoy('kanal', kn.id); ayKoy('kanalAd', kn.ad); return kn; }
    } catch (e) {}
  }
  if (!id) return null;
  const k = await kanallarAl([id], ttl);
  return k[0] || null;
}
/* Günlük anlık görüntü (büyüme grafiği). Telefon tarafı da arka planda ekler. */
function anliklar() {
  let l = [];
  try { l = JSON.parse((N && N.ayarOku('anlik')) || localStorage.getItem('kk_anlik') || '[]'); } catch (e) {}
  return Array.isArray(l) ? l : [];
}
function anlikEkle(k) {
  if (!k) return;
  const l = anliklar(); const g = new Date().toISOString().slice(0, 10);
  if (l.length && l[l.length - 1].g === g) l.pop();
  l.push({ g, a: k.abone, i: k.izl, v: k.video });
  while (l.length > 730) l.shift();
  const s = JSON.stringify(l);
  if (N) N.ayarYaz('anlik', s); else localStorage.setItem('kk_anlik', s);
}

/* ---------- Video yükleme: Gemini Dosya API ve YouTube güncelleme ---------- */
window.__ilerleme = (no, yz) => { const f = _ilerlemeler[no]; if (f) f(yz); };
const _ilerlemeler = {};
/* Videoyu Gemini'ye gönderir, işlenmesini bekler → {uri, mime} */
async function geminiVideoYukle(video, ilerleme, durumYaz) {
  const anahtar = (ay('aiAnahtar') || '').trim();
  if (!anahtar) throw new ApiHata('aiYok');
  if (!N) throw new ApiHata('genel', 'telefon gerekli');
  const no = 'i' + (++_no);
  _ilerlemeler[no] = ilerleme;
  const r = await new Promise(res => { _bek[no] = res; N.geminiYukle(no, video.uri, anahtar, video.mime || 'video/mp4'); });
  delete _ilerlemeler[no];
  if (r.durum !== 200) throw apiHatasiCoz(r.durum, r.metin);
  let f = (JSON.parse(r.metin) || {}).file || {};
  // Gemini videoyu işleyene kadar bekle
  for (let i = 0; i < 200 && f.state === 'PROCESSING'; i++) {
    if (durumYaz) durumYaz();
    await new Promise(z => setTimeout(z, 3000));
    const g = await http('GET', 'https://generativelanguage.googleapis.com/v1beta/' + f.name, { 'x-goog-api-key': anahtar });
    if (g.durum === 200) f = JSON.parse(g.metin); else throw apiHatasiCoz(g.durum, g.metin);
  }
  if (f.state !== 'ACTIVE') throw new ApiHata('aiHata', 'video işlenemedi: ' + f.state + (f.error ? ' ' + (f.error.message || '') : ''));
  return { uri: f.uri, mime: f.mimeType || video.mime || 'video/mp4' };
}
/* Videonun başlık/açıklama/etiket/çevirilerini yazar (Google izniyle) */
async function videoyaYaz(id, paket) {
  const j = await yt('videos', { part: 'snippet,localizations,status', id }, { ttl: 0, jetonla: true });
  const v = j.items && j.items[0]; if (!v) throw new ApiHata('bulunamadi');
  const dil = paket.dil || 'en';
  const sn = {
    title: [...paket.baslik].slice(0, 100).join(''), description: paket.aciklama.slice(0, 4900),
    tags: etiketSigdir(paket.etiketler || [], 480), categoryId: v.snippet.categoryId || '28',
    defaultLanguage: dil, defaultAudioLanguage: v.snippet.defaultAudioLanguage || dil
  };
  const govde = { id, snippet: sn };
  let parca = 'snippet';
  const cev = (paket.ceviriler || []).filter(c => c.dil && c.dil !== dil && (c.baslik || c.aciklama));
  if (cev.length) {
    govde.localizations = Object.assign({}, v.localizations || {});
    cev.forEach(c => { govde.localizations[c.dil] = { title: [...(c.baslik || sn.title)].slice(0, 100).join(''), description: (c.aciklama || '').slice(0, 4900) }; });
    parca += ',localizations';
  }
  for (let deneme = 0; deneme < 2; deneme++) {
    const r = await http('PUT', YT + 'videos?part=' + parca, { Authorization: 'Bearer ' + await jetonAl(false), 'Content-Type': 'application/json' }, JSON.stringify(govde));
    if (r.durum === 200) { kotaEkle(50); return { durum: (v.status || {}).privacyStatus }; }
    if (r.durum === 401 && deneme === 0) { jetonUnut(); continue; }
    const e = apiHatasiCoz(r.durum, r.metin);
    if (r.durum === 403 && /insufficient|scope/i.test(r.metin)) throw new ApiHata('yetki', 'yeni izin');
    throw e;
  }
}
/* Kanalın son yüklemeleri (gizliler dahil, sahibi olarak) */
async function sonYuklemelerim(adet = 10) {
  const kn = await kanalim(0); if (!kn) throw new ApiHata('bulunamadi');
  const j = await yt('playlistItems', { part: 'snippet,status,contentDetails', playlistId: kn.y, maxResults: adet }, { ttl: 0, jetonla: true });
  return (j.items || []).map(i => ({
    id: i.contentDetails.videoId, baslik: i.snippet.title, yayin: new Date(i.contentDetails.videoPublishedAt || i.snippet.publishedAt),
    resim: ((i.snippet.thumbnails || {}).medium || (i.snippet.thumbnails || {}).default || {}).url || '', gizlilik: (i.status || {}).privacyStatus || ''
  }));
}
