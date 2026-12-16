<#
.SYNOPSIS
    FalconTV tam otomatik guncelleme yayinlama ve keystore hazirlama yardimcisi.

.EXAMPLE
    # 1) Tek seferlik kurulum: Keystore dosyasini Base64'e cevirip panoya kopyalar
    .\publish-release.cmd -EncodeKeystore "C:\Users\sahin\keystore\falcontv.jks"

.EXAMPLE
    # 2) Yeni surum yayinlama (surumu artirir, testleri calistirir, commit + push yapar -> GitHub Actions otomatik yayinlar)
    .\publish-release.cmd -Version 6.3

.EXAMPLE
    # 3) Tum bekleyen degisikliklerle birlikte yeni surum yayinlama
    .\publish-release.cmd -Version 6.3 -IncludeAll -Notes "Video acilis hizi ve canli TV iyilestirmeleri"
#>

[CmdletBinding()]
param(
    [string]$EncodeKeystore = "",
    [string]$Version = "",
    [string]$Notes = "",
    [switch]$IncludeAll,
    [switch]$SkipTests,
    [switch]$NoPush
)

$ErrorActionPreference = "Stop"
$RepoRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
$GradleFile = Join-Path $RepoRoot "app\build.gradle.kts"
$RepoUrl = "https://github.com/sahinkayadibi/falcontv"

function Get-CurrentVersionName {
    if (-not (Test-Path $GradleFile)) { return "" }
    $content = Get-Content -Path $GradleFile -Raw -Encoding UTF8
    if ($content -match 'val\s+appVersionName\s*=\s*"([^"]+)"') {
        return $Matches[1]
    }
    if ($content -match 'versionName\s*=\s*"([^"]+)"') {
        return $Matches[1]
    }
    return ""
}

function Compute-VersionCode([string]$ver) {
    $clean = $ver.Trim().TrimStart('v', 'V') -replace '[-+].*$', ''
    $parts = $clean.Split('.') | ForEach-Object {
        if ($_ -match '\d+') { [int]$Matches[0] } else { 0 }
    }
    $major = if ($parts.Count -ge 1) { $parts[0] } else { 0 }
    $minor = if ($parts.Count -ge 2) { $parts[1] } else { 0 }
    $patch = if ($parts.Count -ge 3) { $parts[2] } else { 0 }
    return [Math]::Max(6, $major * 10000 + $minor * 100 + $patch)
}

# =====================================================================
# MOD 1: Keystore -> Base64 (Tek Seferlik GitHub Secrets Kurulumu)
# =====================================================================
if (-not [string]::IsNullOrWhiteSpace($EncodeKeystore)) {
    if (-not (Test-Path -LiteralPath $EncodeKeystore -PathType Leaf)) {
        Write-Error "Keystore dosyasi bulunamadi: $EncodeKeystore"
        exit 1
    }
    $resolved = (Resolve-Path -LiteralPath $EncodeKeystore).Path
    $bytes = [System.IO.File]::ReadAllBytes($resolved)
    $b64 = [System.Convert]::ToBase64String($bytes)
    Set-Clipboard -Value $b64

    Write-Host ""
    Write-Host "Keystore Base64 olarak panoya (Clipboard) kopyalandi! ($($bytes.Length) byte)" -ForegroundColor Green
    Write-Host ""
    Write-Host "Simdi tek seferlik olarak GitHub Secrets sayfasini acin:" -ForegroundColor Cyan
    Write-Host "  $RepoUrl/settings/secrets/actions" -ForegroundColor Yellow
    Write-Host ""
    Write-Host "Asagidaki 4 sirri (Repository secrets -> New repository secret) ekleyin:" -ForegroundColor Cyan
    Write-Host "  1) RELEASE_KEYSTORE_BASE64   -> Ctrl+V ile yapistirin (su an panoda hazir)"
    Write-Host "  2) RELEASE_KEYSTORE_PASSWORD -> Keystore sifreniz"
    Write-Host "  3) RELEASE_KEY_ALIAS         -> Key alias adiniz (Android Studio'da sectiginiz alias)"
    Write-Host "  4) RELEASE_KEY_PASSWORD      -> Key sifreniz"
    Write-Host ""
    Write-Host "Bu 4 sirri ekledikten sonra bir daha manuel APK uretmenize gerek kalmaz." -ForegroundColor Green
    Write-Host "Her surum icin sadece: .\publish-release.cmd -Version 6.3" -ForegroundColor Green
    exit 0
}

# =====================================================================
# MOD 2: Yardim (Parametre verilmediyse)
# =====================================================================
if ([string]::IsNullOrWhiteSpace($Version)) {
    $current = Get-CurrentVersionName
    $currentCode = if ($current) { Compute-VersionCode $current } else { 0 }
    Write-Host ""
    Write-Host "FalconTV Otomatik Guncelleme Yayinlayici" -ForegroundColor Cyan
    Write-Host "Mevcut surum: v$current (versionCode: $currentCode)" -ForegroundColor Yellow
    Write-Host ""
    Write-Host "Kullanim:" -ForegroundColor White
    Write-Host "  1) Tek seferlik keystore kurulumu:"
    Write-Host "     .\publish-release.cmd -EncodeKeystore `"C:\yol\keystore.jks`"" -ForegroundColor Gray
    Write-Host ""
    Write-Host "  2) Yeni surum yayinlama (otomatik test + commit + push + GitHub Release):"
    Write-Host "     .\publish-release.cmd -Version 6.3" -ForegroundColor Gray
    Write-Host "     .\publish-release.cmd -Version 6.3 -IncludeAll -Notes `"Hiz iyilestirmeleri`"" -ForegroundColor Gray
    Write-Host ""
    exit 0
}

# =====================================================================
# MOD 3: Surum Yukselt, Test Et, Commit & Push -> Otomatik GitHub Release
# =====================================================================
$cleanVersion = $Version.Trim().TrimStart('v', 'V')
if ($cleanVersion -notmatch '^\d+\.\d+(\.\d+)?$') {
    Write-Error "Gecersiz surum formati: '$Version'. Ornek: 6.3 veya 6.3.1"
    exit 1
}

$newCode = Compute-VersionCode $cleanVersion
$oldVersion = Get-CurrentVersionName
Write-Host "Surum guncelleniyor: v$oldVersion -> v$cleanVersion (versionCode: $newCode)" -ForegroundColor Cyan

$gradleContent = [System.IO.File]::ReadAllText($GradleFile, [System.Text.Encoding]::UTF8)
if ($gradleContent -notmatch 'val\s+appVersionName\s*=\s*"[^"]+"') {
    Write-Error "app/build.gradle.kts icinde 'val appVersionName = `"...`"' satiri bulunamadi."
    exit 1
}

$updatedContent = [regex]::Replace(
    $gradleContent,
    'val\s+appVersionName\s*=\s*"[^"]+"',
    "val appVersionName = `"$cleanVersion`"",
    1
)
$utf8NoBom = New-Object System.Text.UTF8Encoding($false)
[System.IO.File]::WriteAllText($GradleFile, $updatedContent, $utf8NoBom)

Push-Location $RepoRoot
try {
    if (-not $SkipTests) {
        Write-Host "Birim testleri calistiriliyor (:app:testDebugUnitTest)..." -ForegroundColor Cyan
        & .\gradlew.bat :app:testDebugUnitTest
        if ($LASTEXITCODE -ne 0) {
            Write-Error "Testler basarisiz oldu! Yayinlama iptal edildi."
            exit $LASTEXITCODE
        }
    }

    if ($IncludeAll) {
        git add -A
    } else {
        $otherChanges = git status --porcelain | Where-Object { $_ -notmatch 'app/build\.gradle\.kts$' }
        if ($otherChanges) {
            Write-Host "Not: app/build.gradle.kts disinda commit edilmemis dosyalar var; sadece surum dosyasi commit edilecek (hepsini eklemek icin -IncludeAll kullanin)." -ForegroundColor Yellow
        }
        git add app/build.gradle.kts
    }

    $staged = git diff --cached --name-only
    if (-not $staged) {
        Write-Host "Commit edilecek yeni degisiklik yok (surum zaten v$cleanVersion)." -ForegroundColor Yellow
    } else {
        $commitMsg = if ([string]::IsNullOrWhiteSpace($Notes)) {
            "Release v$cleanVersion"
        } else {
            "Release v$cleanVersion - $Notes"
        }
        git commit -m $commitMsg
        if ($LASTEXITCODE -ne 0) {
            Write-Error "git commit basarisiz oldu."
            exit $LASTEXITCODE
        }
    }

    if (-not $NoPush) {
        $branch = (git rev-parse --abbrev-ref HEAD).Trim()
        Write-Host "GitHub'a gonderiliyor (origin $branch)..." -ForegroundColor Cyan
        git push origin $branch
        if ($LASTEXITCODE -ne 0) {
            Write-Error "git push basarisiz oldu."
            exit $LASTEXITCODE
        }

        Write-Host ""
        Write-Host "Tamamdir! v$cleanVersion (versionCode: $newCode) GitHub'a gonderildi." -ForegroundColor Green
        Write-Host "GitHub Actions su an imzali Release APK derleyip otomatik yayinliyor (~2-3 dk):" -ForegroundColor Cyan
        Write-Host "  Actions : $RepoUrl/actions" -ForegroundColor Yellow
        Write-Host "  Releases: $RepoUrl/releases" -ForegroundColor Yellow
        Write-Host ""
        Write-Host "Derleme bitince Telefon, Tablet ve Fire TV Stick cihazlarinda 'Guncelleme Kontrol Et' dediginizde v$cleanVersion otomatik gorunecektir." -ForegroundColor Green
    } else {
        Write-Host "-NoPush secildi; degisiklik commit edildi ama push yapilmadi." -ForegroundColor Yellow
    }
} finally {
    Pop-Location
}
