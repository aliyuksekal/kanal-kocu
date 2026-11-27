/* Kanal Koçu — kurulum sihirbazı, Google bağlantısı, ayarlar, tanıtım, açılış */
'use strict';

const SHA1 = '94:05:84:52:98:9D:4C:5D:18:07:0D:77:3A:25:9E:6D:54:0A:38:F8';
const PAKET = 'com.benim.kanalkocu';
const L_KUTUPHANE = 'https://console.cloud.google.com/apis/library/youtube.googleapis.com';
const L_ANALYTICS = 'https://console.cloud.google.com/apis/library/youtubeanalytics.googleapis.com';
const L_PROJE = 'https://console.cloud.google.com/projectcreate';
const L_KIMLIK = 'https://console.cloud.google.com/apis/credentials';
const L_IZIN = 'https://console.cloud.google.com/auth/overview';
const L_ISTEMCI = 'https://console.cloud.google.com/auth/clients';
const L_KITLE = 'https://console.cloud.google.com/auth/audience';
const L_AI = 'https://aistudio.google.com/apikey';

async function anahtarDene(anahtar) {
  const r = await http('GET', YT + 'channels?part=id&id=UCBR8-60-B28hp2BmDPdntcQ&key=' + encodeURIComponent(anahtar), {});
  if (r.durum === 200) { kotaEkle(1); return true; }
  throw apiHatasiCoz(r.durum, r.metin);
}
async function aiDene(anahtar) {
  const eski = ay('aiAnahtar'); AY.aiAnahtar = anahtar;
  try { await ai('Reply with the single word OK.', { sicaklik: 0 }); return true; } finally { AY.aiAnahtar = eski; }
}
function linkBtn(adres, metin) { return `<button class="btn kucuk cizgili" data-disari="${adres}">${IK.disari} ${metin}</button>`; }

function apiAdimlari() {
  return `<ol class="adimlar">
    <li>${t('api1')}<div style="margin-top:6px">${linkBtn(L_KUTUPHANE, 'YouTube Data API v3')}</div></li>
    <li>${t('api2')}</li><li>${t('api3')}<div style="margin-top:6px">${linkBtn(L_KIMLIK, t('kimlikBilgileri'))}</div></li><li>${t('api4')}</li></ol>
    <div class="bilgi kucuk">${t('apiUcretsiz')}</div>`;
}
function aiAdimlari() {
  return `<ol class="adimlar"><li>${t('ai1')}<div style="margin-top:6px">${linkBtn(L_AI, 'Google AI Studio')}</div></li><li>${t('ai2')}</li><li>${t('ai3')}</li></ol>`;
}

function googleAdimlari() {
  return `<ol class="adimlar">
    <li>${t('g0')}<div style="margin-top:6px">${linkBtn(L_PROJE, t('projeOlustur'))}</div></li>
    <li>${t('g1')}<div class="satir sar" style="gap:6px;margin-top:6px">${linkBtn(L_KUTUPHANE, 'YouTube Data API v3')}${linkBtn(L_ANALYTICS, 'YouTube Analytics API')}</div></li>
    <li>${t('g2')}<div style="margin-top:6px">${linkBtn(L_IZIN, t('izinEkrani'))}</div></li>
    <li>${t('g3')}<div style="margin-top:6px">${linkBtn(L_KITLE, t('testKullanicilari'))}</div></li>
    <li>${t('g4')}<div style="margin-top:6px">${linkBtn(L_ISTEMCI, t('istemciler'))}</div>
      <div class="anahtarSatir"><span class="dolgu">${PAKET}</span><button class="btn kucuk" data-kopya="${PAKET}">${IK.kopya}</button></div>
      <div class="anahtarSatir"><span class="dolgu">${SHA1}</span><button class="btn kucuk" data-kopya="${SHA1}">${IK.kopya}</button></div></li>
    <li>${t('g5')}</li></ol>`;
}
/* Google'a bağlanır, kanalı otomatik bulur. Başarılıysa kanal nesnesini (ya da true) döner. */
async function googleBaglan(hataEl) {
  if (hataEl) hataEl.innerHTML = '';
  try {
    jetonUnut();
    await jetonAl(true);
    onbellekTemizle(true);
    let kn = null;
    try {
      const j = await yt('channels', { part: PARCA_KANAL, mine: 'true' }, { ttl: 0, jetonla: true });
      if (j.items && j.items[0]) { kn = kanalDuzle(j.items[0]); kanalimYap(kn); }
    } catch (e) {
      if (hataEl) hataEl.innerHTML = `<div class="hata">${esc(hataMetni(e))}<div class="kucuk soluk" style="margin-top:6px">${esc(e.kod || '')}</div></div>`;
      return null;
    }
    tost(kn ? t('kanalBulundu', kn.ad) : t('googleBaglandi'));
    return kn || true;
  } catch (e) {
    const m = googleHataMetni(e.message || '');
    if (hataEl) hataEl.innerHTML = `<div class="hata">${esc(m)}</div>`; else tost(m);
    return null;
  }
}

/* ---------- Kurulum sihirbazı ---------- */
EKRAN.kurulum = {
  baslik: () => t('kurulum'),
  async ciz(k, adim) {
    adim = adim || (hazir() ? (ay('kanal') ? 3 : 2) : 1);
    const nokta = `<div class="noktalar">${[1, 2, 3, 4].map(i => `<i class="${i === +adim ? 's' : ''}"></i>`).join('')}</div>`;
    const ileri = n => { Y.yigin[Y.yigin.length - 1].param = n; yenidenCiz(); };
    if (adim == 1) {
      k.innerHTML = `${nokta}<div class="kart"><h2>1. ${t('girisBaslik')}</h2><p class="soluk kucuk" style="margin-top:0">${t('girisNeden')}</p>${googleAdimlari()}
        <button class="btn ana tam" id="gBaglan" style="margin-top:6px">${t('googleIleBaglan')}</button><div id="gHata"></div>
        <div class="kucuk soluk" style="margin-top:10px">${t('googleNot')}</div></div>
        <button class="btn tam cizgili" id="apiYol">${t('apiYedek')}</button>`;
      $('#gBaglan', k).onclick = () => mesgul($('#gBaglan', k), async () => {
        const r = await googleBaglan($('#gHata', k));
        if (r) ileri(r === true ? 2 : 3);
      });
      $('#apiYol', k).onclick = () => ileri('anahtar');
      return;
    }
    adim = adim === 'anahtar' ? 'anahtar' : +adim;
    if (adim === 'anahtar') {
      k.innerHTML = `${nokta}<div class="kart"><h2>1. ${t('apiAnahtari')}</h2><p class="soluk kucuk" style="margin-top:0">${t('apiNeden')}</p>${apiAdimlari()}
        <label class="et">${t('apiAnahtari')}</label><input class="giris" id="aGir" value="${esc(ay('anahtar'))}" placeholder="AIza…" autocomplete="off" spellcheck="false">
        <button class="btn ana tam" id="aDene" style="margin-top:12px">${t('kaydetDene')}</button><div id="aHata"></div></div>`;
      $('#aDene', k).onclick = () => mesgul($('#aDene', k), async () => {
        const v = $('#aGir', k).value.trim().replace(/\s/g, '');
        if (!v) { tost(t('h_anahtarYok')); return; }
        $('#aHata', k).innerHTML = '';
        try { await anahtarDene(v); ayKoy('anahtar', v); tost(t('anahtarCalisiyor')); ileri(ay('kanal') ? 3 : 2); }
        catch (e) { $('#aHata', k).innerHTML = `<div class="hata">${esc(hataMetni(e))}<div class="kucuk soluk" style="margin-top:6px">${esc(e.kod || '')}</div></div>`; }
      });
    } else if (adim === 2) {
      k.innerHTML = `${nokta}<div class="kart"><h2>2. ${t('kanalin')}</h2><p class="soluk kucuk" style="margin-top:0">${t('kanalNeden')}</p>
        <div class="araKutu"><input class="giris" id="kGir" placeholder="${t('kanalGirOrnek')}"><button class="btn ana" id="kBul">${t('bul')}</button></div><div id="kSonuc"></div></div>
        <button class="btn tam cizgili" id="atla">${t('simdilikAtla')}</button>`;
      $('#atla', k).onclick = () => ileri(3);
      $('#kBul', k).onclick = () => mesgul($('#kBul', k), async () => {
        try {
          const kn = await kanalBul($('#kGir', k).value);
          $('#kSonuc', k).innerHTML = `<div class="kanalSatir"><div class="avatar" style="background-image:url('${esc(kn.resim)}')"></div><div class="dolgu"><div class="kalin">${esc(kn.ad)}</div><div class="kucuk soluk">${kisaSayi(kn.abone)} ${t('abone')} · ${tamSayi(kn.video)} ${t('video')}</div></div></div>
            <button class="btn ana tam" id="evet">${t('buBenim')}</button>`;
          $('#evet', k).onclick = () => { kanalimYap(kn); ileri(3); };
        } catch (e) { tost(hataMetni(e)); }
      });
    } else if (adim === 3) {
      const sec = new Set(ay('bolgeler') || ['US', 'GB', 'DE']);
      k.innerHTML = `${nokta}<div class="kart"><h2>3. ${t('hedefKitle')}</h2>
        <label class="et">${t('icerikDili')}</label><div class="cipler" id="iDil">${[['en', 'English'], ['tr', 'Türkçe'], ['de', 'Deutsch'], ['es', 'Español'], ['fr', 'Français'], ['ru', 'Русский'], ['pt', 'Português']].map(([c, a]) => `<button class="cip ${c === ay('icerikDili') ? 'secili' : ''}" data-d="${c}">${a}</button>`).join('')}</div>
        <label class="et">${t('hedefBolgeler')}</label><div>${BOLGE_LISTE.filter(b => b !== 'GLOBAL').map(b => `<span class="etiket ${sec.has(b) ? 'secili' : ''}" data-b="${b}">${bolgeAdi(b)}</span>`).join('')}</div>
        <label class="et">${t('nisinNe')}</label><input class="giris" id="nGir" value="${esc(ay('nis'))}" placeholder="what if, scale comparison, space">
        <div class="kucuk soluk" style="margin-top:6px">${t('nisA')}</div>
        <button class="btn ana tam" id="devam" style="margin-top:14px">${t('devam')}</button></div>`;
      $$('#iDil .cip', k).forEach(b => b.onclick = () => { ayKoy('icerikDili', b.dataset.d); $$('#iDil .cip', k).forEach(x => x.classList.toggle('secili', x === b)); });
      $$('[data-b]', k).forEach(b => b.onclick = () => { sec.has(b.dataset.b) ? sec.delete(b.dataset.b) : sec.add(b.dataset.b); b.classList.toggle('secili'); });
      $('#devam', k).onclick = () => { if (!sec.size) sec.add('US'); ayKoy('bolgeler', [...sec]); ayKoy('bolge', [...sec][0]); ayKoy('nis', $('#nGir', k).value.trim()); ileri(4); };
    } else {
      k.innerHTML = `${nokta}<div class="kart"><h2>4. ${t('aiAnahtari')} <span class="rozet">${t('istegeBagli')}</span></h2><p class="soluk kucuk" style="margin-top:0">${t('aiNeden')}</p>${aiAdimlari()}
        <input class="giris" id="aiGir" value="${esc(ay('aiAnahtar'))}" placeholder="AIza…" autocomplete="off" spellcheck="false">
        <button class="btn ana tam" id="aiDene" style="margin-top:12px">${t('kaydetDene')}</button></div>
        <div class="kart"><h3>${IK.kilit.replace('<svg', '<svg style="width:18px;height:18px"')} ${t('googleBagla')} <span class="rozet">${t('istegeBagli')}</span></h3><p class="soluk kucuk" style="margin-top:0">${t('derinAnalizA')}</p>
        <button class="btn tam" data-git="googleBagla">${t('nasilBaglanir')}</button></div>
        <button class="btn ana tam" id="bitir">${t('bitir')}</button>`;
      $('#aiDene', k).onclick = () => mesgul($('#aiDene', k), async () => {
        const v = $('#aiGir', k).value.trim().replace(/\s/g, ''); if (!v) return;
        try { await aiDene(v); ayKoy('aiAnahtar', v); tost(t('anahtarCalisiyor')); } catch (e) { tost(hataMetni(e)); }
      });
      $('#bitir', k).onclick = () => { ayKoy('kurulumBitti', true); Y.yigin = []; sekmeAc('panel'); ciz(); };
    }
  }
};

/* ---------- Google hesabı bağlama (YouTube Analytics) ---------- */
function googleHataMetni(h) {
  if (/kod:10\b/.test(h)) return t('g_hata10');
  if (/kod:16\b|iptal|kod:12501/.test(h)) return t('g_iptal');
  if (/kod:7\b/.test(h)) return t('h_ag');
  if (/izin_gerekli/.test(h)) return t('g_izin');
  return t('g_genel') + ' (' + h + ')';
}
EKRAN.googleBagla = {
  baslik: () => t('googleBagla'),
  async ciz(k) {
    const bagli = ay('googleBagli');
    k.innerHTML = `<div class="kart"><h2>${t('googleBagla')}</h2><p class="soluk kucuk" style="margin-top:0">${t('googleNeden')}</p>
      ${bagli ? `<div class="bilgi">✅ ${t('googleBagliDurum')}</div>` : ''}
      ${googleAdimlari()}
      <button class="btn ana tam" id="baglan">${t('googleIleBaglan')}</button><div id="gHata"></div>
      ${bagli ? `<button class="btn tam cizgili" id="kopar" style="margin-top:8px">${t('baglantiKes')}</button>` : ''}
      <div class="kucuk soluk" style="margin-top:10px">${t('googleNot')}</div></div>`;
    $('#baglan', k).onclick = () => mesgul($('#baglan', k), async () => {
      const r = await googleBaglan($('#gHata', k));
      if (r) geriGit();
    });
    const kp = $('#kopar', k); if (kp) kp.onclick = () => { ayKoy('googleBagli', false); ayKoy('ulkeDagilimi', null); jetonUnut(); yenidenCiz(); };
  }
};

/* ---------- Ayarlar ---------- */
const ARAYUZ_DILLERI = [['tr', 'Türkçe'], ['en', 'English'], ['ru', 'Русский'], ['uz', 'Oʻzbekcha'], ['zh', '中文'], ['ko', '한국어']];
function gizle(a) { return a ? a.slice(0, 6) + '••••••' + a.slice(-4) : '—'; }
EKRAN.ayarlar = {
  baslik: () => t('ayarlar'),
  async ciz(k) {
    const surum = N ? N.surum() : 'web';
    k.innerHTML = `
      <div class="kart"><h2>${t('hesaplar')}</h2>
        <div class="madde"><div class="dolgu"><div class="kalin">${t('apiAnahtari')}</div><div class="kucuk soluk">${gizle(ay('anahtar'))}</div></div><button class="btn kucuk" id="apiDeg">${t('degistir')}</button></div>
        <div class="madde"><div class="dolgu"><div class="kalin">${t('aiAnahtari')}</div><div class="kucuk soluk">${gizle(ay('aiAnahtar'))}</div></div><button class="btn kucuk" id="aiDeg">${ay('aiAnahtar') ? t('degistir') : t('ekle')}</button></div>
        <div class="madde"><div class="dolgu"><div class="kalin">${t('googleHesabi')}</div><div class="kucuk soluk">${ay('googleBagli') ? t('bagli') : t('bagliDegil')}</div></div><button class="btn kucuk" data-git="googleBagla">${ay('googleBagli') ? t('yonet') : t('bagla')}</button></div>
        <div class="madde"><div class="dolgu"><div class="kalin">${t('kanalin')}</div><div class="kucuk soluk">${esc(ay('kanalAd') || '—')}</div></div><button class="btn kucuk" id="kanalDeg">${t('degistir')}</button></div></div>
      <div class="kart"><h2>${t('icerik')}</h2>
        <label class="et" style="margin-top:0">${t('icerikDili')}</label><div class="cipler" id="iDil">${[['en', 'English'], ['tr', 'Türkçe'], ['de', 'Deutsch'], ['es', 'Español'], ['fr', 'Français'], ['ru', 'Русский'], ['pt', 'Português']].map(([c, a]) => `<button class="cip ${c === ay('icerikDili') ? 'secili' : ''}" data-d="${c}">${a}</button>`).join('')}</div>
        <label class="et">${t('hedefBolgeler')}</label><div>${BOLGE_LISTE.filter(b => b !== 'GLOBAL').map(b => `<span class="etiket ${(ay('bolgeler') || []).includes(b) ? 'secili' : ''}" data-b="${b}">${bolgeAdi(b)}</span>`).join('')}</div>
        <label class="et">${t('nisinNe')}</label><div class="araKutu"><input class="giris" id="nGir" value="${esc(ay('nis'))}"><button class="btn" id="nKaydet">${t('kaydet')}</button></div></div>
      <div class="kart"><h2>${t('gorunum')}</h2>
        <label class="et" style="margin-top:0">${t('tema')}</label><div class="cipler" id="tSec">${[['koyu', '🌙 ' + t('koyu')], ['acik', '☀️ ' + t('acik')], ['sistem', '📱 ' + t('sistem')]].map(([c, a]) => `<button class="cip ${c === ay('tema') ? 'secili' : ''}" data-t="${c}">${a}</button>`).join('')}</div>
        <label class="et">${t('arayuzDili')}</label><div class="cipler" id="dSec">${ARAYUZ_DILLERI.map(([c, a]) => `<button class="cip ${c === DIL ? 'secili' : ''}" data-l="${c}">${a}</button>`).join('')}</div></div>
      <div class="kart"><h2>${t('bildirimler')}</h2>
        <div class="madde"><div class="dolgu"><div class="kalin">${t('rakipUyari')}</div><div class="kucuk soluk">${t('rakipUyariA')}</div></div><button class="cip ${ay('uyari') !== '0' ? 'secili' : ''}" id="uyari" style="flex:none">${ay('uyari') !== '0' ? t('acik2') : t('kapali')}</button></div>
        ${N && !N.bildirimAcik() ? `<button class="btn tam" id="izin" style="margin-top:8px">${IK.zil} ${t('bildirimIzni')}</button>` : ''}
        ${N ? `<button class="btn tam cizgili" id="simdi" style="margin-top:8px">${t('simdiKontrol')}</button>` : ''}</div>
      <div class="kart"><h2>${t('veri')}</h2>
        <div class="madde"><div class="dolgu"><div class="kalin">${t('kotaBugun')}</div><div class="kucuk soluk">${tamSayi(kotaKullanilan())} / 10.000 · ${t('kotaSifir')}</div></div></div>
        <div class="satir sar" style="gap:8px;margin-top:8px"><button class="btn kucuk" id="obTemizle">${t('onbellekTemizle')}</button><button class="btn kucuk" id="tanitimBtn">${t('tanitimGoster')}</button><button class="btn kucuk" data-git="kurulum">${t('kurulum')}</button><button class="btn kucuk" id="sifirla" style="color:var(--kirmizi)">${t('sifirla')}</button></div></div>
      <div class="kart ortala"><div class="kalin">${t('app')}</div><div class="kucuk soluk">${t('surum')} ${esc(surum)} · matali</div><div class="kucuk soluk" style="margin-top:6px">${t('gizlilikNotu')}</div></div>`;
    const anahtarSor = (baslik, adimlar, mevcut, dene, kaydet) => {
      const s = altSayfa(`<h2 style="margin:0 0 6px">${baslik}</h2>${adimlar}<input class="giris" id="yGir" value="${esc(mevcut)}" placeholder="AIza…" autocomplete="off" spellcheck="false">
        <button class="btn ana tam" id="yDene" style="margin-top:12px">${t('kaydetDene')}</button><div id="yHata"></div>${mevcut ? `<button class="btn tam cizgili" id="ySil" style="margin-top:8px">${t('kaldir')}</button>` : ''}`);
      $('#yDene', s).onclick = () => mesgul($('#yDene', s), async () => {
        const v = $('#yGir', s).value.trim().replace(/\s/g, ''); if (!v) return;
        $('#yHata', s).innerHTML = '';
        try { await dene(v); kaydet(v); tost(t('anahtarCalisiyor')); altKapat(); yenidenCiz(); }
        catch (e) { $('#yHata', s).innerHTML = `<div class="hata">${esc(hataMetni(e))}<div class="kucuk soluk" style="margin-top:6px">${esc(e.kod || '')}</div></div>`; }
      });
      const sl = $('#ySil', s); if (sl) sl.onclick = () => { kaydet(''); altKapat(); yenidenCiz(); };
    };
    $('#apiDeg', k).onclick = () => anahtarSor(t('apiAnahtari'), apiAdimlari(), ay('anahtar'), anahtarDene, v => ayKoy('anahtar', v));
    $('#aiDeg', k).onclick = () => anahtarSor(t('aiAnahtari'), `<p class="soluk kucuk">${t('aiNeden')}</p>` + aiAdimlari(), ay('aiAnahtar'), aiDene, v => ayKoy('aiAnahtar', v));
    $('#kanalDeg', k).onclick = () => {
      const s = altSayfa(`<h2 style="margin:0 0 10px">${t('kanalin')}</h2><div class="araKutu"><input class="giris" id="kGir" placeholder="${t('kanalGirOrnek')}"><button class="btn ana" id="kBul">${t('bul')}</button></div>`);
      $('#kBul', s).onclick = () => mesgul($('#kBul', s), async () => {
        try { const kn = await kanalBul($('#kGir', s).value); kanalimYap(kn); tost(t('kanalBulundu', kn.ad)); altKapat(); yenidenCiz(); } catch (e) { tost(hataMetni(e)); }
      });
    };
    $$('#iDil .cip', k).forEach(b => b.onclick = () => { ayKoy('icerikDili', b.dataset.d); $$('#iDil .cip', k).forEach(x => x.classList.toggle('secili', x === b)); });
    $$('[data-b]', k).forEach(b => b.onclick = () => {
      const s = new Set(ay('bolgeler') || []); s.has(b.dataset.b) ? s.delete(b.dataset.b) : s.add(b.dataset.b);
      if (!s.size) s.add('US'); ayKoy('bolgeler', [...s]); b.classList.toggle('secili', s.has(b.dataset.b));
    });
    $('#nKaydet', k).onclick = () => { ayKoy('nis', $('#nGir', k).value.trim()); tost(t('kaydedildi')); };
    $$('#tSec .cip', k).forEach(b => b.onclick = () => { ayKoy('tema', b.dataset.t); temaUygula(); yenidenCiz(); });
    $$('#dSec .cip', k).forEach(b => b.onclick = () => { ayKoy('dil', b.dataset.l); dilKur(); altGezinmeKur(); yenidenCiz(); });
    $('#uyari', k).onclick = () => { ayKoy('uyari', ay('uyari') === '0' ? '1' : '0'); if (ay('uyari') === '1' && N && !N.bildirimAcik()) N.bildirimIzniIste(); yenidenCiz(); };
    const iz = $('#izin', k); if (iz) iz.onclick = () => { N.bildirimIzniIste(); setTimeout(yenidenCiz, 4000); };
    const sm = $('#simdi', k); if (sm) sm.onclick = () => { N.bekciSimdi(); tost(t('kontrolBasladi')); };
    $('#obTemizle', k).onclick = () => { onbellekTemizle(true); tost(t('temizlendi')); };
    $('#tanitimBtn', k).onclick = () => tanitimGoster();
    $('#sifirla', k).onclick = () => {
      if (!confirm(t('sifirlaSor'))) return;
      onbellekTemizle(true); localStorage.removeItem(AYAR_ANAHTAR); localStorage.removeItem('kk_anlik');
      if (N) { ['anahtar', 'kanal', 'rakipler', 'gorulen', 'anlik', 'uyari'].forEach(x => N.ayarYaz(x, '')); }
      AY = {}; location.reload();
    };
  }
};

/* ---------- Tanıtım (ilk açılış) ---------- */
function tanitimGoster() {
  const S = [['trend', 'tn1', 'tn1A'], ['kelime', 'tn2', 'tn2A'], ['fikir', 'tn3', 'tn3A'], ['para', 'tn4', 'tn4A'], ['kilit', 'tn5', 'tn5A']];
  let i = 0;
  const d = document.createElement('div'); d.className = 'tanitim'; document.body.appendChild(d);
  const ciz3 = () => {
    const [s, b, a] = S[i];
    d.innerHTML = `<div class="satir" style="justify-content:flex-end"><button class="btn kucuk cizgili" id="tAtla">${t('atla')}</button></div>
      <div class="slayt"><div class="buyukSimge">${IK[s]}</div><h2>${t(b)}</h2><p>${t(a)}</p></div>
      <div class="noktalar">${S.map((_, j) => `<i class="${j === i ? 's' : ''}"></i>`).join('')}</div>
      <button class="btn ana tam" id="tIleri">${i === S.length - 1 ? t('basla') : t('ileri')}</button>`;
    $('#tIleri', d).onclick = () => { if (i < S.length - 1) { i++; ciz3(); } else bitir(); };
    $('#tAtla', d).onclick = bitir;
  };
  const bitir = () => { d.remove(); ayKoy('tanitimGoruldu', true); if (!hazir()) git('kurulum'); };
  let x0 = null;
  d.addEventListener('touchstart', e => { x0 = e.touches[0].clientX; }, { passive: true });
  d.addEventListener('touchend', e => { if (x0 == null) return; const dx = e.changedTouches[0].clientX - x0; if (dx < -50 && i < S.length - 1) { i++; ciz3(); } else if (dx > 50 && i > 0) { i--; ciz3(); } x0 = null; });
  ciz3();
}

/* ---------- Açılış ---------- */
function altGezinmeKur() {
  const ad = { panel: 'panel', kelime: 'kelime', rakipler: 'rakipler', fikirler: 'fikirler', araclar: 'araclar' };
  const sim = { panel: 'panel', kelime: 'kelime', rakipler: 'rakip', fikirler: 'fikir', araclar: 'arac' };
  $('#alt').innerHTML = SEKMELER.map(s => `<button data-sekme="${s}">${IK[sim[s]]}<span>${t(ad[s] === 'panel' ? 'panelKisa' : ad[s] === 'kelime' ? 'kelimeKisa' : ad[s])}</span></button>`).join('');
  $$('#alt button').forEach(b => b.onclick = () => sekmeAc(b.dataset.sekme));
  $$('#alt button').forEach(b => b.classList.toggle('secili', b.dataset.sekme === Y.sekme));
}
function basla() {
  dilKur();
  temaUygula();
  $('#geriBtn').innerHTML = IK.geri; $('#geriBtn').onclick = () => geriGit();
  $('#ayarBtn').innerHTML = IK.ayar; $('#ayarBtn').onclick = () => git('ayarlar');
  $('#temaBtn').onclick = () => { ayKoy('tema', document.documentElement.dataset.tema === 'acik' ? 'koyu' : 'acik'); temaUygula(); };
  $('#perde').onclick = altKapat;
  altGezinmeKur();
  ciz();
  if (!ay('tanitimGoruldu')) tanitimGoster();
  else if (!hazir()) git('kurulum');
  setTimeout(() => window.paylasimGeldi && window.paylasimGeldi(), 300);
}
document.addEventListener('DOMContentLoaded', basla);
