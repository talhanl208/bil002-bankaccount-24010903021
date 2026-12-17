package tr.edu.sakarya.bil002.bdd;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import io.cucumber.java.ParameterType;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import org.springframework.beans.factory.annotation.Autowired;

import tr.edu.sakarya.bil002.exception.AccountNotFoundException;
import tr.edu.sakarya.bil002.exception.InsufficientBalanceException;
import tr.edu.sakarya.bil002.exception.InvalidAccountStateException;
import tr.edu.sakarya.bil002.exception.LimitExceededException;
import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.AccountStatus;
import tr.edu.sakarya.bil002.model.TransactionStatus;
import tr.edu.sakarya.bil002.model.TransactionType;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * Birden fazla feature dosyasında kullanılan ortak adımlar (hesap hazırlama ve sonuç doğrulama).
 * Bir adım cümlesi yalnızca tek bir sınıfta tanımlanır.
 */
public class OrtakAdimlar {

    private static final double DELTA = 0.001;

    /** Senaryodaki iş dili gerekçesi -> serviste fırlatılan istisna (Gereksinimler §7). */
    private static final Map<String, Class<? extends Exception>> GEREKCELER = Map.of(
            "geçersiz girdi", IllegalArgumentException.class,
            "hesap bulunamadı", AccountNotFoundException.class,
            "hesap durumu uygun değil", InvalidAccountStateException.class,
            "yetersiz bakiye", InsufficientBalanceException.class,
            "limit aşımı", LimitExceededException.class);

    @Autowired
    private AccountService accountService;

    @Autowired
    private SenaryoBaglami baglam;

    /**
     * Türkçe para biçimi: "10.000,01" -> 10000.01, "500" -> 500.0, "-0,01" -> -0.01.
     */
    @ParameterType("-?\\d{1,3}(?:\\.\\d{3})+(?:,\\d{1,2})?|-?\\d+(?:,\\d{1,2})?")
    public double tutar(String metin) {
        return Double.parseDouble(metin.replace(".", "").replace(',', '.'));
    }

    // ===================== Hazırlık (Given) =====================

    @Given("{string} adına bakiyesi {tutar} TL olan aktif bir {word} hesap var")
    public void aktifHesapVar(String ad, double bakiye, String tur) {
        Account hesap = accountService.createAccount(ad, tur, bakiye);
        baglam.hesapKaydet(ad, hesap.getAccountNumber());
    }

    @Given("{string} adına bakiyesi {tutar} TL olan dondurulmuş bir hesap var")
    public void dondurulmusHesapVar(String ad, double bakiye) {
        Account hesap = accountService.createAccount(ad, "STANDARD", bakiye);
        accountService.freezeAccount(hesap.getAccountNumber());
        baglam.hesapKaydet(ad, hesap.getAccountNumber());
    }

    @Given("{string} adına bakiyesi sıfır olan kapatılmış bir hesap var")
    public void kapaliHesapVar(String ad) {
        Account hesap = accountService.createAccount(ad, "STANDARD", 0.0);
        accountService.closeAccount(hesap.getAccountNumber());
        baglam.hesapKaydet(ad, hesap.getAccountNumber());
    }

    // ===================== Doğrulama (Then) =====================

    @Then("işlem başarılı olmalı")
    public void islemBasariliOlmali() {
        assertTrue(baglam.isDenendi(), "Senaryoda denenmiş bir işlem yok");
        assertNull(baglam.getSonHata(), () -> "İşlemin başarılı olması bekleniyordu ama reddedildi: "
                + baglam.getSonHata());
    }

    @Then("işlem {string} gerekçesiyle reddedilmeli")
    public void islemReddedilmeli(String gerekce) {
        Class<? extends Exception> beklenen = GEREKCELER.get(gerekce);
        assertNotNull(beklenen, "Bilinmeyen gerekçe: " + gerekce);
        assertNotNull(baglam.getSonHata(), "İşlemin '" + gerekce + "' gerekçesiyle reddedilmesi bekleniyordu"
                + " ama işlem başarılı oldu");
        assertInstanceOf(beklenen, baglam.getSonHata(), "Red gerekçesi farklı: " + baglam.getSonHata());
    }

    @Then("{string} hesabının bakiyesi {tutar} TL olmalı")
    public void bakiyeOlmali(String ad, double beklenen) {
        assertEquals(beklenen, baglam.bakiye(ad), DELTA);
    }

    @Then("{string} hesabının bakiyesi değişmemiş olmalı")
    public void bakiyeDegismemisOlmali(String ad) {
        assertEquals(baglam.oncekiBakiye(ad), baglam.bakiye(ad), DELTA, "G-4: bakiye değişmemeli");
    }

    @Then("{string} hesabının durumu {word} olmalı")
    public void durumOlmali(String ad, String durum) {
        assertEquals(AccountStatus.valueOf(durum), accountService.getAccount(baglam.hesapNo(ad)).getStatus());
    }

    @Then("{string} hesabının işlem geçmişinde {word} türünde {word} durumunda bir kayıt olmalı")
    public void gecmisteKayitOlmali(String ad, String tur, String durum) {
        boolean var = accountService.getTransactionHistory(baglam.hesapNo(ad)).stream()
                .anyMatch(t -> t.getType() == TransactionType.valueOf(tur)
                        && t.getStatus() == TransactionStatus.valueOf(durum));
        assertTrue(var, ad + " hesabının geçmişinde " + tur + "/" + durum + " kaydı bulunamadı");
    }
}
