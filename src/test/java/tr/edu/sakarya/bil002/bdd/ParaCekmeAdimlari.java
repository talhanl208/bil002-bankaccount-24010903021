package tr.edu.sakarya.bil002.bdd;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;

import tr.edu.sakarya.bil002.service.AccountService;

/** Adım tanımları: para_cekme.feature */
public class ParaCekmeAdimlari {

    @Autowired
    private AccountService accountService;

    @Autowired
    private SenaryoBaglami baglam;

    @Given("{string} hesabından bugün daha önce {tutar} TL çekilmiş")
    public void bugunDahaOnceCekilmis(String ad, double tutar) {
        accountService.withdraw(baglam.hesapNo(ad), tutar);
    }

    @When("{string} hesabından {tutar} TL çekilmek istenir")
    public void paraCekilmekIstenir(String ad, double tutar) {
        baglam.dene(() -> accountService.withdraw(baglam.hesapNo(ad), tutar));
    }
}
