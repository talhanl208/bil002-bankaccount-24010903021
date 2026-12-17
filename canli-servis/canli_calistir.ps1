# BIL002 - Canlı servise karşı kabul testi + JMeter yük testi
#
# Önce https://lab.mykucukkara.com adresinden "Örneğimi başlat" deyin (örnek ~180 dk açık kalır).
# Sonra repo kökünde:  powershell -ExecutionPolicy Bypass -File canli-servis\canli_calistir.ps1
# Biten adımları atlamak için:  ... canli_calistir.ps1 -KabulAtla -NewmanAtla
#
# Token yalnızca bu oturumun belleğinde tutulur; hiçbir dosyaya yazılmaz. Betik sonunda çıktı
# dosyalarında token geçiyorsa <TOKEN> ile değiştirilir.

param(
    [string]$JMeterBat = "C:\projeler\araclar\apache-jmeter-5.6.3\bin\jmeter.bat",
    [string]$Java8Bin = "C:\Program Files\Java\jre1.8.0_441\bin",
    [int]$Kullanici = 50,
    [int]$Sure = 60,
    [switch]$KabulAtla,     # kabul testi zaten kosulduysa (kabul_canli.md varsa) tekrar kosma
    [switch]$NewmanAtla
)

$ErrorActionPreference = "Stop"
$repo = Split-Path -Parent $PSScriptRoot
Set-Location $repo

$guvenli = Read-Host "Canli servis token'iniz ya da portalin verdigi tam adres (ekranda gorunmez)" -AsSecureString
$girdi = [Runtime.InteropServices.Marshal]::PtrToStringAuto(
    [Runtime.InteropServices.Marshal]::SecureStringToBSTR($guvenli)).Trim()
# Tam adres (https://lab.mykucukkara.com/s/<TOKEN>/...) yapistirildiysa yalnizca token kismini al
if ($girdi -match '/s/([^/?#\s]+)') { $token = $Matches[1] } else { $token = $girdi.Trim('/', ' ', '"', "'") }
if (-not $token) { throw "Token bos olamaz" }
Write-Host ("      Token alindi ({0} karakter)." -f $token.Length)
$base = "https://lab.mykucukkara.com/s/$token"

Write-Host "`n[1/4] Ornek erisilebilir mi kontrol ediliyor..."
try {
    $r = Invoke-WebRequest -UseBasicParsing -Uri "$base/api/accounts" -UserAgent "Mozilla/5.0" -TimeoutSec 30
    Write-Host "      HTTP $($r.StatusCode) - ornek calisiyor"
} catch {
    $kod = $null; if ($_.Exception.Response) { $kod = [int]$_.Exception.Response.StatusCode }
    if ($kod -eq 404) {
        Write-Host "      404: Bu token icin calisan ornek bulunamadi. Olasi nedenler:" -ForegroundColor Yellow
        Write-Host "        - Portalda 'Ornegimi baslat' denmedi ya da ornegin suresi doldu (yeniden baslatin)" -ForegroundColor Yellow
        Write-Host "        - Token eksik/fazla kopyalandi (portaldaki adresin /s/ sonrasindaki kismi olmali)" -ForegroundColor Yellow
    }
    throw "Ornege ulasilamadi. Portaldan 'Ornegimi baslat' dediniz mi? Hata: $($_.Exception.Message -replace [regex]::Escape($token), '<TOKEN>')"
}

# Dis programlarin (python, newman, jmeter) stderr uyarilari Windows PowerShell 5.1'de hata sayilip
# betigi durdurmasin diye bundan sonra Continue kullanilir.
$ErrorActionPreference = "Continue"

if ($KabulAtla) { Write-Host "`n[2/4] Kabul testi atlandi (-KabulAtla)" } else {
Write-Host "`n[2/4] Kabul ve kesif testi (Python)..."
$env:BIL002_BASE_URL = $base
$env:BIL002_ISTEK_ARALIGI = "0.2"   # canli sunucuya saygili hiz; baglanti kopmalarini azaltir
$env:PYTHONIOENCODING = "utf-8"
python -I canli-servis\kabul_testi.py --eszamanli
Remove-Item Env:BIL002_BASE_URL, Env:BIL002_ISTEK_ARALIGI
}

Write-Host "`n[2b] Postman koleksiyonu (newman) canli servise karsi..."
$newman = "C:\projeler\araclar\newman\node_modules\.bin\newman.cmd"
if ($NewmanAtla) { Write-Host "      atlandi (-NewmanAtla)" } elseif (Test-Path $newman) {
    $env:NODE_NO_WARNINGS = "1"
    # cmd ile yonlendirme: stderr satirlari PowerShell hata kaydina donusmez
    cmd /c "`"$newman`" run docs\postman\bankaccount.postman_collection.json -e docs\postman\BIL002-Canli.postman_environment.json --env-var `"baseUrl=$base`" --reporters cli,junit --reporter-junit-export docs\postman\sonuclar\newman-canli-junit.xml --color off > docs\postman\sonuclar\newman-canli.txt 2>&1"
    Get-Content docs\postman\sonuclar\newman-canli.txt -Tail 14 -Encoding utf8
} else { Write-Host "      newman bulunamadi, atlandi" }

Write-Host "`n[3/4] JMeter yuk testi ($Kullanici kullanici, $Sure sn + transfer senaryosu)..."
$d = "performans\sonuclar\canli"
if (Test-Path $d) { Remove-Item -Recurse -Force $d }
New-Item -ItemType Directory -Force $d | Out-Null
$env:PATH = "$Java8Bin;" + $env:PATH
$env:JVM_ARGS = "-Dfile.encoding=UTF-8"
# Arguman tirnaklari: PowerShell 5.1, "-Jsunucu=lab.mykucukkara.com" gibi noktali argumanlari bolebiliyor.
# "< nul": jmeter.bat hata durumunda "pause" ile tus bekler; girdi bos verilerek takilmasi onlenir.
$jmeterCikti = "$env:TEMP\jmeter-canli-cikti.txt"
cmd /c "`"$JMeterBat`" -n -t performans\bankaccount-yuk-testi.jmx `"-Jprotokol=https`" `"-Jsunucu=lab.mykucukkara.com`" `"-Jport=443`" `"-JonEk=/s/$token`" `"-Jkullanici=$Kullanici`" `"-Jsure=$Sure`" `"-JtransferKullanici=20`" `"-JtransferSure=30`" `"-JsonucDizini=$d`" -l `"$d\sonuclar.jtl`" -e -o `"$d\html-rapor`" -j `"$env:TEMP\jmeter-canli.log`" > `"$jmeterCikti`" 2>&1 < nul"
Get-Content $jmeterCikti | Select-String -Pattern "summary =|end of run|Error|error" | ForEach-Object { $_.Line -replace [regex]::Escape($token), '<TOKEN>' }
Remove-Item $jmeterCikti -ErrorAction SilentlyContinue
if (-not (Test-Path "$d\sonuclar.jtl")) { Write-Host "      JMeter sonuc uretmedi; gunluk: $env:TEMP\jmeter-canli.log" -ForegroundColor Yellow }

Write-Host "`n[4/4] Ozet ve token temizligi..."
python -I performans\ozet_cikar.py $d
$temizlenen = 0
Get-ChildItem -Recurse -File $d, canli-servis\sonuclar, docs\postman\sonuclar -Include *.xml, *.jtl, *.csv, *.md, *.txt, *.json, *.html, *.js |
    ForEach-Object {
        $icerik = [IO.File]::ReadAllText($_.FullName)
        if ($icerik.Contains($token)) {
            [IO.File]::WriteAllText($_.FullName, $icerik.Replace($token, "<TOKEN>"), (New-Object Text.UTF8Encoding $false))
            $temizlenen++
        }
    }
Write-Host "      Token gecen $temizlenen dosya temizlendi."
Get-Content "$d\tutarlilik.txt" -Encoding utf8
Write-Host "`nBitti. Sonuclar: canli-servis\sonuclar\kabul_canli.md ve $d\"
$token = $null
