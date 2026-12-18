# Overdub — Tasarım (kısa)

Tarih: 2026-12-18

## Amaç ve neden
Telefonda olabilecek en basit katmanlı kayıt: bir şey kaydet, onu dinlerken üstüne kaydet,
telefondan ses dosyası içe aktar, üstüne kaydet. Sonucu WhatsApp'tan paylaşılabilir küçük bir
dosya olarak dışa aktar. DAW değil.

## Hedefler
- Mikrofondan kayıt; kayıt sırasında mevcut tüm kanallar çalar (overdub).
- Telefondan ses dosyası içe aktarma (MP3/WAV/M4A, sistem dosya seçicisi).
- Kanal başına: ses seviyesi, pan (L–R), mute, sil.
- "BT kulaklık" aç/kapa düğmesi: açıkken BT gecikme değeri, kapalıyken kablolu değer
  (varsayılan 0) yeni kaydı geri kaydırmak için kullanılır.
- Kalibrasyon: kulaklık telefon mikrofonuna tutulur, uygulama 5–6 tık çalıp kaydeder,
  gecikmeyi kendisi hesaplar (seçilen yöntem A). Hangi mod seçiliyse o değere yazılır.
  Sonrasında kaydırma çubuğuyla elle ince ayar.
- Dışa aktar: karışım → M4A (AAC 128 kbps stereo) → Android paylaşım menüsü (WhatsApp).
- Tek proje; uygulama kapanıp açılınca kanallar yerinde.

## Hedef dışı (şimdilik)
Reverb/EQ (sonraki özellik), kesme/düzenleme, timeline/dalga formu, birden fazla proje,
metronom, MP3 çıktısı.

## Anti-hedefler
- Kayıtların kaymış oturması (gecikme telafisi bu yüzden var).
- Paylaşılan dosyanın 16 MB'ı aşması (128 kbps AAC ≈ 1 MB/dk).

## Yaklaşımlar
- Dışa aktarma formatı: A) saf Java MP3 kodlayıcı, B) NDK ile LAME, C) Android'in yerleşik
  AAC'si (M4A). **Seçilen: C** — yerleşik, hızlı, küçük, WhatsApp sorunsuz gönderiyor.
- Kalibrasyon: A) kulaklığı mikrofona tutup otomatik tık ölçümü, B) tıka el çırpma.
  **Seçilen: A** — insan hatası yok, birkaç ms hassasiyet.

## Teknik kararlar (benim çağrılarım)
- Kotlin + Jetpack Compose, tek Activity, minSdk 26.
- Dahili format: 44.1 kHz, 16-bit PCM WAV, uygulamanın kendi klasöründe. İçe aktarılan
  dosyalar MediaExtractor/MediaCodec ile çözülüp gerekirse 44.1 kHz'e yeniden örneklenir.
- Kendi küçük mikserimiz: AudioTrack (stereo) + mikser thread'i; kanal başına
  volume/pan/mute. İleride efekt eklemek için kanal başına işlem noktası bırakılır.
- Kayıt: AudioRecord mono 44.1 kHz, oynatmayla aynı anda başlar. Bitince baştan
  `gecikme` kadar örnek kırpılır (kayıt geri kaydırılır).
- Kalibrasyon kayıtla birebir aynı oynat+kaydet yolunu kullanır; böylece başlatma
  gecikmeleri de ölçüme dahil olur.
- Dışa aktarma: çevrimdışı miks → MediaCodec AAC → MediaMuxer .m4a → FileProvider ile
  ACTION_SEND.
- Proje durumu JSON dosyası, ayarlar SharedPreferences.
- Mikser matematiği, pan yasası, tık tespiti, gecikme kırpma, yeniden örnekleme için
  JVM birim testleri; ses donanımı kısımları telefonda elle test.

## Ekran
```
┌───────────────────────────┐
│  ▶ Çal   ● Kaydet   ■ Dur │
│  [BT kulaklık: AÇIK]  ⚙   │
├───────────────────────────┤
│ Kanal 1  🔊━━━━●━━  L━●━R │
│ Kanal 2  🔊━━●━━━━  L●━━R │
│ beat.mp3 🔊━━━━━●━  L━━●R │
├───────────────────────────┤
│ + Dosya ekle    ⤴ Paylaş  │
└───────────────────────────┘
⚙ → gecikme değerleri (BT / kablolu), kaydırma çubukları, "Kalibre et"
```
