package tr.edu.sakarya.bil002.whitebox;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.util.ReflectionTestUtils;

import tr.edu.sakarya.bil002.exception.AccountNotFoundException;
import tr.edu.sakarya.bil002.exception.InvalidAccountStateException;
import tr.edu.sakarya.bil002.exception.LimitExceededException;
import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.Transaction;
import tr.edu.sakarya.bil002.model.TransactionStatus;
import tr.edu.sakarya.bil002.model.TransactionType;
import tr.edu.sakarya.bil002.repository.AccountRepository;
import tr.edu.sakarya.bil002.repository.TransactionRepository;
import tr.edu.sakarya.bil002.service.AccountService;
import tr.edu.sakarya.bil002.service.TransactionService;

/**
 * Beyaz kutu testleri: AccountService kaynak kodu incelenerek her if/else dalı ve koşul için yazılmıştır.
 *
 * <p>Her testin DisplayName'inde test edilen metot ve dal yazar (WB-xx). Rapor Bölüm 3'teki
 * "Metot / Dal / Test Metodu" tablosu bu ID'lerle eşleşir.</p>
 *
 * <p>Zamana bağlı kurallar (G-6, "gün") için testin başlangıç verisi doğrudan
 * {@link TransactionRepository} üzerinden, geçmiş tarihli bir işlem kaydı eklenerek hazırlanır.</p>
 */
@ExtendWith(SpringExtension.class)
@SpringBootTest
class AccountServiceWhiteBoxTest {

    private static final double DELTA = 0.001;

    @Autowired
    private AccountService accountService;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private TransactionService transactionService;

    private Account hesap(String tur, double bakiye) {
        return accountService.createAccount("Beyaz Kutu", tur, bakiye);
    }

    // ===================== calculateInterest =====================

    @Tag("hata")
    @Test
    @DisplayName("WB-01 calculateInterest [tür != PREMIUM dalı]: STANDARD 1.000,00 -> faiz 2,50")
    void calculateInterest_standartHesap_dogruFaiz() {
        // R-8.3 örnek tablosu satır 1. Kod bakiyeyi longValue() ile kesip tam sayı bölmesi yapıyor. Rapor: H-12
        Account h = hesap("STANDARD", 1000.0);
        assertEquals(1002.50, accountService.calculateInterest(h.getAccountNumber()).getBalance(), DELTA);
    }

    @Tag("hata")
    @Test
    @DisplayName("WB-02 calculateInterest [tür == PREMIUM dalı]: PREMIUM 1.000,00 -> faiz 4,17")
    void calculateInterest_premiumHesap_dogruFaiz() {
        // R-8.3 örnek tablosu satır 2. Rapor: H-12
        Account h = hesap("PREMIUM", 1000.0);
        assertEquals(1004.17, accountService.calculateInterest(h.getAccountNumber()).getBalance(), DELTA);
    }

    @Tag("hata")
    @Test
    @DisplayName("WB-03 calculateInterest: kuruşlu bakiye PREMIUM 2.500,50 -> faiz 10,42")
    void calculateInterest_kurusluBakiye_kurusaYuvarlanmali() {
        // R-8.3 örnek tablosu satır 4: kuruşlar kesilmemeli. Rapor: H-12
        Account h = hesap("PREMIUM", 2500.50);
        assertEquals(2510.92, accountService.calculateInterest(h.getAccountNumber()).getBalance(), DELTA);
    }

    @Test
    @DisplayName("WB-04 calculateInterest: STANDARD 12.000,00 -> faiz 30,00 ve INTEREST/SUCCESS kaydı")
    void calculateInterest_tamBolunenBakiye_kayitOlusur() {
        // R-8.3 satır 3, R-8.5
        Account h = hesap("STANDARD", 12_000.0);
        assertEquals(12_030.0, accountService.calculateInterest(h.getAccountNumber()).getBalance(), DELTA);
        Transaction kayit = accountService.getTransactionHistory(h.getAccountNumber()).get(0);
        assertEquals(TransactionType.INTEREST, kayit.getType());
        assertEquals(TransactionStatus.SUCCESS, kayit.getStatus());
        assertEquals(30.0, kayit.getAmount(), DELTA);
        assertEquals(12_030.0, kayit.getBalanceAfter(), DELTA);
    }

    @Test
    @DisplayName("WB-05 calculateInterest: bakiye 0 -> faiz 0")
    void calculateInterest_sifirBakiye() {
        Account h = hesap("STANDARD", 0.0);
        assertEquals(0.0, accountService.calculateInterest(h.getAccountNumber()).getBalance(), DELTA);
    }

    @Test
    @DisplayName("WB-06 calculateInterest [requireActive: status != ACTIVE dalı]: CLOSED hesap reddedilir")
    void calculateInterest_kapaliHesap_reddedilir() {
        Account h = hesap("STANDARD", 0.0);
        accountService.closeAccount(h.getAccountNumber());
        assertThrows(InvalidAccountStateException.class,
                () -> accountService.calculateInterest(h.getAccountNumber()));
    }

    // ===================== checkDailyWithdrawalLimit =====================

    @Test
    @DisplayName("WB-07 checkDailyWithdrawalLimit [STANDARD, total > limit: true/false]")
    void withdraw_gunlukLimitKontrol_standart() {
        Account h = hesap("STANDARD", 9_000.0);
        assertDoesNotThrow(() -> accountService.withdraw(h.getAccountNumber(), 4_999.99));
        assertThrows(LimitExceededException.class, () -> accountService.withdraw(h.getAccountNumber(), 0.02));
    }

    @Test
    @DisplayName("WB-08 checkDailyWithdrawalLimit [PREMIUM, total >= limit: false dalı]: 19.999,99 kabul")
    void withdraw_gunlukLimitKontrol_premium() {
        Account h = hesap("PREMIUM", 25_000.0);
        assertEquals(5_000.01, accountService.withdraw(h.getAccountNumber(), 19_999.99).getBalance(), DELTA);
    }

    @Tag("hata")
    @Test
    @DisplayName("WB-09 checkDailyWithdrawalLimit [PREMIUM, total >= limit: true dalı] eşitlikte reddetmemeli")
    void withdraw_gunlukLimitKontrol_premiumEsitlik() {
        // Bölüm 3: limit kapsayıcıdır; kod '>=' kullanıyor. 15.000 + 5.000 = 20.000 kabul edilmeli. Rapor: H-06
        Account h = hesap("PREMIUM", 25_000.0);
        accountService.withdraw(h.getAccountNumber(), 15_000.0);
        assertDoesNotThrow(() -> accountService.withdraw(h.getAccountNumber(), 5_000.0));
    }

    @Tag("hata")
    @Test
    @DisplayName("WB-10 getDailyWithdrawalTotal: önceki günün çekimi bugünkü limite sayılmamalı")
    void withdraw_dunkuCekim_bugunkuLimiteSayilmamali() {
        // Bölüm 3 + G-6: yalnızca BUGÜN yapılmış başarılı çekimler toplanır. Sorgu tarih filtresi içermiyor.
        // Rapor: H-07
        Account h = hesap("STANDARD", 10_000.0);
        Transaction dunku = new Transaction(h.getAccountNumber(), TransactionType.WITHDRAWAL, 4_000.0, 6_000.0,
                "Dünkü çekim (test verisi)", TransactionStatus.SUCCESS);
        dunku.setTimestamp(LocalDateTime.now().minusDays(1));
        transactionRepository.save(dunku);

        assertDoesNotThrow(() -> accountService.withdraw(h.getAccountNumber(), 2_000.0),
                "Bugün hiç çekim yapılmadığı için 2.000 TL çekilebilmeli");
    }

    @Test
    @DisplayName("WB-11 getDailyWithdrawalTotal: FAILED kayıtlar ve TRANSFER'ler toplama girmez")
    void gunlukToplam_failedVeTransferSayilmaz() {
        // Bölüm 3: başarısız denemeler ve transferler limite dahil edilmez (status/type filtresi dalları)
        Account h = hesap("STANDARD", 10_000.0);
        transactionRepository.save(new Transaction(h.getAccountNumber(), TransactionType.WITHDRAWAL, 4_500.0,
                10_000.0, "Başarısız deneme (test verisi)", TransactionStatus.FAILED));
        transactionRepository.save(new Transaction(h.getAccountNumber(), TransactionType.TRANSFER, 4_500.0,
                10_000.0, "Transfer (test verisi)", TransactionStatus.SUCCESS));
        assertEquals(0.0, transactionService.getDailyWithdrawalTotal(h.getAccountNumber()), DELTA);
        assertDoesNotThrow(() -> accountService.withdraw(h.getAccountNumber(), 5_000.0));
    }

    // ===================== createAccount / generateAccountNumber =====================

    @Test
    @DisplayName("WB-12 createAccount [ownerName == null || isBlank() || tür kontrolü || initialBalance != null]")
    void createAccount_tumDallar() {
        assertThrows(IllegalArgumentException.class, () -> accountService.createAccount(null, "STANDARD", 1.0));
        assertThrows(IllegalArgumentException.class, () -> accountService.createAccount(" ", "STANDARD", 1.0));
        assertThrows(IllegalArgumentException.class, () -> accountService.createAccount("Ali", "Premium", 1.0));
        Account premium = accountService.createAccount("  Ali  ", "PREMIUM", null);
        assertEquals("Ali", premium.getOwnerName());
        assertEquals(0.0, premium.getBalance(), DELTA);
    }

    @Tag("hata")
    @Test
    @DisplayName("WB-13 generateAccountNumber: aynı rastgele sayı gelse bile iki hesap aynı numarayı almamalı")
    void createAccount_cakisanRastgeleNumara_benzersizOlmali() {
        // R-1.5: "Hiçbir koşulda iki hesap aynı numarayı almamalıdır". Kod üretilen numaranın veritabanında
        // olup olmadığını kontrol etmiyor; accountNumber sütununda unique kısıt da yok. Rapor: H-15
        AccountService servis = new AccountService(accountRepository, transactionService);
        long cakisan = 7_000_000_000L + (System.nanoTime() % 1_000_000L);
        ReflectionTestUtils.setField(servis, "random", new SiraliRandom(cakisan, cakisan, cakisan + 1));

        Account birinci = servis.createAccount("Birinci", "STANDARD", 0.0);
        Account ikinci = servis.createAccount("İkinci", "STANDARD", 0.0);

        assertNotEquals(birinci.getAccountNumber(), ikinci.getAccountNumber(),
                "İki farklı hesaba aynı hesap numarası verildi");
    }

    // ===================== deposit / withdraw / transfer null ve sınır dalları =====================

    @Test
    @DisplayName("WB-14 deposit [amount == null dalı] ve withdraw [amount == null dalı]")
    void nullTutar_reddedilir() {
        Account h = hesap("STANDARD", 100.0);
        assertThrows(IllegalArgumentException.class, () -> accountService.deposit(h.getAccountNumber(), null));
        assertThrows(IllegalArgumentException.class, () -> accountService.withdraw(h.getAccountNumber(), null));
    }

    @Test
    @DisplayName("WB-15 transfer [amount == null || amount <= 0] ve [kaynak bulunamadı] dalları")
    void transfer_gecersizTutarVeOlmayanKaynak() {
        Account h = hesap("STANDARD", 100.0);
        assertThrows(IllegalArgumentException.class,
                () -> accountService.transfer(h.getAccountNumber(), "1111111111", null));
        assertThrows(IllegalArgumentException.class,
                () -> accountService.transfer(h.getAccountNumber(), "1111111111", 0.0));
        assertThrows(AccountNotFoundException.class,
                () -> accountService.transfer("1111111112", h.getAccountNumber(), 10.0));
    }

    @Test
    @DisplayName("WB-16 checkDepositLimit [PREMIUM dalı, amount > limit: false]")
    void deposit_premiumLimitDali() {
        Account h = hesap("PREMIUM", 0.0);
        assertEquals(10_000.01, accountService.deposit(h.getAccountNumber(), 10_000.01).getBalance(), DELTA);
    }

    // ===================== freeze / unfreeze / close dalları =====================

    @Test
    @DisplayName("WB-17 freezeAccount [status == CLOSED dalı] ve unfreezeAccount [status != FROZEN dalı]")
    void durumDallari() {
        Account kapali = hesap("STANDARD", 0.0);
        accountService.closeAccount(kapali.getAccountNumber());
        assertThrows(InvalidAccountStateException.class, () -> accountService.freezeAccount(kapali.getAccountNumber()));
        assertThrows(InvalidAccountStateException.class,
                () -> accountService.unfreezeAccount(kapali.getAccountNumber()));
        assertThrows(InvalidAccountStateException.class, () -> accountService.closeAccount(kapali.getAccountNumber()));
    }

    // ===================== getTransactionHistory / sorgular =====================

    @Test
    @DisplayName("WB-18 getTransactionHistory: en yeni işlem ilk sırada (R-9.3), olmayan hesap 404 (R-9.1)")
    void islemGecmisi_siralamaVeBulunamadi() {
        Account h = hesap("STANDARD", 1000.0);
        accountService.deposit(h.getAccountNumber(), 100.0);
        accountService.withdraw(h.getAccountNumber(), 50.0);
        List<Transaction> gecmis = accountService.getTransactionHistory(h.getAccountNumber());
        assertEquals(TransactionType.WITHDRAWAL, gecmis.get(0).getType());
        assertEquals(TransactionType.DEPOSIT, gecmis.get(1).getType());
        assertThrows(AccountNotFoundException.class, () -> accountService.getTransactionHistory("1231231231"));
    }

    @Test
    @DisplayName("WB-19 getAllAccounts / findAccount: açılan hesap listede, olmayan hesap boş Optional")
    void sorgular() {
        Account h = hesap("STANDARD", 5.0);
        assertTrue(accountService.getAllAccounts().stream()
                .anyMatch(a -> a.getAccountNumber().equals(h.getAccountNumber())));
        assertTrue(accountService.findAccount("1231231232").isEmpty());
    }

    /**
     * generateAccountNumber() içindeki random.nextLong(bound) çağrısına sırayla verilen değerleri döndürür.
     * Böylece "iki kez aynı rastgele sayı üretildi" durumu deterministik olarak oluşturulur.
     */
    private static final class SiraliRandom extends Random {

        private static final long serialVersionUID = 1L;
        private final long[] degerler;
        private int sira;

        SiraliRandom(long... mutlakNumaralar) {
            this.degerler = new long[mutlakNumaralar.length];
            for (int i = 0; i < mutlakNumaralar.length; i++) {
                // generateAccountNumber() = 1_000_000_000 + nextLong(bound)
                this.degerler[i] = mutlakNumaralar[i] - 1_000_000_000L;
            }
        }

        @Override
        public long nextLong(long bound) {
            long deger = degerler[Math.min(sira, degerler.length - 1)];
            sira++;
            return deger;
        }
    }
}
