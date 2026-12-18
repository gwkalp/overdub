# Overdub v2 — Tasarım (kısa)

Tarih: 2026-12-18 · Önceki: `2026-12-18-overdub-design.md`

## Amaç
Kanal listesini dalga formlu şeritlere çevirmek, kanal başına 3 bantlı EQ + reverb eklemek,
görünümü Logic Pro'nun paletine ve düzenine yaklaştırmak (dikey ekran). Ayrıca v1 son
incelemesindeki 4 önemli sorunu kapatmak.

## Hedefler
- **Dikey düzen**: üstte metalik araç çubuğu (▶ ■ ● | LCD zaman `MM:SS.d` | BT anahtarı, ⚙, ＋ dosya,
  ⤴ paylaş); ortada kanal şeritleri; altta seçili kanalın paneli.
- **Kanal şeridi**: solda ~72 dp başlık (ad, M düğmesi, ⋮ menüsü: Yeniden adlandır, Sil);
  sağda dalga formu, tüm proje genişliğe sığar (zoom/kaydırma yok). Bölgeler mavi; seçili
  kanal daha açık mavi; kayıtta büyüyen yeni bölge kırmızı; beyaz playhead çizgisi.
  Şeride dokunmak kanalı seçer. Şerit yüksekliği ~72 dp, liste dikey kayar.
- **Panel**: Ses, Pan, Low/Mid/High, Reverb düğmeleri. Dikey sürükleme ile çevrilir,
  çift dokunma varsayılana döndürür. Kanal yoksa panel "Kanal seç" yazar.
- **EQ**: Low shelf 200 Hz, Mid peak 1 kHz (Q 0.9), High shelf 4 kHz; her biri ±12 dB, varsayılan 0.
- **Reverb**: tek ortak reverb (sadeleştirilmiş Freeverb), kanal başına send 0..1 (varsayılan 0).
  Reverb çıkışı master'a eklenir.
- Efektler hem çalmada hem dışa aktarmada aynı.
- **Palet (Logic tarzı)**: arka plan #1E1E20, şerit alanı #2A2A2D, başlık #3A3A3E,
  araç çubuğu dikey gradyan #5A5A60→#3C3C41, LCD zemin #101418 / rakam #D8E6F0,
  bölge #3F7FD9 (dalga #CFE2FF), seçili bölge #5C9BF0, kayıt #D9463F, mute M sarı #E8C547,
  metin #E6E6E6 / ikincil #9A9AA0. Logo/ikon/isim kopyalanmaz.
- **v1 düzeltmeleri**: (1) WAV okuma/JSON kaydı ana thread'den çıkar, açılışta önbellek IO'da
  ısıtılır; (2) içe aktarmada OOM yakalanır + 10 dk sınırı; (3) kayıt kaydetme/içe aktarma
  coroutine'leri try/catch/finally ile Idle'a döner; (4) çözücü/kodlayıcı döngülerinde
  takılma sayacı.

## Hedef dışı
Metronom, ölçü/vuruş ızgarası, zoom, bölge taşıma/kesme, playhead'den çalma, kanal başına
ayrı reverb, kompresör.

## Yaklaşımlar
- Efektler: kendi DSP'miz (biquad EQ + Freeverb) vs Android `audiofx` vs hazır kütüphane.
  **Seçilen: kendi DSP** — audiofx dışa aktarmaya uygulanamaz; dinlenen ve dışa aktarılan
  aynı olmalı.
- Düzen: yatay vs dikey. **Seçilen: dikey** (kullanıcı kararı).

## Teknik kararlar (benim)
- Mikser blok başına kanal işleme zinciri: mono/stereo → EQ (kanal başına durumlu biquad'lar)
  → gain/pan → master + reverb send bus → reverb → master clamp.
- Dalga formu: kanal yüklenince 512 kovalık tepe dizisi (IO'da) hesaplanır, Canvas ile çizilir.
- Dalga formu ve panel Compose Canvas ile özel çizim; ek kütüphane yok.
