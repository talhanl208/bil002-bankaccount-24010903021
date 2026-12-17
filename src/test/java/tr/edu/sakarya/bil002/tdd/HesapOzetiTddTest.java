package tr.edu.sakarya.bil002.tdd;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * TDD özelliği: GET /api/accounts/{accountNumber}/summary
 *
 * <p>Hesap özeti şunları döndürür:</p>
 * <ul>
 *   <li>totalDeposited: başarılı (SUCCESS) DEPOSIT işlemlerinin toplamı</li>
 *   <li>totalWithdrawn: başarılı (SUCCESS) WITHDRAWAL işlemlerinin toplamı</li>
 *   <li>transactionCount: hesaba ait tüm işlem kayıtlarının sayısı</li>
 * </ul>
 * Hesap yoksa 404 döner (R-9.1 ile tutarlı).
 */
@SpringBootTest
@AutoConfigureMockMvc
class HesapOzetiTddTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AccountService accountService;

    @Test
    @DisplayName("TDD-01 özet: toplam yatırılan, toplam çekilen ve işlem sayısı döner")
    void ozet_yatirmaVeCekimSonrasi_dogruToplamlar() throws Exception {
        Account hesap = accountService.createAccount("Özet Müşteri", "STANDARD", 1000.0);
        accountService.deposit(hesap.getAccountNumber(), 500.0);
        accountService.deposit(hesap.getAccountNumber(), 250.0);
        accountService.withdraw(hesap.getAccountNumber(), 300.0);

        mockMvc.perform(get("/api/accounts/{no}/summary", hesap.getAccountNumber()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountNumber").value(hesap.getAccountNumber()))
                .andExpect(jsonPath("$.totalDeposited").value(750.0))
                .andExpect(jsonPath("$.totalWithdrawn").value(300.0))
                .andExpect(jsonPath("$.transactionCount").value(3));
    }

    @Test
    @DisplayName("TDD-02 özet: hiç işlemi olmayan hesapta tüm değerler sıfır")
    void ozet_yeniHesap_sifirlar() throws Exception {
        Account hesap = accountService.createAccount("Yeni Müşteri", "PREMIUM", 0.0);

        mockMvc.perform(get("/api/accounts/{no}/summary", hesap.getAccountNumber()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalDeposited").value(0.0))
                .andExpect(jsonPath("$.totalWithdrawn").value(0.0))
                .andExpect(jsonPath("$.transactionCount").value(0));
    }

    @Test
    @DisplayName("TDD-03 özet: transfer ve faiz, yatırma/çekim toplamlarına girmez ama işlem sayısına girer")
    void ozet_transferVeFaiz_toplamlaraGirmez() throws Exception {
        Account kaynak = accountService.createAccount("Kaynak", "STANDARD", 12_000.0);
        Account hedef = accountService.createAccount("Hedef", "STANDARD", 0.0);
        accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 2_000.0);
        accountService.calculateInterest(kaynak.getAccountNumber());

        mockMvc.perform(get("/api/accounts/{no}/summary", kaynak.getAccountNumber()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalDeposited").value(0.0))
                .andExpect(jsonPath("$.totalWithdrawn").value(0.0))
                .andExpect(jsonPath("$.transactionCount").value(2));
    }

    @Test
    @DisplayName("TDD-04 özet: olmayan hesap için 404 ve JSON hata gövdesi")
    void ozet_olmayanHesap_404() throws Exception {
        mockMvc.perform(get("/api/accounts/{no}/summary", "9090909090"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").exists());
    }
}
