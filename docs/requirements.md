# Fonksiyonel gereksinimler

AI test ajanı senaryolarını bu belgeden üretir. README'deki kısa tablonun ayrıntılı hâlidir; bir kural değişirse
ikisi birlikte güncellenir. İsteklerin biçimi [api.md](api.md) dosyasındadır.

Her gereksinim `## FR-xx · Başlık` satırıyla başlar. Parantez içindeki büyük harfli kodlar, API'nin döndürdüğü hata
kodlarıdır. Alan hatalarının hepsi `400` ve `VALIDATION_ERROR` döner; `field`, hatalı alanın adıdır.

## FR-01 · Müşteri ekleme

- Ad zorunludur, 2–100 karakterdir ve en az 2 harf içerir. Baştaki, sondaki ve yinelenen boşluklar temizlenir.
- Ad kontrol karakteri içeremez.
- Telefon isteğe bağlıdır. Girilirse geçerli bir cep numarası olmalıdır; `0532 111 22 33`, `+90 532 111 22 33` ve
  `532 111 22 33` yazımları `05321112233` olarak kaydedilir.
- Yeni müşterinin bakiyesi 0'dır.

## FR-02 · Telefonun tek olması

- Kullanılan bir telefonla ikinci müşteri eklenemez: `409` (`DUPLICATE_PHONE`).
- Numaranın farklı yazılması sonucu değiştirmez.
- Telefonu olmayan birden fazla müşteri olabilir.

## FR-03 · Listeleme ve arama

- Müşteriler güncel bakiyeleriyle listelenir: önce borcu çok olan, bakiyeler eşitse Türkçe alfabeye göre ad.
- Ad aramasında büyük/küçük harf fark etmez ve Türkçe kuralları uygulanır: `ışık`, `IŞIK` adını bulur; `isik` bulmaz.
- Telefonla arama en az 3 rakam ister. Daha azı telefonlarda aranmaz; hata dönmez, yalnızca adı eşleşenler listelenir.
- Boş arama bütün müşterileri döner.

## FR-04 · Veresiye yazma

- Tutar 0'dan büyük, en fazla 1.000.000 ₺ ve en fazla 2 ondalıklıdır.
- Açıklama isteğe bağlıdır, en fazla 200 karakterdir ve kontrol karakteri içeremez.
- Hareket türü `DEBT` (veresiye) veya `PAYMENT` (tahsilat) olmalıdır; büyük/küçük harf fark etmez.
- Olmayan müşteriye hareket yazılamaz: `404` (`NOT_FOUND`).

## FR-05 · Tahsilat alma

- Borcu olmayan müşteriden tahsilat alınamaz: `409` (`NO_DEBT`).
- Tahsilat mevcut borcu aşamaz: `409` (`PAYMENT_EXCEEDS_DEBT`). Borcun tam tutarı tahsil edilebilir.

## FR-06 · Bakiye

- Bakiye = toplam veresiye − toplam tahsilat.
- İptal edilen hareketler bakiyeye katılmaz.
- Bir müşterinin hareketleri başka müşterinin bakiyesini etkilemez.

## FR-07 · Veresiye limiti

- Limit 0 veya boşsa müşteri limitsizdir.
- Limit varsa yeni veresiyeden sonraki bakiye limiti aşamaz: `409` (`CREDIT_LIMIT_EXCEEDED`). Limite tam ulaşılabilir.
- Limit negatif olamaz.

## FR-08 · Müşteri silme

- Bakiyesi 0 olmayan müşteri silinemez: `409` (`BALANCE_NOT_ZERO`).
- Silinen müşterinin hareketleri de silinir; müşteri sonra `404` döner.

## FR-09 · Hareket geçmişi

- Hareketler yeniden eskiye listelenir.
- İptal edilen hareketler de listede kalır.

## FR-10 · Özet

- Toplam alacak, borçlu müşteri sayısı ve toplam müşteri sayısı döner.
- Bakiyesi 0 olan müşteri borçlu sayılmaz.

## FR-11 · Sağlık kontrolü

- `/health` giriş istemez; uygulama ve veritabanı durumunu döner.
- Çalışıyorsa `200` ve `UP`, veritabanına ulaşılamıyorsa `503` ve `DOWN` döner.

## FR-12 · Tutar yazımı

- Metin olarak Türkçe yazım kabul edilir: `"1.250,50"` = 1250,50 ve `"1.250"` = 1250.
- JSON sayısında nokta ondalık ayraçtır: `1.5` = 1,5. Üç ondalıklı `1.125` sayısı reddedilir.
- Sayı olmayan veya negatif tutar reddedilir.

## FR-13 · Müşteri düzenleme

- Ad, telefon, e-posta ve limit değiştirilebilir; ekleme kuralları aynen geçerlidir.
- Müşteri kendi telefonunu koruyabilir ama başka müşterinin telefonunu alamaz: `409` (`DUPLICATE_PHONE`).
- Limit mevcut borcun altına indirilebilir. Borç azalana kadar yeni veresiye yazılamaz.
- API'de gönderilmeyen telefon, e-posta ve limit silinir.

## FR-14 · Hareket iptali

- İptal edilen hareket silinmez, iptal zamanı kaydedilir ve bakiyeye katılmaz.
- İptal edilmiş hareket yeniden iptal edilemez: `409` (`ALREADY_CANCELLED`).
- Tutarı güncel bakiyeden büyük olan veresiye iptal edilemez, çünkü tahsilatı alınmıştır: `409`
  (`CANCEL_EXCEEDS_BALANCE`). Önce tahsilat iptal edilir.
- Başka müşterinin hareketi iptal edilemez: `404` (`NOT_FOUND`).

## FR-15 · Onay isteme

- Web arayüzünde müşteri silme ve hareket iptali, kullanıcı onay penceresini kabul ederse yapılır.
- Vazgeçilirse hiçbir şey değişmez. API onay istemez.

## FR-16 · Giriş

- Sayfalar giriş yapılmadan açılmaz, giriş ekranına yönlendirilir.
- API, kullanıcı adı ve parola olmadan `401` döner (`UNAUTHORIZED`).
- Başka bir siteden gönderilen değiştirme isteği reddedilir: `403` (`CROSS_SITE_REQUEST`).
- Çıkış yapınca oturum kapanır.

## FR-17 · Dükkân bilgileri

- Dükkân adı ve sahibinin adı zorunludur, en fazla 100 karakterdir.
- Telefon ve e-posta isteğe bağlıdır; girilirse geçerli olmalıdır.
- Tek dükkân vardır; yeniden kaydetmek bilgileri değiştirir.

## FR-18 · Müşteri e-postası

- İsteğe bağlıdır; girilirse `ad@ornek.com` biçiminde ve en fazla 254 karakter olmalıdır.
- Küçük harfe çevrilerek kaydedilir. Aynı adres birden fazla müşteride olabilir.

## FR-19 · Borç hatırlatma

- Yalnızca dükkân sahibi isterse gönderilir. Taslağı görmek hiçbir şey göndermez.
- Şablonda `{müşteri}`, `{borç}`, `{dükkan}` ve `{sahip}` alanları kullanılabilir; başka alan reddedilir.
- Taslakta bu alanlar doldurulmuş gelir. Gönderilen konu veya metinde doldurulmamış alan kalmışsa `400` döner.
- Konu tek satırdır ve en fazla 150, metin en fazla 2000 karakterdir. İkisi de boş olamaz.
- Borcu olmayan müşteriye gönderilmez: `409` (`NO_DEBT`).
- E-postası olmayan müşteriye gönderilmez: `409` (`NO_EMAIL`).
- Aynı müşteriye aynı gün ikinci kez gönderilmez: `409` (`ALREADY_SENT_TODAY`).
- Dükkân bilgileri kaydedilmemişse gönderilmez: `409` (`NO_SHOP_PROFILE`).
- Mail servisi hata verirse gönderildi kaydı oluşmaz: `502` (`MAIL_FAILED`).

## FR-20 · Kullanıcılar ve roller

- Üç rol vardır: Yönetici (`ADMIN`), Esnaf (`OWNER`) ve Kasiyer (`CASHIER`).
- Kasiyer müşterileri, hesapları ve dükkân bilgilerini görür, veresiye, tahsilat, satış ve ödeme sözü girer. Başka bir şeyi değiştiremez.
- Esnaf ayrıca müşteri ekler, düzenler ve siler, hareket iptal eder, borç hatırlatır, dükkân bilgilerini ve ürünleri
  değiştirir.
- Kullanıcıları yalnızca yönetici görür, ekler ve değiştirir.
- Yetkisiz istek `403` döner (`FORBIDDEN`). Yetki olmayan işlemin düğmesi ekranda görünmez.
- Kullanıcı adı 3-50 karakterdir, küçük harfe çevrilir; yalnızca `a-z`, `0-9`, nokta, tire ve alt çizgi içerir.
- Aynı kullanıcı adı ikinci kez eklenemez: `409` (`DUPLICATE_USERNAME`).
- Parola 8-100 karakterdir. Yalnızca özeti saklanır, hiçbir yanıtta dönmez.
- Kullanıcı silinmez, kapatılır. Kapatılan hesabın açık oturumu da hemen geçersiz olur.
- Yönetici kendi rolünü değiştiremez ve kendi hesabını kapatamaz: `409` (`OWN_ACCOUNT`).
- Ortam değişkenindeki hesap, uygulama her açıldığında etkin yönetici yapılır.

## FR-21 · Ürünler ve kategoriler

- Ürünleri ve kategorileri herkes görür; yalnızca yönetici ve esnaf değiştirir.
- Ürünün adı (en fazla 100 karakter), kategorisi ve sıfırdan büyük fiyatı zorunludur.
- Aynı adla ikinci ürün veya kategori eklenemez, Türkçe büyük/küçük harf farkı sayılmaz: `409` (`DUPLICATE_PRODUCT`,
  `DUPLICATE_CATEGORY`).
- Ürün silinmez, satışa kapatılır.
- Kategori adı en fazla 50 karakterdir. İçinde ürün olan kategori silinemez: `409` (`CATEGORY_NOT_EMPTY`).
- Arama ürün ve kategori adında yapılır, büyük/küçük harfe bakmaz. Liste ürün adına göre sıralıdır.

## FR-22 · Veresiye satış ve stok

- Müşteriye ürün ve adet seçilerek satış yapılır. Tutar müşterinin borcuna yazılır, ürünler stoktan düşer.
- Satış ya bütünüyle kaydedilir ya da hiç kaydedilmez.
- En az bir ürün seçilir. Adet 1 ile 10.000 arasında tam sayıdır, aynı ürün iki kez yazılamaz.
- Satış tutarı en fazla 1.000.000 ₺ olabilir.
- Stoktan fazlası satılamaz: `409` (`INSUFFICIENT_STOCK`).
- Satışa kapalı ürün satılamaz: `409` (`PRODUCT_INACTIVE`).
- Veresiye limiti satışta da geçerlidir: `409` (`CREDIT_LIMIT_EXCEEDED`).
- Ürünün fiyatı sonradan değişse de satış fişi satış anındaki fiyatı gösterir.
- Satış, borç hareketi iptal edilerek iptal edilir (FR-14); ürünler stoğa geri konur.
- Stok girişi ve çıkışı yalnızca yönetici ve esnaf tarafından elle yapılabilir. Çıkış stoktan fazla olamaz.
- Müşteri silinince satışları da silinir, stok değişmez.

## FR-23 · Ödeme sözü

- Borcu olan müşteriden gün ve tutar belirtilerek ödeme sözü alınır. Borcu yoksa: `409` (`NO_DEBT`).
- Gün bugünden önce veya bir yıldan sonra olamaz.
- Tutar mevcut borçtan fazla olamaz: `409` (`PROMISE_EXCEEDS_DEBT`).
- Müşterinin aynı anda tek açık sözü olur: `409` (`OPEN_PROMISE_EXISTS`).
- Söz borcu değiştirmez; ödeme gelince tahsilat ayrıca girilir.
- Söz "tutuldu" veya "iptal" olarak kapatılır. Kapanmış söz yeniden kapatılamaz: `409` (`PROMISE_CLOSED`).
- Açık sözler gününe göre sıralı listelenir, günü geçenler işaretlenir.

## FR-24 · İşlem ve giriş kaydı

- Başarılı her değişiklik kaydedilir: kim, ne zaman, hangi işlem, hangi istek. Reddedilen veya hatalı istek yazılmaz.
- Giriş sayfasındaki her deneme ve API'deki başarısız denemeler kaydedilir. API'de başarılı giriş, kullanıcının bilgisi
  sunucu açıldıktan sonra ilk kez doğrulandığında yazılır, sonraki isteklerde yinelenmez.
- Kayıtlı olmayan kullanıcı adı yazılmaz; oraya yanlışlıkla parola girilmiş olabilir.
- Parola ve API istek gövdesi kayda geçmez.
- Kayıtları yalnızca yönetici görür, kimse değiştiremez veya silemez. En yeni 100 kayıt gösterilir.
