# language: tr
# Kural kaynağı: Gereksinimler Bölüm 3 ve §5.2 (R-2.2, R-2.3, R-2.4)
Özellik: Para yatırma tutarı ve limitleri
  Müşteri olarak hesabıma para yatırmak istiyorum; tutar sıfırdan büyük olmalı ve
  hesap türümün tek seferlik yatırma limitini aşmamalı.

  Senaryo taslağı: Limit içindeki tutarlar yatırılabilir
    Diyelim ki "Elif" adına bakiyesi 0 TL olan aktif bir <tur> hesap var
    Eğer ki "Elif" hesabına <tutar> TL yatırılmak istenir
    O zaman işlem başarılı olmalı
    Ve "Elif" hesabının bakiyesi <tutar> TL olmalı
    Ve "Elif" hesabının işlem geçmişinde DEPOSIT türünde SUCCESS durumunda bir kayıt olmalı

    Örnekler:
      | tur      | tutar     |
      | STANDARD | 0,01      |
      | STANDARD | 10.000    |
      | PREMIUM  | 50.000    |
      | PREMIUM  | 10.000,01 |

  Senaryo taslağı: Limiti aşan tutar reddedilir ve bakiye değişmez
    Diyelim ki "Elif" adına bakiyesi 200 TL olan aktif bir <tur> hesap var
    Eğer ki "Elif" hesabına <tutar> TL yatırılmak istenir
    O zaman işlem "limit aşımı" gerekçesiyle reddedilmeli
    Ve "Elif" hesabının bakiyesi değişmemiş olmalı

    Örnekler:
      | tur      | tutar     |
      | STANDARD | 10.000,01 |
      | PREMIUM  | 50.000,01 |

  Senaryo taslağı: Sıfır veya negatif tutar yatırılamaz
    Diyelim ki "Elif" adına bakiyesi 200 TL olan aktif bir STANDARD hesap var
    Eğer ki "Elif" hesabına <tutar> TL yatırılmak istenir
    O zaman işlem "geçersiz girdi" gerekçesiyle reddedilmeli
    Ve "Elif" hesabının bakiyesi değişmemiş olmalı

    Örnekler: Negatif tutar
      | tutar |
      | -1    |

    # R-2.2: 0 dahil reddedilmeli. Rapor: H-03
    @hata
    Örnekler: Sıfır tutar (sınır)
      | tutar |
      | 0     |

  Senaryo: Dondurulmuş hesaba para yatırılamaz
    Diyelim ki "Elif" adına bakiyesi 300 TL olan dondurulmuş bir hesap var
    Eğer ki "Elif" hesabına 100 TL yatırılmak istenir
    O zaman işlem "hesap durumu uygun değil" gerekçesiyle reddedilmeli
    Ve "Elif" hesabının bakiyesi değişmemiş olmalı

  @hata
  Senaryo: Reddedilen yatırma denemesi FAILED kaydı bırakır
    # R-2.7 ve Bölüm 6. Rapor: H-13
    Diyelim ki "Elif" adına bakiyesi 300 TL olan dondurulmuş bir hesap var
    Eğer ki "Elif" hesabına 100 TL yatırılmak istenir
    O zaman işlem "hesap durumu uygun değil" gerekçesiyle reddedilmeli
    Ve "Elif" hesabının işlem geçmişinde DEPOSIT türünde FAILED durumunda bir kayıt olmalı
