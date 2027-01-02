# İmplementasyon Planı

Son güncelleme: 2026-12-27

Hedef: her push'ta aşağıdaki akışın kendiliğinden çalışması, bir aşama başarısız olursa sonrakilerin
çalışmaması ve deploy yapılmaması.

```
Code Commit → Build → Unit Test → Integration Test → E2E Test → AI Agent Test → Deploy
```

## Genel durum

| # | Aşama | Durum | Bağlı olduğu aşama |
|---|---|---|---|
| 1 | Uygulama | 🟡 Özellikler bitti; mail servisinin kodu hazır, Resend anahtarı bekleniyor | - |
| 2 | Unit testler | ✅ Tamamlandı (153 test geçiyor, satır kapsamı %92,8) | 1 |
| 3 | Integration testler | ✅ Tamamlandı (92 test geçiyor) | 1 |
| 4 | CI pipeline (GitHub Actions) | ✅ Tamamlandı (altı aşama kurulu; başarısız aşama sonrakileri durduruyor) | 2, 3 |
| 5 | E2E testler (Selenium) | ✅ Tamamlandı (9 test yerelde ve GitHub Actions'ta geçiyor) | 1 |
| 6 | AI test ajanı | ✅ Tamamlandı | 1 |
| 7 | Deploy | 🟡 Uygulama canlıda (elle yayımlandı); pipeline'ın Vercel adımı henüz başarılı olmadı | 4, 5, 6 |
| 8 | Teslim hazırlığı | ✅ Tamamlandı (9. ve 10. aşamadan sonra güncellenecek) | 7 |
| 9 | Roller ve 15 tablo | 🟡 Başladı | 1 |
| 10 | Test yazan çoklu AI ajan | ⚪ Başlamadı | 9 |

⏸️ işaretli test aşamaları yalnızca proje sahibi "başla" dediğinde başlar.

---

## Aşama 1 · Uygulama

### Tamamlananlar

- [x] Müşteri ekleme, listeleme, arama, silme (FR-01, FR-02, FR-03, FR-08)
- [x] Veresiye, tahsilat, bakiye, veresiye limiti (FR-04 … FR-07)
- [x] Hareket geçmişi ve özet (FR-09, FR-10)
- [x] REST API ve `/health` (FR-11)
- [x] Türkçe tutar yazımı (FR-12)
- [x] Yerel geliştirme sunucusu

### Son eklenen özellikler

#### 1.1 Müşteri düzenleme (FR-13)

- [x] Müşteri kartından açılan "Düzenle" formu: ad, telefon, limit
- [x] `PUT /api/customers/{id}`

Kurallar:
- FR-01 ve FR-02 kuralları geçerlidir; müşteri kendi telefon numarasını koruyabilir.
- Limit mevcut borcun altına indirilebilir. Bu durumda borç limitin altına inene kadar yeni veresiye yazılamaz.

#### 1.2 Hatalı hareketi iptal etme (FR-14)

- [x] Hareket satırına "İptal et" düğmesi
- [x] `POST /api/customers/{id}/entries/{entryId}/cancel`
- [x] `ledger_entry` tablosuna `cancelled_at` sütunu

Kurallar:
- Kayıt silinmez; "iptal edildi" olarak görünür ve bakiyeye katılmaz.
- Bir veresiyenin iptali bakiyeyi eksiye düşürecekse reddedilir (önce ilgili tahsilat iptal edilmelidir).
- Tahsilat iptali her zaman yapılabilir; borç limiti aşsa bile gerçek borç geri gelir.
- İptal edilmiş hareket ikinci kez iptal edilemez.

#### 1.3 Silme onayı (FR-15)

- [x] "Müşteriyi Sil" ve "İptal et" için onay adımı

#### 1.4 Giriş ekranı (FR-16)

- [x] Giriş ve çıkış sayfaları, oturum kontrolü yapan filtre
- [x] API için aynı bilgilerle HTTP Basic kimlik doğrulama (AI ajanı da bunu kullanır)

Kurallar:
- Yönetici hesabının bilgileri `VERESIYE_USER` ve `VERESIYE_PASSWORD` ortam değişkenlerinden okunur, koda yazılmaz. Diğer
  hesapları yönetici ekler (FR-20).
- Parola tanımlı değilse uygulama açılmaz. Yerel geliştirme sunucusu yalnızca geliştirmeye özel bir parola kullanır.
- Giriş gerektirmeyenler: `/health`, giriş sayfası ve `/static/*`.
- Oturum çerezi `HttpOnly` ve `SameSite` olur; formlar başka sitelerden gönderilemez.

#### 1.5 Görünüm iyileştirmesi

Yeni özellik değildir: iş kuralları, Java kodu ve testlerin kullanacağı `id` ve sınıf adları değişmez.

- [x] Müşteri listesi: "Hesabı aç" düğmesi, borç durumu etiketi, limit doluluk çubuğu, öne çıkan toplam alacak
- [x] Müşteri kartı: borç durumu, öne çıkan bakiye, renkli hareket türleri
- [x] Giriş ve düzenleme ekranları

#### 1.6 Dükkân bilgileri ve borç hatırlatması (FR-17 … FR-19)

Proje sahibinin kararıyla kapsam bu üç özellik kadar genişletildi. SMS, toplu gönderim ve otomatik zamanlama yoktur.

- [x] FR-17 · Dükkân bilgileri: dükkân adı, sahibi, telefon, e-posta (`/shop`, `/api/shop`)
- [x] FR-18 · Müşteriye isteğe bağlı e-posta alanı
- [x] FR-19 · Borç hatırlatma maili (deneme modunda; `/customers/reminder`, `/reminder-template`)
- [x] Gerçek mail göndericisi (Resend)
- [ ] Resend anahtarının ve gönderen adresinin canlı uygulamaya tanımlanması

FR-19 kuralları:
- Mail yalnızca dükkân sahibi isterse gider, kendiliğinden gönderilmez.
- Mail metnini dükkân sahibi belirler: kendi şablonunu kaydeder, göndermeden önce metni görür ve değiştirebilir.
- Borcu veya e-postası olmayan müşteriye gönderilmez; aynı müşteriye aynı gün ikinci kez gönderilmez.
- Dükkân bilgileri kaydedilmemişse gönderilmez; müşteri mailin kimden geldiğini bilmelidir.
- Gönderim başarısız olursa "gönderildi" olarak kaydedilmez.
- Mail servisi ayarlanmamışsa gönderim taklit edilir; testler hiçbir zaman gerçek mail göndermez.

**Bitiş ölçütü:** Özellikler eklendi, proje derleniyor, README'deki gereksinim ve API tabloları güncel.
Bundan sonra yeni özellik eklenmez; aksi hâlde yazılan testlerin değişmesi gerekir.

---

## Aşama 2 · Unit testler

Araçlar: JUnit 5, Mockito, AssertJ, JaCoCo. Dosya adı: `*Test.java`

- [x] `Money`, `PhoneNumbers`, `Names`, `CustomerService`, `LedgerService` için ilk testler
- [x] Kapsam raporu: `target/site/jacoco/index.html` (servis ve yardımcı sınıflarda satır kapsamı %86,4 ile başladı)
- [x] Örnek test: `CustomerServiceTest.updatesCustomerKeepingOwnPhone`

Birlikte yazılacak testler:

**Müşteri düzenleme** (`CustomerServiceTest`, FR-13)
- [x] D1 · Başka müşterinin telefonu verilirse `DUPLICATE_PHONE`, kayıt güncellenmez
- [x] D2 · Geçersiz ad verilirse `ValidationException`, kayıt güncellenmez
- [x] D3 · Olmayan müşteri için `NotFoundException`
- [x] D4 · Limit mevcut borcun altına indirilebilir

**Hareket iptali** (`LedgerServiceTest`, FR-14)
- [x] I1 · Tahsilat iptal edilir, iptal zamanı kaydedilir
- [x] I2 · Veresiye tutarı bakiyeye eşitse iptal edilebilir (sınır değer)
- [x] I3 · Veresiye tutarı bakiyeden büyükse `CANCEL_EXCEEDS_BALANCE`
- [x] I4 · İptal edilmiş hareket yeniden iptal edilirse `ALREADY_CANCELLED`
- [x] I5 · Başka müşterinin hareketi için `NotFoundException`

**Giriş bilgileri** (`web/CredentialsTest`, FR-16)
- [x] G1 · Doğru kullanıcı adı ve parola kabul edilir
- [x] G2 · Yanlış, boş veya harf farkı olan bilgiler reddedilir (parametreli test)

**Elle denemede bulunan hata** (FR-01, FR-04)
- [x] H1 · Ad içinde kontrol karakteri reddedilir (`NamesTest`)
- [x] H2 · Açıklama içinde kontrol karakteri reddedilir (`LedgerServiceTest`)

**Dükkân bilgileri** (`ShopServiceTest`, `EmailsTest`, FR-17)
- [x] S1 · Bilgiler düzene sokularak kaydedilir
- [x] S2 · Geçersiz dükkân veya sahip adı reddedilir (parametreli test)
- [x] S3 · Telefon ve e-posta girilmeden kaydedilebilir
- [x] S4 · Geçersiz e-posta reddedilir, kayıt değişmez
- [x] E1 · Bozuk adresler ve gizli alıcı ekleme denemeleri reddedilir (parametreli test)

**Müşteri e-postası** (`CustomerServiceTest`, FR-18)
- [x] M1 · Yeni müşterinin e-postası düzene sokularak kaydedilir
- [x] M2 · Geçersiz e-postayla yeni müşteri kaydedilmez
- [x] M3 · Mevcut müşterinin e-postası değiştirilebilir
- [x] M4 · Düzenlemede geçersiz e-posta reddedilir, kayıt değişmez

**Borç hatırlatma** (`ReminderServiceTest`, FR-19)
- [x] R1 · Taslakta şablonun alanları dolar, mail gönderilmez
- [x] R2 · Dükkân sahibinin değiştirdiği metin gönderilir ve kaydedilir
- [x] R3 · Borcu olmayan müşteriye gönderilmez
- [x] R4 · E-postası olmayan müşteriye gönderilmez
- [x] R5 · Aynı gün ikinci kez gönderilmez
- [x] R6 · Son hatırlatma dün gönderildiyse yeniden gönderilir (sınır değer)
- [x] R7 · Mail servisi hata verirse gönderildi kaydı oluşmaz
- [x] R8 · Bilinmeyen alan içeren şablon kaydedilmez

**Bitiş ölçütü:** Testler geçiyor, servis ve yardımcı sınıfların satır kapsamı en az %80.

## Aşama 3 · Integration testler

Araçlar: JUnit 5, gerçek H2 veritabanı, gömülü Tomcat. Dosya adı: `*IT.java`

- [x] Repository testleri: kayıt, sıralama, bakiye hesabı, veritabanı kısıtları
- [x] Servis ve veritabanı birlikte: borç, tahsilat, limit ve iptal akışı
- [x] API testleri: başarılı istekler ile 400, 401, 404, 405 ve 409 durumları
- [x] Elle denemede bulunan hataların testleri (JSON sayısı `1.125`, aşırı büyük sayı, UTF-8, yönlendirme, 404 sayfası)

**Bitiş ölçütü:** Her API uç noktası için en az bir başarılı ve bir hatalı durum test ediliyor.

## Aşama 4 · CI pipeline

Araç: GitHub Actions (`.github/workflows/ci-cd.yml`)

- [x] `main` dalına push ve pull request ile tetikleme
- [x] Her test aşaması ayrı bir iş, `needs` ile birbirine bağlı
- [x] Test ve kapsam raporlarının saklanması

Önce build ve unit test aşamalarıyla kuruldu, integration ve E2E eklendi; ardından AI ajanı ve deploy eklendi.

**Bitiş ölçütü:** Bozuk bir test sonraki aşamaları durduruyor.

## Aşama 5 · E2E testler

Araçlar: Selenium, headless Chrome, Page Object Model. Dosya adı: `*E2E.java`

- [x] Ortak altyapı: tarayıcı ayarları, sayfa sınıfları, hata anında ekran görüntüsü
- [x] Giriş ve çıkış
- [x] Müşteri ekleme, arama, düzenleme
- [x] Veresiye yazma, tahsilat alma, bakiyenin değişmesi
- [x] Limit aşımı ve fazla tahsilat uyarıları
- [x] Hareket iptali ve müşteri silme
- [x] Dükkân bilgileri ve borç hatırlatma

**Bitiş ölçütü:** Senaryolar hem yerelde hem GitHub Actions'ta geçiyor.

## Aşama 6 · AI test ajanı

`ai-agent/` altında ayrı bir Java programı. OpenAI uyumlu API kullanır; böylece Groq, Gemini veya yerel Ollama
yalnızca ayar değiştirilerek kullanılabilir.

- [x] `docs/requirements.md` ve `docs/api.md` (ajanın okuyacağı belgeler)
- [x] Gereksinimler ile test adlarındaki FR kodlarını ve hata kodlarını eşleştirip eksik testleri bulma
- [x] Elle yazılmış sabit senaryolar (5 senaryo)
- [x] LLM ile yeni test senaryoları üretme (JSON)
- [x] Senaryoları çalışan uygulamaya karşı yürütme
- [x] Başarısız senaryoları loglarla birlikte LLM'e yorumlatma
- [x] Markdown rapor
- [x] Ajanın kendi unit testleri (37 test, LLM'e bağlanmaz)

Pipeline'ı durdurma kuralı:
- Elle yazılmış sabit senaryolardan biri başarısız olursa veya uygulama 5xx dönerse pipeline durur.
- LLM'in ürettiği senaryolardaki diğer hatalar rapora yazılır ama pipeline'ı durdurmaz, çünkü LLM beklenen sonucu
  yanlış üretebilir.
- LLM'e ulaşılamazsa sabit senaryolar yine çalışır ve bu durum raporda belirtilir.

**Bitiş ölçütü:** Ajan en az bir eksik test durumu buluyor, senaryo üretip çalıştırıyor ve rapor yazıyor.

## Aşama 7 · Deploy

- [x] `Dockerfile` (Tomcat 10.1 ve WAR)
- [x] İmajın GitHub Container Registry'ye gönderilmesi
- [x] Vercel'e Docker imajı olarak deploy (elle)
- [x] HTTPS arkasında oturum çerezinin `Secure` olarak işaretlenmesi
- [ ] Pipeline'ın Vercel'e göndermesi ve `/health` ile yeni sürümü doğrulaması

Ücretsiz ortamlarda disk kalıcı olmayabilir; canlı sürüm örnek kayıtlarla açılan bir demo olarak düşünülmüştür.

**Bitiş ölçütü:** `main` dalına yapılan push, tüm aşamalar geçerse canlı adrese kendiliğinden yansıyor.

## Aşama 8 · Teslim hazırlığı

- [x] Bir testi bilerek bozup pipeline'ın durduğunu ve deploy yapılmadığını gösterme
- [x] README: canlı adres, pipeline durumu, ekran görüntüleri
- [x] Prompt günlüğünün kontrolü (50 kayıt, commit başlıkları `git log` ile eşleşiyor)
- [x] Sunum akışı ([SUNUM.md](SUNUM.md))

## Aşama 9 · Roller ve 15 tablo

Hocanın ek şartları: en az 15 tablo ve farklı yetkileri olan en az 2-3 rol. Başlangıçta 5 tablo ve tek kullanıcı vardı.

- [x] FR-20 · Kullanıcılar ve roller (`role`, `role_permission`, `app_user`)
- [x] FR-21 · Ürünler ve kategoriler (`category`, `product`)
- [x] FR-22 · Veresiye satış ve satış kalemleri (`sale`, `sale_item`), stok hareketi (`stock_movement`)
- [x] FR-23 · Ödeme sözü (`payment_promise`)
- [x] FR-24 · İşlem ve giriş kaydı (`audit_log`, `login_log`)
- [ ] Yeni özelliklerin unit, integration ve sayfa başına Selenium testleri

| Yetki | Yönetici | Esnaf | Kasiyer |
|---|---|---|---|
| Müşterileri ve hesapları görme, veresiye, tahsilat, satış ve ödeme sözü girme | ✔ | ✔ | ✔ |
| Müşteri ekleme, düzenleme, silme; hareket iptali | ✔ | ✔ | - |
| Borç hatırlatma, dükkân bilgileri, ürün, kategori ve stok yönetimi | ✔ | ✔ | - |
| Kullanıcı yönetimi, işlem ve giriş kayıtları | ✔ | - | - |

**Bitiş ölçütü:** Veritabanında en az 15 kullanılan tablo var ve her rol yalnızca izin verilen işlemleri yapabiliyor.

## Aşama 10 · Test yazan çoklu AI ajan

| Ajan | Görevi | LLM |
|---|---|---|
| Analist | JaCoCo raporunu ve gereksinimleri okur, test edilmemiş yerleri seçer | Gemini |
| Test yazarı | Bu yerler için JUnit testi yazar | Gemini |
| Denetçi | Testi derleyip çalıştırır ve inceler; işe yaramayanı nedeniyle geri gönderir, geçeni projeye ekler | Groq |
| Senaryo ajanı | Çalışan uygulamayı API üzerinden dener (6. aşamadaki ajan) | Groq |

- [ ] JaCoCo raporuna integration testlerinin eklenmesi
- [ ] Gemini bağlantısı; birinin kotası biterse diğer modele geçme
- [ ] Analist, test yazarı ve denetçi
- [ ] Ajanın eklediği testlerin sonraki pipeline'da çalışması

LLM kotası biterse pipeline durmaz, durum rapora yazılır. Testin geçip geçmediğine LLM değil Maven karar verir.

**Bitiş ölçütü:** Ajanlar kapsanmayan bir kodu buluyor, testini yazıyor ve bu test sonraki pipeline'da çalışıyor.

---

## Proje sahibinden gerekenler

| Gereken | Hangi aşama için |
|---|---|
| Test aşamalarının başlatılması | 2, 3, 5 |
| Ücretsiz Groq ve Gemini API anahtarı (GitHub Secret olarak, sohbete yazılmadan) | 6, 10 |
| Vercel hesabı ve erişim anahtarı (GitHub Secret olarak) | 7 |
| Final ve teslim tarihi | Takvim |

## Çalışma kuralları

- Testler, proje sahibi istemeden yazılmaz ve çalıştırılmaz.
- Test aşaması dışındaki kod değişiklikleri derleme kontrolünden sonra commit'lenir.
- Dosya veya karar değiştiren her promptun kaydı [PROMPTLAR.md](PROMPTLAR.md) dosyasında tutulur.
- Bir iş bitince bu dosyadaki kutusu aynı commit içinde işaretlenir.
