package tr.edu.sakarya.bil002.bdd;

import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;

import tr.edu.sakarya.bil002.service.AccountService;

/** Adım tanımları: hesap_durumu.feature */
public class HesapDurumuAdimlari {

    @Autowired
    private AccountService accountService;

    @Autowired
    private SenaryoBaglami baglam;

    @When("{string} hesabı dondurulmak istenir")
    public void dondurulmakIstenir(String ad) {
        baglam.dene(() -> accountService.freezeAccount(baglam.hesapNo(ad)));
    }

    @When("{string} hesabının dondurulması kaldırılmak istenir")
    public void dondurmaKaldirilmakIstenir(String ad) {
        baglam.dene(() -> accountService.unfreezeAccount(baglam.hesapNo(ad)));
    }

    @When("{string} hesabı kapatılmak istenir")
    public void kapatilmakIstenir(String ad) {
        baglam.dene(() -> accountService.closeAccount(baglam.hesapNo(ad)));
    }

    /** Senaryo taslaklarında kullanılır: işlem adı "dondurma", "dondurmayı kaldırma" veya "kapatma". */
    @When("{string} hesabına {string} işlemi uygulanmak istenir")
    public void durumIslemiUygulanir(String ad, String islem) {
        switch (islem) {
            case "dondurma" -> dondurulmakIstenir(ad);
            case "dondurmayı kaldırma" -> dondurmaKaldirilmakIstenir(ad);
            case "kapatma" -> kapatilmakIstenir(ad);
            default -> throw new IllegalArgumentException("Bilinmeyen durum işlemi: " + islem);
        }
    }
}
