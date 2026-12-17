# language: tr
# Kural kaynağı: Gereksinimler §5.1 (R-1.1 ... R-1.7)
Özellik: Hesap açma
  Banka müşterisi olarak STANDARD veya PREMIUM türünde yeni bir hesap açmak istiyorum,
  geçersiz bilgilerle hesap açılmamalı.

  Senaryo: Geçerli bilgilerle STANDARD hesap açılır
    Eğer ki "Ayşe Yılmaz" adına "STANDARD" türünde 1.000 TL başlangıç bakiyesiyle hesap açılmak istenir
    O zaman işlem başarılı olmalı
    Ve açılan hesap ACTIVE durumda ve 10 haneli bir numarayla oluşturulmuş olmalı
    Ve açılan hesabın bakiyesi 1.000 TL olmalı
    Ve açılan hesabın işlem geçmişi boş olmalı

  Senaryo: Başlangıç bakiyesi belirtilmezse bakiye sıfır kabul edilir
    Eğer ki "Mehmet Kaya" adına "PREMIUM" türünde başlangıç bakiyesi belirtilmeden hesap açılmak istenir
    O zaman işlem başarılı olmalı
    Ve açılan hesabın bakiyesi 0 TL olmalı

  Senaryo taslağı: Geçersiz ad veya hesap türüyle hesap açılamaz
    Eğer ki "<ad>" adına "<tur>" türünde 100 TL başlangıç bakiyesiyle hesap açılmak istenir
    O zaman işlem "geçersiz girdi" gerekçesiyle reddedilmeli

    Örnekler:
      | ad    | tur      |
      |       | STANDARD |
      |       | PREMIUM  |
      | Zeynep | standard |
      | Zeynep | GOLD     |

  @hata
  Senaryo taslağı: Negatif başlangıç bakiyesiyle hesap açılamaz
    # R-1.4 ihlali. Rapor: H-01
    Eğer ki "Can Demir" adına "STANDARD" türünde <bakiye> TL başlangıç bakiyesiyle hesap açılmak istenir
    O zaman işlem "geçersiz girdi" gerekçesiyle reddedilmeli

    Örnekler:
      | bakiye |
      | -0,01  |
      | -500   |
