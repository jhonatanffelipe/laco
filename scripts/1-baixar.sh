#!/bin/bash
# Baixa ferramentas e fontes de terceiros (Ubuntu 24.04 x86_64, como root).
set -e; cd "$(dirname "$0")/.."; mkdir -p build/up build/src; R=$PWD
sed -i 's/^Types: deb$/Types: deb deb-src/' /etc/apt/sources.list.d/ubuntu.sources; apt-get update
apt-get install -y aapt apksigner zipalign dalvik-exchange dpkg-dev openjdk-21-jdk-headless python3-pip zip unzip autoconf make ca-certificates
pip install --break-system-packages ziglang
cd build/src; for p in git curl mbedtls zlib; do apt-get source --download-only $p; done; for d in *.dsc; do dpkg-source -x --no-check $d; done
cd ../up; [ -d fontes ] || git clone -q --depth 1 --filter=blob:none --sparse https://github.com/ryanoasis/nerd-fonts fontes
git -C fontes sparse-checkout set --no-cone '/patched-fonts/JetBrainsMono/Ligatures/JetBrainsMonoNerdFontMono-Regular.ttf'
[ -d sdk ] || git clone -q --depth 1 --filter=blob:none --no-checkout https://github.com/Sable/android-platforms sdk
git -C sdk checkout HEAD -- android-28/android.jar
cp /etc/ssl/certs/ca-certificates.crt $R/build/certificados.pem
