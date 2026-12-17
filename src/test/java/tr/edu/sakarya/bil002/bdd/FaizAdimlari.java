package tr.edu.sakarya.bil002.bdd;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;

import tr.edu.sakarya.bil002.model.Transaction;
import tr.edu.sakarya.bil002.model.TransactionType;
import tr.edu.sakarya.bil002.service.AccountService;

/** Adım tanımları: faiz.feature */
public class FaizAdimlari {

    @Autowired
    private AccountService accountService;

    @Autowired
    private SenaryoBaglami baglam;

    @When("{string} hesabına aylık faiz uygulanmak istenir")
    public void faizUygulanmakIstenir(String ad) {
        baglam.dene(() -> accountService.calculateInterest(baglam.hesapNo(ad)));
    }

    @Then("{string} hesabına {tutar} TL faiz kaydı eklenmiş olmalı")
    public void faizKaydiEklenmis(String ad, double faiz) {
        Transaction son = accountService.getTransactionHistory(baglam.hesapNo(ad)).get(0);
        assertEquals(TransactionType.INTEREST, son.getType());
        assertEquals(faiz, son.getAmount(), 0.001, "R-8.5: faiz kaydının tutarı faiz miktarı olmalı");
    }
}
