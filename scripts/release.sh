#!/bin/bash
# Publica a versão atual em Releases, com o APK anexado. Roda no GitHub, pelo botão de .github/workflows/release.yml.
# O APK vem do ramo `download`, para onde é enviado depois de montado e assinado. Depois de conferir
# o arquivo publicado, apaga o ramo. Se o ramo não existir, não há nada a publicar e ele só avisa.
set -euo pipefail; cd "$(dirname "$0")/.."
V=$(sed -n 's/.*versionName="\([^"]*\)".*/\1/p' app/AndroidManifest.xml); O=$(mktemp -d)
git rev-parse -q --verify origin/download >/dev/null || { echo "Nada a publicar: não há ramo download."; exit 0; }
git show origin/download:Laco.apk > "$O/Laco.apk"; git show origin/download:Laco.apk.sha256 > "$O/Laco.apk.sha256"
(cd "$O"; grep ' Laco.apk$' Laco.apk.sha256 | sha256sum -c)
N="Visual novo, com a corda que mostra o estado de cada repositório, tema claro e escuro e ícone próprio.

Quem tem a 1.1 precisa desinstalá-la antes: a chave de assinatura mudou. As pastas dos repositórios continuam no tablet."
if gh release view "v$V" >/dev/null 2>&1; then gh release upload "v$V" "$O/Laco.apk" --clobber
else gh release create "v$V" "$O/Laco.apk" --target "$(git rev-parse HEAD)" --title "Laço $V" --notes "$N" --latest; fi
mkdir "$O/volta"; gh release download "v$V" -p Laco.apk -D "$O/volta"; cmp "$O/Laco.apk" "$O/volta/Laco.apk"
git push origin --delete download
