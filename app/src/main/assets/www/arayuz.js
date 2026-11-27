/* Kanal Koçu — arayüz yardımcıları, simgeler, yönlendirme */
'use strict';

const $ = (s, k = document) => k.querySelector(s);
const $$ = (s, k = document) => [...k.querySelectorAll(s)];
const esc = s => String(s == null ? '' : s).replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));

/* ---------- Simgeler ---------- */
const I = (d, ek = '') => `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" ${ek}>${d}</svg>`;
const IK = {
  panel: I('<path d="M3 13h8V3H3zM13 21h8V11h-8zM3 21h8v-6H3zM13 3v6h8V3z"/>'),
  kelime: I('<circle cx="11" cy="11" r="7"/><path d="m20 20-3.5-3.5"/>'),
  rakip: I('<path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M22 21v-2a4 4 0 0 0-3-3.87M16 3.13a4 4 0 0 1 0 7.75"/>'),
  fikir: I('<path d="M9 18h6M10 22h4M12 2a7 7 0 0 0-4 12.7V17h8v-2.3A7 7 0 0 0 12 2z"/>'),
  arac: I('<path d="M14.7 6.3a1 1 0 0 0 0 1.4l1.6 1.6a1 1 0 0 0 1.4 0l3.77-3.77a6 6 0 0 1-7.94 7.94l-6.91 6.91a2.12 2.12 0 0 1-3-3l6.91-6.91a6 6 0 0 1 7.94-7.94l-3.76 3.76z"/>'),
  geri: I('<path d="m15 18-6-6 6-6"/>'),
  ayar: I('<circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 1 1-2.83 2.83l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 1 1-4 0v-.09A1.65 1.65 0 0 0 9 19.4a1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 1 1-2.83-2.83l.06-.06A1.65 1.65 0 0 0 4.68 15a1.65 1.65 0 0 0-1.51-1H3a2 2 0 1 1 0-4h.09A1.65 1.65 0 0 0 4.6 9a1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 1 1 2.83-2.83l.06.06A1.65 1.65 0 0 0 9 4.68a1.65 1.65 0 0 0 1-1.51V3a2 2 0 1 1 4 0v.09a1.65 1.65 0 0 0 1 1.51 1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 1 1 2.83 2.83l-.06.06A1.65 1.65 0 0 0 19.4 9a1.65 1.65 0 0 0 1.51 1H21a2 2 0 1 1 0 4h-.09a1.65 1.65 0 0 0-1.51 1z"/>'),
  ay: I('<path d="M21 12.79A9 9 0 1 1 11.21 3 7 7 0 0 0 21 12.79z"/>'),
  gunes: I('<circle cx="12" cy="12" r="4"/><path d="M12 2v2M12 20v2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M2 12h2M20 12h2M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4"/>'),
  video: I('<rect x="2" y="5" width="15" height="14" rx="2"/><path d="m17 10 5-3v10l-5-3"/>'),
  seo: I('<path d="M12 20h9M16.5 3.5a2.12 2.12 0 0 1 3 3L7 19l-4 1 1-4z"/>'),
  resim: I('<rect x="3" y="3" width="18" height="18" rx="2"/><circle cx="8.5" cy="8.5" r="1.5"/><path d="m21 15-5-5L5 21"/>'),
  yorum: I('<path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/>'),
  saat: I('<circle cx="12" cy="12" r="10"/><path d="M12 6v6l4 2"/>'),
  denetim: I('<path d="M9 11l3 3L22 4"/><path d="M21 12v7a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h11"/>'),
  koc: I('<path d="M12 2l2.4 4.9 5.4.8-3.9 3.8.9 5.4L12 14.4l-4.8 2.5.9-5.4L4.2 7.7l5.4-.8z"/>'),
  defter: I('<path d="M4 19.5A2.5 2.5 0 0 1 6.5 17H20"/><path d="M6.5 2H20v20H6.5A2.5 2.5 0 0 1 4 19.5v-15A2.5 2.5 0 0 1 6.5 2z"/>'),
  senaryo: I('<path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><path d="M14 2v6h6M16 13H8M16 17H8M10 9H8"/>'),
  kopya: I('<rect x="9" y="9" width="13" height="13" rx="2"/><path d="M5 15H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2v1"/>'),
  ekle: I('<path d="M12 5v14M5 12h14"/>'),
  sil: I('<path d="M3 6h18M8 6V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2M19 6l-1 14a2 2 0 0 1-2 2H8a2 2 0 0 1-2-2L5 6"/>'),
  yildiz: I('<path d="M12 2l3.1 6.3 6.9 1-5 4.9 1.2 6.8L12 17.8 5.8 21l1.2-6.8-5-4.9 6.9-1z"/>'),
  yildizDolu: I('<path fill="currentColor" d="M12 2l3.1 6.3 6.9 1-5 4.9 1.2 6.8L12 17.8 5.8 21l1.2-6.8-5-4.9 6.9-1z"/>'),
  ai: I('<path d="M12 3l1.9 5.1L19 10l-5.1 1.9L12 17l-1.9-5.1L5 10l5.1-1.9z"/><path d="M19 15l.9 2.1L22 18l-2.1.9L19 21l-.9-2.1L16 18l2.1-.9z"/>'),
  disari: I('<path d="M18 13v6a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h6M15 3h6v6M10 14 21 3"/>'),
  yenile: I('<path d="M23 4v6h-6M1 20v-6h6"/><path d="M3.5 9a9 9 0 0 1 14.9-3.4L23 10M1 14l4.6 4.4A9 9 0 0 0 20.5 15"/>'),
  trend: I('<path d="m23 6-9.5 9.5-5-5L1 18"/><path d="M17 6h6v6"/>'),
  para: I('<path d="M12 1v22M17 5H9.5a3.5 3.5 0 0 0 0 7h5a3.5 3.5 0 0 1 0 7H6"/>'),
  zil: I('<path d="M18 8A6 6 0 0 0 6 8c0 7-3 9-3 9h18s-3-2-3-9M13.7 21a2 2 0 0 1-3.4 0"/>'),
  ceviri: I('<path d="m5 8 6 6M4 14l6-6 2-3M2 5h12M7 2h1M22 22l-5-10-5 10M14 18h6"/>'),
  paylas: I('<circle cx="18" cy="5" r="3"/><circle cx="6" cy="12" r="3"/><circle cx="18" cy="19" r="3"/><path d="m8.6 13.5 6.8 4M15.4 6.5l-6.8 4"/>'),
  kilit: I('<rect x="3" y="11" width="18" height="11" rx="2"/><path d="M7 11V7a5 5 0 0 1 10 0v4"/>'),
  hedef: I('<circle cx="12" cy="12" r="10"/><circle cx="12" cy="12" r="6"/><circle cx="12" cy="12" r="2"/>')
};

/* ---------- Biçimlendirme ---------- */
function dilKodu() { return { tr: 'tr-TR', en: 'en-US', ru: 'ru-RU', uz: 'uz-Latn-UZ', zh: 'zh-CN', ko: 'ko-KR' }[DIL] || 'en-US'; }
function kisaSayi(n) {
  if (n == null || isNaN(n)) return '—';
  try { return new Intl.NumberFormat(dilKodu(), { notation: 'compact', maximumFractionDigits: n < 1e4 && n >= 1000 ? 1 : 1 }).format(n); } catch (e) { return String(Math.round(n)); }
}
function tamSayi(n) { try { return new Intl.NumberFormat(dilKodu()).format(Math.round(n)); } catch (e) { return String(Math.round(n)); } }
function yuzde(x, h = 0) { return (x * 100).toFixed(h) + '%'; }
function goreli(d) {
  const sn = (new Date(d) - Date.now()) / 1000; const a = Math.abs(sn);
  let rtf; try { rtf = new Intl.RelativeTimeFormat(dilKodu(), { numeric: 'auto' }); } catch (e) { return new Date(d).toLocaleDateString(); }
  if (a < 3600) return rtf.format(Math.round(sn / 60), 'minute');
  if (a < 86400) return rtf.format(Math.round(sn / 3600), 'hour');
  if (a < 86400 * 30) return rtf.format(Math.round(sn / 86400), 'day');
  if (a < 86400 * 365) return rtf.format(Math.round(sn / 86400 / 30), 'month');
  return rtf.format(Math.round(sn / 86400 / 365), 'year');
}
function sureMetin(sn) {
  sn = Math.round(sn || 0); const s = Math.floor(sn / 3600), d = Math.floor(sn % 3600 / 60), n = sn % 60;
  return (s ? s + ':' + String(d).padStart(2, '0') : d) + ':' + String(n).padStart(2, '0');
}
function saatMetin(h) { return String(h).padStart(2, '0') + ':00'; }

/* ---------- Bildirim, alt sayfa ---------- */
let _tostZ;
function tost(m) { const e = $('#tost'); e.textContent = m; e.classList.add('gor'); clearTimeout(_tostZ); _tostZ = setTimeout(() => e.classList.remove('gor'), 2300); }
function kopyala(metin, mesaj) {
  if (N) N.kopyala(metin); else if (navigator.clipboard) navigator.clipboard.writeText(metin).catch(() => {});
  tost(mesaj || t('kopyalandi'));
}
function disari(adres) { if (N) N.disariAc(adres); else window.open(adres, '_blank'); }
let _altKapanis = null;
function altSayfa(html, kur, kapaninca) {
  const s = $('#altSayfa');
  s.innerHTML = '<div class="tutamac"></div>' + html;
  $('#perde').style.display = 'block';
  requestAnimationFrame(() => s.classList.add('acik'));
  _altKapanis = kapaninca || null;
  if (kur) kur(s);
  return s;
}
function altKapat() {
  const s = $('#altSayfa'); if (!s.classList.contains('acik')) return false;
  s.classList.remove('acik'); $('#perde').style.display = 'none';
  const f = _altKapanis; _altKapanis = null; if (f) f();
  return true;
}

/* ---------- Ortak parçalar ---------- */
function iskelet(n = 4, y = 72) { return Array.from({ length: n }, () => `<div class="iskelet" style="height:${y}px;margin:10px 0"></div>`).join(''); }
function bosDurum(simge, baslik, aciklama, dugme) {
  return `<div class="bos">${IK[simge] || ''}<div class="kalin" style="color:var(--yazi)">${esc(baslik)}</div><div class="kucuk" style="margin-top:4px">${esc(aciklama || '')}</div>${dugme || ''}</div>`;
}
function hataKutusu(e, yenidenId) {
  const k = e && e.kod;
  const ayarGerek = ['anahtarYok', 'keyInvalid', 'badRequest', 'accessNotConfigured', 'SERVICE_DISABLED', 'aiYok', 'API_KEY_INVALID', 'ipRefererBlocked', 'API_KEY_ANDROID_APP_BLOCKED', 'API_KEY_SERVICE_BLOCKED', 'forbidden', 'PERMISSION_DENIED'].includes(k);
  return `<div class="hata">${esc(hataMetni(e))}
    <div class="satir" style="margin-top:10px;gap:8px">${ayarGerek ? `<button class="btn kucuk ana" data-git="ayarlar">${t('ayarlaraGit')}</button>` : ''}
    ${k === 'yetki' ? `<button class="btn kucuk ana" data-yetki="1">${t('googleIleBaglan')}</button>` : ''}
    ${yenidenId ? `<button class="btn kucuk" id="${yenidenId}">${t('yenidenDene')}</button>` : ''}</div></div>`;
}
function rozetKat(kat) {
  if (kat == null) return '';
  if (kat >= 2) return `<span class="rozet patla">🔥 ${kat >= 10 ? Math.round(kat) : kat.toFixed(1)}x</span>`;
  if (kat >= 1.2) return `<span class="rozet yesil">${kat.toFixed(1)}x</span>`;
  if (kat < 0.6) return `<span class="rozet kirmizi">${kat.toFixed(1)}x</span>`;
  return `<span class="rozet">${kat.toFixed(1)}x</span>`;
}
function videoSatir(v, { kanal = true, kat = true } = {}) {
  return `<div class="video" data-video="${esc(v.id)}">
    <div class="kapak ${v.kisa ? 'dikey' : ''}" style="background-image:url('${esc(v.resim)}')"><span>${v.kisa ? 'Shorts' : sureMetin(v.sure)}</span></div>
    <div class="dolgu"><div class="b iki">${esc(v.baslik)}</div>
      <div class="m">${kanal ? esc(v.kanalAd) + ' · ' : ''}${kisaSayi(v.izl)} ${t('izlenme')} · ${goreli(v.yayin)}</div>
      <div class="satir sar" style="gap:6px;margin-top:6px">${kat ? rozetKat(v.kat) : ''}<span class="rozet">${kisaSayi(v.vph)} ${t('saatlik')}</span>${v.kanalAbone != null ? `<span class="rozet">${kisaSayi(v.kanalAbone)} ${t('abone')}</span>` : ''}</div>
    </div></div>`;
}
function halka(p, alt, renk) {
  return `<div class="halka" style="--p:${Math.round(p)};--renk:${renk || puanRengi(p)}"><div><div><b>${Math.round(p)}</b><small>${esc(alt || '')}</small></div></div></div>`;
}
function cubukSatir(etiket, oran, deger) {
  return `<div class="yatayCubuk"><span class="tek">${esc(etiket)}</span><div class="cubuk"><i style="width:${Math.max(1, Math.min(100, oran * 100))}%"></i></div><span class="kucuk soluk" style="text-align:right">${esc(deger)}</span></div>`;
}
/* Basit çizgi grafiği (SVG) */
function cizgiGrafik(degerler, { yukseklik = 110, renk = 'var(--vurgu)', etiketler } = {}) {
  if (!degerler.length) return '';
  const g = 300, h = yukseklik, en = Math.max(...degerler), az = Math.min(...degerler, 0);
  const ara = (en - az) || 1;
  const x = i => degerler.length === 1 ? g / 2 : i / (degerler.length - 1) * g;
  const y = v => h - 6 - (v - az) / ara * (h - 16);
  const yol = degerler.map((v, i) => (i ? 'L' : 'M') + x(i).toFixed(1) + ',' + y(v).toFixed(1)).join(' ');
  const alan = yol + ` L${g},${h} L0,${h} Z`;
  const id = 'g' + Math.random().toString(36).slice(2, 7);
  return `<svg class="grafik" viewBox="0 0 ${g} ${h + (etiketler ? 16 : 0)}" preserveAspectRatio="none">
    <defs><linearGradient id="${id}" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="${renk}" stop-opacity=".35"/><stop offset="1" stop-color="${renk}" stop-opacity="0"/></linearGradient></defs>
    <path d="${alan}" fill="url(#${id})"/><path d="${yol}" fill="none" stroke="${renk}" stroke-width="2.2" vector-effect="non-scaling-stroke"/>
    ${etiketler ? etiketler.map(([i, m]) => `<text x="${x(i)}" y="${h + 13}" font-size="10" fill="var(--soluk2)" text-anchor="${i === 0 ? 'start' : i === degerler.length - 1 ? 'end' : 'middle'}">${esc(m)}</text>`).join('') : ''}
  </svg>`;
}
/* Düğmeye basınca dönen simge göster, iş bitince geri al */
async function mesgul(btn, is) {
  if (!btn || btn.disabled) return;
  const eski = btn.innerHTML; btn.disabled = true; btn.innerHTML = '<span class="donen" style="width:18px;height:18px;border-width:2px"></span>';
  try { return await is(); } finally { btn.disabled = false; btn.innerHTML = eski; }
}

/* ---------- Yönlendirme ---------- */
const EKRAN = {};
const SEKMELER = ['panel', 'kelime', 'rakipler', 'fikirler', 'araclar'];
const Y = { sekme: 'panel', yigin: [], cizim: 0, kaydirma: {} };
function sekmeAc(ad) {
  if (Y.sekme === ad && !Y.yigin.length) { $('#icerik').scrollTop = 0; return; }
  Y.kaydirma[Y.sekme] = Y.yigin.length ? 0 : $('#icerik').scrollTop;
  Y.sekme = ad; Y.yigin = []; ciz();
}
function git(ad, param) { Y.yigin.push({ ad, param, kay: $('#icerik').scrollTop }); ciz(); }
function geriGit() {
  if (altKapat()) return true;
  if (Y.yigin.length) { const s = Y.yigin.pop(); ciz(s.kay); return true; }
  if (Y.sekme !== 'panel') { sekmeAc('panel'); return true; }
  return false;
}
window.geriGit = geriGit;
function simdiki() { return Y.yigin.length ? Y.yigin[Y.yigin.length - 1] : { ad: Y.sekme, param: null }; }
function yenidenCiz() { ciz($('#icerik').scrollTop); }
async function ciz(kaydir) {
  const s = simdiki(); const e = EKRAN[s.ad]; if (!e) return;
  const no = ++Y.cizim;
  document.body.classList.toggle('ic-yigin', Y.yigin.length > 0);
  $$('#alt button').forEach(b => b.classList.toggle('secili', b.dataset.sekme === Y.sekme));
  $('#ust h1').textContent = typeof e.baslik === 'function' ? e.baslik(s.param) : e.baslik;
  const kap = document.createElement('div'); kap.className = 'sayfa';
  const ic = $('#icerik'); ic.innerHTML = ''; ic.appendChild(kap);
  ic.scrollTop = 0;
  const canli = () => no === Y.cizim;
  try { await e.ciz(kap, s.param, canli); }
  catch (err) { if (canli()) kap.innerHTML = hataKutusu(err, 'yenidenBtn'); const b = $('#yenidenBtn', kap); if (b) b.onclick = yenidenCiz; console.error(err); }
  if (canli() && kaydir == null && !Y.yigin.length && Y.kaydirma[Y.sekme]) { ic.scrollTop = Y.kaydirma[Y.sekme]; Y.kaydirma[Y.sekme] = 0; }
  else if (canli() && kaydir) ic.scrollTop = kaydir;
}

/* Genel tıklama yakalayıcı */
document.addEventListener('click', ev => {
  const h = ev.target.closest('[data-video],[data-kanal],[data-git],[data-disari],[data-kopya],[data-kelime],[data-yetki]');
  if (!h) return;
  if (h.dataset.yetki) { mesgul(h, async () => { try { jetonUnut(); await jetonAl(true); yenidenCiz(); } catch (e) { tost(googleHataMetni(e.message || '')); } }); return; }
  if (h.dataset.video) { altKapat(); git('video', h.dataset.video); }
  else if (h.dataset.kanal) { altKapat(); git('kanal', h.dataset.kanal); }
  else if (h.dataset.git) { altKapat(); git(h.dataset.git, h.dataset.param || null); }
  else if (h.dataset.disari) disari(h.dataset.disari);
  else if (h.dataset.kopya != null) kopyala(h.dataset.kopya);
  else if (h.dataset.kelime) { altKapat(); git('kelimeAnaliz', h.dataset.kelime); }
});

/* ---------- Tema ---------- */
function temaUygula() {
  let t0 = ay('tema');
  if (t0 === 'sistem') t0 = matchMedia('(prefers-color-scheme: light)').matches ? 'acik' : 'koyu';
  document.documentElement.dataset.tema = t0;
  if (N) N.cubuk(t0 !== 'acik');
  const b = $('#temaBtn'); if (b) b.innerHTML = t0 === 'acik' ? IK.ay : IK.gunes;
}
window.sistemTemaDegisti = temaUygula;
