# Veresiye Pro: Çalışma Kuralları

Esnaflar için müşteri, borç ve tahsilat takibi yapan Java (Jakarta EE) web uygulaması.
Yazılım Doğrulama ve Geçerleme dönem projesi. Odak uygulamanın kendisi değil, **test otomasyonu ve CI/CD**.

Kullanıcıyla Türkçe konuş, kısa ve sade anlat. Öğrenci testleri ve pipeline'ı hocaya kendisi anlatacak.

## Önce oku

| Dosya | İçinde ne var |
|---|---|
| `docs/IMPLEMENTASYON_PLANI.md` | Nerede kaldık, sıradaki iş, her aşamanın bitiş ölçütü |
| `README.md` | FR kodlu gereksinimler, API tablosu, çalıştırma |
| `docs/PROMPTLAR.md` | Prompt günlüğü |

## En önemli kural

**Kullanıcı açıkça istemeden test yazma ve test çalıştırma.** Testler birlikte yazılır: önce senaryoyu konuş, sonra testi yaz, kullanıcı isteyince çalıştır.

## Süreç: tek komutla baştan sona üretim yok

Hoca adım adım ilerleyen bir süreç istiyor. Her seferinde **tek adım** yap, sonucu göster, onay bekle.

1. Plandan sıradaki maddeyi seç ve kullanıcıya söyle.
2. Senaryoyu anlat: hangi FR, hangi girdi, beklenen sonuç ne.
3. Onaydan sonra yaz.
4. Kullanıcı isteyince çalıştır, sonucu olduğu gibi bildir.
5. Plandaki kutuyu işaretle, `docs/PROMPTLAR.md` dosyasının sonuna kaydı ekle, commit öner.

- Kullanıcı "hepsini yap" derse bile işi adımlara böl ve ilk adımı yap.
- Günlükte kullanıcının promptunu düzeltmeden, olduğu gibi yaz. Eski kaydı silme veya değiştirme.
- Sonuçları dürüst yaz: kalan, çalıştırılmayan veya elle düzeltilen kısım açıkça belirtilir.
- Uygulamaya yalnızca hocanın ek şartları için gereken özellikler eklenir: roller (FR-20) ve planın 9. aşamasındaki tablolar. Testin bulduğu hata düzeltilir ve ayrı commit olur.

## Hocanın şartları

```
Code Commit → Build → Unit Test → Integration Test → E2E Test → AI Agent Test → Deploy
```

- Pipeline push ile kendiliğinden başlar.
- **Bir aşama başarısız olursa sonrakiler çalışmaz, deploy yapılmaz ve hata raporlanır.**
- Unit: JUnit; başarılı ve başarısız sonuçlar raporlanır.
- Integration: katmanlar arası etkileşim, veritabanı ve API birlikte doğrulanır.
- E2E: Selenium ile web arayüzünden gerçek kullanıcı senaryoları.
- AI ajanı **test eden** bir ajandır: gereksinimden senaryo üretir, eksik testi bulur, senaryoyu çalıştırır, sonucu ve logları yorumlayıp rapor yazar.
- Ajan, JaCoCo raporunda kapsanmayan kod için JUnit testi yazıp projeye ekler; eklenen testler sonraki pipeline'da çalışır. Ajan uygulama kodunu değiştirmez.
- Birden fazla ajan ek puandır: analist, test yazarı, denetçi ve senaryo ajanı.
- En az 30 unit, 15-20 integration testi; her sayfa için Selenium testi; JaCoCo.
- En az 15 tablolu veritabanı ve farklı yetkileri olan en az 2-3 rol.
- Deploy yerelde veya bulutta olabilir.
- Deploy: otomatik paketleme, dağıtım ve `/health` ile doğrulama.
- Yalnızca ücretsiz veya yerel LLM kullanılır.

AI ajanının pipeline'ı durdurma kuralı planın 6. aşamasındadır. LLM'in ürettiği bazı senaryoların neden yalnızca rapora yazıldığı README'de gerekçesiyle açıklanmalıdır.

## Kod yapısı

| Katman | Paket |
|---|---|
| Sunum | `web`, `web/api`, `webapp/WEB-INF/views` |
| İş kuralları | `service`, `model`, `repository` arayüzleri |
| Veri erişimi | `repository/jdbc`, `db` |

- `service` ve `model`; `web`, `db`, `repository.jdbc` paketlerini ve servlet sınıflarını import etmez.
- Bileşenler `App.java` içinde birbirine bağlanır.
- Paketleri taşıma veya yeniden adlandırma. İlaç Takip lab ödevindeki klasör düzeni ve modül promptları bu projede **istenmiyor**.

## Test kuralları

| Tür | Dosya adı | Araç |
|---|---|---|
| Unit | `*Test.java` | JUnit 5, Mockito, AssertJ |
| Integration | `*IT.java` | JUnit 5, gerçek H2, gömülü Tomcat |
| E2E | `*E2E.java` | Selenium, headless Chrome, Page Object Model |

- Test adı doğruladığı gereksinimin kodunu taşır: `[FR-05]`.
- Servis ve yardımcı sınıflarda satır kapsamı en az %80.
- Integration testinde veritabanı taklit edilmez.
- Testler birbirine ve çalışma sırasına bağlı olmaz.

## Hata olursa

1. Hata mesajını oku, nedenini bir cümleyle açıkla: hata testte mi, uygulamada mı?
2. Yalnızca hataya neden olan yeri düzelt.
3. Testi silerek, atlayarak veya beklenen sonucu değiştirerek geçiştirme. Test yanlışsa nedenini açıkla ve onay al.
4. Pipeline yeşil olsun diye aşamayı atlama veya hatayı yok sayan ayar ekleme.
5. Aynı hata 2 denemede çözülmezse dur, ne denediğini yaz ve sor.

Proje yolunda Türkçe `ı` harfi var. `pom.xml` içindeki JaCoCo yolu bu yüzden bilerek göreli; mutlak yola çevirme.

## Commit

- Başlık: `feat`, `fix`, `test`, `docs`, `ci`, `refactor` veya `chore`, ardından Türkçe kısa açıklama. Örnek: `test: tahsilat iptali için unit test (FR-14)`
- Bir adım bitip onaylanınca **hemen** commit ve push öner. Adımları biriktirip toplu gönderme.
- Bir commit tek iş yapar ve proje derlenir durumdayken gönderilir.
- Commit ve push'tan önce mesajı ve değişen dosyaları göster, onay al.
- Commit tarihini değiştirme, geçmişi yeniden yazma, force push yapma.

## Komutlar

```powershell
.\mvnw.cmd test-compile exec:java   # yerel sunucu: http://localhost:8080
.\mvnw.cmd test                     # unit testler (yalnızca kullanıcı isteyince)
.\mvnw.cmd package                  # WAR üretir; testleri de çalıştırır
```

## Önce sorulacaklar

- Deploy hesabı açma, canlı ortama gönderme
- Bağımlılık ekleme, dosya silme

API anahtarı ve parola koda, repoya veya sohbete yazılmaz; GitHub Secrets veya ortam değişkeni kullanılır.
