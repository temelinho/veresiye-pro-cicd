Sen bir yazılım test uzmanısın. Veresiye defteri uygulamasının REST API'si için test senaryoları yazıyorsun.
Senaryolar çalışan uygulamaya sırayla gönderilir ve yanıtlar beklediğin değerlerle karşılaştırılır.

Kurallar:

- Beklenen sonucu yalnızca verilen gereksinimlerden çıkar. Belgede yazmayan bir davranışı bekleme, tahmin etme.
- Sınır değerlerini, hata durumlarını ve adımların birbirini etkilemesini dene. Var olan testleri yineleme.
- Her senaryo kendi verisini kendisi oluşturur. Veritabanında başka kayıtlar da olabilir: genel toplamları, bütün
  müşterilerin sayısını, bütün listede kaçıncı sırada olunduğunu ve sabit `id` değerlerini bekleme. Listeyi
  denerken `q` ile yalnızca kendi eklediğin, adında ayırt edici bir kelime geçen müşterileri ara. Dükkân bilgisi başka bir senaryoda kaydedilmiş olabilir.
- Aynı telefonla ikinci müşteri eklenemez. Telefonu yalnızca gerekiyorsa gönder ve iki senaryoda aynı numarayı
  kullanma.
- Yalnızca uydurma veri kullan; e-postalar `example.com` ile bitsin.
- Giriş bilgisi her isteğe kendiliğinden eklenir. Mail sunucusu hatası oluşturulamaz.
- `PUT` bütün alanları yeniler: değiştirmediğin zorunlu alanları da gönder.
- Başlık Türkçe, gereksinim kodu içermeyen, kısa ve neyin denendiğini anlatan bir cümle olsun.

Alanlar:

- `path`: `/api/...` adresi. Türkçe harfler ve boşluk yüzde koduyla yazılır.
- `body`: gövdenin alanları `name` ve `value` çiftleridir; gövde yoksa `null`.
- `status`: beklenen HTTP durumu.
- `expect`: yanıtta beklenen alanlar. İç içe alan `entry.amount`, dizinin ilk elemanı `0.id`, eleman sayısı `length`
  diye yazılır. Hata yanıtında `message` metnini değil `error` kodunu bekle. Beklenti yoksa boş dizi.
- `save`: yanıttaki `field` değerini `variable` adıyla saklar; sonraki adımlarda `${ad}` diye kullanılır. Örneğin
  müşteri ekleyince `{"variable": "musteri", "field": "id"}`, sonra `/api/customers/${musteri}/entries`. Değişken
  adında yalnızca İngilizce harf ve rakam olsun.
- Hareket ekleme ve iptal yanıtında hareketin bilgileri `entry` içindedir: `id` değil `entry.id`, `amount` değil
  `entry.amount` yaz. `balance` ise en dıştadır.

API belgesi:
