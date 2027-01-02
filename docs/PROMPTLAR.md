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

## 19 · Çalışma kararları

- **Tarih:** 2026-12-26 (kayıt 2026-12-27'de eklendi; 17. kayıttan önce verildi) · **Model:** Claude Opus 5.6
- **Prompt:**
  > Başka bir sohbette bu proje için kararlar aldık. Önce CLAUDE.md, docs/IMPLEMENTASYON_PLANI.md ve docs/PROMPTLAR.md dosyasının 16. kaydını oku.
  >
  > Kararlar:
  > - Hoca adım adım ilerleyen bir süreç istiyor. Her seferinde tek adım, sonra benim onayım.
  > - Ben istemeden test yazma ve çalıştırma. Testleri birlikte yazıyoruz: önce senaryoyu anlat, onaylarsam yaz.
  > - Paket yapısı değişmiyor, uygulamaya yeni özellik eklenmiyor.
  > - Pipeline sırası: Commit, Build, Unit, Integration, E2E, AI Agent, Deploy. Bir aşama kalırsa sonrakiler çalışmaz, deploy yapılmaz ve hata raporlanır.
  > - AI ajanının ürettiği bazı senaryoların neden pipeline'ı durdurmadığı README'de gerekçesiyle açıklanacak.
  > - Her adım onaylanınca hemen commit ve push. Biriktirip toplu göndermek yok, commit tarihleri değiştirilmez.
  > - Projede dosya veya karar değiştiren her isteğim PROMPTLAR.md dosyasına girer.
  >
  > Şu anki durum:
  > - CLAUDE.md ve 16. kayıt commit'lendi, henüz GitHub'a gönderilmedi.
  > - 97 unit test var, planlanan 13 unit test bekliyor (D1-D4, I1-I5, G1-G2, H1-H2).
  >
  > Şimdi yapman gerekenler:
  > 1. git status ve git log ile durumu doğrula.
  > 2. main dalını push et (force kullanma).
  > 3. CLAUDE.md dosyasını bana kısaca özetle.
  > 4. Şu öneriyi değerlendir: GitHub Actions'ı entegrasyon testlerinden önce, eldeki unit testlerle kurup sonraki aşamaları tek tek eklemek. Artısını ve eksisini yaz, kararı ben vereceğim.
  > 5. Sonra D1 testinin senaryosunu anlat ve dur. Ben onaylamadan test yazma.
- **Sonuç:** Bekleyen iki commit gönderildi, `CLAUDE.md` özetlendi, D1 senaryosu anlatıldı. GitHub Actions'ı şimdi yalnızca
  Build ve Unit ile kurmak önerildi; karar henüz verilmedi. README ve plandaki akışa eksik olan `Build` aşaması eklendi.
- **Commit:** `docs: yeni özellikler ve çalışma kararları kaydedildi`

## 20 · Kapsamın genişletilmesi ve dükkân bilgileri

- **Tarih:** 2026-12-27 · **Model:** Claude Opus 5.6
- **Prompt:**
  > projeyi bitirip ondan sonra mı guzelleştiemye gecsek yoksa şimdi mi

  > uygulama cok sade şu anda bunu biraz geliştirip gerkli unit testleri de ekleyelim dukkan sahibinin maili telelfonu gibi bilgileri de olsun ve oradan mail gonderebilrisn gerekirse mail apisi baglarız borc hatırlatması için

  > yap ama dukkan sahibinin isteği dogrultusunda mail atılsın mail içeriğini de dukkan sahibi belirlesin
- **Sonuç:** "Yeni özellik eklenmez" kararı proje sahibinin isteğiyle değişti; kapsam FR-17, FR-18 ve FR-19 ile sınırlandı.
  Kalan görünüm işleri Selenium testlerinden önceye bırakıldı. FR-17 kodlandı ve elle denendi: 34 HTTP kontrolü ve
  tarayıcı. Unit testleri henüz yazılmadı, mevcut unit testler çalıştırılmadı.
- **Commit:** `docs: yeni özellikler ve çalışma kararları kaydedildi`, `feat: dükkân bilgileri eklendi (FR-17)`

## 21 · Dükkân bilgilerinin unit testleri

- **Tarih:** 2026-12-27 · **Model:** Claude Opus 5.6
- **Prompt:**
  > Gönder ve testleri yaz

  > Testleri çalıştır
- **Sonuç:** Senaryolar önce anlatıldı ve onaylandı, sonra beş test metodu (15 örnek) yazıldı. Unit testlerin tamamı
  çalıştırıldı: 113 testin hepsi ilk denemede geçti, uygulama kodu değişmedi. Servis ve yardımcı sınıflarda satır
  kapsamı %91,4; hareket iptali ve giriş bilgilerinin testleri henüz yazılmadı.
- **Commit:** `test: dükkân bilgileri için unit testler (FR-17)`

## 22 · Müşteri e-postası

- **Tarih:** 2026-12-27 · **Model:** Claude Opus 5.6
- **Prompt:**
  > Gönder ve FR-18'e başla
- **Sonuç:** Müşteriye isteğe bağlı e-posta alanı eklendi: ekleme ve düzenleme formları, müşteri kartı, API ve veritabanı.
  Elle denendi: 16 HTTP kontrolü ve tarayıcı; eski veritabanının yeni sürümle açıldığı da görüldü. Yeni alan yüzünden iki
  test dosyasındaki çağrılara boş e-posta parametresi eklendi, beklenen sonuçlar değişmedi. FR-18 testleri henüz
  yazılmadı, unit testler bu değişiklikten sonra çalıştırılmadı.
- **Commit:** `feat: müşteriye e-posta alanı eklendi (FR-18)`

## 23 · Müşteri e-postasının unit testleri

- **Tarih:** 2026-12-27 · **Model:** Claude Opus 5.6
- **Prompt:**
  > Yaz, çalıştır, gönder
- **Sonuç:** Onaylanan dört senaryo (M1–M4) yazıldı ve unit testlerin tamamı çalıştırıldı: 117 testin hepsi ilk denemede
  geçti, uygulama kodu değişmedi. Servis ve yardımcı sınıflarda satır kapsamı %91,5.
- **Commit:** `test: müşteri e-postası için unit testler (FR-18)`

## 24 · Borç hatırlatma maili

- **Tarih:** 2026-12-28 · **Model:** Claude Opus 5.6
- **Prompt:**
  > sıradaki goreve geç
- **Sonuç:** FR-19 kodlandı: düzenlenebilir hatırlatma metni, gönderim ekranı, API ve gönderim kaydı. Mail servisi bağlı
  değil, gönderim taklit ediliyor. Plandaki kurallara "dükkân bilgileri kayıtlı değilse gönderilmez" kuralı eklendi.
  Elle denendi: 37 HTTP kontrolü, tarayıcı, mail servisi hatası, aynı anda sekiz istek ve ertesi gün yeniden gönderim.
  FR-19 testleri henüz yazılmadı, unit testler bu değişiklikten sonra çalıştırılmadı.
- **Commit:** `feat: borç hatırlatma maili eklendi (FR-19)`

## 25 · Borç hatırlatmasının unit testleri

- **Tarih:** 2026-12-28 · **Model:** Claude Opus 5.6
- **Prompt:**
  > Yaz, çalıştır, gönder
- **Sonuç:** Onaylanan sekiz senaryo (R1–R8) yazıldı, mail servisi taklit edildi. Unit testlerin tamamı çalıştırıldı: 125
  testin hepsi ilk denemede geçti, uygulama kodu değişmedi. Servis ve yardımcı sınıflarda satır kapsamı %91,5'ten
  %88,1'e indi, çünkü yeni eklenen kodun bir kısmının (şablon kaydetme, uzunluk sınırları, deneme gönderimi) testi yok.
- **Commit:** `test: borç hatırlatma maili için unit testler (FR-19)`

## 26 · Müşteri düzenlemenin kalan unit testleri

- **Tarih:** 2026-12-29 · **Model:** Claude Opus 5.6
- **Prompt:**
  > Yaz, çalıştır, gönder
- **Sonuç:** Onaylanan üç senaryo (D2–D4) yazıldı ve unit testlerin tamamı çalıştırıldı: 128 testin hepsi ilk denemede
  geçti, uygulama kodu değişmedi. Satır kapsamı %88,1'de kaldı, çünkü bu satırlar başka testlerle zaten çalışıyordu.
- **Commit:** `test: müşteri düzenleme için unit testler (FR-13)`

## 27 · Hareket iptalinin unit testleri

- **Tarih:** 2026-12-29 · **Model:** Claude Opus 5.6
- **Prompt:**
  > Yaz, çalıştır, gönder
- **Sonuç:** Onaylanan beş senaryo (I1–I5) yazıldı ve unit testlerin tamamı çalıştırıldı: 133 testin hepsi ilk denemede
  geçti, uygulama kodu değişmedi. `LedgerService` satır kapsamı %74'ten %94'e, toplam %88,1'den %92,2'ye çıktı.
- **Commit:** `test: hareket iptali için unit testler (FR-14)`

## 28 · Planlanan son unit testler

- **Tarih:** 2026-12-29 · **Model:** Claude Opus 5.6
- **Prompt:**
  > Yaz, çalıştır, gönder
- **Sonuç:** Onaylanan dört senaryo (G1, G2, H1, H2) 20 örnekle yazıldı ve unit testlerin tamamı çalıştırıldı: 153 testin
  hepsi ilk denemede geçti, uygulama kodu değişmedi. Servis ve yardımcı sınıflarda satır kapsamı %92,8. Unit test
  aşaması tamamlandı.
- **Commit:** `test: giriş bilgileri için unit testler (FR-16)`, `test: kontrol karakteri için unit testler (FR-01, FR-04)`

## 29 · GitHub Actions: Build ve Unit Test

- **Tarih:** 2026-12-29 · **Model:** Claude Opus 5.6
- **Prompt:**
  > hocaya gore napmamız gerek:

  (devamında dersin proje duyurusu)

  > 1 2 3 bugun yap her adımda yaptıgını pushla commit et

  1, 2 ve 3 numaralı işler: GitHub Actions, integration testler, Selenium testleri.
- **Sonuç:** Pipeline'ın ilk iki aşaması kuruldu. Test sonuçları çalışmanın özet sayfasına yazılıyor, raporlar başarısız
  çalışmada da saklanıyor. Özet betiği ve paketleme göndermeden önce yerelde denendi.
- **Commit:** `ci: pipeline'a build ve unit test aşamaları eklendi`

## 30 · Integration testler: veritabanı ve servisler

- **Tarih:** 2026-12-29 · **Model:** Claude Opus 5.6
- **Prompt:** 29. kayıttaki "1 2 3 bugun yap…" isteğinin ikinci işi.
- **Sonuç:** Gerçek H2 veritabanıyla 25 test yazıldı; her test kendi boş veritabanını kullanıyor. İlk çalıştırmada 24'ü
  geçti, 1'i hata verdi. Hata testteydi: veritabanı kesintisi, bağlantı havuzu kapatılarak yanlış taklit edilmişti.
  Beklenen sonuç değiştirilmeden kesinti ulaşılamayan bir veritabanıyla denendi, 25 testin hepsi geçti. Uygulama kodu
  değişmedi.
- **Commit:** `test: veritabanı ve servisler için integration testler`

## 31 · Integration testler: API ve web

- **Tarih:** 2026-12-29 · **Model:** Claude Opus 5.6
- **Prompt:** 29. kayıttaki "1 2 3 bugun yap…" isteğinin ikinci işi.
- **Sonuç:** Gömülü Tomcat'e gerçek HTTP istekleri gönderen 67 test yazıldı. İlk çalıştırmada 66'sı geçti, 1'i
  uygulamada gerçek bir hata buldu: yeni kaydın zamanı API yanıtında veritabanındakinden daha hassas dönüyordu, yani
  aynı kayıt iki farklı değerle görünüyordu. Test değiştirilmeden uygulama düzeltildi. 92 integration testin hepsi geçti.
- **Commit:** `fix: kayıt zamanı veritabanındaki değerle aynı dönüyor`,
  `test: API ve web sayfaları için integration testler`

## 32 · Pipeline: Integration Test aşaması

- **Tarih:** 2026-12-29 · **Model:** Claude Opus 5.6
- **Prompt:** 29. kayıttaki "1 2 3 bugun yap…" isteğinin ikinci işi.
- **Sonuç:** Integration testler, unit testlerden sonra çalışan üçüncü aşama olarak pipeline'a eklendi.
- **Commit:** `ci: pipeline'a integration test aşaması eklendi`

## 33 · Müşteri kartı, giriş ve düzenleme ekranlarının görünümü

- **Tarih:** 2026-12-29 · **Model:** Claude Opus 5.6
- **Prompt:** 29. kayıttaki "1 2 3 bugun yap…" isteğinin üçüncü işinden önce yapılması planlanan görünüm işleri.
- **Sonuç:** Yalnızca sayfa düzeni ve renkler değişti; iş kuralları ve testlerin kullanacağı `id` değerleri aynı kaldı.
  Yedi sayfada altı genişlik denendi, taşma yok. Integration testler yeniden geçti.
- **Commit:** `feat: müşteri kartı, giriş ve düzenleme ekranları yenilendi`

## 34 · Selenium testleri

- **Tarih:** 2026-12-29 · **Model:** Claude Opus 5.6
- **Prompt:** 29. kayıttaki "1 2 3 bugun yap…" isteğinin üçüncü işi.
- **Sonuç:** Page Object Model ile 9 kullanıcı senaryosu yazıldı. İlk çalıştırma, Chrome sürücüsü indirilirken süre
  dolduğu için hiç test çalışmadan bitti; ikincisinde 9 testin hepsi geçti. Hiç test bulunamazsa aşamanın başarısız
  sayılması için ayar eklendi. Ekran görüntüsü alma, bilerek bozulan geçici bir testle denendi ve test silindi.
  Ayrıca 30. kayıttaki düzeltmede yanlışlıkla çıkarılan "şema yeniden kurulabilir" kontrolü geri eklendi.
- **Commit:** `test: şemanın yeniden kurulabildiği kontrolü geri eklendi`,
  `test: Selenium ile uçtan uca kullanıcı senaryoları`

## 35 · Pipeline: E2E Test aşaması

- **Tarih:** 2026-12-29 · **Model:** Claude Opus 5.6
- **Prompt:** 29. kayıttaki "1 2 3 bugun yap…" isteğinin üçüncü işi.
- **Sonuç:** Selenium testleri, integration testlerden sonra çalışan dördüncü aşama olarak pipeline'a eklendi.
- **Commit:** `ci: pipeline'a E2E test aşaması eklendi`

## 36 · AI test ajanı: belgeler ve eksik test analizi

- **Tarih:** 2026-12-31 · **Model:** Claude Opus 5.6
- **Prompt:**
  > Evet, anlat

  > Evet, başla
- **Sonuç:** Ajanın çalışma biçimi kod yazılmadan önce anlatıldı. Ajanın okuyacağı iki belge ve LLM gerektirmeyen eksik
  test analizi yazıldı. Bütün gereksinimlerin en az bir testi olduğu için analize test seviyeleri ve hata kodları da
  eklendi. Analiz, hiçbir testte geçmeyen üç hata kodu buldu: `CROSS_SITE_REQUEST`, `MAIL_FAILED`, `NO_SHOP_PROFILE`.
  Testler elle incelenince yalnızca `NO_SHOP_PROFILE` kuralının hiç denenmediği görüldü. Diğer ikisinde davranış
  deneniyor (web'de `403`, serviste mail hatası), API'nin döndürdüğü yanıt denenmiyor. Bunların testleri ve ajanın kendi
  unit testleri henüz yazılmadı.
- **Commit:** `feat: AI test ajanına eksik test analizi eklendi`

## 37 · AI test ajanı: sabit senaryolar

- **Tarih:** 2027-01-01 · **Model:** Claude Opus 5.6
- **Prompt:**
  > ai ajana baslayalım once planımızdaki ai ajan hakkındaki bilgieri ve yapmamız gerekenleri getir

  > commit et ve basla
- **Sonuç:** Önerilen beş senaryo (FR-05, FR-07, FR-08, FR-14, FR-19) JSON olarak yazıldı; ajan bunları çalışan
  uygulamaya gerçek HTTP istekleriyle uyguluyor. Jackson bağımlılığı onay alınarak eklendi. Sağlam uygulamada 5/5 geçti.
  Kuralları bilerek bozulan geçici bir kopyada iki hatayı da buldu (yanlış kabul edilen tahsilat ve `500`) ve çıkış kodu
  1 oldu. Ajanın kendi unit testleri henüz yazılmadı.
- **Düzeltme:** AI, bilgisayarda Ollama'nın kurulu olduğunu söylemişti; kontrol edilince olmadığı görüldü. LLM için
  ücretsiz Groq önerildi, henüz karar verilmedi.
- **Commit:** `feat: AI test ajanına sabit senaryolar eklendi`

## 38 · AI test ajanı: LLM ile senaryo üretme

- **Tarih:** 2027-01-01 · **Model:** Claude Opus 5.6
- **Prompt:**
  > ajan hangi modeli kullandı ve llm için hangi modeli kullanabiliriz

  > Evet, Groq ile ilerle
- **Sonuç:** Model olarak Groq'taki ücretsiz `openai/gpt-oss-120b` seçildi; model adı, adres ve anahtar ortam
  değişkeninden okunuyor. Ajan en az test edilmiş gereksinimleri tek tek LLM'e gönderip JSON şemasına uyan
  senaryolar istiyor ve bunları çalışan uygulamada deniyor. Hata durumları sahte bir LLM sunucusuyla denendi: izinsiz adres ve ilgisiz gereksinim atlandı, dakikalık sınırda bekleyip yeniden denedi, yanlış
  beklenti yalnızca rapora yazıldı, `500` yanıtında çıkış kodu 1 oldu. Pipeline'ı durdurma kuralının gerekçesi
  README'ye yazıldı. Ajanın kendi unit testleri henüz yazılmadı.
- **İlk gerçek çalışma:** 12 senaryo üretildi, 6'sı geçti; bir istek token sınırına takıldı. Başarısız 6 senaryo elle
  incelendi, hiçbiri uygulama hatası değildi: üçünde model `entry.id` yerine `id` yazdı, birinde `PUT` gövdesinde
  zorunlu adı göndermedi, birinde diğer senaryoların kayıtlarını hesaba katmadı, birinde de ajan `"16"` metnini `16`
  sayısından farklı saydı. Ajan ve LLM'e verilen talimat düzeltildi.
- **İkinci gerçek çalışma** ("çalıştırdım, rapora bak"): 16 senaryonun 10'u geçti, hiçbir istek kesilmedi; yine uygulama
  hatası yoktu. Üç senaryo aynı telefonu kullandığı için, biri arama kelimesi yanlış yazıldığı için kaldı. FR-19'daki
  iki hata bir belge eksiğini gösterdi: gönderilen metindeki alanların doldurulmuş olması gerektiği
  `docs/requirements.md` içinde yazmıyordu, eklendi. Artık her gereksinime ayrı telefonlar veriliyor.
- **Commit:** `feat: AI test ajanı LLM ile senaryo üretiyor`

## 39 · AI test ajanı: başarısız senaryoları yorumlatma

- **Tarih:** 2027-01-01 · **Model:** Claude Opus 5.6
- **Prompt:**
  > Evet, başla
- **Sonuç:** Başarısız senaryolar gereksinim, istek, yanıt ve uygulama loguyla LLM'e gönderiliyor; LLM her biri için
  "uygulama hatası", "senaryo hatası", "belge eksiği" veya "belirsiz" kararı verip nedenini ve önerisini rapora
  yazıyor. Karar pipeline'ı etkilemiyor. Kuralları bilerek bozulan kopya ve sahte bir LLM sunucusuyla denendi: `500`
  hatasının log satırları isteğe eklendi, LLM yanıt vermeyince rapor yine yazıldı ve çıkış kodu 1 kaldı.
- **Gerçek çalışma** ("girdim komutları bekliyorum"): 12 senaryonun 10'u geçti, iki istek yanıtsız kaldı. Kalan iki
  senaryonun yorumu elle kontrol edildi: biri doğruydu (senaryo hatası). Diğerinde LLM yanlış olarak "uygulama hatası"
  dedi; iki rakamla telefon aramanın hata dönmediği belgede yazmıyordu. Belge ve yorum talimatı düzeltildi. Groq'un
  hata mesajı hesabın kuruluş kimliğini rapora taşıdığı için bu kimlikler artık gizleniyor.
- **Commit:** `feat: AI test ajanı başarısız senaryoları yorumluyor`

## 40 · AI test ajanının unit testleri

- **Tarih:** 2027-01-01 · **Model:** Claude Opus 5.6
- **Prompt:**
  > agent ile olan işleri basla ve bitir her adımda commit ve push yap
- **Sonuç:** Ajan için 37 unit test yazıldı ve hepsi geçti; pipeline'ın Unit Test aşamasına eklendi. Testler LLM'e
  bağlanmıyor, yerel bir sahte sunucu kullanıyor. Testlerin hatayı yakaladığı, geçici bir kopyada kod yedi yerinden
  bilerek bozularak denendi. Ajana test için JUnit ve AssertJ eklendi; sürümler ana projeyle aynı.
- **Commit:** `test: AI test ajanının unit testleri eklendi`

## 41 · Pipeline: AI Agent Test aşaması

- **Tarih:** 2027-01-01 · **Model:** Claude Opus 5.6
- **Prompt:** 40. kayıttaki "agent ile olan işleri basla ve bitir…" isteği.
- **Sonuç:** Ajan, E2E testlerinden sonra çalışan beşinci aşama olarak pipeline'a eklendi. Aşama uygulamayı örnek
  kayıtsız açıyor, ajanı çalıştırıyor, raporu özet sayfasına yazıyor ve uygulama loguyla birlikte saklıyor. Groq anahtarı
  repoya yazılmadı; `LLM_API_KEY` adlı GitHub Secret'tan okunuyor, yoksa yalnızca sabit senaryolar çalışıyor.
- **Commit:** `ci: pipeline'a AI Agent Test aşaması eklendi`

## 42 · AI test ajanının GitHub'daki ilk LLM'li çalışması

- **Tarih:** 2027-01-01 · **Model:** Claude Opus 5.6 (ajanın içinde `openai/gpt-oss-120b`)
- **Prompt:**
  > ekledim, sonucu takip et
- **Sonuç:** Pipeline'ın beş aşaması da geçti. Sabit senaryolar 5/5, LLM senaryoları 12/16. Kalan dördü elle incelendi,
  hiçbiri uygulama hatası değildi. LLM'in yorumlarından ikisi doğru, ikisi yanlıştı: belgede `"1.250"` = 1250 yazdığı
  hâlde `"1.125"` metninin 1125 sayılmasına ve `Ayşe05` aramasının boş dönmesine "uygulama hatası" dedi. Bu örnek
  README'ye eklendi; plandaki 6. aşama tamamlandı.
- **Commit:** `docs: AI test ajanı aşaması planda tamamlandı olarak işaretlendi`

## 43 · HTTPS için güvenli oturum çerezi

- **Tarih:** 2027-01-01 · **Model:** Claude Opus 5.6
- **Prompt:**
  > Deploy aşamasına Dockerfile ile başla ve ardından deploy işini bitir
- **Sonuç:** `VERESIYE_SECURE_COOKIE=true` iken oturum çerezi `Secure` olarak işaretleniyor. Ayar açık ve kapalıyken
  yanıt başlığına bakılarak denendi. JUnit testi yazılmadı.
- **Commit:** `feat: oturum çerezi HTTPS için güvenli işaretlenebiliyor`

## 44 · Dockerfile

- **Tarih:** 2027-01-01 · **Model:** Claude Opus 5.6
- **Prompt:** 43. kayıttaki istek.
- **Sonuç:** WAR, Tomcat 10.1 imajıyla paketleniyor; uygulama root yetkisi olmadan çalışıyor ve sürümü `/health`
  yanıtında görünüyor. Bilgisayarda Docker kapalı olduğu için imaj yerelde üretilmedi; pipeline'da deneniyor.
- **Commit:** `feat: uygulama Docker imajı olarak paketleniyor`

## 45 · Pipeline: Deploy aşaması

- **Tarih:** 2027-01-01 · **Model:** Claude Opus 5.6
- **Prompt:** 43. kayıttaki istek.
- **Sonuç:** Pipeline'a altıncı aşama eklendi: test edilen WAR'dan imaj üretiliyor, 512 MB bellekle deneniyor, GitHub
  Container Registry'ye ve Render'a gönderiliyor, canlı sürüm `/health` ile doğrulanıyor. Gönderme betiği sahte bir
  Render sunucusuyla denendi: yeni sürümü bekledi, yanlış anahtarda başarısız oldu. Render hesabını kullanıcı açacak.
- **Commit:** `ci: pipeline'a Deploy aşaması eklendi`

## 46 · Canlı yayın: Render yerine Vercel

- **Tarih:** 2027-01-01 · **Model:** Claude Opus 5.6
- **Prompt:**
  > dockerı actım, render yerine vercel kullanıcaz
- **Sonuç:** Vercel'in belgelerinden Docker imajı çalıştırabildiği (beta) doğrulandı ve Deploy aşaması Vercel'e çevrildi.
  İmaj bu kez yerelde de üretilip 512 MB bellekle denendi; 3 saniyede açıldı, logdaki zararsız klasör hatası giderildi.
  Vercel projesi, testleri beklemeden yayın yapmasın diye GitHub'a bağlanmadı. Verilerin bellekte tutulmasının
  canlı sürüme etkisi README'ye yazıldı.
- **Commit:** `ci: canlı yayın Vercel'e taşındı`

## 47 · Teslim hazırlığı

- **Tarih:** 2027-01-01 · **Model:** Claude Opus 5.6
- **Prompt:**
  > vercel tokeni değiştirdim devam et tüm kalan detayları bitir
- **Sonuç:** Deploy aşaması yeniden çalıştırıldı ama Vercel anahtarı geçersiz bulduğu için yine durdu; GitHub'daki
  değerin değişmediği görüldü. Uygulama bu yüzden şimdilik yerelden yayımlanmış durumda. Beklerken README'ye canlı adres
  ve ekran görüntüleri eklendi, sunum akışı yazıldı, prompt günlüğündeki commit başlıkları kontrol edildi.
- **Commit:** `docs: README'ye canlı adres ve ekran görüntüleri, sunum akışı eklendi`

## 48 · Bozuk testin pipeline'ı durdurduğunun gösterilmesi

- **Tarih:** 2027-01-01 · **Model:** Claude Opus 5.6
- **Prompt:** 47. kayıttaki istek.
- **Sonuç:** `MoneyTest` içindeki bir beklenen değer bilerek bozuldu. [Pipeline](https://github.com/temelinho/veresiye-pro-cicd/actions/runs/53193246772)
  Unit Test aşamasında durdu, sonraki dört aşama çalışmadı ve canlı sürüm değişmedi. Test ardından düzeltildi.
- **Commit:** `test: pipeline'ın durduğunu göstermek için bir test bilerek bozuldu`,
  `test: bilerek bozulan test düzeltildi`, `docs: bozuk test denemesinin sonucu belgelere eklendi`

## 49 · Gerçek mail servisi

- **Tarih:** 2027-01-02 · **Model:** Claude Opus 5.6
- **Prompt:**
  > mail servisini de halledelim ardından diğerini yapariz
- **Sonuç:** Hatırlatma mailleri için Brevo göndericisi eklendi; yeni kütüphane gerekmedi. Anahtar ve gönderen adresi
  ortam değişkeninden okunur, tanımlı değilse deneme modu sürer. Sahte bir servisle denendi: istek içeriği ve Türkçe
  karakterler doğru, servis hatasında kayıt oluşturmayan hata fırlatılıyor. Testlerin gerçek mail göndermesi `pom.xml`
  içinde engellendi. Brevo ile gerçek gönderim henüz denenmedi; hesabı kullanıcı açacak.
- **Commit:** `feat: hatırlatma mailleri Brevo ile gönderiliyor`

## 50 · Mail servisi: Brevo yerine Resend

- **Tarih:** 2027-01-02 · **Model:** Claude Opus 5.6
- **Prompt:**
  > yazılım şirketi projemizde kullandıgımız mail sunucusunu kullanabiliriz bak ona nu dediğinle kıyasla

  > Resend'e çevir
- **Sonuç:** İki servis karşılaştırıldı; doğrulanmış alan adı hazır olduğu için Resend seçildi ve Brevo kodu kaldırıldı.
  Sahte bir servisle yeniden denendi. Resend ile gerçek gönderim henüz denenmedi.
- **Commit:** `feat: mail servisi Brevo yerine Resend oldu`

## 51 · Hocanın ek şartları: roller, 15 tablo ve çoklu ajan

- **Tarih:** 2027-01-02 · **Model:** Claude Opus 5.6
- **Prompt:** Hocanın notu yapıştırılıp soruldu:
  > zorunlu değil pdd ama jacoco eklenecek. nereye konumlanacagi bize kalmis. ci cd süreclerini yapmak temel amac, o sürecte sırayla ilerleniyor jenkinsta herhangi bir sürecte bir sıkıntı varsa duracak sorun yoksa devam edecek birim test icin en az 30 test, entegrasyon 15 20 test, end to end icin her bir sayfa icin yazilmali test selenium ile, en az 15 tabloluk veri tabanı olan en az 2 3 rol olan coklu yetki düzeyinin oldugu bir proje olacak. ai agent test yapay zeka agent yazmamız isteniyor bu asamaya gelene kadar testler icerinde cover etmedigimiz testler varsa (jacoco cıktısına göre de yailabilir) tespit etmek tespit edilenlerin test metodlarını kendi code basenine ekleyecek. bi sonraki asamada pipline tekrar tekrar calistirildiginda agentın ekledigi kodlar da calissin. agent icinde de tutabilirz. api key bulma konusunda da free llm bulabiliriz. o şekilde kullanabilirsiniz. deploy asamasi da local de olabilir ya da claudda deploy edin size kalmis.

  > bu var mı bizde ne diyor burada

  > veritabanı tablosu 5 tane mi bizde, bir de hoca birden fazla ajan olursa ekstra puan vericem dedi,

  > 4 ajanın hepsi groq mu olacak yoksa gemini de bağlayalım mı

  > Güncelle ve başla
- **Sonuç:** Şartlar projeyle karşılaştırıldı: tablo sayısı, roller ve ajanın test kodu yazması eksikti. Plana 9. ve 10.
  aşama eklendi; "yeni özellik eklenmez" ve "ajan kod yazmaz" kuralları bu şartlara göre değiştirildi.
- **Commit:** `docs: plan hocanın ek şartlarına göre güncellendi`

## 52 · Kullanıcılar ve roller (FR-20)

- **Tarih:** 2027-01-02 · **Model:** Claude Opus 5.6
- **Prompt:** 51 numaralı kayıttaki istek:
  > Güncelle ve başla
- **Sonuç:** Yönetici, esnaf ve kasiyer rolleri, kullanıcı yönetimi ekranı ve API'si eklendi; veritabanı 8 tablo oldu.
  Yetkiler tek yerde denetlenir, listede olmayan değiştirme istekleri reddedilir. Üç rolle sayfalar ve API yerelde elle
  denendi: izinli işlemler çalıştı, izinsizler `403` döndü. Bu özelliğin testleri henüz yazılmadı.
- **Commit:** `feat: kullanıcılar ve roller eklendi (FR-20)`

## 53 · Ürünler ve kategoriler (FR-21)

- **Tarih:** 2027-01-02 · **Model:** Claude Opus 5.6
- **Prompt:** "Ürünler ve kategorilere başlayayım mı?" sorusuna:
  > Evet, başla
- **Sonuç:** `category` ve `product` tabloları, ürünler sayfası ve API'si eklendi; veritabanı 10 tablo oldu. Kurallar ve rol
  yetkileri yerelde elle denendi. Bu özelliğin testleri henüz yazılmadı.
- **Commit:** `feat: ürünler ve kategoriler eklendi (FR-21)`

## 54 · Veresiye satış ve stok (FR-22)

- **Tarih:** 2027-01-02 · **Model:** Claude Opus 5.6
- **Prompt:** "Veresiye satış ve stok adımına başlayayım mı?" sorusuna:
  > Evet, başla
- **Sonuç:** `sale`, `sale_item` ve `stock_movement` tabloları, satış, satış fişi ve stok sayfaları ile API'si eklendi;
  veritabanı 13 tablo oldu. Yerelde elle denendi: satış borcu ve stoğu birlikte değiştirdi, iptal stoğu geri koydu, aynı
  anda yapılan 8 satışta stok eksiye düşmedi. Bu özelliğin testleri henüz yazılmadı.
- **Commit:** `feat: veresiye satış ve stok takibi eklendi (FR-22)`

## 55 · Ödeme sözü (FR-23)

- **Tarih:** 2027-01-02 · **Model:** Claude Opus 5.6
- **Prompt:** Kalan iki iş (ödeme sözü; işlem ve giriş kaydı) sayıldıktan sonra:
  > kalan işleri başla ve bitir
- **Sonuç:** `payment_promise` tablosu, iki sayfa ve API eklendi; veritabanı 14 tablo oldu. Kurallar yerelde elle denendi;
  günü geçen söz, kaydın tarihi geçici veritabanında geriye alınarak denendi. Testleri henüz yazılmadı.
- **Commit:** `feat: ödeme sözü eklendi (FR-23)`

## 56 · İşlem ve giriş kaydı (FR-24)

- **Tarih:** 2027-01-02 · **Model:** Claude Opus 5.6
- **Prompt:** 55 numaralı kayıttaki istek:
  > kalan işleri başla ve bitir
- **Sonuç:** `audit_log` ve `login_log` tabloları, işlem kaydı sayfası ve API'si eklendi; veritabanı 16 tablo oldu. Yerelde
  elle denendi: yalnızca başarılı işlemler yazıldı, parola kayda geçmedi, önceki sürümün veritabanı sorunsuz açıldı.
  Aşama 9 için geriye FR-20 ile FR-24 arasındaki özelliklerin testleri kaldı.
- **Commit:** `feat: işlem ve giriş kaydı eklendi (FR-24)`
