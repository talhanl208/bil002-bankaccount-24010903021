# language: tr
# Kural kaynağı: Gereksinimler §5.8 (R-8.1 ... R-8.5) ve örnek tablosu
Özellik: Aylık faiz uygulama
  Banka olarak aktif hesaplara her ay, hesap türüne göre faiz eklemek istiyorum:
  aylık faiz = bakiye x yıllık oran / 12, kuruşa yuvarlanır (yarım yukarı).

  Senaryo taslağı: Faiz, gereksinimlerdeki örnek tabloya göre hesaplanır
    Diyelim ki "Kemal" adına bakiyesi <bakiye> TL olan aktif bir <tur> hesap var
    Eğer ki "Kemal" hesabına aylık faiz uygulanmak istenir
    O zaman işlem başarılı olmalı
    Ve "Kemal" hesabının bakiyesi <yeniBakiye> TL olmalı
    Ve "Kemal" hesabına <faiz> TL faiz kaydı eklenmiş olmalı

    Örnekler: Tam sayıya bölünen bakiyeler
      | tur      | bakiye | faiz  | yeniBakiye |
      | STANDARD | 12.000 | 30    | 12.030     |
      | STANDARD | 0      | 0     | 0          |

    # R-8.3: kuruşlar kesilmemeli, 2 ondalığa yuvarlanmalı. Rapor: H-12
    @hata
    Örnekler: Kuruşlu sonuç veren bakiyeler
      | tur      | bakiye   | faiz  | yeniBakiye |
      | STANDARD | 1.000    | 2,50  | 1.002,50   |
      | PREMIUM  | 1.000    | 4,17  | 1.004,17   |
      | PREMIUM  | 2.500,50 | 10,42 | 2.510,92   |

  Senaryo: Dondurulmuş hesaba faiz uygulanmaz
    Diyelim ki "Kemal" adına bakiyesi 1.000 TL olan dondurulmuş bir hesap var
    Eğer ki "Kemal" hesabına aylık faiz uygulanmak istenir
    O zaman işlem "hesap durumu uygun değil" gerekçesiyle reddedilmeli
    Ve "Kemal" hesabının bakiyesi değişmemiş olmalı

  Senaryo: Kapalı hesaba faiz uygulanmaz
    Diyelim ki "Kemal" adına bakiyesi sıfır olan kapatılmış bir hesap var
    Eğer ki "Kemal" hesabına aylık faiz uygulanmak istenir
    O zaman işlem "hesap durumu uygun değil" gerekçesiyle reddedilmeli
