/* Kanal Koçu — Araçlar: SEO stüdyosu, kapak testi, yorumlar, en iyi saat, denetim, AI koç, senaryo */
'use strict';

EKRAN.araclar = {
  baslik: () => t('araclar'),
  async ciz(k) {
    const A = [
      ['yukle', 'ekle', '#ff4f7b', 'yukle', 'yukleK'],
      ['videoAnaliz', 'video', '#ef4444', 'videoAnaliz', 'videoAnalizK'],
      ['seo', 'seo', '#8b5cf6', 'seoStudyo', 'seoStudyoK'],
      ['kapak', 'resim', '#f97316', 'kapakTesti', 'kapakTestiK'],
      ['senaryo', 'senaryo', '#06b6d4', 'senaryo', 'senaryoK'],
      ['yorumlar', 'yorum', '#22c55e', 'yorumlar', 'yorumlarK'],
      ['saat', 'saat', '#3b82f6', 'enIyiSaat', 'enIyiSaatK'],
      ['denetim', 'denetim', '#eab308', 'kanalDenetimi', 'kanalDenetimiK'],
      ['koc', 'koc', '#ec4899', 'aiKoc', 'aiKocK'],
      ['defter', 'defter', '#14b8a6', 'fikirDefteri', 'fikirDefteriK'],
      ['ayarlar', 'ayar', '#64748b', 'ayarlar', 'ayarlarK']
    ];
    k.innerHTML = `<div class="menuIzgara" style="margin-top:8px">${A.map(([g, s, r, b, a]) => `<button class="menuKutu" data-git="${g}"><div class="s" style="background:${r}">${IK[s]}</div><b>${t(b)}</b><span>${t(a)}</span></button>`).join('')}</div>
      <div class="kart" style="margin-top:14px"><div class="satir arala"><span class="kucuk soluk">${t('kotaBugun')}</span><b class="kucuk">${tamSayi(kotaKullanilan())} / 10.000</b></div>
      <div class="cubuk" style="margin-top:6px"><i style="width:${Math.min(100, kotaKullanilan() / 100)}%"></i></div></div>`;
  }
};

/* ---------- SEO Stüdyosu ---------- */
EKRAN.seo = {
  baslik: () => t('seoStudyo'),
  async ciz(k, param) {
    const tas = Object.assign({ kelime: '', baslik: '', aciklama: '', etiketler: '', kisa: true }, ay('seoTaslak') || {});
    if (param) {
      const kelimeMi = param.split(/\s+/).length <= 5 && param.length <= 45;
      if (kelimeMi) { tas.kelime = param; if (!tas.baslik) tas.baslik = ''; } else { tas.baslik = param; }
    }
    k.innerHTML = `
      <div class="kart"><div class="satir">${halka(0, 'SEO')}<div class="dolgu"><div class="kalin" id="sEt">—</div><div class="kucuk soluk">${t('seoA')}</div></div></div></div>
      <div class="cipler"><button class="cip ${tas.kisa ? 'secili' : ''}" data-tur="1">⚡ Shorts</button><button class="cip ${tas.kisa ? '' : 'secili'}" data-tur="0">🎬 ${t('uzunVideo')}</button></div>
      <div class="kart">
        <label class="et" style="margin-top:0">${t('hedefKelime')}</label>
        <div class="araKutu"><input class="giris" id="sKelime" value="${esc(tas.kelime)}" placeholder="${t('kelimeOrnek')}"><button class="btn" id="sKAnaliz">${IK.kelime}</button></div>
        <label class="et">${t('baslik')} <span id="sBUz" class="soluk"></span></label>
        <input class="giris" id="sBaslik" value="${esc(tas.baslik)}" maxlength="100">
        <div class="satir sar" style="gap:6px;margin-top:8px"><button class="btn kucuk" id="aiBaslik">${IK.ai} ${t('baslikUret')}</button></div>
        <label class="et">${t('aciklama')}</label>
        <textarea class="giris" id="sAciklama" rows="6" maxlength="5000">${esc(tas.aciklama)}</textarea>
        <div class="satir sar" style="gap:6px;margin-top:8px"><button class="btn kucuk" id="aiAciklama">${IK.ai} ${t('aciklamaYaz')}</button></div>
        <label class="et">${t('etiketler')} <span id="sEUz" class="soluk"></span></label>
        <textarea class="giris" id="sEtiket" rows="3" placeholder="${t('etiketOrnek')}">${esc(tas.etiketler)}</textarea>
        <div class="satir sar" style="gap:6px;margin-top:8px"><button class="btn kucuk" id="etiketUret">${IK.kelime} ${t('etiketUretUcretsiz')}</button><button class="btn kucuk" id="aiEtiket">${IK.ai} ${t('etiketUret')}</button></div>
      </div>
      <div class="kart" id="sMaddeler"></div>
      <div class="satir sar" style="gap:8px">
        <button class="btn ana" id="hepsiKopya">${IK.kopya} ${t('hepsiniKopyala')}</button>
        <button class="btn" id="ceviriBtn">${IK.ceviri} ${t('ceviriler')}</button>
        <button class="btn" id="temizleBtn">${IK.sil}</button></div>
      <div class="bilgi kucuk" style="margin-top:12px">${t('ceviriA')}</div>`;
    const al = () => ({ kelime: $('#sKelime', k).value.trim(), baslik: $('#sBaslik', k).value, aciklama: $('#sAciklama', k).value, etiketler: $('#sEtiket', k).value, kisa: tas.kisa });
    const etiketDizi = s => s.split(/[,\n]/).map(x => x.trim()).filter(Boolean);
    const guncelle = () => {
      const d = al(); ayKoy('seoTaslak', d);
      const p = seoPuani({ kelime: d.kelime, baslik: d.baslik, aciklama: d.aciklama, etiketler: etiketDizi(d.etiketler), kisa: d.kisa });
      const h = $('.halka', k); h.style.setProperty('--p', p.puan); h.style.setProperty('--renk', puanRengi(p.puan)); $('.halka b', k).textContent = p.puan;
      $('#sEt', k).textContent = puanEtiketi(p.puan);
      $('#sBUz', k).textContent = `(${p.baslikUzunluk}/100)`; $('#sEUz', k).textContent = `(${p.etiketUzunluk}/500)`;
      $('#sMaddeler', k).innerHTML = p.maddeler.map(m => `<div class="madde"><div class="i ${m.ok ? 'ok' : 'no'}">${m.ok ? '✓' : '!'}</div><div class="dolgu kucuk">${esc(m.metin)}${!m.ok && m.ipucu ? `<div class="soluk">${esc(m.ipucu)}</div>` : ''}</div></div>`).join('');
    };
    ['#sKelime', '#sBaslik', '#sAciklama', '#sEtiket'].forEach(s => $(s, k).oninput = guncelle);
    $$('[data-tur]', k).forEach(b => b.onclick = () => { tas.kisa = b.dataset.tur === '1'; $$('[data-tur]', k).forEach(x => x.classList.toggle('secili', x === b)); guncelle(); });
    guncelle();
    $('#sKAnaliz', k).onclick = () => { const q = $('#sKelime', k).value.trim(); if (q) git('kelimeAnaliz', q); };
    const kelimeGerek = () => { const q = $('#sKelime', k).value.trim(); if (!q) { tost(t('onceKelime')); $('#sKelime', k).focus(); } return q; };
    $('#etiketUret', k).onclick = () => { const q = kelimeGerek(); if (!q) return; mesgul($('#etiketUret', k), async () => {
      try {
        const [a, g] = await Promise.all([aramaYap(q, { bolge: ay('bolge'), dil: ay('icerikDili'), adet: 15 }), oneriGenislet(q, { bolge: ay('bolge') }).catch(() => null)]);
        const l = etiketSigdir(etiketTopla(q, a.videolar, g ? g.ilgili : []).slice(0, 40).map(x => x.e));
        $('#sEtiket', k).value = l.join(', '); guncelle(); tost(t('etiketlerHazir', l.length));
      } catch (e) { tost(hataMetni(e)); }
    }); };
    const aiCagir = (btn, fn) => mesgul(btn, async () => { try { await fn(); } catch (e) { tost(hataMetni(e)); if (e.kod === 'aiYok') git('ayarlar'); } });
    const tur = () => tas.kisa ? 'YouTube Shorts' : 'long-form YouTube video';
    $('#aiBaslik', k).onclick = () => aiCagir($('#aiBaslik', k), async () => {
      const d = al();
      const r = await ai(t('aiBaslikIstem2', d.kelime || d.baslik, ay('icerikDili'), tur(), d.baslik, nisMetni()), { json: true });
      const l = (r.basliklar || r.titles || r).map(x => typeof x === 'string' ? x : x.baslik || x.title);
      altSayfa(`<h2 style="margin:0 0 6px">${t('baslikUret')}</h2><div class="kucuk soluk">${t('dokunSec')}</div>${l.map((x, i) => `<div class="aiSatir" data-sec="${i}" style="cursor:pointer"><div class="dolgu">${esc(x)}</div><span class="rozet">${[...x].length}</span></div>`).join('')}`,
        s => $$('[data-sec]', s).forEach(b => b.onclick = () => { $('#sBaslik', k).value = l[+b.dataset.sec]; guncelle(); altKapat(); }));
    });
    $('#aiAciklama', k).onclick = () => aiCagir($('#aiAciklama', k), async () => {
      const d = al();
      const m = await ai(t('aiAciklamaIstem', d.baslik, d.kelime, ay('icerikDili'), tur(), nisMetni(), d.aciklama), { sicaklik: 0.7 });
      $('#sAciklama', k).value = m.trim(); guncelle();
    });
    $('#aiEtiket', k).onclick = () => aiCagir($('#aiEtiket', k), async () => {
      const d = al();
      const r = await ai(t('aiEtiketIstem', d.baslik, d.kelime, ay('icerikDili')), { json: true, sicaklik: 0.5 });
      const l = etiketSigdir((r.etiketler || r.tags || r).map(String));
      $('#sEtiket', k).value = l.join(', '); guncelle();
    });
    $('#hepsiKopya', k).onclick = () => { const d = al(); kopyala(`${d.baslik}\n\n${d.aciklama}\n\n${etiketDizi(d.etiketler).join(', ')}`); };
    $('#temizleBtn', k).onclick = () => { if (confirm(t('temizleSor'))) { ayKoy('seoTaslak', null); git('seo'); Y.yigin.splice(-2, 1); } };
    $('#ceviriBtn', k).onclick = () => {
      const d = al(); if (!d.baslik) { tost(t('onceBaslik')); return; }
      const DILLER = [['de', 'Deutsch'], ['fr', 'Français'], ['es', 'Español'], ['pt', 'Português'], ['it', 'Italiano'], ['nl', 'Nederlands'], ['pl', 'Polski'], ['tr', 'Türkçe'], ['ru', 'Русский'], ['ja', '日本語'], ['ko', '한국어'], ['hi', 'हिन्दी'], ['ar', 'العربية'], ['id', 'Bahasa Indonesia'], ['en', 'English']];
      const sec = new Set(ay('ceviriDilleri') || ['de', 'fr', 'es', 'pt', 'it']);
      const s = altSayfa(`<h2 style="margin:0 0 6px">${t('ceviriler')}</h2><div class="kucuk soluk">${t('ceviriSec')}</div>
        <div style="margin:8px 0">${DILLER.map(([c, ad]) => `<span class="etiket ${sec.has(c) ? 'secili' : ''}" data-c="${c}">${ad}</span>`).join('')}</div>
        <button class="btn ana tam" id="cevir">${IK.ai} ${t('cevir')}</button><div id="cSonuc"></div>`);
      $$('[data-c]', s).forEach(b => b.onclick = () => { sec.has(b.dataset.c) ? sec.delete(b.dataset.c) : sec.add(b.dataset.c); b.classList.toggle('secili'); ayKoy('ceviriDilleri', [...sec]); });
      $('#cevir', s).onclick = () => aiCagir($('#cevir', s), async () => {
        const r = await ai(t('aiCeviriIstem', [...sec].join(', '), d.baslik, d.aciklama), { json: true, sicaklik: 0.3 });
        const l = r.ceviriler || r.translations || r;
        $('#cSonuc', s).innerHTML = (Array.isArray(l) ? l : Object.entries(l).map(([dil, v]) => ({ dil, ...v }))).map(x => {
          const b = x.baslik || x.title || '', a = x.aciklama || x.description || '';
          return `<div class="aiSatir"><div class="dolgu"><span class="rozet">${esc(x.dil || x.lang || x.language)}</span><div class="kalin" style="margin-top:6px">${esc(b)}</div><div class="kucuk soluk aiCikti" style="max-height:90px;overflow:hidden">${esc(a)}</div></div>
            <div style="display:flex;flex-direction:column;gap:6px"><button class="simgeBtn" data-kopya="${esc(b)}">T</button><button class="simgeBtn" data-kopya="${esc(a)}">${IK.kopya}</button></div></div>`;
        }).join('') + `<div class="bilgi kucuk">${t('ceviriNereye')}</div>`;
      });
    };
  }
};

/* ---------- Kapak (küçük resim) testi ---------- */
EKRAN.kapak = {
  baslik: () => t('kapakTesti'),
  async ciz(k, _, canli) {
    let resim = '', mod = ay('kapakMod') || 'shorts', acik = false, digerleri = [];
    let kn = null; try { kn = ay('kanal') ? await kanalim(360) : null; } catch (e) {}
    k.innerHTML = `
      <div class="kart"><label class="btn ana tam" style="cursor:pointer">${IK.resim} ${t('kapakSec')}<input type="file" accept="image/*" id="kDosya" style="display:none"></label>
        <label class="et">${t('baslik')}</label><input class="giris" id="kBaslik" value="${esc((ay('seoTaslak') || {}).baslik || '')}" placeholder="${t('baslik')}">
        <label class="et">${t('rakipKapaklari')}</label>
        <div class="araKutu"><input class="giris" id="kKelime" value="${esc((ay('seoTaslak') || {}).kelime || '')}" placeholder="${t('kelimeOrnek')}"><button class="btn" id="kYukle">${IK.yenile}</button></div>
        <div class="kucuk soluk" style="margin-top:6px">${t('rakipKapakA')}</div></div>
      <div class="cipler"><button class="cip ${mod === 'shorts' ? 'secili' : ''}" data-m="shorts">Shorts</button><button class="cip ${mod === 'ana' ? 'secili' : ''}" data-m="ana">${t('anaSayfa')}</button><button class="cip" id="kTema">🌓 ${t('tema')}</button></div>
      <div id="kOnizleme"></div><div id="kAnaliz"></div>`;
    const ciz2 = () => {
      const b = $('#kBaslik', k).value || t('ornekBaslik');
      const av = kn ? kn.resim : '';
      const ben = { baslik: b, resim, kanal: kn ? kn.ad : t('kanalin'), izl: '—', ben: true };
      const l = digerleri.length ? digerleri.slice(0, 7).map(v => ({ baslik: v.baslik, resim: v.resim, kanal: v.kanalAd, izl: kisaSayi(v.izl), sure: v.kisa ? '' : sureMetin(v.sure), av: '' })) :
        Array.from({ length: 5 }, (_, i) => ({ baslik: t('ornekRakip') + ' ' + (i + 1), resim: '', kanal: '…', izl: '' }));
      const hepsi = [l[0], ben, ...l.slice(1)].filter(Boolean);
      const el = $('#kOnizleme', k);
      if (mod === 'shorts') {
        el.innerHTML = `<div class="akis ${acik ? 'acik' : ''}"><div class="kalin" style="margin-bottom:8px">Shorts</div><div class="rafShorts">${hepsi.slice(0, 6).map(v => `<div class="s ${v.ben ? 'ben' : ''}" style="background-image:url('${esc(v.resim)}')"><b>${esc(v.baslik)}</b></div>`).join('')}</div></div>`;
      } else {
        el.innerHTML = `<div class="akis ${acik ? 'acik' : ''}">${hepsi.slice(0, 5).map(v => `<div class="akisVideo"><div class="k" style="background-image:url('${esc(v.resim)}');${v.ben ? 'outline:3px solid var(--vurgu)' : ''}">${v.sure ? `<span>${v.sure}</span>` : ''}</div>
          <div class="alt"><div class="av" style="background-image:url('${esc(v.ben ? av : v.av || '')}')"></div><div><b>${esc(v.baslik)}</b><small>${esc(v.kanal)} · ${esc(v.izl)} ${t('izlenme')}</small></div></div></div>`).join('')}</div>`;
      }
    };
    const analizEt = () => {
      if (!resim) { $('#kAnaliz', k).innerHTML = ''; return; }
      const img = new Image();
      img.onload = () => {
        const c = document.createElement('canvas'); const W = 64, H = Math.round(64 * img.height / img.width) || 36;
        c.width = W; c.height = H; const x = c.getContext('2d'); x.drawImage(img, 0, 0, W, H);
        const d = x.getImageData(0, 0, W, H).data; let top = 0, kare = 0, doy = 0; const n = d.length / 4;
        for (let i = 0; i < d.length; i += 4) {
          const r = d[i], g = d[i + 1], b = d[i + 2]; const l = 0.2126 * r + 0.7152 * g + 0.0722 * b;
          top += l; kare += l * l; const mx = Math.max(r, g, b), mn = Math.min(r, g, b); doy += mx ? (mx - mn) / mx : 0;
        }
        const ort = top / n, sapma = Math.sqrt(kare / n - ort * ort), canl = doy / n;
        const m = [];
        m.push([ort > 55 && ort < 210, ort <= 55 ? t('kpKaranlik') : ort >= 210 ? t('kpAcik') : t('kpParlaklikIyi')]);
        m.push([sapma > 50, sapma > 50 ? t('kpKontrastIyi') : t('kpKontrastDusuk')]);
        m.push([canl > 0.35, canl > 0.35 ? t('kpRenkIyi') : t('kpRenkSoluk')]);
        const dikey = img.height > img.width;
        m.push([mod === 'shorts' ? dikey : !dikey, mod === 'shorts' ? (dikey ? t('kpDikeyIyi') : t('kpDikeyGerek')) : (dikey ? t('kpYatayGerek') : t('kpYatayIyi'))]);
        $('#kAnaliz', k).innerHTML = `<div class="kart"><h3>${t('kapakAnaliz')}</h3>${m.map(([ok, s]) => `<div class="madde"><div class="i ${ok ? 'ok' : 'no'}">${ok ? '✓' : '!'}</div><div class="dolgu kucuk">${esc(s)}</div></div>`).join('')}
          <div class="kucuk soluk" style="margin-top:8px">${t('kapakIpucu')}</div></div>`;
      };
      img.src = resim;
    };
    $('#kDosya', k).onchange = e => {
      const f = e.target.files && e.target.files[0]; if (!f) return;
      const r = new FileReader(); r.onload = () => { resim = r.result; ciz2(); analizEt(); }; r.readAsDataURL(f);
    };
    $('#kBaslik', k).oninput = ciz2;
    $$('[data-m]', k).forEach(b => b.onclick = () => { mod = b.dataset.m; ayKoy('kapakMod', mod); $$('[data-m]', k).forEach(x => x.classList.toggle('secili', x === b)); ciz2(); analizEt(); });
    $('#kTema', k).onclick = () => { acik = !acik; ciz2(); };
    $('#kYukle', k).onclick = () => mesgul($('#kYukle', k), async () => {
      const q = $('#kKelime', k).value.trim();
      try {
        if (q) digerleri = (await aramaYap(q, { bolge: ay('bolge'), dil: ay('icerikDili'), adet: 10, sure: mod === 'shorts' ? 'short' : undefined })).videolar;
        else digerleri = (await populerAl(ay('bolge') === 'GLOBAL' ? 'US' : ay('bolge') || 'US', '')).filter(v => mod === 'shorts' ? v.sure <= 180 : v.sure > 180);
        ciz2();
      } catch (e) { tost(hataMetni(e)); }
    });
    ciz2();
  }
};

/* ---------- Yorumlar ---------- */
const DURAK = new Set('the a an and or of to in on for is are was it this that i you he she we they my your me be with at by from not no yes so but if do does did have has had just like what how why can will would very really video videos lol omg wow ve bir bu da de ne ki çok mi mı için ile gibi daha ama ben sen o biz siz onlar'.split(' '));
EKRAN.yorumlar = {
  baslik: () => t('yorumlar'),
  async ciz(k, videoId, canli) {
    if (!hazir()) { k.innerHTML = kurulumCagrisi(); return; }
    if (!videoId && !ay('kanal')) { k.innerHTML = `<div class="kart">${bosDurum('yorum', t('kanalSec'), '', `<button class="btn ana" style="margin-top:10px" data-git="ayarlar">${t('ayarlaraGit')}</button>`)}</div>`; return; }
    k.innerHTML = iskelet(5, 80);
    let vids, benimId = ay('kanal');
    if (videoId) vids = await videolarAl([videoId], 30);
    else { const kn = await kanalim(120); vids = (await sonVideolar(kn.y, 8, 20)).slice(0, 6); }
    if (!canli()) return;
    const vMap = Object.fromEntries(vids.map(v => [v.id, v]));
    let yorumlar = [];
    await Promise.all(vids.map(async v => { try { yorumlar.push(...await yorumlarAl(v.id, 100)); } catch (e) {} }));
    if (!canli()) return;
    yorumlar = yorumlar.filter(y => y.yazarKanal !== benimId);
    yorumlar.sort((a, b) => b.zaman - a.zaman);
    const yanitsiz = y => !y.yanitlar.includes(benimId);
    const soru = y => /\?|\b(how|what|why|when|where|which|can you|could you|is it|are there|do you)\b|nasıl|neden|ne zaman|nerede|hangi|(^|\s)(mı|mi|mu|mü|mısın|misin)(\s|$)/i.test(y.metin);
    // sık geçen kelimeler
    const say = {}; yorumlar.forEach(y => y.metin.toLowerCase().replace(/[^\p{L}\s]/gu, ' ').split(/\s+/).forEach(w => { if (w.length > 3 && !DURAK.has(w)) say[w] = (say[w] || 0) + 1; }));
    const sik = Object.entries(say).sort((a, b) => b[1] - a[1]).slice(0, 18);
    let filtre = 'yanitsiz';
    k.innerHTML = `<div class="izgara"><div class="istat"><div class="d">${yorumlar.length}</div><div class="e">${t('yorum')}</div></div>
        <div class="istat"><div class="d">${yorumlar.filter(yanitsiz).length}</div><div class="e">${t('yanitsiz')}</div></div>
        <div class="istat"><div class="d">${yorumlar.filter(soru).length}</div><div class="e">${t('soru')}</div></div>
        <div class="istat"><div class="d">${vids.length}</div><div class="e">${t('video')}</div></div></div>
      ${sik.length ? `<div class="kart"><h3>${t('sikKelimeler')}</h3>${sik.map(([w, n]) => `<span class="etiket">${esc(w)} <span class="soluk">${n}</span></span>`).join('')}</div>` : ''}
      <div class="satir sar" style="gap:8px"><button class="btn" id="yFikir">${IK.ai} ${t('yorumdanFikir')}</button></div>
      <div class="cipler" id="yFiltre" style="margin-top:10px">
        <button class="cip secili" data-f="yanitsiz">${t('yanitsiz')}</button><button class="cip" data-f="soru">${t('sorular')}</button>
        <button class="cip" data-f="begeni">${t('enBegenilen')}</button><button class="cip" data-f="hepsi">${t('hepsi')}</button></div>
      <div class="kart" id="yListe"></div>`;
    const liste = () => {
      let l = yorumlar;
      if (filtre === 'yanitsiz') l = l.filter(yanitsiz);
      if (filtre === 'soru') l = l.filter(soru);
      if (filtre === 'begeni') l = [...l].sort((a, b) => b.beg - a.beg);
      $('#yListe', k).innerHTML = l.length ? l.slice(0, 120).map((y, i) => `<div class="madde" style="align-items:flex-start"><div class="avatar" style="width:34px;height:34px;background-image:url('${esc(y.resim)}')"></div>
        <div class="dolgu"><div class="kucuk"><b>${esc(y.yazar)}</b> <span class="soluk">· ${goreli(y.zaman)}${y.beg ? ' · 👍 ' + y.beg : ''}</span></div>
        <div style="margin:3px 0 6px">${esc(y.metin)}</div>${!videoId ? `<div class="kucuk soluk tek">🎬 ${esc((vMap[y.videoId] || {}).baslik || '')}</div>` : ''}
        <div class="satir sar" style="gap:6px;margin-top:6px"><button class="cip" data-disari="https://www.youtube.com/watch?v=${esc(y.videoId)}&lc=${esc(y.id)}">↩ ${t('yanitla')}</button>
        <button class="cip" data-aiy="${esc(y.id)}">✨ ${t('yanitOner')}</button>${soru(y) ? `<button class="cip" data-df="${esc(y.id)}">📒</button>` : ''}</div></div></div>`).join('') : bosDurum('yorum', t('yorumYok'));
      $$('[data-aiy]', k).forEach(b => b.onclick = () => mesgul(b, async () => {
        const y = yorumlar.find(x => x.id === b.dataset.aiy);
        try {
          const r = await ai(t('aiYanitIstem', (vMap[y.videoId] || {}).baslik || '', y.metin), { json: true });
          aiListeGoster(t('yanitOner'), (r.yanitlar || r.replies || r).map(String));
        } catch (e) { tost(hataMetni(e)); }
      }));
      $$('[data-df]', k).forEach(b => b.onclick = () => { const y = yorumlar.find(x => x.id === b.dataset.df); fikirEkle(y.metin.slice(0, 140), t('izleyiciSorusu')); });
    };
    liste();
    $$('#yFiltre .cip', k).forEach(b => b.onclick = () => { filtre = b.dataset.f; $$('#yFiltre .cip', k).forEach(x => x.classList.toggle('secili', x === b)); liste(); });
    $('#yFikir', k).onclick = () => mesgul($('#yFikir', k), async () => {
      try {
        const metin = yorumlar.slice(0, 150).map(y => '- ' + y.metin.slice(0, 200)).join('\n');
        const r = await ai(t('aiYorumFikirIstem', ay('icerikDili'), metin), { json: true });
        aiListeGoster(t('yorumdanFikir'), (r.fikirler || r.ideas || r).map(x => typeof x === 'string' ? x : (x.baslik || x.title) + ((x.neden || x.why) ? '\n— ' + (x.neden || x.why) : '')), true);
      } catch (e) { tost(hataMetni(e)); }
    });
  }
};

/* ---------- En iyi paylaşım saati ---------- */
EKRAN.saat = {
  baslik: () => t('enIyiSaat'),
  async ciz(k, _, canli) {
    const r = enIyiSaatHesapla();
    const secili = new Set(ay('bolgeler') || ['US']);
    const yerel = (tz) => { const d = new Date(); d.setHours(r.oneri, 0, 0, 0); return d.toLocaleTimeString(dilKodu(), { hour: '2-digit', minute: '2-digit', timeZone: tz }); };
    const en = Math.max(...r.saatler);
    const kaynakSecim = ay('ulkeDagilimi') ? `<div class="cipler" style="justify-content:center"><button class="cip ${ay('saatKaynak') !== 'izleyici' ? 'secili' : ''}" data-sk="hedef">🎯 ${t('skHedef')}</button><button class="cip ${ay('saatKaynak') === 'izleyici' ? 'secili' : ''}" data-sk="izleyici">👥 ${t('skIzleyici')}</button></div>` : '';
    k.innerHTML = `${kaynakSecim}<div class="kart ortala"><div class="soluk kucuk">${t('bugunPaylas')}</div><div style="font-size:44px;font-weight:850;letter-spacing:-1px">${saatMetin(r.oneri)}</div>
        <div class="kucuk soluk">${t('turkiyeSaati')} · ${esc(r.kaynak)}</div>
        <div class="cubukGrafik" style="margin-top:14px">${r.saatler.map((s, i) => `<div class="${i === r.oneri ? 'vurgu' : ''}" style="height:${s / en * 100}%;${(i > r.oneri && i <= r.oneri + 3) || (r.oneri + 3 > 23 && i <= (r.oneri + 3) % 24 && i < r.oneri) ? 'background:rgba(139,92,246,.45)' : ''}"></div>`).join('')}</div>
        <div class="saatEt">${r.saatler.map((_, i) => `<span>${i % 3 === 0 ? i : ''}</span>`).join('')}</div>
        <div class="kucuk soluk" style="margin-top:8px">${t('saatGrafikA', saatMetin(r.zirve))}</div></div>
      <div class="kart"><h3>${t('oSaatteOrada')}</h3>
        ${[['🇺🇸 New York', 'America/New_York'], ['🇺🇸 Los Angeles', 'America/Los_Angeles'], ['🇬🇧 London', 'Europe/London'], ['🇩🇪 Berlin', 'Europe/Berlin'], ['🇫🇷 Paris', 'Europe/Paris']].map(([a, tz]) => `<div class="madde arala satir"><span>${a}</span><b>${yerel(tz)}</b></div>`).join('')}</div>
      ${ay('ulkeDagilimi') && ay('saatKaynak') === 'izleyici' ? '' : `<div class="kart"><h3>${t('hedefBolgeler')}</h3><div class="kucuk soluk">${t('hedefBolgelerA')}</div>
        <div style="margin-top:8px">${BOLGE_LISTE.filter(b => b !== 'GLOBAL').map(b => `<span class="etiket ${secili.has(b) ? 'secili' : ''}" data-b="${b}">${bolgeAdi(b)}</span>`).join('')}</div></div>`}
      <div id="benimSaat"></div>`;
    $$('[data-sk]', k).forEach(b => b.onclick = () => { ayKoy('saatKaynak', b.dataset.sk); yenidenCiz(); });
    $$('[data-b]', k).forEach(b => b.onclick = () => { secili.has(b.dataset.b) ? secili.delete(b.dataset.b) : secili.add(b.dataset.b); if (!secili.size) secili.add('US'); ayKoy('bolgeler', [...secili]); yenidenCiz(); });
    if (!ay('kanal') || !hazir()) return;
    try {
      const kn = await kanalim(120); const v = aykiriIsaretle(await sonVideolar(kn.y, 50, 60)); if (!canli()) return;
      const kova = {}; v.forEach(x => { const h = +new Date(x.yayin).toLocaleString('en-US', { hour: 'numeric', hourCycle: 'h23', timeZone: 'Europe/Istanbul' }) % 24; (kova[h] = kova[h] || []).push(x.kat); });
      const l = Object.entries(kova).map(([h, a]) => ({ h: +h, n: a.length, k: medyan(a) })).sort((a, b) => b.k - a.k);
      if (l.length < 2) return;
      $('#benimSaat', k).innerHTML = `<div class="kart"><h3>${t('seninVerin')}</h3><div class="kucuk soluk">${t('seninVerinA')}</div>
        ${l.slice(0, 8).map(x => cubukSatir(saatMetin(x.h) + ` (${x.n})`, x.k / l[0].k, x.k.toFixed(1) + 'x')).join('')}</div>`;
    } catch (e) {}
  }
};

/* ---------- Kanal denetimi ---------- */
EKRAN.denetim = {
  baslik: () => t('kanalDenetimi'),
  async ciz(k, _, canli) {
    if (!hazir() || !ay('kanal')) { k.innerHTML = kurulumCagrisi(); return; }
    k.innerHTML = iskelet(1, 120) + iskelet(6, 50);
    const kn = await kanalim(30); const v = aykiriIsaretle(await sonVideolar(kn.y, 50, 30)); if (!canli()) return;
    const d = kanalDenetimi(kn, v);
    k.innerHTML = `<div class="kart"><div class="satir">${halka(d.puan, t('puan'))}<div class="dolgu"><div class="kalin" style="font-size:17px">${esc(kn.ad)}</div><div class="kucuk soluk">${t('denetimA', v.length)}</div></div></div></div>
      <div class="kart">${d.maddeler.sort((a, b) => a.ok - b.ok).map(m => `<div class="madde"><div class="i ${m.ok ? 'ok' : 'no'}">${m.ok ? '✓' : '!'}</div><div class="dolgu"><div class="kucuk kalin">${esc(m.metin)}</div>${!m.ok ? `<div class="kucuk soluk">${esc(m.ipucu)}</div>` : ''}</div></div>`).join('')}</div>
      <button class="btn ana tam" data-disari="https://studio.youtube.com/channel/${esc(kn.id)}/editing/details">${IK.disari} ${t('studyodaDuzelt')}</button>
      <div class="bilgi kucuk" style="margin-top:12px">${t('denetimNot')}</div>`;
  }
};

/* ---------- AI Koç (sohbet) ---------- */
async function kocBaglami() {
  const p = [];
  try {
    if (ay('kanal')) {
      const kn = await kanalim(180); const v = aykiriIsaretle(await sonVideolar(kn.y, 20, 120));
      p.push(`Channel: ${kn.ad} | subscribers ${kn.abone} | total views ${kn.izl} | videos ${kn.video}`);
      p.push('Recent videos (title | views | age days | vs channel median):\n' + v.slice(0, 20).map(x => `- ${x.baslik} | ${x.izl} | ${Math.round(x.saat / 24)} | ${x.kat.toFixed(1)}x | ${x.kisa ? 'Short' : 'Long'}`).join('\n'));
    }
    const pat = ay('sonPatlayanlar') || [];
    if (pat.length) p.push('Competitor outlier videos:\n' + pat.map(x => `- ${x.baslik} (${x.kat.toFixed(1)}x)`).join('\n'));
    const ud = ay('ulkeDagilimi'); if (ud) p.push('Audience countries: ' + ud.slice(0, 8).map(x => x.ulke + ' ' + Math.round(x.pay * 100) + '%').join(', '));
  } catch (e) {}
  return p.join('\n\n');
}
EKRAN.koc = {
  baslik: () => t('aiKoc'),
  async ciz(k) {
    if (!ay('aiAnahtar')) { k.innerHTML = `<div class="kart">${bosDurum('koc', t('aiGerekli'), t('aiGerekliA'), `<button class="btn ana" style="margin-top:12px" data-git="ayarlar">${t('aiAnahtarEkle')}</button>`)}</div>`; return; }
    const ses = ay('sohbet') || [];
    const hizli = ['koc_s1', 'koc_s2', 'koc_s3', 'koc_s4', 'koc_s5'];
    k.innerHTML = `<div class="mesajlar" id="mesajlar">${ses.length ? '' : `<div class="mesaj a">${esc(t('kocMerhaba'))}</div>`}${ses.map(m => `<div class="mesaj ${m.r}">${esc(m.m)}</div>`).join('')}</div>
      <div class="cipler">${hizli.map(h => `<button class="cip" data-h="${h}">${esc(t(h))}</button>`).join('')}</div>
      <div class="araKutu" style="position:sticky;bottom:0;background:var(--zemin);padding:8px 0"><textarea class="giris" id="mGir" rows="1" style="min-height:46px" placeholder="${t('kocSor')}"></textarea><button class="btn ana" id="mGonder">➤</button></div>
      ${ses.length ? `<div class="ortala"><button class="btn kucuk cizgili" id="mTemizle">${t('sohbetTemizle')}</button></div>` : ''}`;
    const ic = $('#icerik'); ic.scrollTop = ic.scrollHeight;
    const gonder = async (metin) => {
      metin = (metin || '').trim(); if (!metin) return;
      const l = ay('sohbet') || [];
      const mEl = $('#mesajlar', k);
      mEl.insertAdjacentHTML('beforeend', `<div class="mesaj k">${esc(metin)}</div><div class="mesaj a" id="bekle"><span class="donen" style="width:16px;height:16px;border-width:2px"></span></div>`);
      ic.scrollTop = ic.scrollHeight; $('#mGir', k).value = '';
      try {
        const sistem = t('kocSistem', DIL) + '\n\n' + await kocBaglami();
        const yanit = await ai(metin, { sistem, gecmis: l.slice(-16), sicaklik: 0.7 });
        l.push({ r: 'k', m: metin }, { r: 'a', m: yanit.trim() }); ayKoy('sohbet', l.slice(-40));
        $('#bekle', k).outerHTML = `<div class="mesaj a">${esc(yanit.trim())}</div>`;
      } catch (e) { $('#bekle', k).outerHTML = `<div class="mesaj a" style="color:var(--kirmizi)">${esc(hataMetni(e))}</div>`; }
      ic.scrollTop = ic.scrollHeight;
    };
    $('#mGonder', k).onclick = () => gonder($('#mGir', k).value);
    $$('[data-h]', k).forEach(b => b.onclick = () => gonder(t(b.dataset.h)));
    const tz = $('#mTemizle', k); if (tz) tz.onclick = () => { ayKoy('sohbet', []); yenidenCiz(); };
  }
};

/* ---------- Shorts / video senaryosu ---------- */
EKRAN.senaryo = {
  baslik: () => t('senaryo'),
  async ciz(k, konu) {
    const s0 = ay('senaryoAyar') || { sure: 45, tarz: 'merak' };
    k.innerHTML = `<div class="kart"><label class="et" style="margin-top:0">${t('konu')}</label><textarea class="giris" id="snKonu" rows="2">${esc(konu || '')}</textarea>
      <label class="et">${t('sure')}</label><div class="cipler" id="snSure">${[30, 45, 60, 180, 480].map(s => `<button class="cip ${s === s0.sure ? 'secili' : ''}" data-s="${s}">${s < 120 ? s + ' sn' : s / 60 + ' dk'}</button>`).join('')}</div>
      <label class="et">${t('tarz')}</label><div class="cipler" id="snTarz">${['merak', 'egitici', 'hikaye', 'liste', 'karsilastirma'].map(s => `<button class="cip ${s === s0.tarz ? 'secili' : ''}" data-t="${s}">${t('tz_' + s)}</button>`).join('')}</div>
      <button class="btn ana tam" id="snYaz" style="margin-top:12px">${IK.ai} ${t('senaryoYaz')}</button></div><div id="snSonuc"></div>`;
    $$('#snSure .cip', k).forEach(b => b.onclick = () => { s0.sure = +b.dataset.s; ayKoy('senaryoAyar', s0); $$('#snSure .cip', k).forEach(x => x.classList.toggle('secili', x === b)); });
    $$('#snTarz .cip', k).forEach(b => b.onclick = () => { s0.tarz = b.dataset.t; ayKoy('senaryoAyar', s0); $$('#snTarz .cip', k).forEach(x => x.classList.toggle('secili', x === b)); });
    $('#snYaz', k).onclick = () => mesgul($('#snYaz', k), async () => {
      const q = $('#snKonu', k).value.trim(); if (!q) { tost(t('konuYaz')); return; }
      try {
        const r = await ai(t('aiSenaryoIstem', q, s0.sure, t('tz_' + s0.tarz), ay('icerikDili'), nisMetni()), { json: true, sicaklik: 0.9 });
        const sahneler = r.sahneler || r.scenes || [];
        const tamMetin = sahneler.map(x => `[${x.zaman || x.time || ''}] ${x.anlatim || x.voiceover || ''}`).join('\n');
        $('#snSonuc', k).innerHTML = `
          <div class="kart"><h3>🎣 Hook</h3><div class="kalin">${esc(r.hook || '')}</div></div>
          <div class="kart"><div class="satir arala"><h3 style="margin:0">${t('senaryo')}</h3><button class="btn kucuk" data-kopya="${esc(tamMetin)}">${IK.kopya}</button></div>
            ${sahneler.map(x => `<div class="madde" style="align-items:flex-start"><span class="rozet">${esc(x.zaman || x.time || '')}</span><div class="dolgu"><div>${esc(x.anlatim || x.voiceover || '')}</div>
            ${x.gorsel || x.visual ? `<div class="kucuk soluk">🎥 ${esc(x.gorsel || x.visual)}</div>` : ''}${x.ekranYazisi || x.onscreen ? `<div class="kucuk" style="color:var(--vurgu)">🔤 ${esc(x.ekranYazisi || x.onscreen)}</div>` : ''}</div></div>`).join('')}</div>
          <div class="kart"><h3>${t('basliklar')}</h3>${(r.basliklar || r.titles || []).map(b => `<div class="aiSatir"><div class="dolgu">${esc(b)}</div><button class="simgeBtn" data-kopya="${esc(b)}">${IK.kopya}</button></div>`).join('')}</div>
          <div class="kart"><h3>${t('kapakYazisi')}</h3>${(r.kapakYazilari || r.thumbnailTexts || []).map(b => `<span class="etiket" data-kopya="${esc(b)}">${esc(b)}</span>`).join('')}</div>
          <div class="kart"><div class="satir arala"><h3 style="margin:0">${t('aciklama')}</h3><button class="btn kucuk" data-kopya="${esc(r.aciklama || r.description || '')}">${IK.kopya}</button></div><div class="kucuk aiCikti">${esc(r.aciklama || r.description || '')}</div></div>
          <button class="btn tam" id="snSeo">${IK.seo} ${t('seoyaAktar')}</button>`;
        $('#snSeo', k).onclick = () => {
          ayKoy('seoTaslak', { kelime: r.kelime || r.keyword || '', baslik: (r.basliklar || r.titles || [''])[0], aciklama: r.aciklama || r.description || '', etiketler: (r.etiketler || r.tags || []).join(', '), kisa: s0.sure <= 60 });
          git('seo');
        };
      } catch (e) { tost(hataMetni(e)); if (e.kod === 'aiYok') git('ayarlar'); }
    });
  }
};
