package tr.edu.sakarya.bil002.blackbox;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.function.Executable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import tr.edu.sakarya.bil002.exception.AccountNotFoundException;
import tr.edu.sakarya.bil002.exception.InsufficientBalanceException;
import tr.edu.sakarya.bil002.exception.InvalidAccountStateException;
import tr.edu.sakarya.bil002.exception.LimitExceededException;
import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.AccountStatus;
import tr.edu.sakarya.bil002.model.Transaction;
import tr.edu.sakarya.bil002.model.TransactionStatus;
import tr.edu.sakarya.bil002.model.TransactionType;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * Kara kutu testleri: yalnızca docs/GEREKSINIMLER.md belgesine bakarak yazılmıştır.
 *
 * <p>Test ID'leri rapordaki tablolarla birebir eşleşir:
 * EP-xx (denklik sınıfı), BVA-xx (sınır değer), DT-xx (karar tablosu), ST-xx (durum geçişi).
 * Kasıtlı bir hatayı yakalayan testler {@code @Tag("hata")} ile işaretlidir; yorumda rapordaki H-xx numarası
 * yazar.</p>
 *
 * <p>Her test kendi hesabını açar; testler birbirinin verisine dokunmaz.</p>
 */
@ExtendWith(SpringExtension.class)
@SpringBootTest
class AccountServiceBlackBoxTest {

    private static final double DELTA = 0.001;
    private static final String STANDARD = "STANDARD";
    private static final String PREMIUM = "PREMIUM";

    @Autowired
    private AccountService accountService;

    // ===================== Yardımcı metotlar =====================

    private Account hesapAc(String tur, double bakiye) {
        return accountService.createAccount("Kara Kutu Müşteri", tur, bakiye);
    }

    private Account dondurulmusHesap(double bakiye) {
        Account hesap = hesapAc(STANDARD, bakiye);
        accountService.freezeAccount(hesap.getAccountNumber());
        return hesap;
    }

    private Account kapaliHesap() {
        Account hesap = hesapAc(STANDARD, 0.0);
        accountService.closeAccount(hesap.getAccountNumber());
        return hesap;
    }

    private double bakiye(String no) {
        return accountService.getAccount(no).getBalance();
    }

    private AccountStatus durum(String no) {
        return accountService.getAccount(no).getStatus();
    }

    /**
     * İşlemin beklenen istisnayla reddedildiğini ve G-4 gereği bakiye/durumun değişmediğini doğrular.
     */
    private void reddedilmeli(Class<? extends Throwable> beklenen, String no, Executable islem) {
        double oncekiBakiye = bakiye(no);
        AccountStatus oncekiDurum = durum(no);
        assertThrows(beklenen, islem);
        assertEquals(oncekiBakiye, bakiye(no), DELTA, "G-4: reddedilen işlemde bakiye değişmemeli");
        assertEquals(oncekiDurum, durum(no), "G-4: reddedilen işlemde durum değişmemeli");
    }

    // ===================== EP TESTLERİ — Denklik Sınıfı Bölümleme =====================

    @Test
    @DisplayName("EP-01 deposit: geçerli tutar (0 < tutar <= limit) kabul edilir")
    void deposit_gecerliMiktar_basarili() {
        // R-2.5, R-2.6
        Account hesap = hesapAc(STANDARD, 1000.0);
        Account sonuc = accountService.deposit(hesap.getAccountNumber(), 500.0);
        assertEquals(1500.0, sonuc.getBalance(), DELTA);
        List<Transaction> gecmis = accountService.getTransactionHistory(hesap.getAccountNumber());
        assertEquals(1, gecmis.size());
        assertEquals(TransactionType.DEPOSIT, gecmis.get(0).getType());
        assertEquals(TransactionStatus.SUCCESS, gecmis.get(0).getStatus());
    }

    @Tag("hata")
    @Test
    @DisplayName("EP-02 deposit: tutar = 0 (geçersiz sınıf) reddedilmeli")
    void deposit_sifirMiktar_reddedilmeli() {
        // R-2.2: amount <= 0 (0 dahil) reddedilir. Rapor: H-03
        Account hesap = hesapAc(STANDARD, 100.0);
        reddedilmeli(IllegalArgumentException.class, hesap.getAccountNumber(),
                () -> accountService.deposit(hesap.getAccountNumber(), 0.0));
    }

    @Test
    @DisplayName("EP-03 deposit: negatif tutar (geçersiz sınıf) reddedilir")
    void deposit_negatifMiktar_reddedilmeli() {
        // R-2.2
        Account hesap = hesapAc(STANDARD, 100.0);
        reddedilmeli(IllegalArgumentException.class, hesap.getAccountNumber(),
                () -> accountService.deposit(hesap.getAccountNumber(), -50.0));
    }

    @Test
    @DisplayName("EP-04 deposit: FROZEN hesaba yatırma reddedilir")
    void deposit_dondurulmusHesap_reddedilmeli() {
        // R-2.3, §4.3
        Account hesap = dondurulmusHesap(250.0);
        reddedilmeli(InvalidAccountStateException.class, hesap.getAccountNumber(),
                () -> accountService.deposit(hesap.getAccountNumber(), 100.0));
    }

    @Test
    @DisplayName("EP-05 deposit: CLOSED hesaba yatırma reddedilir")
    void deposit_kapaliHesap_reddedilmeli() {
        // R-2.3, §4.3
        Account hesap = kapaliHesap();
        reddedilmeli(InvalidAccountStateException.class, hesap.getAccountNumber(),
                () -> accountService.deposit(hesap.getAccountNumber(), 100.0));
    }

    @Test
    @DisplayName("EP-06 deposit: var olmayan hesap -> hesap bulunamadı")
    void deposit_olmayanHesap_bulunamadi() {
        // R-2.1
        assertThrows(AccountNotFoundException.class, () -> accountService.deposit("9999999999", 100.0));
    }

    @Test
    @DisplayName("EP-07 createAccount: geçerli STANDARD hesap ACTIVE ve 10 haneli numarayla açılır")
    void createAccount_gecerliStandart_aktifOlusur() {
        // R-1.5, R-1.6, R-1.7, §2.1
        Account hesap = hesapAc(STANDARD, 100.0);
        assertEquals(AccountStatus.ACTIVE, hesap.getStatus());
        assertTrue(hesap.getAccountNumber().matches("[1-9][0-9]{9}"),
                "Hesap numarası 10 haneli olmalı ve 0 ile başlamamalı: " + hesap.getAccountNumber());
        assertEquals(100.0, hesap.getBalance(), DELTA);
        assertTrue(accountService.getTransactionHistory(hesap.getAccountNumber()).isEmpty(),
                "R-1.7: hesap açılışında işlem kaydı oluşmamalı");
    }

    @Test
    @DisplayName("EP-08 createAccount: null, boş ve yalnızca boşluk içeren ad reddedilir")
    void createAccount_bosAd_reddedilmeli() {
        // R-1.1
        assertThrows(IllegalArgumentException.class, () -> accountService.createAccount(null, STANDARD, 10.0));
        assertThrows(IllegalArgumentException.class, () -> accountService.createAccount("", STANDARD, 10.0));
        assertThrows(IllegalArgumentException.class, () -> accountService.createAccount("   ", STANDARD, 10.0));
    }

    @Test
    @DisplayName("EP-09 createAccount: STANDARD/PREMIUM dışındaki tür ve null reddedilir")
    void createAccount_gecersizTur_reddedilmeli() {
        // R-1.2: büyük harf, birebir eşleşme
        assertThrows(IllegalArgumentException.class, () -> accountService.createAccount("Ali", "standard", 10.0));
        assertThrows(IllegalArgumentException.class, () -> accountService.createAccount("Ali", "GOLD", 10.0));
        assertThrows(IllegalArgumentException.class, () -> accountService.createAccount("Ali", null, 10.0));
    }

    @Tag("hata")
    @Test
    @DisplayName("EP-10 createAccount: negatif başlangıç bakiyesi reddedilmeli")
    void createAccount_negatifBaslangic_reddedilmeli() {
        // R-1.4: initialBalance negatif ise reddedilir. Rapor: H-01
        assertThrows(IllegalArgumentException.class, () -> accountService.createAccount("Ali", STANDARD, -500.0));
    }

    @Test
    @DisplayName("EP-11 createAccount: initialBalance null ise bakiye 0.0 kabul edilir")
    void createAccount_nullBaslangic_sifirKabul() {
        // R-1.3
        Account hesap = accountService.createAccount("Ali", PREMIUM, null);
        assertEquals(0.0, hesap.getBalance(), DELTA);
    }

    @Tag("hata")
    @Test
    @DisplayName("EP-12 withdraw: FROZEN hesaptan çekim reddedilmeli")
    void withdraw_dondurulmusHesap_reddedilmeli() {
        // R-3.3: FROZEN hesaptan çekim reddedilir (409). Rapor: H-04
        Account hesap = dondurulmusHesap(1000.0);
        reddedilmeli(InvalidAccountStateException.class, hesap.getAccountNumber(),
                () -> accountService.withdraw(hesap.getAccountNumber(), 100.0));
    }

    @Tag("hata")
    @Test
    @DisplayName("EP-13 withdraw: CLOSED hesaptan çekim durum hatasıyla (409) reddedilmeli")
    void withdraw_kapaliHesap_reddedilmeli() {
        // R-3.3 + §7: CLOSED hesapta işlem -> InvalidAccountState (409). Rapor: H-04
        Account hesap = kapaliHesap();
        reddedilmeli(InvalidAccountStateException.class, hesap.getAccountNumber(),
                () -> accountService.withdraw(hesap.getAccountNumber(), 10.0));
    }

    @Test
    @DisplayName("EP-14 withdraw: sıfır ve negatif tutar reddedilir")
    void withdraw_sifirVeNegatif_reddedilmeli() {
        // R-3.2
        Account hesap = hesapAc(STANDARD, 500.0);
        reddedilmeli(IllegalArgumentException.class, hesap.getAccountNumber(),
                () -> accountService.withdraw(hesap.getAccountNumber(), 0.0));
        reddedilmeli(IllegalArgumentException.class, hesap.getAccountNumber(),
                () -> accountService.withdraw(hesap.getAccountNumber(), -1.0));
    }

    @Test
    @DisplayName("EP-15 calculateInterest: FROZEN hesaba faiz uygulanmaz")
    void faiz_dondurulmusHesap_reddedilmeli() {
        // R-8.1
        Account hesap = dondurulmusHesap(1000.0);
        reddedilmeli(InvalidAccountStateException.class, hesap.getAccountNumber(),
                () -> accountService.calculateInterest(hesap.getAccountNumber()));
    }

    @Tag("hata")
    @Test
    @DisplayName("EP-16 deposit: reddedilen deneme için DEPOSIT/FAILED kaydı oluşmalı")
    void deposit_reddedilenDeneme_failedKaydiOlusmali() {
        // R-2.7 + Bölüm 6: reddedilen yatırma denemesi FAILED kaydı bırakır. Rapor: H-13
        Account hesap = dondurulmusHesap(300.0);
        assertThrows(InvalidAccountStateException.class,
                () -> accountService.deposit(hesap.getAccountNumber(), 100.0));
        List<Transaction> gecmis = accountService.getTransactionHistory(hesap.getAccountNumber());
        assertEquals(1, gecmis.size(), "Reddedilen deneme için 1 adet FAILED kayıt bekleniyordu");
        assertEquals(TransactionType.DEPOSIT, gecmis.get(0).getType());
        assertEquals(TransactionStatus.FAILED, gecmis.get(0).getStatus());
        assertEquals(300.0, gecmis.get(0).getBalanceAfter(), DELTA);
    }

    @Tag("hata")
    @Test
    @DisplayName("EP-17 withdraw: yetersiz bakiyeyle reddedilen deneme için WITHDRAWAL/FAILED kaydı oluşmalı")
    void withdraw_reddedilenDeneme_failedKaydiOlusmali() {
        // R-3.8 + Bölüm 6. Rapor: H-13
        Account hesap = hesapAc(STANDARD, 100.0);
        assertThrows(InsufficientBalanceException.class,
                () -> accountService.withdraw(hesap.getAccountNumber(), 500.0));
        List<Transaction> gecmis = accountService.getTransactionHistory(hesap.getAccountNumber());
        assertEquals(1, gecmis.size(), "Reddedilen deneme için 1 adet FAILED kayıt bekleniyordu");
        assertEquals(TransactionType.WITHDRAWAL, gecmis.get(0).getType());
        assertEquals(TransactionStatus.FAILED, gecmis.get(0).getStatus());
    }

    // ===================== BVA TESTLERİ — Sınır Değer Analizi =====================

    @Tag("hata")
    @Test
    @DisplayName("BVA-01 deposit: 0,00 TL (alt sınırın kendisi) reddedilmeli")
    void deposit_sifirTL_sinirDegeri() {
        // R-2.2: sınır 0, geçersiz tarafta. Rapor: H-03
        Account hesap = hesapAc(PREMIUM, 0.0);
        reddedilmeli(IllegalArgumentException.class, hesap.getAccountNumber(),
                () -> accountService.deposit(hesap.getAccountNumber(), 0.0));
    }

    @Test
    @DisplayName("BVA-02 deposit: 0,01 TL (en küçük geçerli tutar) kabul edilir")
    void deposit_birKurus_minimumGecerli() {
        // G-1, R-2.2
        Account hesap = hesapAc(STANDARD, 0.0);
        assertEquals(0.01, accountService.deposit(hesap.getAccountNumber(), 0.01).getBalance(), DELTA);
    }

    @Test
    @DisplayName("BVA-03 deposit: STANDARD tam 10.000,00 TL kabul edilir")
    void deposit_standartMaksimum_10000TL() {
        // Bölüm 3: limitler kapsayıcıdır
        Account hesap = hesapAc(STANDARD, 0.0);
        assertEquals(10_000.0, accountService.deposit(hesap.getAccountNumber(), 10_000.0).getBalance(), DELTA);
    }

    @Test
    @DisplayName("BVA-04 deposit: STANDARD 10.000,01 TL reddedilir")
    void deposit_standartMaksimumuAsan_10001TL() {
        // Bölüm 3, R-2.4
        Account hesap = hesapAc(STANDARD, 0.0);
        reddedilmeli(LimitExceededException.class, hesap.getAccountNumber(),
                () -> accountService.deposit(hesap.getAccountNumber(), 10_000.01));
    }

    @Test
    @DisplayName("BVA-05 deposit: PREMIUM tam 50.000,00 TL kabul edilir")
    void deposit_premiumMaksimum_50000TL() {
        Account hesap = hesapAc(PREMIUM, 0.0);
        assertEquals(50_000.0, accountService.deposit(hesap.getAccountNumber(), 50_000.0).getBalance(), DELTA);
    }

    @Test
    @DisplayName("BVA-06 deposit: PREMIUM 50.000,01 TL reddedilir")
    void deposit_premiumMaksimumuAsan_50000TL01() {
        Account hesap = hesapAc(PREMIUM, 0.0);
        reddedilmeli(LimitExceededException.class, hesap.getAccountNumber(),
                () -> accountService.deposit(hesap.getAccountNumber(), 50_000.01));
    }

    @Tag("hata")
    @Test
    @DisplayName("BVA-07 withdraw: bakiyenin tamamı çekilebilmeli (sonuç bakiye 0)")
    void withdraw_tamBakiye_cekilebilmeli() {
        // R-3.4: amount <= bakiye; bakiyenin tamamı çekilebilir. Rapor: H-05
        Account hesap = hesapAc(STANDARD, 750.0);
        Account sonuc = assertDoesNotThrow(() -> accountService.withdraw(hesap.getAccountNumber(), 750.0));
        assertEquals(0.0, sonuc.getBalance(), DELTA);
    }

    @Test
    @DisplayName("BVA-08 withdraw: bakiye + 0,01 TL reddedilir")
    void withdraw_bakiyedenFazla_reddedilmeli() {
        // R-3.4
        Account hesap = hesapAc(STANDARD, 750.0);
        reddedilmeli(InsufficientBalanceException.class, hesap.getAccountNumber(),
                () -> accountService.withdraw(hesap.getAccountNumber(), 750.01));
    }

    @Test
    @DisplayName("BVA-09 withdraw: STANDARD günlük toplam tam 5.000,00 TL kabul edilir")
    void withdraw_standartGunlukLimit_tam5000() {
        // Bölüm 3: (bugünkü toplam + yeni) <= 5.000
        Account hesap = hesapAc(STANDARD, 10_000.0);
        accountService.withdraw(hesap.getAccountNumber(), 3_000.0);
        Account sonuc = assertDoesNotThrow(() -> accountService.withdraw(hesap.getAccountNumber(), 2_000.0));
        assertEquals(5_000.0, sonuc.getBalance(), DELTA);
    }

    @Test
    @DisplayName("BVA-10 withdraw: STANDARD günlük toplam 5.000,01 TL reddedilir")
    void withdraw_standartGunlukLimit_5000TL01() {
        Account hesap = hesapAc(STANDARD, 10_000.0);
        accountService.withdraw(hesap.getAccountNumber(), 5_000.0);
        reddedilmeli(LimitExceededException.class, hesap.getAccountNumber(),
                () -> accountService.withdraw(hesap.getAccountNumber(), 0.01));
    }

    @Tag("hata")
    @Test
    @DisplayName("BVA-11 withdraw: PREMIUM günlük toplam tam 20.000,00 TL kabul edilmeli")
    void withdraw_premiumGunlukLimit_tam20000() {
        // Bölüm 3: PREMIUM'dan bir günde tam 20.000,00 TL çekilebilir. Rapor: H-06
        Account hesap = hesapAc(PREMIUM, 30_000.0);
        Account sonuc = assertDoesNotThrow(() -> accountService.withdraw(hesap.getAccountNumber(), 20_000.0));
        assertEquals(10_000.0, sonuc.getBalance(), DELTA);
    }

    @Test
    @DisplayName("BVA-12 withdraw: PREMIUM günlük toplam 20.000,01 TL reddedilir")
    void withdraw_premiumGunlukLimit_20000TL01() {
        Account hesap = hesapAc(PREMIUM, 30_000.0);
        reddedilmeli(LimitExceededException.class, hesap.getAccountNumber(),
                () -> accountService.withdraw(hesap.getAccountNumber(), 20_000.01));
    }

    @Test
    @DisplayName("BVA-13 createAccount: başlangıç bakiyesi 0,00 kabul edilir")
    void createAccount_baslangicSifir_kabul() {
        // R-1.4: 0 ve pozitif değerler kabul edilir
        assertEquals(0.0, hesapAc(STANDARD, 0.0).getBalance(), DELTA);
    }

    @Tag("hata")
    @Test
    @DisplayName("BVA-14 createAccount: başlangıç bakiyesi -0,01 reddedilmeli")
    void createAccount_baslangicEksiBirKurus_reddedilmeli() {
        // R-1.4. Rapor: H-01
        assertThrows(IllegalArgumentException.class, () -> accountService.createAccount("Ali", STANDARD, -0.01));
    }

    // ===================== DURUM GEÇİŞ TESTLERİ (Gereksinimler §4.2, 11 satır) =====================

    @Test
    @DisplayName("ST-01 ACTIVE --freeze--> FROZEN, bakiye korunur")
    void hesap_aktiftenDonduruldu() {
        // §4.2 satır 1, R-5.2
        Account hesap = hesapAc(STANDARD, 400.0);
        Account sonuc = accountService.freezeAccount(hesap.getAccountNumber());
        assertEquals(AccountStatus.FROZEN, sonuc.getStatus());
        assertEquals(400.0, sonuc.getBalance(), DELTA);
    }

    @Test
    @DisplayName("ST-02 ACTIVE --unfreeze--> reddedilir")
    void hesap_aktifHesapCozulemez() {
        // §4.2 satır 2, R-6.1
        Account hesap = hesapAc(STANDARD, 0.0);
        reddedilmeli(InvalidAccountStateException.class, hesap.getAccountNumber(),
                () -> accountService.unfreezeAccount(hesap.getAccountNumber()));
    }

    @Test
    @DisplayName("ST-03 ACTIVE --close [bakiye=0]--> CLOSED")
    void hesap_aktiftenKapali() {
        // §4.2 satır 3, R-7.3
        Account hesap = hesapAc(STANDARD, 0.0);
        assertEquals(AccountStatus.CLOSED, accountService.closeAccount(hesap.getAccountNumber()).getStatus());
    }

    @Tag("hata")
    @Test
    @DisplayName("ST-04 ACTIVE --close [bakiye!=0]--> reddedilmeli, ACTIVE kalmalı")
    void hesap_bakiyeliAktifHesapKapatilamaz() {
        // §4.2 satır 4, R-7.2: müşterinin parası kaybolmamalı. Rapor: H-11
        Account hesap = hesapAc(STANDARD, 150.0);
        reddedilmeli(InvalidAccountStateException.class, hesap.getAccountNumber(),
                () -> accountService.closeAccount(hesap.getAccountNumber()));
    }

    @Tag("hata")
    @Test
    @DisplayName("ST-05 FROZEN --freeze--> reddedilmeli (zaten dondurulmuş)")
    void hesap_dondurulmusHesapTekrarDondurulamaz() {
        // §4.2 satır 5, R-5.1. Rapor: H-10
        Account hesap = dondurulmusHesap(50.0);
        reddedilmeli(InvalidAccountStateException.class, hesap.getAccountNumber(),
                () -> accountService.freezeAccount(hesap.getAccountNumber()));
    }

    @Test
    @DisplayName("ST-06 FROZEN --unfreeze--> ACTIVE, bakiye korunur")
    void hesap_donduruldutanAktife() {
        // §4.2 satır 6, R-6.2
        Account hesap = dondurulmusHesap(320.0);
        Account sonuc = accountService.unfreezeAccount(hesap.getAccountNumber());
        assertEquals(AccountStatus.ACTIVE, sonuc.getStatus());
        assertEquals(320.0, sonuc.getBalance(), DELTA);
    }

    @Test
    @DisplayName("ST-07 FROZEN --close [bakiye=0]--> CLOSED")
    void hesap_dondurulmusHesapKapatma_bakiyeSifirsa() {
        // §4.2 satır 7
        Account hesap = dondurulmusHesap(0.0);
        assertEquals(AccountStatus.CLOSED, accountService.closeAccount(hesap.getAccountNumber()).getStatus());
    }

    @Tag("hata")
    @Test
    @DisplayName("ST-08 FROZEN --close [bakiye!=0]--> reddedilmeli, FROZEN kalmalı")
    void hesap_bakiyeliDondurulmusHesapKapatilamaz() {
        // §4.2 satır 8, R-7.2. Rapor: H-11
        Account hesap = dondurulmusHesap(80.0);
        reddedilmeli(InvalidAccountStateException.class, hesap.getAccountNumber(),
                () -> accountService.closeAccount(hesap.getAccountNumber()));
    }

    @Test
    @DisplayName("ST-09 CLOSED --freeze--> reddedilir")
    void hesap_kapaliHesapDondurulamaz() {
        // §4.2 satır 9
        Account hesap = kapaliHesap();
        reddedilmeli(InvalidAccountStateException.class, hesap.getAccountNumber(),
                () -> accountService.freezeAccount(hesap.getAccountNumber()));
    }

    @Test
    @DisplayName("ST-10 CLOSED --unfreeze--> reddedilir (kapalı hesap tekrar açılamaz)")
    void hesap_kapaliHesapYenidenAcilamaz() {
        // §4.2 satır 10, R-7.4
        Account hesap = kapaliHesap();
        reddedilmeli(InvalidAccountStateException.class, hesap.getAccountNumber(),
                () -> accountService.unfreezeAccount(hesap.getAccountNumber()));
    }

    @Test
    @DisplayName("ST-11 CLOSED --close--> reddedilir (zaten kapalı)")
    void hesap_kapaliHesapTekrarKapatilamaz() {
        // §4.2 satır 11, R-7.1
        Account hesap = kapaliHesap();
        reddedilmeli(InvalidAccountStateException.class, hesap.getAccountNumber(),
                () -> accountService.closeAccount(hesap.getAccountNumber()));
    }

    // ===================== KARAR TABLOSU — Transfer kuralları =====================
    // Koşullar: kaynak ACTIVE? | hedef ACTIVE? | aynı hesap? | bakiye yeterli?

    @Test
    @DisplayName("DT-01 (K1) kaynak ACTIVE, hedef ACTIVE, farklı hesap, bakiye yeterli -> başarılı")
    void transfer_ikisiDeAktif_basarili() {
        // R-4.6, R-4.7
        Account kaynak = hesapAc(STANDARD, 1000.0);
        Account hedef = hesapAc(PREMIUM, 200.0);
        accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 250.0);
        assertEquals(750.0, bakiye(kaynak.getAccountNumber()), DELTA);
        assertEquals(450.0, bakiye(hedef.getAccountNumber()), DELTA);
        Transaction kaynakKaydi = accountService.getTransactionHistory(kaynak.getAccountNumber()).get(0);
        Transaction hedefKaydi = accountService.getTransactionHistory(hedef.getAccountNumber()).get(0);
        assertEquals(TransactionType.TRANSFER, kaynakKaydi.getType());
        assertEquals(TransactionType.TRANSFER, hedefKaydi.getType());
        assertEquals(750.0, kaynakKaydi.getBalanceAfter(), DELTA);
        assertEquals(450.0, hedefKaydi.getBalanceAfter(), DELTA);
    }

    @Test
    @DisplayName("DT-02 (K2) kaynak FROZEN -> reddedilir (409)")
    void transfer_kaynakDondurulmus_reddedilmeli() {
        // R-4.3
        Account kaynak = dondurulmusHesap(1000.0);
        Account hedef = hesapAc(STANDARD, 0.0);
        reddedilmeli(InvalidAccountStateException.class, kaynak.getAccountNumber(),
                () -> accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 100.0));
        assertEquals(0.0, bakiye(hedef.getAccountNumber()), DELTA);
    }

    @Tag("hata")
    @Test
    @DisplayName("DT-03 (K3) hedef FROZEN -> reddedilmeli (409)")
    void transfer_hedefDondurulmus_reddedilmeli() {
        // R-4.3: hedef hesap FROZEN ise transfer reddedilir. Rapor: H-08
        Account kaynak = hesapAc(STANDARD, 1000.0);
        Account hedef = dondurulmusHesap(0.0);
        reddedilmeli(InvalidAccountStateException.class, kaynak.getAccountNumber(),
                () -> accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 100.0));
        assertEquals(0.0, bakiye(hedef.getAccountNumber()), DELTA, "G-5: hedef bakiyesi değişmemeli");
    }

    @Tag("hata")
    @Test
    @DisplayName("DT-04 (K4) hedef CLOSED -> reddedilmeli (409)")
    void transfer_hedefKapali_reddedilmeli() {
        // R-4.3, R-7.4: kapalı hesaba para girmemeli. Rapor: H-08
        Account kaynak = hesapAc(STANDARD, 1000.0);
        Account hedef = kapaliHesap();
        reddedilmeli(InvalidAccountStateException.class, kaynak.getAccountNumber(),
                () -> accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 100.0));
        assertEquals(0.0, bakiye(hedef.getAccountNumber()), DELTA, "Kapalı hesabın bakiyesi değişmemeli");
    }

    @Tag("hata")
    @Test
    @DisplayName("DT-05 (K5) aynı hesaba transfer -> reddedilmeli (400)")
    void transfer_ayniHesap_reddedilmeli() {
        // R-4.4 + §7: aynı hesaba transfer geçersiz girdidir. Rapor: H-09
        Account hesap = hesapAc(STANDARD, 1000.0);
        reddedilmeli(IllegalArgumentException.class, hesap.getAccountNumber(),
                () -> accountService.transfer(hesap.getAccountNumber(), hesap.getAccountNumber(), 100.0));
        assertTrue(accountService.getTransactionHistory(hesap.getAccountNumber()).isEmpty(),
                "Reddedilen transfer işlem kaydı bırakmamalı");
    }

    @Test
    @DisplayName("DT-06 (K6) bakiye yetersiz -> reddedilir (422), iki hesap da değişmez")
    void transfer_yetersizBakiye_reddedilmeli() {
        // R-4.5, G-5
        Account kaynak = hesapAc(STANDARD, 100.0);
        Account hedef = hesapAc(STANDARD, 0.0);
        reddedilmeli(InsufficientBalanceException.class, kaynak.getAccountNumber(),
                () -> accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 100.01));
        assertEquals(0.0, bakiye(hedef.getAccountNumber()), DELTA);
    }

    @Test
    @DisplayName("DT-07 (K7) bakiyenin tamamı transfer edilebilir")
    void transfer_tamBakiye_basarili() {
        // R-4.5
        Account kaynak = hesapAc(STANDARD, 600.0);
        Account hedef = hesapAc(STANDARD, 0.0);
        accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 600.0);
        assertEquals(0.0, bakiye(kaynak.getAccountNumber()), DELTA);
        assertEquals(600.0, bakiye(hedef.getAccountNumber()), DELTA);
    }

    @Test
    @DisplayName("DT-08 (K8) kaynak CLOSED -> reddedilir (409)")
    void transfer_kaynakKapali_reddedilmeli() {
        // R-4.3
        Account kaynak = kapaliHesap();
        Account hedef = hesapAc(STANDARD, 0.0);
        reddedilmeli(InvalidAccountStateException.class, kaynak.getAccountNumber(),
                () -> accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 0.01));
    }

    @Test
    @DisplayName("DT-09 (K9) hedef hesap yok -> hesap bulunamadı, kaynak değişmez")
    void transfer_hedefYok_bulunamadi() {
        // R-4.2
        Account kaynak = hesapAc(STANDARD, 500.0);
        reddedilmeli(AccountNotFoundException.class, kaynak.getAccountNumber(),
                () -> accountService.transfer(kaynak.getAccountNumber(), "9999999998", 100.0));
    }

    // ===================== KARAR TABLOSU — Limit kuralları (hesap türü x tutar) =====================

    @Test
    @DisplayName("DT-10 transfer günlük çekim limitine dahil edilmez (STANDARD)")
    void limit_transferGunlukCekimLimitineDahilDegil() {
        // R-4.8: 6.000 TL transferden sonra aynı gün 5.000 TL çekim yapılabilmeli
        Account kaynak = hesapAc(STANDARD, 20_000.0);
        Account hedef = hesapAc(STANDARD, 0.0);
        accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 6_000.0);
        Account sonuc = assertDoesNotThrow(() -> accountService.withdraw(kaynak.getAccountNumber(), 5_000.0));
        assertEquals(9_000.0, sonuc.getBalance(), DELTA);
    }

    @Test
    @DisplayName("DT-11 aynı tutar (20.000): STANDARD'a yatırma reddedilir, PREMIUM'a kabul edilir")
    void limit_hesapTuruneGoreYatirmaLimiti() {
        // Bölüm 3: hesap türü x tutar
        Account standart = hesapAc(STANDARD, 0.0);
        Account premium = hesapAc(PREMIUM, 0.0);
        reddedilmeli(LimitExceededException.class, standart.getAccountNumber(),
                () -> accountService.deposit(standart.getAccountNumber(), 20_000.0));
        assertEquals(20_000.0, accountService.deposit(premium.getAccountNumber(), 20_000.0).getBalance(), DELTA);
    }

    @Test
    @DisplayName("DT-12 aynı tutar (6.000): STANDARD'dan çekim reddedilir, PREMIUM'dan kabul edilir")
    void limit_hesapTuruneGoreCekimLimiti() {
        Account standart = hesapAc(STANDARD, 10_000.0);
        Account premium = hesapAc(PREMIUM, 10_000.0);
        reddedilmeli(LimitExceededException.class, standart.getAccountNumber(),
                () -> accountService.withdraw(standart.getAccountNumber(), 6_000.0));
        assertEquals(4_000.0, accountService.withdraw(premium.getAccountNumber(), 6_000.0).getBalance(), DELTA);
    }
}
