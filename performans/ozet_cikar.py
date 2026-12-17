"""JMeter JTL (CSV) dosyasından rapor tablosu üretir: ortalama, 90p, throughput, hata yüzdesi.

Kullanım: python performans/ozet_cikar.py performans/sonuclar/<ortam>
Çıktı:    <dizin>/ozet.md ve <dizin>/ozet.csv
"""
import csv
import math
import sys
from collections import defaultdict
from pathlib import Path

dizin = Path(sys.argv[1])
satirlar = list(csv.DictReader(open(dizin / "sonuclar.jtl", encoding="utf-8")))

gruplar = defaultdict(list)
for s in satirlar:
    gruplar[s["label"]].append(s)


def p90(degerler):
    sirali = sorted(degerler)
    return sirali[max(0, math.ceil(0.9 * len(sirali)) - 1)]


def ozet(ad, kayitlar):
    sureler = [int(k["elapsed"]) for k in kayitlar]
    baslangic = min(int(k["timeStamp"]) for k in kayitlar)
    bitis = max(int(k["timeStamp"]) + int(k["elapsed"]) for k in kayitlar)
    sure_sn = max((bitis - baslangic) / 1000.0, 0.001)
    hatali = sum(1 for k in kayitlar if k["success"] != "true")
    kodlar = defaultdict(int)
    for k in kayitlar:
        kodlar[k["responseCode"]] += 1
    return {
        "istek": ad, "adet": len(kayitlar), "ort_ms": round(sum(sureler) / len(sureler), 1),
        "p90_ms": p90(sureler), "max_ms": max(sureler), "istek_sn": round(len(kayitlar) / sure_sn, 1),
        "hata_yuzde": round(100.0 * hatali / len(kayitlar), 2),
        "kodlar": " ".join(f"{k}:{v}" for k, v in sorted(kodlar.items())),
    }


sonuc = [ozet(ad, k) for ad, k in sorted(gruplar.items()) if not ad.startswith(("00 ", "99 "))]
yuk = [s for s in satirlar if not s["label"].startswith(("00 ", "99 "))]
sonuc.append(ozet("TOPLAM (yük senaryoları)", yuk))

with open(dizin / "ozet.csv", "w", newline="", encoding="utf-8") as f:
    w = csv.DictWriter(f, fieldnames=list(sonuc[0].keys()))
    w.writeheader()
    w.writerows(sonuc)

md = ["| İstek | Adet | Ort. (ms) | 90p (ms) | Maks (ms) | İstek/sn | Hata % | HTTP kodları |",
      "|---|---|---|---|---|---|---|---|"]
for s in sonuc:
    md.append(f"| {s['istek']} | {s['adet']} | {s['ort_ms']} | {s['p90_ms']} | {s['max_ms']} | {s['istek_sn']} "
              f"| {s['hata_yuzde']} | {s['kodlar']} |")
(dizin / "ozet.md").write_text("\n".join(md) + "\n", encoding="utf-8")
print("\n".join(md))
