# Kanal Koçu (Channel Coach)

vidIQ benzeri, telefondan kullanılan YouTube büyüme aracı. Yerli Android (Kotlin + Jetpack Compose, Material 3), koyu mod, 6 dil (TR, EN, RU, UZ, ZH, KO).

## Özellikler
- **Panel:** abone/izlenme, günlük büyüme grafiği ve hedef tahmini, günün planı, YPP (para kazanma) ilerlemesi
- **Derin analiz (Google bağlantısıyla):** son 28 gün, izleyici ülkeleri (ABD/Avrupa payı), trafik kaynakları, Shorts 90 gün ve izlenme saati
- **Anahtar kelime araştırması:** genel puan, talep, rekabet, tahmini arama, senin şansın, ilgili kelimeler, sorular, etiket seçici
- **Rakipler:** rakip takibi, patlayan (aykırı) videolar, nişte rakip bulma, kanal kıyaslama, yeni video bildirimleri
- **Fikirler:** yapay zekâ ile günün fikirleri, bölge/kategori trendleri, otomatik tamamlama aramaları, fikir defteri
- **Video analizi:** herhangi bir videonun etiketleri, SEO puanı, saatlik hızı, kanal ortalamasına göre başarısı (YouTube'dan "Paylaş" ile açılır)
- **SEO Stüdyosu:** canlı SEO puanı, ücretsiz etiket üretici, AI başlık/açıklama/etiket, çok dilli başlık-açıklama çevirisi
- **Kapak testi**, **Shorts senaryosu**, **yorum yönetimi**, **en iyi paylaşım saati**, **kanal denetimi**, **AI koç**

## Derleme
`main` dalına her gönderimde GitHub Actions APK + AAB derler. APK: `apk` dalında `KanalKocu.apk` ve Releases sayfasında.

## Anahtarlar
- YouTube Data API v3 anahtarı (ücretsiz) — uygulama içi kurulumda adım adım anlatılır
- İsteğe bağlı: Gemini anahtarı (Google AI Studio, ücretsiz) ve Google hesabı bağlantısı (YouTube Analytics, salt okunur)

Google girişi için Android istemcisi: paket `com.benim.kanalkocu`, SHA-1 `94:05:84:52:98:9D:4C:5D:18:07:0D:77:3A:25:9E:6D:54:0A:38:F8` (imza/deneme.p12).
Play Store'da "Play Uygulama İmzalama" kullanılırsa Play Console'daki uygulama imzalama SHA-1'i de ayrı bir Android istemcisi olarak eklenmelidir.

## Play Store imzası
AAB, GitHub gizlileri `YUKLEME_ANAHTARI` (base64 .p12) ve `YUKLEME_SIFRE` varsa yükleme anahtarıyla imzalanır (anahtar repoda değildir).
APK her zaman `imza/deneme.p12` ile imzalanır (Google girişi bu SHA-1 ile eşleşir).

## Ekran görüntüsü testleri
`gradle recordPaparazziDebug -Pekran` → `app/src/test/snapshots/images/`

## Çoklu hesap: YouTube + Instagram + TikTok (v1.1)

- **Hesap değiştirici:** Paneldeki logoya dokununca aynı gruptaki (aynı kişi/marka) YouTube, Instagram ve TikTok hesapları üstte, diğer hesaplar altta görünür. Her hesabın rakipleri, notları ve grafiği ayrı tutulur. Hepsi yalnızca telefonda saklanır.
- **YouTube:** Her Gmail ayrı bir hesap olur ("Başka bir Gmail hesabı ekle"). Kanal linkiyle, yalnızca herkese açık verilerle de eklenebilir.
- **Instagram:** Profesyonel hesap ve Meta geliştirici panelinden alınan erişim anahtarı (Instagram girişli API) gerekir. Takipçi, Reels izlenmesi, kaydetme ve paylaşım verileri gelir.
- **TikTok:** TikTok for Developers'ta Login Kit uygulaması açılır. Yönlendirme adresi: `https://aliyuksekal.github.io/kanal-kocu/tiktok.html` (`docs/` klasörü, GitHub Pages'te açık olmalı).
- **Bağlamadan:** Instagram ve TikTok hesapları istatistik olmadan da eklenebilir. Yapay zekâ araçlarının hepsi çalışır.
- **Yeni araçlar:**
  - AI kapak üretici (Gemini görsel modeli)
  - Viral ve trendler (web aramalı Gemini)
  - Hashtag araştırması (Instagram'da en fazla 5 hashtag)
  - Reels/TikTok paylaşım hazırlığı (Gemini videoyu izler, açıklama ve hashtag yazar, video Instagram/TikTok uygulamasına gönderilir)
  - AI koça video, resim ve link gönderme (başka uygulamalardan "Paylaş → Kanal Koçu" ile de olur)
- Gizlilik politikası: `docs/gizlilik.html`

## Niş Bulucu (NexLev benzeri)

Alt menüde **Niş** sekmesi:
- **🎯 Bugünün nişleri:** Tarayıcının her gece kendisi ölçtüğü nişler, niş puanına göre sıralı (talep + izlenmenin yeni kanallara giden payı + patlayan videolar + düşük rekabet). Kolay/orta/zor kararı, trend oku, ✨ yeni keşif ve 💡 sana uygun işaretleri, ilgi alanı seçimi, AI "bu nişe nasıl girerim" planı.
- **Yükselen kanallar:** yeni açılıp hızla büyüyen kanallar. Fırsat puanı, günlük abone/izlenme artışı, konu, kanal yaşı, Shorts/uzun ve abone filtreleri.
- **Patlayan videolar:** son 30 günde kanalın abone sayısının en az 3 katı izlenen videolar.
- **Canlı ara:** bir konuyu kullanıcının kendi API anahtarıyla anında tarar (~102 birim), "yeni kanallar burada kazanıyor mu?" kararını verir.
- Kanal detayında tahmini RPM, tahmini aylık gelir ve Gemini ile **AI niş yorumu**.

Veritabanını her gece `.github/workflows/nis-tara.yml` doldurur (`tarayici/nis_tara.py`, konular `tarayici/tohumlar.txt`).
Tarayıcı **kendi kendine konu keşfeder:** yükselen kanalların ve patlayan videoların başlıklarında en az 3 farklı kanalın kullandığı kelime öbeklerini ve en iyi nişlerin YouTube arama önerilerini yeni niş olarak ekler, ertesi gece arar ve ölçer. Zayıf çıkanlar kendiliğinden elenir.
Sonuç `nis` dalına yazılır, uygulama `nis/nis.json` dosyasını indirir.
**Gerekli gizli:** `YT_ANAHTAR` (YouTube Data API v3 anahtarı) — Settings → Secrets and variables → Actions.
