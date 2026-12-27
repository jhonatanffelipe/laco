#!/bin/bash
# Desenha as telas fora do Android, em docs/prints: Telas.java de verdade sobre views de mentira (testes/tela).
# SDK: pasta com android-28/android.jar (ou aponte ANDROID_JAR).
set -e; cd "$(dirname "$0")/.."; O=build/tela; J=${ANDROID_JAR:-${SDK:-build/up/sdk}/android-28/android.jar}; S=${1:-docs/prints}
rm -rf $O; mkdir -p $O/{gen,app,tela,assets/fonts} "$S"; cp app/fontes/*.ttf $O/assets/fonts; cp app/temas.txt $O/assets
aapt package -f -m -J $O/gen -M app/AndroidManifest.xml -S app/res -I "$J"
javac -nowarn -encoding UTF-8 -source 8 -target 8 -bootclasspath "$J" -d $O/app $(find app/java $O/gen -name '*.java') 2>&1 | grep -v "^Note\|warning\|^Picked" || true
javac -nowarn -encoding UTF-8 -d $O/tela $(find testes/tela/android -name '*.java') 2>&1 | grep -v "^Note\|^Picked" || true
javac -nowarn -encoding UTF-8 -cp $O/tela:$O/app:"$J" -d $O/tela testes/tela/br/com/jhonatan/laco/Prints.java 2>&1 | grep -v "^Note\|^Picked" || true
java -Djava.awt.headless=true -cp $O/tela:$O/app:"$J" br.com.jhonatan.laco.Prints $O/assets "$S"
