param(
    [switch]$Install,
    [string]$Device = '192.168.0.153:5555'
)

$ErrorActionPreference = 'Stop'

$minSdk = 19
$versionCode = 1
$versionName = '1.0'
$keyAlias = 'levichords'
$keyPassword = 'levichords'

$projectRoot = $PSScriptRoot
$repositoryRoot = Split-Path $projectRoot -Parent
$buildDirectory = Join-Path $projectRoot 'build'
$outputApk = Join-Path $repositoryRoot 'dist\LeviChords.apk'
$keystore = Join-Path $projectRoot 'signing\levichords.keystore'

function Get-LatestVersionDirectory([string]$parent) {
    Get-ChildItem $parent -Directory |
        Sort-Object { [version]($_.Name -replace '^android-', '' -replace '[^0-9.]', '') } |
        Select-Object -Last 1
}

function Get-JdkBin {
    if ($env:JAVA_HOME -and (Test-Path (Join-Path $env:JAVA_HOME 'bin\javac.exe'))) {
        return Join-Path $env:JAVA_HOME 'bin'
    }
    $androidStudioJdk = 'C:\Program Files\Android\Android Studio\jbr\bin'
    if (Test-Path (Join-Path $androidStudioJdk 'javac.exe')) {
        return $androidStudioJdk
    }
    throw 'JDK não encontrado. Defina JAVA_HOME ou instale o Android Studio.'
}

function Invoke-Tool([string]$executable, [string[]]$arguments) {
    & $executable @arguments
    if ($LASTEXITCODE -ne 0) {
        throw "Falhou: $executable $($arguments -join ' ')"
    }
}

function Add-FileToZip([string]$zipPath, [string]$filePath, [string]$entryName) {
    Add-Type -AssemblyName System.IO.Compression, System.IO.Compression.FileSystem
    $archive = [System.IO.Compression.ZipFile]::Open($zipPath, 'Update')
    try {
        [System.IO.Compression.ZipFileExtensions]::CreateEntryFromFile($archive, $filePath, $entryName) | Out-Null
    }
    finally {
        $archive.Dispose()
    }
}

$sdk = Join-Path $env:LOCALAPPDATA 'Android\Sdk'
$buildTools = (Get-LatestVersionDirectory (Join-Path $sdk 'build-tools')).FullName
$androidJar = Join-Path (Get-LatestVersionDirectory (Join-Path $sdk 'platforms')).FullName 'android.jar'
$adb = Join-Path $sdk 'platform-tools\adb.exe'
$jdkBin = Get-JdkBin
$env:JAVA_HOME = Split-Path $jdkBin -Parent

Remove-Item $buildDirectory -Recurse -Force -ErrorAction SilentlyContinue
$generatedSources = Join-Path $buildDirectory 'gen'
$classesDirectory = Join-Path $buildDirectory 'classes'
$dexDirectory = Join-Path $buildDirectory 'dex'
New-Item -ItemType Directory -Force $generatedSources, $classesDirectory, $dexDirectory | Out-Null

$compiledResources = Join-Path $buildDirectory 'resources.zip'
$unsignedApk = Join-Path $buildDirectory 'unsigned.apk'
$alignedApk = Join-Path $buildDirectory 'aligned.apk'

Write-Host '1/7 Verificando o domínio'
$checkDirectory = Join-Path $buildDirectory 'check'
New-Item -ItemType Directory -Force $checkDirectory | Out-Null
$checkList = Join-Path $buildDirectory 'check.txt'
Get-ChildItem (Join-Path $projectRoot 'src\com\levichords\app\domain'), (Join-Path $projectRoot 'test') -Recurse -Filter *.java |
    ForEach-Object { '"' + ($_.FullName -replace '\\', '/') + '"' } |
    Set-Content -Path $checkList -Encoding ascii
Invoke-Tool (Join-Path $jdkBin 'javac.exe') @('-source', '8', '-target', '8', '-nowarn', '-Xlint:-options,-deprecation', '-encoding', 'UTF-8', '-d', $checkDirectory, "@$checkList")
Invoke-Tool (Join-Path $jdkBin 'java.exe') @('-cp', $checkDirectory, 'com.levichords.app.domain.DomainCheck', (Join-Path $projectRoot 'test\sheet_cases.tsv'))

Write-Host '2/7 Compilando recursos'
Invoke-Tool (Join-Path $buildTools 'aapt2.exe') @('compile', '--dir', (Join-Path $projectRoot 'res'), '-o', $compiledResources)
Invoke-Tool (Join-Path $buildTools 'aapt2.exe') @(
    'link', '-o', $unsignedApk, '-I', $androidJar,
    '--manifest', (Join-Path $projectRoot 'AndroidManifest.xml'),
    '--java', $generatedSources,
    '--min-sdk-version', $minSdk, '--target-sdk-version', $minSdk,
    '--version-code', $versionCode, '--version-name', $versionName,
    $compiledResources)

Write-Host '3/7 Compilando Java'
$sourceList = Join-Path $buildDirectory 'sources.txt'
Get-ChildItem (Join-Path $projectRoot 'src'), $generatedSources -Recurse -Filter *.java |
    ForEach-Object { '"' + ($_.FullName -replace '\\', '/') + '"' } |
    Set-Content -Path $sourceList -Encoding ascii
Invoke-Tool (Join-Path $jdkBin 'javac.exe') @('-source', '8', '-target', '8', '-Xlint:-options', '-encoding', 'UTF-8', '-bootclasspath', $androidJar, '-d', $classesDirectory, "@$sourceList")

Write-Host '4/7 Gerando DEX'
$classesJar = Join-Path $buildDirectory 'classes.jar'
Invoke-Tool (Join-Path $jdkBin 'jar.exe') @('cf', $classesJar, '-C', $classesDirectory, '.')
Invoke-Tool (Join-Path $buildTools 'd8.bat') @('--release', '--min-api', $minSdk, '--lib', $androidJar, '--output', $dexDirectory, $classesJar)
Add-FileToZip $unsignedApk (Join-Path $dexDirectory 'classes.dex') 'classes.dex'

Write-Host '5/7 Alinhando'
Invoke-Tool (Join-Path $buildTools 'zipalign.exe') @('-p', '-f', '4', $unsignedApk, $alignedApk)

Write-Host '6/7 Assinando'
if (-not (Test-Path $keystore)) {
    New-Item -ItemType Directory -Force (Split-Path $keystore) | Out-Null
    Invoke-Tool (Join-Path $jdkBin 'keytool.exe') @(
        '-genkeypair', '-keystore', $keystore, '-alias', $keyAlias,
        '-storepass', $keyPassword, '-keypass', $keyPassword,
        '-keyalg', 'RSA', '-keysize', '2048', '-validity', '10000',
        '-dname', 'CN=LeviChords')
}
New-Item -ItemType Directory -Force (Split-Path $outputApk) | Out-Null
Invoke-Tool (Join-Path $buildTools 'apksigner.bat') @(
    'sign', '--ks', $keystore, '--ks-key-alias', $keyAlias,
    '--ks-pass', "pass:$keyPassword", '--key-pass', "pass:$keyPassword",
    '--min-sdk-version', $minSdk, '--out', $outputApk, $alignedApk)

Write-Host "7/7 Pronto: $outputApk"

if ($Install) {
    & $adb connect $Device | Out-Null
    Invoke-Tool $adb @('-s', $Device, 'install', '-r', $outputApk)
}
