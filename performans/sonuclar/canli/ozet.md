| İstek | Adet | Ort. (ms) | 90p (ms) | Maks (ms) | İstek/sn | Hata % | HTTP kodları |
|---|---|---|---|---|---|---|---|
| 01 POST deposit (10 TL) | 5137 | 181.3 | 159 | 44566 | 85.6 | 0.19 | 200:5127 Non HTTP response code: java.net.SocketException:9 Non HTTP response code: java.net.SocketTimeoutException:1 |
| 02 GET bakiye sorgula | 5114 | 165.7 | 157 | 49551 | 86.0 | 0.04 | 200:5112 Non HTTP response code: java.net.SocketTimeoutException:2 |
| 03 POST transfer A->B (7 TL) | 1010 | 171.2 | 154 | 9596 | 33.7 | 0.99 | 200:1000 500:7 Non HTTP response code: java.net.SocketException:3 |
| 04 POST transfer B->A (3 TL) | 1004 | 165.0 | 152 | 20163 | 33.9 | 0.8 | 200:996 500:8 |
| TOPLAM (yük senaryoları) | 12265 | 172.6 | 157 | 49551 | 136.0 | 0.24 | 200:12235 500:15 Non HTTP response code: java.net.SocketException:12 Non HTTP response code: java.net.SocketTimeoutException:3 |
