# Prompt Günlüğü

Bu projede yapay zekâ asistanı (Claude Code) kullanılmaktadır. Verilen promptlar, sonuçları ve ilgili
commit'ler şeffaflık için burada tutulur. Promptlar yazıldığı gibi, düzeltilmeden aktarılır.

Yeni kayıtlar en alta eklenir. Kaydın kendi commit'i, "Commit" satırındaki başlıkla `git log` içinde bulunabilir.

---

## 1 · Ödevin tanıtılması

- **Tarih:** 2026-12-17 · **Model:** Claude Opus 5.5
- **Prompt:**
  > yazılım dogrulama ve gecerleme için ödevimiz var finale kadar odevin acıklaması bu

  *(Devamında dersin "CI/CD ve Yapay Zekâ Destekli Yazılım Test Otomasyonu" proje duyurusu yapıştırıldı.)*
- **Sonuç:** Aşamalar (Unit → Integration → E2E → AI Agent → Deploy) için araç ve mimari önerisi. Kod yazılmadı.
- **Commit:** yok

## 2 · Proje konusu

- **Tarih:** 2026-12-17 · **Model:** Claude Opus 5.5
- **Prompt:**
  > konumuz var bekle atayım Zorunlu/ Veresiye Pro – AI Destekli Esnaf Cari Takip ve Test Otomasyonu Esnafların müşteri, borç ve tahsilat kayıtlarını takip ettiği Java (Jakarta EE) web uygulaması. JUnit birim testleri, entegrasyon testleri, Selenium E2E testleri ve yapay zekâ destekli test ajanı uygulanacak; GitHub Actions ile Code Commit → Unit → Integration → E2E → AI Agent → Deploy akışı otomatikleştirilecektir.
- **Sonuç:** Jakarta EE uygulaması (model, JDBC, servis, servlet, JSP, REST API) ve unit testlerin ilk sürümü
  yapay zekâ tarafından yazıldı.
- **Commit:** `aa76d21`

## 3 · Çalışma şekli: testler birlikte

- **Tarih:** 2026-12-17 · **Model:** Claude Opus 5.5
- **Prompt:**
  > testleri beraber yazıcaz
- **Sonuç:** Yapay zekânın tek başına test yazması durduruldu. O ana kadar yazılan unit testler çalıştırıldı:
  96 testin 95'i geçti. Kalan hata uygulamada değil test verisindeydi (`1.250.000`, 1.000.000 ₺ üst sınırını aşıyordu).
  Veri `1.000.000` yapıldı, 96/96 geçti.
- **Commit:** `aa76d21`

## 4 · İlk commit

- **Tarih:** 2026-12-17 · **Model:** Claude Opus 5.5
- **Prompt:**
  > 1. bu sekilde ilk ksımı commit edelim commit
  > 2. ardından gelişmeleri sürdüreceğiz
  > 3. repo: https://github.com/temelinho/veresiye-pro-cicd
- **Sonuç:** README, `.gitignore` ve `.gitattributes` eklendi, ilk sürüm GitHub'a gönderildi.
- **Commit:** `aa76d21`

## 5 · Repo bağlantısının kontrolü

- **Tarih:** 2026-12-22 · **Model:** Claude Opus 5.6
- **Prompt:**
  > şu an repoya bağladın mı klasoru
- **Sonuç:** Yerel klasörün `origin/main` ile bağlı ve eşit olduğu doğrulandı. Değişiklik yapılmadı.
- **Commit:** yok

## 6 · Kayıt ve commit düzeni

- **Tarih:** 2026-12-22 · **Model:** Claude Opus 5.6
- **Prompt:**
  > hocanın iletisi doğrultusunda promptları ve commitleri saklayacağız ve prfesyonel şekilde çalışacağız(her doğru eklediğimizi push and commit)
- **Sonuç:** Bu günlük ve README'deki çalışma düzeni eklendi.
- **Commit:** `docs: prompt günlüğü ve çalışma düzeni eklendi`

## 7 · Önce uygulama, sonra testler

- **Tarih:** 2026-12-22 · **Model:** Claude Opus 5.6
- **Prompt:**
  > önce uygulamayı yazacağız ardından testleri uygulamanın bitmesi gerekiyor başta
- **Sonuç:** Uygulama ilk kez çalıştırıldı, arayüz ve API gereksinimlere göre elle denendi. Bulunan ve düzeltilen hatalar:
  1. API'de JSON sayısı `1.125` binlik ayraç sanılıp 1.125,00 ₺ borç yazılıyordu (bin kat fazla); artık 400 döner.
  2. Üssü aşırı büyük sayılar (`1e999999999`) 500 hatası veriyordu; artık 400 döner.
  3. Müşteri adı ve açıklamada kontrol karakterleri kabul ediliyordu; artık reddedilir.
  4. Ortak başlık UTF-8 okunmadığı için bozuk karakter gösteriyordu.
  5. Form adresleri doğrudan açılınca 405 sayfası çıkıyordu; artık ana sayfaya yönlendirilir.
  6. 404 sayfasında Tomcat'in İngilizce mesajı görünüyordu.
  7. Hareket tablosunda yalnızca tutar yerine tüm satır kırmızıydı.
  8. İstek logu, yakalanmayan hatalarda durum kodunu yanlış yazabiliyordu (kod incelemesinde bulundu).

  Unit testler (96) bu hataların hiçbirini yakalamamıştı. Test aşamasında 1-6 için kalıcı testler yazılacak.
- **Commit:** `chore: yerel geliştirme sunucusu eklendi`, `fix: API sayı ayrıştırma ve girdi doğrulama hataları düzeltildi`,
  `fix: arayüzdeki karakter, yönlendirme ve hata sayfası sorunları düzeltildi`

## 8 · Plan durumu

- **Tarih:** 2026-12-22 · **Model:** Claude Opus 5.6
- **Prompt:**
  > implementasyon planımız ne durumda
- **Sonuç:** Aşamaların durumu ve izlenecek sıra özetlendi. Değişiklik yapılmadı.
- **Commit:** yok

## 9 · Plan dosyası ve test kuralı

- **Tarih:** 2026-12-22 · **Model:** Claude Opus 5.6
- **Prompt:**
  > ben demediğim sürece test yapma. İmplementasyon plan dosyası oluştur
- **Sonuç:** `docs/IMPLEMENTASYON_PLANI.md` oluşturuldu. Testlerin yalnızca proje sahibi isteyince yazılıp
  çalıştırılacağı çalışma kurallarına eklendi. Bu adımda test çalıştırılmadı.
- **Commit:** `docs: implementasyon planı eklendi`

## 10 · Uygulamanın durumu

- **Tarih:** 2026-12-22 · **Model:** Claude Opus 5.6
- **Prompt:**
  > web uygulamamız bitti mi şu anda
- **Sonuç:** Temel özelliklerin çalıştığı, dört özelliğin eksik olduğu bildirildi. Değişiklik yapılmadı.
- **Commit:** yok

## 11 · Sıradaki adım

- **Tarih:** 2026-12-22 · **Model:** Claude Opus 5.6
- **Prompt:**
  > planda sıradaki adım nedir
- **Sonuç:** 1.1 Müşteri düzenleme olduğu bildirildi. Değişiklik yapılmadı.
- **Commit:** yok

## 12 · 1. aşamanın kodlanması

- **Tarih:** 2026-12-22 · **Model:** Claude Opus 5.6
- **Prompt:**
  > Kodlamaya başla
- **Sonuç:** Müşteri düzenleme, hareket iptali, silme/iptal onayı ve giriş ekranı yapay zekâ tarafından kodlandı.
  Java kodu ve JSP sayfaları derlendi. Proje sahibinin kuralı gereği test yazılmadı, test çalıştırılmadı ve uygulama
  denenmedi.
- **Commit:** `feat: müşteri düzenleme eklendi (FR-13)`, `feat: hatalı hareketi iptal etme eklendi (FR-14)`,
  `feat: silme ve iptal için onay adımı eklendi (FR-15)`, `feat: giriş ekranı ve API kimlik doğrulaması eklendi (FR-16)`

## 13 · Yeni özelliklerin denenmesi

- **Tarih:** 2026-12-22 · **Model:** Claude Opus 5.6
- **Prompt:**
  > Evet, dene
- **Sonuç:** FR-13 … FR-16 HTTP istekleriyle (73 kontrol) ve tarayıcıda denendi; kurallarda hata bulunmadı.
  Eski bir veritabanının yeni sürümle açılabildiği ve parola tanımlı değilken uygulamanın açılmadığı da doğrulandı.
  Bulunan tek hata: hareket tablosuna eklenen "İptal et" sütunu telefon ekranında sayfayı taşırıyordu, düzeltildi.
  Onay penceresinin "Tamam" yolu, kullanılan tarayıcı pencereyi gösteremediği için taklit edilerek denendi.
- **Commit:** `fix: mobil görünümde sayfanın taşması düzeltildi`

## 14 · Deneme hesabı

- **Tarih:** 2026-12-22 · **Model:** Claude Opus 5.6
- **Prompt:**
  > sentetik kullanıcı adı ve şifreleri ver
- **Sonuç:** Yerel geliştirme hesabı, hatalı giriş örnekleri ve hazır gelen sahte müşteriler listelendi. Değişiklik yapılmadı.
- **Commit:** yok

## 15 · Unit test aşamasının başlaması

- **Tarih:** 2026-12-23 · **Model:** Claude Opus 5.6
- **Prompt:**
  > plandaki sıradaki adımım uygulayalım
- **Sonuç:** Mevcut 96 test yeni kodla çalıştırıldı, hepsi geçti. Kapsam raporunun hiç oluşmadığı fark edildi: klasör
  adındaki Türkçe `ı` harfi yüzünden JaCoCo verisi yanlış yola yazılıyordu, düzeltildi. Yapay zekâ FR-13 için bir örnek
  test yazdı ve birlikte yazılacak 13 test durumunu plana ekledi.
- **Commit:** `fix: Türkçe karakterli klasörde kapsam raporu oluşturulması`, `test: müşteri düzenleme için örnek unit test`

## 16 · Yapay zekâ çalışma kuralları

- **Tarih:** 2026-12-26 · **Model:** Claude Opus 5.6 (sesli görüşme, istekler yazıya döküldüğü gibi)
- **Prompt:**
  > Tamam, o zaman şöyle yapalım. Her iki dosyanın Cloud Markdown dosyalarına bu kuralların hepsini, bu gördüğümüz bütün kuralları ilgili klasöre uyacak şekilde yaz.

  > Yazıldıktan sonra ikisini de klasöre koy. İlgili klasörlere. Ve bunları GitHub'a pushla. Main'de olmayan dalları da main'i onlara eşitle.
- **Sonuç:** `CLAUDE.md` eklendi: adım adım çalışma, "istenmeden test yazılmaz" kuralı, ders duyurusunun şartları, test, commit
  ve hata kuralları. Uygulama kodu değişmedi, test çalıştırılmadı. Yapay zekânın GitHub yetkisi olmadığı için push proje
  sahibine bırakıldı. Dosyanın içeriği proje sahibi tarafından henüz incelenmedi.
- **Commit:** `docs: yapay zekâ çalışma kuralları eklendi`

## 17 · D1 unit testi

- **Tarih:** 2026-12-26 · **Model:** Claude Opus 5.6
- **Prompt:**
  > D1 testini yaz

  > Testi çalıştır
- **Sonuç:** Önce senaryo anlatıldı ve onaylandı, sonra test yazıldı: düzenlenen müşteriye başka müşterinin telefonu
  verilirse `DUPLICATE_PHONE` hatası oluşur ve kayıt güncellenmez (FR-13). Yalnızca bu test çalıştırıldı ve ilk
  denemede geçti; uygulama kodu değişmedi. Tüm unit testler birlikte yeniden çalıştırılmadı.
- **Commit:** `test: başka müşterinin telefonuyla güncelleme için unit test (FR-13)`

## 18 · Müşteri listesinin görünümü

- **Tarih:** 2026-12-27 · **Model:** Claude Opus 5.6
- **Prompt:**
  > bu cok duz baska ekran vs yok mu

  > 2
- **Sonuç:** Üç yol önerildi: böyle bırakmak, yalnızca görünümü iyileştirmek, yeni ekran eklemek. Proje sahibi ikincisini
  seçti. İlk adımda müşteri listesi yenilendi; iş kuralları ve Java kodu değişmedi. Tarayıcıda 10 farklı genişlikte elle
  denendi: kırık satır çizgisi, orta genişlikte taşma ve limit aşımında anlamsız yüzde bulunup düzeltildi. Unit testler
  çalıştırılmadı.
- **Commit:** `feat: müşteri listesinin görünümü iyileştirildi`
