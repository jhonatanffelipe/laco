#!/bin/bash
# Testa a sincronização com repositórios de verdade, sem Android. Usa o git do sistema.
set -e; cd "$(dirname "$0")/.."; mkdir -p build/testes
javac -nowarn -d build/testes app/java/br/com/jhonatan/laco/Git.java testes/TesteGit.java
LC_ALL=C.UTF-8 java -Dsun.jnu.encoding=UTF-8 -cp build/testes br.com.jhonatan.laco.TesteGit
