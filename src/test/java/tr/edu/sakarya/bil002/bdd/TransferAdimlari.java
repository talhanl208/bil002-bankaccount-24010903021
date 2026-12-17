package tr.edu.sakarya.bil002.bdd;

import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;

import tr.edu.sakarya.bil002.service.AccountService;

/** Adım tanımları: transfer.feature */
public class TransferAdimlari {

    @Autowired
    private AccountService accountService;

    @Autowired
    private SenaryoBaglami baglam;

    @When("{string} hesabından {string} hesabına {tutar} TL transfer edilmek istenir")
    public void transferEdilmekIstenir(String kaynak, String hedef, double tutar) {
        baglam.dene(() -> accountService.transfer(baglam.hesapNo(kaynak), baglam.hesapNo(hedef), tutar));
    }

    @When("{string} kendi hesabına {tutar} TL transfer etmek ister")
    public void kendiHesabinaTransfer(String ad, double tutar) {
        baglam.dene(() -> accountService.transfer(baglam.hesapNo(ad), baglam.hesapNo(ad), tutar));
    }
}
