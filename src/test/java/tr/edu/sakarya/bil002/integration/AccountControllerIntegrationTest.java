package tr.edu.sakarya.bil002.integration;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Entegrasyon testleri: HTTP katmanından veritabanına kadar tüm akış (MockMvc).
 * Beklenen kodlar: docs/API.md ve Gereksinimler §7.
 *
 * <p>Test ID'leri (API-xx) rapordaki "Entegrasyon ve API Testleri" tablosuyla eşleşir.</p>
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
class AccountControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    // ===================== Yardımcılar =====================

    private ResultActions hesapAcIstegi(String govde) throws Exception {
        return mockMvc.perform(post("/api/accounts").contentType(MediaType.APPLICATION_JSON).content(govde));
    }

    private String hesapAc(String tur, double bakiye) throws Exception {
        String yanit = hesapAcIstegi("{\"ownerName\":\"Entegrasyon\",\"accountType\":\"" + tur
                + "\",\"initialBalance\":" + bakiye + "}")
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(yanit, "$.accountNumber");
    }

    private ResultActions islem(String no, String islem, String govde) throws Exception {
        var istek = post("/api/accounts/{no}/" + islem, no);
        if (govde != null) {
            istek.contentType(MediaType.APPLICATION_JSON).content(govde);
        }
        return mockMvc.perform(istek);
    }

    private ResultActions tutarli(String no, String islem, double tutar) throws Exception {
        return islem(no, islem, "{\"amount\":" + tutar + "}");
    }

    /** Gereksinimler §7: hata gövdesi timestamp, status, error, message, path alanlarını içerir. */
    private void hataGovdesi(ResultActions sonuc, int kod) throws Exception {
        sonuc.andExpect(status().is(kod))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(kod))
                .andExpect(jsonPath("$.error").exists())
                .andExpect(jsonPath("$.message").exists())
                .andExpect(jsonPath("$.path").exists());
    }

    // ===================== POST /api/accounts =====================

    @Test
    @DisplayName("API-01 POST /api/accounts geçerli istek -> 201 ve hesap JSON'u")
    void createAccount_gecerliIstek_201Donmeli() throws Exception {
        hesapAcIstegi("{\"ownerName\":\"Ayşe Yılmaz\",\"accountType\":\"STANDARD\",\"initialBalance\":1000.0}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accountNumber").isString())
                .andExpect(jsonPath("$.ownerName").value("Ayşe Yılmaz"))
                .andExpect(jsonPath("$.balance").value(1000.0))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.accountType").value("STANDARD"))
                .andExpect(jsonPath("$.createdAt").exists());
    }

    @Test
    @DisplayName("API-02 POST /api/accounts boş ad -> 400")
    void createAccount_bosAd_400() throws Exception {
        hataGovdesi(hesapAcIstegi("{\"ownerName\":\"  \",\"accountType\":\"STANDARD\"}"), 400);
    }

    @Test
    @DisplayName("API-03 POST /api/accounts geçersiz tür ve eksik tür -> 400")
    void createAccount_gecersizTur_400() throws Exception {
        hataGovdesi(hesapAcIstegi("{\"ownerName\":\"Ali\",\"accountType\":\"GOLD\"}"), 400);
        hataGovdesi(hesapAcIstegi("{\"ownerName\":\"Ali\"}"), 400);
    }

    @Test
    @DisplayName("API-04 POST /api/accounts bozuk JSON -> 400")
    void createAccount_bozukJson_400() throws Exception {
        hataGovdesi(hesapAcIstegi("{\"ownerName\": \"Ali\", "), 400);
    }

    @Tag("hata")
    @Test
    @DisplayName("API-05 POST /api/accounts negatif başlangıç bakiyesi -> 400 olmalı")
    void createAccount_negatifBakiye_400() throws Exception {
        // R-1.4, §7. Gerçekleşen: 201. Rapor: H-01
        hataGovdesi(hesapAcIstegi("{\"ownerName\":\"Ali\",\"accountType\":\"STANDARD\",\"initialBalance\":-10}"),
                400);
    }

    // ===================== GET /api/accounts, GET /api/accounts/{no} =====================

    @Test
    @DisplayName("API-06 GET /api/accounts -> 200 ve açılan hesabı içeren dizi")
    void getAllAccounts_200() throws Exception {
        String no = hesapAc("STANDARD", 10.0);
        mockMvc.perform(get("/api/accounts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[*].accountNumber", hasItem(no)));
    }

    @Test
    @DisplayName("API-07 GET /api/accounts/{no} mevcut hesap -> 200")
    void getAccount_mevcut_200() throws Exception {
        String no = hesapAc("PREMIUM", 250.0);
        mockMvc.perform(get("/api/accounts/{no}", no))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountNumber").value(no))
                .andExpect(jsonPath("$.balance").value(250.0));
    }

    @Tag("hata")
    @Test
    @DisplayName("API-08 GET /api/accounts/{no} olmayan hesap -> 404 olmalı")
    void getAccount_bulunamayan_404Donmeli() throws Exception {
        // R-10.2. Gerçekleşen: 200 ve boş gövde. Rapor: H-14
        hataGovdesi(mockMvc.perform(get("/api/accounts/{no}", "1000000001")), 404);
    }

    // ===================== POST /deposit =====================

    @Test
    @DisplayName("API-09 POST /deposit aktif hesap -> 200 ve güncel bakiye")
    void deposit_aktifHesap_200Donmeli() throws Exception {
        String no = hesapAc("STANDARD", 1000.0);
        tutarli(no, "deposit", 500.0)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(1500.0));
    }

    @Test
    @DisplayName("API-10 POST /deposit eksik amount -> 400, olmayan hesap -> 404")
    void deposit_eksikTutarVeOlmayanHesap() throws Exception {
        String no = hesapAc("STANDARD", 0.0);
        hataGovdesi(islem(no, "deposit", "{}"), 400);
        hataGovdesi(tutarli("1000000002", "deposit", 10.0), 404);
    }

    @Test
    @DisplayName("API-11 POST /deposit dondurulmuş hesap -> 409, limit aşımı -> 422")
    void deposit_dondurulmusVeLimit() throws Exception {
        String no = hesapAc("STANDARD", 0.0);
        hataGovdesi(tutarli(no, "deposit", 10_000.01), 422);
        islem(no, "freeze", null).andExpect(status().isOk());
        hataGovdesi(tutarli(no, "deposit", 100.0), 409);
    }

    @Tag("hata")
    @Test
    @DisplayName("API-12 POST /deposit amount=0 -> 400 olmalı")
    void deposit_sifirTutar_400() throws Exception {
        // R-2.2, §7. Gerçekleşen: 200. Rapor: H-03
        String no = hesapAc("STANDARD", 0.0);
        hataGovdesi(tutarli(no, "deposit", 0.0), 400);
    }

    // ===================== POST /withdraw =====================

    @Test
    @DisplayName("API-13 POST /withdraw -> 200; yetersiz bakiye -> 422; negatif tutar -> 400")
    void withdraw_basariliVeHatalar() throws Exception {
        String no = hesapAc("STANDARD", 1000.0);
        tutarli(no, "withdraw", 200.0).andExpect(status().isOk()).andExpect(jsonPath("$.balance").value(800.0));
        hataGovdesi(tutarli(no, "withdraw", 900.0), 422);
        hataGovdesi(tutarli(no, "withdraw", -5.0), 400);
    }

    @Tag("hata")
    @Test
    @DisplayName("API-14 POST /withdraw dondurulmuş hesap -> 409 olmalı")
    void withdraw_dondurulmusHesap_409() throws Exception {
        // R-3.3, §7. Gerçekleşen: 200 ve bakiye azalıyor. Rapor: H-04
        String no = hesapAc("STANDARD", 1000.0);
        islem(no, "freeze", null).andExpect(status().isOk());
        hataGovdesi(tutarli(no, "withdraw", 100.0), 409);
    }

    // ===================== freeze / unfreeze / close =====================

    @Test
    @DisplayName("API-15 POST /freeze -> 200 FROZEN; /unfreeze -> 200 ACTIVE; aktif hesabı unfreeze -> 409")
    void freezeUnfreeze() throws Exception {
        String no = hesapAc("STANDARD", 50.0);
        islem(no, "freeze", null).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("FROZEN"));
        islem(no, "unfreeze", null).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACTIVE"));
        hataGovdesi(islem(no, "unfreeze", null), 409);
        hataGovdesi(islem("1000000003", "freeze", null), 404);
    }

    @Tag("hata")
    @Test
    @DisplayName("API-16 POST /freeze zaten dondurulmuş hesap -> 409 olmalı")
    void freeze_ikinciKez_409() throws Exception {
        // R-5.1. Gerçekleşen: 200. Rapor: H-10
        String no = hesapAc("STANDARD", 50.0);
        islem(no, "freeze", null).andExpect(status().isOk());
        hataGovdesi(islem(no, "freeze", null), 409);
    }

    @Test
    @DisplayName("API-17 POST /close bakiye 0 -> 200 CLOSED; tekrar kapatma -> 409")
    void close_sifirBakiye() throws Exception {
        String no = hesapAc("STANDARD", 0.0);
        islem(no, "close", null).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CLOSED"));
        hataGovdesi(islem(no, "close", null), 409);
    }

    @Tag("hata")
    @Test
    @DisplayName("API-18 POST /close bakiyesi olan hesap -> 409 olmalı")
    void close_bakiyeliHesap_409() throws Exception {
        // R-7.2, §7. Gerçekleşen: 200 ve hesap CLOSED (müşterinin 300 TL'si kilitleniyor). Rapor: H-11
        String no = hesapAc("STANDARD", 300.0);
        hataGovdesi(islem(no, "close", null), 409);
    }

    // ===================== interest =====================

    @Test
    @DisplayName("API-19 POST /interest STANDARD 12.000 -> 200, bakiye 12.030; dondurulmuş -> 409")
    void interest_basariliVeDondurulmus() throws Exception {
        String no = hesapAc("STANDARD", 12_000.0);
        islem(no, "interest", null).andExpect(status().isOk()).andExpect(jsonPath("$.balance").value(12_030.0));
        islem(no, "freeze", null).andExpect(status().isOk());
        hataGovdesi(islem(no, "interest", null), 409);
    }

    @Tag("hata")
    @Test
    @DisplayName("API-20 POST /interest PREMIUM 1.000 -> bakiye 1.004,17 olmalı")
    void interest_kurusluSonuc() throws Exception {
        // R-8.3. Gerçekleşen: 1004.0. Rapor: H-12
        String no = hesapAc("PREMIUM", 1000.0);
        islem(no, "interest", null).andExpect(status().isOk()).andExpect(jsonPath("$.balance").value(1004.17));
    }

    // ===================== transactions =====================

    @Test
    @DisplayName("API-21 GET /{no}/transactions -> 200, en yeni ilk; olmayan hesap -> 404")
    void transactions_siraliVe404() throws Exception {
        String no = hesapAc("STANDARD", 1000.0);
        tutarli(no, "deposit", 500.0).andExpect(status().isOk());
        tutarli(no, "withdraw", 200.0).andExpect(status().isOk());
        mockMvc.perform(get("/api/accounts/{no}/transactions", no))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].type").value("WITHDRAWAL"))
                .andExpect(jsonPath("$[0].balanceAfter").value(1300.0))
                .andExpect(jsonPath("$[1].type").value("DEPOSIT"))
                .andExpect(jsonPath("$[1].status").value("SUCCESS"));
        hataGovdesi(mockMvc.perform(get("/api/accounts/{no}/transactions", "1000000004")), 404);
    }
}
