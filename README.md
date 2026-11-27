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
