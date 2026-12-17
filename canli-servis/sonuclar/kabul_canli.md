# Canlı servis kabul testi sonucu (canli)

Tarih: 2026-12-17 19:33  
Toplam kontrol: 25, gereksinimden sapan: 15

| ID | Kontrol | Kural | Beklenen | Gerçekleşen | Sonuç | Hata |
|----|---------|-------|----------|-------------|-------|------|
| LV-01 | Geçerli hesap açma -> 201, ACTIVE, 10 hane | R-1.5, R-1.6 | 201/ACTIVE | 201/ACTIVE | ✔ |  |
| LV-02 | Boş ad -> 400 | R-1.1 | 400 | 400 | ✔ |  |
| LV-03 | Küçük harf tür 'standard' -> 400 | R-1.2 | 400 | 400 | ✔ |  |
| LV-04 | Negatif başlangıç bakiyesi -> 400 | R-1.4 | 400 | 201 | ✘ | H-01 |
| LV-05 | Olmayan hesap sorgusu -> 404 | R-10.2 | 404 | 200 | ✘ | H-14 |
| LV-06 | 0 TL yatırma -> 400 | R-2.2 | 400 | 200 | ✘ | H-03 |
| LV-07 | STANDARD 10.000,00 yatırma -> 200 | Bölüm 3 | 200 | 200 | ✔ |  |
| LV-08 | STANDARD 10.000,01 yatırma -> 422 | R-2.4 | 422 | 422 | ✔ |  |
| LV-09 | Gövdesiz (eksik alan) istek -> 400 | §7 | 400 | 400 | ✔ |  |
| LV-10 | Bakiyenin tamamını (750) çekme -> 200 | R-3.4 | 200 | 422 | ✘ | H-05 |
| LV-11 | PREMIUM tam 20.000 günlük çekim -> 200 | Bölüm 3 | 200 | 422 | ✘ | H-06 |
| LV-12 | STANDARD 5.000 sonrası 0,01 çekim -> 422 | Bölüm 3 | 422 | 422 | ✔ |  |
| LV-13 | Dondurulmuş hesaptan çekim -> 409 | R-3.3 | 409 | 200 | ✘ | H-04 |
| LV-14 | Reddedilen çekim için WITHDRAWAL/FAILED kaydı | R-3.8 | 1 FAILED kayıt | 0 FAILED kayıt | ✘ | H-13 |
| LV-15 | Dondurulmuş hedefe transfer -> 409 | R-4.3 | 409 | 200 | ✘ | H-08 |
| LV-16 | Aynı hesaba transfer -> 400 | R-4.4 | 400 | 200 | ✘ | H-09 |
| LV-17 | Tam bakiyeyi transfer -> 200 | R-4.5 | 200 | 200 | ✔ |  |
| LV-18 | Dondurulmuş hesabı tekrar dondurma -> 409 | R-5.1 | 409 | 200 | ✘ | H-10 |
| LV-19 | Bakiyeli hesabı kapatma -> 409 | R-7.2 | 409 | 200 | ✘ | H-11 |
| LV-20 | Kapalı hesabı çözme -> 409 | R-7.4 | 409 | 409 | ✔ |  |
| LV-21 | STANDARD 1000 faiz sonrası bakiye | R-8.3 | 1002.50 | 1002.0 | ✘ | H-12 |
| LV-22 | PREMIUM 2500.5 faiz sonrası bakiye | R-8.3 | 2510.92 | 2510.5 | ✘ | H-12 |
| LV-23 | STANDARD 12000 faiz sonrası bakiye | R-8.3 | 12030.00 | 12030.0 | ✔ |  |
| LV-C1 | 20 eşzamanlı kullanıcı x 15 yatırma (10 TL) | R-2.5 | 4000.00 | 3740.0 | ✘ | H-16 |
| LV-C2 | 20 eşzamanlı kullanıcı A<->B transfer, toplam sabit | G-5 | 100000.00 | 99994.0 | ✘ | H-16 |
