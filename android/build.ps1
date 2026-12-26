$ErrorActionPreference = 'Stop'
$sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { Join-Path $env:LOCALAPPDATA 'Android\Sdk' }
$jdkHome = if ($env:JAVA_HOME) { $env:JAVA_HOME } else { Join-Path $env:ProgramFiles 'Android\Android Studio\jbr' }
$jdk = Join-Path $jdkHome 'bin'
$tools = Join-Path $sdk 'build-tools\36.0.0'
$platform = Get-ChildItem (Join-Path $sdk 'platforms') -Directory | Where-Object { Test-Path (Join-Path $_.FullName 'android.jar') } | Sort-Object { [int]($_.Name -replace '^android-', '') } -Descending | Select-Object -First 1
if (-not $platform) { throw 'Instala una plataforma Android SDK desde Android Studio.' }
$android = Join-Path $platform.FullName 'android.jar'
$project = $PSScriptRoot
$build = Join-Path $PSScriptRoot 'build'
New-Item -ItemType Directory -Force -Path "$build\classes", "$build\dex", "$build\res" | Out-Null
& "$tools\aapt2.exe" link -I $android --manifest "$project\AndroidManifest.xml" -A "$project\assets" --min-sdk-version 26 --target-sdk-version 35 -o "$build\unsigned.apk"
if ($LASTEXITCODE -ne 0) { throw 'Android resource packaging failed' }
$modules = 'brouter-core','brouter-mapaccess','brouter-util','brouter-expressions','brouter-codec'
$sourceFiles = @(Get-ChildItem "$project\src" -Recurse -Filter *.java | ForEach-Object { $_.FullName })
foreach ($module in $modules) {
  $sourceFiles += @(Get-ChildItem "$PSScriptRoot\third_party\brouter\$module\src\main\java" -Recurse -Filter *.java | ForEach-Object { $_.FullName })
}
& "$jdk\javac.exe" -encoding UTF-8 -source 11 -target 11 -classpath $android -d "$build\classes" $sourceFiles
if ($LASTEXITCODE -ne 0) { throw 'Java compilation failed' }
& "$jdk\jar.exe" cf "$build\classes.jar" -C "$build\classes" .
if ($LASTEXITCODE -ne 0) { throw 'Java class archive failed' }
$env:JAVA_HOME = Split-Path $jdk
& "$tools\d8.bat" --min-api 26 --lib $android --output "$build\dex" "$build\classes.jar"
if ($LASTEXITCODE -ne 0) { throw 'DEX compilation failed' }
Push-Location "$build\dex"
try { & "$jdk\jar.exe" uf "$build\unsigned.apk" classes.dex } finally { Pop-Location }
if ($LASTEXITCODE -ne 0) { throw 'Adding DEX failed' }
& "$tools\zipalign.exe" -f -p 4 "$build\unsigned.apk" "$build\aligned.apk"
if ($LASTEXITCODE -ne 0) { throw 'APK alignment failed' }
if (-not (Test-Path "$build\debug.keystore")) {
  & "$jdk\keytool.exe" -genkeypair -keystore "$build\debug.keystore" -storepass android -keypass android -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 3650 -dname 'CN=Android Debug,O=Android,C=US'
  if ($LASTEXITCODE -ne 0) { throw 'Debug key creation failed' }
}
& "$tools\apksigner.bat" sign --ks "$build\debug.keystore" --ks-key-alias androiddebugkey --ks-pass pass:android --key-pass pass:android --out "$build\GPS-PopkaMaps.apk" "$build\aligned.apk"
if ($LASTEXITCODE -ne 0) { throw 'APK signing failed' }
& "$tools\apksigner.bat" verify "$build\GPS-PopkaMaps.apk"
if ($LASTEXITCODE -ne 0) { throw 'APK signature verification failed' }
Write-Output "APK compilado y verificado: $build\GPS-PopkaMaps.apk"
