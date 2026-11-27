/* Kanal Koçu — Rakipler, trendler ve fikirler */
'use strict';

/* Rakiplerin son 30 günde kendi ortalamalarını aşan videoları */
async function patlayanlariBul(ttl = 60) {
  const r = ay('rakipler') || [];
  const hepsi = [];
  await Promise.all(r.map(async x => {
    try {
      const v = aykiriIsaretle(await sonVideolar(x.y, 20, ttl));
      v.forEach(y => { y.kanalAd = x.ad; });
      hepsi.push(...v.filter(y => y.saat < 24 * 30 && y.kat >= 1.8));
    } catch (e) {}
  }));
  hepsi.sort((a, b) => b.kat - a.kat);
  ayKoy('sonPatlayanlar', hepsi.slice(0, 10).map(v => ({ id: v.id, baslik: v.baslik, kat: v.kat })));
  return hepsi;
}

EKRAN.rakipler = {
  baslik: () => t('rakipler'),
  async ciz(k, _, canli) {
    if (!ay('anahtar')) { k.innerHTML = kurulumCagrisi(); return; }
    const sek = ay('rakipSekme') || 'kanallar';
    k.innerHTML = `
      <div class="kart"><div class="araKutu"><input class="giris" id="rGir" placeholder="${t('rakipOrnek')}"><button class="btn ana" id="rEkle">${IK.ekle}</button></div>
        <button class="btn kucuk cizgili" id="benzerBul" style="margin-top:10px">${IK.kelime} ${t('benzerKanalBul')}</button></div>
      <div class="cipler" id="rSekme"><button class="cip ${sek === 'kanallar' ? 'secili' : ''}" data-s="kanallar">${t('kanallar')}</button><button class="cip ${sek === 'patlayan' ? 'secili' : ''}" data-s="patlayan">🔥 ${t('patlayanlar')}</button></div>
      <div id="rIcerik"></div>`;
    const ekle = () => mesgul($('#rEkle', k), async () => {
      try {
        const kn = await kanalBul($('#rGir', k).value);
        if (kn.id === ay('kanal')) { tost(t('buSeninKanalin')); return; }
        if (!(ay('rakipler') || []).some(x => x.id === kn.id)) rakipDegistir(kn); else tost(t('zatenRakip'));
        $('#rGir', k).value = ''; sekmeCiz();
      } catch (e) { tost(hataMetni(e)); }
    });
    $('#rEkle', k).onclick = ekle;
    $('#rGir', k).onkeydown = e => { if (e.key === 'Enter') ekle(); };
    $('#benzerBul', k).onclick = () => benzerKanallar();
    $$('#rSekme .cip', k).forEach(b => b.onclick = () => { ayKoy('rakipSekme', b.dataset.s); $$('#rSekme .cip', k).forEach(x => x.classList.toggle('secili', x === b)); sekmeCiz(); });

    async function sekmeCiz() {
      const el = $('#rIcerik', k); const s = ay('rakipSekme') || 'kanallar';
      const r = ay('rakipler') || [];
      if (!r.length) { el.innerHTML = `<div class="kart">${bosDurum('rakip', t('rakipYok'), t('rakipYokA'))}</div>`; return; }
      el.innerHTML = iskelet(4, 70);
      try {
        if (s === 'kanallar') {
          const kl = await kanallarAl(r.map(x => x.id), 120); if (!canli()) return;
          kl.sort((a, b) => b.abone - a.abone);
          el.innerHTML = `<div class="kart">${kl.map(c => `<div class="kanalSatir" data-kanal="${esc(c.id)}"><div class="avatar" style="background-image:url('${esc(c.resim)}')"></div>
            <div class="dolgu"><div class="kalin tek">${esc(c.ad)}</div><div class="kucuk soluk">${kisaSayi(c.abone)} ${t('abone')} · ${tamSayi(c.video)} ${t('video')} · ${kisaSayi(c.izl / Math.max(1, c.video))} ${t('ortKisa')}</div></div>
            <button class="simgeBtn" data-sil="${esc(c.id)}">${IK.sil}</button></div>`).join('')}</div>
            <div class="kucuk soluk ortala">${t('rakipUyariBilgi')}</div>`;
          $$('[data-sil]', el).forEach(b => b.onclick = ev => { ev.stopPropagation(); const c = kl.find(x => x.id === b.dataset.sil); if (c && confirm(t('rakipSilSor', c.ad))) { rakipDegistir(c); sekmeCiz(); } });
        } else {
          const p = await patlayanlariBul(); if (!canli()) return;
          el.innerHTML = `<div class="bilgi kucuk">${t('patlayanA')}</div><div class="kart">${p.length ? p.slice(0, 40).map(v => videoSatir(v)).join('') : bosDurum('trend', t('patlayanYok'))}</div>`;
        }
      } catch (e) { if (canli()) el.innerHTML = hataKutusu(e); }
    }
    sekmeCiz();
  }
};

async function benzerKanallar() {
  const varsayilan = nisMetni() || '';
  const s = altSayfa(`<h2 style="margin:0 0 8px">${t('benzerKanalBul')}</h2><p class="kucuk soluk" style="margin-top:0">${t('benzerA')}</p>
    <div class="araKutu"><input class="giris" id="bGir" value="${esc(varsayilan)}" placeholder="${t('kelimeOrnek')}"><button class="btn ana" id="bBtn">${IK.kelime}</button></div><div id="bSonuc"></div>`);
  $('#bBtn', s).onclick = () => mesgul($('#bBtn', s), async () => {
    const q = $('#bGir', s).value.trim(); if (!q) return;
    try {
      // Bu konuda son 3 ayda çok izlenen videoların kanalları: gerçek rakipler
      const son = new Date(Date.now() - 90 * 864e5).toISOString();
      const a = await aramaYap(q, { siralama: 'viewCount', sonra: son, adet: 50, bolge: ay('bolge'), dil: ay('icerikDili') });
      const sayac = {}; a.videolar.forEach(v => { sayac[v.kanalId] = (sayac[v.kanalId] || 0) + v.izl; });
      const idler = Object.keys(sayac).filter(id => id !== ay('kanal')).sort((x, y) => sayac[y] - sayac[x]).slice(0, 20);
      const kl = await kanallarAl(idler, 720);
      const mevcut = new Set((ay('rakipler') || []).map(x => x.id));
      $('#bSonuc', s).innerHTML = kl.map(c => `<div class="kanalSatir"><div class="avatar" style="background-image:url('${esc(c.resim)}')"></div>
        <div class="dolgu"><div class="kalin tek">${esc(c.ad)}</div><div class="kucuk soluk">${kisaSayi(c.abone)} ${t('abone')} · ${kisaSayi(sayac[c.id])} ${t('izlenme')} / 90${t('gunKisa')}</div></div>
        <button class="btn kucuk ${mevcut.has(c.id) ? '' : 'ana'}" data-ekle="${esc(c.id)}">${mevcut.has(c.id) ? '✓' : IK.ekle}</button></div>`).join('') || bosDurum('rakip', t('veriYok'));
      $$('[data-ekle]', s).forEach(b => b.onclick = () => { const c = kl.find(x => x.id === b.dataset.ekle); if (!mevcut.has(c.id)) { rakipDegistir(c); mevcut.add(c.id); b.textContent = '✓'; b.classList.remove('ana'); } });
    } catch (e) { tost(hataMetni(e)); }
  });
}

/* ---------- Fikirler ve trendler ---------- */
const KATEGORILER = [['', 'tumu'], ['28', 'k_bilim'], ['27', 'k_egitim'], ['24', 'k_eglence'], ['20', 'k_oyun'], ['26', 'k_nasil'], ['23', 'k_komedi'], ['22', 'k_blog'], ['10', 'k_muzik'], ['17', 'k_spor'], ['25', 'k_haber']];

EKRAN.fikirler = {
  baslik: () => t('fikirler'),
  async ciz(k, _, canli) {
    if (!ay('anahtar')) { k.innerHTML = kurulumCagrisi(); return; }
    const sek = ay('fikirSekme') || 'ai';
    k.innerHTML = `<div class="cipler" id="fSekme">
        <button class="cip ${sek === 'ai' ? 'secili' : ''}" data-s="ai">✨ ${t('gununFikirleri')}</button>
        <button class="cip ${sek === 'trend' ? 'secili' : ''}" data-s="trend">📈 ${t('trendler')}</button>
        <button class="cip ${sek === 'aranan' ? 'secili' : ''}" data-s="aranan">🔎 ${t('arananlar')}</button>
        <button class="cip" data-git="defter">📒 ${t('fikirDefteri')} (${(ay('fikirler') || []).length})</button></div>
      <div id="fIcerik"></div>`;
    $$('#fSekme .cip[data-s]', k).forEach(b => b.onclick = () => { ayKoy('fikirSekme', b.dataset.s); $$('#fSekme .cip', k).forEach(x => x.classList.toggle('secili', x === b)); ciz2(); });

    async function ciz2() {
      const el = $('#fIcerik', k); const s = ay('fikirSekme') || 'ai';
      if (s === 'trend') return trendCiz(el, canli);
      if (s === 'aranan') return arananCiz(el, canli);
      return aiFikirCiz(el, canli);
    }
    ciz2();
  }
};

async function trendCiz(el, canli) {
  const bolge = ay('trendBolge') || 'US', kat = ay('trendKat') ?? '28', kisa = ay('trendKisa') !== false;
  el.innerHTML = `${bolgeCipleri(bolge, 'tBolge').replace('data-b="GLOBAL"', 'data-b="GLOBAL" style="display:none"')}
    <div class="cipler" id="tKat">${KATEGORILER.map(([id, ad]) => `<button class="cip ${id === kat ? 'secili' : ''}" data-k="${id}">${t(ad)}</button>`).join('')}</div>
    <div class="cipler"><button class="cip ${kisa ? 'secili' : ''}" id="tKisa">⚡ ${t('sadeceShorts')}</button></div>
    <div class="kart" id="tListe">${iskelet(5, 70)}</div>`;
  $$('#tBolge .cip', el).forEach(b => b.onclick = () => { ayKoy('trendBolge', b.dataset.b); trendCiz(el, canli); });
  $$('#tKat .cip', el).forEach(b => b.onclick = () => { ayKoy('trendKat', b.dataset.k); trendCiz(el, canli); });
  $('#tKisa', el).onclick = () => { ayKoy('trendKisa', !kisa); trendCiz(el, canli); };
  try {
    let v = await populerAl(bolge === 'GLOBAL' ? 'US' : bolge, kat);
    if (!canli()) return;
    if (kisa) v = v.filter(x => x.sure <= 180);
    v.sort((a, b) => b.vph - a.vph);
    $('#tListe', el).innerHTML = v.length ? `<div class="kucuk soluk">${t('trendA')}</div>` + v.map(x => videoSatir(x, { kat: false })).join('') : bosDurum('trend', t('trendYok'));
  } catch (e) { if (canli()) $('#tListe', el).innerHTML = hataKutusu(e); }
}

function nisTohumlari() {
  const n = (ay('nis') || '').split(',').map(x => x.trim()).filter(Boolean);
  return n.length ? n.slice(0, 6) : [];
}
async function arananCiz(el, canli) {
  const tohum = nisTohumlari();
  el.innerHTML = `<div class="kart"><label class="et" style="margin-top:0">${t('nisinNe')}</label>
    <div class="araKutu"><input class="giris" id="nGir" value="${esc(ay('nis') || '')}" placeholder="what if, scale comparison, space"><button class="btn ana" id="nKaydet">${t('kaydet')}</button></div>
    <div class="kucuk soluk" style="margin-top:6px">${t('nisA')}</div></div><div id="aListe"></div>`;
  $('#nKaydet', el).onclick = () => { ayKoy('nis', $('#nGir', el).value.trim()); arananCiz(el, canli); };
  if (!tohum.length) { $('#aListe', el).innerHTML = `<div class="kart">${bosDurum('kelime', t('nisGir'))}</div>`; return; }
  $('#aListe', el).innerHTML = iskelet(3, 120);
  const sonuc = await Promise.all(tohum.map(async q => [q, await oneriGenislet(q, { bolge: ay('bolge'), dil: ay('icerikDili') }, ['', 'new', '2026', 'vs', 'if', 'in', 'of', 'the']).catch(() => null)]));
  if (!canli()) return;
  $('#aListe', el).innerHTML = sonuc.map(([q, g]) => `<div class="kart"><h3>${esc(q)}</h3>${g && g.ilgili.length ? g.ilgili.slice(0, 15).map(x => `<span class="etiket" data-kelime="${esc(x.k)}">${esc(x.k)}</span>`).join('') : `<span class="soluk kucuk">${t('veriYok')}</span>`}</div>`).join('') +
    `<div class="kucuk soluk ortala">${t('arananA')}</div>`;
}

async function aiFikirCiz(el, canli) {
  const bugun = new Date().toISOString().slice(0, 10);
  const kayit = ay('gunlukFikir');
  const goster = (l) => {
    el.innerHTML = `<div class="kart"><div class="satir arala"><h2 style="margin:0">✨ ${t('gununFikirleri')}</h2><button class="btn kucuk" id="yeniFikir">${IK.yenile}</button></div>
      <div class="kucuk soluk">${t('gununFikirA')}</div>
      ${l.map((f, i) => `<div class="aiSatir"><div class="dolgu"><div class="kalin">${esc(f.baslik)}</div>
        ${f.neden ? `<div class="kucuk soluk" style="margin-top:3px">${esc(f.neden)}</div>` : ''}
        ${f.kelime ? `<div style="margin-top:6px"><span class="etiket" data-kelime="${esc(f.kelime)}">🔎 ${esc(f.kelime)}</span></div>` : ''}</div>
        <div style="display:flex;flex-direction:column;gap:6px"><button class="simgeBtn" data-d="${i}">${IK.defter}</button><button class="simgeBtn" data-sn="${i}">${IK.senaryo}</button></div></div>`).join('')}</div>`;
    $$('[data-d]', el).forEach(b => b.onclick = () => { const f = l[+b.dataset.d]; fikirEkle(f.baslik, f.neden || ''); });
    $$('[data-sn]', el).forEach(b => b.onclick = () => git('senaryo', l[+b.dataset.sn].baslik));
    $('#yeniFikir', el).onclick = () => uret(true);
  };
  async function uret(zorla) {
    if (!ay('aiAnahtar')) {
      el.innerHTML = `<div class="kart">${bosDurum('ai', t('aiGerekli'), t('aiGerekliA'), `<button class="btn ana" style="margin-top:12px" data-git="ayarlar">${t('aiAnahtarEkle')}</button>`)}</div>`;
      return;
    }
    if (!zorla && kayit && kayit.g === bugun && kayit.l && kayit.l.length) return goster(kayit.l);
    el.innerHTML = `<div class="kart satir"><span class="donen"></span><span class="soluk">${t('fikirUretiliyor')}</span></div>` + iskelet(4, 70);
    try {
      // Sinyaller: rakiplerde patlayanlar + bölgedeki trend + niş aramalar
      const [pat, trend] = await Promise.all([
        (ay('rakipler') || []).length ? patlayanlariBul(120).catch(() => []) : [],
        populerAl(ay('bolge') === 'GLOBAL' || ay('bolge') === 'TR' ? 'US' : (ay('bolge') || 'US'), ay('trendKat') ?? '28').catch(() => [])
      ]);
      const tohum = nisTohumlari();
      const aranan = tohum.length ? (await Promise.all(tohum.slice(0, 3).map(q => oneriler(q, { bolge: ay('bolge') }).catch(() => [])))).flat().slice(0, 25) : [];
      let benim = [];
      if (ay('kanal')) { try { const kn = await kanalim(180); benim = aykiriIsaretle(await sonVideolar(kn.y, 20, 120)); } catch (e) {} }
      const istem = t('aiFikirIstem',
        nisMetni(), ay('icerikDili'),
        benim.slice(0, 15).map(v => `- ${v.baslik} | ${kisaSayi(v.izl)} | ${v.kat.toFixed(1)}x`).join('\n') || '-',
        pat.slice(0, 12).map(v => `- ${v.baslik} | ${kisaSayi(v.izl)} | ${v.kat.toFixed(1)}x`).join('\n') || '-',
        trend.filter(v => v.sure <= 180).slice(0, 15).map(v => `- ${v.baslik} | ${kisaSayi(v.izl)}`).join('\n') || '-',
        aranan.join(', ') || '-');
      const r = await ai(istem, { json: true, sicaklik: 1 });
      const l = (r.fikirler || r.ideas || r || []).map(x => ({ baslik: x.baslik || x.title, neden: x.neden || x.why || '', kelime: x.kelime || x.keyword || '' })).filter(x => x.baslik);
      if (!canli()) return;
      ayKoy('gunlukFikir', { g: bugun, l });
      goster(l);
    } catch (e) { if (canli()) el.innerHTML = hataKutusu(e); }
  }
  uret(false);
}

/* ---------- Fikir defteri ---------- */
const DURUMLAR = ['yeni', 'cekiliyor', 'yayinda'];
EKRAN.defter = {
  baslik: () => t('fikirDefteri'),
  async ciz(k) {
    const f = ay('fikirler') || [];
    const filtre = ay('defterFiltre') || 'hepsi';
    k.innerHTML = `<div class="kart"><div class="araKutu"><input class="giris" id="dGir" placeholder="${t('fikirYaz')}"><button class="btn ana" id="dEkle">${IK.ekle}</button></div></div>
      <div class="cipler" id="dFiltre">${['hepsi', ...DURUMLAR].map(d => `<button class="cip ${d === filtre ? 'secili' : ''}" data-f="${d}">${t('ds_' + d)} (${d === 'hepsi' ? f.length : f.filter(x => x.d === d).length})</button>`).join('')}</div>
      <div class="kart" id="dListe"></div>`;
    const liste = f.map((x, i) => ({ ...x, i })).filter(x => filtre === 'hepsi' || x.d === filtre);
    $('#dListe', k).innerHTML = liste.length ? liste.map(x => `<div class="madde" style="align-items:flex-start"><div class="dolgu">
        <div class="kalin">${esc(x.b)}</div>${x.n ? `<div class="kucuk soluk aiCikti">${esc(x.n)}</div>` : ''}
        <div class="satir sar" style="gap:6px;margin-top:8px">
          <button class="cip" data-durum="${x.i}">${t('ds_' + x.d)} ▸</button>
          <button class="cip" data-sn="${x.i}">📝 ${t('senaryo')}</button>
          <button class="cip" data-seo="${x.i}">🔧 SEO</button>
          <button class="cip" data-kopya="${esc(x.b)}">📋</button>
          <button class="cip" data-sil="${x.i}">🗑</button></div></div></div>`).join('') : bosDurum('defter', t('defterBos'), t('defterBosA'));
    const ekle = () => { const v = $('#dGir', k).value.trim(); if (v) { fikirEkle(v, ''); yenidenCiz(); } };
    $('#dEkle', k).onclick = ekle; $('#dGir', k).onkeydown = e => { if (e.key === 'Enter') ekle(); };
    $$('#dFiltre .cip', k).forEach(b => b.onclick = () => { ayKoy('defterFiltre', b.dataset.f); yenidenCiz(); });
    $$('[data-durum]', k).forEach(b => b.onclick = () => { const l = ay('fikirler'); const x = l[+b.dataset.durum]; x.d = DURUMLAR[(DURUMLAR.indexOf(x.d) + 1) % 3]; ayKoy('fikirler', l); yenidenCiz(); });
    $$('[data-sil]', k).forEach(b => b.onclick = () => { const l = ay('fikirler'); l.splice(+b.dataset.sil, 1); ayKoy('fikirler', l); yenidenCiz(); });
    $$('[data-sn]', k).forEach(b => b.onclick = () => git('senaryo', (ay('fikirler')[+b.dataset.sn] || {}).b));
    $$('[data-seo]', k).forEach(b => b.onclick = () => git('seo', (ay('fikirler')[+b.dataset.seo] || {}).b));
  }
};
