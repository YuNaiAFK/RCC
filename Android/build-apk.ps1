param(
    [string]$SdkKit = (Join-Path $env:TEMP 'rcc-sdk-35'),
    [string]$DebugKeystore = (Join-Path $env:TEMP 'rcc-sdk-35\rcc-debug.keystore')
)
$ErrorActionPreference = 'Stop'

function Run($Program, [string[]]$Arguments) {
    & $Program @Arguments
    if ($LASTEXITCODE -ne 0) { throw "$Program exited with code $LASTEXITCODE" }
}

$platformJar = Get-ChildItem -LiteralPath (Join-Path $SdkKit 'platform-35_r02') -Recurse -File -Filter android.jar | Select-Object -First 1
$aapt = Get-ChildItem -LiteralPath (Join-Path $SdkKit 'build-tools_r35_windows') -Recurse -File -Filter aapt2.exe | Select-Object -First 1
if (!$platformJar -or !$aapt) { throw 'Android SDK Platform 35 and Windows build-tools 35.0.0 are required.' }
$tools = $aapt.DirectoryName
$java = (Get-Command javac.exe).Source
$jdkBin = Split-Path $java
$env:JAVA_HOME = Split-Path $jdkBin
$main = Join-Path $PSScriptRoot 'app\src\main'
$build = Join-Path $SdkKit 'rcc-build'
$classes = Join-Path $build 'classes'
$testClasses = Join-Path $build 'test-classes'
New-Item -ItemType Directory -Force $build,$classes,$testClasses | Out-Null
$resources = Join-Path $build 'resources.zip'
$base = Join-Path $build 'base.apk'
$dex = Join-Path $build 'classes.dex'
$aligned = Join-Path $build 'aligned.apk'
$result = Join-Path $build 'RCC-debug.apk'
$sources = @(Get-ChildItem -LiteralPath (Join-Path $main 'java') -Recurse -File -Filter '*.java' | ForEach-Object FullName)
$test = Join-Path $PSScriptRoot 'tests\RouterAddressTest.java'

Run $java (@('-encoding','UTF-8','--release','8','-classpath',$platformJar.FullName,'-d',$classes) + $sources)
Run $java @('-encoding','UTF-8','-classpath',$classes,'-d',$testClasses,$test)
Run (Join-Path $jdkBin 'java.exe') @('-cp',"$classes;$testClasses",'com.rcc.router.RouterAddressTest')
$stagedResources = Join-Path $build 'res'
Copy-Item -LiteralPath (Join-Path $main 'res') -Destination $build -Recurse -Force
Run $aapt.FullName @('compile','--dir',$stagedResources,'-o',$resources)
[xml]$manifest = Get-Content -Raw -LiteralPath (Join-Path $main 'AndroidManifest.xml')
$manifest.DocumentElement.SetAttribute('package', 'com.rcc.router')
$manualManifest = Join-Path $build 'AndroidManifest.xml'
$manifest.Save($manualManifest)
Run $aapt.FullName @('link','-o',$base,'-I',$platformJar.FullName,'--manifest',$manualManifest,
    '--min-sdk-version','26','--target-sdk-version','35','--version-code','6','--version-name','1.5',$resources)
$classFiles = @(Get-ChildItem -LiteralPath $classes -Recurse -File -Filter '*.class' | ForEach-Object FullName)
Run (Join-Path $tools 'd8.bat') (@('--lib',$platformJar.FullName,'--min-api','26','--output',$build) + $classFiles)
Add-Type -AssemblyName System.IO.Compression.FileSystem
$archive = [System.IO.Compression.ZipFile]::Open($base, [System.IO.Compression.ZipArchiveMode]::Update)
try { [System.IO.Compression.ZipFileExtensions]::CreateEntryFromFile($archive,$dex,'classes.dex') | Out-Null }
finally { $archive.Dispose() }
Run (Join-Path $tools 'zipalign.exe') @('-f','4',$base,$aligned)
if (!(Test-Path -LiteralPath $DebugKeystore)) {
    New-Item -ItemType Directory -Force (Split-Path -Parent $DebugKeystore) | Out-Null
    Run (Join-Path $jdkBin 'keytool.exe') @('-genkeypair','-keystore',$DebugKeystore,'-storepass','android',
        '-keypass','android','-alias','androiddebugkey','-keyalg','RSA','-keysize','2048','-validity','10000',
        '-dname','CN=Android Debug,O=RCC,C=US')
}
Run (Join-Path $tools 'apksigner.bat') @('sign','--ks',$DebugKeystore,'--ks-pass','pass:android',
    '--key-pass','pass:android','--v4-signing-enabled','false','--out',$result,$aligned)
Run (Join-Path $tools 'apksigner.bat') @('verify','--verbose',$result)
Run $aapt.FullName @('dump','badging',$result)


Copy-Item -LiteralPath $result -Destination (Join-Path $PSScriptRoot 'RCC-debug.apk') -Force
