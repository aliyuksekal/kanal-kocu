/* Kanal Koçu — Panel (kendi kanalım), kanal ayrıntısı, video analizi */
'use strict';

function tarihStr(d) { return d.toISOString().slice(0, 10); }
function gunOnce(n) { const d = new Date(); d.setDate(d.getDate() - n); return d; }
function ulkeAdi(kod) { try { return new Intl.DisplayNames([dilKodu()], { type: 'region' }).of(kod) || kod; } catch (e) { return kod; } }
const AB_ULKELERI = ['AT', 'BE', 'BG', 'HR', 'CY', 'CZ', 'DK', 'EE', 'FI', 'FR', 'DE', 'GR', 'HU', 'IE', 'IT', 'LV', 'LT', 'LU', 'MT', 'NL', 'PL', 'PT', 'RO', 'SK', 'SI', 'ES', 'SE', 'GB', 'NO', 'CH', 'IS'];

function kurulumCagrisi() {
  return `<div class="kart" style="text-align:center;padding:26px 16px">
    <div class="buyukSimge" style="width:64px;height:64px;border-radius:20px;margin:0 auto 12px;display:grid;place-items:center;background:linear-gradient(135deg,var(--vurgu),var(--vurgu2));color:#fff">${IK.kilit}</div>
    <h2 style="justify-content:center">${t('kurulumGerekli')}</h2><p class="soluk">${t('kurulumGerekliA')}</p>
    <button class="btn ana tam" data-git="kurulum">${t('kurulumuBaslat')}</button></div>`;
}

EKRAN.panel = {
  baslik: () => t('app'),
  async ciz(k, _, canli) {
    if (!hazir()) { k.innerHTML = kurulumCagrisi(); return; }
    if (!ay('kanal')) {
      k.innerHTML = `<div class="kart">${bosDurum('panel', t('kanalSec'), t('kanalSecA'))}
        <div class="araKutu"><input class="giris" id="kanalGir" placeholder="${t('kanalGirOrnek')}"><button class="btn ana" id="kanalBul">${t('bul')}</button></div></div>`;
      $('#kanalBul', k).onclick = () => mesgul($('#kanalBul', k), async () => {
        try { const kn = await kanalBul($('#kanalGir', k).value); kanalimYap(kn); yenidenCiz(); } catch (e) { tost(hataMetni(e)); }
      });
      return;
    }
    k.innerHTML = iskelet(1, 150) + iskelet(4, 90);
    const kn = await kanalim(20); if (!canli()) return;
    if (!kn) { ayKoy('kanal', ''); yenidenCiz(); return; }
    anlikEkle(kn);
    const vids = aykiriIsaretle(await sonVideolar(kn.y, 30, 15)); if (!canli()) return;
    const an = anliklar();
    const fark = gun => { const hedef = tarihStr(gunOnce(gun)); const e = an.find(x => x.g >= hedef); return e && e.g < tarihStr(new Date()) ? e : null; };
    const f7 = fark(7);
    const deg = (simdi, once) => once == null ? '' : `<span class="degisim ${simdi - once >= 0 ? 'art' : 'azal'}">${simdi - once >= 0 ? '+' : ''}${kisaSayi(simdi - once)} · 7${t('gunKisa')}</span>`;
    const sonVideo = vids[0];
    const med = medyan(vids.filter(v => v.saat > 72).map(v => v.izl));

    k.innerHTML = `
      <div class="kart"><div class="satir" data-kanal="${esc(kn.id)}">
        <div class="avatar buyuk" style="background-image:url('${esc(kn.resim)}')"></div>
        <div class="dolgu"><div class="kalin tek" style="font-size:18px">${esc(kn.ad)}</div><div class="soluk kucuk">${esc(kn.ozelAd)}</div></div></div>
        <div class="izgara" style="margin-top:12px">
          <div class="istat"><div class="d">${kisaSayi(kn.abone)}</div><div class="e">${t('abone')}</div>${f7 ? deg(kn.abone, f7.a) : ''}</div>
          <div class="istat"><div class="d">${kisaSayi(kn.izl)}</div><div class="e">${t('toplamIzlenme')}</div>${f7 ? deg(kn.izl, f7.i) : ''}</div>
          <div class="istat"><div class="d">${tamSayi(kn.video)}</div><div class="e">${t('video')}</div></div>
          <div class="istat"><div class="d">${kisaSayi(med)}</div><div class="e">${t('ortalamaIzlenme')}</div></div>
        </div></div>
      ${yIs() && yIs().asama !== 'bitti' ? `<div class="bilgi" data-git="yukle" style="cursor:pointer">⏳ ${t('y_bekleyenIs')}</div>` : ''}
      <button class="btn ana tam" data-git="yukle" style="margin:4px 0 2px">${IK.ekle} ${t('yukle')}</button>
      <div id="bugun"></div>
      <div id="ypp"></div>
      <div id="analiz"></div>
      <div id="buyume"></div>
      <div class="bolumBas"><h2>${t('sonVideolar')}</h2><span class="kucuk soluk">${t('katAciklama')}</span></div>
      <div class="kart">${vids.length ? vids.slice(0, 15).map(v => videoSatir(v, { kanal: false })).join('') : bosDurum('video', t('videoYok'))}</div>`;

    // Günün planı
    const plan = [];
    const saat = enIyiSaatHesapla();
    if (saat) plan.push(`${IK.saat}<div class="dolgu">${t('bugunSaat', saatMetin(saat.oneri))}<div class="kucuk soluk">${saat.kaynak}</div></div>`);
    if (sonVideo) {
      const durum = sonVideo.kat >= 1.5 ? t('sonVideoIyi', sonVideo.kat.toFixed(1)) : sonVideo.kat < 0.7 ? t('sonVideoZayif') : t('sonVideoNormal');
      plan.push(`${IK.trend}<div class="dolgu">${durum}<div class="kucuk soluk tek">${esc(sonVideo.baslik)}</div></div>`);
    }
    const sonYukleme = sonVideo ? sonVideo.saat / 24 : 99;
    if (sonYukleme > 1.5) plan.push(`${IK.video}<div class="dolgu">${t('yuklemeHatirlat', Math.floor(sonYukleme))}</div>`);
    const pat = ay('sonPatlayanlar') || [];
    if (pat.length) plan.push(`${IK.fikir}<div class="dolgu">${t('rakipPatlayan', pat.length)}<div class="kucuk soluk tek">${esc(pat[0].baslik)}</div></div>`);
    if (!(ay('rakipler') || []).length) plan.push(`${IK.rakip}<div class="dolgu">${t('rakipEkleOneri')}</div>`);
    $('#bugun', k).innerHTML = `<div class="kart"><h2>${IK.hedef.replace('<svg', '<svg style="width:20px;height:20px;color:var(--vurgu)"')} ${t('bugunPlan')}</h2>
      ${plan.map(p => `<div class="madde" style="align-items:flex-start">${p.replace('<svg', '<svg style="width:20px;height:20px;flex:none;color:var(--vurgu)"')}</div>`).join('')}</div>`;

    // Büyüme
    if (an.length >= 2) {
      const son = an.slice(-60);
      const hedef = ay('hedefAbone') || 1000;
      const ht = hedefTahmini(an, hedef);
      $('#buyume', k).innerHTML = `<div class="kart"><h2>${t('buyume')}</h2>
        <div class="kucuk soluk">${t('aboneGrafik')}</div>
        ${cizgiGrafik(son.map(x => x.a), { etiketler: [[0, son[0].g.slice(5)], [son.length - 1, son[son.length - 1].g.slice(5)]] })}
        <hr class="ince"><div class="satir arala"><div><div class="kalin">${t('hedef')}: ${tamSayi(hedef)} ${t('abone')}</div>
        <div class="kucuk soluk">${!ht ? t('tahminVeriAz') : ht.gun === 0 ? t('hedefTamam') : ht.gun === Infinity ? t('tahminDurgun') : t('tahminGun', ht.gun, ht.hiz.toFixed(1))}</div></div>
        <button class="btn kucuk" id="hedefBtn">${t('degistir')}</button></div></div>`;
      $('#hedefBtn', k).onclick = () => {
        const v = prompt(t('hedefSor'), hedef);
        if (v && +v > 0) { ayKoy('hedefAbone', Math.round(+v)); yenidenCiz(); }
      };
    } else {
      $('#buyume', k).innerHTML = `<div class="kart"><h2>${t('buyume')}</h2><div class="kucuk soluk">${t('buyumeBekle')}</div></div>`;
    }

    // YPP ve Analytics
    yppCiz($('#ypp', k), kn, null, null);
    if (ay('googleBagli')) analitikCiz($('#analiz', k), kn, canli);
    else $('#analiz', k).innerHTML = `<div class="kart"><h2>${IK.kilit.replace('<svg', '<svg style="width:20px;height:20px"')} ${t('derinAnaliz')}</h2>
      <p class="soluk" style="margin:0 0 12px">${t('derinAnalizA')}</p><button class="btn ana tam" data-git="googleBagla">${t('googleBagla')}</button></div>`;
  }
};

function kanalimYap(kn) {
  ayKoy('kanal', kn.id); ayKoy('kanalAd', kn.ad);
  if (N) N.bekciPlanla();
}

function yppCiz(el, kn, shorts90, saat365) {
  const y = yppDurumu(kn.abone, shorts90, saat365);
  const sat = (et, oran, deger, kilitli) => `<div style="margin:9px 0"><div class="satir arala kucuk"><span>${et}</span><span class="soluk">${kilitli ? t('googleGerekli') : deger}</span></div>
    <div class="cubuk" style="margin-top:5px"><i style="width:${kilitli ? 0 : oran}%"></i></div></div>`;
  el.innerHTML = `<div class="kart"><h2>${IK.para.replace('<svg', '<svg style="width:20px;height:20px;color:var(--yesil)"')} ${t('yppBaslik')}</h2>
    <div class="kucuk soluk">${t('yppA')}</div>
    <h3 style="margin-top:12px">${t('yppTam')}</h3>
    ${sat(t('abone'), y.tam.abone, tamSayi(kn.abone) + ' / 1.000')}
    ${sat(t('shorts90'), y.tam.shorts || 0, shorts90 != null ? kisaSayi(shorts90) + ' / 10M' : '', shorts90 == null)}
    <div class="kucuk soluk ortala">${t('veya')}</div>
    ${sat(t('saat365'), y.tam.saat || 0, saat365 != null ? tamSayi(saat365) + ' / 4.000' : '', saat365 == null)}
    <h3 style="margin-top:14px">${t('yppAlt')}</h3>
    ${sat(t('abone'), y.alt.abone, tamSayi(kn.abone) + ' / 500')}
    ${sat(t('shorts90'), y.alt.shorts || 0, shorts90 != null ? kisaSayi(shorts90) + ' / 3M' : '', shorts90 == null)}
    <div class="kucuk soluk" style="margin-top:6px">${t('yppNot')}</div></div>`;
}

async function analitikCiz(el, kn, canli) {
  el.innerHTML = iskelet(2, 120);
  const bitis = tarihStr(gunOnce(1)), bas = tarihStr(gunOnce(28)), oBas = tarihStr(gunOnce(56)), oBit = tarihStr(gunOnce(29));
  const M = 'views,estimatedMinutesWatched,averageViewDuration,averageViewPercentage,subscribersGained,subscribersLost,likes,shares';
  let top, onceki, gunluk, ulke, trafik, tur90, tur365;
  try {
    [top, onceki, gunluk, ulke, trafik] = await Promise.all([
      analitik({ startDate: bas, endDate: bitis, metrics: M }),
      analitik({ startDate: oBas, endDate: oBit, metrics: M }),
      analitik({ startDate: bas, endDate: bitis, metrics: 'views,subscribersGained', dimensions: 'day', sort: 'day' }),
      analitik({ startDate: tarihStr(gunOnce(90)), endDate: bitis, metrics: 'views,estimatedMinutesWatched', dimensions: 'country', sort: '-views', maxResults: 25 }),
      analitik({ startDate: bas, endDate: bitis, metrics: 'views', dimensions: 'insightTrafficSourceType', sort: '-views' })
    ]);
    [tur90, tur365] = await Promise.all([
      analitik({ startDate: tarihStr(gunOnce(90)), endDate: bitis, metrics: 'views', dimensions: 'creatorContentType' }).catch(() => null),
      analitik({ startDate: tarihStr(gunOnce(365)), endDate: bitis, metrics: 'estimatedMinutesWatched', dimensions: 'creatorContentType' }).catch(() => null)
    ]);
  } catch (e) {
    if (!canli()) return;
    if (e.kod === 'yetki') {
      el.innerHTML = `<div class="kart"><h2>${t('derinAnaliz')}</h2><p class="soluk">${t('yetkiYenile')}</p><button class="btn ana tam" id="yetkiBtn">${t('googleBagla')}</button></div>`;
      $('#yetkiBtn', el).onclick = () => mesgul($('#yetkiBtn', el), async () => { try { await jetonAl(true); yenidenCiz(); } catch (e2) { tost(hataMetni(e2)); } });
    } else el.innerHTML = hataKutusu(e);
    return;
  }
  if (!canli()) return;
  const T = satirlar(top)[0] || {}, O = satirlar(onceki)[0] || {};
  const kar = (a, b, ters) => { if (!b) return ''; const d = (a - b) / b; return `<span class="degisim ${(d >= 0) !== !!ters ? 'art' : 'azal'}">${d >= 0 ? '▲' : '▼'} ${Math.abs(d * 100).toFixed(0)}%</span>`; };
  const net = (T.subscribersGained || 0) - (T.subscribersLost || 0), netO = (O.subscribersGained || 0) - (O.subscribersLost || 0);
  const gl = satirlar(gunluk);
  const ul = satirlar(ulke); const ulTop = ul.reduce((s, r) => s + r.views, 0) || 1;
  ayKoy('ulkeDagilimi', ul.map(r => ({ ulke: r.country, pay: r.views / ulTop })));
  const abd = ul.filter(r => r.country === 'US').reduce((s, r) => s + r.views, 0) / ulTop;
  const avr = ul.filter(r => AB_ULKELERI.includes(r.country)).reduce((s, r) => s + r.views, 0) / ulTop;
  const tr = satirlar(trafik); const trTop = tr.reduce((s, r) => s + r.views, 0) || 1;
  const turSatir = tur90 ? satirlar(tur90) : [];
  const shorts90 = tur90 ? (turSatir.find(r => r.creatorContentType === 'SHORTS') || {}).views || 0 : null;
  const saat365 = tur365 ? Math.round(((satirlar(tur365).find(r => r.creatorContentType === 'VIDEO_ON_DEMAND') || {}).estimatedMinutesWatched || 0) / 60) : null;
  yppCiz($('#ypp'), kn, shorts90, saat365);

  el.innerHTML = `<div class="kart"><h2>${t('son28')}</h2>
    <div class="izgara">
      <div class="istat"><div class="d">${kisaSayi(T.views)}</div><div class="e">${t('izlenme')}</div>${kar(T.views, O.views)}</div>
      <div class="istat"><div class="d">${kisaSayi((T.estimatedMinutesWatched || 0) / 60)}</div><div class="e">${t('izlemeSaati')}</div>${kar(T.estimatedMinutesWatched, O.estimatedMinutesWatched)}</div>
      <div class="istat"><div class="d">${net >= 0 ? '+' : ''}${kisaSayi(net)}</div><div class="e">${t('netAbone')}</div>${kar(net, netO)}</div>
      <div class="istat"><div class="d">${sureMetin(T.averageViewDuration)}</div><div class="e">${t('ortIzleme')} · ${(T.averageViewPercentage || 0).toFixed(0)}%</div>${kar(T.averageViewPercentage, O.averageViewPercentage)}</div>
    </div>
    ${gl.length ? `<div style="margin-top:12px" class="kucuk soluk">${t('gunlukIzlenme')}</div>${cizgiGrafik(gl.map(r => r.views), { etiketler: [[0, gl[0].day.slice(5)], [gl.length - 1, gl[gl.length - 1].day.slice(5)]] })}` : ''}
    </div>
    <div class="kart"><h2>${t('ulkeler')} <span class="kucuk soluk" style="font-weight:500">90 ${t('gun')}</span></h2>
      <div class="satir" style="gap:8px;margin-bottom:6px"><span class="rozet ${abd >= .3 ? 'yesil' : 'sari'}">🇺🇸 ${yuzde(abd)}</span><span class="rozet ${avr >= .3 ? 'yesil' : 'sari'}">🇪🇺 ${t('avrupa')} ${yuzde(avr)}</span></div>
      ${ul.slice(0, 10).map(r => cubukSatir(ulkeAdi(r.country), r.views / ul[0].views, yuzde(r.views / ulTop, 1))).join('') || `<div class="soluk kucuk">${t('veriYok')}</div>`}
      ${abd + avr < 0.4 && ul.length ? `<div class="bilgi kucuk">${t('batiTavsiye')}</div>` : ''}
    </div>
    <div class="kart"><h2>${t('trafik')}</h2>
      ${tr.slice(0, 8).map(r => cubukSatir(tsAdi(r.insightTrafficSourceType), r.views / tr[0].views, yuzde(r.views / trTop, 1))).join('') || `<div class="soluk kucuk">${t('veriYok')}</div>`}
    </div>`;
}
function tsAdi(k) { const a = t('ts_' + k); return a === 'ts_' + k ? k.toLowerCase().replace(/_/g, ' ') : a; }

/* En iyi saat: analytics ülke dağılımı varsa ona, yoksa seçili hedef bölgelere göre */
function enIyiSaatHesapla() {
  const ud = ay('ulkeDagilimi');
  if (ud && ud.length && ay('saatKaynak') === 'izleyici') { const r = enIyiSaat(ud); if (r) { r.kaynak = t('saatKaynakAnaliz'); return r; } }
  const b = ay('bolgeler') || ['US'];
  const r = enIyiSaat(b.filter(x => x !== 'GLOBAL').map(u => ({ ulke: u, pay: u === 'US' ? 2 : 1 })));
  if (r) r.kaynak = t('saatKaynakBolge', b.join(', '));
  return r;
}

/* ---------- Kanal ayrıntısı (rakip ya da herhangi bir kanal) ---------- */
EKRAN.kanal = {
  baslik: () => t('kanal'),
  async ciz(k, id, canli) {
    k.innerHTML = iskelet(1, 140) + iskelet(5, 80);
    const kn = (await kanallarAl([id], 60))[0]; if (!canli()) return;
    if (!kn) { k.innerHTML = bosDurum('rakip', t('h_bulunamadi')); return; }
    const vids = aykiriIsaretle(await sonVideolar(kn.y, 50, 30)); if (!canli()) return;
    const rakipMi = (ay('rakipler') || []).some(r => r.id === kn.id);
    const benim = ay('kanal') === kn.id;
    const son30 = vids.filter(v => v.saat < 720);
    const med = medyan(vids.filter(v => v.saat > 72).map(v => v.izl));
    const kisaOran = vids.length ? vids.filter(v => v.kisa).length / vids.length : 0;
    // Paylaşım alışkanlığı (Türkiye saatiyle)
    const saatler = new Array(24).fill(0); const gunler = new Array(7).fill(0);
    vids.forEach(v => { const d = new Date(v.yayin.toLocaleString('en-US', { timeZone: 'Europe/Istanbul' })); saatler[d.getHours()]++; gunler[(d.getDay() + 6) % 7]++; });
    const enSaat = saatler.indexOf(Math.max(...saatler));
    const etiketler = etiketTopla('', vids, []).filter(x => x.e).slice(0, 30);
    const gunAd = i => new Date(2024, 0, 1 + i).toLocaleDateString(dilKodu(), { weekday: 'short' });
    let sekme = 'yeni';
    k.innerHTML = `
      <div class="kart"><div class="satir"><div class="avatar buyuk" style="background-image:url('${esc(kn.resim)}')"></div>
        <div class="dolgu"><div class="kalin" style="font-size:18px">${esc(kn.ad)}</div><div class="kucuk soluk">${esc(kn.ozelAd)} ${kn.ulke ? '· ' + esc(ulkeAdi(kn.ulke)) : ''}</div></div></div>
        <div class="izgara" style="margin-top:12px">
          <div class="istat"><div class="d">${kn.aboneGizli ? '—' : kisaSayi(kn.abone)}</div><div class="e">${t('abone')}</div></div>
          <div class="istat"><div class="d">${kisaSayi(kn.izl)}</div><div class="e">${t('toplamIzlenme')}</div></div>
          <div class="istat"><div class="d">${kisaSayi(med)}</div><div class="e">${t('ortalamaIzlenme')}</div></div>
          <div class="istat"><div class="d">${son30.length}</div><div class="e">${t('son30Video')}</div></div>
        </div>
        <div class="satir sar" style="gap:8px;margin-top:12px">
          ${benim ? '' : `<button class="btn kucuk ${rakipMi ? '' : 'ana'}" id="rakipBtn">${rakipMi ? t('rakiptenCikar') : t('rakipEkle')}</button>`}
          <button class="btn kucuk" data-disari="https://www.youtube.com/channel/${esc(kn.id)}">${IK.disari} YouTube</button>
          ${benim ? '' : `<button class="btn kucuk" id="kiyasBtn">${t('kiyasla')}</button>`}
        </div></div>
      <div class="kart"><h3>${t('paylasimAliskanligi')}</h3>
        <div class="kucuk soluk">${t('enCokSaat', saatMetin(enSaat))} · Shorts ${yuzde(kisaOran)}</div>
        <div class="cubukGrafik" style="height:70px">${saatler.map((s, i) => `<div class="${i === enSaat ? 'vurgu' : ''}" style="height:${s / Math.max(1, ...saatler) * 100}%"></div>`).join('')}</div>
        <div class="saatEt">${saatler.map((_, i) => `<span>${i % 6 === 0 ? i : ''}</span>`).join('')}</div>
        <div class="satir sar" style="gap:6px;margin-top:10px">${gunler.map((g, i) => `<span class="rozet">${gunAd(i)} ${g}</span>`).join('')}</div>
      </div>
      ${etiketler.length ? `<div class="kart"><div class="satir arala"><h3 style="margin:0">${t('enCokEtiket')}</h3><button class="btn kucuk" data-kopya="${esc(etiketler.map(x => x.e).join(', '))}">${IK.kopya}</button></div>
        <div style="margin-top:8px">${etiketler.map(x => `<span class="etiket" data-kelime="${esc(x.e)}">${esc(x.e)}</span>`).join('')}</div></div>` : ''}
      <div class="cipler" id="vSekme"><button class="cip secili" data-s="yeni">${t('enYeni')}</button><button class="cip" data-s="patlayan">🔥 ${t('patlayanlar')}</button><button class="cip" data-s="populer">${t('enCokIzlenen')}</button></div>
      <div class="kart" id="vListe"></div>`;
    const listele = () => {
      let l = [...vids];
      if (sekme === 'patlayan') l = l.filter(v => v.kat >= 1.5).sort((a, b) => b.kat - a.kat);
      if (sekme === 'populer') l.sort((a, b) => b.izl - a.izl);
      $('#vListe', k).innerHTML = l.length ? l.slice(0, 30).map(v => videoSatir(v, { kanal: false })).join('') : bosDurum('video', t('buradaVideoYok'));
    };
    listele();
    $$('#vSekme .cip', k).forEach(b => b.onclick = () => { sekme = b.dataset.s; $$('#vSekme .cip', k).forEach(x => x.classList.toggle('secili', x === b)); listele(); });
    const rb = $('#rakipBtn', k);
    if (rb) rb.onclick = () => { rakipDegistir(kn); yenidenCiz(); };
    const kb = $('#kiyasBtn', k);
    if (kb) kb.onclick = () => mesgul(kb, async () => {
      const ben = await kanalim(); if (!ben) { tost(t('kanalSec')); return; }
      const bv = aykiriIsaretle(await sonVideolar(ben.y, 30, 30));
      const bmed = medyan(bv.filter(v => v.saat > 72).map(v => v.izl)), b30 = bv.filter(v => v.saat < 720).length;
      const s = (ad, a, b) => `<tr><td class="soluk">${ad}</td><td class="kalin" style="text-align:right">${a}</td><td class="kalin" style="text-align:right">${b}</td></tr>`;
      altSayfa(`<h2 style="margin:0 0 10px">${t('kiyasla')}</h2><table style="width:100%;border-collapse:collapse;font-size:14px;line-height:2.1">
        <tr><td></td><td style="text-align:right" class="kucuk">${esc(ben.ad)}</td><td style="text-align:right" class="kucuk">${esc(kn.ad)}</td></tr>
        ${s(t('abone'), kisaSayi(ben.abone), kisaSayi(kn.abone))}${s(t('toplamIzlenme'), kisaSayi(ben.izl), kisaSayi(kn.izl))}
        ${s(t('ortalamaIzlenme'), kisaSayi(bmed), kisaSayi(med))}${s(t('son30Video'), b30, son30.length)}
        ${s(t('izlenmeAbone'), (bmed / Math.max(1, ben.abone)).toFixed(2), (med / Math.max(1, kn.abone)).toFixed(2))}
        ${s(t('etkilesim'), yuzde(medyan(bv.map(v => v.etkilesim)), 1), yuzde(medyan(vids.map(v => v.etkilesim)), 1))}</table>
        <div class="bilgi kucuk">${son30.length > b30 ? t('kiyasSiklik') : t('kiyasIyi')}</div>`);
    });
  }
};

function rakipDegistir(kn) {
  let r = ay('rakipler') || [];
  if (r.some(x => x.id === kn.id)) { r = r.filter(x => x.id !== kn.id); tost(t('rakiptenCikarildi')); }
  else { r.push({ id: kn.id, ad: kn.ad, y: kn.y, resim: kn.resim }); tost(t('rakibeEklendi')); }
  ayKoy('rakipler', r);
  if (N) N.bekciPlanla();
}

/* ---------- Video analizi ---------- */
EKRAN.videoAnaliz = {
  baslik: () => t('videoAnaliz'),
  async ciz(k) {
    k.innerHTML = `<div class="kart"><h2>${t('videoAnaliz')}</h2><p class="soluk kucuk" style="margin-top:0">${t('videoAnalizA')}</p>
      <div class="araKutu"><input class="giris" id="vGir" placeholder="https://youtube.com/shorts/…"><button class="btn ana" id="vBtn">${t('analizEt')}</button></div></div>
      <div class="bilgi kucuk">${t('paylasIpucu')}</div>`;
    const ac = () => { const id = videoIdBul($('#vGir', k).value); if (!id) { tost(t('gecersizLink')); return; } git('video', id); };
    $('#vBtn', k).onclick = ac;
    $('#vGir', k).onkeydown = e => { if (e.key === 'Enter') ac(); };
  }
};

EKRAN.video = {
  baslik: () => t('videoAnaliz'),
  async ciz(k, id, canli) {
    k.innerHTML = iskelet(1, 200) + iskelet(3, 90);
    const v = (await videolarAl([id], 10))[0]; if (!canli()) return;
    if (!v) { k.innerHTML = bosDurum('video', t('h_bulunamadi')); return; }
    const kn = (await kanallarAl([v.kanalId], 360))[0];
    let kat = null;
    try {
      const kv = aykiriIsaretle([...(await sonVideolar(kn.y, 30, 60)).filter(x => x.id !== v.id), v]);
      kat = v.kat;
      v.kanalMed = medyan(kv.filter(x => x.kisa === v.kisa && x.saat > 72 && x.id !== v.id).map(x => x.izl));
    } catch (e) { /* yalnızca karşılaştırma eksik kalır */ }
    if (!canli()) return;
    const kelime = (v.etiketler[0] || '').toLowerCase();
    const seo = seoPuani({ kelime, baslik: v.baslik, aciklama: v.aciklama, etiketler: v.etiketler, kisa: v.kisa });
    const hashler = (v.aciklama.match(/#[\p{L}\d_]+/gu) || []);
    k.innerHTML = `
      <div class="kart" style="padding:0;overflow:hidden">
        <div style="aspect-ratio:16/9;background:#000 url('${esc(v.resim)}') center/${v.kisa ? 'contain' : 'cover'} no-repeat"></div>
        <div style="padding:14px"><div class="kalin" style="font-size:16.5px">${esc(v.baslik)}</div>
          <div class="kucuk soluk" style="margin-top:4px" data-kanal="${esc(v.kanalId)}">${esc(v.kanalAd)} · ${kn ? kisaSayi(kn.abone) + ' ' + t('abone') + ' · ' : ''}${goreli(v.yayin)}</div>
          <div class="satir sar" style="gap:8px;margin-top:10px">${rozetKat(kat)}<span class="rozet">${v.kisa ? 'Shorts' : sureMetin(v.sure)}</span>${v.dil ? `<span class="rozet">${esc(v.dil)}</span>` : ''}</div></div></div>
      <div class="izgara">
        <div class="istat"><div class="d">${kisaSayi(v.izl)}</div><div class="e">${t('izlenme')}</div></div>
        <div class="istat"><div class="d">${kisaSayi(v.vph)}</div><div class="e">${t('saatlikIzlenme')}</div></div>
        <div class="istat"><div class="d">${yuzde(v.etkilesim, 1)}</div><div class="e">${t('etkilesim')}</div></div>
        <div class="istat"><div class="d">${kisaSayi(v.beg)} · ${kisaSayi(v.yor)}</div><div class="e">${t('begeniYorum')}</div></div>
      </div>
      ${kat != null ? `<div class="bilgi kucuk">${kat >= 1.5 ? t('katYuksek', kat.toFixed(1), kisaSayi(v.kanalMed || 0)) : kat < 0.7 ? t('katDusuk', kisaSayi(v.kanalMed || 0)) : t('katNormal', kisaSayi(v.kanalMed || 0))}</div>` : ''}
      <div class="kart"><div class="satir">${halka(seo.puan, 'SEO')}<div class="dolgu"><div class="kalin">${t('seoPuani')}: ${puanEtiketi(seo.puan)}</div><div class="kucuk soluk">${t('seoVideoA')}</div></div></div>
        <div style="margin-top:8px">${seo.maddeler.map(m => `<div class="madde"><div class="i ${m.ok ? 'ok' : 'no'}">${m.ok ? '✓' : '!'}</div><div class="dolgu kucuk">${esc(m.metin)}${!m.ok && m.ipucu ? `<div class="soluk">${esc(m.ipucu)}</div>` : ''}</div></div>`).join('')}</div></div>
      <div class="kart"><div class="satir arala"><h3 style="margin:0">${t('etiketler')} (${v.etiketler.length})</h3>${v.etiketler.length ? `<button class="btn kucuk" data-kopya="${esc(v.etiketler.join(', '))}">${IK.kopya} ${t('hepsiniKopyala')}</button>` : ''}</div>
        <div style="margin-top:8px">${v.etiketler.length ? v.etiketler.map(e => `<span class="etiket" data-kelime="${esc(e)}">${esc(e)}</span>`).join('') : `<span class="soluk kucuk">${t('etiketYok')}</span>`}</div>
        ${hashler.length ? `<div class="kucuk soluk" style="margin-top:10px">Hashtag: ${hashler.map(esc).join(' ')}</div>` : ''}</div>
      <div class="kart"><div class="satir arala"><h3 style="margin:0">${t('aciklama')}</h3><button class="btn kucuk" data-kopya="${esc(v.aciklama)}">${IK.kopya}</button></div>
        <div class="kucuk aiCikti" style="margin-top:8px;max-height:220px;overflow:auto">${esc(v.aciklama) || '<span class="soluk">—</span>'}</div></div>
      <div class="satir sar" style="gap:8px">
        <button class="btn ana" data-disari="https://www.youtube.com/watch?v=${esc(v.id)}">${IK.disari} ${t('youtubeAc')}</button>
        <button class="btn" id="benzerBtn">${IK.ai} ${t('benzerFikir')}</button>
        <button class="btn" id="defterBtn">${IK.defter} ${t('deftereEkle')}</button>
        <button class="btn" data-git="yorumlar" data-param="${esc(v.id)}">${IK.yorum} ${t('yorumlar')}</button>
        <button class="btn" data-disari="https://i.ytimg.com/vi/${esc(v.id)}/maxresdefault.jpg">${IK.resim} ${t('kapakAc')}</button>
      </div>`;
    $('#defterBtn', k).onclick = () => fikirEkle(v.baslik, 'https://youtu.be/' + v.id);
    $('#benzerBtn', k).onclick = () => mesgul($('#benzerBtn', k), async () => {
      try {
        const r = await ai(t('aiBenzerIstem', v.baslik, kisaSayi(v.izl), ay('icerikDili'), nisMetni()), { json: true });
        aiListeGoster(t('benzerFikir'), (r.fikirler || r.ideas || r).map(x => typeof x === 'string' ? x : (x.baslik || x.title) + (x.neden || x.why ? '\n— ' + (x.neden || x.why) : '')), true);
      } catch (e) { tost(hataMetni(e)); if (e.kod === 'aiYok') git('ayarlar'); }
    });
  }
};

/* Yapay zekâ çıktısını kopyalanabilir liste olarak gösterir */
function aiListeGoster(baslik, liste, defter) {
  altSayfa(`<h2 style="margin:0 0 6px">${IK.ai.replace('<svg', '<svg style="width:20px;height:20px;color:var(--vurgu)"')} ${esc(baslik)}</h2>
    ${liste.map((x, i) => `<div class="aiSatir"><div class="dolgu aiCikti">${esc(x)}</div>
      <div style="display:flex;flex-direction:column;gap:6px"><button class="simgeBtn" data-kopya="${esc(String(x).split('\n')[0])}">${IK.kopya}</button>
      ${defter ? `<button class="simgeBtn" data-defter="${i}">${IK.defter}</button>` : ''}</div></div>`).join('')}`,
    s => $$('[data-defter]', s).forEach(b => b.onclick = () => fikirEkle(String(liste[+b.dataset.defter]).split('\n')[0], '')));
}
function nisMetni() { return ay('nis') || ay('kanalAd') || ''; }
function fikirEkle(baslik, not) {
  const f = ay('fikirler') || [];
  if (f.some(x => x.b === baslik)) { tost(t('zatenDefterde')); return; }
  f.unshift({ b: baslik, n: not || '', z: Date.now(), d: 'yeni' });
  ayKoy('fikirler', f.slice(0, 300)); tost(t('deftereEklendi'));
}

/* Paylaş menüsünden gelen video/kanal bağlantısı */
window.paylasimGeldi = function () {
  if (!N) return;
  const p = N.paylasilan(); if (!p) return;
  if (p.startsWith('ac:')) {
    const h = p.slice(3);
    if (h.startsWith('video:')) git('video', h.slice(6)); else if (h === 'panel') sekmeAc('panel');
    return;
  }
  const id = videoIdBul(p);
  if (id) git('video', id);
  else if (/youtube\.com\/(@|channel\/)/.test(p)) kanalBul(p).then(kn => git('kanal', kn.id)).catch(e => tost(hataMetni(e)));
};
