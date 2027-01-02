# 📒 Veresiye Pro – AI Destekli Esnaf Cari Takip ve Test Otomasyonu

[![CI/CD](https://github.com/temelinho/veresiye-pro-cicd/actions/workflows/ci-cd.yml/badge.svg)](https://github.com/temelinho/veresiye-pro-cicd/actions/workflows/ci-cd.yml)

Esnafların müşteri, borç (veresiye) ve tahsilat kayıtlarını takip ettiği **Java (Jakarta EE)** web uygulaması.
Proje, Yazılım Doğrulama ve Geçerleme dersi kapsamında uçtan uca bir CI/CD ve test otomasyonu altyapısı kurmayı hedefler:

```
Code Commit → Build → Unit Test → Integration Test → E2E Test → AI Agent Test → Deploy
```

**Canlı sürüm:** https://veresiye-pro.vercel.app · sürüm bilgisi: [`/health`](https://veresiye-pro.vercel.app/health)

| Müşteri listesi | Müşteri hesabı |
|---|---|
| ![Müşteri listesi, toplam alacak ve yeni müşteri formu](docs/images/musteriler.jpg) | ![Bir müşterinin bakiyesi, limiti ve hesap hareketleri](docs/images/musteri-hesabi.jpg) |

Sunum akışı: [docs/SUNUM.md](docs/SUNUM.md)

## Teknolojiler

| Katman | Araç |
|---|---|
| Uygulama | Jakarta EE 10 (Servlet 6, JSP/JSTL), Tomcat 10.1, Java 17 |
| Veritabanı | H2 + JDBC |
| Unit test | JUnit 5, Mockito, AssertJ, JaCoCo |
| Integration test | JUnit 5 + gerçek H2 veritabanı + gömülü Tomcat |
| E2E test | Selenium WebDriver (headless Chrome) |
| AI Agent test | Ücretsiz LLM (Groq / Gemini) veya yerel Ollama |
| CI/CD | GitHub Actions, Docker |

## Fonksiyonel gereksinimler

Kuralların ayrıntısı [docs/requirements.md](docs/requirements.md) dosyasındadır.

| Kod | Gereksinim |
|---|---|
| FR-01 | Müşteri ekleme: ad zorunlu (2–100 karakter), telefon isteğe bağlı ama girilirse geçerli cep numarası (05XXXXXXXXX biçimine normalleştirilir) |
| FR-02 | Aynı telefon numarasıyla ikinci müşteri eklenemez |
| FR-03 | Müşteri listesi güncel bakiyeyle gösterilir; ad (Türkçe harf duyarsız) veya telefonla aranabilir |
| FR-04 | Veresiye (borç) yazma: tutar > 0, en fazla 2 ondalık, en fazla 1.000.000 ₺; açıklama en fazla 200 karakter |
| FR-05 | Tahsilat: borcu olmayan müşteriden tahsilat alınamaz, tahsilat mevcut borcu aşamaz |
| FR-06 | Bakiye = toplam borç − toplam tahsilat (iptal edilen hareketler sayılmaz) |
| FR-07 | Veresiye limiti tanımlıysa (0 = limitsiz) bakiye limiti aşamaz |
| FR-08 | Bakiyesi sıfır olmayan müşteri silinemez |
| FR-09 | Hareket geçmişi yeniden eskiye listelenir |
| FR-10 | Özet: toplam alacak, borçlu müşteri sayısı, toplam müşteri sayısı |
| FR-11 | `/health` uç noktası uygulama ve veritabanı durumunu döner |
| FR-12 | Tutarlar Türkçe yazımla girilebilir (`1.250,50`) |
| FR-13 | Müşterinin adı, telefonu ve limiti düzenlenebilir; başka müşterinin numarası verilemez, limit mevcut borcun altına indirilebilir |
| FR-14 | Hatalı hareket iptal edilebilir: kayıt silinmez, bakiyeye katılmaz; tahsilatı alınmış veresiye, tahsilat iptal edilmeden iptal edilemez |
| FR-15 | Müşteri silme ve hareket iptali, kullanıcı onayladıktan sonra yapılır |
| FR-16 | Sayfalar giriş yapılmadan, API kimlik doğrulaması olmadan kullanılamaz; `/health` herkese açıktır |
| FR-17 | Dükkân bilgileri kaydedilir: dükkân ve sahip adı zorunlu (en fazla 100 karakter), cep telefonu ve e-posta isteğe bağlı ama girilirse geçerli olmalı |
| FR-18 | Müşteriye isteğe bağlı e-posta adresi kaydedilir; girilirse geçerli olmalı |
| FR-19 | Borç hatırlatma maili yalnızca dükkân sahibi isterse gönderilir; metni dükkân sahibi belirler ve göndermeden önce görüp değiştirebilir. Borcu veya e-postası olmayan müşteriye ve aynı müşteriye aynı gün ikinci kez gönderilmez; başarısız gönderim kaydedilmez |
| FR-20 | Yönetici, esnaf ve kasiyer rolleri vardır; herkes yalnızca rolünün izin verdiği işlemi yapabilir, kullanıcıları yönetici yönetir |
| FR-21 | Ürünler kategorileri ve fiyatlarıyla kaydedilir, aranır ve satışa kapatılabilir; içinde ürün olan kategori silinemez |
| FR-22 | Müşteriye ürün seçilerek veresiye satış yapılır: tutar borca yazılır, stok düşer; stoktan fazlası satılamaz, satış iptal edilince ürünler stoğa döner |
| FR-23 | Borçlu müşteriden gün ve tutarla ödeme sözü alınır; günü geçen sözler işaretlenir |
| FR-24 | Başarılı değişiklikler ve giriş denemeleri kaydedilir, yalnızca yönetici görür; parola kayda geçmez |

Mailler [Resend](https://resend.com) üzerinden gönderilir. `VERESIYE_MAIL_API_KEY` ve `VERESIYE_MAIL_FROM` tanımlı
değilse uygulama deneme modunda çalışır: hatırlatma kaydedilir ama gerçek mail gönderilmez, ekranlar da bunu açıkça
belirtir. Testler bu ayarlar tanımlı olsa bile gerçek mail göndermez.

## REST API

İstek ve yanıt örnekleri [docs/api.md](docs/api.md) dosyasındadır.

| Metot | Yol | Açıklama |
|---|---|---|
| GET | `/api/customers?q=` | Müşteriler ve bakiyeleri |
| POST | `/api/customers` | Yeni müşteri `{fullName, phone, email, creditLimit}` |
| GET | `/api/customers/{id}` | Müşteri hesabı |
| PUT | `/api/customers/{id}` | Müşteriyi güncelle `{fullName, phone, email, creditLimit}`; gönderilmeyen telefon, e-posta ve limit silinir |
| DELETE | `/api/customers/{id}` | Müşteriyi sil (bakiye 0 ise) |
| GET | `/api/customers/{id}/entries` | Hareket geçmişi |
| POST | `/api/customers/{id}/entries` | Veresiye / tahsilat `{type: DEBT\|PAYMENT, amount, description}` |
| POST | `/api/customers/{id}/entries/{entryId}/cancel` | Hareketi iptal et |
| GET | `/api/customers/{id}/reminder-draft` | Gönderilecek hatırlatma maili; hiçbir şey göndermez |
| GET | `/api/customers/{id}/reminders` | Gönderilmiş hatırlatmalar |
| POST | `/api/customers/{id}/reminders` | Hatırlatma gönder `{subject, body}` |
| GET | `/api/summary` | Toplam alacak özeti |
| GET | `/api/shop` | Dükkân bilgileri; henüz girilmemişse alanlar `null` |
| PUT | `/api/shop` | Dükkân bilgilerini değiştir `{shopName, ownerName, phone, email}` |
| GET | `/api/reminder-template` | Hatırlatma metni |
| PUT | `/api/reminder-template` | Hatırlatma metnini değiştir `{subject, body}`; `{müşteri}`, `{borç}`, `{dükkan}`, `{sahip}` alanları kendiliğinden doldurulur |
| GET | `/api/categories` | Kategoriler |
| POST | `/api/categories` | Yeni kategori `{name}` |
| DELETE | `/api/categories/{id}` | Boş kategoriyi sil |
| GET | `/api/products?q=` | Ürünler |
| POST | `/api/products` | Yeni ürün `{name, categoryId, price}` |
| GET | `/api/products/{id}` | Ürün |
| PUT | `/api/products/{id}` | Ürünü değiştir `{name, categoryId, price, active}` |
| GET | `/api/products/{id}/stock` | Stok hareketleri |
| POST | `/api/products/{id}/stock` | Stok girişi veya çıkışı `{type: IN\|OUT, quantity}` |
| GET | `/api/customers/{id}/sales` | Müşterinin satışları |
| POST | `/api/customers/{id}/sales` | Veresiye satış `{items: [{productId, quantity}]}` |
| GET | `/api/sales/{id}` | Satış |
| GET | `/api/promises` | Açık ödeme sözleri |
| POST | `/api/promises/{id}/close` | Sözü kapat `{status: KEPT\|CANCELLED}` |
| GET | `/api/customers/{id}/promises` | Müşterinin ödeme sözleri |
| POST | `/api/customers/{id}/promises` | Ödeme sözü al `{dueDate, amount}` |
| GET | `/api/audit-log` | Son işlemler |
| GET | `/api/login-log` | Son giriş denemeleri |
| GET | `/api/me` | Giriş yapan kullanıcı ve yetkileri |
| GET | `/api/users` | Kullanıcılar |
| POST | `/api/users` | Yeni kullanıcı `{username, fullName, password, role}` |
| PUT | `/api/users/{id}` | Kullanıcıyı değiştir `{fullName, role, active, password}` |
| GET | `/health` | Sağlık kontrolü |

API, HTTP Basic ile aynı kullanıcı adı ve parolayı ister (`/health` hariç).

Hata kodları: `401` kimlik doğrulama gerekli, `403` yetki yok, `400` geçersiz girdi, `404` kayıt yok, `409` iş kuralı ihlali (ör. `PAYMENT_EXCEEDS_DEBT`), `502` mail servisi gönderemedi.

## Çalıştırma

Gereksinim: JDK 17. Maven kurulu olmasına gerek yok (Maven Wrapper).

```powershell
.\mvnw.cmd test-compile exec:java   # http://localhost:8080 (örnek kayıtlarla açılır)
.\mvnw.cmd test        # unit testler
.\mvnw.cmd verify -DskipUnitTests=true   # integration testler
.\mvnw.cmd verify -Pe2e -DskipUnitTests=true   # Selenium testleri (Chrome gerekir)
.\mvnw.cmd package     # WAR üretir: target/veresiye-pro.war
```

Yerel sunucunun giriş bilgileri: `esnaf` / `gelistirme` (yalnızca geliştirme için).

| Ortam değişkeni | Anlamı |
|---|---|
| `VERESIYE_PASSWORD` | Yönetici parolası. Zorunlu, tanımlı değilse uygulama açılmaz (yerel sunucu hariç) |
| `VERESIYE_USER` | Yönetici kullanıcı adı, varsayılan `esnaf` |
| `VERESIYE_DB_URL` | Veritabanı adresi, varsayılan bellek içi |
| `VERESIYE_SEED_DEMO` | `true` ise boş veritabanına örnek kayıt ekler |
| `VERESIYE_MAIL_API_KEY` | Resend API anahtarı; gizlidir, koda veya repoya yazılmaz |
| `VERESIYE_MAIL_FROM` | Resend'de doğrulanmış alan adındaki gönderen adresi; yalnızca adres, ör. `veresiye@alanadi.com` |
| `VERESIYE_SECURE_COOKIE` | `true` ise oturum çerezi yalnızca HTTPS ile gönderilir; Docker imajında açıktır |

Selenium testlerini tarayıcıyı görerek izlemek için komuta `"-Dheadless=false"` eklenir. Başarısız testin ekran görüntüsü
`target/e2e-screenshots` klasörüne kaydedilir.

Port değiştirmek için `"-Dport=8090"` eklenir. Veriler varsayılan olarak bellekte tutulur ve uygulama kapanınca
silinir. Kalıcı olması için `VERESIYE_DB_URL` ortam değişkenine bir dosya adresi verilir
(ör. `jdbc:h2:file:./data/veresiye`).

Docker ile açmak için önce WAR üretilir:

```powershell
.\mvnw.cmd package "-DskipUnitTests=true"
docker build -t veresiye-pro .
docker run --rm -p 8080:8080 -e VERESIYE_PASSWORD=parolan -e VERESIYE_SEED_DEMO=true veresiye-pro
```

## CI/CD pipeline

`main` dalına yapılan her push ve her pull request [GitHub Actions](.github/workflows/ci-cd.yml) üzerinde kendiliğinden denenir.
Her aşama bir öncekine bağlıdır: biri başarısız olursa sonrakiler çalışmaz.

| Aşama | Ne yapar | Sakladığı rapor |
|---|---|---|
| 1 · Build | Derler, WAR üretir | `veresiye-pro-war` |
| 2 · Unit Test | `*Test` sınıflarını çalıştırır | `unit-test-raporu` (JUnit ve JaCoCo) |
| 3 · Integration Test | `*IT` sınıflarını gerçek H2 ve gömülü Tomcat ile çalıştırır | `integration-test-raporu` |
| 4 · E2E Test | `*E2E` sınıflarını headless Chrome ile çalıştırır | `e2e-test-raporu` (başarısız testlerin ekran görüntüleriyle) |
| 5 · AI Agent Test | Uygulamayı açar, [AI test ajanını](#ai-test-ajanı) çalıştırır | `ai-agent-raporu` (ajanın raporu ve uygulama logu) |
| 6 · Deploy | Yalnızca `main` dalında: test edilen WAR'dan Docker imajı üretir, dener, GitHub Container Registry'ye ve Vercel'e gönderir | - |

Test sayıları ve başarısız testlerin hata mesajları, çalışmanın özet sayfasında görünür; AI ajanının raporu da
oradadır. Ajanın LLM anahtarı `LLM_API_KEY` adlı GitHub Secret'tan okunur.

**Örnek:** `MoneyTest` içindeki bir beklenen değer bilerek yanlış yazıldı.
[Bu çalışmada](https://github.com/temelinho/veresiye-pro-cicd/actions/runs/53193246772) Unit Test aşaması başarısız
oldu; Integration, E2E, AI Agent ve Deploy çalışmadı, canlı sürüm değişmedi. Test sonraki commit'te düzeltildi.

### Deploy

Uygulama [Vercel](https://vercel.com/docs/functions/runtimes/container) üzerinde Docker imajı olarak çalışır. Önceki
aşamalardan biri başarısız olursa bu aşama hiç çalışmaz. Vercel projesi GitHub'a bilerek bağlanmamıştır; bağlansaydı her
push'u testleri beklemeden yayımlardı.

İmaj önce 512 MB bellekle açılıp denenir. Vercel'e gönderildikten sonra canlı adresin `/health` yanıtında yeni commit
numarası görünene kadar beklenir; görünmezse aşama başarısız olur.

| Ayar | Yeri | İçerik |
|---|---|---|
| `VERCEL_TOKEN` | GitHub Secret | Vercel erişim anahtarı; yoksa canlıya gönderilmez, uyarı yazılır |
| `VERESIYE_PASSWORD` | Vercel ortam değişkeni (secret) | Canlı uygulamanın giriş parolası |
| `PORT`, `VERESIYE_SEED_DEMO` | Vercel ortam değişkeni | `8080` ve `true` |

Canlı sürüm bir demodur: veriler bellekte tutulur. Vercel kullanılmayan uygulamayı yaklaşık 5 dakika sonra kapatır;
yeniden açılınca yalnızca örnek kayıtlar gelir ve yeniden giriş yapmak gerekir.

## AI test ajanı

`ai-agent/` klasöründeki ayrı bir Java programıdır, WAR dosyasına girmez.
Şunları yapar ve sonucu `ai-agent/target/ajan-raporu.md` dosyasına yazar:

- Gereksinimleri mevcut testlerle karşılaştırıp eksikleri bulur.
- [Sabit senaryoları](ai-agent/src/main/resources/sabit-senaryolar.json) çalışan uygulamada dener. Biri başarısız olursa
  veya uygulamaya ulaşılamazsa çıkış kodu 1 olur.
- Gereksinimleri bir LLM'e verip yeni senaryolar ürettirir ve bunları da çalışan uygulamada dener. En az test edilmiş
  gereksinimlerden başlar. LLM kod değil veri üretir; izin verilen API adresleri dışına istek gönderilemez.
- Başarısız senaryoları LLM'e yorumlatır: uygulama hatası mı, senaryo hatası mı, belge eksiği mi? Yorum yalnızca
  incelemeye yardım eder, pipeline'ın durup durmayacağını etkilemez.

Önce uygulama örnek kayıtsız açılır, sonra ikinci bir pencerede ajan çalıştırılır:

```powershell
.\mvnw.cmd test-compile exec:java "-Dseed=false"
```

```powershell
.\mvnw.cmd -q -f ai-agent/pom.xml compile exec:java
```

Ajan kayıt ekleyip sildiği için yalnızca `localhost` adresindeki uygulamaya bağlanır. Başka port için `AGENT_BASE_URL`
ortam değişkeni kullanılır. Dükkân bilgisi kaydedilmiş bir uygulamada FR-19 senaryosu başarısız olur; ajan için
uygulama her seferinde yeniden açılır.

Ajanın kendi unit testleri LLM'e bağlanmaz, yerel bir sahte sunucu kullanır:

```powershell
.\mvnw.cmd -f ai-agent/pom.xml test
```

### LLM ayarları

Varsayılan model, Groq'un ücretsiz planındaki `openai/gpt-oss-120b` modelidir. [Groq Console](https://console.groq.com/keys)
üzerinden alınan anahtar koda veya repoya yazılmaz; ajanın çalışacağı pencerede sorularak ortam değişkenine konur:

```powershell
$env:LLM_API_KEY = [Net.NetworkCredential]::new("", (Read-Host "Groq anahtarı" -AsSecureString)).Password
```

| Değişken | Varsayılan |
|---|---|
| `LLM_API_KEY` | yok; tanımlı değilse yalnızca sabit senaryolar çalışır |
| `LLM_MODEL` | `openai/gpt-oss-120b` |
| `LLM_BASE_URL` | `https://api.groq.com/openai/v1` (OpenAI uyumlu başka bir adres de olabilir) |
| `AGENT_APP_LOG` | yok; uygulamanın UTF-8 log dosyası verilirse yorumda o senaryonun logu da kullanılır |

LLM'e gereksinimler, API belgesi, mevcut testlerin adları ve başarısız senaryoların istek, yanıt ve logları gönderilir.
Bunların hepsi uydurma test verisidir; ajan yalnızca yereldeki uygulamaya bağlanır.

### LLM senaryolarının hepsi neden pipeline'ı durdurmaz?

LLM beklenen sonucu yanlış yazabilir. Böyle bir senaryo başarısız olduğunda hata uygulamada değil, senaryodadır. Ayrıca
her çalışmada farklı senaryolar üretilebilir; aynı kod bir gün geçip ertesi gün kalabilirdi. Bu yüzden:

| Durum | Sonuç |
|---|---|
| Sabit senaryo başarısız | Durdurur; beklenen sonucu elle yazılmıştır |
| Herhangi bir senaryoda uygulama beklenmeyen `5xx` döndü veya kapandı | Durdurur; LLM'in beklentisinden bağımsız bir uygulama hatasıdır |
| LLM senaryosunda başka bir uyuşmazlık | Rapora yazılır, incelenir |
| LLM'e ulaşılamadı | Sabit senaryolar yine çalışır, rapora yazılır |

GitHub'daki ilk LLM'li çalışma bunu doğruladı: 16 senaryonun 4'ü kaldı, elle incelenince hiçbirinin uygulama hatası
olmadığı görüldü. LLM ise yorumunda ikisine yanlışlıkla "uygulama hatası" dedi. Ajanın kararı bu yüzden bir ön
değerlendirmedir, son kararı insan verir.

## Durum

- [x] Uygulama (model, JDBC, servis, servlet, JSP, REST API)
- [x] Unit testler (JUnit 5 + Mockito, parametreli testler)
- [x] Integration testler (gerçek H2 ve gömülü Tomcat)
- [x] Selenium E2E testler (Page Object Model, headless Chrome)
- [x] AI test ajanı (eksik test analizi, senaryo üretme, çalıştırma, yorumlama)
- [ ] GitHub Actions pipeline + deploy

## Çalışma düzeni

- Yapılacaklar ve ilerleme [docs/IMPLEMENTASYON_PLANI.md](docs/IMPLEMENTASYON_PLANI.md) dosyasında izlenir.
- Her commit tek bir işi içerir ve proje derlenir durumdayken gönderilir.
- Testler ayrı aşamalarda, proje sahibinin kararıyla yazılır ve çalıştırılır.
- Commit başlıkları türüyle başlar: `feat` (özellik), `fix` (hata düzeltme), `test`, `docs`, `ci`, `refactor`, `chore`.
- Test adları doğruladıkları gereksinimin kodunu taşır (ör. `[FR-05]`).
- Yapay zekâya verilen promptlar ve sonuçları [docs/PROMPTLAR.md](docs/PROMPTLAR.md) dosyasında tutulur.
