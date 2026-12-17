package tr.edu.sakarya.bil002.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
 * TransactionController entegrasyon testleri: POST /api/transactions/transfer ve
 * GET /api/transactions/{accountNumber}.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
class TransactionControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    private String hesapAc(double bakiye) throws Exception {
        String yanit = mockMvc.perform(post("/api/accounts").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ownerName\":\"Transfer\",\"accountType\":\"STANDARD\",\"initialBalance\":"
                                + bakiye + "}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(yanit, "$.accountNumber");
    }

    private ResultActions transfer(String govde) throws Exception {
        return mockMvc.perform(post("/api/transactions/transfer").contentType(MediaType.APPLICATION_JSON)
                .content(govde));
    }

    private ResultActions transfer(String kaynak, String hedef, double tutar) throws Exception {
        return transfer("{\"fromAccount\":\"" + kaynak + "\",\"toAccount\":\"" + hedef + "\",\"amount\":" + tutar
                + "}");
    }

    private double bakiye(String no) throws Exception {
        String yanit = mockMvc.perform(get("/api/accounts/{no}", no)).andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(yanit, "$.balance")).doubleValue();
    }

    private void dondur(String no) throws Exception {
        mockMvc.perform(post("/api/accounts/{no}/freeze", no)).andExpect(status().isOk());
    }

    @Test
    @DisplayName("API-22 POST /transfer geçerli -> 200, mesaj ve iki bakiye güncel")
    void transfer_basarili_200() throws Exception {
        String a = hesapAc(1000.0);
        String b = hesapAc(200.0);
        transfer(a, b, 250.0)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Transfer başarılı"))
                .andExpect(jsonPath("$.fromAccount").value(a))
                .andExpect(jsonPath("$.toAccount").value(b))
                .andExpect(jsonPath("$.amount").value(250.0));
        assertEquals(750.0, bakiye(a), 0.001);
        assertEquals(450.0, bakiye(b), 0.001);
    }

    @Test
    @DisplayName("API-23 POST /transfer eksik alan / amount<=0 -> 400; olmayan hesap -> 404")
    void transfer_gecersizGirdiVeBulunamadi() throws Exception {
        String a = hesapAc(100.0);
        transfer("{\"fromAccount\":\"" + a + "\",\"amount\":10}").andExpect(status().isBadRequest());
        transfer(a, "1000000005", 0.0).andExpect(status().isBadRequest());
        transfer(a, "1000000005", 10.0).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("API-24 POST /transfer kaynak dondurulmuş -> 409; yetersiz bakiye -> 422")
    void transfer_kaynakDondurulmusVeYetersiz() throws Exception {
        String a = hesapAc(100.0);
        String b = hesapAc(0.0);
        transfer(a, b, 100.01).andExpect(status().isUnprocessableEntity());
        dondur(a);
        transfer(a, b, 10.0).andExpect(status().isConflict());
    }

    @Tag("hata")
    @Test
    @DisplayName("API-25 POST /transfer hedef dondurulmuş -> 409 olmalı")
    void transfer_hedefDondurulmus_409() throws Exception {
        // R-4.3. Gerçekleşen: 200, para dondurulmuş hesaba geçiyor. Rapor: H-08
        String a = hesapAc(1000.0);
        String b = hesapAc(0.0);
        dondur(b);
        transfer(a, b, 100.0).andExpect(status().isConflict());
    }

    @Tag("hata")
    @Test
    @DisplayName("API-26 POST /transfer aynı hesap -> 400 olmalı")
    void transfer_ayniHesap_400() throws Exception {
        // R-4.4, §7. Gerçekleşen: 200 ve iki TRANSFER kaydı. Rapor: H-09
        String a = hesapAc(1000.0);
        transfer(a, a, 100.0).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("API-27 GET /api/transactions/{no} -> 200 (alternatif yol); olmayan hesap -> 404")
    void gecmisAlternatifYol() throws Exception {
        String a = hesapAc(500.0);
        String b = hesapAc(0.0);
        transfer(a, b, 100.0).andExpect(status().isOk());
        mockMvc.perform(get("/api/transactions/{no}", b))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].type").value("TRANSFER"))
                .andExpect(jsonPath("$[0].balanceAfter").value(100.0));
        mockMvc.perform(get("/api/transactions/{no}", "1000000006")).andExpect(status().isNotFound());
    }
}
