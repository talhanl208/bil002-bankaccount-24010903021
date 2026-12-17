"""
BIL002 - Canlı Servis Kabul ve Keşif Testi (Ödev Rehberi §5.9)

Canlı servise (https://lab.mykucukkara.com/s/<TOKEN>) yalnızca HTTP API üzerinden erişerek
Gereksinimler belgesindeki kuralları sistematik olarak dener. Her senaryo yeni hesap açar.

Kullanım:
    $env:BIL002_BASE_URL = "https://lab.mykucukkara.com/s/<TOKEN>"   # token yalnızca ortam değişkeninde
    python canli-servis/kabul_testi.py
    python canli-servis/kabul_testi.py --eszamanli   # eşzamanlılık keşfi de yapılır

Yerel kopyaya karşı: BIL002_BASE_URL=http://localhost:8080

Çıktı: canli-servis/sonuclar/kabul_<ortam>.md ve .csv  (token dosyalara yazılmaz)
Yalnızca Python standart kütüphanesi kullanılır.
"""
import argparse
import csv
import json
import os
import sys
import time
import urllib.error
import urllib.request
from concurrent.futures import ThreadPoolExecutor
from datetime import datetime
from pathlib import Path

BASE = os.environ.get("BIL002_BASE_URL", "").rstrip("/")
UA = "Mozilla/5.0 (BIL002 kabul testi)"


ARALIK = float(os.environ.get("BIL002_ISTEK_ARALIGI", "0"))  # ardışık istekler arası bekleme (sn)
DENEME = 5


def istek(metot, yol, govde=None):
    """HTTP isteği atar; (durum_kodu, json_gövde) döndürür.

    Bağlantı düzeyindeki geçici hatalarda (TLS el sıkışmasında bağlantının sıfırlanması, zaman aşımı)
    artan beklemeyle en fazla DENEME kez yeniden dener. HTTP hata kodları (4xx/5xx) yeniden denenmez;
    onlar test edilen davranıştır.
    """
    veri = None if govde is None else json.dumps(govde).encode("utf-8")
    for deneme in range(1, DENEME + 1):
        if ARALIK:
            time.sleep(ARALIK)
        req = urllib.request.Request(BASE + yol, data=veri, method=metot,
                                     headers={"Content-Type": "application/json", "User-Agent": UA})
        try:
            with urllib.request.urlopen(req, timeout=30) as yanit:
                ham = yanit.read().decode("utf-8")
                return yanit.status, (json.loads(ham) if ham.strip() else None)
        except urllib.error.HTTPError as hata:
            ham = hata.read().decode("utf-8", errors="replace")
            try:
                return hata.code, json.loads(ham)
            except ValueError:
                return hata.code, ham
        except (urllib.error.URLError, ConnectionError, TimeoutError) as hata:
            if deneme == DENEME:
                raise
            print(f"       ! bağlantı hatası ({type(getattr(hata, 'reason', hata)).__name__}), "
                  f"{deneme}. yeniden deneme...", file=sys.stderr)
            time.sleep(1.5 * deneme)


def hesap(tur="STANDARD", bakiye=1000.0, ad="Canli Test"):
    kod, j = istek("POST", "/api/accounts", {"ownerName": ad, "accountType": tur, "initialBalance": bakiye})
    if kod not in (200, 201):
        raise RuntimeError(f"Hesap açılamadı: {kod} {j}")
    return j["accountNumber"]


def bakiye_al(no):
    return istek("GET", f"/api/accounts/{no}")[1]["balance"]


SONUCLAR = []


def kaydet(tid, aciklama, kural, beklenen, gerceklesen, gecti, hata_no=""):
    SONUCLAR.append({"id": tid, "aciklama": aciklama, "kural": kural, "beklenen": beklenen,
                     "gerceklesen": gerceklesen, "sonuc": "GECTI" if gecti else "KALDI", "hata": hata_no})
    isaret = "OK  " if gecti else "HATA"
    print(f"[{isaret}] {tid:7} {aciklama}  beklenen={beklenen}  gerçekleşen={gerceklesen}")


def kod_testi(tid, aciklama, kural, beklenen_kod, metot, yol, govde=None, hata_no=""):
    kod, _ = istek(metot, yol, govde)
    kaydet(tid, aciklama, kural, beklenen_kod, kod, kod == beklenen_kod, hata_no)
    return kod


def senaryolar():
    # ---------- Hesap açma ----------
    kod, j = istek("POST", "/api/accounts", {"ownerName": "Ayşe", "accountType": "STANDARD", "initialBalance": 1000})
    kaydet("LV-01", "Geçerli hesap açma -> 201, ACTIVE, 10 hane", "R-1.5, R-1.6", "201/ACTIVE",
           f"{kod}/{j.get('status') if isinstance(j, dict) else '-'}",
           kod == 201 and isinstance(j, dict) and j.get("status") == "ACTIVE"
           and len(j.get("accountNumber", "")) == 10)
    kod_testi("LV-02", "Boş ad -> 400", "R-1.1", 400, "POST", "/api/accounts",
              {"ownerName": " ", "accountType": "STANDARD"})
    kod_testi("LV-03", "Küçük harf tür 'standard' -> 400", "R-1.2", 400, "POST", "/api/accounts",
              {"ownerName": "Ali", "accountType": "standard"})
    kod_testi("LV-04", "Negatif başlangıç bakiyesi -> 400", "R-1.4", 400, "POST", "/api/accounts",
              {"ownerName": "Ali", "accountType": "STANDARD", "initialBalance": -0.01}, "H-01")
    kod_testi("LV-05", "Olmayan hesap sorgusu -> 404", "R-10.2", 404, "GET", "/api/accounts/1000000001",
              hata_no="H-14")

    # ---------- Para yatırma ----------
    no = hesap(bakiye=100)
    kod_testi("LV-06", "0 TL yatırma -> 400", "R-2.2", 400, "POST", f"/api/accounts/{no}/deposit", {"amount": 0},
              "H-03")
    kod_testi("LV-07", "STANDARD 10.000,00 yatırma -> 200", "Bölüm 3", 200, "POST",
              f"/api/accounts/{no}/deposit", {"amount": 10000})
    kod_testi("LV-08", "STANDARD 10.000,01 yatırma -> 422", "R-2.4", 422, "POST",
              f"/api/accounts/{no}/deposit", {"amount": 10000.01})
    kod_testi("LV-09", "Gövdesiz (eksik alan) istek -> 400", "§7", 400, "POST", f"/api/accounts/{no}/deposit", None)

    # ---------- Para çekme ----------
    no = hesap(bakiye=750)
    kod_testi("LV-10", "Bakiyenin tamamını (750) çekme -> 200", "R-3.4", 200, "POST",
              f"/api/accounts/{no}/withdraw", {"amount": 750}, "H-05")
    no = hesap("PREMIUM", 30000)
    kod_testi("LV-11", "PREMIUM tam 20.000 günlük çekim -> 200", "Bölüm 3", 200, "POST",
              f"/api/accounts/{no}/withdraw", {"amount": 20000}, "H-06")
    no = hesap(bakiye=10000)
    istek("POST", f"/api/accounts/{no}/withdraw", {"amount": 5000})
    kod_testi("LV-12", "STANDARD 5.000 sonrası 0,01 çekim -> 422", "Bölüm 3", 422, "POST",
              f"/api/accounts/{no}/withdraw", {"amount": 0.01})
    no = hesap(bakiye=1000)
    istek("POST", f"/api/accounts/{no}/freeze")
    kod_testi("LV-13", "Dondurulmuş hesaptan çekim -> 409", "R-3.3", 409, "POST",
              f"/api/accounts/{no}/withdraw", {"amount": 100}, "H-04")

    # ---------- FAILED kaydı ----------
    no = hesap(bakiye=100)
    istek("POST", f"/api/accounts/{no}/withdraw", {"amount": 500})
    _, gecmis = istek("GET", f"/api/accounts/{no}/transactions")
    failed = [t for t in (gecmis or []) if t.get("status") == "FAILED"]
    kaydet("LV-14", "Reddedilen çekim için WITHDRAWAL/FAILED kaydı", "R-3.8", "1 FAILED kayıt",
           f"{len(failed)} FAILED kayıt", len(failed) == 1, "H-13")

    # ---------- Transfer ----------
    a, b = hesap(bakiye=1000), hesap(bakiye=0)
    istek("POST", f"/api/accounts/{b}/freeze")
    kod_testi("LV-15", "Dondurulmuş hedefe transfer -> 409", "R-4.3", 409, "POST", "/api/transactions/transfer",
              {"fromAccount": a, "toAccount": b, "amount": 100}, "H-08")
    kod_testi("LV-16", "Aynı hesaba transfer -> 400", "R-4.4", 400, "POST", "/api/transactions/transfer",
              {"fromAccount": a, "toAccount": a, "amount": 10}, "H-09")
    c = hesap(bakiye=0)
    kod_testi("LV-17", "Tam bakiyeyi transfer -> 200", "R-4.5", 200, "POST", "/api/transactions/transfer",
              {"fromAccount": a, "toAccount": c, "amount": bakiye_al(a)})

    # ---------- Durum ----------
    no = hesap(bakiye=50)
    istek("POST", f"/api/accounts/{no}/freeze")
    kod_testi("LV-18", "Dondurulmuş hesabı tekrar dondurma -> 409", "R-5.1", 409, "POST",
              f"/api/accounts/{no}/freeze", hata_no="H-10")
    no = hesap(bakiye=300)
    kod_testi("LV-19", "Bakiyeli hesabı kapatma -> 409", "R-7.2", 409, "POST", f"/api/accounts/{no}/close",
              hata_no="H-11")
    no = hesap(bakiye=0)
    istek("POST", f"/api/accounts/{no}/close")
    kod_testi("LV-20", "Kapalı hesabı çözme -> 409", "R-7.4", 409, "POST", f"/api/accounts/{no}/unfreeze")

    # ---------- Faiz ----------
    for tid, tur, bak, beklenen, hata in (("LV-21", "STANDARD", 1000, 1002.50, "H-12"),
                                          ("LV-22", "PREMIUM", 2500.50, 2510.92, "H-12"),
                                          ("LV-23", "STANDARD", 12000, 12030.00, "")):
        no = hesap(tur, bak)
        _, j = istek("POST", f"/api/accounts/{no}/interest")
        gercek = j.get("balance") if isinstance(j, dict) else None
        kaydet(tid, f"{tur} {bak} faiz sonrası bakiye", "R-8.3", f"{beklenen:.2f}", gercek,
               gercek is not None and abs(gercek - beklenen) < 0.001, hata)


def eszamanlilik(kullanici=20, adet=15):
    """Aynı hesaba eşzamanlı yatırma ve iki hesap arasında eşzamanlı transfer (yalnızca canlı/yük altında)."""
    no = hesap("PREMIUM", 1000, "Canli Eszamanli")

    def yatir(_):
        basarili = 0
        for _ in range(adet):
            try:
                if istek("POST", f"/api/accounts/{no}/deposit", {"amount": 10})[0] == 200:
                    basarili += 1
            except (urllib.error.URLError, ConnectionError, TimeoutError):
                pass  # yanıt alınamayan istek başarılı sayılmaz
        return basarili

    with ThreadPoolExecutor(kullanici) as havuz:
        toplam_basarili = sum(havuz.map(yatir, range(kullanici)))
    beklenen = 1000 + toplam_basarili * 10
    gercek = bakiye_al(no)
    kaydet("LV-C1", f"{kullanici} eşzamanlı kullanıcı x {adet} yatırma (10 TL)", "R-2.5", f"{beklenen:.2f}",
           gercek, abs(gercek - beklenen) < 0.001, "H-16")

    a, b = hesap("PREMIUM", 50000, "Canli A"), hesap("PREMIUM", 50000, "Canli B")

    def transfer(i):
        for _ in range(adet):
            kaynak, hedef, tutar = (a, b, 7) if i % 2 == 0 else (b, a, 3)
            try:
                istek("POST", "/api/transactions/transfer", {"fromAccount": kaynak, "toAccount": hedef, "amount": tutar})
            except (urllib.error.URLError, ConnectionError, TimeoutError):
                pass

    with ThreadPoolExecutor(kullanici) as havuz:
        list(havuz.map(transfer, range(kullanici)))
    toplam = bakiye_al(a) + bakiye_al(b)
    kaydet("LV-C2", f"{kullanici} eşzamanlı kullanıcı A<->B transfer, toplam sabit", "G-5", "100000.00",
           round(toplam, 2), abs(toplam - 100000) < 0.001, "H-16")


def yaz(ortam):
    dizin = Path(__file__).resolve().parent / "sonuclar"
    dizin.mkdir(exist_ok=True)
    zaman = datetime.now().strftime("%Y-%m-%d %H:%M")
    with open(dizin / f"kabul_{ortam}.csv", "w", newline="", encoding="utf-8") as f:
        w = csv.DictWriter(f, fieldnames=list(SONUCLAR[0].keys()))
        w.writeheader()
        w.writerows(SONUCLAR)
    kalan = sum(1 for s in SONUCLAR if s["sonuc"] == "KALDI")
    satirlar = [f"# Canlı servis kabul testi sonucu ({ortam})", "",
                f"Tarih: {zaman}  ", f"Toplam kontrol: {len(SONUCLAR)}, gereksinimden sapan: {kalan}", "",
                "| ID | Kontrol | Kural | Beklenen | Gerçekleşen | Sonuç | Hata |",
                "|----|---------|-------|----------|-------------|-------|------|"]
    for s in SONUCLAR:
        sonuc = "✔" if s["sonuc"] == "GECTI" else "✘"
        satirlar.append(f"| {s['id']} | {s['aciklama']} | {s['kural']} | {s['beklenen']} | {s['gerceklesen']} "
                        f"| {sonuc} | {s['hata']} |")
    (dizin / f"kabul_{ortam}.md").write_text("\n".join(satirlar) + "\n", encoding="utf-8")
    print(f"\nSonuç: {len(SONUCLAR)} kontrol, {kalan} sapma -> canli-servis/sonuclar/kabul_{ortam}.md")


def main():
    p = argparse.ArgumentParser()
    p.add_argument("--eszamanli", action="store_true", help="eşzamanlılık keşfini de çalıştır")
    p.add_argument("--kullanici", type=int, default=20)
    args = p.parse_args()
    if not BASE:
        sys.exit("BIL002_BASE_URL ortam değişkenini ayarlayın (ör. https://lab.mykucukkara.com/s/<TOKEN>)")
    ortam = "yerel" if "localhost" in BASE or "127.0.0.1" in BASE else "canli"
    print(f"Hedef ortam: {ortam}")
    baslangic = time.time()
    senaryolar()
    if args.eszamanli:
        eszamanlilik(args.kullanici)
    yaz(ortam)
    print(f"Süre: {time.time() - baslangic:.1f} sn")


if __name__ == "__main__":
    main()
