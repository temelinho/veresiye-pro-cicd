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
