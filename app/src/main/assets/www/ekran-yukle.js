/* Kanal Koçu — Video Yükle: Gemini videoyu izler, SEO hazırlar; YouTube uygulamasıyla gizli yükleme; bilgiler videoya otomatik yazılır */
'use strict';

function yIs() { return ay('yuklemeIsi') || null; }
function yIsKoy(x) { ayKoy('yuklemeIsi', x); }
function boyutMetin(b) { return b ? (b > 1e9 ? (b / 1e9).toFixed(2) + ' GB' : (b / 1e6).toFixed(1) + ' MB') : '—'; }
function ceviriDilleri(dil) { return ['en', 'de', 'fr', 'es', 'pt', 'it'].filter(d => d !== dil).slice(0, 5); }

EKRAN.yukle = {
  baslik: () => t('yukle'),
  async ciz(k, _, canli) {
    const is = yIs();
    if (!is) return yukleBaslangic(k);
    if (is.asama === 'secildi') return yukleSecildi(k, is, canli);
    if (is.asama === 'hazir') return yukleDuzenle(k, is);
    if (is.asama === 'youtube') return yukleBekle(k, is, canli);
    return yukleBitti(k, is);
  }
};

function yukleBaslangic(k) {
  k.innerHTML = `<div class="kart ortala" style="padding:24px 16px">
      <div style="width:64px;height:64px;border-radius:20px;margin:0 auto 12px;display:grid;place-items:center;background:linear-gradient(135deg,var(--vurgu),var(--vurgu2));color:#fff">${IK.video.replace('<svg', '<svg style="width:32px;height:32px"')}</div>
      <h2 style="justify-content:center">${t('yukle')}</h2><p class="soluk">${t('y_secA')}</p>
      <button class="btn ana tam" id="ySec">${IK.ekle} ${t('y_sec')}</button></div>
    <div class="kart"><ol class="adimlar"><li>${t('y_adim1')}</li><li>${t('y_adim2')}</li><li>${t('y_adim3')}</li><li>${t('y_adim4')}</li></ol></div>
    ${!ay('aiAnahtar') ? `<div class="hata">${t('aiGerekliA')}<div style="margin-top:8px"><button class="btn kucuk ana" data-git="ayarlar">${t('aiAnahtarEkle')}</button></div></div>` : ''}
    ${!ay('googleBagli') ? `<div class="hata">${t('y_googleGerek')}<div style="margin-top:8px"><button class="btn kucuk ana" data-git="googleBagla">${t('googleIleBaglan')}</button></div></div>` : ''}`;
  $('#ySec', k).onclick = () => mesgul($('#ySec', k), async () => {
    if (!N) { tost(t('h_genel')); return; }
    const v = await yerel('videoSec');
    if (!v || !v.uri) return;
    if (v.boyut && v.boyut > 2e9) { tost(t('y_buyuk')); return; }
    yIsKoy({ asama: 'secildi', video: v, not: '', ceviri: true, z: Date.now() });
    yenidenCiz();
  });
}

function videoKarti(v) {
  const kisa = (v.sure || 0) <= 180000;
  return `<div class="kart"><div class="satir" style="align-items:flex-start">
    <div style="width:${(v.boy || 16) > (v.en || 9) ? 84 : 150}px;aspect-ratio:${v.en || 9}/${v.boy || 16};border-radius:12px;background:#000 url('${esc(v.kare || '')}') center/cover;flex:none"></div>
    <div class="dolgu"><div class="kalin tek">${esc(v.ad || 'video')}</div>
      <div class="kucuk soluk" style="margin-top:4px">${sureMetin((v.sure || 0) / 1000)} · ${boyutMetin(v.boyut)}${v.en ? ' · ' + v.en + '×' + v.boy : ''}</div>
      <div class="satir sar" style="gap:6px;margin-top:8px"><span class="rozet ${kisa ? 'yesil' : ''}">${kisa ? '⚡ Shorts' : '🎬 ' + t('uzunVideo')}</span></div></div></div></div>`;
}

function yukleSecildi(k, is, canli) {
  k.innerHTML = `${videoKarti(is.video)}
    <div class="kart"><label class="et" style="margin-top:0">${t('y_not')}</label>
      <textarea class="giris" id="yNot" rows="2" placeholder="${t('y_notOrnek')}">${esc(is.not || '')}</textarea>
      <div class="madde" style="margin-top:8px"><div class="dolgu"><div class="kalin kucuk">${t('y_cevirEkle')}</div><div class="kucuk soluk">${ceviriDilleri(ay('icerikDili')).join(', ').toUpperCase()}</div></div>
        <button class="cip ${is.ceviri ? 'secili' : ''}" id="yCeviri" style="flex:none">${is.ceviri ? t('acik2') : t('kapali')}</button></div>
      <button class="btn ana tam" id="yAnaliz" style="margin-top:12px">${IK.ai} ${t('y_analiz')}</button>
      <div id="yDurum"></div></div>
    <button class="btn tam cizgili" id="yBaska">${t('y_digerVideo')}</button>`;
  $('#yNot', k).oninput = () => { is.not = $('#yNot', k).value; yIsKoy(is); };
  $('#yCeviri', k).onclick = () => { is.ceviri = !is.ceviri; yIsKoy(is); yenidenCiz(); };
  $('#yBaska', k).onclick = () => { yIsKoy(null); yenidenCiz(); };
  if (is.dosya) $('#yAnaliz', k).insertAdjacentHTML('afterend', `<div class="kucuk soluk" style="margin-top:8px">✓ ${t('y_zatenYuklu')}</div>`);
  $('#yAnaliz', k).onclick = () => mesgul($('#yAnaliz', k), async () => {
    const d = $('#yDurum', k);
    const yaz = (m, yz) => { if (canli()) d.innerHTML = `<div class="satir" style="margin-top:12px"><span class="donen"></span><span class="kucuk">${esc(m)}</span></div>${yz != null ? `<div class="cubuk" style="margin-top:8px"><i style="width:${yz}%"></i></div>` : ''}`; };
    try {
      // Gemini'ye yüklenen dosya 48 saat saklanır: analiz başarısız olursa video tekrar yüklenmez
      let dosya = is.dosya && is.dosya.uri && Date.now() - is.dosya.z < 40 * 3600e3 ? is.dosya : null;
      if (!dosya) {
        yaz(t('y_yukleniyor', 0), 0);
        dosya = await geminiVideoYukle(is.video, yz => yaz(t('y_yukleniyor', yz), yz), () => yaz(t('y_isleniyor')));
        is.dosya = { uri: dosya.uri, mime: dosya.mime, z: Date.now() }; yIsKoy(is);
      }
      yaz(t('y_dusunuyor'));
      const kisa = (is.video.sure || 0) <= 180000, dil = ay('icerikDili') || 'en';
      const r = await ai(t('aiVideoIstem', nisMetni(), dil, kisa ? 'YouTube Shorts (vertical, under 3 minutes)' : 'long-form YouTube video', is.not || '-', is.ceviri ? ceviriDilleri(dil).join(', ') : 'none'),
        { json: true, sicaklik: 0.7, dosya });
      const basliklar = (r.basliklar || r.titles || []).filter(Boolean);
      const hash = (r.hashtagler || r.hashtags || []).map(h => '#' + String(h).replace(/^#+/, '').replace(/\s+/g, ''));
      let aciklama = String(r.aciklama || r.description || '');
      const eksik = hash.filter(h => !aciklama.toLowerCase().includes(h.toLowerCase()));
      if (eksik.length) aciklama = aciklama.trim() + '\n\n' + eksik.join(' ');
      is.paket = {
        dil, kisa, ozet: r.ozet || '', kelime: r.kelime || r.keyword || '', basliklar, baslik: basliklar[0] || '',
        aciklama: aciklama.trim(), etiketler: etiketSigdir((r.etiketler || r.tags || []).map(String), 480), hashtagler: hash,
        ceviriler: is.ceviri ? (r.ceviriler || r.translations || []).map(c => ({ dil: c.dil || c.lang, baslik: c.baslik || c.title || '', aciklama: c.aciklama || c.description || '' })) : [],
        kapakAni: r.kapakAni || r.thumbnailMoment || '', ipuclari: r.ipuclari || r.tips || []
      };
      is.asama = 'hazir'; yIsKoy(is);
      if (canli()) yenidenCiz();
    } catch (e) { if (canli()) d.innerHTML = hataKutusu(e); }
  });
}

function yukleDuzenle(k, is) {
  const p = is.paket;
  k.innerHTML = `${videoKarti(is.video)}
    ${p.ozet ? `<div class="kart"><h3>${IK.ai.replace('<svg', '<svg style="width:18px;height:18px;color:var(--vurgu)"')} ${t('y_ozet')}</h3><div class="kucuk">${esc(p.ozet)}</div>
      ${p.kapakAni ? `<div class="kucuk" style="margin-top:8px"><b>🖼 ${t('y_kapakAni')}:</b> ${esc(p.kapakAni)}</div>` : ''}</div>` : ''}
    <div class="kart"><div class="satir">${halka(0, 'SEO')}<div class="dolgu"><div class="kalin" id="pEt">—</div><div class="kucuk soluk">${t('hedefKelime')}: ${esc(p.kelime || '—')}</div></div></div></div>
    <div class="kart">
      <label class="et" style="margin-top:0">${t('y_basliklar')}</label>
      <div>${p.basliklar.map((b, i) => `<span class="etiket" data-b="${i}">${esc(b)}</span>`).join('')}</div>
      <label class="et">${t('baslik')} <span id="pBUz" class="soluk"></span></label><input class="giris" id="pBaslik" value="${esc(p.baslik)}" maxlength="100">
      <label class="et">${t('aciklama')}</label><textarea class="giris" id="pAciklama" rows="8">${esc(p.aciklama)}</textarea>
      <label class="et">${t('etiketler')} <span id="pEUz" class="soluk"></span></label><textarea class="giris" id="pEtiket" rows="3">${esc(p.etiketler.join(', '))}</textarea>
    </div>
    <div class="kart" id="pMaddeler"></div>
    ${p.ceviriler.length ? `<div class="kart"><h3>${IK.ceviri.replace('<svg', '<svg style="width:18px;height:18px"')} ${t('y_ceviriler')}</h3>
      ${p.ceviriler.map(c => `<div class="madde"><span class="rozet">${esc(String(c.dil).toUpperCase())}</span><div class="dolgu kucuk"><b>${esc(c.baslik)}</b><div class="soluk iki">${esc(c.aciklama)}</div></div></div>`).join('')}</div>` : ''}
    ${(p.ipuclari || []).length ? `<div class="kart"><h3>💡 ${t('y_ipuclari')}</h3>${p.ipuclari.map(x => `<div class="madde kucuk">• ${esc(x)}</div>`).join('')}</div>` : ''}
    <div class="bilgi kucuk">${t('y_youtubeA')}</div>
    <button class="btn ana tam" id="pYukle">${IK.video} ${t('y_youtubeYukle')}</button>
    <div class="satir sar" style="gap:8px;margin-top:10px"><button class="btn kucuk" id="pYeniden">${IK.yenile} ${t('y_yenidenAnaliz')}</button><button class="btn kucuk" id="pVazgec">${t('y_vazgec')}</button></div>
    <div class="kucuk soluk" style="margin-top:12px">${t('y_sentetikNot')}</div>`;
  const etDizi = s => s.split(/[,\n]/).map(x => x.trim()).filter(Boolean);
  const kaydet = () => {
    p.baslik = $('#pBaslik', k).value; p.aciklama = $('#pAciklama', k).value; p.etiketler = etDizi($('#pEtiket', k).value);
    yIsKoy(is);
    const sp = seoPuani({ kelime: p.kelime, baslik: p.baslik, aciklama: p.aciklama, etiketler: p.etiketler, kisa: p.kisa });
    const h = $('.halka', k); h.style.setProperty('--p', sp.puan); h.style.setProperty('--renk', puanRengi(sp.puan)); $('.halka b', k).textContent = sp.puan;
    $('#pEt', k).textContent = t('seoPuani') + ': ' + puanEtiketi(sp.puan);
    $('#pBUz', k).textContent = `(${sp.baslikUzunluk}/100)`; $('#pEUz', k).textContent = `(${sp.etiketUzunluk}/500)`;
    $('#pMaddeler', k).innerHTML = sp.maddeler.filter(m => !m.ok).map(m => `<div class="madde"><div class="i no">!</div><div class="dolgu kucuk">${esc(m.metin)}<div class="soluk">${esc(m.ipucu)}</div></div></div>`).join('') || `<div class="madde"><div class="i ok">✓</div><div class="dolgu kucuk">${t('y_seoTamam')}</div></div>`;
  };
  ['#pBaslik', '#pAciklama', '#pEtiket'].forEach(s => $(s, k).oninput = kaydet);
  $$('[data-b]', k).forEach(b => b.onclick = () => { $('#pBaslik', k).value = p.basliklar[+b.dataset.b]; kaydet(); });
  kaydet();
  $('#pYeniden', k).onclick = () => { is.asama = 'secildi'; yIsKoy(is); yenidenCiz(); };
  $('#pVazgec', k).onclick = () => { if (confirm(t('y_vazgecSor'))) { yIsKoy(null); yenidenCiz(); } };
  $('#pYukle', k).onclick = () => {
    kaydet();
    if (!ay('googleBagli')) { git('googleBagla'); return; }
    kopyala(p.baslik, t('y_baslikKopyalandi'));
    is.asama = 'youtube'; is.baslangic = Date.now(); yIsKoy(is);
    const ok = N && N.youtubeyeGonder(is.video.uri, is.video.mime || 'video/*', p.baslik);
    if (!ok) tost(t('y_youtubeAcilmadi'));
    setTimeout(yenidenCiz, 400);
  };
}

/* YouTube'a yüklenen videoyu bulur, bilgileri yazar */
function yukleBekle(k, is, canli) {
  let deneme = 0, adaylar = [];
  k.innerHTML = `<div class="kart ortala" id="bDurum"><span class="donen"></span><div class="kucuk" style="margin-top:10px">${t('y_bekleniyor')}</div></div>
    <div id="bAday"></div>
    <div class="satir sar" style="gap:8px;margin-top:8px">
      <button class="btn kucuk" id="bAra">${IK.yenile} ${t('y_yenidenAra')}</button>
      <button class="btn kucuk" id="bListe">${t('y_listedenSec')}</button>
      <button class="btn kucuk" id="bTekrar">${IK.video} ${t('y_youtubeTekrar')}</button>
      <button class="btn kucuk" id="bGeri">${t('y_bilgilereDon')}</button></div>
    <div class="bilgi kucuk" style="margin-top:12px">${t('y_youtubeA')}</div>`;
  const aday = (v) => {
    $('#bDurum', k).classList.add('gizli');
    $('#bAday', k).innerHTML = `<div class="kart"><h3>${t('y_buMu')}</h3>
      <div class="video" style="cursor:default"><div class="kapak" style="background-image:url('${esc(v.resim)}')"></div>
        <div class="dolgu"><div class="b iki">${esc(v.baslik)}</div><div class="m">${goreli(v.yayin)} · ${esc(gizlilikAdi(v.gizlilik))}</div></div></div>
      <button class="btn ana tam" id="bUygula">${t('y_evetUygula')}</button><div id="bHata"></div></div>`;
    $('#bUygula', k).onclick = () => mesgul($('#bUygula', k), async () => {
      try {
        const r = await videoyaYaz(v.id, is.paket);
        is.asama = 'bitti'; is.videoId = v.id; is.gizlilik = r.durum; yIsKoy(is);
        const f = ay('fikirler') || []; // fikir defterinde varsa "yayında" yap
        f.forEach(x => { if (x.b && is.paket.baslik && x.b.toLowerCase() === is.paket.baslik.toLowerCase()) x.d = 'yayinda'; }); ayKoy('fikirler', f);
        yenidenCiz();
      } catch (e) { $('#bHata', k).innerHTML = hataKutusu(e); }
    });
  };
  const ara = async () => {
    try {
      const l = await sonYuklemelerim(10);
      adaylar = l;
      const yeni = l.filter(v => v.yayin.getTime() >= (is.baslangic || 0) - 10 * 60000);
      if (yeni.length) { aday(yeni[0]); return true; }
      if (deneme > 2) $('#bDurum', k).innerHTML = `<div class="kucuk">${t('y_bulunamadi')}</div>`;
    } catch (e) { $('#bDurum', k).innerHTML = hataKutusu(e); return true; }
    return false;
  };
  (async () => {
    while (canli() && deneme < 40) {
      deneme++;
      if (await ara()) return;
      await new Promise(z => setTimeout(z, 15000));
    }
  })();
  $('#bAra', k).onclick = () => mesgul($('#bAra', k), async () => { deneme = 3; $('#bDurum', k).classList.remove('gizli'); await ara(); });
  $('#bTekrar', k).onclick = () => { kopyala(is.paket.baslik, t('y_baslikKopyalandi')); if (N) N.youtubeyeGonder(is.video.uri, is.video.mime || 'video/*', is.paket.baslik); };
  $('#bGeri', k).onclick = () => { is.asama = 'hazir'; yIsKoy(is); yenidenCiz(); };
  $('#bListe', k).onclick = () => mesgul($('#bListe', k), async () => {
    try {
      const l = adaylar.length ? adaylar : await sonYuklemelerim(10);
      const s = altSayfa(`<h2 style="margin:0 0 8px">${t('y_listedenSec')}</h2>${l.map((v, i) => `<div class="video" data-sec="${i}"><div class="kapak" style="background-image:url('${esc(v.resim)}')"></div>
        <div class="dolgu"><div class="b iki">${esc(v.baslik)}</div><div class="m">${goreli(v.yayin)} · ${esc(gizlilikAdi(v.gizlilik))}</div></div></div>`).join('') || bosDurum('video', t('videoYok'))}`);
      $$('[data-sec]', s).forEach(b => b.onclick = ev => { ev.stopPropagation(); altKapat(); aday(l[+b.dataset.sec]); });
    } catch (e) { tost(hataMetni(e)); }
  });
}
function gizlilikAdi(g) { return g === 'private' ? '🔒 ' + t('gizli') : g === 'unlisted' ? '🔗 ' + t('listeDisi') : g === 'public' ? '🌍 ' + t('acikDurum') : (g || ''); }

function yukleBitti(k, is) {
  k.innerHTML = `<div class="kart ortala" style="padding:24px 16px"><div style="font-size:48px">✅</div>
      <h2 style="justify-content:center">${t('y_tamam')}</h2><p class="soluk">${t('y_uygulandi')}</p>
      <div class="kalin" style="margin:8px 0">${esc(is.paket.baslik)}</div>
      <button class="btn ana tam" data-disari="https://studio.youtube.com/video/${esc(is.videoId)}/edit">${IK.disari} ${t('y_studio')}</button></div>
    <div class="kucuk soluk">${t('y_sentetikNot')}</div>
    <button class="btn tam" id="tYeni" style="margin-top:12px">${IK.ekle} ${t('y_yeniIs')}</button>`;
  $('#tYeni', k).onclick = () => { yIsKoy(null); yenidenCiz(); };
}

/* YouTube'dan dönünce: bekleyen yükleme varsa ekranı aç */
window.uygulamaDondu = function () {
  const is = yIs();
  if (is && is.asama === 'youtube') {
    const s = simdiki();
    if (s.ad === 'yukle') yenidenCiz(); else git('yukle');
  }
};
