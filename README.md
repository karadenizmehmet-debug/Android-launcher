# K Launcher v4.6

Philips Android TV için sade ana ekran (launcher). TV kumandasıyla yönetilir.

Mehmet Karadeniz, 2026-2027

## Görünüm
- Tam ekran duvar kâğıdı
- Altta tek sıra uygulama kutucuğu (16:9 banner), odaklanınca büyür ve beyaz çerçeve alır
- Sol üstte ad + sürüm, tarih ve hava, altında saat; sağ üstte Kaynak, Arka plan, Ayarlar

- Kutucuk boyutu ve saydamlığı Ayarlar'dan değişir
- Yazı tipleri: saat Nunito, tarih ve hava [Urbanist](https://github.com/coreyhu/Urbanist) (ikisi de SIL OFL)

## Özellikler
- **+ Uygulama Ekle** kutucuğu: sağdan açılan listede OK ile ekle veya çıkar
- **Satırlar:** en çok 5 satır. Hepsi aynı yerde durur, aşağı tuşuyla sıradaki satır öncekinin yerine kayar. + kutucuğundan eklenir veya kaldırılır, uygulama kutucuk menüsünden satır değiştirir
- Kutucukta **OK'a uzun bas** (veya Menü tuşu): Sola taşı / Sağa taşı / Kaldır / Uygulama bilgisi
- Seçimler TV'de kalıcı olarak saklanır
- Kaldırılan uygulamalar listeden kendiliğinden düşer

- **Kaynak:** HDMI girişleri ekranın ortasında yan yana kart olarak açılır, OK ile geçilir
- **Arka plan:** Hazır olanlar (11 adet 4K fotoğraf ve iki dalga deseni) ve Yüklenenler altta açılan şeritte, ayrı sekmelerde. Panellerin rengi seçili fotoğraftan alınır
- **Telefondan gönder:** QR okutulur, fotoğraf ev ağından TV'ye gider. Sayfa yalnız panel açıkken çalışır, adres her seferinde değişir
- **Gelen dosyaları al:** açılırsa TV'nin Download klasörüne gönderilen fotoğraflar (uzun kenarı en az 1280 piksel) Yüklenenler'e eklenir. En çok 60 fotoğraf saklanır
- **Sırayla değiştir:** 1 dakikadan 24 saate kadar; kaynak hepsi, hazır olanlar, yüklenenler veya seçtiklerin. Görselde OK'a uzun bas, sonra OK ile diğerlerini seç, Bitti
- **Çalan müzik:** YMusic gibi bir uygulama arka planda çalarken saatin sağında kart çıkar: kapak, şarkı, önceki / duraklat / sonraki.
  Şarkı adı ve kapak için kartın kapağında OK'a basıp bildirim erişimi verilir. İzin ekranı yoksa:
  `adb shell cmd notification allow_listener com.karadeniz.sadeev/.MedyaErisimi`
- **Home'da susarsa sürdür:** kutucukta OK'a uzun bas. Açıkken Home'a basınca ana ekran müzik uygulamasının üstünde açılır, uygulama durmaz (YouTube Music'te baştan açık). Home tuşu hizmeti açık olmalı
- **Radyo:** saatin sağında tek, küçük bir düğme. OK çalar ve kart olarak büyür, kapatınca yeniden küçülür. Uzun basınca ya da karttaki Değiştir ile radyo seçilir. Liste [radio-browser.info](https://www.radio-browser.info/) rehberinden gelir. Yayınların bir kısmı `http` olduğu için şifresiz bağlantıya izin verilir
- **Boşta ekranı:** kumandaya dokunulmazsa (3 dakika) yalnız duvar kâğıdı, saat, hava ve çalan şarkı kalır. Süre sağ üstteki Ayarlar'dan değişir
- **Tablo modu:** önce saat ekranı (Boşta ekranı süresi), sonra tablo gelir. Kumandaya dokunulmazsa (10 dakika) saat da gider, TV çerçeveli bir tablo gibi durur. 12 çerçeve, gerçek boyut ya da ekrana sığdırma, arka plandan ayrı seçilen ve sırayla değişen görseller. Tablo açıkken sol ve sağ çerçeveyi, yukarı ve aşağı resmi değiştirir. En çok 4 saat ekranı açık tutar, sonra TV kendi ayarına döner. Çerçeveler `araclar/cerceve` betikleriyle Blender'da çizildi
- **Hava durumu:** Akşehir, yarım saatte bir. Üstünde OK'a basınca saatlik ve 5 günlük tahmin açılır. Veri: [Open-Meteo](https://open-meteo.com/) (CC BY 4.0)
- **Uygulama kilidi:** kutucukta OK'a uzun bas > PIN ile kilitle. Uygulama bu ekrandan yalnızca 4 haneli PIN'le açılır.
  PIN unutulursa uygulamanın verileri TV ayarlarından silinir (kutucuk seçimleri ve yüklenen fotoğraflar da gider)

## Arka plan kaynakları
Görseller [elementary/wallpapers](https://github.com/elementary/wallpapers) derlemesinden alındı, 16:9 kırpıldı.

| Arka plan | Sahibi | Lisans |
|---|---|---|
| Kutup ışığı, Deniz kayası | Ryan Gorley, Brendon Porter | [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) |
| Yıldızlı dağ | Ian Beckley | Pexels |
| Karlı zirve | Benjamin Voros | CC0 |
| Gün batımında iskele | Paul Carmona | CC0 |
| Vadi | Aniket Deole | Unsplash |
| Dalga ve kumsal | Nattu Adnan | Unsplash |
| Göl ve dağlar | Peter Thomas | Unsplash |
| Kumul | David Emrich | Unsplash |
| Eğrelti otu | Nick Cooper | Unsplash |
| Yıldız çiçeği | Tj Holowaychuk | Unsplash |

### Ünlü tablolar

Yalnız tablo modunda seçilir. Hepsi kamu malı (Public domain), kaynak Wikimedia Commons:

- Mona Lisa, Leonardo da Vinci: `Mona Lisa, by Leonardo da Vinci, from C2RMF retouched.jpg`
- Yıldızlı Gece, Vincent van Gogh: `Van Gogh - Starry Night - Google Art Project.jpg`
- İnci Küpeli Kız, Johannes Vermeer: `1665 Girl with a Pearl Earring.jpg`
- Kaplumbağa Terbiyecisi, Osman Hamdi Bey: `Osman Hamdi Bey - The Tortoise Trainer - Google Art Project.jpg`
- Son Akşam Yemeği, Leonardo da Vinci: `The Last Supper - Leonardo Da Vinci - High Resolution 32x16.jpg`
- Kanagawa'nın Büyük Dalgası, Hokusai: `Tsunami by hokusai 19th century.jpg`
- Çığlık, Edvard Munch: `Edvard Munch, 1893, The Scream, oil, tempera and pastel on cardboard, 91 x 73 cm, National Gallery of Norway.jpg`
- Öpücük, Gustav Klimt: `The Kiss - Gustav Klimt - Google Cultural Institute.jpg`
- Gece Devriyesi, Rembrandt: `The Night Watch - HD.jpg`
- İzlenim: Gün Doğumu, Claude Monet: `Monet - Impression, Sunrise.jpg`

## Derleme
`main` dalına her push'ta GitHub Actions APK derler (~3 dk).
APK: Releases > **latest** > `SadeEv.apk`

## TV'ye kurulum
1. TV'de Google Play'den **Downloader** (AFTVnews) uygulamasını kur.
2. Ayarlar > Gizlilik/Güvenlik > **Bilinmeyen kaynaklar**: Downloader'a izin ver.
3. Downloader'a şu adresi yaz:
   `https://github.com/karadenizmehmet-debug/Android-launcher/releases/latest/download/SadeEv.apk`
4. Kur, aç.

## Varsayılan ana ekran yapma
- Kurduktan sonra kumandada **Home** tuşuna bas. Seçim penceresi çıkarsa "K Launcher" > **Her zaman**.
- Pencere çıkmazsa: Ayarlar > Uygulamalar > Varsayılan uygulamalar > Ana ekran uygulaması.
- Pencere de menü de yoksa (Philips 2021/22 UHD böyle): TV Ayarları > Cihaz Tercihleri > **Erişilebilirlik** >
  **K Launcher: Home tuşu** > Aç. Geri almak için aynı yerden kapat.
- Google ana ekranı `priority=2` ile kayıtlı olduğundan `set-home-activity` komutu `Success` dese de bu modelde etkisizdir.
- Projectivy gibi Home'u üstlenen başka bir uygulama varsa onun erişilebilirlik hizmetini kapat.

## Güncelleme

Uygulama açılınca yeni sürüme kendisi bakar, APK'yı indirir ve **Güncelle** düğmesini gösterir. CI her derlemede sürüm kodunu artırır ve Release'e APK ile birlikte `surum.json` koyar. Beklemeden denetlemek için sol üstteki sürüm yazısına gelip OK'a bas. İmza anahtarı değişirse güncelleme kurulamaz.
