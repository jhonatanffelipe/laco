#!/bin/bash
# Compila o Git com HTTPS (zlib, mbedTLS e curl), estático para ARM64, usando o zig como compilador cruzado.
set -e; cd "$(dirname "$0")/.."; R=$PWD; export BIN=$R/build/bin PRE=$R/build/pre; mkdir -p $BIN $PRE/{lib,include}; cd build/src
printf '#!/bin/sh\nexec python3 -m ziglang cc -target aarch64-linux-musl -fno-sanitize=all "$@"\n' > $BIN/zcc
printf '#!/bin/sh\nexec python3 -m ziglang ar "$@"\n' > $BIN/zar; printf '#!/bin/sh\nexec python3 -m ziglang ranlib "$@"\n' > $BIN/zranlib; chmod +x $BIN/*
(cd zlib-1*; CC=$BIN/zcc AR=$BIN/zar RANLIB=$BIN/zranlib CFLAGS=-O2 CHOST=aarch64-linux-musl ./configure --static; make -j4 libz.a; cp libz.a $PRE/lib; cp zlib.h zconf.h $PRE/include)
(cd mbedtls-2*; make -j4 -C library CC=$BIN/zcc AR=$BIN/zar CFLAGS="-O2 -w" static; cp library/*.a $PRE/lib; cp -r include/mbedtls include/psa $PRE/include)
(cd curl-8*; CC=$BIN/zcc AR=$BIN/zar RANLIB=$BIN/zranlib CPPFLAGS="-I$PRE/include" LDFLAGS="-L$PRE/lib" ./configure --host=aarch64-linux-musl --prefix=$PRE --disable-shared --enable-static --with-mbedtls=$PRE --with-zlib=$PRE --without-libpsl --without-brotli --without-zstd --without-nghttp2 --without-libidn2 --disable-ldap --disable-ftp --disable-file --disable-dict --disable-telnet --disable-tftp --disable-pop3 --disable-imap --disable-smtp --disable-gopher --disable-mqtt --disable-rtsp --disable-manual --disable-smb --disable-threaded-resolver --without-ca-bundle --without-ca-path
 make -j4 -C lib; make -C lib install; make -C include install)
# O Git grava /system/bin/sh (o shell do Android) e usa o mesmo caminho durante o build.
[ -e /system/bin/sh ] || { mkdir -p /system/bin; ln -s /bin/sh /system/bin/sh; }
cd git-2*; cp $R/nativo/config.mak .; make -j4 git git-remote-http; cp git $R/build/libgit.so; cp git-remote-http $R/build/libgitremote.so
