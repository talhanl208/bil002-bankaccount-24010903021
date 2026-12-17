# BIL 002 Dönem Projesi Test Raporu

**Öğrenci Adı:** Talha Ünlü
**Öğrenci No:** 24010903021
**Tarih:** 17 Aralık 2026
**Kısım 1 Repo URL (BankAccount):** https://github.com/talhanl208/bil002-bankaccount-24010903021
**Kısım 2 Repo URL (Selenium + Cucumber):** https://github.com/talhanl208/bil002-selenium-cucumber-24010903021

> Bölüm 1–10 Kısım 1'i (BankAccount API), en sondaki **Kısım 2** başlığı Selenium + Cucumber çalışmasını kapsar.
> Tüm sayılar, bu rapordaki komutların yerel makinede (Windows 11, JDK 24 üzerinde Java 17 hedefi,
> Maven 3.9.9) ve GitHub Actions'ta (ubuntu-latest, Temurin 17) çalıştırılmasıyla elde edildi.

## Özet

| Ölçüt | Değer |
|-------|-------|
| Toplam otomatik test (JUnit + Cucumber örneği) | **163** = 113 zorunlu (yeşil) + 50 `@hata` (hepsi kırmızı) |
| Kara kutu testleri (EP + BVA + karar tablosu + durum geçişi) | 54 (16'sı `@hata`) |
| Beyaz kutu testleri | 19 (6'sı `@hata`) |
| BDD: kendi feature dosyası / senaryo örneği | 6 dosya, 29 senaryo, 56 örnek koşusu (17'si `@hata`) |
| Entegrasyon (MockMvc) + eşzamanlılık | 27 + 2 (13'ü `@hata`) |
| Postman koleksiyonu (newman) | 33 istek, 61 doğrulama (yerel: 9 kırmızı, hepsi `[H-xx]`; canlı: 11 kırmızı, 2'si yalnızca yerelde olan TDD uç noktası) |
| Canlı servis (lab.mykucukkara.com) | Kabul 25 kontrol / 15 sapma; JMeter 12.265 istek, 90p 157 ms, **5.340 TL kayıp** (H-16) |
| `service` paketi kapsamı (JaCoCo) | **Dal %98 (51/52), satır %100 (132/132), komut %100 (669/669)** |
| Bulunan farklı hata | **17** (H-01 … H-17; H-02 kullanılmadı, bkz. Bölüm 9) |
| CI | Yeşil (`mvn test -DexcludedGroups=hata` + Checkstyle), `@hata` özeti Summary sayfasında |

Testleri yeniden çalıştırmak için:

```bash
mvn -B checkstyle:check                 # 0 ihlal
mvn -B clean test -DexcludedGroups=hata # 113 test, 0 hata (CI'nın zorunlu adımı)
mvn -B test -Dgroups=hata               # 50 test, 50 kırmızı (her biri bir uygulama hatasını yakalar)
mvn -B jacoco:report                    # target/site/jacoco/index.html
```

---

# KISIM 1 — BankAccount API Testleri

## 1. Statik Test Sonuçları

Kullanılan araçlar:

- **Checkstyle** (projenin kendi `checkstyle.xml` kuralları, CI'daki adım).
- **PMD 7** (`maven-pmd-plugin 3.26.0`; `bestpractices`, `errorprone`, `design` kategorileri).
- `src/main` üzerinde **elle kod incelemesi (code review)**: gereksinim belgesi satır satır koda karşı okundu.

SonarQube kullanılmadı. Aynı türden bulguları PMD ve elle inceleme sağladı.

```bash
mvn -B checkstyle:check
#   → You have 0 Checkstyle violations.
mvn -B org.apache.maven.plugins:maven-pmd-plugin:3.26.0:pmd -Dformat=xml \
    "-Dpmd.rulesets=category/java/bestpractices.xml,category/java/errorprone.xml,category/java/design.xml"
```

| # | Araç | Dosya:Satır | Kural / Bulgu | Önem | Yorum |
|---|------|-------------|---------------|------|-------|
| 1 | Checkstyle | (tümü) | 0 ihlal | — | Kod stili kurallara uygun. TDD ile eklenen kod da (`AccountSummary`, `summarize`, `getSummary`) temiz. |
| 2 | PMD | `AccountService.java:200` | `UnusedFormalParameter`: `validateTransferParties(source, target)` içinde `target` hiç kullanılmıyor | **Yüksek** | Statik analizin doğrudan yakaladığı gerçek hata: hedef hesabın durumu hiç kontrol edilmiyor. Dinamik testlerle doğrulandı → **H-08** (R-4.3). |
| 3 | Kod incelemesi | `AccountService.java:46-53` | `initialBalance` için alt sınır kontrolü yok | Yüksek | Negatif bakiyeyle hesap açılabilir → **H-01** (R-1.4). |
| 4 | Kod incelemesi | `AccountService.java:80` | `amount < 0` koşulu 0'ı geçerli sayıyor (`<= 0` olmalı) | Orta | Tipik sınır hatası (off-by-one) → **H-03** (R-2.2). |
| 5 | Kod incelemesi | `AccountService.java:94-99` | `withdraw` içinde `requireActive` çağrısı yok (`deposit` ve `calculateInterest` çağırıyor) | Yüksek | FROZEN/CLOSED hesaptan çekim mümkün → **H-04** (R-3.3). |
| 6 | Kod incelemesi | `AccountService.java:207` | `amount >= balance` → bakiyenin tamamı "yetersiz" sayılıyor (`>` olmalı) | Orta | → **H-05** (R-3.4). |
| 7 | Kod incelemesi | `AccountService.java:223` | PREMIUM için `total >= limit` (STANDARD dalı doğru biçimde `>`) | Orta | İki dal tutarsız; 20.000 TL'lik sınırda reddediyor → **H-06** (Bölüm 3). |
| 8 | Kod incelemesi | `TransactionService.java:43-50` | Günlük çekim toplamı tarih filtresi olmadan hesaplanıyor | Yüksek | Dünkü çekimler bugünkü limiti tüketiyor → **H-07** (G-6, Bölüm 3). |
| 9 | Kod incelemesi | `AccountService.java:116`, `:200` | Aynı hesaba transfer için `from.equals(to)` kontrolü yok | Orta | → **H-09** (R-4.4). |
| 10 | Kod incelemesi | `AccountService.java:134-136` | `freezeAccount` yalnızca CLOSED'u reddediyor, FROZEN→FROZEN'e izin veriyor | Düşük | → **H-10** (R-5.1). |
| 11 | Kod incelemesi | `AccountService.java:156-161` | `closeAccount` bakiyenin 0 olup olmadığını kontrol etmiyor | **Kritik** | Müşterinin parası kapalı hesapta kalıyor → **H-11** (R-7.2). |
| 12 | Kod incelemesi | `AccountService.java:172` | `getBalance().longValue()` ondalığı atıyor; tamsayı/ondalık karışık bölme, kuruşa yuvarlama yok | Orta | → **H-12** (R-8.3). |
| 13 | Kod incelemesi | `TransactionService.java:29-31` | `record()` her zaman `SUCCESS` yazıyor; reddedilen denemeler için kayıt yolu yok | Orta | → **H-13** (R-2.7, R-3.8, Bölüm 6). |
| 14 | Kod incelemesi | `AccountController.java:51` | `.orElse(ResponseEntity.ok(null))`: bulunamayan hesap için 200 ve boş gövde | Orta | → **H-14** (R-10.2). |
| 15 | Kod incelemesi | `AccountService.java:234`, `Account.java:24` | Hesap numarası `random.nextLong` ile üretiliyor; benzersizlik kontrolü ve `unique` kısıtı yok | Orta | → **H-15** (R-1.5). |
| 16 | Kod incelemesi | `Account.java` (tüm entity) | `@Version` (iyimser kilit) veya `SELECT … FOR UPDATE` yok; oku-değiştir-yaz deseni | **Kritik** | Eşzamanlı isteklerde kayıp güncelleme (lost update) → **H-16**. Ters sırada kilitlenme → **H-17**. |

> Statik analiz ve kod incelemesi yalnızca **şüphe** üretir. Her şüphe, aşağıdaki bölümlerde başarısız
> bir testle (`@Tag("hata")`) kanıtlandıktan sonra Bölüm 9'a hata olarak yazıldı.

---

## 2. Kara Kutu Test Vakaları

Dosya: `src/test/java/tr/edu/sakarya/bil002/blackbox/AccountServiceBlackBoxTest.java`. Toplam 54 test:
38 yeşil, 16 `@hata` (kırmızı). Her test `@DisplayName` içinde Test ID'sini taşır. Reddedilmesi gereken
her işlemde ortak `reddedilmeli(...)` yardımcısı, G-4 kuralını da doğrular: bakiye ve durum değişmemeli.

### 2.1 Denklik Sınıfı Tablosu

| Test ID | Test metodu | Giriş | Beklenen | Gerçekleşen | Sonuç |
|---------|-------------|-------|----------|-------------|-------|
| EP-01 | `deposit_gecerliMiktar_basarili` | ACTIVE STANDARD, 1.000 + 250 | Bakiye 1.250, DEPOSIT/SUCCESS | Aynı | ✔ |
| EP-02 | `deposit_sifirMiktar_reddedilmeli` | amount = 0 | Geçersiz girdi (R-2.2) | Kabul edildi, istisna yok | ✘ H-03 |
| EP-03 | `deposit_negatifMiktar_reddedilmeli` | amount = −50 | Geçersiz girdi | Geçersiz girdi | ✔ |
| EP-04 | `deposit_dondurulmusHesap_reddedilmeli` | FROZEN hesap | Durum hatası (409) | Durum hatası | ✔ |
| EP-05 | `deposit_kapaliHesap_reddedilmeli` | CLOSED hesap | Durum hatası | Durum hatası | ✔ |
| EP-06 | `deposit_olmayanHesap_bulunamadi` | olmayan numara | Hesap bulunamadı | Hesap bulunamadı | ✔ |
| EP-07 | `createAccount_gecerliStandart_aktifOlusur` | "Ali Veli", STANDARD, 100 | ACTIVE, 10 haneli numara | Aynı | ✔ |
| EP-08 | `createAccount_bosAd_reddedilmeli` | null / "" / "   " | Geçersiz girdi | Geçersiz girdi | ✔ |
| EP-09 | `createAccount_gecersizTur_reddedilmeli` | "GOLD", "standard", null | Geçersiz girdi | Geçersiz girdi | ✔ |
| EP-10 | `createAccount_negatifBaslangic_reddedilmeli` | initialBalance = −100 | Geçersiz girdi (R-1.4) | Hesap açıldı | ✘ H-01 |
| EP-11 | `createAccount_nullBaslangic_sifirKabul` | initialBalance = null | Bakiye 0,00 | 0,00 | ✔ |
| EP-12 | `withdraw_dondurulmusHesap_reddedilmeli` | FROZEN hesaptan 100 | Durum hatası (R-3.3) | Çekim yapıldı | ✘ H-04 |
| EP-13 | `withdraw_kapaliHesap_reddedilmeli` | CLOSED hesaptan çekim | Durum hatası (409) | Yetersiz bakiye (422) | ✘ H-04 |
| EP-14 | `withdraw_sifirVeNegatif_reddedilmeli` | 0 ve −10 | Geçersiz girdi | Geçersiz girdi | ✔ |
| EP-15 | `faiz_dondurulmusHesap_reddedilmeli` | FROZEN hesaba faiz | Durum hatası | Durum hatası | ✔ |
| EP-16 | `deposit_reddedilenDeneme_failedKaydiOlusmali` | limit aşan yatırma | 1 adet DEPOSIT/FAILED kaydı (R-2.7) | 0 kayıt | ✘ H-13 |
| EP-17 | `withdraw_reddedilenDeneme_failedKaydiOlusmali` | yetersiz bakiyeyle çekim | 1 adet WITHDRAWAL/FAILED kaydı (R-3.8) | 0 kayıt | ✘ H-13 |

### 2.2 Sınır Değer Analizi Tablosu

| Test ID | Test metodu | Değişken | Sınır | Test Değeri | Beklenen | Gerçekleşen | Sonuç |
|---------|-------------|----------|-------|-------------|----------|-------------|-------|
| BVA-01 | `deposit_sifirTL_sinirDegeri` | deposit amount | > 0 | 0,00 | Red (400) | Kabul | ✘ H-03 |
| BVA-02 | `deposit_birKurus_minimumGecerli` | deposit amount | > 0 | 0,01 | Kabul | Kabul | ✔ |
| BVA-03 | `deposit_standartMaksimum_10000TL` | STANDARD yatırma | ≤ 10.000 | 10.000,00 | Kabul | Kabul | ✔ |
| BVA-04 | `deposit_standartMaksimumuAsan_10001TL` | STANDARD yatırma | ≤ 10.000 | 10.000,01 | Red (422) | Red | ✔ |
| BVA-05 | `deposit_premiumMaksimum_50000TL` | PREMIUM yatırma | ≤ 50.000 | 50.000,00 | Kabul | Kabul | ✔ |
| BVA-06 | `deposit_premiumMaksimumuAsan_50000TL01` | PREMIUM yatırma | ≤ 50.000 | 50.000,01 | Red | Red | ✔ |
| BVA-07 | `withdraw_tamBakiye_cekilebilmeli` | çekim / bakiye | amount ≤ bakiye | = bakiye (500) | Kabul, bakiye 0 | "Yetersiz bakiye" | ✘ H-05 |
| BVA-08 | `withdraw_bakiyedenFazla_reddedilmeli` | çekim / bakiye | amount ≤ bakiye | bakiye + 0,01 | Red (422) | Red | ✔ |
| BVA-09 | `withdraw_standartGunlukLimit_tam5000` | STANDARD günlük toplam | ≤ 5.000 | 5.000,00 | Kabul | Kabul | ✔ |
| BVA-10 | `withdraw_standartGunlukLimit_5000TL01` | STANDARD günlük toplam | ≤ 5.000 | 5.000,01 | Red | Red | ✔ |
| BVA-11 | `withdraw_premiumGunlukLimit_tam20000` | PREMIUM günlük toplam | ≤ 20.000 | 20.000,00 | Kabul | "Günlük çekim limiti aşıldı" | ✘ H-06 |
| BVA-12 | `withdraw_premiumGunlukLimit_20000TL01` | PREMIUM günlük toplam | ≤ 20.000 | 20.000,01 | Red | Red | ✔ |
| BVA-13 | `createAccount_baslangicSifir_kabul` | initialBalance | ≥ 0 | 0,00 | Kabul | Kabul | ✔ |
| BVA-14 | `createAccount_baslangicEksiBirKurus_reddedilmeli` | initialBalance | ≥ 0 | −0,01 | Red | Kabul | ✘ H-01 |

### 2.3 Karar Tablosu (Transfer, R-4.x)

Koşullar:

- **C1** kaynak ACTIVE mi?
- **C2** hedef ACTIVE mi?
- **C3** kaynak ≠ hedef mi?
- **C4** tutar ≤ kaynak bakiyesi mi?
- **C5** hedef var mı?

| Koşul / Eylem | K1 | K2 | K3 | K4 | K5 | K6 | K7 | K8 | K9 |
|---------------|----|----|----|----|----|----|----|----|----|
| C1 kaynak ACTIVE | E | H (FROZEN) | E | E | E | E | E | H (CLOSED) | E |
| C2 hedef ACTIVE | E | E | H (FROZEN) | H (CLOSED) | E | E | E | E | – |
| C3 kaynak ≠ hedef | E | E | E | E | **H** | E | E | E | E |
| C4 tutar ≤ bakiye | E | E | E | E | E | **H** | = (tamamı) | E | E |
| C5 hedef var | E | E | E | E | E | E | E | E | **H** |
| **Eylem:** transfer yap | ✔ | | | | | | ✔ | | |
| **Eylem:** 409 durum hatası | | ✔ | ✔ | ✔ | | | | ✔ | |
| **Eylem:** 400 geçersiz girdi | | | | | ✔ | | | | |
| **Eylem:** 422 yetersiz bakiye | | | | | | ✔ | | | |
| **Eylem:** 404 bulunamadı | | | | | | | | | ✔ |
| Test ID | DT-01 | DT-02 | DT-03 | DT-04 | DT-05 | DT-06 | DT-07 | DT-08 | DT-09 |
| Sonuç | ✔ | ✔ | ✘ H-08 | ✘ H-08 | ✘ H-09 | ✔ | ✔ | ✔ | ✔ |

Hesap türüne göre limitler için ikinci bir karar tablosu kuruldu. Koşullar: tür (STANDARD/PREMIUM) ×
işlem (yatırma/çekim/transfer):

| Test ID | Test metodu | Kural | Sonuç |
|---------|-------------|-------|-------|
| DT-10 | `limit_transferGunlukCekimLimitineDahilDegil` | Transfer günlük çekim limitine sayılmaz (Bölüm 3) | ✔ |
| DT-11 | `limit_hesapTuruneGoreYatirmaLimiti` | 20.000 TL: STANDARD'a red, PREMIUM'a kabul | ✔ |
| DT-12 | `limit_hesapTuruneGoreCekimLimiti` | 6.000 TL: STANDARD'dan red, PREMIUM'dan kabul | ✔ |

### 2.4 Durum Geçiş Tablosu

Durumlar: ACTIVE, FROZEN, CLOSED. Olaylar: freeze, unfreeze, close (Bölüm 4.2).

| Test ID | Test metodu | Başlangıç Durumu | Olay | Beklenen Durum | Gerçekleşen Durum | Sonuç |
|---------|-------------|------------------|------|----------------|-------------------|-------|
| ST-01 | `hesap_aktiftenDonduruldu` | ACTIVE | freeze | FROZEN (bakiye korunur) | FROZEN | ✔ |
| ST-02 | `hesap_aktifHesapCozulemez` | ACTIVE | unfreeze | Red, ACTIVE | Red, ACTIVE | ✔ |
| ST-03 | `hesap_aktiftenKapali` | ACTIVE (bakiye 0) | close | CLOSED | CLOSED | ✔ |
| ST-04 | `hesap_bakiyeliAktifHesapKapatilamaz` | ACTIVE (bakiye 500) | close | Red, ACTIVE (R-7.2) | **CLOSED**, bakiye 500 kapalı hesapta | ✘ H-11 |
| ST-05 | `hesap_dondurulmusHesapTekrarDondurulamaz` | FROZEN | freeze | Red (R-5.1) | FROZEN, istisna yok | ✘ H-10 |
| ST-06 | `hesap_donduruldutanAktife` | FROZEN | unfreeze | ACTIVE | ACTIVE | ✔ |
| ST-07 | `hesap_dondurulmusHesapKapatma_bakiyeSifirsa` | FROZEN (bakiye 0) | close | CLOSED | CLOSED | ✔ |
| ST-08 | `hesap_bakiyeliDondurulmusHesapKapatilamaz` | FROZEN (bakiye 300) | close | Red, FROZEN | **CLOSED** | ✘ H-11 |
| ST-09 | `hesap_kapaliHesapDondurulamaz` | CLOSED | freeze | Red | Red | ✔ |
| ST-10 | `hesap_kapaliHesapYenidenAcilamaz` | CLOSED | unfreeze | Red | Red | ✔ |
| ST-11 | `hesap_kapaliHesapTekrarKapatilamaz` | CLOSED | close | Red | Red | ✔ |

---

## 3. Beyaz Kutu Test Sonuçları

Dosya: `src/test/java/tr/edu/sakarya/bil002/whitebox/AccountServiceWhiteBoxTest.java`. 19 test:
13 yeşil, 6 `@hata`. Kapsama ölçümü tüm testlerin, yani zorunlu ve `@hata` testlerin birlikte
koşturulmasıyla yapıldı (CI'daki gibi). Sonuç `docs/kapsama/jacoco.csv` dosyasında.

- **Branch Coverage (`tr.edu.sakarya.bil002.service`): %98 (51/52)**: `AccountService` %100 (46/46), `TransactionService` %75 (5/6 → 1 dal eksik).
- **Statement (satır) Coverage (`service`): %100 (132/132)**, komut kapsamı %100 (669/669).

![JaCoCo service paketi](img/jacoco-service.png)

![JaCoCo genel](img/jacoco-genel.png)

| Metot | Dal (koşul) | Test Metodu | Kapsandı mı? |
|-------|-------------|-------------|--------------|
| `createAccount` | `ownerName == null \|\| isBlank()`; tür ∈ {STANDARD, PREMIUM}; `initialBalance != null` (E/H) | WB-12 `createAccount_tumDallar`, EP-07/08/09/11 | ✔ tümü |
| `generateAccountNumber` | rastgele çakışma (aynı sayı iki kez) | WB-13 `createAccount_cakisanRastgeleNumara_benzersizOlmali` (`ReflectionTestUtils` ile sıralı `Random`) | ✔ (H-15'i kanıtlar) |
| `deposit` | `amount == null`, `amount < 0`, `requireActive`, limit | WB-14, EP-01..06, BVA-01..06 | ✔ |
| `withdraw` | `amount == null \|\| amount <= 0`, yetersiz bakiye, günlük limit | WB-14, EP-14, BVA-07..12 | ✔ |
| `checkDepositLimit` | STANDARD/PREMIUM × `amount > limit` E/H | BVA-03..06, WB-16 | ✔ |
| `checkDailyWithdrawalLimit` | STANDARD `total > limit` E/H; PREMIUM `total >= limit` E/H | WB-07, WB-08, WB-09 (`@hata`) | ✔ (H-06) |
| `transfer` | `amount == null \|\| <= 0`, kaynak/hedef bulunamadı, yetersiz bakiye | WB-15, DT-01..09 | ✔ |
| `validateTransferParties` | `source.status != ACTIVE` | DT-02, DT-08 | ✔ (hedef için dal **yok** → H-08) |
| `freezeAccount` / `unfreezeAccount` | `status == CLOSED`, `status != FROZEN` | WB-17, ST-01..11 | ✔ |
| `closeAccount` | `status == CLOSED` | ST-03, ST-11 | ✔ (bakiye dalı **yok** → H-11) |
| `calculateInterest` | `type == PREMIUM` E/H, `requireActive` | WB-01..06 | ✔ (H-12) |
| `getTransactionHistory`, `getAllAccounts`, `findAccount` | var / yok | WB-18, WB-19 | ✔ |
| `TransactionService.getDailyWithdrawalTotal` | yalnızca SUCCESS ve WITHDRAWAL; **tarih** | WB-10 (`@hata`, dünkü kayıt repository ile eklendi), WB-11 | ✔ (H-07) |
| `TransactionService.basariliToplam` (TDD) | `type == tip` E/H, `status == SUCCESS` E/**H** | TDD-01..05 | ✘ 1 dal |

**Kapsanamayan dal ve nedeni:** `TransactionService.java:63` satırındaki `t.getStatus() == SUCCESS`
koşulunun **yanlış** dalı. Bu dal, işlem geçmişinde `FAILED` kayıt bulunmasını gerektirir. Uygulama
**H-13** nedeniyle hiçbir zaman `FAILED` kayıt üretmez; `record()` her zaman `SUCCESS` yazar. Bu yüzden
dal, uygulamanın genel arayüzünden (servis/API) erişilemez durumdadır. Bu kodu repository'ye elle FAILED
kayıt ekleyerek kapsamak mümkündü, ancak gerçek kullanımda erişilemeyen bir dalı yapay olarak kapsamak
yerine bu eksik kapsama H-13'ün bir **yan kanıtı** olarak bırakıldı. Diğer paketlerdeki (dto, model,
exception) kapsanmayan satırlar çağrılmayan getter/setter'lar ve istisna işleyicisinin kullanılmayan
dallarıdır; iş mantığı içermez.

Beyaz kutu testinin bulduğu, kara kutuyla görülmesi zor hatalar:

- **WB-10 → H-07:** Dünkü çekim kaydı doğrudan repository'ye eklendi. Bugün hiç çekim yapılmamış olmasına
  rağmen 2.000 TL'lik çekim "Günlük çekim limiti aşıldı: 5000.0 TL" ile reddedildi. Aynı gün içinde
  çalışan kara kutu testi bunu göremez.
- **WB-13 → H-15:** `Random` alanı aynı sayıyı iki kez döndürecek biçimde sabitlendi. İki farklı
  hesaba aynı numara verildi: `7000933900`. Kod okunmadan bu senaryo kurulamazdı.
- **WB-03 → H-12:** PREMIUM 2.500,50 TL için beklenen 2.510,92, gerçekleşen 2.510,50. `longValue()`
  kuruşu atıyor ve sonuç ayrıca yuvarlanmıyor.

---

## 4. TDD Uygulaması

- **Özellik:** Hesap özeti uç noktası `GET /api/accounts/{accountNumber}/summary`. Dönen değerler:
  `accountNumber`, toplam başarılı yatırılan (`totalDeposited`), toplam başarılı çekilen
  (`totalWithdrawn`), işlem sayısı (`transactionCount`). Transfer ve faiz, toplamlara girmez ama sayıya
  girer. Olmayan hesap için 404 döner (R-10.2 ile tutarlı).
- **Kırmızı (Red):** Commit `b94b619`. `tdd/HesapOzetiTddTest.java` içinde TDD-01..04 yazıldı, üretim
  kodu yokken çalıştırıldı. 4 testten 3'ü başarısız oldu. Çıktı `docs/tdd/1-red-cikti.txt` dosyasında:
  ```
  Status = 404  Body = {"status":404,"error":"Not Found","message":"No static resource api/accounts/7487441607/summary." ...}
  [ERROR] HesapOzetiTddTest.ozet_yatirmaVeCekimSonrasi_dogruToplamlar:47 Status expected:<200> but was:<404>
  [ERROR] HesapOzetiTddTest.ozet_yeniHesap_sifirlar:60 Status expected:<200> but was:<404>
  [ERROR] HesapOzetiTddTest.ozet_transferVeFaiz_toplamlaraGirmez:75 Status expected:<200> but was:<404>
  [ERROR] Tests run: 4, Failures: 3, Errors: 0, Skipped: 0
  ```
  TDD-04 (olmayan hesap → 404) tesadüfen geçti, çünkü uç nokta hiç yoktu. Bu test yeşil aşamada asıl
  anlamını kazanır: 404'ün kaynağı "statik kaynak yok" değil, "hesap bulunamadı" olmalıdır ve test
  JSON hata gövdesini de doğrular.
- **Yeşil (Green):** Commit `ca0ce4c`. Testleri geçiren en küçük değişiklik yapıldı: `dto/AccountSummary`
  record'u, `AccountService.getAccountSummary` (önce `getAccount` çağrısı, böylece 404) ve controller'a
  `@GetMapping("/{accountNumber}/summary")`. Toplamlar ilk sürümde servis içinde stream ile hesaplandı.
  Sonuç: `Tests run: 4, Failures: 0` (`docs/tdd/2-green-cikti.txt`).
- **Yeniden düzenleme (Refactor):** Commit `a5a1885`. İşlem kayıtlarını toplama sorumluluğu
  `TransactionService.summarize` metoduna taşındı. Tekrarlanan filtre, `basariliToplam(islemler, tip)`
  yardımcısına çıkarıldı. Servis katmanını doğrudan test eden TDD-05 eklendi. Sonuç: 5/5 yeşil,
  Checkstyle 0 ihlal (`docs/tdd/3-refactor-cikti.txt`).
- **İlgili commit'ler:** `b94b619 test(red)` → `ca0ce4c feat(green)` → `a5a1885 refactor`.
  Kasıtlı hatalar düzeltilmedi; `src/main` altına yalnızca bu özellik eklendi.

---

## 5. BDD Senaryoları

Cucumber 7 + JUnit Platform, Türkçe Gherkin (`# language: tr`). Adım tanımları
`src/test/java/.../bdd/` altında. Ortak adımlar `OrtakAdimlar` içinde, senaryo durumu `@ScenarioScope`
ile tutulan `SenaryoBaglami` bileşeninde. `{tutar}` özel parametre tipi "10.000,01" gibi Türkçe para
biçimini çözer. Kasıtlı hatayı yakalayan senaryo veya `Örnekler` satırları `@hata` ile etiketlendi.
Örnek dosya (`ornek_senaryo.feature`) değiştirilmedi ve sayıma dahil edilmedi.

| Feature Dosyası | Senaryo Sayısı (örnek koşusu) | Açıklama | Sonuç |
|-----------------|-------------------------------|----------|-------|
| `hesap_acma.feature` | 4 (8) | Geçerli açılış, null bakiye, geçersiz ad/tür (taslak), negatif bakiye (taslak, `@hata`) | 6 ✔, 2 ✘ H-01 |
| `para_yatirma_limitleri.feature` | 5 (10) | Limit içi/üstü tutarlar (taslak, STANDARD/PREMIUM), 0 ve negatif tutar, FROZEN hesap, FAILED kaydı | 8 ✔, 2 ✘ (H-03, H-13) |
| `para_cekme.feature` | 6 (10) | Kısmi çekim, bakiyenin tamamı, bakiyeden fazlası, günlük limit (taslak), FROZEN hesap, FAILED kaydı | 6 ✔, 4 ✘ (H-05, H-06, H-04, H-13) |
| `transfer.feature` | 6 (8) | `Geçmiş` ile iki hesap; başarılı transfer, bakiye yeterliliği (taslak), FROZEN kaynak/hedef, CLOSED hedef, aynı hesap | 5 ✔, 3 ✘ (H-08 ×2, H-09) |
| `hesap_durumu.feature` | 5 (11) | Geçerli geçişler (taslak), aktif hesabı çözme, CLOSED son durum (taslak), FROZEN→freeze, bakiyeli kapatma (taslak) | 8 ✔, 3 ✘ (H-10, H-11 ×2) |
| `faiz.feature` | 3 (7) | Gereksinimdeki örnek faiz tablosu (taslak, kuruşlu satırlar `@hata`), FROZEN ve CLOSED hesaba faiz | 4 ✔, 3 ✘ H-12 |
| **Toplam (kendi dosyalarım)** | **29 senaryo / 54 örnek** | + `ornek_senaryo.feature` 2 örnek | **37 ✔ + 2 örnek ✔, 17 ✘ (tamamı `@hata`)** |

Örnek senaryo (`para_cekme.feature`):

```gherkin
@hata
Senaryo: Bakiyenin tamamı çekilebilir
  Diyelim ki "Deniz" adına bakiyesi 750 TL olan aktif bir STANDARD hesap var
  Eğer ki "Deniz" hesabından 750 TL çekilmek istenir
  O zaman işlem başarılı olmalı
  Ve "Deniz" hesabının bakiyesi 0 TL olmalı
```

Gerçekleşen: `İşlemin başarılı olması bekleniyordu ama reddedildi: InsufficientBalanceException: Yetersiz bakiye` (H-05).

---

## 6. Entegrasyon ve API Testleri

İki katmanda yapıldı:

1. **MockMvc entegrasyon testleri:** `integration/AccountControllerIntegrationTest` (API-01..21) ve
   `TransactionControllerIntegrationTest` (API-22..27). Tam Spring bağlamı ve H2 kullanılır. HTTP kodu
   ve JSON gövdesi (`jsonPath`) birlikte doğrulanır. 29 testin 18'i yeşil, 11'i `@hata`.
2. **Postman koleksiyonu:** `docs/postman/bankaccount.postman_collection.json` (33 istek, 61 `pm.test`
   doğrulaması). Hesap numaraları `pm.environment.set` ile istekler arasında taşınır. Yerel ve canlı
   için iki environment dosyası var. Koşu newman 6 ile yapıldı:
   - yerel sonuç: `docs/postman/sonuclar/newman-yerel.txt`
   - JUnit çıktısı: `newman-yerel-junit.xml`
   - sonuç: 61 doğrulamadan 52'si geçti. Kırmızı olan 9'u isimlerinde `[H-xx]` taşıyan, kasıtlı
     hataları kanıtlayan doğrulamalardır.
   - ortalama yanıt süresi 22 ms.

| Test ID | Metot | Endpoint | Beklenen Kod | Gerçekleşen Kod | Sonuç |
|---------|-------|----------|--------------|-----------------|-------|
| API-01 | POST | `/api/accounts` (geçerli) | 201 | 201 | ✔ |
| API-02 | POST | `/api/accounts` (boş ad) | 400 | 400 | ✔ |
| API-03 | POST | `/api/accounts` (geçersiz/eksik tür) | 400 | 400 | ✔ |
| API-04 | POST | `/api/accounts` (bozuk JSON) | 400 | 400 | ✔ |
| API-05 | POST | `/api/accounts` (initialBalance −100) | 400 | **201** | ✘ H-01 |
| API-06 | GET | `/api/accounts` | 200 | 200 | ✔ |
| API-07 | GET | `/api/accounts/{no}` | 200 | 200 | ✔ |
| API-08 | GET | `/api/accounts/0000000000` (yok) | 404 | **200**, boş gövde | ✘ H-14 |
| API-09 | POST | `/api/accounts/{no}/deposit` | 200 | 200 | ✔ |
| API-10 | POST | `/deposit` (amount yok / hesap yok) | 400 / 404 | 400 / 404 | ✔ |
| API-11 | POST | `/deposit` (FROZEN / limit aşımı) | 409 / 422 | 409 / 422 | ✔ |
| API-12 | POST | `/deposit` (amount = 0) | 400 | **200** | ✘ H-03 |
| API-13 | POST | `/withdraw` (geçerli / yetersiz / negatif) | 200 / 422 / 400 | 200 / 422 / 400 | ✔ |
| API-14 | POST | `/withdraw` (FROZEN hesap) | 409 | **200** | ✘ H-04 |
| API-15 | POST | `/freeze`, `/unfreeze`, aktif hesabı unfreeze | 200 / 200 / 409 | 200 / 200 / 409 | ✔ |
| API-16 | POST | `/freeze` (zaten FROZEN) | 409 | **200** | ✘ H-10 |
| API-17 | POST | `/close` (bakiye 0) / tekrar | 200 / 409 | 200 / 409 | ✔ |
| API-18 | POST | `/close` (bakiyeli) | 409 | **200** | ✘ H-11 |
| API-19 | POST | `/interest` (STANDARD 12.000 / FROZEN) | 200, 12.030 / 409 | 200, 12.030 / 409 | ✔ |
| API-20 | POST | `/interest` (PREMIUM 1.000) | 200, bakiye 1.004,17 | 200, bakiye **1.004,0** | ✘ H-12 |
| API-21 | GET | `/api/accounts/{no}/transactions` | 200 (en yeni ilk) / 404 | 200 / 404 | ✔ |
| API-22 | POST | `/api/transactions/transfer` | 200 | 200 | ✔ |
| API-23 | POST | `/transfer` (eksik alan, amount ≤ 0 / hesap yok) | 400 / 404 | 400 / 404 | ✔ |
| API-24 | POST | `/transfer` (FROZEN kaynak / yetersiz) | 409 / 422 | 409 / 422 | ✔ |
| API-25 | POST | `/transfer` (FROZEN hedef) | 409 | **200** | ✘ H-08 |
| API-26 | POST | `/transfer` (aynı hesap) | 400 | **200** | ✘ H-09 |
| API-27 | GET | `/api/transactions/{no}` | 200 / 404 | 200 / 404 | ✔ |
| CONC-01 | POST ×400 | 16 iş parçacığı × 25 eşzamanlı `deposit` (10 TL) | bakiye 5.000 | **1.510** | ✘ H-16 |
| CONC-02 | POST ×400 | eşzamanlı A↔B transfer, toplam 100.000 | 100.000 | **99.957** (koşudan koşuya değişir) | ✘ H-16 / H-17 |

### 6.1 Canlı Servis Kabul ve Keşif Testi

Betik: `canli-servis/kabul_testi.py`. Yalnızca Python standart kütüphanesini kullanır ve temel adresi
`BIL002_BASE_URL` ortam değişkeninden okur. Token hiçbir dosyaya yazılmaz.

Betik, `GEREKSINIMLER.md`'deki kuralları yalnızca HTTP üzerinden sistematik olarak dener (LV-01..LV-23).
`--eszamanli` seçeneğiyle iki eşzamanlılık kontrolü de yapar (LV-C1, LV-C2). Canlı koşunun tamamı
(kabul + newman + JMeter) tek komutla çalışır. Betik token'ı ekrana yazdırmadan ister ve sonuç
dosyalarında geçerse `<TOKEN>` ile değiştirir:

```powershell
powershell -ExecutionPolicy Bypass -File canli-servis\canli_calistir.ps1
```

Yerel kopyaya karşı sonuç (`canli-servis/sonuclar/kabul_yerel.md`): 25 kontrolün **15'i gereksinimden
sapıyor**. Sapan kontroller ve karşılık gelen hatalar:

| Kontrol | Hata |
|---------|------|
| LV-04 | H-01 |
| LV-05 | H-14 |
| LV-06 | H-03 |
| LV-10 | H-05 |
| LV-11 | H-06 |
| LV-13 | H-04 |
| LV-14 | H-13 |
| LV-15 | H-08 |
| LV-16 | H-09 |
| LV-18 | H-10 |
| LV-19 | H-11 |
| LV-21, LV-22 | H-12 |
| LV-C1, LV-C2 | H-16 |

Canlı servise karşı sonuç (`canli-servis/sonuclar/kabul_canli.md`): yine **25 kontrolden 15 sapma**, aynı kontrollerde. Ayrıntı Bölüm 7.2'de.

---

## 7. Performans Testi Sonuçları

Test planı: `performans/bankaccount-yuk-testi.jmx` (JMeter 5.6.3). Tüm değerler `-J` parametresiyle
değiştirilebilir. Aynı plan hem yerelde hem canlı serviste (`-Jprotokol=https -Jsunucu=lab.mykucukkara.com
-Jport=443 -JonEk=/s/<TOKEN>`) çalışır.

- **setUp:** Üç PREMIUM hesap açılır: yatırma hesabı (1.000 TL), transfer A ve B (50.000'er TL).
  `User-Agent: Mozilla/5.0` başlığı eklenir.
- **Senaryo 1 (bakiye tutarlılığı):** 50 sanal kullanıcı, 5 sn rampa, 60 sn süre. Her döngüde aynı
  hesaba 10 TL `deposit` ve bakiye sorgusu yapılır; 100 ms düşünme süresi vardır. Başarılı yatırmalar
  `AtomicInteger` ile sayılır.
- **Senaryo 2 (transfer atomikliği):** 20 sanal kullanıcı, 30 sn. A→B 7 TL ve B→A 3 TL transferleri
  eşzamanlı yapılır.
- **tearDown:** Son bakiyeler okunur. Groovy ile **beklenen = başlangıç + başarılı × tutar** ve
  **A + B = 100.000** kontrolleri yapılır ve sonuç `tutarlilik.txt` dosyasına yazılır.

### 7.1 Yerel çalıştırma (localhost:8080)

Komut: `jmeter -n -t performans/bankaccount-yuk-testi.jmx -l sonuclar.jtl -e -o html-rapor`

Sonuçlar `performans/sonuclar/yerel/` altında: `sonuclar.jtl`, `ozet.md`/`ozet.csv`, `html-rapor/`,
`tutarlilik.txt`.

| Senaryo | Kullanıcı Sayısı | Ort. Yanıt Süresi (ms) | 90p (ms) | Throughput (istek/sn) | Hata % |
|---------|------------------|------------------------|----------|-----------------------|--------|
| 01 POST deposit (10 TL) | 50 | 2,8 | 4 | 219,8 | 0,00 |
| 02 GET bakiye sorgula | 50 | 1,9 | 3 | 220,0 | 0,00 |
| 03 POST transfer A→B (7 TL) | 20 | 3,9 | 6 | 84,8 | **22,53** (571 × HTTP 500) |
| 04 POST transfer B→A (3 TL) | 20 | 3,9 | 6 | 84,8 | **21,94** (554 × HTTP 500) |
| **Toplam** (31.377 istek, 92 sn) | 70 | 2,6 | 4 | 348,9 | 3,59 |

![JMeter yerel dashboard](img/jmeter-yerel-dashboard.png)

**Tutarlılık bulguları (`tutarlilik.txt`):**

- **Senaryo 1:** 13.171 yatırma isteği HTTP 200 döndü. Beklenen son bakiye 1.000 + 13.171 × 10 =
  **132.710 TL**, gerçekleşen **33.440 TL**. Kullanıcıya "başarılı" denmiş **99.270 TL kayboldu**.
  Bu, işlemlerin yaklaşık %75'idir. Hata oranı %0 göründüğü için yanıt süresi ve hata yüzdesine bakan
  bir performans testi bu hatayı göremezdi. Hatayı ortaya çıkaran, test sonunda yapılan tutarlılık
  kontrolüdür. → **H-16**
- **Senaryo 2:** Son bakiyeler A = 46.906, B = 52.958, toplam **99.864 TL**. Sistemden **136 TL**
  kayboldu (G-5 atomiklik ihlali). Ayrıca transferlerin ~%22'si **HTTP 500** döndü. Sunucu günlüğünde
  `Deadlock detected` (H2) görülüyor: A→B ve B→A transferleri iki satırı ters sırada kilitliyor.
  Gereksinim tablosunda 500 yalnızca "beklenmeyen sunucu hatası" içindir. Geçerli bir transferin
  eşzamanlılık nedeniyle 500 ile düşmesi ayrı bir hata olarak kaydedildi. → **H-17**
- **Yanıt süresi yorumu:** Ortalama ve 90p değerleri çok düşük (2–6 ms), throughput ~350 istek/sn. Yani
  servisin darboğazı hız değil **doğruluk**. Yük altında hızlı ama yanlış sonuç üretiyor.

### 7.2 Canlı servis (lab.mykucukkara.com)

Aynı plan, aynı parametrelerle canlı örneğe karşı `canli-servis/canli_calistir.ps1` ile koşturulur.
Sonuçlar `performans/sonuclar/canli/`, `canli-servis/sonuclar/kabul_canli.md` ve
`docs/postman/sonuclar/newman-canli.txt` dosyalarına yazılır.

<!-- CANLI_SONUC_BASLANGIC -->
Koşu tarihi: 17 Aralık 2026, 19:33–19:47. Ortam: canlı örnek (`https://lab.mykucukkara.com/s/<TOKEN>`).
Token hiçbir dosyada yer almıyor, betik çıktı dosyalarında `<TOKEN>` ile değiştirdi.

**a) Kabul ve keşif testi** (`canli-servis/sonuclar/kabul_canli.md`): 25 kontrolün **15'i gereksinimden
sapıyor**. Bu, yerel sonuçla birebir aynı: LV-04, 05, 06, 10, 11, 13, 14, 15, 16, 18, 19, 21, 22, C1, C2.
Böylece H-01, H-03–H-06, H-08–H-14 ve H-16 canlı serviste de **yeniden üretildi**. Eşzamanlılık kontrolleri:

| Kontrol | Beklenen | Gerçekleşen (canlı) | Hata |
|---------|----------|---------------------|------|
| LV-C1: 20 kullanıcı × 15 eşzamanlı yatırma (10 TL), PREMIUM 1.000 | 4.000,00 | **3.740,00** (260 TL kayıp) | H-16 |
| LV-C2: 20 kullanıcı A↔B transfer, toplam 100.000 | 100.000,00 | **99.994,00** | H-16 |

Gözlem: Eşzamanlı yük altında canlı sunucu TLS bağlantılarını sık sık kopardı (`ConnectionResetError`,
ara sıra `TimeoutError`). Betik bağlantı düzeyindeki bu hataları artan beklemeyle en fazla 5 kez
yeniden deniyor. HTTP 4xx/5xx yanıtları ise yeniden denenmiyor, çünkü onlar test edilen davranıştır.
Sıralı kontrollerde istekler arasına 0,2 sn bekleme kondu (saygılı kullanım).

**b) Postman koleksiyonu, newman** (`docs/postman/sonuclar/newman-canli.txt`, `newman-canli-junit.xml`):
33 istek, 61 doğrulama, **11 kırmızı**, ortalama yanıt süresi 159 ms. Kırmızıların 9'u, yereldeki gibi
`[H-xx]` etiketli kasıtlı hata doğrulamaları. Kalan 2'si "07 Yalnızca yerel" klasöründe: TDD ile
**bizim eklediğimiz** `/summary` uç noktası canlı sunucuda bulunmadığı için 404 dönüyor. Bu beklenen
bir sonuç, uygulama hatası değil.

**c) JMeter yük testi**: aynı plan, 50 + 20 kullanıcı, 60 + 30 sn. Sonuçlar `performans/sonuclar/canli/`
altında (`sonuclar.jtl`, `ozet.md`, `html-rapor/`, `tutarlilik.txt`).

| Senaryo | Kullanıcı Sayısı | Ort. Yanıt Süresi (ms) | 90p (ms) | Throughput (istek/sn) | Hata % |
|---------|------------------|------------------------|----------|-----------------------|--------|
| 01 POST deposit (10 TL) | 50 | 181,3 | 159 | 85,6 | 0,19 (10 soket hatası/zaman aşımı) |
| 02 GET bakiye sorgula | 50 | 165,7 | 157 | 86,0 | 0,04 (2 zaman aşımı) |
| 03 POST transfer A→B (7 TL) | 20 | 171,2 | 154 | 33,7 | 0,99 (7 × HTTP 500, 3 soket hatası) |
| 04 POST transfer B→A (3 TL) | 20 | 165,0 | 152 | 33,9 | 0,80 (8 × HTTP 500) |
| **Toplam** (12.265 istek, ~94 sn) | 70 | 172,6 | 157 | 136,0 | 0,24 |

![JMeter canlı dashboard](img/jmeter-canli-dashboard.png)

Tutarlılık bulguları (`performans/sonuclar/canli/tutarlilik.txt`):

- **Senaryo 1:** 5.127 yatırma HTTP 200 döndü. Beklenen bakiye 1.000 + 5.127 × 10 = **52.270 TL**,
  gerçekleşen **46.930 TL**. **5.340 TL** (534 başarılı işlem, yaklaşık %10) kayboldu → **H-16 canlıda
  kanıtlandı.**
- **Senaryo 2:** A = 46.510, B = 53.468, toplam **99.978 TL**. **22 TL** kayboldu (G-5) → **H-16**.
  15 transfer **HTTP 500** ile düştü → **H-17 canlıda da görüldü.**

**Yerel ve canlı karşılaştırması:**

| Ölçüt | Yerel | Canlı | Yorum |
|-------|-------|-------|-------|
| Ortalama / 90p yanıt (ms) | 2,6 / 4 | 172,6 / 157 | Fark; ağ, TLS ve ters vekil (reverse proxy) gecikmesinden geliyor. 90p ortalamadan düşük, çünkü birkaç istek 10–50 sn'lik zaman aşımına uğradı ve ortalamayı yukarı çekti. |
| Throughput (istek/sn) | 348,9 | 136,0 | Kullanıcılar yanıtı beklediği için gecikme arttıkça istek hızı düşüyor. |
| Kaybolan para / başarılı yatırma | %75 | %10 | Hata iki ortamda da var. Canlıda istekler daha seyrek çakıştığı için oran düşük. |
| Transferde HTTP 500 | %22 | %0,74 | Aynı neden: daha az çakışma, daha az kilitlenme. Ama sıfır değil. |
| Ağ kaynaklı hata (soket/zaman aşımı) | 0 | 15 istek | Yalnızca canlıda; uygulama hatası değil, altyapı gözlemi. Yine de istemci açısından yanıt alınamayan işlemler. |

**Sonuç:** Performans hedefleri açısından canlı servis yük altında kabul edilebilir hızda (90p ≈ 157 ms,
hata %0,24). Ancak **doğruluk** açısından başarısız. Hata oranı neredeyse sıfır görünürken kullanıcıya
"başarılı" denen paranın %10'u kayboluyor. Bu hata yalnızca test sonunda yapılan bakiye tutarlılık
kontrolüyle görülebiliyor.
<!-- CANLI_SONUC_BITIS -->

---

## 8. CI/CD Pipeline

`.github/workflows/` altındaki şablon iş akışı değiştirilmedi. Adımlar:

1. Checkstyle
2. Derleme
3. `mvn test -DexcludedGroups=hata` (zorunlu, yeşil olmalı)
4. `@hata` testleri (`continue-on-error`)
5. `@hata` özeti (Summary sayfası)
6. JaCoCo raporu ve artifact yükleme

Her push'ta pipeline **yeşil** tamamlandı. Örnek çalıştırmalar:
https://github.com/talhanl208/bil002-bankaccount-24010903021/actions

![GitHub Actions çalıştırması](img/ci-calistirma.png)

`@hata` adımı bilerek kırmızı biter (`continue-on-error`). Ekran görüntüsündeki "Process completed with exit code 1" notu bu adımdan gelir, iş akışının sonucu yine **Success** olur. Summary sayfasındaki `@hata` özeti (yerel koşuyla aynı sayılar):

- Toplam: **50**
- Hatayı yakalayan (kırmızı): **50**
- Geçen: **0**

Yani `@hata` etiketli her test gerçekten bir uygulama hatasını yakalıyor. Hata düzeltilmiş gibi görünen
(yeşile dönen) bir test yok.

---

## 9. Bulunan Hatalar

Numaralar, test yorumlarındaki `Rapor: H-xx` atıflarıyla birebir aynıdır. H-02 numarası kullanılmadı;
test kodundaki atıflar bozulmasın diye sonraki numaralar kaydırılmadı.

| Hata No | Açıklama | Gereksinim | Yakalayan test(ler) | Beklenen / Gerçekleşen | Hangi Teknikle Bulundu | Etki Seviyesi |
|---------|----------|------------|---------------------|------------------------|------------------------|---------------|
| H-01 | Negatif başlangıç bakiyesiyle hesap açılabiliyor | R-1.4 | EP-10, BVA-14, API-05, `hesap_acma.feature` (2 örnek), LV-04 | 400 / **201**, bakiye −100 | EP, BVA, BDD, API, statik inceleme | Yüksek |
| H-03 | 0 TL yatırma kabul ediliyor (`amount < 0` yerine `<= 0` olmalı) | R-2.2 | EP-02, BVA-01, API-12, `para_yatirma_limitleri.feature`, LV-06 | 400 / **200**, DEPOSIT/SUCCESS 0 TL kaydı | EP, BVA, BDD, API | Orta |
| H-04 | FROZEN/CLOSED hesaptan para çekilebiliyor | R-3.3 | EP-12, EP-13, API-14, `para_cekme.feature`, LV-13 | 409 / **200** (FROZEN); CLOSED'da 409 yerine **422** | EP, durum, BDD, API, kod incelemesi | **Kritik** |
| H-05 | Bakiyenin tamamı çekilemiyor (`>=` yerine `>` olmalı) | R-3.4 | BVA-07, `para_cekme.feature`, LV-10 | 200, bakiye 0 / **422 "Yetersiz bakiye"** | BVA, BDD | Orta |
| H-06 | PREMIUM hesaptan günlük tam 20.000 TL çekilemiyor | Bölüm 3, R-3.5 | BVA-11, WB-09, `para_cekme.feature` (taslak satırı), LV-11 | 200 / **422 "Günlük çekim limiti aşıldı: 20000.0 TL"** | BVA, beyaz kutu, BDD | Orta |
| H-07 | Günlük çekim toplamı tarih filtrelemiyor; önceki günlerin çekimleri bugünkü limite sayılıyor | G-6, Bölüm 3 | WB-10 | Dün 5.000 çekmiş hesaptan bugün 2.000: kabul / **422** | Beyaz kutu (kara kutuyla aynı gün içinde görülemez) | Yüksek |
| H-08 | Hedef hesap FROZEN veya CLOSED olsa da transfer yapılıyor | R-4.3 | DT-03, DT-04, API-25, `transfer.feature` (2), LV-15 | 409 / **200**; para kapalı hesaba gidiyor | Karar tablosu, BDD, API, **statik analiz (PMD)** | **Kritik** |
| H-09 | Bir hesap kendisine transfer yapabiliyor | R-4.4 | DT-05, API-26, `transfer.feature`, LV-16 | 400 / **200**, TRANSFER kaydı oluşuyor | Karar tablosu, BDD, API | Düşük |
| H-10 | Zaten FROZEN olan hesap tekrar dondurulabiliyor | R-5.1 | ST-05, API-16, `hesap_durumu.feature`, LV-18 | 409 / **200** | Durum geçişi, BDD, API | Düşük |
| H-11 | Bakiyesi olan hesap kapatılabiliyor; para kapalı hesapta kalıyor | R-7.2 | ST-04, ST-08, API-18, `hesap_durumu.feature` (2), LV-19 | 409 / **200**, durum CLOSED, bakiye 500 | Durum geçişi, BDD, API | **Kritik** |
| H-12 | Faiz kuruşları atıyor (`longValue()`), kuruşa yuvarlanmıyor | R-8.3 | WB-01, WB-02, WB-03, API-20, `faiz.feature` (3), LV-21, LV-22 | STANDARD 1.000 → 1.002,50 / **1.002,0**; PREMIUM 1.000 → 1.004,17 / **1.004,0**; 2.500,50 → 2.510,92 / **2.510,5** | Beyaz kutu, BDD (gereksinimdeki örnek tablo), API | Orta |
| H-13 | Reddedilen yatırma/çekim denemeleri için FAILED kaydı oluşmuyor | R-2.7, R-3.8, Bölüm 6 | EP-16, EP-17, `para_yatirma_limitleri.feature`, `para_cekme.feature`, LV-14 | 1 FAILED kayıt / **0** | EP, BDD, API; kapsama raporunda erişilemeyen dal | Orta (denetim izi kaybı) |
| H-14 | Olmayan hesap sorgusu 404 yerine 200 ve boş gövde dönüyor | R-10.2 | API-08, LV-05 | 404 / **200** | API (yalnızca HTTP katmanında görünür) | Orta |
| H-15 | Hesap numarası benzersizliği garanti değil (kontrol ve `unique` kısıtı yok) | R-1.5 | WB-13 | iki farklı numara / **ikisine de 7000933900** | Beyaz kutu, kod incelemesi | Orta (olasılık düşük, etkisi büyük) |
| H-16 | Eşzamanlı işlemlerde kayıp güncelleme (lost update): başarılı denen para kayboluyor | R-2.5, G-5 | CONC-01, CONC-02, LV-C1, LV-C2, JMeter tutarlılık kontrolü | Yerel JMeter: 132.710 / **33.440** TL; canlı JMeter: 52.270 / **46.930** TL; CONC-01: 5.000 / **1.510**; transfer toplamı 100.000 / **99.864** (yerel), **99.978** (canlı) | Performans/eşzamanlılık (**yalnızca yük altında**), kod incelemesi | **Kritik** |
| H-17 | Ters yönlü eşzamanlı transferler kilitlenip HTTP 500 dönüyor | G-5, Bölüm 7 (500 yalnızca beklenmeyen hata) | JMeter Senaryo 2 | 200 / yerelde **%22**, canlıda **%0,74** oranında 500 (`Deadlock detected`) | Performans (**yalnızca yük altında**) | Yüksek |

**Yalnızca eşzamanlılık / yük altında bulunanlar:** H-16 ve H-17. İkisi de **canlı serviste de** kanıtlandı: JMeter'de 5.340 TL kayıp, LV-C1'de 260 TL kayıp, 15 transferde HTTP 500 (Bölüm 7.2). Bu iki hata tek istekli
hiçbir testte (birim, BDD, API) görünmez. H-16'da her istek tek başına 200 döner ve doğru bakiyeyi
gösterir; hata ancak çok sayıda istekten sonra yapılan toplam kontrolünde ortaya çıkar.

**Yeniden üretme örneği (H-11, curl):**

```bash
NO=$(curl -s -X POST $BASE/api/accounts -H "Content-Type: application/json" \
     -d '{"ownerName":"Test","accountType":"STANDARD","initialBalance":500}' | jq -r .accountNumber)
curl -s -i -X POST $BASE/api/accounts/$NO/close   # beklenen 409; gerçekleşen 200, status CLOSED, bakiye 500
```

---

## 10. Sonuç ve Değerlendirme

- Her teknik farklı türde hatayı yakaladı. Tek bir teknik yeterli olmazdı:
  - **Sınır değer** analizi `<`/`<=` hatalarını yakaladı (H-03, H-05, H-06).
  - **Durum geçişi** ve **karar tablosu** eksik koşulları yakaladı (H-08–H-11).
  - **Beyaz kutu** testi, kara kutu testinin kuramayacağı senaryoları kurabildi (dünkü kayıt H-07,
    çakışan rastgele sayı H-15).
  - **Eşzamanlılık / performans** testi en ciddi hatayı buldu (H-16, H-17): tek tek her şey doğru
    görünürken yük altında para kayboluyor.
  - Statik analiz H-08'i hiç test çalıştırmadan işaret etti (PMD `UnusedFormalParameter`).
- Kapsama tek başına kalite göstergesi değildir. `AccountService` %100 dal kapsamasına rağmen 15 hata
  içeriyor, çünkü kapsama yalnızca **var olan** dalları ölçer. Eksik kontroller (hedef hesap durumu,
  kapatmada bakiye, tarih filtresi) kapsama raporunda hiç görünmez. Bunları gereksinim tabanlı kara
  kutu testleri buldu.
- En kritik bulgular: H-16 (para kaybı), H-11 (kapalı hesapta kalan para), H-08 (kapalı hesaba giden
  para), H-04 (dondurulmuş hesaptan çekim). Bunlar doğrudan müşteri parasını etkiler.
- Önerilen düzeltmeler (ödev gereği **uygulanmadı**):
  - Kod incelemesi tablosundaki koşul düzeltmeleri.
  - `Account` için `@Version` ve iyimser kilit veya `PESSIMISTIC_WRITE`.
  - Transferde kilitlerin hesap numarası sırasıyla alınması (deadlock önleme).
  - `accountNumber` için `unique` kısıtı.
  - `record()`'a durum parametresi eklenmesi.
- Öğrendiklerim: "hata oranı %0" bir performans testi başarı ölçütü değildir. Sonuç verisinin iş
  kuralına göre tutarlılığı ayrıca doğrulanmalıdır.

---

# KISIM 2 — Selenium + Cucumber (Web Otomasyonu)

Repo: https://github.com/talhanl208/bil002-selenium-cucumber-24010903021. Teknolojiler:

- Selenium 4.33
- Cucumber-JVM 7.18
- JUnit 5 Platform
- PicoContainer
- Java 17, Maven

### K2.1 Seçilen Uygulama

- **Site / uygulama:** https://the-internet.herokuapp.com: otomasyon pratiği için hazırlanmış, herkese
  açık demo sitesi.
- **Neden seçildi:**
  - Gerçek bir giriş akışı (doğru ve yanlış kimlik bilgisi, bildirim mesajları) ve asenkron yüklenen
    içerik aynı sitede, ayrı sayfalarda bulunuyor. Bu, explicit wait ve POM'u göstermek için ideal.
  - CAPTCHA veya ödeme yok. Girişte sitenin kendi sayfasında verdiği demo hesabı (`tomsmith`)
    kullanılır, kişisel veri girilmez.
  - Sınıfta sık seçilen saucedemo yerine farklı bir site seçilerek senaryolar özgün tutuldu.
- **Test edilen akışlar:**
  1. Giriş/çıkış (Form Authentication)
  2. Dinamik yüklenen içerik ve AJAX kontroller
  3. Form elemanları (açılır menü, onay kutuları)

### K2.2 Senaryo Tablosu

| Feature Dosyası | Senaryo Sayısı | Pozitif/Negatif | Scenario Outline? | Kısa Açıklama |
|-----------------|:--------------:|:---------------:|:-----------------:|---------------|
| `giris.feature` | 6 (2 + taslak 4 örnek) | 2 P / 4 N | Evet | Geçerli giriş → Secure Area ve bildirim. Çıkış. Yanlış şifre, yanlış kullanıcı, büyük harf duyarlılığı, boş alanlar → giriş sayfasında kalma ve hata bildirimi. |
| `dinamik_icerik.feature` | 4 (taslak 2 örnek + 2) | 4 P | Evet | `/dynamic_loading/1` (gizli öğe) ve `/2` (sonradan DOM'a eklenen öğe) → "Hello World!". Checkbox kaldır/geri getir. Devre dışı metin kutusunu etkinleştirip yazma. |
| `form_elemanlari.feature` | 3 (taslak 2 örnek + 1) | 3 P | Evet | Açılır menüde varsayılan seçenek ve Option 1/2 seçimi. Onay kutularının başlangıç durumu ve tıklamayla değişmesi. |
| **Toplam** | **13** | 9 P / 4 N | 3 taslak | Asgari koşullar (≥2 feature, ≥6 senaryo, ≥1 Scenario Outline, pozitif + negatif) karşılandı. |

### K2.3 Page Object Model Yapısı

Adım tanımları (`stepdefs/`) hiçbir locator içermez; yalnızca page metotlarını çağırır ve JUnit
`assert*` ile doğrular. Tarayıcı, `SurucuYoneticisi` tarafından senaryo başına bir kez açılır.
PicoContainer aynı örneği tüm adım sınıflarına ve kancalara verir. `@After` kancası, başarısız senaryoda
ekran görüntüsünü rapora ve `target/ekran-goruntuleri/` klasörüne ekler, ardından tarayıcıyı kapatır.

| Page Sınıfı | Sorumluluğu (hangi sayfa/eleman) |
|-------------|----------------------------------|
| `TemelSayfa` (soyut) | Ortak `WebDriverWait` (varsayılan 15 sn, `-Dbekleme` ile ayarlanır) yardımcıları: `gorunurOlsun`, `tiklanabilirOlsun`, `tikla`, `yaz`; `#flash` bildirim metni |
| `GirisSayfasi` | `/login`: `#username`, `#password`, giriş düğmesi, sayfa başlığı |
| `GuvenliAlanSayfasi` | `/secure`: URL'nin `/secure` olmasını bekleme, başlık, çıkış bağlantısı |
| `DinamikYuklemeSayfasi` | `/dynamic_loading/{1,2}`: Start düğmesi, `#loading` göstergesi, `#finish h4` sonucu |
| `DinamikKontrollerSayfasi` | `/dynamic_controls`: checkbox kaldır/geri getir, metin kutusunu etkinleştir, `#message` |
| `FormElemanlariSayfasi` | `/dropdown` (`Select` ile seçim) ve `/checkboxes` (sıraya göre onay kutusu) |

### K2.4 Bekleme (Wait) Stratejisi

- `Thread.sleep` hiçbir yerde kullanılmadı. Örtük bekleme kapatıldı (`implicitlyWait(Duration.ZERO)`),
  böylece örtük ve açık bekleme karışmaz.
- Her etkileşim `TemelSayfa` içinde `WebDriverWait` + `ExpectedConditions` ile yapılır:
  - yazmadan önce `visibilityOfElementLocated`
  - tıklamadan önce `elementToBeClickable`
  - giriş/çıkıştan sonra `urlContains("/secure")` / `urlContains("/login")`
- **Dinamik yükleme:** Yükleme çubuğu ~5 sn sürer. Bunun için varsayılandan 10 sn uzun ayrı bir `WebDriverWait` ile
  önce `invisibilityOfElementLocated(#loading)`, sonra sonuç metninin görünürlüğü beklenir. Örnek 2'de
  öğe başlangıçta DOM'da yoktur. `visibilityOfElementLocated` her yoklamada öğeyi yeniden aradığı için
  `NoSuchElementException` alınmaz.
- **AJAX kontroller:** Checkbox'ın kaldırılması `invisibilityOfElementLocated`, metin kutusunun
  etkinleşmesi `elementToBeClickable` ile beklenir. Ancak ondan sonra `#message` okunur.

### K2.5 Karşılaşılan Sorunlar ve Çözümler

Tablodaki satırlar, geliştirme sırasında karşılaşılan veya tasarımda baştan önlenen kırılganlıklardır.

| Sorun / risk | Çözüm |
|-------|-------|
| Bildirim kutusu (`#flash`) metni sonunda kapatma işareti `×` ve satır sonu içeriyor; `equals` kırılgan | `flashMesaji()` metni `×` olmadan ve kırpılmış döndürür; adım `contains` ile doğrular |
| `/dynamic_loading/2`'de sonuç öğesi Start'a basılana kadar DOM'da yok | Öğeyi önceden `findElement` ile almak yerine locator (`By`) ile her yoklamada arayan `ExpectedConditions` kullanıldı |
| GitHub Actions'taki ilk iki koşu kırmızıydı; yerelde de bir koşuda "Hatalı bilgilerle giriş reddedilir" örneği `StaleElementReferenceException` ile düştü (ekran görüntüsü kancası hatayı yakaladı). Neden: giriş formu gönderilince sunucu yönlendirmeyle **yeni bir sayfa** getiriyor; `urlContains("/login")` ve buton görünürlüğü eski sayfada da doğru olduğundan bekleme hemen sağlanıyor, ardından okunan buton yenilenen sayfada artık yok | `girisYap` ve `cikisYap` tıklamadan sonra `ExpectedConditions.stalenessOf(eskiButon)` ile eski sayfanın DOM'dan düşmesini bekliyor. Böylece sonraki adımlar her zaman yeni sayfayı okuyor. Ayrıca bekleme üst sınırı `-Dbekleme` ile ayarlanabilir oldu (yerelde 15 sn, CI'da 20 sn). Düzeltmeden sonra yerelde art arda iki koşu ve CI 13/13 yeşil |
| Checkbox kaldırıldıktan sonra öğe DOM'dan silinir; önceden alınmış `WebElement` üzerinde `isDisplayed()` aynı `StaleElementReferenceException` riskini taşır | Varlık kontrolü her seferinde `findElements(...).isEmpty()` ile yeniden aranarak yapıldı |
| CI'da başarısız senaryonun log'u herkese açık görünmüyor | İş akışına, başarısız test mesajlarını GitHub annotation olarak yazan ve raporu/ekran görüntülerini artifact olarak yükleyen adım eklendi |
| Tarayıcı sürücüsünü elle indirme ve sürüm uyumu | Selenium Manager (Selenium 4.6+) sürücüyü otomatik indiriyor; `pom.xml`'de sürücü bağımlılığı yok |

### K2.6 Çalıştırma Sonucu

```
mvn test            (headless Chrome, Windows 11)
[INFO] Tests run: 13, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 144.6 s
[INFO] BUILD SUCCESS
```

![Kısım 2 Cucumber HTML raporu](img/kisim2-cucumber-raporu.png)

GitHub Actions (`ui-testleri.yml`) her push'ta aynı senaryoları ubuntu-latest üzerinde headless Chrome
ile çalıştırır ve `target/cucumber-raporu.html` dosyasını artifact olarak yükler.
