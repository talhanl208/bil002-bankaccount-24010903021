package tr.edu.sakarya.bil002.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * Eşzamanlılık testi: aynı hesaba aynı anda yapılan işlemlerde bakiye tutarlılığı.
 *
 * <p>Gereksinim: R-2.5 (yeni bakiye = eski bakiye + amount) her başarılı işlem için geçerlidir; eşzamanlı
 * isteklerde de toplam bakiye = başlangıç + başarılı işlem sayısı x tutar olmalıdır. G-5 transfer için
 * "ya tamamı ya hiçbiri" der; iki hesabın toplamı sabit kalmalıdır.</p>
 *
 * <p>Canlı servisteki JMeter testinin (performans/) yerel, tekrarlanabilir karşılığıdır.</p>
 */
@SpringBootTest
class EszamanliIslemTest {

    private static final int IS_PARCACIGI = 16;
    private static final int ISLEM_BASINA = 25;

    @Autowired
    private AccountService accountService;

    /** Tüm iş parçacıklarını aynı anda başlatıp her birine ISLEM_BASINA kez islem çalıştırır. */
    private int eszamanliCalistir(Runnable islem) throws Exception {
        ExecutorService havuz = Executors.newFixedThreadPool(IS_PARCACIGI);
        CountDownLatch basla = new CountDownLatch(1);
        AtomicInteger basarili = new AtomicInteger();
        List<Future<?>> isler = new ArrayList<>();
        for (int i = 0; i < IS_PARCACIGI; i++) {
            isler.add(havuz.submit(() -> {
                basla.await();
                for (int j = 0; j < ISLEM_BASINA; j++) {
                    try {
                        islem.run();
                        basarili.incrementAndGet();
                    } catch (RuntimeException e) {
                        // Reddedilen işlem bakiyeyi değiştirmemeli (G-4); yalnızca başarılılar sayılır.
                    }
                }
                return null;
            }));
        }
        basla.countDown();
        for (Future<?> is : isler) {
            is.get(60, TimeUnit.SECONDS);
        }
        havuz.shutdown();
        return basarili.get();
    }

    @Tag("hata")
    @Test
    @DisplayName("CONC-01 aynı hesaba eşzamanlı para yatırma: bakiye = başlangıç + başarılı x tutar olmalı")
    void eszamanliYatirma_bakiyeTutarliOlmali() throws Exception {
        // R-2.5. Hesap satırında kilit/sürüm (optimistic locking) yok; okuma-hesaplama-yazma arasında
        // diğer işlemin yazdığı bakiye eziliyor (lost update). Rapor: H-16
        Account hesap = accountService.createAccount("Eşzamanlı", "PREMIUM", 1000.0);
        String no = hesap.getAccountNumber();

        int basarili = eszamanliCalistir(() -> accountService.deposit(no, 10.0));

        double beklenen = 1000.0 + basarili * 10.0;
        assertEquals(beklenen, accountService.getAccount(no).getBalance(), 0.001,
                basarili + " başarılı yatırma işleminden sonra bakiye tutarsız");
    }

    @Tag("hata")
    @Test
    @DisplayName("CONC-02 iki hesap arasında eşzamanlı transfer: iki bakiyenin toplamı sabit kalmalı")
    void eszamanliTransfer_toplamSabitKalmali() throws Exception {
        // G-5, R-4.6. Rapor: H-16
        Account a = accountService.createAccount("Eşzamanlı A", "PREMIUM", 50_000.0);
        Account b = accountService.createAccount("Eşzamanlı B", "PREMIUM", 50_000.0);

        eszamanliCalistir(() -> {
            if (Thread.currentThread().getId() % 2 == 0) {
                accountService.transfer(a.getAccountNumber(), b.getAccountNumber(), 7.0);
            } else {
                accountService.transfer(b.getAccountNumber(), a.getAccountNumber(), 3.0);
            }
        });

        double toplam = accountService.getAccount(a.getAccountNumber()).getBalance()
                + accountService.getAccount(b.getAccountNumber()).getBalance();
        assertEquals(100_000.0, toplam, 0.001, "Transferlerden sonra iki hesabın toplamı değişti");
    }
}
