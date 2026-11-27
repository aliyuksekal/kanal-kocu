/* Kanal Koçu — Anahtar kelime araştırması */
'use strict';

const BOLGE_LISTE = ['US', 'GB', 'DE', 'FR', 'ES', 'IT', 'CA', 'AU', 'IN', 'TR', 'GLOBAL'];
function bolgeAdi(b) { return b === 'GLOBAL' ? '🌍 ' + t('global') : bayrak(b) + ' ' + ulkeAdi(b); }
function bayrak(kod) { return kod.length === 2 ? String.fromCodePoint(...[...kod.toUpperCase()].map(c => 127397 + c.charCodeAt(0))) : ''; }
function bolgeCipleri(secili, id) {
  return `<div class="cipler" id="${id}">${BOLGE_LISTE.map(b => `<button class="cip ${b === secili ? 'secili' : ''}" data-b="${b}">${bolgeAdi(b)}</button>`).join('')}</div>`;
}
function kelimeGecmisi(kw) {
  const g = (ay('kelimeGecmisi') || []).filter(x => x !== kw); g.unshift(kw); ayKoy('kelimeGecmisi', g.slice(0, 20));
}

EKRAN.kelime = {
  baslik: () => t('kelimeArastirma'),
  async ciz(k) {
    if (!ay('anahtar')) { k.innerHTML = kurulumCagrisi(); return; }
    const kayitli = ay('kayitliKelimeler') || [], gecmis = ay('kelimeGecmisi') || [];
    k.innerHTML = `
      <div class="kart"><div class="araKutu"><input class="giris" id="kGir" placeholder="${t('kelimeOrnek')}" autocomplete="off" enterkeyhint="search"><button class="btn ana" id="kBtn">${IK.kelime}</button></div>
        ${bolgeCipleri(ay('bolge'), 'kBolge')}
        <div id="kOneri" class="cipler"></div></div>
      <div class="bilgi kucuk">${t('kelimeBilgi')}</div>
      ${kayitli.length ? `<div class="bolumBas"><h2>${IK.yildizDolu.replace('<svg', '<svg style="width:18px;height:18px;color:var(--sari)"')} ${t('kayitliKelimeler')}</h2></div>
        <div class="kart">${kayitli.map(x => `<div class="madde" data-kelime="${esc(x.k)}" style="cursor:pointer"><div class="dolgu"><div class="kalin">${esc(x.k)}</div><div class="kucuk soluk">${t('talep')} ${x.talep} · ${t('rekabet')} ${x.rekabet} · ${bayrak(x.b || 'US')}</div></div><span class="rozet" style="color:${puanRengi(x.p)}">${x.p}</span></div>`).join('')}</div>` : ''}
      ${gecmis.length ? `<div class="bolumBas"><h2>${t('sonAramalar')}</h2><button class="btn kucuk" id="gTemizle">${t('temizle')}</button></div>
        <div class="kart"><div>${gecmis.map(x => `<span class="etiket" data-kelime="${esc(x)}">${esc(x)}</span>`).join('')}</div></div>` : ''}
      ${!kayitli.length && !gecmis.length ? `<div class="kart">${bosDurum('kelime', t('kelimeBos'), t('kelimeBosA'))}</div>` : ''}`;
    const gir = $('#kGir', k);
    const ara = () => { const q = gir.value.trim(); if (q) git('kelimeAnaliz', q); };
    $('#kBtn', k).onclick = ara;
    gir.onkeydown = e => { if (e.key === 'Enter') ara(); };
    $$('#kBolge .cip', k).forEach(b => b.onclick = () => { ayKoy('bolge', b.dataset.b); $$('#kBolge .cip', k).forEach(x => x.classList.toggle('secili', x === b)); });
    const gt = $('#gTemizle', k); if (gt) gt.onclick = () => { ayKoy('kelimeGecmisi', []); yenidenCiz(); };
    let zam;
    gir.oninput = () => {
      clearTimeout(zam);
      zam = setTimeout(async () => {
        const q = gir.value.trim(); if (q.length < 2) { $('#kOneri', k).innerHTML = ''; return; }
        try {
          const l = await oneriler(q, { bolge: ay('bolge') });
          if (gir.value.trim() === q) $('#kOneri', k).innerHTML = l.slice(0, 10).map(s => `<button class="cip" data-kelime="${esc(s)}">${esc(s)}</button>`).join('');
        } catch (e) {}
      }, 250);
    };
  }
};

EKRAN.kelimeAnaliz = {
  baslik: kw => kw,
  async ciz(k, kw, canli) {
    const bolge = ay('bolge') || 'US';
    const dil = ay('icerikDili') || 'en';
    k.innerHTML = `<div class="kart satir"><span class="donen"></span><span class="soluk">${t('analizEdiliyor')}</span></div>` + iskelet(4, 80);
    kelimeGecmisi(kw);
    const [genis, arama] = await Promise.all([
      oneriGenislet(kw, { bolge, dil }).catch(() => null),
      aramaYap(kw, { bolge, dil: bolge === 'GLOBAL' ? undefined : dil, adet: 25 })
    ]);
    if (!canli()) return;
    const kIdler = [...new Set(arama.videolar.map(v => v.kanalId))];
    const kanallar = await kanallarAl(kIdler, 720).catch(() => []);
    const kMap = Object.fromEntries(kanallar.map(c => [c.id, c]));
    arama.videolar.forEach(v => { v.kanalAbone = (kMap[v.kanalId] || {}).abone; });
    const kp = kelimePuani(kw, arama, genis);
    let benimAbone = null;
    if (ay('kanal')) { try { benimAbone = (await kanalim(180)).abone; } catch (e) {} }
    if (!canli()) return;
    const sans = sansim(benimAbone, kp);
    const kayitli = (ay('kayitliKelimeler') || []).some(x => x.k === kw);
    const ilgili = genis ? genis.ilgili : [];
    const sorular = ilgili.filter(x => /^(how|what|why|when|where|which|who|can|is|are|does|do|will|ne |nasıl|neden|niçin|kim|hangi)/i.test(x.k));
    const etiketler = etiketTopla(kw, arama.videolar, ilgili);
    const ic = [];
    if (kp.kucukKanalBasari) ic.push(t('icKucukKanal', kp.kucukKanalBasari));
    ic.push(t('icTamEslesme', Math.round(kp.tamEslesme * 100)));
    if (kp.yeniGuclu) ic.push(t('icYeni', kp.yeniGuclu));
    ic.push(t('icMedyan', kisaSayi(kp.izlMed), kisaSayi(kp.aboneMed)));
    const kisaOran = arama.videolar.filter(v => v.kisa).length / Math.max(1, arama.videolar.length);
    ic.push(kisaOran > 0.4 ? t('icShortsCok', Math.round(kisaOran * 100)) : t('icShortsAz', Math.round(kisaOran * 100)));

    k.innerHTML = `
      <div class="kart"><div class="satir">${halka(kp.genel, t('genel'))}
        <div class="dolgu"><div class="kalin" style="font-size:17px">${esc(kw)}</div><div class="kucuk soluk">${bolgeAdi(bolge)}</div>
        <div class="rozet" style="margin-top:6px;color:${puanRengi(kp.genel)}">${puanEtiketi(kp.genel)}</div></div>
        <button class="simgeBtn" id="yildiz" style="color:${kayitli ? 'var(--sari)' : 'inherit'}">${kayitli ? IK.yildizDolu : IK.yildiz}</button></div>
        <div style="margin-top:14px">
          <div class="satir arala kucuk"><span>${t('talep')}</span><b>${kp.talep}</b></div><div class="cubuk" style="margin:5px 0 10px"><i style="width:${kp.talep}%;background:var(--yesil)"></i></div>
          <div class="satir arala kucuk"><span>${t('rekabet')}</span><b>${kp.rekabet}</b></div><div class="cubuk" style="margin:5px 0 4px"><i style="width:${kp.rekabet}%;background:var(--kirmizi)"></i></div>
        </div>
        <div class="izgara" style="margin-top:12px">
          <div class="istat"><div class="d">~${kisaSayi(kp.tahmin)}</div><div class="e">${t('tahminiArama')}</div></div>
          <div class="istat"><div class="d">${kisaSayi(arama.toplam)}</div><div class="e">${t('toplamSonuc')}</div></div>
          ${sans != null ? `<div class="istat"><div class="d" style="color:${puanRengi(sans)}">${sans}</div><div class="e">${t('sansin')}</div></div>` : ''}
          <div class="istat"><div class="d">${kisaSayi(kp.vpdMed)}</div><div class="e">${t('gunlukIzlenmeMed')}</div></div>
        </div></div>
      <div class="kart"><h3>${IK.ai.replace('<svg', '<svg style="width:18px;height:18px;color:var(--vurgu)"')} ${t('icgoruler')}</h3>${ic.map(x => `<div class="madde kucuk">• ${esc(x)}</div>`).join('')}</div>
      <div class="satir sar" style="gap:8px">
        <button class="btn ana" data-git="seo" data-param="${esc(kw)}">${IK.seo} ${t('seoKullan')}</button>
        <button class="btn" id="baslikAi">${IK.ai} ${t('baslikUret')}</button>
        <button class="btn" id="defterBtn">${IK.defter}</button>
      </div>
      <div class="cipler" id="kSekme" style="margin-top:12px">
        <button class="cip secili" data-s="ilgili">${t('ilgiliKelimeler')} (${ilgili.length})</button>
        <button class="cip" data-s="videolar">${t('enIyiVideolar')}</button>
        <button class="cip" data-s="etiket">${t('etiketler')}</button>
        <button class="cip" data-s="soru">${t('sorular')} (${sorular.length})</button></div>
      <div class="kart" id="kIcerik"></div>
      <div class="kucuk soluk ortala">${t('kotaBilgi', tamSayi(10000 - kotaKullanilan()))}</div>`;

    const sekmeCiz = s => {
      const el = $('#kIcerik', k);
      const satir = l => { const en = Math.max(1, ...l.map(x => x.p)); return l.map(x => `<div class="madde" data-kelime="${esc(x.k)}" style="cursor:pointer;align-items:center"><div class="dolgu tek">${esc(x.k)}</div><div style="width:70px" class="cubuk"><i style="width:${x.p / en * 100}%"></i></div></div>`).join(''); };
      if (s === 'ilgili') el.innerHTML = ilgili.length ? `<div class="kucuk soluk" style="margin-bottom:4px">${t('ilgiliA')}</div>` + satir(ilgili) : bosDurum('kelime', t('veriYok'));
      if (s === 'soru') el.innerHTML = sorular.length ? `<div class="kucuk soluk" style="margin-bottom:4px">${t('sorularA')}</div>` + satir(sorular) : bosDurum('kelime', t('veriYok'));
      if (s === 'videolar') el.innerHTML = arama.videolar.length ? aykiriIsaretle(arama.videolar).map(v => videoSatir(v, { kat: false })).join('') : bosDurum('video', t('veriYok'));
      if (s === 'etiket') {
        const sec = new Set(etiketSigdir(etiketler.slice(0, 40).map(x => x.e)));
        const yaz = () => {
          const l = etiketler.slice(0, 40).map(x => x.e).filter(e => sec.has(e));
          el.innerHTML = `<div class="satir arala"><span class="kucuk soluk">${t('etiketSec', l.join(',').length)}</span><button class="btn kucuk ana" id="eKopya">${IK.kopya} ${t('kopyala')}</button></div>
            <div style="margin-top:8px">${etiketler.slice(0, 40).map(x => `<span class="etiket ${sec.has(x.e) ? 'secili' : ''}" data-e="${esc(x.e)}">${esc(x.e)}</span>`).join('')}</div>`;
          $$('[data-e]', el).forEach(b => b.onclick = () => { const e = b.dataset.e; sec.has(e) ? sec.delete(e) : sec.add(e); yaz(); });
          $('#eKopya', el).onclick = () => kopyala(l.join(', '));
        };
        yaz();
      }
    };
    sekmeCiz('ilgili');
    $$('#kSekme .cip', k).forEach(b => b.onclick = () => { $$('#kSekme .cip', k).forEach(x => x.classList.toggle('secili', x === b)); sekmeCiz(b.dataset.s); });
    $('#yildiz', k).onclick = () => {
      let l = ay('kayitliKelimeler') || [];
      if (l.some(x => x.k === kw)) l = l.filter(x => x.k !== kw);
      else l.unshift({ k: kw, p: kp.genel, talep: kp.talep, rekabet: kp.rekabet, b: bolge, z: Date.now() });
      ayKoy('kayitliKelimeler', l.slice(0, 200)); yenidenCiz();
    };
    $('#defterBtn', k).onclick = () => fikirEkle(kw, t('kelimePuaniNot', kp.genel));
    $('#baslikAi', k).onclick = () => mesgul($('#baslikAi', k), async () => {
      try {
        const ornek = arama.videolar.slice(0, 8).map(v => '- ' + v.baslik + ' (' + kisaSayi(v.izl) + ')').join('\n');
        const r = await ai(t('aiBaslikIstem', kw, dil, ornek, nisMetni()), { json: true });
        aiListeGoster(t('baslikUret'), (r.basliklar || r.titles || r).map(x => typeof x === 'string' ? x : x.baslik || x.title), true);
      } catch (e) { tost(hataMetni(e)); }
    });
  }
};
