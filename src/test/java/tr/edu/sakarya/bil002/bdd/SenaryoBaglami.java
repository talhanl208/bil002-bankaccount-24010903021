package tr.edu.sakarya.bil002.bdd;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import io.cucumber.spring.ScenarioScope;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import tr.edu.sakarya.bil002.service.AccountService;

/**
 * Bir senaryo boyunca adım sınıfları arasında paylaşılan durum.
 * Her senaryoda yeniden oluşturulur (@ScenarioScope), böylece senaryolar birbirini etkilemez.
 *
 * <p>Hesaplar senaryoda müşteri adıyla anılır ("Ayşe"); gerçek hesap numarası burada tutulur.</p>
 */
@Component
@ScenarioScope
public class SenaryoBaglami {

    @Autowired
    private AccountService accountService;

    private final Map<String, String> hesapNumaralari = new LinkedHashMap<>();
    private final Map<String, Double> oncekiBakiyeler = new HashMap<>();
    private Exception sonHata;
    private boolean denendi;

    public void hesapKaydet(String ad, String hesapNo) {
        hesapNumaralari.put(ad, hesapNo);
    }

    public String hesapNo(String ad) {
        String no = hesapNumaralari.get(ad);
        if (no == null) {
            throw new IllegalStateException("Senaryoda '" + ad + "' adında bir hesap tanımlanmadı");
        }
        return no;
    }

    /**
     * İşlemi dener: önce tüm hesapların bakiyesini saklar, sonra işlemi çalıştırır; istisna olursa yakalar.
     */
    public void dene(Runnable islem) {
        oncekiBakiyeler.clear();
        hesapNumaralari.forEach((ad, no) -> oncekiBakiyeler.put(ad, bakiye(ad)));
        sonHata = null;
        denendi = true;
        try {
            islem.run();
        } catch (RuntimeException e) {
            sonHata = e;
        }
    }

    public double bakiye(String ad) {
        return accountService.getAccount(hesapNo(ad)).getBalance();
    }

    public double oncekiBakiye(String ad) {
        return oncekiBakiyeler.get(ad);
    }

    public Exception getSonHata() {
        return sonHata;
    }

    public boolean isDenendi() {
        return denendi;
    }
}
