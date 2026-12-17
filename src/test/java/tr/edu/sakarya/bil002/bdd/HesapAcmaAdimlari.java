package tr.edu.sakarya.bil002.bdd;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;

import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.AccountStatus;
import tr.edu.sakarya.bil002.service.AccountService;

/** Adım tanımları: hesap_acma.feature */
public class HesapAcmaAdimlari {

    @Autowired
    private AccountService accountService;

    @Autowired
    private SenaryoBaglami baglam;

    private Account acilanHesap;

    @When("{string} adına {string} türünde {tutar} TL başlangıç bakiyesiyle hesap açılmak istenir")
    public void hesapAcilmakIstenir(String ad, String tur, double baslangic) {
        baglam.dene(() -> acilanHesap = accountService.createAccount(ad, tur, baslangic));
    }

    @When("{string} adına {string} türünde başlangıç bakiyesi belirtilmeden hesap açılmak istenir")
    public void bakiyesizHesapAcilmakIstenir(String ad, String tur) {
        baglam.dene(() -> acilanHesap = accountService.createAccount(ad, tur, null));
    }

    @Then("açılan hesap ACTIVE durumda ve 10 haneli bir numarayla oluşturulmuş olmalı")
    public void hesapAktifVeNumarali() {
        assertNotNull(acilanHesap, "Hesap açılamadı: " + baglam.getSonHata());
        assertEquals(AccountStatus.ACTIVE, acilanHesap.getStatus());
        assertTrue(acilanHesap.getAccountNumber().matches("[1-9][0-9]{9}"), acilanHesap.getAccountNumber());
    }

    @Then("açılan hesabın bakiyesi {tutar} TL olmalı")
    public void acilanHesabinBakiyesi(double beklenen) {
        assertNotNull(acilanHesap, "Hesap açılamadı: " + baglam.getSonHata());
        assertEquals(beklenen, acilanHesap.getBalance(), 0.001);
    }

    @Then("açılan hesabın işlem geçmişi boş olmalı")
    public void islemGecmisiBos() {
        assertTrue(accountService.getTransactionHistory(acilanHesap.getAccountNumber()).isEmpty(),
                "R-1.7: hesap açılışı işlem kaydı oluşturmamalı");
    }
}
