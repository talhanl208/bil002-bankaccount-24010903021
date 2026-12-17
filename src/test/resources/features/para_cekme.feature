# language: tr
# Kural kaynağı: Gereksinimler Bölüm 3 ve §5.3 (R-3.1 ... R-3.8)
Özellik: Para çekme
  Müşteri olarak hesabımdan para çekmek istiyorum; bakiyemi ve günlük çekim limitimi aşmamalıyım.

  Senaryo: Bakiyenin bir kısmı çekilir
    Diyelim ki "Burak" adına bakiyesi 1.000 TL olan aktif bir STANDARD hesap var
    Eğer ki "Burak" hesabından 400 TL çekilmek istenir
    O zaman işlem başarılı olmalı
    Ve "Burak" hesabının bakiyesi 600 TL olmalı
    Ve "Burak" hesabının işlem geçmişinde WITHDRAWAL türünde SUCCESS durumunda bir kayıt olmalı

  @hata
  Senaryo: Bakiyenin tamamı çekilebilir
    # R-3.4: çekim sonrası bakiye 0 olabilir. Rapor: H-05
    Diyelim ki "Burak" adına bakiyesi 750 TL olan aktif bir STANDARD hesap var
    Eğer ki "Burak" hesabından 750 TL çekilmek istenir
    O zaman işlem başarılı olmalı
    Ve "Burak" hesabının bakiyesi 0 TL olmalı

  Senaryo: Bakiyeden fazla para çekilemez
    Diyelim ki "Burak" adına bakiyesi 750 TL olan aktif bir STANDARD hesap var
    Eğer ki "Burak" hesabından 750,01 TL çekilmek istenir
    O zaman işlem "yetersiz bakiye" gerekçesiyle reddedilmeli
    Ve "Burak" hesabının bakiyesi değişmemiş olmalı

  Senaryo taslağı: Günlük çekim limiti hesap türüne göre uygulanır
    Diyelim ki "Burak" adına bakiyesi 40.000 TL olan aktif bir <tur> hesap var
    Ve "Burak" hesabından bugün daha önce <onceki> TL çekilmiş
    Eğer ki "Burak" hesabından <yeni> TL çekilmek istenir
    O zaman <sonuc>

    Örnekler: Limit içinde ve limit aşımı
      | tur      | onceki | yeni   | sonuc                                                |
      | STANDARD | 3.000  | 2.000  | işlem başarılı olmalı                                |
      | STANDARD | 3.000  | 2.000,01 | işlem "limit aşımı" gerekçesiyle reddedilmeli      |
      | PREMIUM  | 15.000 | 4.999  | işlem başarılı olmalı                                |
      | PREMIUM  | 15.000 | 5.000,01 | işlem "limit aşımı" gerekçesiyle reddedilmeli      |

    # Bölüm 3: PREMIUM'da tam 20.000,00 TL çekilebilmeli. Rapor: H-06
    @hata
    Örnekler: PREMIUM limitin tam sınırı
      | tur     | onceki | yeni  | sonuc                 |
      | PREMIUM | 15.000 | 5.000 | işlem başarılı olmalı |

  @hata
  Senaryo: Dondurulmuş hesaptan para çekilemez
    # R-3.3. Rapor: H-04
    Diyelim ki "Burak" adına bakiyesi 1.000 TL olan dondurulmuş bir hesap var
    Eğer ki "Burak" hesabından 100 TL çekilmek istenir
    O zaman işlem "hesap durumu uygun değil" gerekçesiyle reddedilmeli
    Ve "Burak" hesabının bakiyesi değişmemiş olmalı

  @hata
  Senaryo: Reddedilen çekim denemesi FAILED kaydı bırakır
    # R-3.8 ve Bölüm 6. Rapor: H-13
    Diyelim ki "Burak" adına bakiyesi 100 TL olan aktif bir STANDARD hesap var
    Eğer ki "Burak" hesabından 500 TL çekilmek istenir
    O zaman işlem "yetersiz bakiye" gerekçesiyle reddedilmeli
    Ve "Burak" hesabının işlem geçmişinde WITHDRAWAL türünde FAILED durumunda bir kayıt olmalı
