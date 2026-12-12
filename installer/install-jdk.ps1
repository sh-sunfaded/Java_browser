# Eclipse Temurin JDK 17 (Windows x64, zip) をダウンロードして -Dest に展開する。
# インストーラー (installer.nsi) から呼ばれる。管理者権限は不要。
param([Parameter(Mandatory = $true)][string]$Dest)

$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12

$api = 'https://api.adoptium.net/v3/assets/latest/17/hotspot?architecture=x64&image_type=jdk&os=windows&vendor=eclipse'
$work = Join-Path $env:TEMP ('java-browser-jdk-' + [guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path $work | Out-Null

try {
    Write-Host 'JDK 17 の情報を取得しています...'
    $pkg = (Invoke-RestMethod -Uri $api -UseBasicParsing)[0].binary.package
    Write-Host ("ダウンロード中: {0} ({1:N0} MB)" -f $pkg.name, ($pkg.size / 1MB))

    $zip = Join-Path $work $pkg.name
    Invoke-WebRequest -Uri $pkg.link -OutFile $zip -UseBasicParsing

    Write-Host 'チェックサムを確認しています...'
    $actual = (Get-FileHash -Path $zip -Algorithm SHA256).Hash
    if ($actual -ne $pkg.checksum.ToUpper()) {
        throw "チェックサムが一致しません (期待 $($pkg.checksum) / 実際 $actual)"
    }

    Write-Host '展開しています...'
    $stage = Join-Path $work 'x'
    Expand-Archive -Path $zip -DestinationPath $stage -Force
    $inner = Get-ChildItem -Path $stage -Directory | Select-Object -First 1
    if (-not $inner -or -not (Test-Path (Join-Path $inner.FullName 'bin\java.exe'))) {
        throw '展開した内容に bin\java.exe が見つかりません'
    }

    if (Test-Path $Dest) { Remove-Item -Recurse -Force $Dest }
    New-Item -ItemType Directory -Force -Path (Split-Path -Parent $Dest) | Out-Null
    Move-Item -Path $inner.FullName -Destination $Dest
    Write-Host "JDK を $Dest に導入しました。"
}
catch {
    Write-Host ("失敗しました: " + $_.Exception.Message)
    exit 1
}
finally {
    Remove-Item -Recurse -Force $work -ErrorAction SilentlyContinue
}
