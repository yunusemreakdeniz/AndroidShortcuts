# Kısayollar — Yol haritası

Hedef: Apple Kestirmeler (Shortcuts) ile yapılabilen her şeyi Android'de yapabilmek.
Temel: [OpenTasker](https://github.com/SysAdminDoc/OpenTasker) (MIT). Tasarım: Kısayollarım, Düzenleyici, Eylem ekle, Otomasyon, Galeri.

İşaretler: `[x]` bitti · `[~]` motor var, Kestirmeler tarzı arayüz/kolaylık eksik · `[ ]` yok.
Her döngü turu bu listeden sıradaki işleri alır; biten satır işaretlenir.

## A. Temel ve kimlik
- [x] OpenTasker'ı geçmişiyle taşı, CI (derleme + 3100+ test + lint), release
- [x] Diyalog adımları: Metin sor, Menüden seç, Uyarı göster, Sonucu göster
- [x] Kendi paket adı (`io.github.yunusemreakdeniz.shortcuts`) ve uygulama adı "Kısayollar"
- [ ] Kalıcı release imzası (repo sırları; kullanıcı izni gerekiyor)
- [~] Türkçe arayüz: tüm kullanıcı ekranları Türkçe; Gelişmiş ekranlarda ~1.000 metin kaldı
- [x] Uygulama simgesi, tasarım renkleri (tema), APK adı

## B. Arayüz (tasarıma göre)
- [x] Kısayollarım: renkli kart ızgarası, tek dokunuşla çalıştır, açılış sekmesi
- [x] Kısayollarım: renkli ızgara, uzun basma menüsü, arama ve sıralama (ad, en yeni, en çok eylem)
- [x] Kısayol simgesi ve rengi seçici
- [~] Düzenleyici: blok görünümü, renkli değişken etiketleri (sürükle-bırak sırada; şimdilik yukarı/aşağı)
- [x] Eylem ekle paneli: kategoriler, arama, önerilenler
- [x] Otomasyon sekmesi: "Ne zaman → ne yap" kartları, aç/kapat
- [x] Galeri: hazır kısayollar ve koleksiyonlar, tek dokunuşla ekle
- [x] Ana ekrana ekle: düzenleyici ⋮ ve uzun basma menüsünde; simge kısayolun kendi renk ve simgesi
- [x] Ana ekran widget'ı: kısayol ızgarası (renkli kartlar, dokununca çalışır)
- [~] Hızlı Ayarlar kutucukları (4 yuva var; kısayol seçimi kolaylaştırılacak)

## C. Girdi ve çıktı
- [x] Metin sor (metin, sayı, URL, çok satır)
- [x] Menüden seç
- [x] Listeden seç (çoklu seçim)
- [x] Tarih/saat sor
- [x] Dikte et (konuşmayı metne çevir)
- [x] Paylaş menüsünden girdi: Paylaş → "Kısayolla çalıştır" → kısayol seç; metin/bağlantı {{ ShortcutInput }} olur
- [x] Fotoğraf / dosya / kişi seç: Fotoğraf seç (Photos/), Dosya seç (Files/), kişi için contacts.lookup seçici modu
- [x] Sonucu göster, Uyarı göster
- [~] Bildirim göster, Sesli oku (var)
- [x] Hızlı bakış (file.preview: fotoğraf, PDF ilk sayfa, metin; diğerleri uygun uygulamada)

## D. Değişkenler ve veri
- [x] Sihirli değişkenler (çıktı adları kendi dilinde etiketlenir: Seçim, Girdi, Pil; "Eğer" koşulu cümle gibi okunur: "Seçim Kahve ise")
- [~] Metin: birleştir, böl, değiştir, eşleştir (var)
- [~] Liste/dizi, JSON/sözlük okuma (var)
- [x] Sözlük oluştur / değer ata (dict.set; okuma Veri oku ile)
- [x] Hesapla (matematik ifadesi)
- [x] Sayı biçimlendir
- [~] Tarih biçimlendir / ekle (var)
- [x] Rastgele sayı
- [x] Listeden rastgele öğe
- [x] Base64/URL kodlama, MD5/SHA-1 (Değişkeni dönüştür)

## E. Akış
- [~] Eğer / değilse, Her biri için tekrarla, Bekle, Durdur, Kısayol çalıştır (motor var)
- [x] N kez tekrarla: Her biri için + 1:N aralığı; Eğer/Her biri için/Dene eklenince kapanış adımı da otomatik eklenir
- [x] Menü dalları: Menüden seç eklenince her seçenek için bir Eğer bloğu (Seçim == seçenek) kendiliğinden eklenir
- [x] Kısayola girdi verip çıktısını alma: "Durdur ve sonucu ver" değeri, yeni "Kısayolu çalıştır" adımında "Kısayol sonucu" değişkenine gelir

## F. Web
- [x] URL aç, HTTP isteği (GET/POST/…), webhook
- [~] Web sayfası içeriği / HTML'den metin (data.read HTML var)
- [x] URL bileşenlerini al (url.parts); URL kodlama Değişkeni dönüştür içinde
- [x] Yol tarifi al (harita)

## G. Medya ve belgeler
- [~] Fotoğraf çek (sistem kamerası, Photos/); video kaydet sırada
- [~] Görseli yeniden boyutlandır ve jpg/png dönüştür; kırpma sırada
- [x] QR kod oluştur ve oku (qr.create, qr.read; ZXing core, Google servisi gerekmez; kamera için Fotoğraf çek + QR kodu oku)
- [x] Ses kaydı (audio.record: sayaçlı Bitti/Vazgeç penceresi, isteğe bağlı süre; Recordings/….m4a)
- [~] Müzik kontrolü (oynat/duraklat/sonraki var)
- [~] PDF oluştur: metinden çok sayfalı A4 (pdf.create); görselden PDF sırada
- [x] Metni çevir (text.translate; MyMemory servisi, açıklamada metnin gönderildiği yazar; çevrimdışı çeviri Google servisi gerektirdiği için yok)

## H. Cihaz
- [x] Wi-Fi, Bluetooth, Rahatsız etme, parlaklık, ses, fener, duvar kağıdı (var)
- [x] Pil seviyesini al, şarj durumu
- [x] Ağ bilgisi (tür, IP, VPN, ücretli) ve cihaz bilgisi (ad, model, Android, dil, ekran); SSID konum izni ister, sonraya
- [x] Karanlık modu aç/kapat (dark.set; Shizuku ile, Android bunu sıradan uygulamalara açmıyor)
- [ ] Ekranı kaydet / ekran görüntüsü (kısmen var)

## I. Uygulamalar
- [x] Uygulama aç, Intent gönder, SMS
- [x] E-posta oluştur, telefonla ara
- [x] WhatsApp / Telegram / SMS mesajı (message.send; mesaj hazır açılır, Gönder kullanıcıda)
- [~] Takvim etkinliği ekle (takvim uygulamasında onayla); hatırlatıcı/not sırada
- [x] Alarm ve zamanlayıcı kur
- [x] Metni paylaş (paylaşım sayfası)
- [x] Dosyayı paylaş: kısayol dosyalarından (Photos/, Files/) paylaşım menüsüyle

## J. Otomasyon tetikleyicileri
- [x] Saat, gün, konum, Wi-Fi, Bluetooth, şarj, uygulama, bildirim, NFC, USB, push (var)
- [x] Pil seviyesi eşiği tetikleyicisi (otomasyon sihirbazında "Pil şu seviyenin altına düşünce")
- [x] Otomasyonu çalıştırmadan önce sor: kartta "Önce sor"; tetiklenince Çalıştır düğmeli bildirim

## K. Paylaşım ve sesli komut
- [~] Kısayolu dosya olarak dışa/içe aktar (paketler var)
- [x] Kısayolu QR kod ya da metin kodu (KISAYOL1:…) olarak paylaş; alan taraf Kısayollar ile paylaşınca içe aktarma incelemesi açılır
- [~] Uygulama simgesine uzun basınca en yeni 4 kısayol (dinamik kısayollar; asistan bunları görebilir). Tam App Actions sırada
- [~] MacroDroid ve Tasker içe aktarma (var)

## L. Yenilik turları (liste bitince)
- Yeni Android sürüm özellikleri, kullanıcı geri bildirimi, performans, UI/UX iyileştirmeleri.
