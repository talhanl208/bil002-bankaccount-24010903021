# language: tr
# Kural kaynağı: Gereksinimler §5.4 (R-4.1 ... R-4.8), G-5
Özellik: Hesaplar arası transfer
  Müşteri olarak hesabımdan başka bir hesaba para göndermek istiyorum;
  transfer ya tamamen gerçekleşmeli ya da hiç gerçekleşmemeli.

  Geçmiş:
    Diyelim ki "Deniz" adına bakiyesi 1.000 TL olan aktif bir STANDARD hesap var

  Senaryo: İki aktif hesap arasında başarılı transfer
    Diyelim ki "Ece" adına bakiyesi 200 TL olan aktif bir PREMIUM hesap var
    Eğer ki "Deniz" hesabından "Ece" hesabına 250 TL transfer edilmek istenir
    O zaman işlem başarılı olmalı
    Ve "Deniz" hesabının bakiyesi 750 TL olmalı
    Ve "Ece" hesabının bakiyesi 450 TL olmalı
    Ve "Deniz" hesabının işlem geçmişinde TRANSFER türünde SUCCESS durumunda bir kayıt olmalı
    Ve "Ece" hesabının işlem geçmişinde TRANSFER türünde SUCCESS durumunda bir kayıt olmalı

  Senaryo taslağı: Bakiye yeterliliğine göre transfer
    Diyelim ki "Ece" adına bakiyesi 0 TL olan aktif bir STANDARD hesap var
    Eğer ki "Deniz" hesabından "Ece" hesabına <tutar> TL transfer edilmek istenir
    O zaman <sonuc>
    Ve "Ece" hesabının bakiyesi <hedefBakiye> TL olmalı

    Örnekler:
      | tutar    | sonuc                                             | hedefBakiye |
      | 1.000    | işlem başarılı olmalı                             | 1.000       |
      | 1.000,01 | işlem "yetersiz bakiye" gerekçesiyle reddedilmeli | 0           |
      | 0        | işlem "geçersiz girdi" gerekçesiyle reddedilmeli  | 0           |

  Senaryo: Dondurulmuş kaynak hesaptan transfer yapılamaz
    Diyelim ki "Fatma" adına bakiyesi 500 TL olan dondurulmuş bir hesap var
    Eğer ki "Fatma" hesabından "Deniz" hesabına 100 TL transfer edilmek istenir
    O zaman işlem "hesap durumu uygun değil" gerekçesiyle reddedilmeli
    Ve "Fatma" hesabının bakiyesi değişmemiş olmalı
    Ve "Deniz" hesabının bakiyesi değişmemiş olmalı

  @hata
  Senaryo: Dondurulmuş hedef hesaba transfer yapılamaz
    # R-4.3. Rapor: H-08
    Diyelim ki "Fatma" adına bakiyesi 0 TL olan dondurulmuş bir hesap var
    Eğer ki "Deniz" hesabından "Fatma" hesabına 100 TL transfer edilmek istenir
    O zaman işlem "hesap durumu uygun değil" gerekçesiyle reddedilmeli
    Ve "Deniz" hesabının bakiyesi değişmemiş olmalı
    Ve "Fatma" hesabının bakiyesi değişmemiş olmalı

  @hata
  Senaryo: Kapatılmış hesaba transfer yapılamaz
    # R-4.3 ve R-7.4. Rapor: H-08
    Diyelim ki "Gül" adına bakiyesi sıfır olan kapatılmış bir hesap var
    Eğer ki "Deniz" hesabından "Gül" hesabına 100 TL transfer edilmek istenir
    O zaman işlem "hesap durumu uygun değil" gerekçesiyle reddedilmeli
    Ve "Gül" hesabının bakiyesi 0 TL olmalı

  @hata
  Senaryo: Bir hesap kendisine transfer yapamaz
    # R-4.4. Rapor: H-09
    Eğer ki "Deniz" kendi hesabına 100 TL transfer etmek ister
    O zaman işlem "geçersiz girdi" gerekçesiyle reddedilmeli
    Ve "Deniz" hesabının bakiyesi değişmemiş olmalı
