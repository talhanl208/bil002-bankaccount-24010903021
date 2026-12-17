# language: tr
# Kural kaynağı: Gereksinimler §4.2 durum geçiş tablosu, §5.5 - §5.7
Özellik: Hesap durumu yönetimi
  Banka görevlisi olarak hesapları dondurmak, dondurmayı kaldırmak ve kapatmak istiyorum;
  yalnızca durum geçiş tablosundaki geçerli geçişlere izin verilmeli.

  Senaryo taslağı: Geçerli durum geçişleri bakiyeyi değiştirmez
    Diyelim ki "Hakan" adına bakiyesi <bakiye> TL olan <hesap>
    Eğer ki "Hakan" hesabına "<islem>" işlemi uygulanmak istenir
    O zaman işlem başarılı olmalı
    Ve "Hakan" hesabının durumu <yeniDurum> olmalı
    Ve "Hakan" hesabının bakiyesi <bakiye> TL olmalı

    Örnekler:
      | hesap                        | bakiye | islem               | yeniDurum |
      | aktif bir STANDARD hesap var | 400    | dondurma            | FROZEN    |
      | dondurulmuş bir hesap var    | 320    | dondurmayı kaldırma | ACTIVE    |
      | aktif bir STANDARD hesap var | 0      | kapatma             | CLOSED    |
      | dondurulmuş bir hesap var    | 0      | kapatma             | CLOSED    |

  Senaryo: Aktif hesabın dondurulması kaldırılamaz
    Diyelim ki "Hakan" adına bakiyesi 0 TL olan aktif bir STANDARD hesap var
    Eğer ki "Hakan" hesabının dondurulması kaldırılmak istenir
    O zaman işlem "hesap durumu uygun değil" gerekçesiyle reddedilmeli
    Ve "Hakan" hesabının durumu ACTIVE olmalı

  Senaryo taslağı: Kapalı hesap son durumdur, hiçbir işlemle değişmez
    Diyelim ki "İrem" adına bakiyesi sıfır olan kapatılmış bir hesap var
    Eğer ki "İrem" hesabına "<islem>" işlemi uygulanmak istenir
    O zaman işlem "hesap durumu uygun değil" gerekçesiyle reddedilmeli
    Ve "İrem" hesabının durumu CLOSED olmalı

    Örnekler:
      | islem               |
      | dondurma            |
      | dondurmayı kaldırma |
      | kapatma             |

  @hata
  Senaryo: Dondurulmuş hesap tekrar dondurulamaz
    # §4.2 satır 5, R-5.1. Rapor: H-10
    Diyelim ki "Hakan" adına bakiyesi 50 TL olan dondurulmuş bir hesap var
    Eğer ki "Hakan" hesabı dondurulmak istenir
    O zaman işlem "hesap durumu uygun değil" gerekçesiyle reddedilmeli

  @hata
  Senaryo taslağı: Bakiyesi olan hesap kapatılamaz
    # §4.2 satır 4 ve 8, R-7.2: müşterinin parası kaybolmamalı. Rapor: H-11
    Diyelim ki "Hakan" adına bakiyesi 150 TL olan <hesap>
    Eğer ki "Hakan" hesabı kapatılmak istenir
    O zaman işlem "hesap durumu uygun değil" gerekçesiyle reddedilmeli
    Ve "Hakan" hesabının durumu <durum> olmalı
    Ve "Hakan" hesabının bakiyesi 150 TL olmalı

    Örnekler:
      | hesap                        | durum  |
      | aktif bir STANDARD hesap var | ACTIVE |
      | dondurulmuş bir hesap var    | FROZEN |
