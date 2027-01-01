# Sunum Akışı

Yaklaşık 10 dakika. Her bölümde ne gösterileceği ve kısaca ne anlatılacağı yazılıdır.

## Sunumdan önce

- [ ] Canlı adresi bir kez aç: https://veresiye-pro.vercel.app (uygulama uykudaysa ilk açılış birkaç saniye sürer).
- [ ] `esnaf` kullanıcısıyla giriş yap. Veriler bellekte tutulduğu için yalnızca örnek kayıtlar görünür.
- [ ] GitHub'da **Actions** sayfasını ve son çalışmayı ayrı bir sekmede aç.
- [ ] İnternet sorununa karşı uygulamayı yerelde de açabildiğini dene (komutlar README'de).

## 1. Uygulama (2 dk)

**Göster:** Müşteri listesi, bir müşterinin hesabı, borç ve tahsilat ekleme.

**Anlat:** Esnaf veresiye defterini burada tutar. Bakiye kaydedilmez, hareketlerden hesaplanır. Yanlış kayıt silinmez,
iptal edilir; geçmiş korunur.

**Hata da göster:** Borçtan fazla tahsilat girmeyi dene, uygulama reddeder.

## 2. Testler (2 dk)

| Tür | Sayı | Neyi sınar |
|---|---|---|
| Unit (JUnit) | 153 | İş kuralları, tek başına; veritabanı ve sunucu yok |
| Integration | 92 | Gerçek H2 veritabanı ve gömülü Tomcat ile API ve sayfalar |
| E2E (Selenium) | 9 | Gerçek tarayıcıda kullanıcı gibi tıklayarak |
| AI ajanının kendi testleri | 37 | Ajanın kodu, sahte LLM sunucusuyla |

**Anlat:** Hızlı ve çok sayıdaki testler önce, yavaş ve az sayıdaki testler sonra çalışır. Hata ne kadar erken
yakalanırsa o kadar ucuzdur.

## 3. Pipeline (2 dk)

**Göster:** Actions sayfasında altı aşamalı çalışma ve özet raporu.

```
Code Commit → Build → Unit Test → Integration Test → E2E Test → AI Agent Test → Deploy
```

**Anlat:** Her aşama bir öncekine `needs` ile bağlıdır. Biri başarısız olursa sonrakiler çalışmaz, canlıya bir şey
gitmez ve hata özet sayfasına yazılır.

**Kanıt:** Bir testin beklenen değerini bilerek bozduk (`1250.50` yerine `1250.51`).
[Bu çalışmada](https://github.com/temelinho/veresiye-pro-cicd/actions/runs/53193246772) Unit Test kaldı, sonraki dört aşama
atlandı ve canlı sürüm değişmedi.

## 4. AI test ajanı (2 dk)

**Göster:** Çalışmanın özetindeki ajan raporu.

**Anlat:**
- Ajan kod yazmaz, test eder: gereksinimleri okur, eksik testi bulur, senaryo üretir, çalışan uygulamada dener ve
  sonucu yorumlar.
- Elle yazılmış 5 sabit senaryodan biri kalırsa pipeline durur.
- LLM'in ürettiği senaryolar tek başına pipeline'ı durdurmaz, çünkü LLM beklenen sonucu yanlış yazabilir.
  Uygulama 5xx dönerse yine durur.
- Ajan gerçekten işe yaradı: FR-03 ve FR-19 gereksinimlerindeki belge eksiklerini buldu.

## 5. Deploy (1 dk)

**Göster:** Canlı adresin [`/health`](https://veresiye-pro.vercel.app/health) sayfası.

**Anlat:** Test edilen WAR dosyası yeniden derlenmeden Docker imajına konur, denenir ve yayımlanır. Pipeline,
`/health` yanıtında yeni commit numarasını görmeden deploy'u başarılı saymaz.

**Açık söyle:** Şu anki canlı sürüm, testlerden geçen koddan elle yayımlandı. Pipeline'ın Vercel adımı henüz
başarıyla tamamlanmadı, bu yüzden Deploy aşaması kırmızı görünür.

## Sorulabilecek sorular

| Soru | Kısa cevap |
|---|---|
| Unit ile integration testin farkı ne? | Unit tek sınıfı sahte bağımlılıklarla, integration gerçek veritabanı ve sunucuyla sınar. |
| LLM'e neden tam güvenmiyorsunuz? | İlk gerçek çalışmada 16 senaryonun 4'ü kaldı, hiçbiri uygulama hatası değildi. |
| LLM çalışmazsa ne olur? | Sabit senaryolar yine çalışır, durum rapora yazılır. |
| Anahtarlar nerede? | GitHub Secrets ve Vercel ortam değişkenlerinde; kodda ve repoda yok. |
| Veriler neden siliniyor? | Canlı sürüm demo, veritabanı bellekte. Gerçek kullanımda kalıcı veritabanı gerekir. |
| Yapay zekâyı nasıl kullandınız? | Bütün promptlar [PROMPTLAR.md](PROMPTLAR.md) dosyasında, ilgili commit'lerle birlikte. |
