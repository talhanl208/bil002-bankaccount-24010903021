package tr.edu.sakarya.bil002.bdd;

import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;

import tr.edu.sakarya.bil002.service.AccountService;

/** Adım tanımları: para_yatirma_limitleri.feature */
public class ParaYatirmaLimitAdimlari {

    @Autowired
    private AccountService accountService;

    @Autowired
    private SenaryoBaglami baglam;

    @When("{string} hesabına {tutar} TL yatırılmak istenir")
    public void paraYatirilmakIstenir(String ad, double tutar) {
        baglam.dene(() -> accountService.deposit(baglam.hesapNo(ad), tutar));
    }
}
