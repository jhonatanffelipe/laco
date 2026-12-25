#!/bin/bash
# Gera o APK sem Gradle nem NDK: javac, dx, aapt, zipalign, apksigner.
# Assinatura: defina CHAVE (arquivo .jks) e SENHA; sem elas, uma chave local é criada.
set -e; cd "$(dirname "$0")/../app"; O=$PWD/../build; unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
SDK=${SDK:-$O/up/sdk}; L=lib/arm64-v8a; mkdir -p assets/fonts $L out/gen out/cls out/dex
cp ${FONTE:-$O/up/fontes/patched-fonts/JetBrainsMono/Ligatures/JetBrainsMonoNerdFontMono-Regular.ttf} assets/fonts/jetbrains.ttf
cp ${CERTS:-$O/certificados.pem} assets/certificados.pem; cp temas.txt assets/
cp $O/libgit.so $O/libgitremote.so $L/
CHAVE=${CHAVE:-$O/chave.jks}; SENHA=${SENHA:-laco-local}
aapt package -f -m -J out/gen -M AndroidManifest.xml -S res -A assets -I $SDK/android-28/android.jar -0 ttf -F out/app.apk
find out/cls -name '*.class' -delete
javac -nowarn -encoding UTF-8 -source 8 -target 8 -bootclasspath $SDK/android-28/android.jar -d out/cls $(find java out/gen -name '*.java') 2>&1 | grep -v "^Note\|warning" || true
java -cp /usr/share/java/com.android.dx.jar com.android.dx.command.Main --dex --min-sdk-version=26 --output=out/dex/classes.dex out/cls
(cd out/dex; zip -q ../app.apk classes.dex); zip -qr out/app.apk lib
zipalign -f -p 4 out/app.apk out/aligned.apk
[ -f "$CHAVE" ] || keytool -genkeypair -keystore "$CHAVE" -storepass "$SENHA" -keypass "$SENHA" -alias laco -keyalg RSA -keysize 2048 -validity 20000 -dname "CN=Laco" 2>/dev/null
apksigner sign --ks "$CHAVE" --ks-pass "pass:$SENHA" --out ../Laco.apk out/aligned.apk
apksigner verify --verbose ../Laco.apk | head -4; ls -l ../Laco.apk
