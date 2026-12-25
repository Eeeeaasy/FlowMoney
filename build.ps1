param(
 [string]$Platform = "$env:ANDROID_HOME/platforms/android-35/android.jar",
 [string]$Tools = "$env:ANDROID_HOME/build-tools/35.0.0"
)
$ErrorActionPreference='Stop'
Set-Location $PSScriptRoot
if($env:JAVA_HOME){$env:Path="$env:JAVA_HOME/bin;$env:Path"}
if(!(Test-Path $Platform) -or !(Test-Path "$Tools/aapt2.exe")){throw 'Set ANDROID_HOME or supply -Platform and -Tools.'}
function Invoke-BuildStep($tool) {
 & $tool @args
 if($LASTEXITCODE -ne 0){throw "$tool failed"}
}
New-Item -ItemType Directory -Force dex | Out-Null
Invoke-BuildStep python -X utf8 prepare.py --android
Invoke-BuildStep python -X utf8 native-pages.py
New-Item -ItemType Directory -Force output/gen23,output/classes23 | Out-Null
Invoke-BuildStep "$tools/aapt2.exe" compile --dir res -o resources.zip
Invoke-BuildStep "$tools/aapt2.exe" link --java output/gen23 -I "$platform" --manifest AndroidManifest.xml -o unsigned.apk resources.zip
Invoke-BuildStep javac.exe -encoding UTF-8 --release 8 -classpath "$platform;deps/classes.jar" -d output/classes23 output/gen23/cn/flow/local/R.java java/Standby.java java/ScanTrace.java java/ScanGate.java java/LedgerWidget.java java/Main.java java/Coffee.java java/Product.java java/ProductImage.java java/Details.java java/PaidAt.java java/Parse.java java/Receipt.java java/Quick.java java/QuickTile.java java/AmountImage.java
Invoke-BuildStep jar.exe cf app.jar -C output/classes23 .
Invoke-BuildStep java.exe -cp "$tools/lib/d8.jar" com.android.tools.r8.D8 --min-api 26 --lib "$platform" --output dex app.jar deps/classes.jar
Invoke-BuildStep jar.exe uf unsigned.apk -C dex classes.dex -C output/flow23 .
Invoke-BuildStep "$tools/zipalign.exe" -f 4 unsigned.apk aligned.apk
if(!(Test-Path output/local-debug.p12)){
 Invoke-BuildStep keytool.exe -genkeypair -keystore output/local-debug.p12 -alias debug -storepass android -keypass android -keyalg RSA -validity 3650 -dname CN=FlowLocalDebug
}
Invoke-BuildStep java.exe -jar "$tools/lib/apksigner.jar" sign --ks output/local-debug.p12 --ks-pass pass:android --out output/FlowMoney-debug.apk aligned.apk
Invoke-BuildStep java.exe -jar "$tools/lib/apksigner.jar" verify --verbose output/FlowMoney-debug.apk

